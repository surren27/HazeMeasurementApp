
package com.example.hazemeasurementapp.utils;

public final class ValidationHelper {

    private ValidationHelper() {
    }

    public static boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }

    public static boolean isValidApiReading(String value) {

        if (isEmpty(value)) {
            return false;
        }

        try {
            int apiReading = Integer.parseInt(value.trim());
            return apiReading >= 0;

        } catch (NumberFormatException e) {
            return false;
        }
    }

    public static String getApiValidationMessage(String value) {

        if (isEmpty(value)) {
            return "API reading is required.";
        }

        try {
            int apiReading = Integer.parseInt(value.trim());

            if (apiReading < 0) {
                return "API reading cannot be negative.";
            }

        } catch (NumberFormatException e) {
            return "API reading must be a whole number.";
        }

        return "";
    }

    public static String validateMeasurement(
            String location,
            String state,
            String date,
            String time,
            String apiReading) {

        if (isEmpty(location)) {
            return "Location is required.";
        }

        if (isEmpty(state)) {
            return "State is required.";
        }

        if (isEmpty(date)) {
            return "Date is required.";
        }

        if (isEmpty(time)) {
            return "Time is required.";
        }

        String apiMessage = getApiValidationMessage(apiReading);

        if (!apiMessage.isEmpty()) {
            return apiMessage;
        }

        return "";
    }
}
