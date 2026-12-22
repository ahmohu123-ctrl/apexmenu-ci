package com.apex.menu.ui;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;

/**
 * The menu's Arabic, in the voice the launcher already uses.
 *
 * <p>The words here are not translations invented for the game window: they follow the
 * launcher's own Arabic, which is Egyptian and plain - "دوّر", "افتح", "مفيش", "شغال" -
 * so a player who reads the launcher reads the same voice here.
 *
 * <p>Mod names, loader names, Modrinth and version strings are never in this table. They
 * are proper nouns, and translating one is the fastest way to make the screen useless.
 */
public final class Strings {
   private Strings() {
   }

   private static final Map<String, String> AR = new HashMap<>();

   static {
      // the tabs
      AR.put("MODS", "المودات");
      AR.put("HUD OVERLAYS", "عناصر الشاشة");
      AR.put("PERFORMANCE", "الأداء");
      AR.put("KEYSTROKES", "المفاتيح");
      AR.put("COSMETICS", "الشكل");
      AR.put("KEYBINDS", "أزرار التحكم");
      AR.put("PROFILES", "البروفايلات");

      // the chrome around the list
      AR.put("APEX", "أبيكس");
      AR.put("CLIENT", "كلاينت");
      AR.put("CLIENT SETTINGS", "إعدادات الكلاينت");
      AR.put("UPDATE", "تحديث");
      AR.put("Search mods...", "ابحث عن مود...");
      AR.put("Download mods", "نزّل مودات");
      AR.put("Open mods folder", "افتح فولدر المودات");
      AR.put("BACK TO MENU", "رجوع للقائمة");
      AR.put("SHIFT & APPLY", "Shift وتطبيق");
      AR.put("SAVE & APPLY", "حفظ وتطبيق");
      AR.put("Reset to Default", "رجوع للافتراضي");
      AR.put("Download mods", "نزّل مودات");
      AR.put("Open mods Folder", "افتح فولدر المودات");
      AR.put("SOON", "قريب");
      AR.put("ON", "شغال");
      AR.put("OFF", "مقفول");
      AR.put("LOAD", "حمّل");

      // the sidebar
      AR.put("Library", "المكتبة");
      AR.put("Keystrokes", "المفاتيح");
      AR.put("Keystrokes (WASD)", "المفاتيح (WASD)");
      AR.put("FPS Counter", "عداد الفريمات");
      AR.put("FPS & Ping", "الفريمات والبينج");
      AR.put("General", "عام");
      AR.put("Minimap & Radar", "الخريطة والرادار");
      AR.put("Armor Status", "حالة الدروع");
      AR.put("Crosshair", "علامة التصويب");
      AR.put("Crosshair Editor", "ظبط علامة التصويب");
      AR.put("Rendering", "الرسم");
      AR.put("Entities", "الكائنات");
      AR.put("Overlay", "الطبقة");
      AR.put("Layout", "الترتيب");
      AR.put("Theme", "الثيم");
      AR.put("Panel", "اللوحة");
      AR.put("Effects", "المؤثرات");
      AR.put("Menu", "القائمة");
      AR.put("Vanilla", "الأصلي");
      AR.put("Profiles", "البروفايلات");
      AR.put("Saved profiles", "البروفايلات المحفوظة");
      AR.put("No profiles yet", "مفيش بروفايلات لسه");
      AR.put("Save current settings", "احفظ الإعدادات الحالية");
      AR.put("Default Layout", "الترتيب الافتراضي");
      AR.put("HUD", "الهود");
      AR.put("soon", "قريب");
      AR.put("chunks", "تشانك");
      AR.put("shadows", "ظلال");
      AR.put("flat", "مسطح");

      // ---- batch two: the settings rows themselves, label and the line under it ----
      // HUD overlays
      AR.put("HUD Background", "خلفية العناصر");
      AR.put("Soft panel behind every overlay", "لوحة خفيفة ورا كل عنصر");
      AR.put("Move HUD elements", "حرّك العناصر");
      AR.put("Drag the overlays with a snap grid", "اسحب العناصر، وبتتثبت على شبكة");
      AR.put("Coordinates", "الإحداثيات");
      AR.put("Show XYZ under the overlays", "بتعرض XYZ تحت العناصر");
      AR.put("Keystrokes Mod", "مود المفاتيح");
      AR.put("WASD keys, lit while pressed", "أزرار WASD بتنوّر لما تضغطها");
      AR.put("Ping Counter", "عداد البينج");
      AR.put("Server latency in ms", "تأخير السيرفر بالمللي");
      AR.put("Live frames per second", "عدد الفريمات في الثانية");
      AR.put("Keystrokes Overlay", "عنصر المفاتيح");
      AR.put("Master switch for the overlay", "المفتاح الرئيسي للعنصر");
      AR.put("Key Background", "خلفية المفاتيح");
      AR.put("Draw a panel behind the keys", "لوحة ورا أزرار المفاتيح");
      AR.put("Key Size", "حجم المفاتيح");
      AR.put("Scale of the key boxes", "كبر مربعات المفاتيح");
      AR.put("Sprint Key", "زر الجري");
      AR.put("Show the sprint key", "بتعرض زر الجري");

      // performance
      AR.put("FPS Limit", "حد الفريمات");
      AR.put("Caps the frame rate", "بيحد أعلى عدد فريمات");
      AR.put("Render Distance", "مسافة الرندر");
      AR.put("Chunks drawn around you", "عدد الشانكات حواليك");
      AR.put("Entity Shadows", "ظل الكائنات");
      AR.put("Shadow under each entity", "ظل تحت كل كائن");
      AR.put("View Bobbing", "اهتزاز الكاميرا");
      AR.put("Camera bob while walking", "الكاميرا بتهتز وانت ماشي");
      AR.put("APEX Animations", "حركة أبيكس");
      AR.put("Motion inside APEX screens", "الحركة جوه شاشات أبيكس");

      // cosmetics
      AR.put("Corner Radius", "انحناء الأطراف");
      AR.put("Roundness of panels and rows", "قد إيه الأطراف مدوّرة");
      AR.put("Panel Opacity", "شفافية اللوحات");
      AR.put("Darkness of the glass panels", "غُمق لوحات الزجاج");
      AR.put("Glow Effects", "توهج");
      AR.put("Soft glow on active elements", "توهج خفيف على العناصر الشغالة");
      AR.put("Menu Blur", "تمويه القائمة");
      AR.put("Blur the world behind the menu", "بيموّه العالم ورا القائمة");

      // vanilla and profiles
      AR.put("Minecraft Controls...", "تحكم ماينكرافت...");
      AR.put("Open the vanilla controls screen", "بيفتح شاشة التحكم الأصلية");
      AR.put("Vanilla Pause Menu", "قائمة الإيقاف الأصلية");
      AR.put("Use Minecraft's own pause screen, with APEX CLIENT SETTINGS inside it",
             "بتستخدم شاشة الإيقاف بتاعة ماينكرافت، و APEX CLIENT SETTINGS جواها");
      AR.put("Check for Updates", "تشييك على التحديثات");
      AR.put("Open the APEX update screen", "بيفتح شاشة تحديث أبيكس");
      AR.put("Save Current Settings", "احفظ الإعدادات الحالية");
      AR.put("Store this setup as a profile", "بيحفظ الإعدادات دي كبروفايل");

      // the row controls and the values they cycle through
      AR.put("OPEN", "افتح");
      AR.put("Key arrangement", "ترتيب المفاتيح");
      AR.put("How the counter is drawn", "شكل عداد الفريمات");
      AR.put("Style", "النوع");
      AR.put("Boxed", "بإطار");
      AR.put("Plain", "من غير إطار");
      AR.put("Compact", "مضغوط");
      AR.put("Minimal", "بسيط");

      // ---- batch three: the update, pause, servers and download screens ----
      AR.put("APEX UPDATE", "تحديث أبيكس");
      AR.put("Checking for updates...", "بنتشيك على التحديثات...");
      AR.put("Apex Client is on the newest build.", "أبيكس على أحدث نسخة.");
      AR.put("No download needed", "مش محتاج تنزيل");
      AR.put("Ready to Download", "جاهز للتنزيل");
      AR.put("Release Notes", "ملاحظات الإصدار");
      AR.put("Release notes are in the box above", "ملاحظات الإصدار في الصندوق اللي فوق");
      AR.put("Remind Me Later", "فكّرني بعدين");
      AR.put("Restart after update", "إعادة التشغيل بعد التحديث");
      AR.put("Update Now", "حدّث دلوقتي");
      AR.put("Re-check", "شيّك تاني");
      AR.put("not published", "مش منشور");
      AR.put(" (Recommended)", " (مستحسن)");
      AR.put("Opened the download page in your browser", "فتحت صفحة التنزيل في المتصفح");
      AR.put("No download source published yet", "مفيش مصدر تنزيل منشور لسه");

      AR.put("APEX CLIENT SETTINGS", "إعدادات أبيكس");
      // the title screen's own rows: the four that the miss log named as English on an
      // Arabic front door. MULTIPLAYER keeps the words the server screen already uses.
      AR.put("SINGLEPLAYER", "لعب لوحدك");
      AR.put("MULTIPLAYER", "اللعب الجماعي");
      AR.put("MOD LIBRARY & MANAGER", "مكتبة المودات وإدارتها");
      AR.put("QUIT GAME", "اقفل اللعبة");
      AR.put("Not affiliated with Mojang Studios", "مش تابع لموجانج");
      AR.put("Performance Boost: ", "تحسين الأداء: ");
      AR.put("Loaded Shaders: ", "الشيدرز المحمّلة: ");
      AR.put("None", "مفيش");
      AR.put("BACK TO GAME", "رجوع للعبة");
      AR.put("DISCONNECT / QUIT TO TITLE", "قطع الاتصال أو الخروج للقائمة");
      AR.put("OPTIONS...", "الإعدادات");
      AR.put("STATISTICS", "الإحصائيات");
      AR.put("ADVANCEMENTS", "الإنجازات");
      AR.put("OPEN TO LAN", "افتح للشبكة المحلية");
      AR.put("LAN world", "عالم LAN");
      AR.put("LAN sharing", "المشاركة على LAN");
      AR.put("Already shared on the LAN", "متشارك على LAN بالفعل");
      AR.put("Connected to Server", "متصل بسيرفر");
      AR.put("Connected to Singleplayer World", "متصل بعالم فردي");
      AR.put("Could not publish on ports 25565-25570", "مقدرتش أنشر على البورتات 25565-25570");

      AR.put("APEX SERVERS & REALMS", "سيرفرات وريلمز أبيكس");
      AR.put("BACK", "رجوع");
      AR.put("No servers saved yet - add one in MULTIPLAYER and it appears here.",
             "مفيش سيرفرات محفوظة لسه، ضيف واحد من اللعب الجماعي وهيبان هنا.");

      AR.put("DOWNLOAD MODS", "نزّل مودات");
      AR.put("INSTALLED", "متثبت");
      AR.put("Search Modrinth...", "ابحث في Modrinth...");
      AR.put("Searching Modrinth...", "بيدوّر في Modrinth...");
      AR.put("Loading Modrinth...", "بيحمّل Modrinth...");
      AR.put("No connection to Modrinth. The rest of the menu still works.",
             "مفيش اتصال بـ Modrinth. باقي القائمة شغالة عادي.");
      AR.put("Getting the mod ready", "بيجهّز المود");
      AR.put("You will be back in your world in a moment", "هترجع لعالمك في لحظة");



      AR.put("Seven tabs: MODS, HUD, PERFORMANCE, KEYS, COSMETICS, BINDS, PROFILES",
            "سبع تبويبات: المودات، عناصر الشاشة، الأداء، المفاتيح، الشكل، أزرار التحكم، البروفايلات");
      AR.put("Sidebar groups with icons and live values", "مجموعات في الشريط الجانبي بأيقونات وقيم بتتغير");
      AR.put("Real toggles, dropdowns and draggable sliders", "مفاتيح تشغيل وقوائم وشرائط بتتسحب");
      AR.put("Settings saved to config/apexmenu.json instantly", "الإعدادات بتتحفظ في config/apexmenu.json على طول");
      AR.put("PERFORMANCE drives vanilla FPS cap, distance, particles", "الأداء بيتحكم في حد الفريمات والمسافة والبارتكلز");
      AR.put("Keystrokes: layout, key size, background", "المفاتيح: الترتيب، حجم الزرار، الخلفية");
      AR.put("Profile snapshots you can save and reload", "نسخ من البروفايل تحفظها وترجعها");
      AR.put("Update screen with changelog and update check", "شاشة تحديث فيها الجديد وفحص التحديث");
      AR.put("No update feed is configured for this build - showing the installed build.",
            "مفيش مصدر تحديثات متظبط في النسخة دي، فبوريك النسخة اللي متثبتة.");
      AR.put("not published", "مش منشور لسه");
      AR.put("Remind Me Later", "فكّرني بعدين");
      AR.put("Release Notes", "ملاحظات الإصدار");
      AR.put("Update Now", "حدّث دلوقتي");
      AR.put("Checking for updates...", "بيشيّك على التحديثات...");
      AR.put("A new version of Apex Client is ready to download and install.", "فيه نسخة جديدة من أبيكس كلينت جاهزة تتنزّل وتتثبت.");
      AR.put("Apex Client is on the newest build.", "أبيكس كلينت على آخر نسخة.");
      AR.put("Release notes are in the box above", "ملاحظات الإصدار في الصندوق اللي فوق");
      AR.put("APEX CLIENT MENU", "قائمة أبيكس");
      AR.put("Online", "متصل");
      AR.put("Offline", "مش متصل");
      AR.put("PRESS A KEY", "اضغط زرار");
      AR.put("Saved and applied", "اتحفظ واتطبق");
      AR.put("Could not save the settings file - the log has the reason", "مقدرتش أحفظ ملف الإعدادات، والسبب في اللوج");
      AR.put("APEX MENU", "قائمة أبيكس");
      AR.put("MODS  |  HUD", "المودات  |  عناصر الشاشة");
      AR.put("glow", "لمعة");
      AR.put("controls", "التحكم");
      AR.put("unknown", "مش معروف");
   }

   /** True when the client is set to Arabic, which is the only case this table is used. */
   public static boolean arabic() {
      try {
         String code = Minecraft.getInstance().options.languageCode;
         return code != null && code.toLowerCase().startsWith("ar");
      } catch (Throwable t) {
         return false;
      }
   }

   /** The Arabic for a whole string, or the string itself when it is not ours to translate. */

   /**
    * Lines the screens build at runtime - a version number, a mod name - cannot be looked
    * up whole. These prefixes are matched instead, so the fixed part is Arabic and the
    * thing appended to it (a version, a name) is left exactly as it came.
    */
   private static final Map<String, String> PRE = new HashMap<>();

   static {
      PRE.put("New Version: v", "النسخة الجديدة: v");
      PRE.put("Current Version: v", "النسخة الحالية: v");
      PRE.put("This build: v", "النسخة اللي عندك: v");
      PRE.put("You're up to date (v", "إنت على آخر نسخة (v");
      PRE.put("WHAT'S NEW IN v", "الجديد في v");
      PRE.put("New Update Available! (v", "فيه تحديث جديد! (v");
      PRE.put("Release size: ", "حجم التنزيل: ");
      PRE.put("Nothing found for ", "مفيش نتايج لـ ");
      PRE.put("Installing ", "بيثبّت ");
      PRE.put(" is already installed", " متثبت بالفعل");
      PRE.put("LAN failed: ", "LAN فشلت: ");
      PRE.put("The server list could not be read: ", "مقدرتش أقرا قائمة السيرفرات: ");
      PRE.put("Could not open a browser - download: ", "مقدرتش أفتح المتصفح، نزّل من: ");
      PRE.put("Apex Client v", "أبيكس v");
      PRE.put("FPS: ", "الفريمات: ");
      PRE.put("Minecraft ", "ماينكرافت ");
      PRE.put("Apex Client v", "أبيكس كلاينت v");
      PRE.put("APEX CLIENT  v", "أبيكس كلينت  v");
   }

   /** One line per missing or empty string, not one per frame. */
   private static final java.util.Set<String> REPORTED = new java.util.HashSet<>();

   private static void report(String what) {
      try {
         if (REPORTED.add(what)) {
            System.out.println("[APEX I18N] " + what);
         }
      } catch (Throwable t) {
         // reporting must never break a screen
      }
   }

   private static boolean hasLetters(String s) {
      for (int i = 0; i < s.length(); i++) {
         char c = s.charAt(i);
         if ((c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z')) {
            return true;
         }
      }
      return false;
   }

   public static String tr(String en) {
      if (en == null || !arabic()) {
         return en;
      }
      String hit = AR.get(en);
      if (hit != null) {
         if (!hit.isEmpty()) {
            return hit;
         }
         // an empty value in the table draws as a blank label, which looks like a
         // broken screen and hides the miss: say so and fall back to the English
         report("empty Arabic for: " + en);
         return en;
      }
      for (Map.Entry<String, String> var2 : PRE.entrySet()) {
         if (en.startsWith(var2.getKey())) {
            return var2.getValue() + en.substring(var2.getKey().length());
         }
      }
      // A miss is English on the screen, never a blank. It is also named once in
      // the log, so a screen that shipped with an untranslated string announces
      // itself instead of leaving a button with no words on it.
      if (!en.isEmpty() && hasLetters(en)) {
         report("missing Arabic for: " + en);
      }
      return en;
   }

   /**
    * A counted noun in Arabic: one, two, three to ten, then the singular again.
    * Gluing a number to a plural noun is the one thing Arabic will not accept.
    */
   public static String count(int n, String one, String two, String few, String many) {
      if (!arabic()) {
         return null;
      }
      if (n == 0) {
         return "مفيش";
      }
      if (n == 1) {
         return one;
      }
      if (n == 2) {
         return two;
      }
      if (n >= 3 && n <= 10) {
         return n + " " + few;
      }
      return n + " " + many;
   }

   /** The list's own count line: "6 mods - 0 disabled". */
   public static String modsLine(int shown, int disabled) {
      if (!arabic()) {
         return null;
      }
      String mods = count(shown, "مود واحد", "مودين", "مودات", "مود");
      String off = disabled == 0 ? "ولا واحد متوقف"
            : count(disabled, "واحد متوقف", "اتنين متوقفين", "متوقفين", "متوقف");
      if (disabled > 0 && disabled >= 3 && disabled <= 10) {
         off = disabled + " متوقفين";
      }
      return mods + "  -  " + off;
   }

   /** The sidebar's count under Library: "6 active". */
   public static String activeLine(int n) {
      if (!arabic()) {
         return null;
      }
      return count(n, "واحد شغال", "اتنين شغالين", "شغالين", "شغال");
   }

   /** The sidebar's count under Profiles: "3 saved". */
   public static String savedLine(int n) {
      if (!arabic()) {
         return null;
      }
      return count(n, "واحد محفوظ", "اتنين محفوظين", "محفوظين", "محفوظ");
   }
}
