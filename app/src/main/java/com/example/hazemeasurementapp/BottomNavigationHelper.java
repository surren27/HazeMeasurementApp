package com.example.hazemeasurementapp;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

public final class BottomNavigationHelper {

    public enum Screen {
        HOME, ADD, HISTORY, REPORTS, SAVED
    }

    private BottomNavigationHelper() {
    }

    public static void setup(
            Activity activity,
            Screen currentScreen,
            Runnable refreshCurrent) {

        View home = activity.findViewById(R.id.navHome);
        View add = activity.findViewById(R.id.navAdd);
        View history = activity.findViewById(R.id.navHistory);
        View reports = activity.findViewById(R.id.navReports);

        if (home == null || add == null ||
                history == null || reports == null) {

            throw new IllegalStateException(
                    "The shared bottom navigation is missing."
            );
        }

        styleItem(activity, home, R.id.navHomeIcon,
                R.id.navHomeLabel, currentScreen == Screen.HOME);

        styleItem(activity, add, R.id.navAddIcon,
                R.id.navAddLabel, currentScreen == Screen.ADD);

        styleItem(activity, history, R.id.navHistoryIcon,
                R.id.navHistoryLabel, currentScreen == Screen.HISTORY);

        styleItem(activity, reports, R.id.navReportsIcon,
                R.id.navReportsLabel, currentScreen == Screen.REPORTS);

        home.setOnClickListener(v ->
                select(activity, currentScreen, Screen.HOME, refreshCurrent));

        add.setOnClickListener(v ->
                select(activity, currentScreen, Screen.ADD, refreshCurrent));

        history.setOnClickListener(v ->
                select(activity, currentScreen, Screen.HISTORY, refreshCurrent));

        reports.setOnClickListener(v ->
                select(activity, currentScreen, Screen.REPORTS, refreshCurrent));
    }

    private static void select(
            Activity activity,
            Screen current,
            Screen target,
            Runnable refreshCurrent) {

        if (current == target) {
            if (refreshCurrent != null) {
                refreshCurrent.run();
            }
            return;
        }

        navigate(activity, target);
    }

    public static void openScreen(Activity activity, Screen screen) {
        if (activity == null || screen == null) return;
        navigate(activity, screen);
    }

    public static void openHome(Activity activity) {
        if (activity instanceof MainActivity) return;
        navigate(activity, Screen.HOME);
    }

    private static void navigate(Activity activity, Screen target) {

        Class<?> destination;

        switch (target) {

            case ADD:
                destination = RecordHazeActivity.class;
                break;

            case HISTORY:
                destination = HazeHistoryActivity.class;
                break;

            case REPORTS:
                destination = com.example.hazemeasurementapp.activities
                        .HazeReportActivity.class;
                break;

            case SAVED:
                destination = SavedLocationsActivity.class;
                break;

            case HOME:
            default:
                destination = MainActivity.class;
                break;
        }

        Intent intent = new Intent(activity, destination);

        intent.addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP |
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
        );

        activity.startActivity(intent);
        activity.overridePendingTransition(0, 0);
    }

    private static void styleItem(
            Activity activity,
            View item,
            int iconId,
            int labelId,
            boolean selected) {

        int active = ContextCompat.getColor(
                activity, R.color.forest_teal);

        int inactive = ContextCompat.getColor(
                activity, R.color.light_text);

        int backgroundColor = selected
                ? ContextCompat.getColor(activity, R.color.teal_tint_bg)
                : Color.TRANSPARENT;

        GradientDrawable background = new GradientDrawable();
        background.setColor(backgroundColor);
        background.setCornerRadius(dp(activity, 14));

        item.setBackground(background);
        item.setSelected(selected);

        ImageView icon = item.findViewById(iconId);
        TextView label = item.findViewById(labelId);

        int tint = selected ? active : inactive;

        icon.setColorFilter(tint);
        label.setTextColor(tint);

        label.setTypeface(
                null,
                selected
                        ? android.graphics.Typeface.BOLD
                        : android.graphics.Typeface.NORMAL
        );
    }

    private static float dp(Activity activity, int value) {
        return value *
                activity.getResources().getDisplayMetrics().density;
    }
}
