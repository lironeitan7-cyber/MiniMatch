package com.example.minimatch;

import android.graphics.Bitmap;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.label.ImageLabel;
import com.google.mlkit.vision.label.ImageLabeling;
import com.google.mlkit.vision.label.ImageLabeler;
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions;

/** On-device dog image check used to keep the profile discovery flow relevant. */
public final class DogPhotoAiAnalyzer {

    public interface Callback {
        void onResult(boolean dogDetected, float confidence);
        void onUnavailable();
        default void onBreedDetected(String breedLabel, float confidence) { }
    }

    private final ImageLabeler labeler = ImageLabeling.getClient(
            new ImageLabelerOptions.Builder()
                    .setConfidenceThreshold(0.35f)
                    .build());

    public void analyze(Bitmap bitmap, Callback callback) {
        if (bitmap == null || callback == null) {
            if (callback != null) callback.onUnavailable();
            return;
        }

        InputImage image = InputImage.fromBitmap(bitmap, 0);
        labeler.process(image)
                .addOnSuccessListener(labels -> {
                    float confidence = 0f;
                    String breedLabel = null;
                    float breedConfidence = 0f;
                    for (ImageLabel label : labels) {
                        String name = label.getText();
                        if (name != null && (name.equalsIgnoreCase("dog")
                                || name.equalsIgnoreCase("puppy"))) {
                            confidence = Math.max(confidence, label.getConfidence());
                        }
                        if (isKnownBreedLabel(name) && label.getConfidence() > breedConfidence) {
                            breedLabel = name;
                            breedConfidence = label.getConfidence();
                        }
                    }
                    callback.onResult(confidence >= 0.35f, confidence);
                    if (breedLabel != null && breedConfidence >= 0.45f) {
                        callback.onBreedDetected(breedLabel, breedConfidence);
                    }
                })
                .addOnFailureListener(error -> callback.onUnavailable());
    }

    private boolean isKnownBreedLabel(String label) {
        if (label == null) return false;
        String value = label.toLowerCase(java.util.Locale.ROOT);
        return value.equals("shetland sheepdog") || value.equals("boxer")
                || value.equals("cavalier") || value.equals("dalmatian")
                || value.equals("cairn terrier") || value.equals("shikoku")
                || value.equals("basset hound");
    }

    public void close() {
        labeler.close();
    }
}
