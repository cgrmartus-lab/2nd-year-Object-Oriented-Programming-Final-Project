package model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class ProductBatch {
    private final int batchId;
    private final int productId;
    private int quantity;
    private LocalDate expirationDate; // may be null
    private final LocalDate dateAdded;

    public ProductBatch(int batchId, int productId, int quantity,
                        LocalDate expirationDate, LocalDate dateAdded) {
        if (dateAdded == null) throw new IllegalArgumentException("Date added is required.");
        this.batchId = batchId;
        this.productId = productId;
        this.expirationDate = expirationDate;
        this.dateAdded = dateAdded;
        setQuantity(quantity);
    }

    public int getBatchId() { return batchId; }
    public int getProductId() { return productId; }
    public int getQuantity() { return quantity; }
    public LocalDate getExpirationDate() { return expirationDate; }
    public LocalDate getDateAdded() { return dateAdded; }

    public void setQuantity(int quantity) {
        if (quantity < 0) throw new IllegalArgumentException("Quantity cannot be negative.");
        this.quantity = quantity;
    }

    public void setExpirationDate(LocalDate date) { this.expirationDate = date; }

    // null when the batch has no expiration date
    public Long getDaysRemaining() {
        if (expirationDate == null) return null;
        return ChronoUnit.DAYS.between(LocalDate.now(), expirationDate);
    }

    public String getExpirationStatus() {
        Long days = getDaysRemaining();
        if (days == null || days > 7) return "NORMAL";
        if (days > 0) return "EXPIRING SOON";
        if (days == 0) return "EXPIRES TODAY";
        return "EXPIRED";
    }

    public boolean isSellable() {
        return quantity > 0 && !"EXPIRED".equals(getExpirationStatus());
    }
}
