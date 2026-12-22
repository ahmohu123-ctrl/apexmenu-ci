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
      AR.put("KEYBINDS", "الأزرار");
      AR.put("PROFILES", "البروفايلات");

      // the chrome around the list
      AR.put("APEX", "أبيكس");
      AR.put("CLIENT SETTINGS", "إعدادات الكلاينت");
      AR.put("UPDATE", "تحديث");
      AR.put("Search mods...", "دوّر على مود...");
      AR.put("Download mods", "نزّل مودات");
      AR.put("Open mods folder", "افتح فولدر المودات");
      AR.put("BACK TO MENU", "رجوع للقائمة");
      AR.put("SHIFT & APPLY", "Shift وتطبيق");
      AR.put("SAVE & APPLY", "حفظ وتطبيق");
      AR.put("Reset to Default", "رجّع الافتراضي");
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
   public static String tr(String en) {
      if (en == null || !arabic()) {
         return en;
      }
      String hit = AR.get(en);
      return hit != null ? hit : en;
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
