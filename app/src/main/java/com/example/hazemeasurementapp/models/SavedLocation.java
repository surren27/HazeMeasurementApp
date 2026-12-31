package com.example.hazemeasurementapp.models;

public class SavedLocation {

    private String id;
    private String locationName;
    private String state;
    private Long createdAt;
    private Long updatedAt;

    public SavedLocation() {
        // Required for Firebase deserialization.
    }

    public SavedLocation(String locationName, String state) {
        this.locationName = locationName;
        this.state = state;
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = this.createdAt;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getLocationName() {
        return locationName;
    }

    public void setLocationName(String locationName) {
        this.locationName = locationName;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public Long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Long createdAt) {
        this.createdAt = createdAt;
    }

    public Long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Long updatedAt) {
        this.updatedAt = updatedAt;
    }
}