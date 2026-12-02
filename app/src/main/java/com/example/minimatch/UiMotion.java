package com.example.minimatch;

import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** Small, consistent motion helpers for clickable surfaces and new content. */
public final class UiMotion {

    private UiMotion() { }

    public static void bindPress(View view) {
        view.setOnTouchListener((target, event) -> {
            if (!target.isEnabled()) return false;

            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                target.animate().cancel();
                target.animate()
                        .scaleX(0.96f)
                        .scaleY(0.96f)
                        .setDuration(90)
                        .setInterpolator(new DecelerateInterpolator())
                        .start();
            } else if (event.getAction() == MotionEvent.ACTION_UP
                    || event.getAction() == MotionEvent.ACTION_CANCEL) {
                target.animate().cancel();
                target.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(160)
                        .setInterpolator(new DecelerateInterpolator())
                        .start();
            }
            return false;
        });
    }

    public static void reveal(View view) {
        view.animate().cancel();
        view.setAlpha(0f);
        view.setTranslationY(dp(view, 12));
        view.setScaleX(0.985f);
        view.setScaleY(0.985f);
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(240)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    private static float dp(View view, float value) {
        return value * view.getResources().getDisplayMetrics().density;
    }
}
