package com.apex.menu.ui;

public final class Theme {
   public static final int PANEL_TOP = -234089968;
   public static final int PANEL_BOTTOM = -234485240;
   public static final int BORDER = -14339541;
   public static final int BORDER_SOFT = 1090519039;
   public static final int CARD = 1712331029;
   public static final int CARD_HOVER = -1725747160;
   public static final int ROW = 1292769042;
   public static final int ROW_HOVER = -1977866208;
   public static int ACCENT = -11214726;
   public static int ACCENT_DIM = -13857710;
   public static final int ACCENT_GLOW = 1431625850;
   public static final int TEXT = -1379860;
   public static final int TEXT_DIM = -7891572;
   public static final int TEXT_FAINT = -10720670;
   public static final int DANGER = -4173750;
   public static final int AMBER = -2053814;
   public static final int OFF_TRACK = -14406104;
   public static final int OFF_KNOB = -8615296;
   public static final int ON_KNOB = -1;

   private Theme() {
   }

   public static int withAlpha(int var0, float var1) {
      int var2 = var0 >>> 24 & 0xFF;
      int var3 = (int)(var2 * Ease.clamp(var1, 0.0F, 1.0F));
      return var3 << 24 | var0 & 16777215;
   }

   public static int mix(int var0, int var1, float var2) {
      var2 = Ease.clamp(var2, 0.0F, 1.0F);
      int var3 = (int)Ease.lerp(var0 >>> 24 & 0xFF, var1 >>> 24 & 0xFF, var2);
      int var4 = (int)Ease.lerp(var0 >> 16 & 0xFF, var1 >> 16 & 0xFF, var2);
      int var5 = (int)Ease.lerp(var0 >> 8 & 0xFF, var1 >> 8 & 0xFF, var2);
      int var6 = (int)Ease.lerp(var0 & 0xFF, var1 & 0xFF, var2);
      return var3 << 24 | var4 << 16 | var5 << 8 | var6;
   }
}
