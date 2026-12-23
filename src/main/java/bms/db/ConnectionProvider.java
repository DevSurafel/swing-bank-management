package bms.db;

import java.sql.Connection;
import java.sql.SQLException;

/** Supplies JDBC connections. Lets tests swap MySQL for an in-memory H2 database. */
@FunctionalInterface
public interface ConnectionProvider {

    Connection getConnection() throws SQLException;
}
