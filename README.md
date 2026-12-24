# Swing Bank Management

A Java Swing ATM and bank account desktop app backed by MySQL: open an account through a three-page application form, log in with a card number and PIN, deposit, withdraw, check your balance, view a mini statement and change your PIN.

![Java](https://img.shields.io/badge/Java-17%2B-ED8B00?logo=openjdk&logoColor=white)
![Swing](https://img.shields.io/badge/UI-Java%20Swing-5382A1)
![MySQL](https://img.shields.io/badge/MySQL-8-4479A1?logo=mysql&logoColor=white)
![Maven](https://img.shields.io/badge/build-Maven-C71A36?logo=apachemaven&logoColor=white)
![JUnit 5](https://img.shields.io/badge/tests-JUnit%205-25A162?logo=junit5&logoColor=white)

## Overview

The app simulates the customer side of a bank: a new customer fills in personal, additional and account details, receives a generated card number and PIN, and then uses an ATM style screen for everyday transactions. All data lives in MySQL. Version 2 rebuilds the data layer for safety (parameterised SQL, hashed PINs, per-card ledgers, card lockout) and adds a Maven build, a schema script, tests and CI.

## Features

- **Account opening** in three steps: personal details, additional details (religion, category, income, education, occupation, PAN, Aadhaar), and account type plus services
- **Card issuing**: 16-digit card numbers with a valid Luhn check digit and random 4-digit PINs, both from `SecureRandom`
- **Login** with card number and PIN; the card is **locked after 3 wrong PINs**
- **Deposit** and **cash withdrawal** with an insufficient-balance check, limited to Rs 1,000,000 per transaction
- **Balance enquiry**
- **Mini statement**: the last 10 transactions with date, type and amount, plus the current balance
- **PIN change** with confirmation
- **Input validation** with clear messages: amounts, PIN format, email, date of birth (18 or older), Aadhaar, PAN, postal code

### Security

- Every query uses `PreparedStatement`, so SQL injection through any form field is not possible
- PINs are stored only as salted **PBKDF2-HMAC-SHA256** hashes (120,000 iterations) and compared in constant time
- Database credentials come from environment variables or a local `.env` file, never from source code
- Deposits and withdrawals run in a transaction that locks the card row, so the balance check and the debit cannot interleave with another withdrawal

## How it works

```mermaid
flowchart LR
    subgraph UI["Swing screens (bms.ui)"]
        L[Login] --> T[Transactions menu]
        L --> S1[Signup page 1] --> S2[Signup page 2] --> S3[Signup page 3]
        S3 --> D
        T --> D[Deposit]
        T --> W[Withdraw]
        T --> B[Balance enquiry]
        T --> M[Mini statement]
        T --> P[PIN change]
    end
    UI --> SVC["BankService (bms.core)\nvalidation, PIN hashing,\ntransactions"]
    SVC --> DB[(MySQL: signup, signup2,\nsignup3, login, bank)]
```

| Table | Purpose |
| --- | --- |
| `signup` | Page 1: name, father's name, date of birth, gender, email, marital status, address |
| `signup2` | Page 2: religion, category, income, education, occupation, PAN, Aadhaar |
| `signup3` | Page 3: account type, card number, selected services |
| `login` | Card number, PIN hash, failed-attempt counter, locked flag |
| `bank` | Ledger of deposits and withdrawals per card; the balance is the sum of this ledger |

## Tech stack

- Java 17+ and Swing (with [JCalendar](https://toedter.com/jcalendar/) for the date picker)
- MySQL 8 via MySQL Connector/J
- Maven (shaded runnable jar)
- JUnit 5 and H2 (MySQL mode) for tests
- GitHub Actions CI with a MySQL 8 service container

## Getting started

### Prerequisites

- JDK 17 or newer
- Maven 3.8+
- MySQL 8

### 1. Create the database

```bash
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS bms CHARACTER SET utf8mb4"
mysql -u root -p -e "CREATE USER 'bms_app'@'localhost' IDENTIFIED BY 'choose-a-password'; GRANT ALL ON bms.* TO 'bms_app'@'localhost';"
mysql -u bms_app -p bms < src/main/resources/db/schema.sql
```

The schema script is safe to run more than once.

### 2. Configure the connection

Copy `.env.example` to `.env` (it is git-ignored) and fill in your values, or export them as environment variables:

| Variable | Default | Description |
| --- | --- | --- |
| `DB_URL` | `jdbc:mysql://localhost:3306/bms` | JDBC URL of the database |
| `DB_USER` | `root` | Database user |
| `DB_PASSWORD` | empty | Database password |

Lookup order: JVM system property (`-DDB_PASSWORD=...`), then environment variable, then `.env` in the working directory.

### 3. Build and run

```bash
mvn package
java -jar target/bank-management-system-2.0.0.jar
```

## Usage

1. Click **SIGN UP** and complete the three pages of the application form.
2. On submit, note the card number and PIN shown once in the dialog. The PIN is stored only as a hash and cannot be displayed again.
3. Make a first deposit, then use the menu for withdrawals, balance enquiry, mini statement and PIN change.
4. **EXIT** logs out and returns to the login screen.

## Project structure

```
.
├── pom.xml
├── .env.example
├── .github/workflows/ci.yml
└── src
    ├── main
    │   ├── java/bms
    │   │   ├── core/      BankService, PinHasher, Validation, CardNumbers, Models
    │   │   ├── db/        Database (env config), ConnectionProvider
    │   │   └── ui/        App (entry point) and the Swing screens
    │   └── resources
    │       ├── db/schema.sql
    │       └── icons/     atm.jpg, logo.jpg, a.png
    └── test/java/bms      JUnit tests
```

## Tests

```bash
mvn test
```

- `PinHasherTest`, `ValidationTest`, `CardNumbersTest`, `DatabaseTest`: pure logic (hashing, amount parsing, Luhn, `.env` parsing)
- `BankServiceTest`: loads the real `schema.sql` into H2 in MySQL mode and covers account opening, login and lockout, deposits and withdrawals, insufficient funds, mini statement, PIN change, SQL-injection attempts and validation errors
- `MySqlIntegrationTest`: a full customer journey on real MySQL, enabled when `BMS_IT_DB_URL` is set:

```bash
BMS_IT_DB_URL=jdbc:mysql://localhost:3306/bms BMS_IT_DB_USER=bms_app BMS_IT_DB_PASSWORD=... mvn verify
```

CI runs all of the above, including the MySQL test against a MySQL 8 container.

## Screenshots

These screenshots are from the first version of the project.

**Login**

![Login](https://github.com/DevSurafel/swing-bank-management/assets/119774330/b2b5396b-960c-4eb2-b710-9d4f1ea83e64)

**Sign up**

![Sign up](https://github.com/DevSurafel/swing-bank-management/assets/119774330/2bad5b3d-fddd-4b65-8646-e05b25d1abb1)

**Dashboard**

![Dashboard](https://github.com/DevSurafel/swing-bank-management/assets/119774330/4a6cf7a8-4c77-492c-840a-4830714def47)

## Roadmap

- Fast cash buttons with preset amounts
- Admin screen to unlock cards and view customers
- Transfers between accounts
- Export the mini statement to CSV or PDF

## Acknowledgements

This project is based on the open-source [ATM-Simulator-System](https://github.com/kunaltyagi9/ATM-Simulator-System) by **Kunal Tyagi**. The Swing screens (login, three-page signup, transactions, deposit, withdrawal, PIN change, balance enquiry) and the images come from that project. The upstream repository does not include a license file.

### What's new in this version

- Maven build with a runnable shaded jar, standard project layout and classpath-loaded images
- `schema.sql` for all tables, with keys, foreign keys and checks
- Database credentials from environment variables or `.env` instead of source code
- All SQL rewritten with `PreparedStatement` in a single `BankService`
- PINs hashed with salted PBKDF2 instead of stored in plain text in three tables
- Ledger keyed by card number instead of PIN (previously, two customers with the same PIN shared one balance, and a PIN change rewrote other customers' records)
- Card lockout after 3 wrong PINs
- Transactional, row-locked withdrawals
- Input validation across all forms, with friendly error dialogs instead of silent failures
- Luhn-valid card numbers and `SecureRandom` PINs
- Mini statement screen
- JUnit 5 test suite (H2 and MySQL) and GitHub Actions CI

## References

- [Java SE documentation](https://docs.oracle.com/en/java/)
- [MySQL documentation](https://dev.mysql.com/doc/)
- [Swing tutorial (JavaTpoint)](https://www.javatpoint.com/java-swing)

## License

No license has been chosen for this repository yet, so all rights are reserved by default. See the acknowledgements for the upstream project.

## Author

**Surafel Diriba**

- GitHub: [@DevSurafel](https://github.com/DevSurafel)
- Portfolio: [devsurafel.github.io](https://devsurafel.github.io/?utm_source=swing-bank-management)
