package controller;

import dao.ProductBatchDAO;
import dao.ProductDAO;
import dao.ReportDAO;
import dao.TransactionDAO;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;
import model.*;

public class SalesController {
    public record CartLine(Product product, int quantity) {
        public double subtotal() { return product.getPrice() * quantity; }
    }

    private final Map<Integer, CartLine> cart = new LinkedHashMap<>();

    public List<Product> search(String keyword) throws SQLException {
        new ProductBatchDAO().markExpired();
        return new ProductDAO().search(keyword);
    }

    public void addToCart(Product p, int quantity) {
        CartLine old = cart.get(p.getProductID());
        int total = quantity + (old == null ? 0 : old.quantity());
        if (quantity <= 0) throw new IllegalArgumentException("Quantity must be at least 1.");
        if (total > p.getStockQuantity())
            throw new IllegalArgumentException("Only " + p.getStockQuantity() + " available.");
        cart.put(p.getProductID(), new CartLine(p, total));
    }

    public void remove(int productId) { cart.remove(productId); }

    public List<CartLine> getCart() { return new ArrayList<>(cart.values()); }

    public double getTotal() {
        double total = 0;
        for (CartLine line : cart.values()) total += line.subtotal();
        return Math.round(total * 100) / 100.0;
    }

    public Transaction checkout(String payment) throws SQLException {
        double paid;
        try {
            paid = Double.parseDouble(payment.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Enter the payment as a number.");
        }
        Map<Integer, Integer> quantities = new LinkedHashMap<>();
        cart.forEach((id, line) -> quantities.put(id, line.quantity()));
        Transaction sale = new TransactionDAO().checkout(quantities, paid);
        cart.clear(); // only after a successful save
        return sale;
    }

    public ReportDAO.Table history(String keyword) throws SQLException {
        return new TransactionDAO().history(keyword);
    }

    public ReportDAO.Table details(int id) throws SQLException {
        return new TransactionDAO().details(id);
    }

    public ReportDAO.Table report(int type, String from, String to) throws SQLException {
        LocalDate start, end;
        try {
            start = LocalDate.parse(from.trim());
            end = LocalDate.parse(to.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Dates must look like 2026-12-31.");
        }
        if (start.isAfter(end)) throw new IllegalArgumentException("'From' must not be after 'To'.");
        new ProductBatchDAO().markExpired();
        return new ReportDAO().report(type, start, end);
    }
}
