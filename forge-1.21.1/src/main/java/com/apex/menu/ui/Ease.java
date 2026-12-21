package com.apex.menu.ui;

public final class Ease {
   private Ease() {
   }

   public static float clamp(float var0, float var1, float var2) {
      return var0 < var1 ? var1 : (var0 > var2 ? var2 : var0);
   }

   public static float outCubic(float var0) {
      var0 = clamp(var0, 0.0F, 1.0F);
      float var1 = 1.0F - var0;
      return 1.0F - var1 * var1 * var1;
   }

   public static float inOutCubic(float var0) {
      var0 = clamp(var0, 0.0F, 1.0F);
      return var0 < 0.5F ? 4.0F * var0 * var0 * var0 : 1.0F - (float)Math.pow(-2.0F * var0 + 2.0F, 3.0) / 2.0F;
   }

   public static float lerp(float var0, float var1, float var2) {
      return var0 + (var1 - var0) * var2;
   }

   public static float approach(float var0, float var1, float var2, float var3) {
      if (var3 <= 0.0F) {
         return var1;
      } else {
         float var4 = var2 / var3;
         return var0 < var1 ? Math.min(var1, var0 + var4) : Math.max(var1, var0 - var4);
      }
   }
}
