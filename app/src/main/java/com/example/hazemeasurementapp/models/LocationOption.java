package com.example.hazemeasurementapp.models;

public class LocationOption {

    private String locationName;
    private String state;
    private Double latitude;
    private Double longitude;
    private String stationId;
    private String stationName;
    private Integer apiReading;
    private String apiStatus;
    private String sourceTimestamp;
    private boolean liveData;

    public LocationOption() {
    }

    // Manual/sample location without a verified monitoring-station coordinate.
    public LocationOption(String locationName, String state) {
        this.locationName = locationName;
        this.state = state;
        this.latitude = null;
        this.longitude = null;
        this.liveData = false;
    }

    // Existing constructor retained for compatibility with earlier project code.
    public LocationOption(String locationName, String state, Double latitude, Double longitude) {
        this.locationName = locationName;
        this.state = state;
        this.latitude = latitude;
        this.longitude = longitude;
        this.liveData = false;
    }

    public LocationOption(String locationName, String state,
                          Double latitude, Double longitude,
                          String stationId, String stationName,
                          Integer apiReading, String apiStatus,
                          String sourceTimestamp, boolean liveData) {
        this.locationName = locationName;
        this.state = state;
        this.latitude = latitude;
        this.longitude = longitude;
        this.stationId = stationId;
        this.stationName = stationName;
        this.apiReading = apiReading;
        this.apiStatus = apiStatus;
        this.sourceTimestamp = sourceTimestamp;
        this.liveData = liveData;
    }

    public String getLocationName() { return locationName; }
    public void setLocationName(String locationName) { this.locationName = locationName; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public String getStationId() { return stationId; }
    public void setStationId(String stationId) { this.stationId = stationId; }

    public String getStationName() { return stationName; }
    public void setStationName(String stationName) { this.stationName = stationName; }

    public Integer getApiReading() { return apiReading; }
    public void setApiReading(Integer apiReading) { this.apiReading = apiReading; }

    public String getApiStatus() { return apiStatus; }
    public void setApiStatus(String apiStatus) { this.apiStatus = apiStatus; }

    public String getSourceTimestamp() { return sourceTimestamp; }
    public void setSourceTimestamp(String sourceTimestamp) { this.sourceTimestamp = sourceTimestamp; }

    public boolean isLiveData() { return liveData; }
    public void setLiveData(boolean liveData) { this.liveData = liveData; }

    public String getDisplayName() {
        return locationName + ", " + state;
    }

    public boolean hasVerifiedCoordinates() {
        return latitude != null && longitude != null;
    }
}
