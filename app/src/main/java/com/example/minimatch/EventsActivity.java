package com.example.minimatch;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.SetOptions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Neighborhood dog walks with public event creation and RSVP. */
public class EventsActivity extends AppCompatActivity {
    private static final int DARK = Color.rgb(66, 56, 49);
    private static final int ORANGE = Color.rgb(232, 112, 66);
    private static final int MUTED = Color.rgb(142, 126, 115);
    private final List<Event> events = new ArrayList<>();
    private FirebaseFirestore db;
    private String uid;
    private Map<String, Object> dogProfile = new HashMap<>();
    private ListenerRegistration registration;
    private LinearLayout list;
    private String query = "";

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            startActivity(new android.content.Intent(this, LoginActivity.class));
            finish();
            return;
        }
        uid = FirebaseAuth.getInstance().getUid();
        db = FirebaseFirestore.getInstance();
        getWindow().setStatusBarColor(Color.rgb(250, 246, 239));
        getWindow().setNavigationBarColor(Color.rgb(250, 246, 239));
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        createUi();
        db.collection("users").document(uid).get().addOnSuccessListener(snapshot -> {
            if (snapshot.getData() != null) dogProfile = snapshot.getData();
        });
        listen();
    }

    @Override protected void onDestroy() {
        if (registration != null) registration.remove();
        super.onDestroy();
    }

    private void createUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.dogmatch_home_background);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(18), dp(18), dp(10));
        content.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        TextView title = text("טיולים ומפגשים", 23, true);
        content.addView(title);
        TextView subtitle = text("טיולים ומפגשים שכונתיים לכלבים", 13, false);
        subtitle.setTextColor(MUTED);
        content.addView(subtitle);
        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setHint("חיפוש לפי אזור או אירוע");
        search.setTextSize(14);
        search.setPadding(dp(13), 0, dp(13), 0);
        search.setBackground(round(Color.WHITE, 15));
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(-1, dp(46));
        searchParams.topMargin = dp(12);
        content.addView(search, searchParams);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                query = s.toString().trim().toLowerCase(Locale.ROOT);
                render();
            }
            @Override public void afterTextChanged(Editable s) { }
        });
        Button create = new Button(this);
        create.setText("＋ יצירת מפגש חדש");
        create.setAllCaps(false);
        create.setTextColor(Color.WHITE);
        create.setTypeface(null, Typeface.BOLD);
        create.setBackground(round(ORANGE, 16));
        LinearLayout.LayoutParams createParams = new LinearLayout.LayoutParams(-1, dp(49));
        createParams.topMargin = dp(9);
        content.addView(create, createParams);
        create.setOnClickListener(v -> showCreateDialog());
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(-1, 0, 1);
        listParams.topMargin = dp(12);
        content.addView(scroll, listParams);
        scroll.addView(list);
        root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(AppNavigation.create(this, "events"));
        setContentView(root);
    }

    private void listen() {
        if (registration != null) registration.remove();
        ScreenStates.showLoading(this, list, "מחפשים מפגשים באזור...");
        registration = db.collection("packEvents").addSnapshotListener((snapshot, error) -> {
            if (error != null) {
                ScreenStates.showError(this, list, "לא הצלחנו לטעון אירועים", "בדקו חיבור ונסו שוב.", this::listen);
                return;
            }
            if (snapshot == null) return;
            events.clear();
            for (DocumentSnapshot item : snapshot.getDocuments()) events.add(new Event(item));
            render();
        });
    }

    private void render() {
        if (list == null) return;
        list.removeAllViews();
        int count = 0;
        for (Event event : events) {
            if (!(event.title + " " + event.city + " " + event.place).toLowerCase(Locale.ROOT).contains(query)) continue;
            list.addView(eventCard(event));
            count++;
        }
        if (count == 0) {
            TextView empty = text(events.isEmpty() ? "עוד אין אירועים. פתחו את המפגש הראשון!" : "לא נמצאו אירועים באזור הזה", 16, true);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(20), dp(35), dp(20), dp(35));
            empty.setBackground(round(Color.WHITE, 20));
            list.addView(empty);
        }
    }

    private View eventCard(Event event) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15), dp(14), dp(15), dp(13));
        card.setBackground(round(Color.WHITE, 20));
        card.setElevation(dp(3));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
        cardParams.bottomMargin = dp(12);
        card.setLayoutParams(cardParams);
        TextView title = text(event.title, 17, true);
        card.addView(title);
        TextView details = text(event.city + " · " + event.place + "\n" + event.when
                + "\nגודל: " + event.size + " · מסלול: " + event.difficulty, 13, false);
        details.setTextColor(MUTED);
        LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(-1, -2);
        detailParams.topMargin = dp(8);
        card.addView(details, detailParams);
        TextView attending = text(event.attendeeCount + " אישרו הגעה"
                + (event.attendeeNames.isEmpty() ? "" : " · " + android.text.TextUtils.join(", ", event.attendeeNames)), 12, false);
        attending.setTextColor(DARK);
        attending.setPadding(dp(9), dp(8), dp(9), dp(8));
        attending.setBackground(round(Color.rgb(255, 244, 232), 12));
        LinearLayout.LayoutParams attendingParams = new LinearLayout.LayoutParams(-1, -2);
        attendingParams.topMargin = dp(10);
        card.addView(attending, attendingParams);
        Button rsvp = new Button(this);
        boolean joined = event.attendeeUids.contains(uid);
        rsvp.setText(joined ? "ביטול אישור הגעה" : "אני והכלב מגיעים ✓");
        rsvp.setAllCaps(false);
        rsvp.setTextColor(joined ? ORANGE : Color.WHITE);
        rsvp.setBackground(round(joined ? Color.rgb(255, 240, 226) : ORANGE, 14));
        LinearLayout.LayoutParams rsvpParams = new LinearLayout.LayoutParams(-1, dp(44));
        rsvpParams.topMargin = dp(10);
        card.addView(rsvp, rsvpParams);
        rsvp.setOnClickListener(v -> { rsvp.setEnabled(false); toggleAttendance(event, rsvp); });
        return card;
    }

    private void showCreateDialog() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(6), dp(20), 0);
        EditText title = field("שם המפגש, למשל: טיול שבת ביער בן שמן");
        EditText city = field("עיר או אזור");
        EditText place = field("נקודת מפגש");
        EditText when = field("תאריך ושעה, למשל: שבת 08:00");
        Spinner size = spinner(new String[]{"כל הגדלים", "קטנים", "בינוניים", "גדולים", "גורים"});
        Spinner difficulty = spinner(new String[]{"קל", "בינוני", "מאתגר"});
        form.addView(title); form.addView(city); form.addView(place); form.addView(when);
        form.addView(size); form.addView(difficulty);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("יצירת מפגש להקה")
                .setView(form).setNegativeButton("ביטול", null).setPositiveButton("פרסום", null).create();
        dialog.setOnShowListener(unused -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (title.getText().toString().trim().isEmpty() || city.getText().toString().trim().isEmpty()
                    || place.getText().toString().trim().isEmpty() || when.getText().toString().trim().isEmpty()) {
                Toast.makeText(this, "מלאו שם, אזור, נקודת מפגש ותאריך", Toast.LENGTH_LONG).show();
                return;
            }
            Map<String, Object> data = new HashMap<>();
            data.put("title", title.getText().toString().trim());
            data.put("city", city.getText().toString().trim());
            data.put("place", place.getText().toString().trim());
            data.put("when", when.getText().toString().trim());
            data.put("size", size.getSelectedItem().toString());
            data.put("difficulty", difficulty.getSelectedItem().toString());
            data.put("organizerUid", uid);
            data.put("attendeeCount", 0L);
            data.put("attendeeUids", new ArrayList<String>());
            data.put("attendees", new HashMap<String, Object>());
            data.put("createdAt", FieldValue.serverTimestamp());
            db.collection("packEvents").add(data).addOnSuccessListener(ref -> dialog.dismiss())
                    .addOnFailureListener(e -> Toast.makeText(this, "לא הצלחנו לפרסם את האירוע", Toast.LENGTH_SHORT).show());
        }));
        dialog.show();
    }

    private void toggleAttendance(Event event, Button button) {
        com.google.firebase.firestore.DocumentReference ref = db.collection("packEvents").document(event.id);
        boolean joining = !event.attendeeUids.contains(uid);
        String dogName = value(dogProfile.get("dogName"), "כלב/ה") + " ("
                + value(dogProfile.get("breed"), "גזע לא צוין") + ", "
                + value(dogProfile.get("size"), "גודל לא צוין") + ")";
        db.runTransaction(transaction -> {
            DocumentSnapshot current = transaction.get(ref);
            long count = current.get("attendeeCount") instanceof Number
                    ? ((Number) current.get("attendeeCount")).longValue() : 0L;
            Object rawUids = current.get("attendeeUids");
            boolean alreadyJoined = rawUids instanceof List && ((List<?>) rawUids).contains(uid);
            if (joining && !alreadyJoined) {
                transaction.update(ref, "attendeeCount", count + 1,
                        "attendeeUids", FieldValue.arrayUnion(uid),
                        "attendees." + uid, dogName);
            } else if (!joining && alreadyJoined) {
                transaction.update(ref, "attendeeCount", Math.max(0, count - 1),
                        "attendeeUids", FieldValue.arrayRemove(uid),
                        "attendees." + uid, FieldValue.delete());
            }
            return null;
        }).addOnSuccessListener(unused -> button.setEnabled(true))
                .addOnFailureListener(e -> {
                    button.setEnabled(true);
                    Toast.makeText(this, "לא הצלחנו לעדכן את אישור ההגעה", Toast.LENGTH_SHORT).show();
                });
    }

    private LinearLayout bottomNav() {
        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(dp(5), dp(6), dp(5), dp(6));
        nav.setBackground(round(Color.rgb(255, 249, 242), 20));
        addNav(nav, "⌂", "בית", HomeActivity.class);
        addNav(nav, "📍", "מקומות", SpotsActivity.class);
        addNav(nav, "♡", "התאמות", MatchesActivity.class);
        addNav(nav, "▤", "הודעות", ChatsActivity.class);
        addNav(nav, "🐾", "פרופיל", ProfileActivity.class);
        return nav;
    }

    private void addNav(LinearLayout nav, String icon, String label, Class<?> cls) {
        LinearLayout item = new LinearLayout(this);
        item.setGravity(Gravity.CENTER);
        item.setOrientation(LinearLayout.VERTICAL);
        TextView symbol = text(icon, 17, false); symbol.setGravity(Gravity.CENTER); item.addView(symbol);
        TextView caption = text(label, 9, false); caption.setTextColor(MUTED); item.addView(caption);
        item.setOnClickListener(v -> { startActivity(new android.content.Intent(this, cls)); finish(); });
        nav.addView(item, new LinearLayout.LayoutParams(0, -2, 1));
    }

    private EditText field(String hint) {
        EditText value = new EditText(this); value.setSingleLine(true); value.setHint(hint);
        value.setTextSize(13); value.setPadding(dp(11), 0, dp(11), 0); value.setBackground(round(Color.rgb(255,247,237), 12));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(46)); params.topMargin = dp(7); value.setLayoutParams(params);
        return value;
    }

    private Spinner spinner(String[] choices) {
        Spinner spinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, choices);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item); spinner.setAdapter(adapter);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(44)); params.topMargin = dp(6); spinner.setLayoutParams(params);
        return spinner;
    }

    private TextView text(String value, int size, boolean bold) {
        TextView view = new TextView(this); view.setText(value); view.setTextSize(size); view.setTextColor(DARK);
        view.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); view.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
        if (bold) view.setTypeface(null, Typeface.BOLD); return view;
    }

    private GradientDrawable round(int color, int radius) { GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d; }
    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density + .5f); }
    private String value(Object value, String fallback) { return value == null || String.valueOf(value).trim().isEmpty() ? fallback : String.valueOf(value); }

    private static final class Event {
        final String id, title, city, place, when, size, difficulty;
        final long attendeeCount;
        final List<String> attendeeUids, attendeeNames;
        Event(DocumentSnapshot doc) {
            id = doc.getId(); title = str(doc, "title", "מפגש להקה"); city = str(doc, "city", "אזור לא צוין");
            place = str(doc, "place", "נקודת מפגש לא צוינה"); when = str(doc, "when", "מועד לא צוין");
            size = str(doc, "size", "כל הגדלים"); difficulty = str(doc, "difficulty", "קל");
            attendeeCount = doc.get("attendeeCount") instanceof Number ? ((Number)doc.get("attendeeCount")).longValue() : 0;
            attendeeUids = strings(doc.get("attendeeUids"));
            List<String> names = new ArrayList<>();
            Object attendees = doc.get("attendees");
            if (attendees instanceof Map) for (Object value : ((Map<?, ?>) attendees).values())
                if (value != null) names.add(String.valueOf(value));
            if (names.isEmpty()) names.addAll(strings(doc.get("attendeeNames")));
            attendeeNames = names;
        }
        private static String str(DocumentSnapshot d, String key, String fallback) { String s=d.getString(key); return s==null || s.trim().isEmpty()?fallback:s; }
        private static List<String> strings(Object value) { List<String> out=new ArrayList<>(); if(value instanceof List) for(Object item:(List<?>)value) if(item!=null) out.add(String.valueOf(item)); return out; }
    }
}
