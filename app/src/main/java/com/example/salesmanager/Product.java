package com.example.salesmanager;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

//@Entity pour indiquer que cette classe est une entité de base de données
@Entity(tableName = "products")
public class Product {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public String name;
    public double price;
    public String barcode;
    public int stock;
    public String imagePath;

    public Product() {
    }

    @Ignore
    public Product(String name, double price, String barcode, int stock) {
        this.name = name;
        this.price = price;
        this.barcode = barcode;
        this.stock = stock;
    }

    @Ignore
    public Product(String name, double price, String barcode, int stock, String imagePath) {
        this.name = name;
        this.price = price;
        this.barcode = barcode;
        this.stock = stock;
        this.imagePath = imagePath;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public double getPrice() {
        return price;
    }

    public String getBarcode() {
        return barcode;
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public void setId(int id) {
        this.id = id;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public void setBarcode(String barcode) {
        this.barcode = barcode;
    }
}
