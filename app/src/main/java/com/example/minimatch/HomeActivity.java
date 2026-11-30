
package com.example.minimatch;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.View;
import android.view.MotionEvent;
import com.example.minimatch.databinding.ActivityHomeBinding;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashMap;

public class HomeActivity extends Activity {

    private FirebaseFirestore db;
    private String currentUid;

    private final List<DocumentSnapshot> dogs = new ArrayList<>();
    private int currentIndex = 0;

    private TextView dogNameText;
    private TextView dogLocationText;
    private TextView energyChip;
    private TextView sizeChip;
    private TextView personalityChip;
    private TextView dogAboutText;
    private TextView dogEmoji;
    private TextView photoCounter;
    private TextView aiInsightText;
    private TextView passButton;
    private TextView likeButton;

    private ImageView dogImage;
    private View dogCard;

    private boolean actionInProgress = false;
    private boolean aiAnalysisPending = false;
    private boolean aiAnalysisSucceeded = false;
    private boolean aiDogDetected = false;
    private int aiRequestId = 0;
    private float swipeStartX;
    private float swipeStartY;
    private ActivityHomeBinding binding;
    private final DogPhotoAiAnalyzer photoAiAnalyzer = new DogPhotoAiAnalyzer();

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

        binding = ActivityHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        connectViews();
        connectButtons();
        connectNavigation();

        loadDogs();
    }

    private void connectViews() {
        dogNameText = binding.dogNameText;
        dogLocationText = binding.dogLocationText;
        energyChip = binding.energyChip;
        sizeChip = binding.sizeChip;
        personalityChip = binding.personalityChip;
        dogAboutText = binding.dogAboutText;
        dogEmoji = binding.dogEmoji;
        photoCounter = binding.photoCounter;
        aiInsightText = binding.aiInsightText;
        passButton = binding.passButton;
        likeButton = binding.likeButton;

        dogImage = binding.dogImage;
        dogCard = binding.dogCard;
    }

    private void connectButtons() {
        passButton.setOnClickListener(v -> swipeCard(false));
        likeButton.setOnClickListener(v -> swipeCard(true));
        binding.notificationButton.setOnClickListener(v -> startActivity(new Intent(this, HelpActivity.class)));
        dogCard.setOnTouchListener((view, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) { swipeStartX = event.getRawX(); swipeStartY = event.getRawY(); return true; }
            if (event.getAction() == MotionEvent.ACTION_UP) {
                float dx = event.getRawX() - swipeStartX;
                float dy = event.getRawY() - swipeStartY;
                if (Math.abs(dx) > dp(85f) && Math.abs(dx) > Math.abs(dy)) swipeCard(dx > 0);
                else resetCard();
                return true;
            }
            if (event.getAction() == MotionEvent.ACTION_CANCEL) { resetCard(); return true; }
            return true;
        });
    }

    private float dp(float value) { return value * getResources().getDisplayMetrics().density; }

    private void resetCard() {
        dogCard.animate().cancel();
        dogCard.setTranslationX(0f);
        dogCard.setRotation(0f);
        dogCard.setAlpha(1f);
    }

    private void swipeCard(boolean liked) {
        if (actionInProgress || currentIndex >= dogs.size()) return;
        if (liked && aiAnalysisPending) {
            Toast.makeText(this, "׳‘׳“׳™׳§׳× ׳”׳×׳׳•׳ ׳” ׳¢׳“׳™׳™׳ ׳׳×׳‘׳¦׳¢׳×", Toast.LENGTH_SHORT).show();
            resetCard(); return;
        }
        if (liked && aiAnalysisSucceeded && !aiDogDetected) {
            Toast.makeText(this, "׳”-AI ׳׳ ׳–׳™׳”׳” ׳›׳׳‘ ׳‘׳×׳׳•׳ ׳”. ׳׳₪׳©׳¨ ׳׳“׳׳’.", Toast.LENGTH_LONG).show();
            resetCard(); return;
        }
        passButton.setEnabled(false); likeButton.setEnabled(false);
        dogCard.animate().translationX(liked ? dp(420f) : -dp(420f))
                .rotation(liked ? 12f : -12f).alpha(0.25f).setDuration(190)
                .withEndAction(() -> {
                    resetCard();
                    if (liked) likeDog(); else passDog();
                }).start();
    }

    private void connectNavigation() {

        findViewById(R.id.navHome).setOnClickListener(v -> {
        });

        binding.navMatches.setOnClickListener(v ->
                startActivity(new Intent(this, MatchesActivity.class)));

        binding.navChats.setOnClickListener(v ->
                startActivity(new Intent(this, ChatsActivity.class)));

        binding.navProfile.setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));
    }

    private void loadDogs() {

        dogs.clear();
        currentIndex = 0;

        showLoading();

        db.collection("users")
                .get()
                .addOnSuccessListener(usersSnapshot -> {

                    Set<String> alreadySeen = new HashSet<>();

                    db.collection("swipes")
                            .whereEqualTo("fromUid", currentUid)
                            .get()
                            .addOnSuccessListener(swipesSnapshot -> {

                                for (DocumentSnapshot doc : swipesSnapshot) {
                                    String uid = doc.getString("toUid");
                                    if (uid != null) {
                                        alreadySeen.add(uid);
                                    }
                                }

                                db.collection("likes")
                                        .whereEqualTo("fromUid", currentUid)
                                        .get()
                                        .addOnSuccessListener(likesSnapshot -> {

                                            for (DocumentSnapshot doc : likesSnapshot) {
                                                String uid = doc.getString("toUid");
                                                if (uid != null) {
                                                    alreadySeen.add(uid);
                                                }
                                            }

                                            for (DocumentSnapshot doc : usersSnapshot) {

                                                String uid = doc.getId();

                                                if (uid.equals(currentUid)) {
                                                    continue;
                                                }

                                                if (alreadySeen.contains(uid)) {
                                                    continue;
                                                }

                                                dogs.add(doc);
                                            }

                                            showCurrentDog();
                                        })
                                        .addOnFailureListener(e -> showLoadError());
                            })
                            .addOnFailureListener(e -> showLoadError());
                })
                .addOnFailureListener(e -> showLoadError());
    }

    private int getDogImage(String name) {

        if (name == null) return 0;

        switch (name) {
            case "מילו": return R.drawable.dog_milo;
            case "לולה": return R.drawable.dog_lola;
            case "צ'ארלי": return R.drawable.dog_charlie;
            case "בוני": return R.drawable.dog_boni;
            case "רוקי": return R.drawable.dog_rocky;
            case "נלה": return R.drawable.dog_nella;
            case "טדי": return R.drawable.dog_teddy;
            case "מוקה": return R.drawable.dog_mocha;
            case "פיצי": return R.drawable.dog_pitzi;
            case "ליאו": return R.drawable.dog_leo;
            case "דייזי": return R.drawable.dog_daisy;
            case "בולט": return R.drawable.dog_bolt;
            case "קוקי": return R.drawable.dog_cookie;
            case "סימבה": return R.drawable.dog_simba;
            case "זואי": return R.drawable.dog_zoe;
            case "ברונו": return R.drawable.dog_bruno;
            case "לילי": return R.drawable.dog_lily;
            case "מקס": return R.drawable.dog_max;
            case "אמה": return R.drawable.dog_emma;
            case "פאקו": return R.drawable.dog_paco;
            case "ניקו": return R.drawable.dog_nico;
            case "שוקו": return R.drawable.dog_shoko;
            case "ריו": return R.drawable.dog_rio;
            case "מייפל": return R.drawable.dog_maple;
            case "אוסקר": return R.drawable.dog_oscar;
            case "קירה": return R.drawable.dog_kira;
            case "במבי": return R.drawable.dog_bambi;
            case "דיזל": return R.drawable.dog_diesel;
            case "אייס": return R.drawable.dog_ice;
            case "פנדה": return R.drawable.dog_panda;
            default: return 0;
        }
    }

    private void showCurrentDog() {

        actionInProgress = false;
        aiRequestId++; aiAnalysisPending = false; aiAnalysisSucceeded = false; aiDogDetected = false;
        if (currentIndex >= dogs.size()) {
            showEmptyState();
            return;
        }

        DocumentSnapshot dog = dogs.get(currentIndex);

        String name = dog.getString("dogName");
        String breed = dog.getString("breed");
        String city = dog.getString("city");
        String size = dog.getString("size");
        String energy = dog.getString("energy");
        String personality = dog.getString("personality");
        String about = dog.getString("about");
        String imageUrl = dog.getString("imageUrl");

        if (name == null || name.trim().isEmpty()) {
            name = "כלב חדש";
        }

        Object ageValue = dog.get("dogAge");
        String age = ageValue == null ? "" : String.valueOf(ageValue);

        if (breed == null || breed.trim().isEmpty()) {
            breed = "גזע לא צוין";
        }

        if (city == null || city.trim().isEmpty()) {
            city = "מיקום לא צוין";
        }

        dogNameText.setText(age.isEmpty()
                ? name + " · " + breed
                : name + ", " + age + " · " + breed);

        dogLocationText.setText("📍 " + city);

        energyChip.setText("⚡ " + valueOrDefault(energy, "לא צוין"));
        sizeChip.setText("🐾 " + valueOrDefault(size, "לא צוין"));
        personalityChip.setText("💛 " + valueOrDefault(personality, "לא צוין"));

        dogAboutText.setText(
                about == null || about.trim().isEmpty()
                        ? "עוד לא נכתב משהו על הכלב הזה"
                        : about
        );

        dogCard.setVisibility(View.VISIBLE);
        aiInsightText.setVisibility(View.VISIBLE);
        aiInsightText.setText("ג¨ ׳‘׳•׳“׳§׳™׳ ׳׳× ׳”׳×׳׳•׳ ׳” ׳‘׳¢׳–׳¨׳× AIג€¦");
        setButtonsEnabled(true); likeButton.setEnabled(false); likeButton.setAlpha(0.5f);

        energyChip.setVisibility(View.VISIBLE);
        sizeChip.setVisibility(View.VISIBLE);
        personalityChip.setVisibility(View.VISIBLE);

        passButton.setVisibility(View.VISIBLE);
        likeButton.setVisibility(View.VISIBLE);

        photoCounter.setVisibility(View.VISIBLE);
        photoCounter.setText("🐾");

        dogImage.setImageDrawable(null);
        dogEmoji.setVisibility(View.VISIBLE);
        dogEmoji.setText("🐶");

        int localImage = getDogImage(name);

        if (imageUrl != null && !imageUrl.trim().isEmpty()) {
            loadDogImage(imageUrl);
        } else if (localImage != 0) {
            dogImage.setImageResource(localImage);
            dogEmoji.setVisibility(View.GONE);
            analyzeDogPhoto(BitmapFactory.decodeResource(getResources(), localImage));
        } else {
            setAiUnavailable();
        }
    }

    private String valueOrDefault(String value, String fallback) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        return value;
    }

    private void loadDogImage(String imageUrl) {

        FirebaseStorage.getInstance()
                .getReferenceFromUrl(imageUrl)
                .getBytes(5 * 1024 * 1024)
                .addOnSuccessListener(bytes -> {

                    Bitmap bitmap = BitmapFactory.decodeByteArray(
                            bytes, 0, bytes.length
                    );

                    if (bitmap != null) {
                        dogImage.setImageBitmap(bitmap);
                        dogEmoji.setVisibility(View.GONE);
                        analyzeDogPhoto(bitmap);
                    } else {
                        setAiUnavailable();
                    }
                })
                .addOnFailureListener(e -> {
                    dogImage.setImageDrawable(null);
                    dogEmoji.setVisibility(View.VISIBLE);
                    setAiUnavailable();
                });
    }

    private void analyzeDogPhoto(Bitmap bitmap) {
        final int request = ++aiRequestId;
        aiAnalysisPending = true;
        aiInsightText.setText("ג¨ ׳׳ ׳×׳—׳™׳ ׳׳× ׳”׳×׳׳•׳ ׳” ׳‘׳׳›׳©׳™׳¨ג€¦");
        photoAiAnalyzer.analyze(bitmap, new DogPhotoAiAnalyzer.Callback() {
            @Override public void onResult(boolean detected, float confidence) {
                if (request != aiRequestId) return;
                aiAnalysisPending = false; aiAnalysisSucceeded = true; aiDogDetected = detected;
                if (detected) {
                    aiInsightText.setText("נ¾ AI ׳–׳™׳”׳” ׳›׳׳‘ ג€¢ ׳‘׳™׳˜׳—׳•׳ " + Math.round(confidence * 100) + "%");
                    likeButton.setEnabled(true); likeButton.setAlpha(1f);
                } else {
                    aiInsightText.setText("AI ׳׳ ׳–׳™׳”׳” ׳›׳׳‘ ׳‘׳×׳׳•׳ ׳” ג€” ׳׳₪׳©׳¨ ׳׳“׳׳’");
                    likeButton.setEnabled(false); likeButton.setAlpha(0.5f);
                }
            }
            @Override public void onUnavailable() {
                if (request == aiRequestId) setAiUnavailable();
            }
        });
    }

    private void setAiUnavailable() {
        aiAnalysisPending = false; aiAnalysisSucceeded = false; aiDogDetected = false;
        if (aiInsightText != null) aiInsightText.setText("׳‘׳“׳™׳§׳× AI ׳׳ ׳–׳׳™׳ ׳” ׳›׳¨׳’׳¢");
        if (likeButton != null) { likeButton.setEnabled(true); likeButton.setAlpha(1f); }
    }

    private void passDog() {

        if (actionInProgress || currentIndex >= dogs.size()) {
            return;
        }

        actionInProgress = true;
        setButtonsEnabled(false);

        DocumentSnapshot dog = dogs.get(currentIndex);
        String otherUid = dog.getId();

        Map<String, Object> data = new HashMap<>();
        data.put("fromUid", currentUid);
        data.put("toUid", otherUid);
        data.put("status", "passed");
        data.put("createdAt", FieldValue.serverTimestamp());

        db.collection("swipes")
                .document(currentUid + "_" + otherUid)
                .set(data)
                .addOnSuccessListener(unused -> moveToNextDog())
                .addOnFailureListener(e -> actionFailed());
    }

    private void likeDog() {

        if (actionInProgress || currentIndex >= dogs.size()) {
            return;
        }

        actionInProgress = true;
        setButtonsEnabled(false);

        DocumentSnapshot dog = dogs.get(currentIndex);
        String otherUid = dog.getId();

        Map<String, Object> swipeData = new HashMap<>();
        swipeData.put("fromUid", currentUid);
        swipeData.put("toUid", otherUid);
        swipeData.put("status", "liked");
        swipeData.put("createdAt", FieldValue.serverTimestamp());

        Map<String, Object> likeData = new HashMap<>();
        likeData.put("fromUid", currentUid);
        likeData.put("toUid", otherUid);
        likeData.put("createdAt", FieldValue.serverTimestamp());

        db.collection("swipes")
                .document(currentUid + "_" + otherUid)
                .set(swipeData)
                .addOnSuccessListener(unused -> {

                    db.collection("likes")
                            .document(currentUid + "_" + otherUid)
                            .set(likeData)
                            .addOnSuccessListener(unused2 ->
                                    checkForMatch(otherUid))
                            .addOnFailureListener(e -> actionFailed());
                })
                .addOnFailureListener(e -> actionFailed());
    }

    private void checkForMatch(String otherUid) {

        db.collection("likes")
                .document(otherUid + "_" + currentUid)
                .get()
                .addOnSuccessListener(document -> {

                    if (document.exists()) {

                        List<String> matchedUsers = new ArrayList<>();
                        matchedUsers.add(currentUid);
                        matchedUsers.add(otherUid);
                        Collections.sort(matchedUsers);

                        Map<String, Object> matchData = new HashMap<>();
                        matchData.put("users", matchedUsers);
                        matchData.put("createdAt", FieldValue.serverTimestamp());

                        String matchId = matchedUsers.get(0)
                                + "_" + matchedUsers.get(1);

                        db.collection("matches")
                                .document(matchId)
                                .set(matchData)
                                .addOnSuccessListener(unused -> {
                                    Toast.makeText(
                                            this,
                                            "יש לכם התאמה חדשה! ❤️",
                                            Toast.LENGTH_LONG
                                    ).show();

                                    moveToNextDog();
                                })
                                .addOnFailureListener(e -> actionFailed());

                    } else {
                        moveToNextDog();
                    }
                })
                .addOnFailureListener(e -> actionFailed());
    }

    private void moveToNextDog() {
        currentIndex++;
        showCurrentDog();
    }

    private void setButtonsEnabled(boolean enabled) {
        passButton.setEnabled(enabled);
        likeButton.setEnabled(enabled);

        passButton.setAlpha(enabled ? 1f : 0.5f);
        likeButton.setAlpha(enabled ? 1f : 0.5f);
    }

    private void actionFailed() {
        actionInProgress = false;
        setButtonsEnabled(true);

        Toast.makeText(
                this,
                "לא הצלחנו לבצע את הפעולה. נסו שוב",
                Toast.LENGTH_SHORT
        ).show();
    }

    private void showLoading() {
        dogNameText.setText("טוענים כלבים... 🐾");
        dogLocationText.setText("");
        dogAboutText.setText("");
    }

    private void showEmptyState() {

        dogNameText.setText("אין כרגע כלבים נוספים 🐶");
        dogLocationText.setText("כדאי לחזור מאוחר יותר");
        dogAboutText.setText("בינתיים אפשר לבדוק את ההתאמות והשיחות שלכם ❤️");

        energyChip.setVisibility(View.GONE);
        sizeChip.setVisibility(View.GONE);
        personalityChip.setVisibility(View.GONE);

        photoCounter.setVisibility(View.GONE);
        aiInsightText.setVisibility(View.GONE);
        passButton.setVisibility(View.GONE);
        likeButton.setVisibility(View.GONE);

        dogImage.setImageDrawable(null);
        dogEmoji.setText("🐾");
        dogEmoji.setVisibility(View.VISIBLE);
    }

    private void showLoadError() {

        dogNameText.setText("לא הצלחנו לטעון כלבים");
        dogLocationText.setText("בדקו את החיבור ונסו שוב");
        dogAboutText.setText("");

        Toast.makeText(
                this,
                "שגיאה בטעינת הכלבים",
                Toast.LENGTH_SHORT
        ).show();
    }
}
