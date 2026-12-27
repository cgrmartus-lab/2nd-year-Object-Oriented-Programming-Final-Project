package model;

public abstract class Product {
    private int productID;
    private String productName;
    private double price;
    private int stockQuantity;
    private int minimumStock = 5;

    protected Product(int productID, String productName, double price, int stockQuantity) {
        setProductID(productID);
        setProductName(productName);
        setPrice(price);
        setStockQuantity(stockQuantity);
    }

    // Each subclass gives its own answer (polymorphism)
    public abstract String getCategory();
    public abstract String getDetails();

    public String getStatus() {
        if (stockQuantity == 0) return "Out of Stock";
        if (stockQuantity <= minimumStock) return "Low Stock";
        return "In Stock";
    }

    public int getProductID() { return productID; }
    public String getProductName() { return productName; }
    public double getPrice() { return price; }
    public int getStockQuantity() { return stockQuantity; }
    public int getMinimumStock() { return minimumStock; }

    public void setProductID(int productID) {
        if (productID <= 0) throw new IllegalArgumentException("Product ID must be positive.");
        this.productID = productID;
    }

    public void setProductName(String productName) {
        if (productName == null || productName.isBlank())
            throw new IllegalArgumentException("Product name is required.");
        this.productName = productName.trim();
    }

    public void setPrice(double price) {
        if (!Double.isFinite(price) || price < 0)
            throw new IllegalArgumentException("Price must be zero or higher.");
        this.price = price;
    }

    public void setStockQuantity(int stockQuantity) {
        if (stockQuantity < 0) throw new IllegalArgumentException("Stock cannot be negative.");
        this.stockQuantity = stockQuantity;
    }

    public void setMinimumStock(int minimumStock) {
        if (minimumStock < 0) throw new IllegalArgumentException("Minimum stock cannot be negative.");
        this.minimumStock = minimumStock;
    }
}
