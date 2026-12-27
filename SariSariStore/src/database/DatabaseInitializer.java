package database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class DatabaseInitializer {

    private static final String[] TABLES = {
        """
        CREATE TABLE IF NOT EXISTS products (
            product_id     INTEGER PRIMARY KEY,
            product_name   TEXT NOT NULL CHECK (length(trim(product_name)) > 0),
            category       TEXT NOT NULL
                           CHECK (category IN ('Food','Beverages','Household Items')),
            price          REAL NOT NULL CHECK (price >= 0),
            minimum_stock  INTEGER NOT NULL DEFAULT 5 CHECK (minimum_stock >= 0),
            volume         TEXT,
            household_type TEXT,
            is_active      INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0,1))
        )""",
        """
        CREATE TABLE IF NOT EXISTS product_batches (
            batch_id        INTEGER PRIMARY KEY AUTOINCREMENT,
            product_id      INTEGER NOT NULL,
            quantity        INTEGER NOT NULL CHECK (quantity >= 0),
            expiration_date TEXT,
            date_added      TEXT NOT NULL,
            status          TEXT NOT NULL DEFAULT 'ACTIVE'
                            CHECK (status IN ('ACTIVE','EXPIRED','REMOVED')),
            FOREIGN KEY (product_id) REFERENCES products(product_id)
        )""",
        """
        CREATE TABLE IF NOT EXISTS transactions (
            transaction_id   INTEGER PRIMARY KEY AUTOINCREMENT,
            transaction_date TEXT NOT NULL,
            total_amount     REAL NOT NULL CHECK (total_amount >= 0),
            amount_paid      REAL NOT NULL CHECK (amount_paid >= total_amount),
            change_amount    REAL NOT NULL CHECK (change_amount >= 0)
        )""",
        """
        CREATE TABLE IF NOT EXISTS transaction_items (
            item_id        INTEGER PRIMARY KEY AUTOINCREMENT,
            transaction_id INTEGER NOT NULL,
            product_id     INTEGER NOT NULL,
            batch_id       INTEGER,
            quantity       INTEGER NOT NULL CHECK (quantity > 0),
            unit_price     REAL NOT NULL CHECK (unit_price >= 0),
            subtotal       REAL NOT NULL CHECK (subtotal >= 0),
            FOREIGN KEY (transaction_id) REFERENCES transactions(transaction_id),
            FOREIGN KEY (product_id) REFERENCES products(product_id),
            FOREIGN KEY (batch_id) REFERENCES product_batches(batch_id)
        )"""
    };

    public static void initialize() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                for (String sql : TABLES) {
                    try (PreparedStatement ps = conn.prepareStatement(sql)) {
                        ps.executeUpdate();
                    }
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }
}
