package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseConnection {
    private static final String URL = "jdbc:sqlite:sarisari.db";

    // Every connection gets foreign keys turned on. Close it with try-with-resources.
    public static Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(System.getProperty("db.url", URL));
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
        } catch (SQLException e) {
            conn.close();
            throw e;
        }
        return conn;
    }
}
