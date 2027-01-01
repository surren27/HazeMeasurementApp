package com.example.hazemeasurementapp.database;

import com.example.hazemeasurementapp.models.HazeMeasurement;
import com.example.hazemeasurementapp.models.SavedLocation;

import com.google.android.gms.tasks.Task;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

public class FirebaseHelper {

    private static final String DATABASE_URL =
            "https://hazemeasurementapp-default-rtdb.asia-southeast1.firebasedatabase.app";

    private static FirebaseHelper instance;

    private final DatabaseReference measurementsReference;
    private final DatabaseReference sensorEventsReference;
    private final DatabaseReference savedLocationsReference;

    private FirebaseHelper() {

        FirebaseDatabase database =
                FirebaseDatabase.getInstance(DATABASE_URL);

        measurementsReference =
                database.getReference("HazeMeasurements");

        sensorEventsReference =
                database.getReference("SensorEvents");

        savedLocationsReference =
                database.getReference("SavedLocations");
    }

    public static synchronized FirebaseHelper getInstance() {

        if (instance == null) {
            instance = new FirebaseHelper();
        }

        return instance;
    }

    // =========================================
    // HAZE MEASUREMENTS
    // =========================================

    // CREATE
    public Task<Void> addMeasurement(HazeMeasurement measurement) {

        DatabaseReference reference = measurementsReference.push();

        measurement.setRecordID(reference.getKey());

        long currentTime = System.currentTimeMillis();

        measurement.setCreatedAt(currentTime);
        measurement.setUpdatedAt(currentTime);

        return reference.setValue(measurement);
    }

    // READ ALL
    public DatabaseReference getAllMeasurements() {
        return measurementsReference;
    }

    // READ ONE
    public DatabaseReference getMeasurement(String recordID) {
        return measurementsReference.child(recordID);
    }

    // UPDATE
    public Task<Void> updateMeasurement(
            String recordID,
            HazeMeasurement measurement) {

        measurement.setRecordID(recordID);
        measurement.setUpdatedAt(System.currentTimeMillis());

        return measurementsReference
                .child(recordID)
                .setValue(measurement);
    }

    // DELETE
    public Task<Void> deleteMeasurement(String recordID) {

        return measurementsReference
                .child(recordID)
                .removeValue();
    }

    // =========================================
    // SAVED LOCATIONS
    // =========================================

    // CREATE
    public Task<Void> addSavedLocation(SavedLocation location) {

        DatabaseReference reference = savedLocationsReference.push();

        location.setId(reference.getKey());

        long currentTime = System.currentTimeMillis();

        location.setCreatedAt(currentTime);
        location.setUpdatedAt(currentTime);

        return reference.setValue(location);
    }

    // READ ALL
    public DatabaseReference getAllSavedLocations() {
        return savedLocationsReference;
    }

    // READ ONE
    public DatabaseReference getSavedLocation(String id) {
        return savedLocationsReference.child(id);
    }

    // UPDATE
    public Task<Void> updateSavedLocation(
            String id,
            SavedLocation location) {

        location.setId(id);
        location.setUpdatedAt(System.currentTimeMillis());

        return savedLocationsReference
                .child(id)
                .setValue(location);
    }

    // DELETE
    public Task<Void> deleteSavedLocation(String id) {

        return savedLocationsReference
                .child(id)
                .removeValue();
    }

    // =========================================
    // SENSOR EVENTS
    // =========================================

    public Task<Void> addSensorEvent(
            String sensorType,
            String eventDescription,
            Object sensorValue) {

        DatabaseReference reference = sensorEventsReference.push();

        Map<String, Object> data = new HashMap<>();

        data.put("eventID", reference.getKey());
        data.put("sensorType", sensorType);
        data.put("eventDescription", eventDescription);
        data.put("sensorValue", sensorValue);
        data.put("timestamp", System.currentTimeMillis());

        return reference.setValue(data);
    }

    public DatabaseReference getSensorEvents() {
        return sensorEventsReference;
    }
}
