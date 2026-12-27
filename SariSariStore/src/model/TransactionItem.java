package model;

public class TransactionItem {
    private final int productId;
    private final String productName;
    private final Integer batchId;
    private final int quantity;
    private final double unitPrice;

    public TransactionItem(int productId, String productName, Integer batchId,
                           int quantity, double unitPrice) {
        if (quantity <= 0) throw new IllegalArgumentException("Quantity must be at least 1.");
        if (unitPrice < 0) throw new IllegalArgumentException("Price cannot be negative.");
        this.productId = productId;
        this.productName = productName;
        this.batchId = batchId;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    public int getProductId() { return productId; }
    public String getProductName() { return productName; }
    public Integer getBatchId() { return batchId; }
    public int getQuantity() { return quantity; }
    public double getUnitPrice() { return unitPrice; }
    public double getSubtotal() { return Math.round(quantity * unitPrice * 100) / 100.0; }
}
