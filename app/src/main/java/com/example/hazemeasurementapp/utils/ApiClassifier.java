
package com.example.hazemeasurementapp.utils;

import com.example.hazemeasurementapp.R;

public final class ApiClassifier {

    private ApiClassifier() {
        // Prevent object creation for this utility class.
    }

    public static String getHazeStatus(int apiReading) {

        if (apiReading < 0) {
            return "Invalid";
        } else if (apiReading <= 50) {
            return "Good";
        } else if (apiReading <= 100) {
            return "Moderate";
        } else if (apiReading <= 200) {
            return "Unhealthy";
        } else if (apiReading <= 300) {
            return "Very Unhealthy";
        } else {
            return "Hazardous";
        }
    }

    public static String getRecommendation(int apiReading) {

        if (apiReading < 0) {
            return "Please enter a valid API reading.";
        } else if (apiReading <= 50) {
            return "Air quality is good. Outdoor activities can continue as usual.";
        } else if (apiReading <= 100) {
            return "Air quality is moderate. Unusually sensitive individuals should consider reducing prolonged outdoor exertion.";
        } else if (apiReading <= 200) {
            return "Reduce prolonged outdoor activities. Sensitive individuals should limit outdoor exposure.";
        } else if (apiReading <= 300) {
            return "Avoid prolonged outdoor activities. Sensitive individuals should remain indoors where possible.";
        } else {
            return "Avoid outdoor physical activities. Stay indoors where possible and follow official health advisories.";
        }
    }

    public static int getStatusColor(int apiReading) {

        if (apiReading < 0) {
            return R.color.api_invalid;
        } else if (apiReading <= 50) {
            return R.color.api_good;
        } else if (apiReading <= 100) {
            return R.color.api_moderate;
        } else if (apiReading <= 200) {
            return R.color.api_unhealthy;
        } else if (apiReading <= 300) {
            return R.color.api_very_unhealthy;
        } else {
            return R.color.api_hazardous;
        }
    }
}

