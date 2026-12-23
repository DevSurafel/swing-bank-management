package bms.db;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Opens JDBC connections using settings from the environment.
 *
 * <p>Each setting is read from (first match wins): a JVM system property ({@code -DDB_URL=...}),
 * an environment variable, then a {@code .env} file in the working directory. Credentials are
 * never hard-coded in source.
 *
 * <ul>
 *   <li>{@code DB_URL} default {@code jdbc:mysql://localhost:3306/bms}</li>
 *   <li>{@code DB_USER} default {@code root}</li>
 *   <li>{@code DB_PASSWORD} default empty</li>
 * </ul>
 */
public final class Database implements ConnectionProvider {

    public static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/bms";

    private final String url;
    private final String user;
    private final String password;

    public Database(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    /** Builds a {@link Database} from system properties, environment variables and {@code .env}. */
    public static Database fromEnvironment() {
        Map<String, String> dotenv = readDotEnv(Path.of(".env"));
        return new Database(
                setting("DB_URL", DEFAULT_URL, dotenv),
                setting("DB_USER", "root", dotenv),
                setting("DB_PASSWORD", "", dotenv));
    }

    @Override
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    public String url() {
        return url;
    }

    static String setting(String key, String fallback, Map<String, String> dotenv) {
        String v = System.getProperty(key);
        if (v == null) {
            v = System.getenv(key);
        }
        if (v == null) {
            v = dotenv.get(key);
        }
        return v == null ? fallback : v;
    }

    /** Minimal KEY=VALUE parser; ignores blank lines, comments and surrounding quotes. */
    static Map<String, String> readDotEnv(Path file) {
        Map<String, String> values = new HashMap<>();
        if (!Files.isRegularFile(file)) {
            return values;
        }
        try {
            List<String> lines = Files.readAllLines(file);
            for (String line : lines) {
                String t = line.trim();
                if (t.isEmpty() || t.startsWith("#") || !t.contains("=")) {
                    continue;
                }
                int eq = t.indexOf('=');
                String key = t.substring(0, eq).trim();
                String val = t.substring(eq + 1).trim();
                if (val.length() >= 2
                        && ((val.startsWith("\"") && val.endsWith("\""))
                                || (val.startsWith("'") && val.endsWith("'")))) {
                    val = val.substring(1, val.length() - 1);
                }
                values.put(key, val);
            }
        } catch (IOException e) {
            System.err.println("Could not read .env: " + e.getMessage());
        }
        return values;
    }
}
