package model;

public class BeverageProduct extends Product {
    private String volume;

    public BeverageProduct(int id, String name, double price, int stock, String volume) {
        super(id, name, price, stock);
        setVolume(volume);
    }

    public String getVolume() { return volume; }

    public void setVolume(String volume) {
        if (volume == null || volume.isBlank())
            throw new IllegalArgumentException("Volume or size is required.");
        this.volume = volume.trim();
    }

    @Override
    public String getCategory() { return "Beverages"; }

    @Override
    public String getDetails() { return "Size: " + volume; }
}
