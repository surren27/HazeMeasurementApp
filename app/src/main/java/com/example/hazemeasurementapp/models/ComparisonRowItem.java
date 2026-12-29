package com.example.hazemeasurementapp.models;

/**
 * Data model representing a single comparison row between two haze measurements
 * (used by ApiComparisonAdapter to display chronological or location-based deltas).
 */
public class ComparisonRowItem {

    private final HazeMeasurement firstRecord;
    private final HazeMeasurement secondRecord;
    private final String comparisonTitle;
    private final String comparisonSubtitle;
    private final int firstApi;
    private final int secondApi;
    private final int deltaApi;
    private final String statusTransition;

    public ComparisonRowItem(
            HazeMeasurement firstRecord,
            HazeMeasurement secondRecord,
            String comparisonTitle,
            String comparisonSubtitle,
            int firstApi,
            int secondApi,
            String statusTransition) {
        this.firstRecord = firstRecord;
        this.secondRecord = secondRecord;
        this.comparisonTitle = comparisonTitle;
        this.comparisonSubtitle = comparisonSubtitle;
        this.firstApi = firstApi;
        this.secondApi = secondApi;
        this.deltaApi = secondApi - firstApi;
        this.statusTransition = statusTransition;
    }

    public HazeMeasurement getFirstRecord() {
        return firstRecord;
    }

    public HazeMeasurement getSecondRecord() {
        return secondRecord;
    }

    public String getComparisonTitle() {
        return comparisonTitle;
    }

    public String getComparisonSubtitle() {
        return comparisonSubtitle;
    }

    public int getFirstApi() {
        return firstApi;
    }

    public int getSecondApi() {
        return secondApi;
    }

    public int getDeltaApi() {
        return deltaApi;
    }

    public String getStatusTransition() {
        return statusTransition;
    }
}
