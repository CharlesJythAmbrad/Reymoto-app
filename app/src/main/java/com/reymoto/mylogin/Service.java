package com.reymoto.mylogin;

public class Service {
    public int id; // 🔹 int
    public String name, price_range, description, duration, availability, warranty, engineer, image;

    public Service(int id, String name, String price_range, String description,
                   String duration, String availability, String warranty,
                   String engineer, String image) {
        this.id = id;
        this.name = name;
        this.price_range = price_range;
        this.description = description;
        this.duration = duration;
        this.availability = availability;
        this.warranty = warranty;
        this.engineer = engineer;
        this.image = image;
    }
}

