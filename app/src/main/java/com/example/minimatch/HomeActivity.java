
package com.example.minimatch;

import android.app.AlertDialog;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.MotionEvent;
import android.view.ViewAnimationUtils;
import android.view.ViewGroup;
import android.view.Gravity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import com.example.minimatch.databinding.ActivityHomeBinding;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.fragment.app.FragmentActivity;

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

public class HomeActivity extends FragmentActivity {

    private FirebaseFirestore db;
    private String currentUid;
    private Map<String, Object> currentDogProfile = new HashMap<>();

    private final List<DocumentSnapshot> dogs = new ArrayList<>();
    private int currentIndex = 0;

    private TextView dogNameText;
    private TextView dogLocationText;
    private TextView energyChip;
    private TextView sizeChip;
    private TextView personalityChip;
    private TextView dogAboutText;
    private TextView compatibilityText;
    private TextView safetyNoteText;
    private TextView dogEmoji;
    private TextView photoCounter;
    private TextView swipeStamp;
    private TextView aiInsightText;
    private TextView passButton;
    private TextView likeButton;

    private ImageView dogImage;
    private View dogCard;

    private boolean actionInProgress = false;
    private boolean aiAnalysisPending = false;
    private boolean aiAnalysisSucceeded = false;
    private boolean aiDogDetected = false;
    private boolean breedingModeActive = false;
    private String breedingBreedFilter = "";
    private String breedingGenderFilter = "מין מתאים לזיווג";
    private boolean breedingNeedsPedigree;
    private boolean breedingNeedsGenetics;
    private boolean breedingNeedsVeterinary;
    private int aiRequestId = 0;
    private float swipeStartX;
    private float swipeStartY;
    private ActivityHomeBinding binding;
    private final DogPhotoAiAnalyzer photoAiAnalyzer = new DogPhotoAiAnalyzer();

    @Override
    protected void onDestroy() {
        aiRequestId++;
        photoAiAnalyzer.close();
        super.onDestroy();
    }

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
        breedingModeActive = AppNavigation.isBreedingMode(this);

        binding = ActivityHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .setReorderingAllowed(true)
                    .replace(R.id.pawTipContainer, new PawTipFragment())
                    .commit();
        }

        attachSharedNavigation();

        connectViews();
        updateModeUi(false);
        connectButtons();

        loadDogs();
        DemoDataSeeder.seedIfNeeded(db).addOnSuccessListener(ignored -> loadDogs());
    }

    private void connectViews() {
        dogNameText = binding.dogNameText;
        dogLocationText = binding.dogLocationText;
        energyChip = binding.energyChip;
        sizeChip = binding.sizeChip;
        personalityChip = binding.personalityChip;
        dogAboutText = binding.dogAboutText;
        compatibilityText = binding.compatibilityText;
        safetyNoteText = binding.safetyNoteText;
        dogEmoji = binding.dogEmoji;
        photoCounter = binding.photoCounter;
        swipeStamp = binding.swipeStamp;
        aiInsightText = binding.aiInsightText;
        passButton = binding.passButton;
        likeButton = binding.likeButton;

        dogImage = binding.dogImage;
        dogCard = binding.dogCard;
    }

    private void connectButtons() {
        passButton.setOnClickListener(v -> swipeCard(false));
        likeButton.setOnClickListener(v -> swipeCard(true));
        UiMotion.bindPress(passButton);
        UiMotion.bindPress(likeButton);
        binding.retryButton.setOnClickListener(v -> loadDogs());
        UiMotion.bindPress(binding.retryButton);
        binding.notificationButton.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("איך משתמשים ב־MiniMatch?")
                .setMessage("החליקו ימינה או לחצו על הלב כדי לסמן שאהבתם.\n\n" +
                        "כשלשני הצדדים יש לייק, נוצרת התאמה ואפשר להתחיל לשוחח.\n\n" +
                        "בדיקת התמונה החכמה משתמשת במודל ML Kit שעל המכשיר.")
                .setPositiveButton("הבנתי", (dialog, which) -> dialog.dismiss())
                .show());
        UiMotion.bindPress(binding.notificationButton);
        binding.modeGamesButton.setOnClickListener(v -> animateModeChange(false, v));
        binding.modeBreedingButton.setOnClickListener(v -> animateModeChange(true, v));
        binding.breedingFilterButton.setOnClickListener(v -> showBreedingFilters());
        UiMotion.bindPress(binding.modeGamesButton);
        UiMotion.bindPress(binding.modeBreedingButton);
        UiMotion.bindPress(binding.breedingFilterButton);
        dogCard.setOnTouchListener((view, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) { swipeStartX = event.getRawX(); swipeStartY = event.getRawY(); return true; }
            if (event.getAction() == MotionEvent.ACTION_MOVE) {
                float dx = event.getRawX() - swipeStartX;
                float dy = event.getRawY() - swipeStartY;
                if (Math.abs(dx) > Math.abs(dy) * 1.15f) updateSwipeFeedback(dx);
                return true;
            }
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

    private void updateSwipeFeedback(float dx) {
        if (Math.abs(dx) < dp(12f)) return;
        float strength = Math.min(1f, Math.abs(dx) / dp(115f));
        boolean liked = dx > 0f;
        dogCard.setTranslationX(dx * 0.62f);
        dogCard.setRotation((breedingModeActive ? 0f : -1.1f) + (liked ? 1f : -1f) * strength * 8f);
        swipeStamp.setText(liked ? "יש קליק!" : "ממשיכים" );
        int accent = liked ? Color.rgb(232, 112, 66) : Color.rgb(112, 101, 94);
        GradientDrawable stamp = new GradientDrawable();
        stamp.setColor(accent);
        stamp.setCornerRadius(dp(12f));
        stamp.setStroke((int) dp(2f), Color.WHITE);
        swipeStamp.setBackground(stamp);
        if (swipeStamp.getVisibility() != View.VISIBLE) {
            swipeStamp.setVisibility(View.VISIBLE);
            swipeStamp.setScaleX(0.84f);
            swipeStamp.setScaleY(0.84f);
        }
        swipeStamp.setAlpha(strength);
        swipeStamp.setScaleX(0.84f + 0.16f * strength);
        swipeStamp.setScaleY(0.84f + 0.16f * strength);
    }

    private void animateModeChange(boolean breeding, View anchor) {
        if (breeding == breedingModeActive) return;
        ViewGroup decor = (ViewGroup) getWindow().getDecorView();
        View reveal = new View(this);
        int targetColor = breeding ? Color.rgb(241, 225, 246) : Color.rgb(250, 246, 239);
        reveal.setBackgroundColor(targetColor);
        int[] anchorPosition = new int[2];
        int[] decorPosition = new int[2];
        anchor.getLocationOnScreen(anchorPosition);
        decor.getLocationOnScreen(decorPosition);
        int centerX = anchorPosition[0] - decorPosition[0] + anchor.getWidth() / 2;
        int centerY = anchorPosition[1] - decorPosition[1] + anchor.getHeight() / 2;
        decor.addView(reveal, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        float radius = (float) Math.hypot(Math.max(centerX, decor.getWidth() - centerX),
                Math.max(centerY, decor.getHeight() - centerY));
        Animator transition = ViewAnimationUtils.createCircularReveal(reveal,
                Math.max(0, centerX), Math.max(0, centerY), 0f, radius);
        transition.setDuration(480);
        transition.setInterpolator(new android.view.animation.DecelerateInterpolator(1.35f));
        transition.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                decor.removeView(reveal);
                if (isFinishing() || isDestroyed()) return;
                breedingModeActive = breeding;
                getSharedPreferences(AppNavigation.PREFS, MODE_PRIVATE).edit()
                        .putBoolean(AppNavigation.ACTIVE_BREEDING_MODE, breeding).apply();
                updateModeUi(true);
                loadDogs();
            }
        });
        transition.start();
    }

    private void updateModeUi(boolean replaceNavigation) {
        int accent = breedingModeActive ? Color.rgb(133, 72, 151) : Color.rgb(232, 112, 66);
        int selectedFill = breedingModeActive ? Color.rgb(239, 221, 245) : Color.rgb(255, 236, 222);
        binding.homeRoot.setBackgroundResource(breedingModeActive
                ? R.drawable.dogmatch_breeding_background : R.drawable.dogmatch_home_background);
        binding.homeHeadline.setText(breedingModeActive
                ? "מוצאים התאמה אחראית" : "החבר הבא שלהם מתחיל כאן");
        binding.homeSubtitle.setText(breedingModeActive
                ? "פרופילים שמחפשים זיווג · מסמכים מדווחים ולא מאומתים"
                : "גלו כלבים, מצאו מקומות והצטרפו לטיולים");
        binding.modeGamesButton.setTextColor(breedingModeActive ? Color.rgb(111, 98, 110) : Color.WHITE);
        binding.modeGamesButton.setTypeface(null, breedingModeActive ? android.graphics.Typeface.NORMAL : android.graphics.Typeface.BOLD);
        binding.modeGamesButton.setBackgroundTintList(ColorStateList.valueOf(
                breedingModeActive ? Color.TRANSPARENT : accent));
        binding.modeBreedingButton.setTextColor(breedingModeActive ? Color.WHITE : Color.rgb(111, 98, 110));
        binding.modeBreedingButton.setTypeface(null, breedingModeActive ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        binding.modeBreedingButton.setBackground(breedingModeActive ? roundDrawable(accent, 18) : null);
        binding.breedingFilterButton.setVisibility(breedingModeActive ? View.VISIBLE : View.GONE);
        binding.pawTipContainer.setVisibility(breedingModeActive ? View.GONE : View.VISIBLE);
        binding.likeButton.setBackgroundTintList(ColorStateList.valueOf(accent));
        binding.compatibilityText.setBackgroundTintList(ColorStateList.valueOf(selectedFill));
        binding.compatibilityText.setTextColor(accent);
        binding.aiInsightText.setBackgroundTintList(ColorStateList.valueOf(selectedFill));
        binding.aiInsightText.setTextColor(accent);
        binding.dogCard.setRotation(breedingModeActive ? 0f : -1.1f);
        if (replaceNavigation) {
            View oldNavigation = binding.homeRoot.findViewWithTag("app_navigation");
            if (oldNavigation != null) binding.homeRoot.removeView(oldNavigation);
            attachSharedNavigation();
        }
        setStatusBarColor(breedingModeActive ? Color.rgb(255, 243, 250) : Color.rgb(255, 244, 233));
    }

    private GradientDrawable roundDrawable(int color, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        return drawable;
    }

    private void setStatusBarColor(int color) {
        getWindow().setStatusBarColor(color);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
    }

    private void resetCard() {
        dogCard.animate().cancel();
        dogCard.setTranslationX(0f);
        dogCard.setRotation(0f);
        dogCard.setAlpha(1f);
        swipeStamp.animate().cancel();
        swipeStamp.setVisibility(View.GONE);
        swipeStamp.setAlpha(0f);
        swipeStamp.setScaleX(1f);
        swipeStamp.setScaleY(1f);
    }

    private void swipeCard(boolean liked) {
        if (actionInProgress || currentIndex >= dogs.size()) return;
        if (liked && aiAnalysisPending) {
            Toast.makeText(this, "בדיקת התמונה עדיין מתבצעת", Toast.LENGTH_SHORT).show();
            resetCard(); return;
        }
        if (liked && aiAnalysisSucceeded && !aiDogDetected) {
            Toast.makeText(this, "ה־AI לא זיהה כלב בתמונה. אפשר לדלג.", Toast.LENGTH_LONG).show();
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

    private void attachSharedNavigation() {
        LinearLayout root = binding.homeRoot;
        LinearLayout navigation = AppNavigation.create(this, "home");
        navigation.setTag("app_navigation");
        root.addView(navigation);
    }

    private void loadDogs() {

        dogs.clear();
        currentIndex = 0;

        showLoading();

        db.collection("users")
                .get()
                .addOnSuccessListener(usersSnapshot -> {

                    Set<String> alreadySeen = new HashSet<>();

                    currentDogProfile = new HashMap<>();
                    for (DocumentSnapshot profileDoc : usersSnapshot.getDocuments()) {
                        if (profileDoc.getId().equals(currentUid) && profileDoc.getData() != null) {
                            currentDogProfile = profileDoc.getData();
                            break;
                        }
                    }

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

                                                boolean demoBot = Boolean.TRUE.equals(doc.getBoolean("demoBot"));
                                                if (Boolean.TRUE.equals(doc.getBoolean("isDemo")) && !demoBot) continue;
                                                if (alreadySeen.contains(uid) && !demoBot) continue;

                                                boolean seekingBreeding = isSeekingBreeding(doc);
                                                if (breedingModeActive) {
                                                    if (!seekingBreeding || !passesBreedingFilters(doc)) continue;
                                                } else {
                                                    if (seekingBreeding) continue;
                                                    CompatibilityMatcher.Result match =
                                                            CompatibilityMatcher.evaluate(currentDogProfile, doc.getData());
                                                    if (!match.eligible) continue;
                                                }

                                                dogs.add(doc);
                                            }

                                            dogs.sort((first, second) -> breedingModeActive
                                                    ? Integer.compare(documentCount(second), documentCount(first))
                                                    : Integer.compare(CompatibilityMatcher.evaluate(currentDogProfile,
                                                            second.getData()).score,
                                                    CompatibilityMatcher.evaluate(currentDogProfile,
                                                            first.getData()).score));
                                            showCurrentDog();
                                        })
                                        .addOnFailureListener(e -> showLoadError());
                            })
                            .addOnFailureListener(e -> showLoadError());
                })
                .addOnFailureListener(e -> showLoadError());
    }

    private boolean isSeekingBreeding(DocumentSnapshot profile) {
        return Boolean.TRUE.equals(profile.getBoolean("seekingBreeding"))
                || Boolean.TRUE.equals(profile.getBoolean("breedingMode"));
    }

    private boolean passesBreedingFilters(DocumentSnapshot profile) {
        String breed = valueOrDefault(profile.getString("breed"), "").trim();
        if (!breedingBreedFilter.trim().isEmpty()
                && !breed.toLowerCase(java.util.Locale.ROOT).contains(
                breedingBreedFilter.trim().toLowerCase(java.util.Locale.ROOT))) return false;

        String gender = valueOrDefault(profile.getString("dogGender"), "");
        if ("זכר".equals(breedingGenderFilter) && !"זכר".equals(gender)) return false;
        if ("נקבה".equals(breedingGenderFilter) && !"נקבה".equals(gender)) return false;
        if ("מין מתאים לזיווג".equals(breedingGenderFilter)) {
            String ownerGender = stringValue(currentDogProfile.get("dogGender"));
            if (!ownerGender.isEmpty() && ownerGender.equals(gender)) return false;
        }
        return (!breedingNeedsPedigree || hasDocument(profile, "pedigreeDocumentUrl"))
                && (!breedingNeedsGenetics || hasDocument(profile, "geneticDocumentUrl"))
                && (!breedingNeedsVeterinary || hasDocument(profile, "veterinaryDocumentUrl"));
    }

    private int documentCount(DocumentSnapshot profile) {
        int count = 0;
        if (hasDocument(profile, "pedigreeDocumentUrl")) count++;
        if (hasDocument(profile, "geneticDocumentUrl")) count++;
        if (hasDocument(profile, "veterinaryDocumentUrl")) count++;
        return count;
    }

    private void showBreedingFilters() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding((int) dp(22), (int) dp(8), (int) dp(22), 0);
        form.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        TextView breedLabel = new TextView(this);
        breedLabel.setText("גזע");
        breedLabel.setTextSize(13);
        breedLabel.setTextColor(Color.rgb(64, 48, 67));
        form.addView(breedLabel);
        EditText breedInput = new EditText(this);
        breedInput.setSingleLine(true);
        breedInput.setHint("למשל: גולדן רטריבר");
        breedInput.setText(breedingBreedFilter);
        breedInput.setTextSize(14);
        breedInput.setPadding((int) dp(12), 0, (int) dp(12), 0);
        breedInput.setBackground(roundDrawable(Color.rgb(249, 242, 250), 14));
        form.addView(breedInput, new LinearLayout.LayoutParams(-1, (int) dp(48)));

        Spinner gender = new Spinner(this);
        String[] genders = {"מין מתאים לזיווג", "כל מין", "זכר", "נקבה"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, genders);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        gender.setAdapter(adapter);
        int selected = 0;
        for (int i = 0; i < genders.length; i++) if (genders[i].equals(breedingGenderFilter)) selected = i;
        gender.setSelection(selected);
        LinearLayout.LayoutParams genderParams = new LinearLayout.LayoutParams(-1, (int) dp(48));
        genderParams.topMargin = (int) dp(8);
        form.addView(gender, genderParams);

        CheckBox pedigree = filterCheck("רק עם תעודת יוחסין", breedingNeedsPedigree);
        CheckBox genetics = filterCheck("רק עם בדיקה גנטית", breedingNeedsGenetics);
        CheckBox veterinary = filterCheck("רק עם אישור וטרינרי", breedingNeedsVeterinary);
        form.addView(pedigree);
        form.addView(genetics);
        form.addView(veterinary);

        new AlertDialog.Builder(this)
                .setTitle("סינון פרופילי זיווג")
                .setView(form)
                .setNegativeButton("ניקוי", (dialog, which) -> {
                    breedingBreedFilter = "";
                    breedingGenderFilter = "מין מתאים לזיווג";
                    breedingNeedsPedigree = false;
                    breedingNeedsGenetics = false;
                    breedingNeedsVeterinary = false;
                    loadDogs();
                })
                .setPositiveButton("הצגת תוצאות", (dialog, which) -> {
                    breedingBreedFilter = breedInput.getText().toString().trim();
                    breedingGenderFilter = gender.getSelectedItem().toString();
                    breedingNeedsPedigree = pedigree.isChecked();
                    breedingNeedsGenetics = genetics.isChecked();
                    breedingNeedsVeterinary = veterinary.isChecked();
                    loadDogs();
                })
                .show();
    }

    private CheckBox filterCheck(String label, boolean checked) {
        CheckBox checkBox = new CheckBox(this);
        checkBox.setText(label);
        checkBox.setChecked(checked);
        checkBox.setTextSize(13);
        checkBox.setTextColor(Color.rgb(64, 48, 67));
        checkBox.setButtonTintList(ColorStateList.valueOf(Color.rgb(133, 72, 151)));
        checkBox.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return checkBox;
    }

    private int getDogImage(String name) {
        return DogImages.resourceForName(name);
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

        dogLocationText.setText(city);

        energyChip.setText(valueOrDefault(energy, "לא צוין"));
        sizeChip.setText(valueOrDefault(size, "לא צוין"));
        personalityChip.setText(valueOrDefault(personality, "לא צוין"));

        dogAboutText.setText(
                about == null || about.trim().isEmpty()
                        ? "עוד לא נכתב משהו על הכלב הזה"
                        : about
        );

        CompatibilityMatcher.Result compatibility = breedingModeActive ? null
                : CompatibilityMatcher.evaluate(currentDogProfile, dog.getData());
        compatibilityText.setText(breedingModeActive
                ? "גזע מדווח · " + valueOrDefault(dog.getString("breed"), "לא צוין")
                : "" + compatibility.score + "% התאמה · " + compatibility.reason);
        safetyNoteText.setText(breedingModeActive
                ? breedingDocumentSummary(dog)
                : compatibility.safetyNote);
        if (breedingModeActive) {
            safetyNoteText.setOnClickListener(v -> showBreedingDocuments(dog));
            safetyNoteText.setClickable(true);
        } else {
            safetyNoteText.setOnClickListener(null);
            safetyNoteText.setClickable(false);
        }
        compatibilityText.setVisibility(View.VISIBLE);
        safetyNoteText.setVisibility(View.VISIBLE);

        int playVisibility = breedingModeActive ? View.GONE : View.VISIBLE;
        dogLocationText.setVisibility(breedingModeActive ? View.GONE : View.VISIBLE);
        energyChip.setVisibility(playVisibility);
        sizeChip.setVisibility(playVisibility);
        personalityChip.setVisibility(playVisibility);
        dogAboutText.setVisibility(breedingModeActive ? View.GONE : View.VISIBLE);
        photoCounter.setVisibility(breedingModeActive ? View.GONE : View.VISIBLE);

        binding.retryButton.setVisibility(View.GONE);
        dogCard.setVisibility(View.VISIBLE);
        swipeStamp.setVisibility(View.GONE);
        UiMotion.reveal(dogCard);
        aiInsightText.setVisibility(View.VISIBLE);
        aiInsightText.setText(breedingModeActive
                ? "AI בודק תוויות גזע מוכרות בתמונה…"
                : "בדיקת תמונת הכלב בעזרת AI…");
        setButtonsEnabled(true); likeButton.setEnabled(false); likeButton.setAlpha(0.5f);

        passButton.setVisibility(View.VISIBLE);
        likeButton.setVisibility(View.VISIBLE);

        photoCounter.setText("1/1");

        dogImage.setImageDrawable(null);
        dogEmoji.setVisibility(View.GONE);

        String demoImageKey = dog.getString("demoImageKey");
        int localImage = Boolean.TRUE.equals(dog.getBoolean("demoBot"))
                ? DogImages.resourceForDemoPhoto(demoImageKey) : getDogImage(name);

        if (imageUrl != null && !imageUrl.trim().isEmpty()) {
            loadDogImage(imageUrl);
        } else {
            dogImage.setImageResource(localImage);
            analyzeDogPhoto(BitmapFactory.decodeResource(getResources(), localImage));
        }
    }

    private String valueOrDefault(String value, String fallback) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        return value;
    }

    private String stringValue(Object value) { return value == null ? "" : String.valueOf(value); }

    private boolean breedMatchesLabel(String declared, String label) {
        if (declared == null || label == null) return false;
        String value = declared.toLowerCase(java.util.Locale.ROOT).trim();
        String model = label.toLowerCase(java.util.Locale.ROOT).trim();
        if (value.contains(model) || model.contains(value)) return true;
        String[] aliases;
        switch (model) {
            case "boxer": aliases = new String[]{"בוקסר"}; break;
            case "dalmatian": aliases = new String[]{"דלמטי", "דלמטית"}; break;
            case "basset hound": aliases = new String[]{"באסט", "באסט האונד"}; break;
            case "cavalier": aliases = new String[]{"קאבליר", "קבליר"}; break;
            case "shetland sheepdog": aliases = new String[]{"שלטי", "רועה שטלנדי"}; break;
            case "cairn terrier": aliases = new String[]{"קרן טרייר"}; break;
            case "shikoku": aliases = new String[]{"שיקוקו"}; break;
            default: aliases = new String[0];
        }
        for (String alias : aliases) if (value.contains(alias)) return true;
        return false;
    }

    private boolean sameBreed(String first, String second) {
        String a = first == null ? "" : first.trim().toLowerCase(java.util.Locale.ROOT)
                .replace(" ", "").replace("-", "");
        String b = second == null ? "" : second.trim().toLowerCase(java.util.Locale.ROOT)
                .replace(" ", "").replace("-", "");
        return !a.isEmpty() && a.equals(b);
    }

    private String breedingDocumentSummary(DocumentSnapshot dog) {
        boolean pedigree = hasDocument(dog, "pedigreeDocumentUrl");
        boolean genetic = hasDocument(dog, "geneticDocumentUrl");
        boolean vet = hasDocument(dog, "veterinaryDocumentUrl");
        return "מסמכים שדווחו: יוחסין " + (pedigree ? "✓" : "—")
                + " · גנטי " + (genetic ? "✓" : "—") + " · וטרינרי " + (vet ? "✓" : "—")
                + " · לחצו לפתיחה · לא מאומת";
    }

    private boolean hasDocument(DocumentSnapshot dog, String field) {
        String value = dog.getString(field);
        return value != null && !value.trim().isEmpty();
    }

    private void showBreedingDocuments(DocumentSnapshot dog) {
        String[] keys = {"pedigreeDocumentUrl", "geneticDocumentUrl", "veterinaryDocumentUrl"};
        String[] labels = {"תעודת יוחסין · לא מאומת", "בדיקה גנטית · לא מאומת", "אישור וטרינרי · לא מאומת"};
        java.util.ArrayList<String> availableLabels = new java.util.ArrayList<>();
        java.util.ArrayList<String> availableUrls = new java.util.ArrayList<>();
        for (int i = 0; i < keys.length; i++) {
            String url = dog.getString(keys[i]);
            if (url != null && !url.trim().isEmpty()) {
                availableLabels.add(labels[i]);
                availableUrls.add(url);
            }
        }
        if (availableLabels.isEmpty()) {
            new AlertDialog.Builder(this).setTitle("מסמכי זיווג")
                    .setMessage("עדיין לא הועלו מסמכים לפרופיל.")
                    .setPositiveButton("סגירה", null).show();
            return;
        }
        String[] names = availableLabels.toArray(new String[0]);
        String[] urls = availableUrls.toArray(new String[0]);
        new AlertDialog.Builder(this).setTitle("מסמכים שדווחו על ידי הבעלים")
                .setItems(names, (dialog, which) -> {
                    if (urls[which].startsWith("demo://")) {
                        new AlertDialog.Builder(this).setTitle(names[which])
                                .setMessage("זהו מסמך הדגמה בלבד. הוא לא הועלה בפועל ולא נבדק או אומת על ידי גורם מקצועי.")
                                .setPositiveButton("הבנתי", null).show();
                        return;
                    }
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(urls[which])));
                    } catch (Exception error) {
                        Toast.makeText(this, "לא הצלחנו לפתוח את המסמך", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("סגירה", null)
                .setMessage("המסמכים אינם מאומתים; יש לבדוק מול וטרינר/ית.")
                .show();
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
                    dogImage.setImageResource(R.drawable.dog_pexels_golden);
                    dogEmoji.setVisibility(View.GONE);
                    setAiUnavailable();
                });
    }

    private void analyzeDogPhoto(Bitmap bitmap) {
        final int request = ++aiRequestId;
        aiAnalysisPending = true;
        aiInsightText.setText("מנתחים את התמונה במכשיר…");
        photoAiAnalyzer.analyze(bitmap, new DogPhotoAiAnalyzer.Callback() {
            @Override public void onResult(boolean detected, float confidence) {
                if (request != aiRequestId || isFinishing() || isDestroyed()) return;
                aiAnalysisPending = false; aiAnalysisSucceeded = true; aiDogDetected = detected;
                if (detected && breedingModeActive && currentIndex < dogs.size()
                        && Boolean.TRUE.equals(dogs.get(currentIndex).getBoolean("demoBot"))) {
                    String demoTag = dogs.get(currentIndex).getString("aiBreedTag");
                    aiInsightText.setText("AI זיהה כלב בתמונה · "
                            + (demoTag == null ? "תגית גזע מדומה · לא מאומתת" : demoTag));
                    likeButton.setEnabled(true); likeButton.setAlpha(1f);
                } else if (detected) {
                    aiInsightText.setText(breedingModeActive
                            ? "AI זיהה כלב. בודקים גזע כשיש תווית מתאימה; אחרת מסתמכים על הגזע המדווח."
                            : "AI זיהה כלב • ביטחון " + Math.round(confidence * 100) + "%");
                    likeButton.setEnabled(true); likeButton.setAlpha(1f);
                } else {
                    aiInsightText.setText("AI לא זיהה כלב בתמונה — אפשר לדלג");
                    likeButton.setEnabled(false); likeButton.setAlpha(0.5f);
                }
            }
            @Override public void onUnavailable() {
                if (request == aiRequestId && !isFinishing() && !isDestroyed()) {
                    setAiUnavailable();
                }
            }
            @Override public void onBreedDetected(String breedLabel, float confidence) {
                if (request != aiRequestId || isFinishing() || isDestroyed()
                        || !breedingModeActive
                        || currentIndex >= dogs.size()) return;
                String declaredBreed = dogs.get(currentIndex).getString("breed");
                if (breedMatchesLabel(declaredBreed, breedLabel)) {
                    aiInsightText.setText("AI זיהה " + breedLabel + " בתמונה — תואם לגזע המדווח ("
                            + Math.round(confidence * 100) + "%)");
                } else {
                    aiDogDetected = false;
                    likeButton.setEnabled(false);
                    likeButton.setAlpha(0.5f);
                    aiInsightText.setText("⚠️ AI זיהה " + breedLabel
                            + " אך הגזע המדווח שונה — בדקו מסמכים לפני התאמה");
                }
            }
        });
    }

    private void setAiUnavailable() {
        aiAnalysisPending = false; aiAnalysisSucceeded = false; aiDogDetected = false;
        if (aiInsightText != null) aiInsightText.setText("בדיקת AI לא זמינה כרגע");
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
                    if (document.exists()) { createMatch(otherUid); return; }
                    db.collection("users").document(otherUid).get()
                            .addOnSuccessListener(profile -> {
                                if (Boolean.TRUE.equals(profile.getBoolean("demoBot"))
                                        && Boolean.TRUE.equals(profile.getBoolean("autoLike"))) {
                                    createMatch(otherUid);
                                } else moveToNextDog();
                            }).addOnFailureListener(error -> actionFailed());
                })
                .addOnFailureListener(e -> actionFailed());
    }

    private void createMatch(String otherUid) {
        List<String> matchedUsers = new ArrayList<>();
        matchedUsers.add(currentUid); matchedUsers.add(otherUid); Collections.sort(matchedUsers);
        Map<String, Object> matchData = new HashMap<>();
        matchData.put("users", matchedUsers); matchData.put("createdAt", FieldValue.serverTimestamp());
        String matchId = matchedUsers.get(0) + "_" + matchedUsers.get(1);
        db.collection("matches").document(matchId).set(matchData)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "יש לכם התאמה חדשה", Toast.LENGTH_LONG).show();
                    moveToNextDog();
                }).addOnFailureListener(error -> actionFailed());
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
        dogNameText.setText(breedingModeActive ? "טוענים פרופילי זיווג..." : "טוענים כלבים...");
        dogLocationText.setText("");
        dogAboutText.setText("");
        compatibilityText.setVisibility(View.GONE);
        safetyNoteText.setVisibility(View.GONE);
        binding.retryButton.setVisibility(View.GONE);
        setButtonsEnabled(false);
    }

    private void showEmptyState() {
        dogNameText.setText(breedingModeActive
                ? "אין כרגע פרופילים שמתאימים למסננים"
                : "הגעתם לסוף הרשימה");
        dogLocationText.setText(breedingModeActive
                ? "נסו לשנות את הגזע, המין או דרישות המסמכים"
                : "חזרו בהמשך, או גלו מקומות ואירועים באזור");
        dogAboutText.setText(breedingModeActive
                ? "במצב זיווג מוצגים רק כלבים שסומנו כמחפשים זיווג."
                : "בינתיים תוכלו לבדוק את ההתאמות, המקומות והטיולים שלכם.");
        dogLocationText.setVisibility(breedingModeActive ? View.GONE : View.VISIBLE);
        dogAboutText.setVisibility(breedingModeActive ? View.GONE : View.VISIBLE);
        compatibilityText.setVisibility(View.GONE);
        safetyNoteText.setVisibility(View.GONE);
        binding.retryButton.setVisibility(View.GONE);

        energyChip.setVisibility(View.GONE);
        sizeChip.setVisibility(View.GONE);
        personalityChip.setVisibility(View.GONE);

        photoCounter.setVisibility(View.GONE);
        aiInsightText.setVisibility(View.GONE);
        passButton.setVisibility(View.GONE);
        likeButton.setVisibility(View.GONE);

        dogImage.setImageResource(breedingModeActive
                ? R.drawable.dog_pexels_corgi : R.drawable.dog_pexels_golden);
        dogEmoji.setVisibility(View.GONE);
    }

    private void showLoadError() {

        dogNameText.setText("לא הצלחנו לטעון את הרשימה");
        dogLocationText.setText("בדקו את החיבור ונסו שוב");
        dogAboutText.setText("בדקו את החיבור לאינטרנט ונסו שוב.");
        compatibilityText.setVisibility(View.GONE);
        safetyNoteText.setVisibility(View.GONE);
        dogImage.setImageResource(R.drawable.dog_pexels_golden);
        dogEmoji.setVisibility(View.GONE);
        aiInsightText.setVisibility(View.GONE);
        setButtonsEnabled(false);
        binding.retryButton.setVisibility(View.VISIBLE);
        setButtonsEnabled(false);
        UiMotion.reveal(binding.retryButton);

        Toast.makeText(
                this,
                "שגיאה בטעינת הכלבים",
                Toast.LENGTH_SHORT
        ).show();
    }
}
