package com.example.leafymartclient.Model;

import java.io.Serializable;

public class PlantModel implements Serializable {
    private int id;
    private String name;
    private double price;
    private String category;
    private String imageUrl;
    private String description;
    private double available;
    private int peopleRates;
    private int sold;
    private boolean isFavorite;

    // Cart integration fields
    private int quantity;
    private int cartItemId;
    private int favoriteId;

    // Modify all constructors to use setAvailable()
    public PlantModel(int id, String name, double price, String category,
                      String imageUrl, String description, double available,
                      int peopleRates, int sold) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.category = category;
        this.imageUrl = imageUrl;
        this.description = description;
        setAvailable(available); // Using the safe setter
        this.peopleRates = peopleRates;
        this.sold = sold;
        this.isFavorite = false;
    }

    // Other constructors should also use setAvailable()
    public PlantModel(int id, String name, double price, double available,
                      int peopleRates, int sold, String imageUrl) {
        this(id, name, price, "", imageUrl, "", available, peopleRates, sold);
    }

    public PlantModel(int productId, String name, double price, String category,
                      String imageUrl, String description, double available, int sold) {
        this(productId, name, price, category, imageUrl, description, available, 0, sold);
    }

    // Enhanced getter and setter
    public double getAvailable() {
        // Ensure we never return invalid values
        if (Double.isInfinite(available)) return 0;
        return Double.isNaN(available) ? 0 : Math.max(0, available);
    }

    public void setAvailable(double available) {
        // Prevent any invalid values from being set
        this.available = Double.isNaN(available) || Double.isInfinite(available)
                ? 0
                : Math.max(0, available);
    }


    // Add a debug method
    public String debugStockInfo() {
        return String.format("ID: %d, Name: %s, Available: %f, Raw: %f",
                id, name, getAvailable(), available);
    }


    // Other getters and setters remain the same
    public int getId() { return id; }
    public String getName() { return name; }
    public double getPrice() { return price; }
    public String getCategory() { return category; }
    public String getImageUrl() { return imageUrl; }
    public String getDescription() { return description; }
    public int getPeopleRates() { return peopleRates; }
    public int getSold() { return sold; }
    public boolean isFavorite() { return isFavorite; }
    public int getQuantity() { return quantity; }
    public int getCartItemId() { return cartItemId; }
    public int getFavoriteId() { return favoriteId; }

    public void setId(int id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setPrice(double price) { this.price = price; }
    public void setCategory(String category) { this.category = category; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public void setDescription(String description) { this.description = description; }
    public void setPeopleRates(int peopleRates) { this.peopleRates = peopleRates; }
    public void setSold(int sold) { this.sold = sold; }
    public void setFavorite(boolean favorite) { isFavorite = favorite; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public void setCartItemId(int cartItemId) { this.cartItemId = cartItemId; }
    public void setFavoriteId(int favoriteId) { this.favoriteId = favoriteId; }

    @Override
    public String toString() {
        return "PlantModel{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", price=" + price +
                ", category='" + category + '\'' +
                ", imageUrl='" + imageUrl + '\'' +
                ", description='" + description + '\'' +
                ", available=" + getAvailable() + // Using safe getter
                ", peopleRates=" + peopleRates +
                ", sold=" + sold +
                ", isFavorite=" + isFavorite +
                ", quantity=" + quantity +
                ", cartItemId=" + cartItemId +
                '}';
    }
}