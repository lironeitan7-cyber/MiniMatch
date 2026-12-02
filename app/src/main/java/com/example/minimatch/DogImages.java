package com.example.minimatch;

import android.app.Activity;
import android.content.Context;
import android.graphics.BitmapFactory;
import android.widget.ImageView;

import com.google.firebase.storage.FirebaseStorage;

/** Resolves the bundled demo portraits and safely falls back to the dog sticker. */
public final class DogImages {

    private DogImages() { }

    public static int resourceForName(String name) {
        if (name == null) return 0;
        switch (name) {
            case "קוקי": case "טדי": case "נלה": case "מייפל": case "פיצי":
            case "פנדה": case "זואי": case "קירה": case "שוקו": case "לילי":
                return R.drawable.dog_pexels_corgi;
            case "מילו": case "לולה": case "צ'ארלי": case "בוני": case "רוקי":
            case "מוקה": case "ליאו": case "דייזי": case "בולט": case "סימבה":
            case "ברונו": case "מקס": case "אמה": case "פאקו": case "ניקו":
            case "ריו": case "במבי": case "דיזל": case "אוסקר": case "אייס":
                return R.drawable.dog_pexels_golden;
            default: break;
        }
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
            default: return R.drawable.dog_pexels_golden;
        }
    }

    public static int resourceForDemoPhoto(String key) {
        if ("corgi".equals(key)) return R.drawable.dog_pexels_corgi;
        if ("play".equals(key)) return R.drawable.dogs_pexels_play;
        return R.drawable.dog_pexels_golden;
    }

    public static void load(Context context, String name, String imageUrl, ImageView target) {
        int localImage = resourceForName(name);
        target.setImageResource(localImage == 0
                ? R.drawable.dogmatch_dog_placeholder
                : localImage);
        target.setScaleType(ImageView.ScaleType.CENTER_CROP);
        target.setContentDescription(name == null ? "כלב" : "תמונה של " + name);

        if (imageUrl == null || imageUrl.trim().isEmpty()) return;
        try {
            FirebaseStorage.getInstance()
                    .getReferenceFromUrl(imageUrl)
                    .getBytes(4 * 1024 * 1024)
                    .addOnSuccessListener(bytes -> {
                        if (context instanceof Activity && ((Activity) context).isDestroyed()) return;
                        android.graphics.Bitmap bitmap = BitmapFactory.decodeByteArray(
                                bytes, 0, bytes.length);
                        if (bitmap != null) target.setImageBitmap(bitmap);
                    });
        } catch (IllegalArgumentException ignored) {
            // The local portrait or illustrated placeholder remains visible.
        }
    }
}
