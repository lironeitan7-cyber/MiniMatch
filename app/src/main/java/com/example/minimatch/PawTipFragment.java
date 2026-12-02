package com.example.minimatch;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.fragment.app.Fragment;

/** A small rotating dog-safety tip presented on the discovery screen. */
public final class PawTipFragment extends Fragment {

    private static final String[] TIPS = {
            "טיפ מהפארק · היכרות ראשונה? נפגשים במקום ציבורי 🐾",
            "טיפ מהפארק · תנו לכלבים זמן ורווח להכיר בנחת 💛",
            "טיפ מהפארק · ודאו ששני הכלבים רגועים לפני המשחק 🦴"
    };

    private int tipIndex;

    @Override
    public View onCreateView(android.view.LayoutInflater inflater,
                             ViewGroup container,
                             android.os.Bundle savedInstanceState) {
        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(14), 0, dp(14), 0);

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.rgb(255, 246, 221));
        background.setCornerRadius(dp(17));
        background.setStroke(dp(1), Color.rgb(247, 208, 143));
        card.setBackground(background);

        TextView sticker = new TextView(requireContext());
        sticker.setText("✦");
        sticker.setTextColor(Color.rgb(226, 113, 72));
        sticker.setTextSize(21);
        sticker.setGravity(Gravity.CENTER);
        card.addView(sticker, new LinearLayout.LayoutParams(dp(28), -1));

        TextView tip = new TextView(requireContext());
        tip.setText(TIPS[tipIndex]);
        tip.setTextColor(Color.rgb(84, 62, 45));
        tip.setTextSize(12);
        tip.setTypeface(null, Typeface.BOLD);
        tip.setGravity(Gravity.CENTER_VERTICAL);
        tip.setSingleLine(true);
        tip.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tip.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout.LayoutParams tipParams = new LinearLayout.LayoutParams(0, -1, 1);
        tipParams.setMarginStart(dp(6));
        card.addView(tip, tipParams);

        card.setClickable(true);
        card.setFocusable(true);
        card.setContentDescription("טיפ בטיחות לכלבים. הקישו לטיפ נוסף.");
        card.setOnClickListener(view -> {
            tipIndex = (tipIndex + 1) % TIPS.length;
            tip.setText(TIPS[tipIndex]);
            card.animate().cancel();
            card.setAlpha(0.72f);
            card.animate().alpha(1f).setDuration(180).start();
        });
        UiMotion.bindPress(card);

        return card;
    }

    private int dp(float value) {
        return (int) (value * requireContext().getResources()
                .getDisplayMetrics().density + 0.5f);
    }
}
