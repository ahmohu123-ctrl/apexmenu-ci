package com.apex.menu.hud;

import com.apex.menu.ApexConfig;
import com.apex.menu.ApexMenu;
import com.apex.menu.ui.Draw;
import com.apex.menu.ui.Theme;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import com.apex.menu.ui.Surface;
import com.apex.menu.ui.Surface26;

public final class Overlays {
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
         return var0.player != null && var0.getConnection() != null ? var0.getConnection().getPlayerInfo(var0.player.getUUID()).getLatency() : -1;
      } catch (Throwable var1) {
         return -1;
      }
   }

   public static void render(Surface var0) {
      Minecraft var1 = Minecraft.getInstance();
      // gameMode is only non-null while a world is actually being played, and
      // the player must belong to the level we think we are in: either of those
      // going stale after quitting to the title is how the overlay used to
      // reappear on the title screen
      if (var1.level == null || var1.player == null || var1.gameMode == null
         || var1.player.level() != var1.level || var1.gui.screen() != null) {
         return;
      }

      if (var1.player != null) {
         Font var2 = var1.font;
         int var4 = var0.guiHeight();
         int var5 = Math.max(50, Math.min(150, cfg().num("keys.size", 100)));
         boolean var6 = cfg().bool("keys.background", true) && cfg().bool("hud.background", true);
         if (cfg().bool("hud.fps", true)) {
            element(var0, "fps", 2, 2, () -> drawFps(var0, var2, 0, 0, cfg().str("hud.fpsstyle", "Boxed"), var6));
         }

         if (cfg().bool("hud.ping", false)) {
            element(var0, "ping", 2, 7, () -> drawPing(var0, var2, 0, 0, var6));
         }

         if (cfg().bool("hud.coords", false)) {
            element(var0, "coords", 2, 12, () -> drawCoords(var0, var2, 0, 0, var6, var1));
         }

         if (cfg().bool("hud.keystrokes", true) && cfg().bool("keys.show", true)) {
            int var8 = Math.round(18 * var5 / 100.0F);
            byte var9 = 2;
            int var10 = var8 * 2 + var9;
            drawKeystrokes(var0, var1, var2, 6, var4 - var10 - 6, var8, var9, var6);
         }
      }
   }

   // Every overlay sits where the player put it. The position is a percentage of
   // the screen and the size is a percentage of the text's own size, so a player
   // who moves the FPS counter to the corner keeps it there when the window, the
   // resolution or the gui scale changes. The defaults are the old stack.
   private static void element(Surface var0, String var1, int var2, int var3, Runnable var4) {
      int var5 = var0.guiWidth();
      int var6 = var0.guiHeight();
      int var7 = Math.round(var5 * Math.max(0, Math.min(100, cfg().num("hud." + var1 + ".x", var2))) / 100.0F);
      int var8 = Math.round(var6 * Math.max(0, Math.min(100, cfg().num("hud." + var1 + ".y", var3))) / 100.0F);
      float var9 = Math.max(0.5F, Math.min(3.0F, cfg().num("hud." + var1 + ".scale", 100) / 100.0F));
      var pose = var0.pose();
      pose.pushMatrix();
      pose.translate((float)var7, (float)var8);
      pose.scale(var9, var9);
      var4.run();
      pose.popMatrix();
   }

   private static int drawFps(Surface var0, Font var1, int var2, int var3, String var4, boolean var5) {
      String var6 = fps() + " FPS";
      if ("Plain".equals(var4)) {
         var0.drawString(var1, var6, var2, var3, Theme.ACCENT);
         return var3 + 9;
      } else {
         int var7 = var1.width(var6) + 10;
         if (var5) {
            Draw.roundedRect(var0, var2, var3, var7, 14, 4, -1945432307);
            Draw.roundedBorder(var0, var2, var3, var7, 14, 4, 857924507);
         }

         var0.drawString(var1, var6, var2 + 5, var3 + 3, Theme.ACCENT);
         return var3 + 14;
      }
   }

   private static int drawPing(Surface var0, Font var1, int var2, int var3, boolean var4) {
      int var5 = ping();
      String var6 = (var5 < 0 ? "--" : Integer.toString(var5)) + " ms";
      int var7 = var1.width(var6) + 10;
      if (var4) {
         Draw.roundedRect(var0, var2, var3, var7, 14, 4, -1945432307);
         Draw.roundedBorder(var0, var2, var3, var7, 14, 4, 857924507);
      }

      var0.drawString(var1, var6, var2 + 5, var3 + 3, -7891572);
      return var3 + 14;
   }

   private static int drawCoords(Surface var0, Font var1, int var2, int var3, boolean var4, Minecraft var5) {
      String var6 = String.format("XYZ %.0f %.0f %.0f", var5.player.getX(), var5.player.getY(), var5.player.getZ());
      int var7 = var1.width(var6) + 10;
      if (var4) {
         Draw.roundedRect(var0, var2, var3, var7, 14, 4, -1945432307);
         Draw.roundedBorder(var0, var2, var3, var7, 14, 4, 857924507);
      }

      var0.drawString(var1, var6, var2 + 5, var3 + 3, -7891572);
      return var3 + 14;
   }

   private static void drawKeystrokes(Surface var0, Minecraft var1, Font var2, int var3, int var4, int var5, int var6, boolean var7) {
      KeyMapping var8 = var1.options.keyUp;
      KeyMapping var9 = var1.options.keyDown;
      KeyMapping var10 = var1.options.keyLeft;
      KeyMapping var11 = var1.options.keyRight;
      String var12 = cfg().str("keys.layout", "Default Layout");
      if ("Minimal".equals(var12)) {
         key(var0, var2, var3, var4, var5, "W", var8.isDown(), false);
         key(var0, var2, var3, var4 + var5 + var6, var5, "A", var10.isDown(), false);
         key(var0, var2, var3 + var5 + var6, var4 + var5 + var6, var5, "S", var9.isDown(), false);
         key(var0, var2, var3 + 2 * (var5 + var6), var4 + var5 + var6, var5, "D", var11.isDown(), false);
      } else {
         boolean var13 = var7 && !"Compact".equals(var12);
         key(var0, var2, var3 + var5 + var6, var4, var5, "W", var8.isDown(), var13);
         key(var0, var2, var3, var4 + var5 + var6, var5, "A", var10.isDown(), var13);
         key(var0, var2, var3 + var5 + var6, var4 + var5 + var6, var5, "S", var9.isDown(), var13);
         key(var0, var2, var3 + 2 * (var5 + var6), var4 + var5 + var6, var5, "D", var11.isDown(), var13);
      }
   }

   private static void key(Surface var0, Font var1, int var2, int var3, int var4, String var5, boolean var6, boolean var7) {
      if (var6) {
         Draw.roundedRect(var0, var2, var3, var4, var4, 4, -218103809);
         Draw.textCentered(var0, var1, var5, var2 + var4 / 2, var3 + (var4 - 8) / 2, -16052467);
      } else {
         if (var7) {
            Draw.roundedRect(var0, var2, var3, var4, var4, 4, -1945432307);
            Draw.roundedBorder(var0, var2, var3, var4, var4, 4, 1157627903);
         }

         Draw.textCentered(var0, var1, var5, var2 + var4 / 2, var3 + (var4 - 8) / 2, -1379860);
      }
   }
}
