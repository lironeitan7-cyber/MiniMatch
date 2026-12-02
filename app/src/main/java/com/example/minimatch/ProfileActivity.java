package com.example.minimatch;

import android.graphics.Bitmap;
import java.io.ByteArrayOutputStream;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.Manifest;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.BitmapFactory;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.Spinner;
import android.widget.ArrayAdapter;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ProfileActivity extends AppCompatActivity {

    private EditText dogName, dogAge, breed, city, about;
    private Spinner sizeSpinner, energySpinner, personalitySpinner;
    private Spinner playStyleSpinner, dogGenderSpinner, socialWithSpinner;
    private Spinner vaccinationSpinner, sterilizationSpinner;
    private CheckBox onlyVaccinatedToggle, onlySterilizedToggle;
    private CheckBox breedingModeToggle;
    private Button saveButton, imageButton;
    private ImageView imagePreview;

    private FirebaseFirestore db;
    private FirebaseUser user;
    private FirebaseStorage storage;
    private LocalDogProfileDatabase localProfileDatabase;
    private final ExecutorService localDatabaseExecutor = Executors.newSingleThreadExecutor();
    private TextView title;

    private Uri selectedImageUri;
    private Bitmap selectedImageBitmap;
    private ActivityResultLauncher<String> galleryLauncher;
    private ActivityResultLauncher<Void> cameraLauncher;
    private ActivityResultLauncher<String> cameraPermissionLauncher;
    private ActivityResultLauncher<String> breedingDocumentLauncher;
    private String existingImageUrl = "";
    private String activeBreedingDocumentKey;
    private final Map<String, String> breedingDocumentUrls = new HashMap<>();
    private final Map<String, TextView> breedingDocumentLabels = new HashMap<>();

    private boolean profileExists = false;
    private LinearLayout profileSummary;
    private LinearLayout profileForm;
    private LinearLayout[] wizardSteps;
    private TextView wizardProgress;
    private TextView summaryName;
    private TextView summaryDetails;
    private ImageView summaryImage;
    private Button previousStepButton;
    private Button nextStepButton;
    private int wizardStep = 0;
    private boolean wizardHasRendered = false;

    private final int orange = Color.rgb(232, 112, 66);
    private final int dark = Color.rgb(66, 56, 49);
    private final int background = Color.rgb(255, 244, 233);
    private final int muted = Color.rgb(142, 126, 115);
    private final int white = Color.WHITE;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();
        localProfileDatabase = new LocalDogProfileDatabase(this);
        galleryLauncher = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) {
                selectedImageUri = uri; selectedImageBitmap = null;
                imagePreview.setImageURI(uri);
                imageButton.setText("תמונה נבחרה מהגלריה ✓");
                UiMotion.reveal(imagePreview);
            }
        });
        cameraLauncher = registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), bitmap -> {
            if (bitmap != null) {
                selectedImageBitmap = bitmap; selectedImageUri = null;
                imagePreview.setImageBitmap(bitmap);
                imageButton.setText("תמונה צולמה ✓");
                UiMotion.reveal(imagePreview);
            }
        });
        cameraPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), granted -> {
                    if (granted) {
                        cameraLauncher.launch(null);
                    } else {
                        Toast.makeText(this, "כדי לצלם תמונת פרופיל צריך לאשר גישה למצלמה.",
                                Toast.LENGTH_LONG).show();
                    }
                });
        breedingDocumentLauncher = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null && activeBreedingDocumentKey != null) uploadBreedingDocument(uri);
        });

        getWindow().setStatusBarColor(background);
        getWindow().setNavigationBarColor(background);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR |
                        View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        );

        createScreen();
        loadProfile();
    }

    @Override
    protected void onDestroy() {
        localDatabaseExecutor.shutdown();
        super.onDestroy();
    }

    private void createScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.dogmatch_home_background);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(18), dp(20), dp(24));
        content.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(AppNavigation.create(this, "profile"));
        setContentView(root);

        title = text("הפרופיל שלי", 26, true);
        content.addView(title);
        TextView subtitle = text("הכל מתחיל בהיכרות טובה", 14, false);
        subtitle.setTextColor(muted);
        LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(-1, -2);
        subParams.topMargin = dp(4); subParams.bottomMargin = dp(18);
        content.addView(subtitle, subParams);

        profileSummary = new LinearLayout(this);
        profileSummary.setOrientation(LinearLayout.VERTICAL);
        profileSummary.setPadding(dp(18), dp(18), dp(18), dp(18));
        profileSummary.setBackground(rounded(white, 22));
        profileSummary.setElevation(dp(3));
        profileSummary.setVisibility(View.GONE);
        content.addView(profileSummary, new LinearLayout.LayoutParams(-1, -2));
        summaryImage = new ImageView(this);
        summaryImage.setImageResource(R.drawable.dog_pexels_golden);
        summaryImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
        summaryImage.setClipToOutline(true);
        profileSummary.addView(summaryImage, new LinearLayout.LayoutParams(-1, dp(220)));
        summaryName = text("הכלב שלי", 24, true);
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(-1, -2);
        nameParams.topMargin = dp(15); profileSummary.addView(summaryName, nameParams);
        summaryDetails = text("", 14, false); summaryDetails.setTextColor(muted);
        LinearLayout.LayoutParams detailsParams = new LinearLayout.LayoutParams(-1, -2);
        detailsParams.topMargin = dp(6); profileSummary.addView(summaryDetails, detailsParams);
        Button edit = actionButton("עריכת פרטים", orange, white);
        Button restart = actionButton("מילוי מחדש", Color.rgb(238, 240, 236), dark);
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(-1, dp(50));
        actionParams.topMargin = dp(12); profileSummary.addView(edit, actionParams);
        LinearLayout.LayoutParams restartParams = new LinearLayout.LayoutParams(-1, dp(48));
        restartParams.topMargin = dp(7); profileSummary.addView(restart, restartParams);
        edit.setOnClickListener(v -> showWizard());
        restart.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("מתחילים מחדש?")
                .setMessage("השאלון ייפתח כדי שתוכלו לעדכן את כל הפרטים.")
                .setNegativeButton("ביטול", null)
                .setPositiveButton("פתיחת השאלון", (d, w) -> { resetWizardFields(); showWizard(); })
                .show());

        profileForm = new LinearLayout(this);
        profileForm.setOrientation(LinearLayout.VERTICAL);
        content.addView(profileForm, new LinearLayout.LayoutParams(-1, -2));
        wizardProgress = text("שלב 1 מתוך 4", 14, true);
        wizardProgress.setTextColor(Color.rgb(34, 77, 73));
        profileForm.addView(wizardProgress);
        wizardSteps = new LinearLayout[4];
        for (int i = 0; i < wizardSteps.length; i++) {
            wizardSteps[i] = new LinearLayout(this);
            wizardSteps[i].setOrientation(LinearLayout.VERTICAL);
            wizardSteps[i].setPadding(dp(18), dp(18), dp(18), dp(18));
            wizardSteps[i].setBackground(rounded(white, 22));
            wizardSteps[i].setElevation(dp(3));
            LinearLayout.LayoutParams pageParams = new LinearLayout.LayoutParams(-1, -2);
            pageParams.topMargin = dp(10); profileForm.addView(wizardSteps[i], pageParams);
        }
        TextView[] pageTitles = {text("קודם נכיר", 20, true), text("איך הוא אוהב לבלות?", 20, true),
                text("פרטים שעוזרים לשמור על מפגש טוב", 19, true), text("עוד כמה דברים קטנים", 20, true)};
        for (int i = 0; i < 4; i++) wizardSteps[i].addView(pageTitles[i]);

        LinearLayout basics = wizardSteps[0];
        imagePreview = new ImageView(this);
        imagePreview.setImageResource(R.drawable.dog_pexels_golden);
        imagePreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        imagePreview.setBackground(rounded(Color.rgb(232, 235, 229), 18));
        imagePreview.setClipToOutline(true);
        LinearLayout.LayoutParams imageParams = new LinearLayout.LayoutParams(-1, dp(170));
        imageParams.topMargin = dp(14); basics.addView(imagePreview, imageParams);
        imageButton = actionButton("בחירת תמונה", Color.rgb(228, 240, 236), Color.rgb(34, 77, 73));
        LinearLayout.LayoutParams imgBtnParams = new LinearLayout.LayoutParams(-1, dp(46));
        imgBtnParams.topMargin = dp(8); basics.addView(imageButton, imgBtnParams);
        imageButton.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("בחירת תמונה")
                .setItems(new CharSequence[]{"בחירה מהגלריה", "צילום עכשיו"}, (d, which) -> {
                    if (which == 0) galleryLauncher.launch("image/*");
                    else cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
                }).setNegativeButton("ביטול", null).show());
        addField(basics, "השם שלו", dogName = createField("למשל: מקס"));
        dogAge = createField("גיל בשנים"); dogAge.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        addField(basics, "בן כמה הוא?", dogAge);
        addField(basics, "מה הגזע?", breed = createField("למשל: גולדן רטריבר"));
        addField(basics, "עיר מגורים", city = createField("העיר שלכם"));

        LinearLayout personality = wizardSteps[1];
        addSpinnerField(personality, "מה הגודל שלו?", new String[]{"בחר גודל", "קטן", "בינוני", "גדול"}, 0);
        addSpinnerField(personality, "רמת האנרגיה", new String[]{"בחר רמת אנרגיה", "רגועה", "בינונית", "גבוהה"}, 1);
        addSpinnerField(personality, "איך האופי שלו?", new String[]{"בחר אופי", "חברותי", "שובב", "רגוע", "ביישן", "אנרגטי"}, 2);
        addSpinnerField(personality, "סגנון המשחק האהוב", new String[]{"בחר סגנון משחק", "ריצות ארוכות", "משחקי כדור", "משחק רגוע", "מפגש חברתי"}, 3);

        LinearLayout safety = wizardSteps[2];
        addSpinnerField(safety, "מין הכלב", new String[]{"בחרו מין", "זכר", "נקבה"}, 4);
        addSpinnerField(safety, "עם מי נוח לו להיפגש?", new String[]{"בחרו העדפה", "זכרים ונקבות", "זכרים בלבד", "נקבות בלבד"}, 5);
        addSpinnerField(safety, "סטטוס חיסונים", new String[]{"בחרו סטטוס", "חיסונים מעודכנים", "חלקיים/בתהליך", "לא ידוע"}, 6);
        addSpinnerField(safety, "עיקור או סירוס", new String[]{"בחרו סטטוס", "מעוקר/ת", "עדיין לא", "לא ידוע"}, 7);
        onlyVaccinatedToggle = createFilterToggle("להציג רק כלבים עם חיסונים מעודכנים"); safety.addView(onlyVaccinatedToggle);
        onlySterilizedToggle = createFilterToggle("להציג רק כלבים מעוקרים או מסורסים"); safety.addView(onlySterilizedToggle);

        LinearLayout more = wizardSteps[3];
        about = createField("מה הוא אוהב? מה כדאי לדעת?");
        about.setSingleLine(false); about.setMinLines(3); about.setGravity(Gravity.RIGHT | Gravity.TOP);
        addField(more, "כמה מילים עליו", about);
        TextView breedingTitle = text("מסלול זיווג אחראי", 18, true);
        LinearLayout.LayoutParams breedTitleParams = new LinearLayout.LayoutParams(-1, -2);
        breedTitleParams.topMargin = dp(18); more.addView(breedingTitle, breedTitleParams);
        breedingModeToggle = createFilterToggle("הכלב מחפש זיווג"); more.addView(breedingModeToggle);
        TextView breedingInfo = text("התמונות עוזרות ל-AI לזהות כלב וגזעים מוכרים. מסמכים שהועלו מוצגים כלא מאומתים.", 12, false);
        breedingInfo.setTextColor(muted); more.addView(breedingInfo);
        addBreedingDocumentButton(more, "תעודת יוחסין", "pedigreeDocumentUrl");
        addBreedingDocumentButton(more, "בדיקה גנטית", "geneticDocumentUrl");
        addBreedingDocumentButton(more, "אישור וטרינרי", "veterinaryDocumentUrl");

        previousStepButton = actionButton("חזרה", Color.rgb(238, 240, 236), dark);
        nextStepButton = actionButton("המשך", Color.rgb(34, 77, 73), white);
        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL); controls.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout.LayoutParams ctl = new LinearLayout.LayoutParams(0, dp(52), 1);
        ctl.setMargins(dp(4), dp(12), dp(4), 0); controls.addView(nextStepButton, ctl);
        LinearLayout.LayoutParams ctl2 = new LinearLayout.LayoutParams(0, dp(52), 1);
        ctl2.setMargins(dp(4), dp(12), dp(4), 0); controls.addView(previousStepButton, ctl2);
        profileForm.addView(controls);
        previousStepButton.setOnClickListener(v -> setWizardStep(wizardStep - 1));
        nextStepButton.setOnClickListener(v -> { if (wizardStep < 3) setWizardStep(wizardStep + 1); else saveProfile(); });
        saveButton = nextStepButton;
        UiMotion.bindPress(nextStepButton); UiMotion.bindPress(previousStepButton);
        setWizardStep(0);
        UiMotion.reveal(content);
    }

    private TextView text(String value, int size, boolean bold) {
        TextView view = new TextView(this); view.setText(value); view.setTextSize(size);
        view.setTextColor(dark); view.setGravity(Gravity.RIGHT);
        view.setTypeface(Typeface.create("sans-serif-rounded", bold ? Typeface.BOLD : Typeface.NORMAL));
        return view;
    }

    private Button actionButton(String label, int fill, int foreground) {
        Button button = new Button(this); button.setText(label); button.setAllCaps(false);
        button.setTextColor(foreground); button.setTextSize(14); button.setTypeface(null, Typeface.BOLD);
        button.setBackground(rounded(fill, 16)); UiMotion.bindPress(button); return button;
    }

    private void showWizard() {
        profileSummary.setVisibility(View.GONE);
        profileForm.setVisibility(View.VISIBLE);
        setWizardStep(0);
        UiMotion.reveal(profileForm);
    }

    private void setWizardStep(int step) {
        int previousStep = wizardStep;
        wizardStep = Math.max(0, Math.min(3, step));
        for (int i = 0; i < wizardSteps.length; i++) wizardSteps[i].setVisibility(i == wizardStep ? View.VISIBLE : View.GONE);
        LinearLayout page = wizardSteps[wizardStep];
        page.animate().cancel();
        if (wizardHasRendered && previousStep != wizardStep) {
            page.setAlpha(0f);
            page.setTranslationY(dp(9));
            page.animate().alpha(1f).translationY(0f).setDuration(220)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator(1.4f)).start();
        } else {
            page.setAlpha(1f);
            page.setTranslationY(0f);
        }
        wizardHasRendered = true;
        wizardProgress.setText("שלב " + (wizardStep + 1) + " מתוך 4");
        previousStepButton.setVisibility(wizardStep == 0 ? View.INVISIBLE : View.VISIBLE);
        nextStepButton.setText(wizardStep == 3 ? (profileExists ? "שמירת עדכון" : "יצירת הפרופיל") : "המשך");
    }

    private void resetWizardFields() {
        dogName.setText(""); dogAge.setText(""); breed.setText(""); city.setText(""); about.setText("");
        for (Spinner spinner : new Spinner[]{sizeSpinner, energySpinner, personalitySpinner, playStyleSpinner,
                dogGenderSpinner, socialWithSpinner, vaccinationSpinner, sterilizationSpinner}) spinner.setSelection(0);
        onlyVaccinatedToggle.setChecked(false); onlySterilizedToggle.setChecked(false); breedingModeToggle.setChecked(false);
        breedingDocumentUrls.clear(); existingImageUrl = ""; selectedImageUri = null; selectedImageBitmap = null;
        for (TextView label : breedingDocumentLabels.values()) label.setText("לא הועלה · לא מאומת");
        imagePreview.setImageResource(R.drawable.dog_pexels_golden);
    }

    private void loadProfile() {

        saveButton.setEnabled(false);
        saveButton.setText("טוענים את הפרופיל...");

        db.collection("users")
                .document(user.getUid())
                .get()
                .addOnSuccessListener(document -> {

                    if (document.exists()) {
                        Map<String, Object> profile = document.getData();
                        if (profile != null) {
                            cacheProfileLocally(profile);
                            showProfile(profile);
                        }

                    } else {

                        profileExists = false;
                        title.setText("בואו נכיר");
                        profileSummary.setVisibility(View.GONE);
                        profileForm.setVisibility(View.VISIBLE);
                        setWizardStep(0);
                        saveButton.setText("המשך");
                    }

                    saveButton.setEnabled(true);
                    // Keep the wizard navigation listener installed in createScreen().
                })
                .addOnFailureListener(this::loadCachedProfileAfterNetworkError);
    }

    private void showProfile(Map<String, Object> profile) {
        profileExists = true;
        dogName.setText(profileText(profile, "dogName"));
        dogAge.setText(profileText(profile, "dogAge"));
        breed.setText(profileText(profile, "breed"));
        city.setText(profileText(profile, "city"));
        about.setText(profileText(profile, "about"));
        setSpinnerValue(sizeSpinner, profileText(profile, "size"));
        setSpinnerValue(energySpinner, profileText(profile, "energy"));
        setSpinnerValue(personalitySpinner, profileText(profile, "personality"));
        setSpinnerValue(playStyleSpinner, profileText(profile, "playStyle"));
        setSpinnerValue(dogGenderSpinner, profileText(profile, "dogGender"));
        setSpinnerValue(socialWithSpinner, profileText(profile, "socialWith"));
        setSpinnerValue(vaccinationSpinner, profileText(profile, "vaccinationStatus"));
        setSpinnerValue(sterilizationSpinner, profileText(profile, "sterilizationStatus"));
        onlyVaccinatedToggle.setChecked(Boolean.TRUE.equals(profile.get("onlyVaccinatedMatches")));
        onlySterilizedToggle.setChecked(Boolean.TRUE.equals(profile.get("onlySterilizedMatches")));
        breedingModeToggle.setChecked(Boolean.TRUE.equals(profile.get("seekingBreeding"))
                || Boolean.TRUE.equals(profile.get("breedingMode")));
        loadBreedingDocument(profileText(profile, "pedigreeDocumentUrl"), "pedigreeDocumentUrl");
        loadBreedingDocument(profileText(profile, "geneticDocumentUrl"), "geneticDocumentUrl");
        loadBreedingDocument(profileText(profile, "veterinaryDocumentUrl"), "veterinaryDocumentUrl");

        existingImageUrl = profileText(profile, "imageUrl");
        summaryName.setText(value(profileText(profile, "dogName"), "הכלב שלי"));
        String age = profileText(profile, "dogAge");
        summaryDetails.setText(value(profileText(profile, "breed"), "גזע לא צוין")
                + " · " + (age.isEmpty() ? "גיל לא צוין" : age + " שנים") + "\n"
                + value(profileText(profile, "city"), "מיקום לא צוין")
                + " · " + value(profileText(profile, "energy"), "אופי לא צוין"));
        summaryImage.setImageResource(DogImages.resourceForName(profileText(profile, "dogName")));
        imagePreview.setImageResource(DogImages.resourceForName(profileText(profile, "dogName")));
        if (!existingImageUrl.isEmpty()) loadProfileImage(existingImageUrl);
        title.setText("הפרופיל שלי");
        profileForm.setVisibility(View.GONE);
        profileSummary.setVisibility(View.VISIBLE);
        UiMotion.reveal(profileSummary);
        saveButton.setText("שמירת עדכון");
        saveButton.setEnabled(true);
        // Keep the wizard navigation listener installed in createScreen().
        imageButton.setEnabled(true);
    }

    private void loadCachedProfileAfterNetworkError(Exception error) {
        if (localDatabaseExecutor.isShutdown()) return;
        localDatabaseExecutor.execute(() -> {
            Map<String, Object> cached = localProfileDatabase.readProfile(user.getUid());
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (cached == null) {
                    saveButton.setText("טעינה נכשלה · לנסות שוב");
                    saveButton.setEnabled(true);
                    saveButton.setOnClickListener(v -> loadProfile());
                    Toast.makeText(this, "לא הצלחנו לטעון את הפרופיל. בדקו את החיבור ונסו שוב.",
                            Toast.LENGTH_LONG).show();
                    return;
                }
                showProfile(cached);
                Toast.makeText(this, "מוצג עותק מקומי שמור. התחברו לרשת כדי לסנכרן שינויים.",
                        Toast.LENGTH_LONG).show();
            });
        });
    }

    private void cacheProfileLocally(Map<String, Object> profile) {
        if (localDatabaseExecutor.isShutdown()) return;
        Map<String, Object> copy = new HashMap<>(profile);
        localDatabaseExecutor.execute(() -> localProfileDatabase.saveProfile(user.getUid(), copy));
    }

    private String profileText(Map<String, Object> profile, String key) {
        Object value = profile.get(key);
        return value == null ? "" : String.valueOf(value);
    }

    private String value(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value;
    }

    private void addBreedingDocumentButton(LinearLayout card, String title, String key) {
        Button button = new Button(this);
        button.setText("העלאת " + title);
        button.setAllCaps(false);
        button.setTextColor(dark);
        button.setBackground(rounded(Color.rgb(238, 240, 236), 14));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(46));
        params.topMargin = dp(7);
        card.addView(button, params);
        TextView label = new TextView(this);
        label.setText("לא הועלה מסמך");
        label.setTextSize(11);
        label.setTextColor(muted);
        card.addView(label);
        breedingDocumentLabels.put(key, label);
        button.setOnClickListener(v -> {
            activeBreedingDocumentKey = key;
            breedingDocumentLauncher.launch("*/*");
        });
        UiMotion.bindPress(button);
    }

    private void loadBreedingDocument(String url, String key) {
        if (url == null || url.trim().isEmpty()) return;
        breedingDocumentUrls.put(key, url);
        TextView label = breedingDocumentLabels.get(key);
        if (label != null) label.setText(url.startsWith("demo://")
                ? "מסמך הדגמה · לא מאומת" : "הועלה · לא מאומת");
    }

    private void uploadBreedingDocument(Uri uri) {
        String mime = getContentResolver().getType(uri);
        if (mime == null || !(mime.equals("application/pdf") || mime.startsWith("image/"))) {
            Toast.makeText(this, "אפשר להעלות קובץ PDF או תמונה בלבד", Toast.LENGTH_LONG).show();
            return;
        }
        String key = activeBreedingDocumentKey;
        TextView label = breedingDocumentLabels.get(key);
        if (label != null) label.setText("מעלים את המסמך...");
        StorageReference reference = storage.getReference().child("breeding_documents")
                .child(user.getUid()).child(key + "_" + System.currentTimeMillis());
        reference.putFile(uri)
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) throw task.getException();
                    return reference.getDownloadUrl();
                })
                .addOnSuccessListener(downloadUri -> {
                    String downloadUrl = downloadUri.toString();
                    breedingDocumentUrls.put(key, downloadUrl);
                    if (label != null) label.setText("הועלה · לא מאומת");
                    Map<String, Object> update = new HashMap<>();
                    update.put(key, downloadUrl);
                    update.put(key.replace("Url", "Status"), "הועלה על ידי הבעלים · לא אומת");
                    db.collection("users").document(user.getUid()).set(update, SetOptions.merge());
                    Toast.makeText(this, "המסמך נשמר. יש לוודא אותו מול וטרינר/ית.", Toast.LENGTH_LONG).show();
                })
                .addOnFailureListener(error -> {
                    if (label != null) label.setText("ההעלאה נכשלה · אפשר לנסות שוב");
                    Toast.makeText(this, "לא הצלחנו להעלות את המסמך", Toast.LENGTH_SHORT).show();
                });
    }

    private void loadProfileImage(String imageUrl) {

        try {
            StorageReference imageRef =
                    storage.getReferenceFromUrl(imageUrl);

            imageRef.getBytes(5 * 1024 * 1024)
                    .addOnSuccessListener(bytes -> {
                        Bitmap image = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                        if (image != null) { imagePreview.setImageBitmap(image); summaryImage.setImageBitmap(image); }
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(this,
                                    "לא הצלחנו לטעון את תמונת הכלב",
                                    Toast.LENGTH_SHORT).show());

        } catch (Exception e) {
            Toast.makeText(this,
                    "כתובת התמונה אינה תקינה",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void setSpinnerValue(Spinner spinner, String value) {

        if (value == null) return;

        ArrayAdapter adapter = (ArrayAdapter) spinner.getAdapter();

        for (int i = 0; i < adapter.getCount(); i++) {
            if (adapter.getItem(i).toString().equals(value)) {
                spinner.setSelection(i);
                return;
            }
        }
    }

    private void addSpinnerField(LinearLayout card, String label,
                                 String[] options, int spinnerNumber) {

        TextView text = new TextView(this);
        text.setText(label);
        text.setTextSize(14);
        text.setTextColor(dark);
        text.setTypeface(null, Typeface.BOLD);
        text.setGravity(Gravity.RIGHT);

        LinearLayout.LayoutParams labelParams =
                new LinearLayout.LayoutParams(-1, -2);
        labelParams.setMargins(0, dp(18), 0, dp(6));
        card.addView(text, labelParams);

        Spinner spinner = new Spinner(this);
        spinner.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                options
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        spinner.setAdapter(adapter);
        spinner.setBackground(rounded(
                Color.rgb(250, 247, 242), 13
        ));

        card.addView(spinner,
                new LinearLayout.LayoutParams(-1, dp(52)));

        if (spinnerNumber == 0) {
            sizeSpinner = spinner;
        } else if (spinnerNumber == 1) {
            energySpinner = spinner;
        } else if (spinnerNumber == 2) {
            personalitySpinner = spinner;
        } else if (spinnerNumber == 3) {
            playStyleSpinner = spinner;
        } else if (spinnerNumber == 4) {
            dogGenderSpinner = spinner;
        } else if (spinnerNumber == 5) {
            socialWithSpinner = spinner;
        } else if (spinnerNumber == 6) {
            vaccinationSpinner = spinner;
        } else {
            sterilizationSpinner = spinner;
        }
    }

    private CheckBox createFilterToggle(String label) {
        CheckBox toggle = new CheckBox(this);
        toggle.setText(label);
        toggle.setTextSize(13);
        toggle.setTextColor(dark);
        toggle.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        toggle.setButtonTintList(ColorStateList.valueOf(orange));
        return toggle;
    }

    private void addField(LinearLayout card, String labelText,
                          EditText field) {

        TextView label = new TextView(this);
        label.setText(labelText);
        label.setTextSize(14);
        label.setTextColor(dark);
        label.setTypeface(null, Typeface.BOLD);
        label.setGravity(Gravity.RIGHT);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, dp(18), 0, dp(6));

        card.addView(label, params);
        card.addView(field);
    }

    private EditText createField(String hint) {

        EditText field = new EditText(this);

        field.setHint(hint);
        field.setTextSize(15);
        field.setTextColor(dark);
        field.setHintTextColor(muted);
        field.setPadding(dp(14), dp(10), dp(14), dp(10));

        field.setBackground(rounded(
                Color.rgb(250, 247, 242), 13
        ));

        field.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
        field.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        field.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        field.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);

        field.setInputType(
                android.text.InputType.TYPE_CLASS_TEXT |
                        android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        );

        field.setImeOptions(EditorInfo.IME_ACTION_NEXT);

        field.setLayoutParams(
                new LinearLayout.LayoutParams(-1, dp(52))
        );

        return field;
    }

    private void saveProfile() {

        String name = dogName.getText().toString().trim();
        String ageText = dogAge.getText().toString().trim();
        String dogBreed = breed.getText().toString().trim();
        String dogCity = city.getText().toString().trim();
        String dogAbout = about.getText().toString().trim();

        if (name.isEmpty() || ageText.isEmpty() ||
                dogBreed.isEmpty() || dogCity.isEmpty()) {

            Toast.makeText(this,
                    "יש למלא את כל הפרטים",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (sizeSpinner.getSelectedItemPosition() == 0 ||
                energySpinner.getSelectedItemPosition() == 0 ||
                personalitySpinner.getSelectedItemPosition() == 0 ||
                playStyleSpinner.getSelectedItemPosition() == 0 ||
                dogGenderSpinner.getSelectedItemPosition() == 0 ||
                socialWithSpinner.getSelectedItemPosition() == 0 ||
                vaccinationSpinner.getSelectedItemPosition() == 0 ||
                sterilizationSpinner.getSelectedItemPosition() == 0) {

            Toast.makeText(this,
                    "יש להשלים את פרטי ההתאמה והבטיחות",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        int age;

        try {
            age = Integer.parseInt(ageText);
        } catch (NumberFormatException e) {
            Toast.makeText(this,
                    "יש להזין גיל תקין",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (age < 0 || age > 30) {
            Toast.makeText(this,
                    "יש להזין גיל בין 0 ל-30",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> profile = new HashMap<>();

        profile.put("dogName", name);
        profile.put("dogAge", age);
        profile.put("breed", dogBreed);
        profile.put("city", dogCity);
        profile.put("size", sizeSpinner.getSelectedItem().toString());
        profile.put("energy", energySpinner.getSelectedItem().toString());
        profile.put("personality", personalitySpinner.getSelectedItem().toString());
        profile.put("playStyle", playStyleSpinner.getSelectedItem().toString());
        profile.put("dogGender", dogGenderSpinner.getSelectedItem().toString());
        profile.put("socialWith", socialWithSpinner.getSelectedItem().toString());
        profile.put("vaccinationStatus", vaccinationSpinner.getSelectedItem().toString());
        profile.put("sterilizationStatus", sterilizationSpinner.getSelectedItem().toString());
        profile.put("onlyVaccinatedMatches", onlyVaccinatedToggle.isChecked());
        profile.put("onlySterilizedMatches", onlySterilizedToggle.isChecked());
        profile.put("seekingBreeding", breedingModeToggle.isChecked());
        profile.put("seekingBreeding", breedingModeToggle.isChecked());
        profile.put("breedingMode", breedingModeToggle.isChecked());
        profile.put("about", dogAbout);
        profile.put("email", user.getEmail());
        profile.put("ownerName", user.getDisplayName());
        profile.putAll(breedingDocumentUrls);
        for (String key : new String[]{"pedigreeDocumentUrl", "geneticDocumentUrl", "veterinaryDocumentUrl"}) {
            if (!breedingDocumentUrls.containsKey(key)) profile.put(key, FieldValue.delete());
        }

        saveButton.setEnabled(false);
        imageButton.setEnabled(false);
        saveButton.setText("שומרים את הפרופיל...");

        if (selectedImageUri != null) {
            uploadImageAndSave(profile);
        } else if (selectedImageBitmap != null) {
            uploadBitmapAndSave(profile);
        } else {
            saveProfileToFirestore(profile, existingImageUrl);
        }
    }

    private void uploadBitmapAndSave(Map<String, Object> profile) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        selectedImageBitmap.compress(Bitmap.CompressFormat.JPEG, 88, output);
        byte[] imageBytes = output.toByteArray();

        StorageReference imageRef = storage.getReference()
                .child("dog_images")
                .child(user.getUid() + ".jpg");

        imageRef.putBytes(imageBytes)
                .addOnSuccessListener(taskSnapshot ->
                        imageRef.getDownloadUrl()
                                .addOnSuccessListener(uri -> {
                                    existingImageUrl = uri.toString();
                                    saveProfileToFirestore(profile, existingImageUrl);
                                })
                                .addOnFailureListener(this::uploadFailed))
                .addOnFailureListener(this::uploadFailed);
    }

    private void uploadImageAndSave(Map<String, Object> profile) {

        StorageReference imageRef = storage.getReference()
                .child("dog_images")
                .child(user.getUid() + ".jpg");

        imageRef.putFile(selectedImageUri)
                .addOnSuccessListener(taskSnapshot ->
                        imageRef.getDownloadUrl()
                                .addOnSuccessListener(uri -> {
                                    existingImageUrl = uri.toString();
                                    saveProfileToFirestore(
                                            profile, existingImageUrl);
                                })
                                .addOnFailureListener(e ->
                                        uploadFailed(e)))
                .addOnFailureListener(e -> uploadFailed(e));
    }

    private void saveProfileToFirestore(Map<String, Object> profile,
                                        String imageUrl) {

        if (imageUrl != null && !imageUrl.isEmpty()) {
            profile.put("imageUrl", imageUrl);
        } else profile.put("imageUrl", FieldValue.delete());

        cacheProfileLocally(profile);

        db.collection("users")
                .document(user.getUid())
                .set(profile, SetOptions.merge())
                .addOnSuccessListener(unused -> {

                    profileExists = true;

                    Toast.makeText(this, "הפרופיל נשמר", Toast.LENGTH_SHORT).show();
                    loadProfile();
                })
                .addOnFailureListener(e -> {

                    saveButton.setEnabled(true);
                    imageButton.setEnabled(true);
                    saveButton.setText(profileExists
                            ? "שמירת עדכון"
                            : "יצירת הפרופיל");

                    Toast.makeText(this,
                            "שמירת הפרופיל נכשלה: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    private void uploadFailed(Exception e) {

        saveButton.setEnabled(true);
        imageButton.setEnabled(true);
        saveButton.setText(profileExists
                ? "שמירת עדכון"
                : "יצירת הפרופיל");

        Toast.makeText(this,
                "העלאת התמונה נכשלה: " + e.getMessage(),
                Toast.LENGTH_LONG).show();
    }

    private void goHome() {
        Intent intent = new Intent(this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP |
                Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private GradientDrawable rounded(int color, int radius) {

        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    private int dp(int value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density);
    }
}
