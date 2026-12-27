package dao;

import database.DatabaseConnection;
import java.sql.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import model.*;

public class TransactionDAO {

    // cart = product ID -> quantity. Everything is saved, or nothing is.
    public Transaction checkout(Map<Integer, Integer> cart, double paid) throws SQLException {
        if (cart.isEmpty()) throw new IllegalArgumentException("The cart is empty.");
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Transaction sale = new Transaction();
                for (Map.Entry<Integer, Integer> line : cart.entrySet()) {
                    takeStock(conn, sale, line.getKey(), line.getValue());
                }
                sale.pay(paid); // throws if payment is not enough
                save(conn, sale);
                conn.commit();
                return sale;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // FEFO: use the batch that expires first; batches with no date are used last
    private void takeStock(Connection conn, Transaction sale, int productId, int needed)
            throws SQLException {
        String sql = """
            SELECT b.batch_id, b.quantity, p.product_name, p.price
            FROM product_batches b JOIN products p ON p.product_id = b.product_id
            WHERE b.product_id = ? AND p.is_active = 1 AND b.status = 'ACTIVE' AND b.quantity > 0
              AND (b.expiration_date IS NULL OR b.expiration_date >= ?)
            ORDER BY b.expiration_date IS NULL, b.expiration_date, b.batch_id
            """;
        try (PreparedStatement select = conn.prepareStatement(sql);
             PreparedStatement update = conn.prepareStatement(
                     "UPDATE product_batches SET quantity = quantity - ? WHERE batch_id = ?")) {
            select.setInt(1, productId);
            select.setString(2, LocalDate.now().toString());
            try (ResultSet rs = select.executeQuery()) {
                while (needed > 0 && rs.next()) {
                    int take = Math.min(needed, rs.getInt("quantity"));
                    int batchId = rs.getInt("batch_id");
                    sale.addItem(new TransactionItem(productId, rs.getString("product_name"),
                            batchId, take, rs.getDouble("price")));
                    update.setInt(1, take);
                    update.setInt(2, batchId);
                    update.executeUpdate();
                    needed -= take;
                }
            }
        }
        if (needed > 0)
            throw new IllegalArgumentException("Not enough stock for product ID " + productId + ".");
    }

    private void save(Connection conn, Transaction sale) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("INSERT INTO transactions "
                + "(transaction_date, total_amount, amount_paid, change_amount) VALUES (?,?,?,?)")) {
            ps.setString(1, sale.getDate().truncatedTo(ChronoUnit.SECONDS).toString());
            ps.setDouble(2, sale.getTotalAmount());
            ps.setDouble(3, sale.getAmountPaid());
            ps.setDouble(4, sale.getChangeAmount());
            ps.executeUpdate();
        }
        try (PreparedStatement ps = conn.prepareStatement("SELECT last_insert_rowid()");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            sale.setTransactionId(rs.getInt(1));
        }
        try (PreparedStatement ps = conn.prepareStatement("INSERT INTO transaction_items "
                + "(transaction_id, product_id, batch_id, quantity, unit_price, subtotal) "
                + "VALUES (?,?,?,?,?,?)")) {
            for (TransactionItem item : sale.getItems()) {
                ps.setInt(1, sale.getTransactionId());
                ps.setInt(2, item.getProductId());
                ps.setInt(3, item.getBatchId());
                ps.setInt(4, item.getQuantity());
                ps.setDouble(5, item.getUnitPrice());
                ps.setDouble(6, item.getSubtotal());
                ps.executeUpdate();
            }
        }
    }

    // Keyword: transaction ID, date (2026-12 or 2026-12-23) or product name
    public ReportDAO.Table history(String keyword) throws SQLException {
        String k = keyword.trim();
        String sql = """
            SELECT t.transaction_id AS "ID", replace(t.transaction_date,'T',' ') AS "Date",
                   group_concat(p.product_name || ' x' || i.quantity, ', ') AS "Products",
                   SUM(i.quantity) AS "Quantity", printf('%.2f', t.total_amount) AS "Total",
                   printf('%.2f', t.amount_paid) AS "Paid", printf('%.2f', t.change_amount) AS "Change"
            FROM transactions t
            JOIN transaction_items i ON i.transaction_id = t.transaction_id
            JOIN products p ON p.product_id = i.product_id
            WHERE ? = '' OR CAST(t.transaction_id AS TEXT) = ? OR t.transaction_date LIKE ?
               OR EXISTS (SELECT 1 FROM transaction_items x JOIN products y ON y.product_id = x.product_id
                          WHERE x.transaction_id = t.transaction_id AND y.product_name LIKE ?)
            GROUP BY t.transaction_id ORDER BY t.transaction_id DESC
            """;
        return ReportDAO.query(sql, k, k, k + "%", "%" + k + "%");
    }

    public ReportDAO.Table details(int id) throws SQLException {
        return ReportDAO.query("SELECT p.product_name AS \"Product\", i.batch_id AS \"Batch\", "
                + "i.quantity AS \"Qty\", printf('%.2f', i.unit_price) AS \"Price\", "
                + "printf('%.2f', i.subtotal) AS \"Subtotal\" FROM transaction_items i "
                + "JOIN products p ON p.product_id=i.product_id WHERE i.transaction_id=?", String.valueOf(id));
    }
}
