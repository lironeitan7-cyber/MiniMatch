package com.example.minimatch;

import java.util.Locale;

/** Local, clearly simulated chat replies for seeded demo profiles. */
public final class DemoChatResponder {
    private DemoChatResponder() { }

    public static String reply(String persona, String incoming) {
        String message = incoming == null ? "" : incoming.toLowerCase(Locale.ROOT);
        if (message.contains("פארק") || message.contains("טיול")) {
            return "איזה כיף, אני תמיד שמח/ה לצאת לטיול. איפה נפגשים?";
        }
        if (message.contains("שלום") || message.contains("היי") || message.contains("מה נשמע")) {
            return "היי! נעים להכיר, אני " + mood(persona) + " איך קוראים לחבר/ה שלך?";
        }
        switch (persona == null ? "friendly" : persona) {
            case "energetic": return "יאאא! נשמע מעולה, אני כבר מוכן/ה לרוץ ולשחק!";
            case "playful": return "רגע, יש כדור בתוכנית? אם כן אני בפנים!";
            case "calm": return "נשמע נחמד. אני בעד מפגש רגוע וקצת זמן להכיר.";
            case "senior": return "איזה יופי. טיול נינוח וקצת צל נשמעים מושלם.";
            case "shy": return "נעים לי, אני קצת ביישן/ית בהתחלה אבל מתחמם/ת מהר.";
            case "curious": return "מעניין! ספר/י לי עוד, אני אוהב/ת להכיר מקומות חדשים.";
            default: return "איזה כיף שכתבת! נשמע כמו התחלה של חברות טובה.";
        }
    }

    private static String mood(String persona) {
        if ("energetic".equals(persona) || "playful".equals(persona)) return "כלב/ה מלא/ת אנרגיה";
        if ("senior".equals(persona) || "calm".equals(persona)) return "חבר/ה רגוע/ה";
        return "כלב/ה סקרן/ית";
    }
}
