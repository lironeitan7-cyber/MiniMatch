package com.example.minimatch;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

/** Shared loading and recoverable-error states for Firestore-backed screens. */
public final class ScreenStates {

    private static final int DARK = Color.rgb(66, 56, 49);
    private static final int MUTED = Color.rgb(142, 126, 115);
    private static final int CORAL = Color.rgb(232, 112, 66);

    private ScreenStates() { }

    public static void showLoading(Activity activity, LinearLayout container, String message) {
        container.removeAllViews();
        LinearLayout state = new LinearLayout(activity);
        state.setOrientation(LinearLayout.VERTICAL);
        state.setGravity(Gravity.CENTER);
        state.setPadding(dp(activity, 20), dp(activity, 36),
                dp(activity, 20), dp(activity, 36));

        ProgressBar progress = new ProgressBar(activity);
        progress.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(CORAL));
        state.addView(progress, new LinearLayout.LayoutParams(
                dp(activity, 34), dp(activity, 34)));

        TextView label = text(activity, message, 14, false);
        label.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(-1, -2);
        labelParams.topMargin = dp(activity, 12);
        state.addView(label, labelParams);

        container.addView(state, new LinearLayout.LayoutParams(-1, -2));
    }

    public static void showError(Activity activity, LinearLayout container,
                                 String title, String message, Runnable retry) {
        container.removeAllViews();
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(activity, 24), dp(activity, 28),
                dp(activity, 24), dp(activity, 24));
        card.setBackground(round(Color.WHITE, dp(activity, 24)));
        card.setElevation(dp(activity, 3));

        android.widget.ImageView portrait = new android.widget.ImageView(activity);
        portrait.setImageResource(R.drawable.dog_pexels_golden);
        portrait.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        portrait.setClipToOutline(true);
        LinearLayout.LayoutParams portraitParams = new LinearLayout.LayoutParams(dp(activity, 72), dp(activity, 64));
        portraitParams.bottomMargin = dp(activity, 12);
        card.addView(portrait, portraitParams);

        TextView heading = text(activity, title, 19, true);
        heading.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams headingParams = new LinearLayout.LayoutParams(-1, -2);
        headingParams.topMargin = dp(activity, 8);
        card.addView(heading, headingParams);

        TextView details = text(activity, message, 14, false);
        details.setTextColor(MUTED);
        details.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams detailsParams = new LinearLayout.LayoutParams(-1, -2);
        detailsParams.topMargin = dp(activity, 5);
        card.addView(details, detailsParams);

        TextView retryButton = text(activity, "לנסות שוב  ↻", 14, true);
        retryButton.setTextColor(Color.WHITE);
        retryButton.setGravity(Gravity.CENTER);
        retryButton.setPadding(dp(activity, 22), 0, dp(activity, 22), 0);
        retryButton.setBackground(round(CORAL, dp(activity, 18)));
        retryButton.setClickable(true);
        retryButton.setFocusable(true);
        retryButton.setContentDescription("לנסות לטעון שוב");
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(-2, dp(activity, 44));
        buttonParams.topMargin = dp(activity, 16);
        card.addView(retryButton, buttonParams);
        retryButton.setOnClickListener(view -> retry.run());
        UiMotion.bindPress(retryButton);

        container.addView(card, new LinearLayout.LayoutParams(-1, -2));
        UiMotion.reveal(card);
    }

    private static TextView text(Activity activity, String value, int size, boolean bold) {
        TextView view = new TextView(activity);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(DARK);
        view.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
        view.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        if (bold) view.setTypeface(null, Typeface.BOLD);
        return view;
    }

    private static GradientDrawable round(int color, float radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(radius);
        return shape;
    }

    private static int dp(Activity activity, float value) {
        return (int) (value * activity.getResources().getDisplayMetrics().density + 0.5f);
    }
}
