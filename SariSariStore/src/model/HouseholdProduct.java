package model;

public class HouseholdProduct extends Product {
    private String householdType;

    public HouseholdProduct(int id, String name, double price, int stock, String householdType) {
        super(id, name, price, stock);
        setHouseholdType(householdType);
    }

    public String getHouseholdType() { return householdType; }

    public void setHouseholdType(String householdType) {
        if (householdType == null || householdType.isBlank())
            throw new IllegalArgumentException("Household product type is required.");
        this.householdType = householdType.trim();
    }

    @Override
    public String getCategory() { return "Household Items"; }

    @Override
    public String getDetails() { return "Type: " + householdType; }
}
