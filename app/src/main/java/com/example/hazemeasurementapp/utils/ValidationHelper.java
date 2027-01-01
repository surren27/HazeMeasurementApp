
package com.example.hazemeasurementapp.utils;

public final class ValidationHelper {

    private ValidationHelper() {
    }

    public static boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }

    // API validation (0-500)
    public static boolean isValidApiReading(String value) {
        if (isEmpty(value)) {
            return false;
        }

        try {
            int apiReading = Integer.parseInt(value.trim());
            return apiReading >= 0 && apiReading <= 500;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    // Compatible with Member 1's method name
    public static boolean isValidApiValue(String value) {
        return isValidApiReading(value);
    }

    public static String getApiValidationMessage(String value) {
        if (isEmpty(value)) {
            return "API reading is required.";
        }

        try {
            int apiReading = Integer.parseInt(value.trim());

            if (apiReading < 0 || apiReading > 500) {
                return "API reading must be between 0 and 500.";
            }

        } catch (NumberFormatException e) {
            return "API reading must be a whole number.";
        }

        return "";
    }

    // Decimal validation for PM2.5, PM10, temperature and humidity
    public static boolean isValidDouble(
            String input, double min, double max) {

        if (isEmpty(input)) {
            return false;
        }

        try {
            double value = Double.parseDouble(input.trim());
            return Double.isFinite(value)
                    && value >= min && value <= max;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    // Validate required measurement information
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

        return getApiValidationMessage(apiReading);
    }
}
