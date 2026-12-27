package dao;

import database.DatabaseConnection;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import model.*;

public class ProductDAO {

    // Stock counts only active batches that are not expired
    private static final String SELECT = """
        SELECT p.*, COALESCE(SUM(b.quantity), 0) AS stock,
               MIN(CASE WHEN b.quantity > 0 THEN b.expiration_date END) AS nearest
        FROM products p
        LEFT JOIN product_batches b ON b.product_id = p.product_id
             AND b.status = 'ACTIVE'
             AND (b.expiration_date IS NULL OR b.expiration_date >= ?)
        WHERE p.is_active = 1
        """;

    // Saves the product and its first batch together
    public void add(Product p, LocalDate expiration) throws SQLException {
        if (expiration != null && expiration.isBefore(LocalDate.now()))
            throw new IllegalArgumentException("Cannot add stock that is already expired.");
        try (Connection conn = DatabaseConnection.getConnection()) {
            if (idExists(conn, p.getProductID()))
                throw new IllegalArgumentException("Product ID " + p.getProductID() + " is already used.");
            conn.setAutoCommit(false);
            try {
                String sql = "INSERT INTO products (product_name, category, price, minimum_stock, "
                        + "volume, household_type, product_id) VALUES (?,?,?,?,?,?,?)";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    fill(ps, p);
                    ps.executeUpdate();
                }
                if (p.getStockQuantity() > 0) {
                    ProductBatchDAO.insert(conn, p.getProductID(), p.getStockQuantity(), expiration);
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // Edits product details. Stock changes go through ProductBatchDAO.
    public boolean update(Product p) throws SQLException {
        String sql = "UPDATE products SET product_name=?, category=?, price=?, minimum_stock=?, "
                + "volume=?, household_type=? WHERE product_id=? AND is_active=1";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            fill(ps, p);
            return ps.executeUpdate() == 1;
        }
    }

    // Hides the product and removes its stock, but keeps sales history
    public boolean delete(int id) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement product = conn.prepareStatement(
                        "UPDATE products SET is_active=0 WHERE product_id=? AND is_active=1");
                 PreparedStatement batches = conn.prepareStatement(
                        "UPDATE product_batches SET status='REMOVED' WHERE product_id=?")) {
                product.setInt(1, id);
                batches.setInt(1, id);
                boolean found = product.executeUpdate() == 1;
                batches.executeUpdate();
                conn.commit();
                return found;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public List<Product> getAll() throws SQLException {
        return search("");
    }

    // Matches part of the name, or the exact ID
    public List<Product> search(String keyword) throws SQLException {
        String sql = SELECT + " AND (p.product_name LIKE ? OR CAST(p.product_id AS TEXT) = ?) "
                + "GROUP BY p.product_id ORDER BY p.product_name";
        List<Product> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, LocalDate.now().toString());
            ps.setString(2, "%" + keyword.trim() + "%");
            ps.setString(3, keyword.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(toProduct(rs));
            }
        }
        return list;
    }

    private boolean idExists(Connection conn, int id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM products WHERE product_id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private void fill(PreparedStatement ps, Product p) throws SQLException {
        ps.setString(1, p.getProductName());
        ps.setString(2, p.getCategory());
        ps.setDouble(3, p.getPrice());
        ps.setInt(4, p.getMinimumStock());
        ps.setString(5, p instanceof BeverageProduct b ? b.getVolume() : null);
        ps.setString(6, p instanceof HouseholdProduct h ? h.getHouseholdType() : null);
        ps.setInt(7, p.getProductID());
    }

    private Product toProduct(ResultSet rs) throws SQLException {
        int id = rs.getInt("product_id");
        String name = rs.getString("product_name");
        double price = rs.getDouble("price");
        int stock = rs.getInt("stock");
        String nearest = rs.getString("nearest");

        Product p = switch (rs.getString("category")) {
            case "Food" -> new FoodProduct(id, name, price, stock,
                    nearest == null ? null : LocalDate.parse(nearest));
            case "Beverages" -> new BeverageProduct(id, name, price, stock, rs.getString("volume"));
            default -> new HouseholdProduct(id, name, price, stock, rs.getString("household_type"));
        };
        p.setMinimumStock(rs.getInt("minimum_stock"));
        return p;
    }
}
