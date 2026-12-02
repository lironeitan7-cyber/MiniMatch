package com.example.minimatch;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.SetOptions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Community list of dog-friendly places, ratings, tips, and map handoff. */
public class SpotsActivity extends AppCompatActivity {

    private static final int ORANGE = Color.rgb(232, 112, 66);
    private static final int DARK = Color.rgb(66, 56, 49);
    private static final int MUTED = Color.rgb(142, 126, 115);
    private static final int WHITE = Color.WHITE;
    private static final String COLLECTION = "dogFriendlySpots";
    private static final String[] CATEGORIES = {
            "כל המקומות", "פארק לכלבים", "בית קפה", "מסעדה", "חוף מותר", "מלון"
    };

    private FirebaseFirestore db;
    private String currentUid;
    private ListenerRegistration spotsListener;
    private LinearLayout spotsContainer;
    private EditText searchField;
    private Spinner categoryFilter;
    private String selectedCategory = CATEGORIES[0];
    private String searchText = "";
    private final List<Spot> spots = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        currentUid = user.getUid();
        db = FirebaseFirestore.getInstance();
        getWindow().setStatusBarColor(Color.rgb(250, 246, 239));
        getWindow().setNavigationBarColor(Color.rgb(250, 246, 239));
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        createScreen();
        listenForSpots();
    }

    @Override
    protected void onDestroy() {
        if (spotsListener != null) spotsListener.remove();
        super.onDestroy();
    }

    private void createScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.dogmatch_home_background);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(17), dp(18), dp(8));
        content.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        TextView title = text("מקומות לבלות בהם", 23, true);
        content.addView(title);
        TextView subtitle = text("המלצות מהקהילה לבילוי הבא שלכם", 13, false);
        subtitle.setTextColor(MUTED);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(-1, -2);
        subtitleParams.topMargin = dp(3);
        subtitleParams.bottomMargin = dp(12);
        content.addView(subtitle, subtitleParams);

        searchField = new EditText(this);
        searchField.setSingleLine(true);
        searchField.setTextSize(14);
        searchField.setTextColor(DARK);
        searchField.setHintTextColor(MUTED);
        searchField.setHint("חיפוש מקום, עיר או כתובת");
        searchField.setPadding(dp(14), 0, dp(14), 0);
        searchField.setBackground(round(WHITE, dp(16)));
        searchField.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        content.addView(searchField, new LinearLayout.LayoutParams(-1, dp(48)));
        searchField.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchText = s.toString().trim().toLowerCase(Locale.ROOT);
                renderSpots();
            }
            @Override public void afterTextChanged(Editable s) { }
        });

        categoryFilter = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, CATEGORIES);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categoryFilter.setAdapter(adapter);
        categoryFilter.setBackground(round(WHITE, dp(15)));
        LinearLayout.LayoutParams filterParams = new LinearLayout.LayoutParams(-1, dp(46));
        filterParams.topMargin = dp(8);
        content.addView(categoryFilter, filterParams);
        categoryFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedCategory = CATEGORIES[position];
                renderSpots();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });

        Button addButton = new Button(this);
        addButton.setText("＋  הוספת מקום מומלץ");
        addButton.setTextColor(WHITE);
        addButton.setTextSize(14);
        addButton.setTypeface(null, Typeface.BOLD);
        addButton.setAllCaps(false);
        addButton.setBackground(round(ORANGE, dp(17)));
        LinearLayout.LayoutParams addParams = new LinearLayout.LayoutParams(-1, dp(50));
        addParams.topMargin = dp(9);
        addParams.bottomMargin = dp(10);
        content.addView(addButton, addParams);
        addButton.setOnClickListener(v -> showAddSpotDialog());
        UiMotion.bindPress(addButton);

        Button eventsButton = new Button(this);
        eventsButton.setText("טיולים ומפגשי להקה");
        eventsButton.setTextColor(ORANGE);
        eventsButton.setTextSize(14);
        eventsButton.setTypeface(null, Typeface.BOLD);
        eventsButton.setAllCaps(false);
        eventsButton.setBackground(round(Color.rgb(255, 240, 226), dp(17)));
        LinearLayout.LayoutParams eventsParams = new LinearLayout.LayoutParams(-1, dp(48));
        eventsParams.bottomMargin = dp(9);
        content.addView(eventsButton, eventsParams);
        eventsButton.setOnClickListener(v -> startActivity(new Intent(this, EventsActivity.class)));
        UiMotion.bindPress(eventsButton);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        spotsContainer = new LinearLayout(this);
        spotsContainer.setOrientation(LinearLayout.VERTICAL);
        spotsContainer.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        scroll.addView(spotsContainer);
        content.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(AppNavigation.create(this, "spots"));
        setContentView(root);
        UiMotion.reveal(content);
    }

    private void listenForSpots() {
        if (spotsListener != null) spotsListener.remove();
        ScreenStates.showLoading(this, spotsContainer, "טוענים המלצות מהקהילה...");
        spotsListener = db.collection(COLLECTION).addSnapshotListener((snapshot, error) -> {
            if (error != null) {
                ScreenStates.showError(this, spotsContainer,
                        "לא הצלחנו לטעון מקומות", "בדקו את החיבור ונסו שוב.", this::listenForSpots);
                return;
            }
            if (snapshot == null) return;

            spots.clear();
            for (DocumentSnapshot document : snapshot.getDocuments()) {
                spots.add(new Spot(document));
            }
            spots.sort((first, second) -> {
                Timestamp a = first.createdAt;
                Timestamp b = second.createdAt;
                if (a == null || b == null) return 0;
                return b.compareTo(a);
            });
            renderSpots();
        });
    }

    private void renderSpots() {
        if (spotsContainer == null) return;
        spotsContainer.removeAllViews();
        int visibleCount = 0;
        for (Spot spot : spots) {
            if (!matchesFilters(spot)) continue;
            spotsContainer.addView(createSpotCard(spot));
            visibleCount++;
        }
        if (visibleCount == 0) showEmptyState();
    }

    private boolean matchesFilters(Spot spot) {
        if (!CATEGORIES[0].equals(selectedCategory) && !selectedCategory.equals(spot.category)) {
            return false;
        }
        if (searchText.isEmpty()) return true;
        String searchable = (spot.name + " " + spot.city + " " + spot.address + " " + spot.category)
                .toLowerCase(Locale.ROOT);
        return searchable.contains(searchText);
    }

    private View createSpotCard(Spot spot) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15), dp(14), dp(15), dp(13));
        card.setBackground(round(WHITE, dp(22)));
        card.setElevation(dp(3));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
        cardParams.bottomMargin = dp(12);
        card.setLayoutParams(cardParams);

        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        TextView marker = text(categoryLabel(spot.category), 12, true);
        marker.setTextColor(ORANGE); marker.setGravity(Gravity.CENTER);
        marker.setBackground(round(Color.rgb(228, 240, 236), dp(14)));
        heading.addView(marker, new LinearLayout.LayoutParams(dp(42), dp(38)));

        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.VERTICAL);
        TextView name = text(spot.name, 17, true);
        titleBox.addView(name);
        TextView place = text(spot.category + " · " + spot.city, 12, false);
        place.setTextColor(MUTED);
        titleBox.addView(place);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0, -2, 1);
        titleParams.setMarginStart(dp(8));
        heading.addView(titleBox, titleParams);

        TextView rating = text(spot.ratingCount == 0 ? "חדש" :
                String.format(Locale.getDefault(), "★ %.1f", spot.averageRating), 14, true);
        rating.setTextColor(Color.rgb(171, 111, 36));
        rating.setGravity(Gravity.CENTER);
        rating.setBackground(round(Color.rgb(255, 243, 216), dp(14)));
        rating.setPadding(dp(9), dp(6), dp(9), dp(6));
        heading.addView(rating);
        card.addView(heading);

        TextView address = text(spot.address, 12, false);
        address.setTextColor(MUTED);
        LinearLayout.LayoutParams addressParams = new LinearLayout.LayoutParams(-1, -2);
        addressParams.topMargin = dp(9);
        card.addView(address, addressParams);

        if (!spot.latestTip.isEmpty()) {
            TextView tip = text(spot.latestTip, 13, false);
            tip.setTextColor(DARK);
            tip.setPadding(dp(10), dp(8), dp(10), dp(8));
            tip.setBackground(round(Color.rgb(255, 244, 232), dp(13)));
            LinearLayout.LayoutParams tipParams = new LinearLayout.LayoutParams(-1, -2);
            tipParams.topMargin = dp(10);
            card.addView(tip, tipParams);
        }

        if (spot.activeDogsCount > 0) {
            TextView checkins = text(spot.activeDogsCount + " כלבים בצ׳ק-אין עכשיו · "
                    + android.text.TextUtils.join(", ", spot.activeDogNames), 12, false);
            checkins.setTextColor(Color.rgb(34, 77, 73));
            checkins.setPadding(dp(10), dp(9), dp(10), dp(9));
            checkins.setBackground(round(Color.rgb(228, 240, 236), dp(13)));
            LinearLayout.LayoutParams checkinParams = new LinearLayout.LayoutParams(-1, -2);
            checkinParams.topMargin = dp(8); card.addView(checkins, checkinParams);
        }

        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        actions.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        TextView mapButton = actionText("פתחו במפות ↗", false);
        TextView reviewButton = actionText("דרגו והוסיפו טיפ ★", true);
        actions.addView(mapButton, new LinearLayout.LayoutParams(0, dp(42), 1));
        LinearLayout.LayoutParams reviewParams = new LinearLayout.LayoutParams(0, dp(42), 1);
        reviewParams.setMarginStart(dp(8));
        actions.addView(reviewButton, reviewParams);
        LinearLayout.LayoutParams actionsParams = new LinearLayout.LayoutParams(-1, -2);
        actionsParams.topMargin = dp(10);
        card.addView(actions, actionsParams);

        mapButton.setOnClickListener(v -> openMap(spot));
        reviewButton.setOnClickListener(v -> showReviewDialog(spot));
        UiMotion.bindPress(mapButton);
        UiMotion.bindPress(reviewButton);
        UiMotion.reveal(card);
        return card;
    }

    private void showAddSpotDialog() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(22), dp(8), dp(22), 0);

        EditText name = formField("שם המקום");
        EditText city = formField("עיר");
        EditText address = formField("כתובת שאפשר לפתוח במפות");
        EditText tip = formField("טיפ ראשון (למשל: קערת מים בכניסה)");
        Spinner category = categorySpinner(false);
        form.addView(name);
        form.addView(category, fieldParams());
        form.addView(city);
        form.addView(address);
        form.addView(tip);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("הוספת מקום ידידותי לכלבים")
                .setView(form)
                .setNegativeButton("ביטול", null)
                .setPositiveButton("פרסום המלצה", null)
                .create();
        dialog.setOnShowListener(unused -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String placeName = name.getText().toString().trim();
                    String placeCity = city.getText().toString().trim();
                    String placeAddress = address.getText().toString().trim();
                    if (placeName.isEmpty() || placeCity.isEmpty() || placeAddress.isEmpty()) {
                        Toast.makeText(this, "מלאו שם, עיר וכתובת", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String initialTip = tip.getText().toString().trim();
                    Map<String, Object> data = new HashMap<>();
                    data.put("name", placeName);
                    data.put("category", category.getSelectedItem().toString());
                    data.put("city", placeCity);
                    data.put("address", placeAddress);
                    data.put("latestTip", initialTip);
                    data.put("ratingTotal", 0L);
                    data.put("ratingCount", 0L);
                    data.put("averageRating", 0.0);
                    data.put("createdBy", currentUid);
                    data.put("createdAt", FieldValue.serverTimestamp());

                    db.collection(COLLECTION).add(data)
                            .addOnSuccessListener(reference -> {
                                dialog.dismiss();
                                Toast.makeText(this, "המקום נוסף למדריך 🐾", Toast.LENGTH_SHORT).show();
                            })
                            .addOnFailureListener(error -> Toast.makeText(this,
                                    "לא הצלחנו להוסיף את המקום", Toast.LENGTH_SHORT).show());
                }));
        dialog.show();
    }

    private void showReviewDialog(Spot spot) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(22), dp(8), dp(22), 0);

        TextView prompt = text("איך היה לכם שם?", 15, true);
        form.addView(prompt);
        RatingBar rating = new RatingBar(this);
        rating.setNumStars(5);
        rating.setStepSize(1f);
        rating.setRating(5f);
        form.addView(rating, new LinearLayout.LayoutParams(-2, dp(48)));
        EditText tip = formField("הוסיפו טיפ לקהילה (לא חובה)");
        form.addView(tip);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("דירוג עבור " + spot.name)
                .setView(form)
                .setNegativeButton("ביטול", null)
                .setPositiveButton("שיתוף", null)
                .create();
        dialog.setOnShowListener(unused -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    int stars = Math.round(rating.getRating());
                    if (stars < 1 || stars > 5) {
                        Toast.makeText(this, "בחרו דירוג של כוכב אחד עד חמישה", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    submitReview(spot, stars, tip.getText().toString().trim(), dialog);
                }));
        dialog.show();
    }

    private void submitReview(Spot spot, int stars, String tip, AlertDialog dialog) {
        com.google.firebase.firestore.DocumentReference spotRef = db.collection(COLLECTION).document(spot.id);
        com.google.firebase.firestore.DocumentReference reviewRef =
                spotRef.collection("reviews").document(currentUid);

        db.runTransaction(transaction -> {
            DocumentSnapshot spotDoc = transaction.get(spotRef);
            DocumentSnapshot oldReview = transaction.get(reviewRef);
            long total = number(spotDoc.get("ratingTotal"));
            long count = number(spotDoc.get("ratingCount"));
            long oldStars = oldReview.exists() ? number(oldReview.get("rating")) : 0;
            long nextTotal = total - oldStars + stars;
            long nextCount = oldStars == 0 ? count + 1 : count;

            Map<String, Object> review = new HashMap<>();
            review.put("rating", stars);
            review.put("tip", tip);
            review.put("reviewerUid", currentUid);
            review.put("createdAt", FieldValue.serverTimestamp());

            Map<String, Object> placeUpdate = new HashMap<>();
            placeUpdate.put("ratingTotal", nextTotal);
            placeUpdate.put("ratingCount", nextCount);
            placeUpdate.put("averageRating", nextCount == 0 ? 0.0 : (double) nextTotal / nextCount);
            placeUpdate.put("updatedAt", FieldValue.serverTimestamp());
            if (!tip.isEmpty()) placeUpdate.put("latestTip", tip);

            transaction.set(reviewRef, review, SetOptions.merge());
            transaction.update(spotRef, placeUpdate);
            return null;
        }).addOnSuccessListener(unused -> {
            dialog.dismiss();
            Toast.makeText(this, "תודה על ההמלצה!", Toast.LENGTH_SHORT).show();
        }).addOnFailureListener(error -> Toast.makeText(this,
                "לא הצלחנו לשמור את הדירוג", Toast.LENGTH_SHORT).show());
    }

    private void openMap(Spot spot) {
        String query = spot.address + ", " + spot.city;
        Uri geoUri = Uri.parse("geo:0,0?q=" + Uri.encode(query));
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, geoUri));
        } catch (ActivityNotFoundException error) {
            Uri webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=" + Uri.encode(query));
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, webUri));
            } catch (ActivityNotFoundException ignored) {
                Toast.makeText(this, "לא נמצאה אפליקציית מפות במכשיר", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void showEmptyState() {
        LinearLayout empty = new LinearLayout(this);
        empty.setOrientation(LinearLayout.VERTICAL);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(dp(20), dp(35), dp(20), dp(35));
        empty.setBackground(round(WHITE, dp(22)));
        TextView title = text(spots.isEmpty() ? "עוד אין המלצות קהילתיות" : "לא נמצאו מקומות כאלה", 18, true);
        title.setGravity(Gravity.CENTER);
        empty.addView(title);
        TextView message = text("הוסיפו את המקום הראשון שכלבים אוהבים.", 13, false);
        message.setTextColor(MUTED);
        message.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams messageParams = new LinearLayout.LayoutParams(-1, -2);
        messageParams.topMargin = dp(5);
        empty.addView(message, messageParams);
        spotsContainer.addView(empty);
    }

    private LinearLayout createBottomNavigation() {
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER);
        nav.setBackground(round(Color.rgb(255, 249, 242), dp(22)));
        nav.setElevation(dp(10));
        nav.setPadding(dp(3), dp(7), dp(3), dp(7));
        nav.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        addNavItem(nav, "⌂", "בית", false, () -> openTab(HomeActivity.class));
        addNavItem(nav, "📍", "מקומות", true, () -> { });
        addNavItem(nav, "♡", "התאמות", false, () -> openTab(MatchesActivity.class));
        addNavItem(nav, "▤", "הודעות", false, () -> openTab(ChatsActivity.class));
        addNavItem(nav, "🐾", "פרופיל", false, () -> openTab(ProfileActivity.class));
        return nav;
    }

    private void openTab(Class<?> activity) {
        startActivity(new Intent(this, activity));
        finish();
    }

    private void addNavItem(LinearLayout nav, String icon, String label,
                            boolean selected, Runnable action) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        TextView iconView = text(icon, 18, false);
        iconView.setGravity(Gravity.CENTER);
        item.addView(iconView);
        TextView labelView = text(label, 9, selected);
        labelView.setGravity(Gravity.CENTER);
        labelView.setTextColor(selected ? ORANGE : MUTED);
        item.addView(labelView);
        item.setClickable(true);
        item.setFocusable(true);
        item.setOnClickListener(v -> action.run());
        UiMotion.bindPress(item);
        nav.addView(item, new LinearLayout.LayoutParams(0, -2, 1));
    }

    private Spinner categorySpinner(boolean includeAll) {
        String[] values = includeAll ? CATEGORIES : new String[]{
                "פארק לכלבים", "בית קפה", "מסעדה", "חוף מותר", "מלון"
        };
        Spinner spinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, values);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setBackground(round(Color.rgb(255, 247, 237), dp(13)));
        return spinner;
    }

    private EditText formField(String hint) {
        EditText field = new EditText(this);
        field.setSingleLine(true);
        field.setTextSize(14);
        field.setTextColor(DARK);
        field.setHintTextColor(MUTED);
        field.setHint(hint);
        field.setPadding(dp(12), 0, dp(12), 0);
        field.setBackground(round(Color.rgb(255, 247, 237), dp(13)));
        field.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout.LayoutParams params = fieldParams();
        field.setLayoutParams(params);
        return field;
    }

    private LinearLayout.LayoutParams fieldParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(48));
        params.topMargin = dp(7);
        return params;
    }

    private TextView actionText(String value, boolean primary) {
        TextView button = text(value, 12, true);
        button.setGravity(Gravity.CENTER);
        button.setTextColor(primary ? WHITE : ORANGE);
        button.setBackground(round(primary ? ORANGE : Color.rgb(255, 240, 226), dp(14)));
        button.setClickable(true);
        button.setFocusable(true);
        return button;
    }

    private TextView text(String value, int size, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(DARK);
        view.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
        view.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        if (bold) view.setTypeface(null, Typeface.BOLD);
        return view;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    private String categoryLabel(String category) {
        if (category.contains("פארק")) return "פארק";
        if (category.contains("קפה")) return "קפה";
        if (category.contains("מסעדה")) return "אוכל";
        if (category.contains("חוף")) return "חוף";
        return "לינה";
    }

    private long number(Object value) {
        return value instanceof Number ? ((Number) value).longValue() : 0L;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private static final class Spot {
        final String id;
        final String name;
        final String category;
        final String city;
        final String address;
        final String latestTip;
        final double averageRating;
        final long ratingCount;
        final Timestamp createdAt;
        final long activeDogsCount;
        final List<String> activeDogNames;

        Spot(DocumentSnapshot document) {
            id = document.getId();
            name = string(document.getString("name"), "מקום ידידותי לכלבים");
            category = string(document.getString("category"), "מקום מומלץ");
            city = string(document.getString("city"), "עיר לא צוינה");
            address = string(document.getString("address"), "כתובת לא צוינה");
            latestTip = string(document.getString("latestTip"), "");
            Object rating = document.get("averageRating");
            averageRating = rating instanceof Number ? ((Number) rating).doubleValue() : 0.0;
            ratingCount = document.get("ratingCount") instanceof Number
                    ? ((Number) document.get("ratingCount")).longValue() : 0L;
            createdAt = document.getTimestamp("createdAt");
            activeDogsCount = document.get("activeDogsCount") instanceof Number
                    ? ((Number) document.get("activeDogsCount")).longValue() : 0L;
            Object names = document.get("activeDogNames");
            activeDogNames = names instanceof List ? (List<String>) names : new ArrayList<>();
        }

        private static String string(String value, String fallback) {
            return value == null || value.trim().isEmpty() ? fallback : value;
        }
    }
}
