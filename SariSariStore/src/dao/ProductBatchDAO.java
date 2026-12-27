package dao;

import database.DatabaseConnection;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import model.ProductBatch;

public class ProductBatchDAO {

    static void insert(Connection conn, int productId, int quantity, LocalDate expiration)
            throws SQLException {
        String sql = "INSERT INTO product_batches (product_id, quantity, expiration_date, date_added) "
                + "VALUES (?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            ps.setInt(2, quantity);
            ps.setString(3, expiration == null ? null : expiration.toString());
            ps.setString(4, LocalDate.now().toString());
            ps.executeUpdate();
        }
    }

    public void restock(int productId, int quantity, LocalDate expiration) throws SQLException {
        if (quantity <= 0) throw new IllegalArgumentException("Quantity must be at least 1.");
        if (expiration != null && expiration.isBefore(LocalDate.now()))
            throw new IllegalArgumentException("Cannot add stock that is already expired.");
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT 1 FROM products WHERE product_id=? AND is_active=1")) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalArgumentException("Product not found.");
            }
            insert(conn, productId, quantity, expiration);
        }
    }

    // All batches that still have pieces, earliest expiry first
    public List<ProductBatch> getAllWithStock() throws SQLException {
        String sql = "SELECT * FROM product_batches WHERE quantity > 0 AND status <> 'REMOVED' "
                + "ORDER BY expiration_date IS NULL, expiration_date, batch_id";
        List<ProductBatch> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String exp = rs.getString("expiration_date");
                list.add(new ProductBatch(rs.getInt("batch_id"), rs.getInt("product_id"),
                        rs.getInt("quantity"), exp == null ? null : LocalDate.parse(exp),
                        LocalDate.parse(rs.getString("date_added"))));
            }
        }
        return list;
    }

    public boolean updateExpirationDate(int batchId, LocalDate date) throws SQLException {
        String sql = "UPDATE product_batches SET expiration_date=?, status=? "
                + "WHERE batch_id=? AND status <> 'REMOVED'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, date == null ? null : date.toString());
            ps.setString(2, date != null && date.isBefore(LocalDate.now()) ? "EXPIRED" : "ACTIVE");
            ps.setInt(3, batchId);
            return ps.executeUpdate() == 1;
        }
    }

    // Run when the app starts and when the dashboard refreshes
    public int markExpired() throws SQLException {
        String sql = "UPDATE product_batches SET status='EXPIRED' "
                + "WHERE status='ACTIVE' AND expiration_date < ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, LocalDate.now().toString());
            return ps.executeUpdate();
        }
    }

    // The owner removes an expired batch; the record is kept
    public boolean removeExpired(int batchId) throws SQLException {
        String sql = "UPDATE product_batches SET status='REMOVED' WHERE batch_id=? AND status='EXPIRED'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, batchId);
            return ps.executeUpdate() == 1;
        }
    }
}
