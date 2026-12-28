package com.apex.menu.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

public final class Draw {
   private Draw() {
   }

   /** The mod's own font: Arabic in the interface's face, everything else from vanilla. */
   public static final FontDescription ARABIC_FONT =
         new FontDescription.Resource(Identifier.fromNamespaceAndPath("apexmenu", "arabic"));

   /** True when the line holds a character the game's default font cannot draw. */
   public static boolean hasArabic(String var0) {
      if (var0 == null) {
         return false;
      }
      for (int var1 = 0; var1 < var0.length(); var1++) {
         char var2 = var0.charAt(var1);
         if ((var2 >= '\u0600' && var2 <= '\u06ff') || (var2 >= '\ufe70' && var2 <= '\ufeff')) {
            return true;
         }
      }
      return false;
   }

   /**
    * The line as a component in the mod's font. Latin, digits and punctuation fall
    * through to minecraft:default, so "Shift" and the numbers keep the game's look.
    */
   public static Component arabic(String var0) {
      // shaped here, once, for every screen that draws through this class: the game's font
      // draws Arabic in isolated forms and this client already reorders an Arabic line, so
      // the only thing missing is the joining
      return Component.literal(Arabic.line(var0)).withStyle(Style.EMPTY.withFont(ARABIC_FONT));
   }

   /** Width of the line as it will actually be drawn. */
   public static int width(Font var0, String var1) {
      return measureRaw(var0, Strings.tr(var1));
   }

   /**
    * Width of a line that has already been through the table.
    *
    * <p>Measuring through {@link #width} looked the line up a second time, so every
    * drawn line went through the table twice: the Arabic that came back the first time
    * was looked up again, missed, and was logged as a missing string. The log then named
    * lines that were already Arabic, which is how a real miss gets lost in the noise.
    */
   public static int measureRaw(Font var0, String var1) {
      return hasArabic(var1) ? var0.width(arabic(var1)) : var0.width(var1);
   }

   /**
    * Draw a line exactly as given, with no lookup. For a proper noun (a player name) and
    * for a line that was assembled from parts that were each looked up already.
    */
   public static void textRaw(GuiGraphics var0, Font var1, String var2, int var3, int var4, int var5) {
      if (hasArabic(var2)) {
         var0.drawString(var1, arabic(var2), var3, var4, var5);
      } else {
         var0.drawString(var1, var2, var3, var4, var5);
      }
   }

   public static void roundedRect(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      if (var3 > 0 && var4 > 0) {
         var5 = Math.min(var5, Math.min(var3 / 2, var4 / 2));
         if (var5 <= 0) {
            var0.fill(var1, var2, var1 + var3, var2 + var4, var6);
         } else {
            var0.fill(var1, var2 + var5, var1 + var3, var2 + var4 - var5, var6);

            for (int var7 = 0; var7 < var5; var7++) {
               int var8 = inset(var5, var7);
               var0.fill(var1 + var8, var2 + var7, var1 + var3 - var8, var2 + var7 + 1, var6);
               var0.fill(var1 + var8, var2 + var4 - 1 - var7, var1 + var3 - var8, var2 + var4 - var7, var6);
            }

            // the straight middle of the shape, full height. Without this a
            // capsule (radius = height/2) is drawn as 1px strips only, and at a
            // pose scale below 1 those strips fall between pixel rows and the
            // whole control disappears
            if (var3 > 2 * var5) {
               var0.fill(var1 + var5, var2, var1 + var3 - var5, var2 + var4, var6);
            }
         }
      }
   }

   public static void roundedRectGradient(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      if (var3 > 0 && var4 > 0) {
         int var8 = Math.min(var5, Math.min(var3 / 2, var4 / 2));
         var0.fillGradient(var1, var2 + var8, var1 + var3, var2 + var4 - var8, var6, var7);
         if (var8 > 0) {
            for (int var9 = 0; var9 < var8; var9++) {
               int var10 = inset(var8, var9);
               int var11 = Theme.mix(var6, var7, (float)var9 / Math.max(1, var4));
               int var12 = Theme.mix(var6, var7, 1.0F - (float)var9 / Math.max(1, var4));
               var0.fill(var1 + var10, var2 + var9, var1 + var3 - var10, var2 + var9 + 1, var11);
               var0.fill(var1 + var10, var2 + var4 - 1 - var9, var1 + var3 - var10, var2 + var4 - var9, var12);
            }

            if (var3 > 2 * var8) {
               var0.fillGradient(var1 + var8, var2, var1 + var3 - var8, var2 + var4, var6, var7);
            }
         }
      }
   }

   public static void roundedBorder(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      if (var3 > 1 && var4 > 1) {
         int var7 = Math.min(var5, Math.min(var3 / 2, var4 / 2));
         var0.fill(var1 + var7, var2, var1 + var3 - var7, var2 + 1, var6);
         var0.fill(var1 + var7, var2 + var4 - 1, var1 + var3 - var7, var2 + var4, var6);
         var0.fill(var1, var2 + var7, var1 + 1, var2 + var4 - var7, var6);
         var0.fill(var1 + var3 - 1, var2 + var7, var1 + var3, var2 + var4 - var7, var6);

         for (int var8 = 0; var8 < var7; var8++) {
            int var9 = inset(var7, var8);
            int var10 = var8 == 0 ? var7 : inset(var7, var8 - 1);
            int var11 = Math.min(var10, var9);
            var0.fill(var1 + var11, var2 + var8, var1 + var9 + 1, var2 + var8 + 1, var6);
            var0.fill(var1 + var3 - var9 - 1, var2 + var8, var1 + var3 - var11, var2 + var8 + 1, var6);
            var0.fill(var1 + var11, var2 + var4 - 1 - var8, var1 + var9 + 1, var2 + var4 - var8, var6);
            var0.fill(var1 + var3 - var9 - 1, var2 + var4 - 1 - var8, var1 + var3 - var11, var2 + var4 - var8, var6);
         }
      }
   }

   private static int inset(int var0, int var1) {
      double var2 = var0 - var1 - 0.5;
      double var4 = Math.sqrt(Math.max(0.0, (double)var0 * var0 - var2 * var2));
      return (int)Math.round(var0 - var4);
   }

   public static void toggle(GuiGraphics var0, int var1, int var2, int var3, int var4, float var5, float var6) {
      int var7 = Theme.mix(-14406104, Theme.withAlpha(Theme.ACCENT, 1.0F), var5);
      if (var5 > 0.01F) {
         roundedRect(var0, var1 - 1, var2 - 1, var3 + 2, var4 + 2, (var4 + 2) / 2, Theme.withAlpha(1431625850, 0.35F + 0.45F * var5));
      }

      roundedRect(var0, var1, var2, var3, var4, var4 / 2, var7);
      if (var6 > 0.01F) {
         roundedRect(var0, var1, var2, var3, var4, var4 / 2, Theme.withAlpha(-1, 0.05F * var6));
      }

      int var8 = var4 - 4;
      int var9 = var1 + 2 + Math.round((var3 - 4 - var8) * var5);
      roundedRect(var0, var9, var2 + 2, var8, var8, var8 / 2, Theme.mix(-8615296, -1, var5));
   }

   public static void triangle(GuiGraphics var0, int var1, int var2, int var3, int var4) {
      for (int var5 = 0; var5 < var3; var5++) {
         int var6 = (var5 + 1) / 2;
         var0.fill(var1 - var6, var2 + var5, var1 + var6 + 1, var2 + var5 + 1, var4);
      }

      int var8 = var3 / 2;

      for (int var9 = var8; var9 < var3; var9++) {
         int var7 = Math.max(0, (var9 - var8) / 2);
         var0.fill(var1 - var7, var2 + var9, var1 + var7 + 1, var2 + var9 + 1, -16117748);
      }
   }

   /** A left-pointing triangle, the mirror of triangle(), for a back arrow. */
   public static void triangleLeft(GuiGraphics var0, int var1, int var2, int var3, int var4) {
      int var5 = var3 / 2;
      for (int var6 = 0; var6 < var3; var6++) {
         int var7 = Math.abs(var6 - var5);
         var0.fill(var1 + var7, var2 + var6, var1 + var3, var2 + var6 + 1, var4);
      }
   }

   public static String truncate(Font var0, String var1, int var2) {
      // measured the way the line is drawn: an Arabic label is shaped before it reaches
      // the font, so measuring the raw string cuts it at the wrong letter. The line is
      // cut as it is given, without a lookup, because the caller draws it raw.
      if (measureRaw(var0, var1) <= var2) {
         return var1;
      } else {
         String var3 = "...";
         int var4 = measureRaw(var0, var3);
         StringBuilder var5 = new StringBuilder();

         for (int var6 = 0; var6 < var1.length() && measureRaw(var0, var5.toString() + var1.charAt(var6)) + var4 <= var2; var6++) {
            var5.append(var1.charAt(var6));
         }

         return var5.toString() + var3;
      }
   }

   public static void text(GuiGraphics var0, Font var1, String var2, int var3, int var4, int var5) {
      var2 = Strings.tr(var2);
      if (hasArabic(var2)) {
         var0.drawString(var1, arabic(var2), var3, var4, var5);
      } else {
         var0.drawString(var1, var2, var3, var4, var5);
      }
   }

   public static void textCentered(GuiGraphics var0, Font var1, String var2, int var3, int var4, int var5) {
      String var6 = Strings.tr(var2);
      var0.drawString(var1, hasArabic(var6) ? arabic(var6) : Component.literal(var6), var3 - measureRaw(var1, var6) / 2, var4, var5);
   }

   /** Centred, with no lookup: for a line that was looked up already, or cut from one. */
   public static void textCenteredRaw(GuiGraphics var0, Font var1, String var2, int var3, int var4, int var5) {
      if (hasArabic(var2)) {
         var0.drawString(var1, arabic(var2), var3 - measureRaw(var1, var2) / 2, var4, var5);
      } else {
         var0.drawString(var1, var2, var3 - measureRaw(var1, var2) / 2, var4, var5);
      }
   }

   public static void textRight(GuiGraphics var0, Font var1, String var2, int var3, int var4, int var5) {
      String var6 = Strings.tr(var2);
      var0.drawString(var1, hasArabic(var6) ? arabic(var6) : Component.literal(var6), var3 - measureRaw(var1, var6), var4, var5);
   }
}
