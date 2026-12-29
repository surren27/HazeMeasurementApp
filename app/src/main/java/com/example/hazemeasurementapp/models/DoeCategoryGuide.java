package com.example.hazemeasurementapp.models;

/**
 * Represents one official Malaysian Department of Environment (DOE) API category
 * for the reference RecyclerView in HazeRecommendationActivity.
 */
public class DoeCategoryGuide {

    private final String rangeLabel;
    private final String statusName;
    private final String officialRecommendation;
    private final String practicalTips;
    private final int minApi;
    private final int maxApi;
    private final int representativeApi;

    public DoeCategoryGuide(
            String rangeLabel,
            String statusName,
            String officialRecommendation,
            String practicalTips,
            int minApi,
            int maxApi,
            int representativeApi) {
        this.rangeLabel = rangeLabel;
        this.statusName = statusName;
        this.officialRecommendation = officialRecommendation;
        this.practicalTips = practicalTips;
        this.minApi = minApi;
        this.maxApi = maxApi;
        this.representativeApi = representativeApi;
    }

    public String getRangeLabel() {
        return rangeLabel;
    }

    public String getStatusName() {
        return statusName;
    }

    public String getOfficialRecommendation() {
        return officialRecommendation;
    }

    public String getPracticalTips() {
        return practicalTips;
    }

    public int getRepresentativeApi() {
        return representativeApi;
    }

    /**
     * Checks whether a given API reading falls within this DOE category range.
     */
    public boolean matchesApi(int apiReading) {
        if (apiReading < 0) {
            return false;
        }
        return apiReading >= minApi && apiReading <= maxApi;
    }
}
