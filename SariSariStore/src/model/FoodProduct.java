package model;

import java.time.LocalDate;

public class FoodProduct extends Product {
    private LocalDate nearestExpirationDate; // null = no expiration date

    public FoodProduct(int id, String name, double price, int stock, LocalDate nearestExpirationDate) {
        super(id, name, price, stock);
        this.nearestExpirationDate = nearestExpirationDate;
    }

    public LocalDate getNearestExpirationDate() { return nearestExpirationDate; }
    public void setNearestExpirationDate(LocalDate date) { this.nearestExpirationDate = date; }

    @Override
    public String getCategory() { return "Food"; }

    @Override
    public String getDetails() {
        return nearestExpirationDate == null
                ? "No expiration date"
                : "Nearest expiry: " + nearestExpirationDate;
    }
}
