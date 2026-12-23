package bms.ui;

import bms.core.CardNumbers;
import bms.core.Models.Transaction;
import java.awt.*;
import java.awt.event.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.*;

/** Shows the last 10 transactions and the current balance for the logged-in card. */
class MiniStatement extends JFrame implements ActionListener {

    private static final int ROWS = 10;
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");

    JButton b1;
    String cardno;

    MiniStatement(String cardno) {
        this.cardno = cardno;
        setTitle("Mini Statement");
        setLayout(null);
        getContentPane().setBackground(Color.WHITE);

        JLabel bank = new JLabel("MINI STATEMENT", SwingConstants.CENTER);
        bank.setFont(new Font("System", Font.BOLD, 18));
        bank.setBounds(20, 20, 400, 25);
        add(bank);

        JLabel card = new JLabel("Card Number: " + CardNumbers.mask(cardno), SwingConstants.CENTER);
        card.setBounds(20, 55, 400, 20);
        add(card);

        JTextArea rows = new JTextArea();
        rows.setEditable(false);
        rows.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        JScrollPane scroll = new JScrollPane(rows);
        scroll.setBounds(20, 90, 400, 330);
        add(scroll);

        JLabel balance = new JLabel();
        balance.setFont(new Font("System", Font.BOLD, 14));
        balance.setBounds(20, 430, 400, 25);
        add(balance);

        try {
            List<Transaction> txns = Ui.service().miniStatement(cardno, ROWS);
            StringBuilder sb = new StringBuilder();
            if (txns.isEmpty()) {
                sb.append("No transactions yet.");
            }
            for (Transaction t : txns) {
                sb.append(String.format("%-18s %-11s %,12d%n", t.date().format(FMT), t.mode(), t.amount()));
            }
            rows.setText(sb.toString());
            balance.setText(String.format("Current balance: Rs %,d", Ui.service().balance(cardno)));
        } catch (Exception e) {
            rows.setText("Statement unavailable.");
            Ui.error(this, e);
        }

        b1 = new JButton("BACK");
        b1.setBounds(320, 470, 100, 30);
        b1.addActionListener(this);
        add(b1);

        setSize(460, 560);
        setLocationRelativeTo(null);
        setVisible(true);
    }

    public void actionPerformed(ActionEvent ae) {
        dispose();
        new Transactions(cardno).setVisible(true);
    }
}
