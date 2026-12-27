package dao;

import database.DatabaseConnection;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

public class ReportDAO {
    public record Stats(int products, int quantity, double todaySales,
                        int lowStock, int expiringSoon, int expired) {}

    public record Table(String[] columns, List<Object[]> rows) {}

    static Table query(String sql, String... params) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setString(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) {
                ResultSetMetaData meta = rs.getMetaData();
                String[] columns = new String[meta.getColumnCount()];
                for (int i = 0; i < columns.length; i++) columns[i] = meta.getColumnLabel(i + 1);
                List<Object[]> rows = new ArrayList<>();
                while (rs.next()) {
                    Object[] row = new Object[columns.length];
                    for (int i = 0; i < row.length; i++) row[i] = rs.getObject(i + 1);
                    rows.add(row);
                }
                return new Table(columns, rows);
            }
        }
    }

    // type: 0 daily, 1 monthly, 2 inventory, 3 low stock, 4 expiring, 5 expired
    public Table report(int type, LocalDate from, LocalDate to) throws SQLException {
        String today = LocalDate.now().toString();
        if (type <= 1) {
            int length = type == 0 ? 10 : 7;
            return query("SELECT substr(transaction_date,1," + length + ") AS \"Period\", "
                    + "COUNT(*) AS \"Transactions\", printf('%.2f', SUM(total_amount)) AS \"Total Sales\" "
                    + "FROM transactions WHERE substr(transaction_date,1,10) BETWEEN ? AND ? "
                    + "GROUP BY 1 ORDER BY 1", from.toString(), to.toString());
        }
        if (type <= 3) {
            return query("SELECT p.product_id AS \"ID\", p.product_name AS \"Name\", p.category AS \"Category\", "
                    + "printf('%.2f', p.price) AS \"Price\", COALESCE(SUM(b.quantity),0) AS \"Available\", "
                    + "p.minimum_stock AS \"Minimum\" FROM products p LEFT JOIN product_batches b "
                    + "ON b.product_id=p.product_id AND b.status='ACTIVE' "
                    + "AND (b.expiration_date IS NULL OR b.expiration_date >= ?) "
                    + "WHERE p.is_active=1 GROUP BY p.product_id "
                    + (type == 3 ? "HAVING COALESCE(SUM(b.quantity),0) <= p.minimum_stock " : "")
                    + "ORDER BY p.product_name", today);
        }
        String base = "SELECT p.product_name AS \"Product\", b.batch_id AS \"Batch ID\", "
                + "b.quantity AS \"Quantity\", b.expiration_date AS \"Expiration Date\" "
                + "FROM product_batches b JOIN products p ON p.product_id=b.product_id WHERE b.quantity>0 ";
        if (type == 4) {
            return query(base + "AND b.status='ACTIVE' AND b.expiration_date BETWEEN ? AND ? "
                    + "ORDER BY b.expiration_date", today, LocalDate.now().plusDays(7).toString());
        }
        return query(base + "AND b.status='EXPIRED' ORDER BY b.expiration_date");
    }

    private static final String GOOD_BATCH =
            "status='ACTIVE' AND (expiration_date IS NULL OR expiration_date >= ?)";

    public Stats getDashboardStats() throws SQLException {
        String today = LocalDate.now().toString();
        String week = LocalDate.now().plusDays(7).toString();
        try (Connection c = DatabaseConnection.getConnection()) {
            return new Stats(
                (int) value(c, "SELECT COUNT(*) FROM products WHERE is_active=1"),
                (int) value(c, "SELECT COALESCE(SUM(quantity),0) FROM product_batches WHERE " + GOOD_BATCH, today),
                value(c, "SELECT COALESCE(SUM(total_amount),0) FROM transactions "
                        + "WHERE substr(transaction_date,1,10)=?", today),
                (int) value(c, "SELECT COUNT(*) FROM products p WHERE is_active=1 AND "
                        + "(SELECT COALESCE(SUM(quantity),0) FROM product_batches b "
                        + "WHERE b.product_id=p.product_id AND " + GOOD_BATCH + ") <= minimum_stock", today),
                (int) value(c, "SELECT COUNT(DISTINCT product_id) FROM product_batches WHERE quantity>0 "
                        + "AND status='ACTIVE' AND expiration_date BETWEEN ? AND ?", today, week),
                (int) value(c, "SELECT COUNT(DISTINCT product_id) FROM product_batches "
                        + "WHERE quantity>0 AND status='EXPIRED'"));
        }
    }

    private double value(Connection c, String sql, String... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setString(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getDouble(1);
            }
        }
    }
}
