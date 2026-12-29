package com.example.hazemeasurementapp.models;

@SuppressWarnings("unused")
public class LocationOption {

    private String locationName;
    private String state;
    private Double latitude;
    private Double longitude;

    public LocationOption() {
    }

    // For manual locations without verified coordinates (keeps lat/lng null)
    public LocationOption(String locationName, String state) {
        this.locationName = locationName;
        this.state = state;
        this.latitude = null;
        this.longitude = null;
    }

    // Only use when verified coordinates are provided
    public LocationOption(String locationName, String state, Double latitude, Double longitude) {
        this.locationName = locationName;
        this.state = state;
        this.latitude = latitude;
        this.longitude = longitude;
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

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    public String getDisplayName() {
        return locationName + ", " + state;
    }

    public boolean hasVerifiedCoordinates() {
        return latitude != null && longitude != null;
    }
}
