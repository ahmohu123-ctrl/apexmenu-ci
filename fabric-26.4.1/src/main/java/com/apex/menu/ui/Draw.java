package com.apex.menu.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import com.apex.menu.ui.Surface;
import com.apex.menu.ui.Surface26;

public final class Draw {
   private Draw() {
   }

   public static void roundedRect(Surface var0, int var1, int var2, int var3, int var4, int var5, int var6) {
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

   public static void roundedRectGradient(Surface var0, int var1, int var2, int var3, int var4, int var5, int var6, int var7) {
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

   public static void roundedBorder(Surface var0, int var1, int var2, int var3, int var4, int var5, int var6) {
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

   public static void toggle(Surface var0, int var1, int var2, int var3, int var4, float var5, float var6) {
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

   public static void triangle(Surface var0, int var1, int var2, int var3, int var4) {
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

   public static String truncate(Font var0, String var1, int var2) {
      if (var0.width(var1) <= var2) {
         return var1;
      } else {
         String var3 = "...";
         int var4 = var0.width(var3);
         StringBuilder var5 = new StringBuilder();

         for (int var6 = 0; var6 < var1.length() && var0.width(var5.toString() + var1.charAt(var6)) + var4 <= var2; var6++) {
            var5.append(var1.charAt(var6));
         }

         return var5.toString() + var3;
      }
   }

   public static void text(Surface var0, Font var1, String var2, int var3, int var4, int var5) {
      var0.drawString(var1, var2, var3, var4, var5);
   }

   public static void textCentered(Surface var0, Font var1, String var2, int var3, int var4, int var5) {
      var0.drawString(var1, var2, var3 - var1.width(var2) / 2, var4, var5);
   }

   public static void textRight(Surface var0, Font var1, String var2, int var3, int var4, int var5) {
      var0.drawString(var1, var2, var3 - var1.width(var2), var4, var5);
   }
}
