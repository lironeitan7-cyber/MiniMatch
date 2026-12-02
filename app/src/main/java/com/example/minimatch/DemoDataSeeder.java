package com.example.minimatch;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Idempotent demonstration profiles, places and pack events for presentations. */
public final class DemoDataSeeder {
    private static final String MARKER = "dogmatch_demo_v1";

    private DemoDataSeeder() { }

    public static Task<Void> seedIfNeeded(FirebaseFirestore db) {
        return db.collection("demoMeta").document(MARKER).get().continueWithTask(task -> {
            if (!task.isSuccessful()) throw task.getException();
            if (task.getResult() != null && task.getResult().exists()) return Tasks.<Void>forResult(null);
            WriteBatch batch = db.batch();
            for (Map.Entry<String, Map<String, Object>> entry : dogs().entrySet()) {
                batch.set(db.collection("users").document(entry.getKey()), entry.getValue(), SetOptions.merge());
            }
            for (Map.Entry<String, Map<String, Object>> entry : places().entrySet()) {
                batch.set(db.collection("dogFriendlySpots").document(entry.getKey()), entry.getValue(), SetOptions.merge());
            }
            for (Map.Entry<String, Map<String, Object>> entry : events().entrySet()) {
                batch.set(db.collection("packEvents").document(entry.getKey()), entry.getValue(), SetOptions.merge());
            }
            Map<String, Object> marker = new HashMap<>();
            marker.put("seededAt", FieldValue.serverTimestamp());
            marker.put("profileCount", dogs().size());
            marker.put("demoOnly", true);
            batch.set(db.collection("demoMeta").document(MARKER), marker);
            return batch.commit();
        });
    }

    private static Map<String, Map<String, Object>> dogs() {
        Map<String, Map<String, Object>> all = new LinkedHashMap<>();
        addDog(all, "01", "לולה", "גולדן רטריבר", 3, "גדול", "גבוהה", "חברותית", "ריצות ארוכות", "נקבה", false, "energetic", "golden", false);
        addDog(all, "02", "ברונו", "מעורב", 5, "גדול", "בינונית", "רגוע", "משחק רגוע", "זכר", false, "calm", "mix", false);
        addDog(all, "03", "קוקי", "קורגי", 2, "קטן", "גבוהה", "שובבה", "משחקי כדור", "נקבה", false, "playful", "corgi", false);
        addDog(all, "04", "רוקי", "רועה גרמני", 4, "גדול", "גבוהה", "חברותי", "ריצות ארוכות", "זכר", false, "energetic", "mix", false);
        addDog(all, "05", "דייזי", "גולדן רטריבר", 4, "גדול", "בינונית", "עדינה", "מפגש חברתי", "נקבה", true, "gentle", "golden", true);
        addDog(all, "06", "מוקה", "פודל", 6, "בינוני", "בינונית", "חכמה", "משחקי כדור", "נקבה", false, "clever", "mix", false);
        addDog(all, "07", "פאקו", "ביגל", 3, "בינוני", "גבוהה", "סקרן", "טיולים ארוכים", "זכר", false, "curious", "play", false);
        addDog(all, "08", "מייפל", "קבליר", 7, "קטן", "רגועה", "רגועה", "משחק רגוע", "נקבה", false, "senior", "corgi", false);
        addDog(all, "09", "מקס", "גולדן רטריבר", 3, "גדול", "גבוהה", "שובב", "ריצות ארוכות", "זכר", true, "energetic", "golden", true);
        addDog(all, "10", "טדי", "קורגי", 4, "קטן", "בינונית", "חברותי", "מפגש חברתי", "זכר", true, "friendly", "corgi", true);
        addDog(all, "11", "נלה", "קורגי", 3, "קטן", "גבוהה", "שובבה", "משחקי כדור", "נקבה", true, "playful", "corgi", false);
        addDog(all, "12", "דיזל", "רועה גרמני", 5, "גדול", "גבוהה", "בטוח בעצמו", "ריצות ארוכות", "זכר", true, "confident", "mix", false);
        addDog(all, "13", "במבי", "מעורב", 2, "בינוני", "בינונית", "ביישנית", "משחק רגוע", "נקבה", false, "shy", "mix", false);
        addDog(all, "14", "אוסקר", "ביגל", 8, "בינוני", "רגועה", "נינוח", "טיול נינוח", "זכר", false, "senior", "play", false);
        return all;
    }

    private static void addDog(Map<String, Map<String, Object>> all, String number, String name,
                               String breed, int age, String size, String energy, String personality,
                               String playStyle, String gender, boolean breeding, String persona,
                               String imageKey, boolean autoLike) {
        String uid = "demo_dog_" + number;
        Map<String, Object> dog = new HashMap<>();
        dog.put("dogName", name);
        dog.put("breed", breed);
        dog.put("dogAge", age);
        dog.put("city", number.endsWith("1") || number.endsWith("3") ? "תל אביב" : "רמת גן");
        dog.put("size", size);
        dog.put("energy", energy);
        dog.put("personality", personality);
        dog.put("playStyle", playStyle);
        dog.put("dogGender", gender);
        dog.put("socialWith", "זכרים ונקבות");
        dog.put("vaccinationStatus", "חיסונים מעודכנים");
        dog.put("sterilizationStatus", breeding ? "עדיין לא" : "מעוקר/ת");
        dog.put("about", aboutFor(persona));
        dog.put("ownerName", "בעל/ת הכלב");
        dog.put("demoBot", true);
        dog.put("demoPersona", persona);
        dog.put("demoImageKey", imageKey);
        dog.put("autoLike", autoLike);
        dog.put("seekingBreeding", breeding);
        dog.put("breedingMode", breeding);
        dog.put("aiBreedTag", "תגית דמו: " + breed + " · לא מאומתת");
        if (breeding) {
            dog.put("pedigreeDocumentUrl", "demo://pedigree/" + uid);
            dog.put("geneticDocumentUrl", "demo://genetic/" + uid);
            dog.put("veterinaryDocumentUrl", "demo://veterinary/" + uid);
            dog.put("pedigreeDocumentStatus", "מסמך דמו · לא מאומת");
            dog.put("geneticDocumentStatus", "מסמך דמו · לא מאומת");
            dog.put("veterinaryDocumentStatus", "מסמך דמו · לא מאומת");
        }
        all.put(uid, dog);
    }

    private static String aboutFor(String persona) {
        switch (persona) {
            case "energetic": return "מוכן/ה לריצה, משחק ולחברים חדשים בכל שעה.";
            case "calm": return "אוהב/ת טיולים רגועים, צל וקצת תשומת לב.";
            case "playful": return "כדור, חטיף, עוד כדור — זו תוכנית היום.";
            case "senior": return "חבר/ה ותיק/ה שמעדיפ/ה טיול נינוח וחיבוקים.";
            case "shy": return "מתחממ/ת לאט, אבל אחרי היכרות נפתח/ת.";
            case "curious": return "מריח/ה כל שיח ומוצא/ת חברים בכל מסלול.";
            default: return "מחפש/ת חברים טובים וזמן איכות בחוץ.";
        }
    }

    private static Map<String, Map<String, Object>> places() {
        Map<String, Map<String, Object>> all = new LinkedHashMap<>();
        addPlace(all, "spot_dogpark_yarkon", "פארק הכלבים הירקון", "פארק לכלבים", "תל אביב", "גני יהושע, תל אביב", "יש צל וקערת מים ליד הכניסה", 4.8, 26, 4);
        addPlace(all, "spot_cafe_paws", "קפה פטס", "בית קפה", "תל אביב", "רחוב דיזנגוף 88, תל אביב", "קערות מים בחוץ ומקום לעגלה", 4.6, 18, 2);
        addPlace(all, "spot_beach_herzliya", "חוף הכלבים", "חוף מותר", "הרצליה", "חוף אכדיה, הרצליה", "עדיף להגיע מוקדם כשפחות חם", 4.7, 14, 3);
        addPlace(all, "spot_park_ramatgan", "גינת הכלבים הלאומית", "פארק לכלבים", "רמת גן", "הפארק הלאומי, רמת גן", "שער כפול ואזור נפרד לכלבים קטנים", 4.5, 21, 5);
        addPlace(all, "spot_hotel_haifa", "מלון חברים על ארבע", "מלון", "חיפה", "שדרות הנשיא 101, חיפה", "מקבלים כלבים ומספקים קערה בחדר", 4.4, 9, 1);
        return all;
    }

    private static void addPlace(Map<String, Map<String, Object>> all, String id, String name,
                                 String category, String city, String address, String tip,
                                 double rating, long ratings, long activeDogs) {
        Map<String, Object> place = new HashMap<>();
        place.put("name", name); place.put("category", category); place.put("city", city);
        place.put("address", address); place.put("latestTip", tip); place.put("averageRating", rating);
        place.put("ratingTotal", Math.round(rating * ratings)); place.put("ratingCount", ratings);
        place.put("activeDogsCount", activeDogs);
        place.put("activeDogNames", Arrays.asList("לולה", "ברונו", "קוקי", "רוקי", "דייזי").subList(0, (int) activeDogs));
        place.put("demoData", true); place.put("createdAt", FieldValue.serverTimestamp());
        all.put(id, place);
    }

    private static Map<String, Map<String, Object>> events() {
        Map<String, Map<String, Object>> all = new LinkedHashMap<>();
        addEvent(all, "event_yarkon_saturday", "טיול שבת בבוקר בירקון", "תל אביב", "כניסה צפונית לפארק הירקון", "שבת · 08:00", "כל הגדלים", "קל", Arrays.asList("demo_dog_01", "demo_dog_03", "demo_dog_04"), Arrays.asList("לולה (גולדן רטריבר, גדול)", "קוקי (קורגי, קטן)", "רוקי (רועה גרמני, גדול)"));
        addEvent(all, "event_corgi_meetup", "מפגש קורגי בגינה", "רמת גן", "הפארק הלאומי · שער מזרחי", "יום שישי · 17:30", "קטנים", "קל", Arrays.asList("demo_dog_03", "demo_dog_10", "demo_dog_11"), Arrays.asList("קוקי (קורגי, קטן)", "טדי (קורגי, קטן)", "נלה (קורגי, קטן)"));
        addEvent(all, "event_forest_walk", "מסלול יער בן שמן", "מודיעין", "חניון מצפה מודיעין", "יום ראשון · 07:15", "בינוניים וגדולים", "בינוני", Arrays.asList("demo_dog_02", "demo_dog_07"), Arrays.asList("ברונו (מעורב, גדול)", "פאקו (ביגל, בינוני)"));
        addEvent(all, "event_puppy_social", "מפגש גורים וחיברות", "תל אביב", "גינת הכלבים בגני יהושע", "יום רביעי · 16:00", "גורים", "קל", Arrays.asList("demo_dog_05", "demo_dog_09"), Arrays.asList("דייזי (גולדן רטריבר, גדול)", "מקס (גולדן רטריבר, גדול)"));
        return all;
    }

    private static void addEvent(Map<String, Map<String, Object>> all, String id, String title,
                                 String city, String place, String when, String size, String difficulty,
                                 List<String> uids, List<String> names) {
        Map<String, Object> attendees = new HashMap<>();
        for (int i = 0; i < Math.min(uids.size(), names.size()); i++) attendees.put(uids.get(i), names.get(i));
        Map<String, Object> event = new HashMap<>();
        event.put("title", title); event.put("city", city); event.put("place", place);
        event.put("when", when); event.put("size", size); event.put("difficulty", difficulty);
        event.put("organizerUid", "demo_dog_01"); event.put("attendeeCount", (long) names.size());
        event.put("attendeeUids", new ArrayList<>(uids)); event.put("attendees", attendees);
        event.put("demoData", true); event.put("createdAt", FieldValue.serverTimestamp());
        all.put(id, event);
    }
}
