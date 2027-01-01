
package com.example.hazemeasurementapp.models;

public class HazeMeasurement {

    private String recordID;
    private String locationName;
    private String state;
    private String date;
    private String time;

    private Integer apiReading;

    private Double pm25;
    private Double pm10;
    private Double temperatureC;
    private Double humidityPercent;

    private String hazeStatus;
    private String recommendation;

    private Double latitude;
    private Double longitude;

    private Double ambientLightLux;
    private Double atmosphericPressureHpa;

    private Long createdAt;
    private Long updatedAt;

    // Optional provenance fields for live DOE APIMS or manual/sample readings.
    private String apiSource;
    private String stationId;
    private String stationName;
    private String sourceTimestamp;

    // Required empty constructor for Firebase
    public HazeMeasurement() {
    }

    public HazeMeasurement(
            String locationName,
            String state,
            String date,
            String time,
            Integer apiReading,
            String hazeStatus,
            String recommendation
    ) {
        this.locationName = locationName;
        this.state = state;
        this.date = date;
        this.time = time;
        this.apiReading = apiReading;
        this.hazeStatus = hazeStatus;
        this.recommendation = recommendation;
    }

    public String getRecordID() {
        return recordID;
    }

    public void setRecordID(String recordID) {
        this.recordID = recordID;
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

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public Integer getApiReading() {
        return apiReading;
    }

    public void setApiReading(Integer apiReading) {
        this.apiReading = apiReading;
    }

    public Double getPm25() {
        return pm25;
    }

    public void setPm25(Double pm25) {
        this.pm25 = pm25;
    }

    public Double getPm10() {
        return pm10;
    }

    public void setPm10(Double pm10) {
        this.pm10 = pm10;
    }

    public Double getTemperatureC() {
        return temperatureC;
    }

    public void setTemperatureC(Double temperatureC) {
        this.temperatureC = temperatureC;
    }

    public Double getHumidityPercent() {
        return humidityPercent;
    }

    public void setHumidityPercent(Double humidityPercent) {
        this.humidityPercent = humidityPercent;
    }

    public String getHazeStatus() {
        return hazeStatus;
    }

    public void setHazeStatus(String hazeStatus) {
        this.hazeStatus = hazeStatus;
    }

    public String getRecommendation() {
        return recommendation;
    }

    public void setRecommendation(String recommendation) {
        this.recommendation = recommendation;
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

    public Double getAmbientLightLux() {
        return ambientLightLux;
    }

    public void setAmbientLightLux(Double ambientLightLux) {
        this.ambientLightLux = ambientLightLux;
    }

    public Double getAtmosphericPressureHpa() {
        return atmosphericPressureHpa;
    }

    public void setAtmosphericPressureHpa(Double atmosphericPressureHpa) {
        this.atmosphericPressureHpa = atmosphericPressureHpa;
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

    public String getApiSource() { return apiSource; }
    public void setApiSource(String apiSource) { this.apiSource = apiSource; }

    public String getStationId() { return stationId; }
    public void setStationId(String stationId) { this.stationId = stationId; }

    public String getStationName() { return stationName; }
    public void setStationName(String stationName) { this.stationName = stationName; }

    public String getSourceTimestamp() { return sourceTimestamp; }
    public void setSourceTimestamp(String sourceTimestamp) { this.sourceTimestamp = sourceTimestamp; }
}
