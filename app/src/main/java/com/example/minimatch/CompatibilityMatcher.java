package com.example.minimatch;

import java.util.Map;

/** Scores play-date fit and applies the owner's declared meeting preferences. */
public final class CompatibilityMatcher {

    private CompatibilityMatcher() { }

    public static Result evaluate(Map<String, Object> owner, Map<String, Object> candidate) {
        String ownerGender = value(owner, "dogGender");
        String candidateGender = value(candidate, "dogGender");
        String ownerPreference = value(owner, "socialWith");
        String candidatePreference = value(candidate, "socialWith");

        if (!accepts(ownerPreference, candidateGender)
                || !accepts(candidatePreference, ownerGender)) {
            return Result.ineligible("העדפות המפגש לא מתאימות");
        }
        if (enabled(owner, "onlyVaccinatedMatches")
                && !"חיסונים מעודכנים".equals(value(candidate, "vaccinationStatus"))) {
            return Result.ineligible("סינון חיסונים פעיל");
        }
        if (enabled(owner, "onlySterilizedMatches")
                && !"מעוקר/ת".equals(value(candidate, "sterilizationStatus"))) {
            return Result.ineligible("סינון עיקור/סירוס פעיל");
        }

        String ownerEnergy = value(owner, "energy");
        String candidateEnergy = value(candidate, "energy");
        int score = energyScore(ownerEnergy, candidateEnergy)
                + personalityScore(value(owner, "personality"), value(candidate, "personality"))
                + playStyleScore(value(owner, "playStyle"), value(candidate, "playStyle"))
                + sizeScore(value(owner, "size"), value(candidate, "size"))
                + safetyBonus(owner, candidate);

        String playStyle = value(owner, "playStyle");
        String reason;
        if (known(playStyle) && playStyle.equals(value(candidate, "playStyle"))) {
            reason = "שניהם אוהבים " + playStyle;
        } else if (known(ownerEnergy) && ownerEnergy.equals(candidateEnergy)) {
            reason = "לשניהם רמת אנרגיה " + ownerEnergy;
        } else if (known(value(owner, "personality"))
                && value(owner, "personality").equals(value(candidate, "personality"))) {
            reason = "אופי דומה לשותף למשחק";
        } else {
            reason = "שילוב מאוזן של אנרגיה, אופי וגודל";
        }

        return new Result(true, Math.max(35, Math.min(100, score)), reason,
                safetyNote(owner, candidate));
    }

    private static int energyScore(String first, String second) {
        if (!known(first) || !known(second)) return 18;
        int difference = Math.abs(energyLevel(first) - energyLevel(second));
        return difference == 0 ? 35 : difference == 1 ? 20 : 5;
    }

    private static int energyLevel(String value) {
        if (value.contains("גבוה") || value.contains("אנרגטי")) return 3;
        if (value.contains("בינוני")) return 2;
        return 1;
    }

    private static int personalityScore(String first, String second) {
        if (!known(first) || !known(second)) return 15;
        if (first.equals(second)) return 30;
        if ((isCalm(first) && isCalm(second)) || (isSocial(first) && isSocial(second))) return 25;
        if ((isActive(first) && isActive(second)) || (isCalm(first) && isSocial(second))) return 21;
        return 14;
    }

    private static int playStyleScore(String first, String second) {
        if (!known(first) || !known(second)) return 10;
        if (first.equals(second)) return 20;
        return 8;
    }

    private static int sizeScore(String first, String second) {
        if (!known(first) || !known(second)) return 7;
        if (first.equals(second)) return 10;
        if (("קטן".equals(first) && "בינוני".equals(second))
                || ("בינוני".equals(first) && "קטן".equals(second))
                || ("בינוני".equals(first) && "גדול".equals(second))
                || ("גדול".equals(first) && "בינוני".equals(second))) return 7;
        return 4;
    }

    private static int safetyBonus(Map<String, Object> first, Map<String, Object> second) {
        int bonus = 0;
        if ("חיסונים מעודכנים".equals(value(first, "vaccinationStatus"))
                && "חיסונים מעודכנים".equals(value(second, "vaccinationStatus"))) bonus += 3;
        if ("מעוקר/ת".equals(value(first, "sterilizationStatus"))
                && "מעוקר/ת".equals(value(second, "sterilizationStatus"))) bonus += 2;
        return bonus;
    }

    private static String safetyNote(Map<String, Object> first, Map<String, Object> second) {
        boolean vaccines = "חיסונים מעודכנים".equals(value(first, "vaccinationStatus"))
                && "חיסונים מעודכנים".equals(value(second, "vaccinationStatus"));
        boolean sterilized = "מעוקר/ת".equals(value(first, "sterilizationStatus"))
                && "מעוקר/ת".equals(value(second, "sterilizationStatus"));
        String vaccineText = vaccines ? "חיסונים דווחו כמעודכנים" : "כדאי לברר חיסונים לפני המפגש";
        String sterilizationText = sterilized ? "שניהם מעוקרים/מסורסים" : "כדאי לברר סטטוס עיקור/סירוס";
        return vaccineText + " · " + sterilizationText;
    }

    private static boolean accepts(String preference, String otherGender) {
        if (!known(preference) || preference.contains("זכרים ונקבות")) return true;
        if (preference.contains("זכרים בלבד")) return "זכר".equals(otherGender);
        if (preference.contains("נקבות בלבד")) return "נקבה".equals(otherGender);
        return true;
    }

    private static boolean isCalm(String value) {
        return value.contains("רגוע") || value.contains("ביישן");
    }

    private static boolean isSocial(String value) {
        return value.contains("חברותי") || value.contains("חברתי");
    }

    private static boolean isActive(String value) {
        return value.contains("שובב") || value.contains("אנרגטי");
    }

    private static boolean enabled(Map<String, Object> data, String key) {
        return data != null && Boolean.TRUE.equals(data.get(key));
    }

    private static String value(Map<String, Object> data, String key) {
        if (data == null || data.get(key) == null) return "";
        return String.valueOf(data.get(key)).trim();
    }

    private static boolean known(String value) {
        return value != null && !value.trim().isEmpty() && !value.startsWith("בחר");
    }

    public static final class Result {
        public final boolean eligible;
        public final int score;
        public final String reason;
        public final String safetyNote;

        private Result(boolean eligible, int score, String reason, String safetyNote) {
            this.eligible = eligible;
            this.score = score;
            this.reason = reason;
            this.safetyNote = safetyNote;
        }

        private static Result ineligible(String reason) {
            return new Result(false, 0, reason, "");
        }
    }
}
