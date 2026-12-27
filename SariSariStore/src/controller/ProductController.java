package controller;

import dao.ProductDAO;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import model.*;

public class ProductController {
    private final ProductDAO dao = new ProductDAO();

    public List<Product> search(String keyword) throws SQLException {
        return dao.search(keyword);
    }
 
    public void save(boolean isNew, String id, String name, String category, String price,
                     int stock, int minimum, String detail, String expiry) throws SQLException {
        int productId;
        double amount;
        LocalDate date;
        try {
            productId = Integer.parseInt(id.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Product ID must be a whole number.");
        }
        try {
            amount = Double.parseDouble(price.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Price must be a number.");
        }
        try {
            date = expiry.isBlank() ? null : LocalDate.parse(expiry.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Expiry date must look like 2027-01-31.");
        }

        Product p = switch (category) {
            case "Food" -> new FoodProduct(productId, name, amount, stock, date);
            case "Beverages" -> new BeverageProduct(productId, name, amount, stock, detail);
            default -> new HouseholdProduct(productId, name, amount, stock, detail);
        };
        p.setMinimumStock(minimum);

        if (isNew) dao.add(p, date);
        else if (!dao.update(p)) throw new IllegalArgumentException("Product not found.");
    }

    public void delete(int id) throws SQLException {
        dao.delete(id);
    }
}
