package com.apex.menu.hud;

import net.minecraft.client.Minecraft;

/**
 * The two languages the HUD editor speaks, picked from the game's own language.
 *
 * <p>The editor was written in English only, which put English strings on a screen of a
 * client set to Arabic. This is the smallest honest fix: one table, both languages, and
 * the choice comes from the game's language setting rather than from a constant.
 */
public final class Lang {
   private Lang() {
   }

   public static boolean arabic() {
      try {
         String code = Minecraft.getInstance().options.languageCode;
         return code != null && code.toLowerCase().startsWith("ar");
      } catch (Throwable t) {
         return false;
      }
   }

   public static String t(String en, String ar) {
      // the font does not shape Arabic, so the shaped, reordered line is what goes to it
      return arabic() ? com.apex.menu.ui.Arabic.line(ar) : en;
   }

   public static String block(String id) {
      switch (id) {
         case "fps": return t("fps", "الإطارات");
         case "ping": return t("ping", "البينج");
         case "coords": return t("coords", "الإحداثيات");
         default: return t("keys", "المفاتيح");
      }
   }

   public static String off() {
      return t(" (off)", ": مقفول");
   }

   public static String hint(int step) {
      return t("Drag a block: it snaps to " + step + " px. Shift drags freely. Right click closes.",
               "اسحب أي عنصر، بيتثبت على شبكة " + step + " بكسل. Shift للحركة الحرة، وكليك يمين يقفل.");
   }
}
