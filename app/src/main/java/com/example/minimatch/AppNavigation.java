package com.example.minimatch;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ImageView;
import android.widget.TextView;

/** Shared five-destination navigation used by the app's content screens. */
public final class AppNavigation {
    public static final String PREFS = "dogmatch_ui";
    public static final String ACTIVE_BREEDING_MODE = "breeding_mode_active";
    private static final int ACCENT = Color.rgb(232, 112, 66);
    private static final int DARK = Color.rgb(66, 56, 49);
    private static final int MUTED = Color.rgb(142, 126, 115);

    private AppNavigation() { }

    public static boolean isBreedingMode(Activity activity) {
        return activity.getSharedPreferences(PREFS, Activity.MODE_PRIVATE)
                .getBoolean(ACTIVE_BREEDING_MODE, false);
    }

    public static LinearLayout create(Activity activity, String selected) {
        LinearLayout bar = new LinearLayout(activity);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER);
        bar.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        bar.setPadding(dp(activity, 8), dp(activity, 7), dp(activity, 8), dp(activity, 7));
        bar.setBackground(round(Color.rgb(255, 250, 244), dp(activity, 22), Color.rgb(246, 220, 199)));
        bar.setElevation(dp(activity, 5));

        boolean breeding = isBreedingMode(activity);
        addDestination(activity, bar, "home", R.drawable.ic_nav_home, "בית", HomeActivity.class, selected);
        if (!breeding) {
            addDestination(activity, bar, "spots", R.drawable.ic_nav_spot, "מקומות", SpotsActivity.class, selected);
            addDestination(activity, bar, "matches", R.drawable.ic_nav_matches, "התאמות", MatchesActivity.class, selected);
        }
        addDestination(activity, bar, "chats", R.drawable.ic_nav_chat, "הודעות", ChatsActivity.class, selected);
        addDestination(activity, bar, "profile", R.drawable.ic_nav_profile, "פרופיל", ProfileActivity.class, selected);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(activity, 66));
        params.setMargins(dp(activity, 10), dp(activity, 5), dp(activity, 10), dp(activity, 8));
        bar.setLayoutParams(params);
        return bar;
    }

    private static void addDestination(Activity activity, LinearLayout bar, String id,
                                       int iconResource, String label, Class<?> screen, String selected) {
        boolean active = id.equals(selected) || ("spots".equals(id) && "events".equals(selected));
        LinearLayout item = new LinearLayout(activity);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        item.setPadding(dp(activity, 2), dp(activity, 2), dp(activity, 2), dp(activity, 1));
        item.setContentDescription(label);
        item.setClickable(true);
        item.setFocusable(true);

        ImageView icon = new ImageView(activity);
        icon.setImageResource(iconResource);
        icon.setImageTintList(android.content.res.ColorStateList.valueOf(active ? ACCENT : MUTED));
        icon.setPadding(dp(activity, 8), dp(activity, 7), dp(activity, 8), dp(activity, 7));
        icon.setBackground(active ? round(Color.rgb(255, 236, 222), dp(activity, 12), Color.TRANSPARENT) : null);
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(activity, 38), dp(activity, 34));
        item.addView(icon, iconParams);

        TextView caption = new TextView(activity);
        caption.setText(label);
        caption.setTextSize(9);
        caption.setGravity(Gravity.CENTER);
        caption.setTextColor(active ? ACCENT : DARK);
        if (active) caption.setTypeface(null, Typeface.BOLD);
        item.addView(caption, new LinearLayout.LayoutParams(-1, -2));
        item.setOnClickListener(v -> {
            if (!active) {
                Intent intent = new Intent(activity, screen);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                activity.startActivity(intent);
                activity.finish();
            }
        });
        UiMotion.bindPress(item);
        bar.addView(item, new LinearLayout.LayoutParams(0, -1, 1));
    }

    private static GradientDrawable round(int fill, int radius, int stroke) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(radius);
        if (stroke != Color.TRANSPARENT) shape.setStroke(1, stroke);
        return shape;
    }

    private static int dp(Activity activity, int value) {
        return (int) (value * activity.getResources().getDisplayMetrics().density + 0.5f);
    }
}
