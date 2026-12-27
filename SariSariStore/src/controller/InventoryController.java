package controller;

import dao.ProductBatchDAO;
import dao.ProductDAO;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;
import model.*;

public class InventoryController {
    private final ProductDAO products = new ProductDAO();
    private final ProductBatchDAO batches = new ProductBatchDAO();

    public List<Product> getProducts() throws SQLException {
        return products.getAll();
    }

    // Marks expired batches first, then returns batches that still have pieces
    public List<ProductBatch> getBatches() throws SQLException {
        batches.markExpired();
        return batches.getAllWithStock();
    }

    public void restock(int productId, int quantity, String expiry) throws SQLException {
        batches.restock(productId, quantity, parseDate(expiry));
    }

    public void setMinimum(Product p, int minimum) throws SQLException {
        p.setMinimumStock(minimum);
        products.update(p);
    }

    public void updateExpiry(int batchId, String expiry) throws SQLException {
        batches.updateExpirationDate(batchId, parseDate(expiry));
    }

    public boolean removeExpired(int batchId) throws SQLException {
        return batches.removeExpired(batchId);
    }

    // Blank means no expiration date
    private LocalDate parseDate(String text) {
        if (text.isBlank()) return null;
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Expiry date must look like 2027-01-31.");
        }
    }
}
