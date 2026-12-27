import dao.*;
import database.*;
import java.io.File;
import java.sql.*;
import java.time.LocalDate;
import java.util.Map;
import model.*;

// Sample records for demonstrations. The old sarisari.db is kept as a backup.
public class DemoData {
    private static final ProductDAO products = new ProductDAO();
    private static final ProductBatchDAO batches = new ProductBatchDAO();

    // Run this file only when you want fresh sample records
    public static void main(String[] args) throws Exception {
        load();
        System.out.println("Demo data loaded.");
    }

    public static void load() throws Exception {
        File db = new File("sarisari.db");
        if (db.exists()) {
            File backup = new File("sarisari_backup_" + System.currentTimeMillis() + ".db");
            if (!db.renameTo(backup))
                throw new IllegalStateException("Close other copies of the app, then try again.");
        }
        DatabaseInitializer.initialize();

        // food(id, name, price, quantity, days until expiry)
        food(1, "Instant Noodles", 15, 10, 5);
        batches.restock(1, 15, LocalDate.now().plusDays(40)); // second batch for FEFO
        food(2, "Canned Sardines", 28, 30, 300);
        food(3, "Corned Beef", 45, 20, 240);
        food(4, "Sliced Bread", 65, 4, -2);
        food(5, "Pandesal", 5, 12, 0);
        food(6, "Eggs", 10, 24, 6);
        food(7, "Processed Cheese", 55, 6, 3);

        drink(8, "Soft Drinks", 20, 48, "290 ml", 150);
        drink(9, "Bottled Water", 15, 36, "500 ml", 365);
        drink(10, "3-in-1 Coffee", 12, 60, "28 g sachet", 200);
        drink(11, "Fresh Milk", 98, 3, "1 L", -4);
        drink(12, "Chocolate Milk", 25, 10, "236 ml", 2);
        drink(13, "Yogurt Drink", 22, 5, "100 ml", -1);

        household(14, "Dishwashing Liquid", 12, 25, "Cleaning", 5);
        household(15, "Laundry Powder", 14, 4, "Laundry", 10);
        household(16, "Bath Soap", 38, 15, "Personal Care", 5);
        household(17, "Candles", 8, 0, "Lighting", 5);
        household(18, "Matches", 3, 40, "Kitchen", 5);

        // sale(days ago, payment, product ID -> quantity), oldest first
        sale(35, 200, Map.of(8, 4, 2, 3));
        sale(10, 200, Map.of(3, 2, 10, 6));
        sale(3, 100, Map.of(9, 5, 18, 4));
        sale(1, 100, Map.of(14, 3, 16, 1));
        sale(0, 100, Map.of(8, 2, 2, 1));
        sale(0, 100, Map.of(10, 4, 9, 2));

        batches.markExpired();
    }

    private static void food(int id, String name, double price, int qty, int days) throws SQLException {
        save(new FoodProduct(id, name, price, qty, null), days);
    }

    private static void drink(int id, String name, double price, int qty, String size, int days)
            throws SQLException {
        save(new BeverageProduct(id, name, price, qty, size), days);
    }

    private static void household(int id, String name, double price, int qty, String type, int min)
            throws SQLException {
        Product p = new HouseholdProduct(id, name, price, qty, type);
        p.setMinimumStock(min);
        products.add(p, null);
    }

    // The app blocks adding expired stock, so add it first and then backdate it
    private static void save(Product p, int days) throws SQLException {
        LocalDate date = LocalDate.now().plusDays(days);
        products.add(p, days < 0 ? null : date);
        if (days < 0) {
            for (ProductBatch b : batches.getAllWithStock()) {
                if (b.getProductId() == p.getProductID()) batches.updateExpirationDate(b.getBatchId(), date);
            }
        }
    }

    private static void sale(int daysAgo, double paid, Map<Integer, Integer> cart) throws SQLException {
        Transaction t = new TransactionDAO().checkout(cart, paid);
        String date = LocalDate.now().minusDays(daysAgo) + "T10:30:00";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE transactions SET transaction_date=? WHERE transaction_id=?")) {
            ps.setString(1, date);
            ps.setInt(2, t.getTransactionId());
            ps.executeUpdate();
        }
    }
}
