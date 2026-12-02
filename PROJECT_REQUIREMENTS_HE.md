# מיפוי תכולות הפרויקט – MiniMatch

הטבלה מתארת את המימוש בקוד. יש לוודא עם המורה שספירת הנושאים והפרשנות שלהם תואמות למחוון הבית־ספרי.

| סעיף במחוון | נושאים שמומשו | מחלקה/ות |
|---|---|---|
| 1 | אפליקציית Android עם חשבונות, פיד, התאמות, שיחות, פרופיל, מדריך מקומות ומפגשי קהילה. | `MainActivity`, `LoginActivity`, `RegisterActivity`, `HomeActivity`, `ProfileActivity`, `MatchesActivity`, `ChatsActivity`, `ChatActivity`, `SpotsActivity`, `EventsActivity` |
| 2 | ציון התאמה משוקלל לפי אנרגיה, אופי, סגנון משחק וגודל; בדיקת העדפות חברתיות וסינון לפי חיסונים/עיקור; מצב זיווג נפרד עם סינון גזע, מין ומסמכים. | `CompatibilityMatcher`, `HomeActivity`, `ProfileActivity` |
| 3 | ממשק מרובה מסכים, אשף פרופיל, פיד עם החלקה, ניווט משותף, מקומות, אירועים וצ׳אט. | `HomeActivity`, `AppNavigation`, `ProfileActivity`, `SpotsActivity`, `EventsActivity`, `MatchesActivity`, `ChatsActivity`, `ChatActivity` |
| 4 | מאזיני לחיצה ומגע/החלקה; בחירת תמונה וצילום בעזרת Activity Result API. | `HomeActivity`, `ProfileActivity`, `SpotsActivity`, `EventsActivity` |
| 5 | **נתיב 2 – מודל מוכן מראש:** ML Kit Image Labeling מנתח תמונות על המכשיר. זיהוי כלב משפיע על האפשרות לסמן לייק; תוויות גזע זמינות משמשות להשוואה מול הגזע המדווח. | `DogPhotoAiAnalyzer`, `HomeActivity` |
| 6 | ViewBinding; קריאת נתוני משתמשים/קהילה מ־Firestore ושימוש בהם בסינון, התאמה ותצוגה. | `HomeActivity`, `ActivityHomeBinding`, `SpotsActivity`, `EventsActivity` |
| 7 | **מסד נתונים מרוחק:** כתיבה וקריאה ב־Cloud Firestore לפרופילים, לייקים, התאמות, שיחות, מקומות, דירוגים ואירועים, כולל עדכוני Snapshot בזמן אמת. | `ProfileActivity`, `HomeActivity`, `MatchesActivity`, `ChatsActivity`, `ChatActivity`, `SpotsActivity`, `EventsActivity`, `DemoDataSeeder` |
| 8 | **אפשרות (2):** תקשורת בין משתמשים ושיתוף נתונים בזמן אמת בסעיף 9; SharedPreferences ו־Camera/Gallery/ActivityResultContract בסעיף 10. | `ChatActivity`, `EventsActivity`, `HomeActivity`, `ProfileActivity`, `AppNavigation` |
| 9 | תקשורת בין מחשבים דרך Firestore; פעילות רב־משתתפים שבה אישורי הגעה והודעות מתעדכנים בזמן אמת. | `ChatActivity`, `EventsActivity` |
| 10 | SharedPreferences לשמירת מצב הממשק; Camera & Gallery; ActivityResultContract. | `HomeActivity`, `AppNavigation`, `ProfileActivity` |

## פרטים על התכונות

- **התאמת משחק:** הבעלים ממלאים פרטי אנרגיה, אופי, סגנון משחק, גודל, מין והעדפות מפגש. האלגוריתם מחשב ציון ונימוק. המשתמש יכול לדרוש התאמה לפי סטטוס חיסונים ועיקור/סירוס; המידע מדווח על ידי הבעלים.
- **מצב זיווג:** מצב נפרד בפיד מציג רק פרופילים שמחפשים זיווג. ניתן לסנן לפי גזע, מין וקיום מסמכים. העלאת מסמך אינה אימות שלו; תוויות המסמכים מציינות זאת.
- **AI:** ML Kit Image Labeling פועל על המכשיר. הוא מזהה כלב ותוויות כלליות; בדיקת גזע אפשרית רק כאשר המודל מחזיר תווית גזע מוכרת. התוצאה אינה תחליף לתעודות או לווטרינר.
- **נתוני הדגמה:** `DemoDataSeeder` מוסיף פעם אחת 14 פרופילי כלבים, מקומות ואירועים. מסמכי הדוגמה מסומנים כלא מאומתים. `DemoChatResponder` מספק תגובות מקומיות מדומות לפי אישיות, ללא שירות LLM חיצוני.
- **תמונות:** צילומי הכלבים שמצורפים לפרויקט הם תמונות Pexels אמיתיות. מקורות התמונות מצוינים בקובץ `IMAGE_CREDITS.md`.
- **אחסון:** אין בפרויקט מסד נתונים מקומי; הפרופילים והפעילות נשמרים ב־Cloud Firestore, ותמונות/מסמכים שהמשתמש מעלה נשמרים ב־Firebase Storage.

## מצב בדיקת הבנייה

קובצי משאבי ה־XML עברו בדיקת תקינות. לא הצלחתי להשלים Build בסביבה הנוכחית: Gradle Wrapper לא מצליח לקרוא את נתיב הפרויקט בעברית, ובהרצה ישירה Gradle נכשל באתחול `native-platform.dll` לפני קומפילציית האפליקציה. לכן נדרשת בדיקת Build והרצה מתוך Android Studio לפני הגשה.
