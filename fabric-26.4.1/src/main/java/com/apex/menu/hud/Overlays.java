package com.apex.menu.hud;

import com.apex.menu.ApexConfig;
import com.apex.menu.ApexMenu;
import com.apex.menu.ui.Draw;
import com.apex.menu.ui.Surface;
import com.apex.menu.ui.Surface26;
import com.apex.menu.ui.Theme;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * The in-game overlays: frames per second, latency, coordinates and the WASD keys.
 *
 * They belong to the same glass design as the launcher, so each one is a card with a
 * soft border and a big number over a quiet label, and the keys are keycaps that light
 * when pressed rather than a grid of letters.
 *
 * Position and size are the player's: each element reads its own percentage of the
 * screen and its own percentage of its natural size from the config, so a layout
 * survives a window, resolution or GUI scale change.
 */
public final class Overlays {
   // inside a card, between cards, and from the screen edge: one set of numbers, so
   // the stack has the same rhythm everywhere instead of being glued to the corner
   private static final int CARD_PAD = 5;
   private static final int CARD_GAP = 6;
   private static final int EDGE = 8;
   private static final int RADIUS = 5;

   private static final float NUMBER_SCALE = 2.0F;
   private static final float LABEL_SCALE = 1.25F;
   private static final int CAP_BASE = 26;
   private static final int LABEL_GAP = 8;
   // the harness can ask for the widest numbers the cards will ever hold, so the
   // layout is checked against a four-digit frame rate and a negative three-digit
   // coordinate instead of only against whatever the test world happens to show
   private static final boolean WIDE = Boolean.getBoolean("apexmenu.hud.wide");

   private static int fpsValue = 0;
   private static long lastFpsSample = 0L;

   private Overlays() {
   }

   private static ApexConfig cfg() {
      return ApexMenu.config;
   }

   public static int fps() {
      long var0 = System.currentTimeMillis();
      if (var0 - lastFpsSample >= 500L) {
         lastFpsSample = var0;
         fpsValue = Minecraft.getInstance().getFps();
      }
      return fpsValue;
   }

   private static int ping() {
      try {
         Minecraft var0 = Minecraft.getInstance();
         return var0.player != null && var0.getConnection() != null
            ? var0.getConnection().getPlayerInfo(var0.player.getUUID()).getLatency()
            : -1;
      } catch (Throwable var1) {
         return -1;
      }
   }

   public static void render(Surface var0) {
      Minecraft var1 = Minecraft.getInstance();
      // gameMode is only non-null while a world is actually being played, and the player
      // must belong to the level we think we are in: either of those going stale after
      // quitting to the title is how the overlay used to reappear on the title screen
      if (var1.level == null || var1.player == null || var1.gameMode == null
         || var1.player.level() != var1.level || var1.gui.screen() != null) {
         return;
      }

      Font var2 = var1.font;
      boolean var3 = cfg().bool("hud.background", true);
      int var4 = var0.guiHeight();

      if (cfg().bool("hud.fps", true)) {
         fpsCard(var0, var2, "fps", 1, 1, WIDE ? "1444" : Integer.toString(fps()), "FPS", var3);
      }
      if (cfg().bool("hud.ping", false)) {
         int var5 = ping();
         pingCard(var0, var2, "ping", 1, 9, WIDE ? "999" : (var5 < 0 ? "--" : Integer.toString(var5)), "MS", var3, var5);
      }
      if (cfg().bool("hud.coords", false)) {
         coordsCard(var0, var2, "coords", 1, 17, var3, var1);
      }
      if (cfg().bool("hud.keystrokes", true) && cfg().bool("keys.show", true)) {
         int var6 = Math.max(50, Math.min(200, cfg().num("keys.size", 100)));
         keys(var0, var1, var2, var6, var4);
      }
   }

   // ------------------------------------------------------------------ placement
   private static int axis(int total, int percent) {
      return Math.max(EDGE, Math.round(total * Math.max(0, Math.min(100, percent)) / 100.0F));
   }

   private static float scaleOf(String var0) {
      return Math.max(0.5F, Math.min(3.0F, cfg().num("hud." + var0 + ".scale", 100) / 100.0F));
   }

   // ------------------------------------------------------------------ cards
   private static void fpsCard(Surface var0, Font var1, String var2, int var3, int var4, String var5,
      String var6, boolean var7) {
      int var8 = axis(var0.guiWidth(), cfg().num("hud." + var2 + ".x", var3));
      int var9 = axis(var0.guiHeight(), cfg().num("hud." + var2 + ".y", var4));
      float var10 = scaleOf(var2);
      float var11 = NUMBER_SCALE * var10;
      float var12 = LABEL_SCALE * var10;
      int var13 = Math.round(var1.width(var5) * var11);
      int var14 = Math.round(var1.width(var6) * var12);
      int var15 = CARD_PAD * 2 + var13 + LABEL_GAP + var14;
      int var16 = Math.round(CARD_PAD * 2 + var1.lineHeight * var11);
      if (var7) {
         glass(var0, var8, var9, var15, var16);
      }
      number(var0, var1, var5, var8 + CARD_PAD, var9 + CARD_PAD, var11, Theme.TEXT);
      // centred on the number rather than sitting on its bottom edge: the label is a
      // unit, not a second line
      int var17 = var9 + Math.round(CARD_PAD + (var1.lineHeight * var11 - var1.lineHeight * var12) / 2.0F);
      number(var0, var1, var6, var8 + CARD_PAD + var13 + LABEL_GAP, var17, var12, Theme.TEXT_DIM);
   }

   private static void pingCard(Surface var0, Font var1, String var2, int var3, int var4, String var5,
      String var6, boolean var7, int var8) {
      int var9 = axis(var0.guiWidth(), cfg().num("hud." + var2 + ".x", var3));
      int var10 = axis(var0.guiHeight(), cfg().num("hud." + var2 + ".y", var4));
      float var11 = scaleOf(var2);
      float var12 = NUMBER_SCALE * var11;
      float var13 = LABEL_SCALE * var11;
      int var14 = Math.round(var1.width(var5) * var12);
      int var15 = Math.round(var1.width(var6) * var13);
      int var16 = CARD_PAD * 2 + var14 + LABEL_GAP + var15;
      int var17 = Math.round(CARD_PAD * 2 + var1.lineHeight * var12);
      if (var7) {
         glass(var0, var9, var10, var16, var17);
      }
      // green under 80ms, amber under 160, red past that: the colour is the reading,
      // the number is the detail
      int var18 = var8 < 0 ? Theme.TEXT_DIM : (var8 < 80 ? Theme.ACCENT : (var8 < 160 ? Theme.AMBER : Theme.DANGER));
      number(var0, var1, var5, var9 + CARD_PAD, var10 + CARD_PAD, var12, var18);
      int var19 = var10 + Math.round(CARD_PAD + (var1.lineHeight * var12 - var1.lineHeight * var13) / 2.0F);
      number(var0, var1, var6, var9 + CARD_PAD + var14 + LABEL_GAP, var19, var13, Theme.TEXT_DIM);
   }

   private static void coordsCard(Surface var0, Font var1, String var2, int var3, int var4, boolean var5,
      Minecraft var6) {
      int var7 = axis(var0.guiWidth(), cfg().num("hud." + var2 + ".x", var3));
      int var8 = axis(var0.guiHeight(), cfg().num("hud." + var2 + ".y", var4));
      float var9 = scaleOf(var2);
      float var10 = 1.5F * var9;
      float var11 = LABEL_SCALE * var9;
      String var12 = WIDE
         ? "-1024 320 -2048"
         : String.format("%.0f %.0f %.0f", var6.player.getX(), var6.player.getY(), var6.player.getZ());
      int var13 = Math.round(var1.width("XYZ") * var11);
      int var14 = Math.round(var1.width(var12) * var10);
      int var15 = CARD_PAD * 2 + var13 + LABEL_GAP + var14;
      int var16 = Math.round(CARD_PAD * 2 + var1.lineHeight * var10);
      if (var5) {
         glass(var0, var7, var8, var15, var16);
      }
      int var17 = var8 + Math.round(CARD_PAD + (var1.lineHeight * var10 - var1.lineHeight * var11) / 2.0F);
      number(var0, var1, "XYZ", var7 + CARD_PAD, var17, var11, Theme.TEXT_DIM);
      number(var0, var1, var12, var7 + CARD_PAD + var13 + LABEL_GAP, var8 + CARD_PAD, var10, Theme.TEXT);
   }

   // A glass card: the same fill and the same soft border the launcher's panels use,
   // with a lighter top edge so it reads as a pane rather than a rectangle.
   private static void glass(Surface var0, int var1, int var2, int var3, int var4) {
      // a dark base first: Theme.CARD is translucent enough to lose the number over a
      // bright sky, which is exactly where an FPS counter has to be readable
      Draw.roundedRect(var0, var1, var2, var3, var4, RADIUS, 0xE6141720);
      Draw.roundedRect(var0, var1, var2, var3, var4, RADIUS, Theme.CARD);
      var0.fillGradient(var1 + 1, var2 + 1, var1 + var3 - 1, var2 + Math.max(2, var4 / 2),
         Theme.withAlpha(-1, 0.06F), Theme.withAlpha(-1, 0.0F));
      Draw.roundedBorder(var0, var1, var2, var3, var4, RADIUS, Theme.BORDER_SOFT);
   }

   // text at a size the font does not have: scaled, so the number can be read while
   // playing without the label next to it growing with it
   private static void number(Surface var0, Font var1, String var2, int var3, int var4, float var5, int var6) {
      var pose = var0.pose();
      pose.pushMatrix();
      pose.translate((float)var3, (float)var4);
      pose.scale(var5, var5);
      var0.drawString(var1, var2, 0, 0, var6);
      pose.popMatrix();
   }

   // ------------------------------------------------------------------ keys
   private static void keys(Surface var0, Minecraft var1, Font var2, int var3, int var4) {
      KeyMapping var5 = var1.options.keyUp;
      KeyMapping var6 = var1.options.keyDown;
      KeyMapping var7 = var1.options.keyLeft;
      KeyMapping var8 = var1.options.keyRight;
      float var9 = var3 / 100.0F;
      int var10 = Math.round(CAP_BASE * var9);
      int var11 = Math.max(3, Math.round(4 * var9));
      String var12 = cfg().str("keys.layout", "Default Layout");
      int var13 = axis(var0.guiWidth(), cfg().num("keys.x", 1));
      int var14 = var4 - EDGE - (var10 * 2 + var11);
      if ("Minimal".equals(var12)) {
         cap(var0, var2, var13, var14, var10, "W", var5.isDown(), var9);
         cap(var0, var2, var13, var14 + var10 + var11, var10, "A", var7.isDown(), var9);
         cap(var0, var2, var13 + var10 + var11, var14 + var10 + var11, var10, "S", var6.isDown(), var9);
         cap(var0, var2, var13 + 2 * (var10 + var11), var14 + var10 + var11, var10, "D", var8.isDown(), var9);
      } else {
         cap(var0, var2, var13 + var10 + var11, var14, var10, "W", var5.isDown(), var9);
         cap(var0, var2, var13, var14 + var10 + var11, var10, "A", var7.isDown(), var9);
         cap(var0, var2, var13 + var10 + var11, var14 + var10 + var11, var10, "S", var6.isDown(), var9);
         cap(var0, var2, var13 + 2 * (var10 + var11), var14 + var10 + var11, var10, "D", var8.isDown(), var9);
      }
   }

   // One keycap. Released it is a glass square with a lighter top face and the letter
   // in the dim colour; pressed the face lifts into the accent, the letter goes bright
   // and the whole cap moves down a pixel, which is what a key does when it is hit.
   private static void cap(Surface var0, Font var1, int var2, int var3, int var4, String var5, boolean var6,
      float var7) {
      int var8 = var6 ? 1 : 0;
      if (var6) {
         // the glow first, a size larger and translucent, so the press reads across the
         // whole panel rather than only on the cap that was hit
         Draw.roundedRect(var0, var2 - 1, var3 - 1 + var8, var4 + 2, var4 + 2, 6, Theme.ACCENT_GLOW);
         Draw.roundedRect(var0, var2, var3 + var8, var4, var4, RADIUS, Theme.withAlpha(Theme.ACCENT, 0.85F));
         var0.fillGradient(var2 + 1, var3 + 1 + var8, var2 + var4 - 1, var3 + var4 / 2 + var8,
            Theme.withAlpha(-1, 0.18F), Theme.withAlpha(-1, 0.0F));
         Draw.roundedBorder(var0, var2, var3 + var8, var4, var4, RADIUS, Theme.withAlpha(-1, 0.55F));
         number(var0, var1, var5, var2 + var4 / 2 - Math.round(var1.width(var5) * 1.4F / 2.0F),
            var3 + var8 + Math.round((var4 - var1.lineHeight * 1.4F) / 2.0F), 1.4F, -1);
      } else {
         Draw.roundedRect(var0, var2, var3, var4, var4, RADIUS, Theme.CARD);
         var0.fillGradient(var2 + 1, var3 + 1, var2 + var4 - 1, var3 + var4 / 2,
            Theme.withAlpha(-1, 0.08F), Theme.withAlpha(-1, 0.0F));
         Draw.roundedBorder(var0, var2, var3, var4, var4, RADIUS, Theme.BORDER_SOFT);
         number(var0, var1, var5, var2 + var4 / 2 - Math.round(var1.width(var5) * 1.4F / 2.0F),
            var3 + Math.round((var4 - var1.lineHeight * 1.4F) / 2.0F), 1.4F, Theme.TEXT_DIM);
      }
   }
}
