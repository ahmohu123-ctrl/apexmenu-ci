package com.apex.menu;

import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;

/**
 * Screenshot hook for automated checks. Completely inert unless the JVM is started with
 * -Dapexmenu.verify=true, which no player does.
 *
 * It waits for the title screen, then advances one step each time a file named "apex-next"
 * appears in the game directory:
 *   1 -> APEX pause screen
 *   2 -> APEX settings screen, MODS tab
 *   3 -> APEX settings screen, HUD OVERLAYS tab
 *   4 -> close
 *
 * No menus are clicked and no coordinates are used, so it behaves the same on every loader.
 */
public final class VerifyHook {
   private static final boolean ENABLED = Boolean.getBoolean("apexmenu.verify");
   private static boolean started;
   private static int stage;

   private VerifyHook() {
   }

   public static void start() {
      if (!ENABLED || started) {
         return;
      }

      started = true;
      Thread var0 = new Thread(VerifyHook::loop, "apex-verify");
      var0.setDaemon(true);
      var0.start();
   }

   private static void loop() {
      while (true) {
         try {
            Thread.sleep(250L);
         } catch (InterruptedException var1) {
            return;
         }

         Minecraft var2 = Minecraft.getInstance();
         if (var2 != null) {
            var2.execute(() -> step(var2));
         }
      }
   }

   private static void step(Minecraft var0) {
      try {
         if (stage == 0) {
            if (var0.screen != null && var0.screen.getClass().getSimpleName().equals("TitleScreen")) {
               stage = 1;
            }

            return;
         }

         Path var1 = var0.gameDirectory.toPath().resolve("apex-next");
         if (!Files.exists(var1)) {
            return;
         }

         Files.deleteIfExists(var1);
         stage++;
         switch (stage) {
            case 2:
               var0.setScreen(new ApexPauseScreen());
               break;
            case 3:
               var0.setScreen(new ApexScreen(0));
               break;
            case 4:
               var0.setScreen(new ApexScreen(1));
               break;
            case 5:
               var0.setScreen(null);
         }
      } catch (Throwable var2) {
      }
   }
}
