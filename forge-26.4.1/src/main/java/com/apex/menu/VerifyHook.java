package com.apex.menu;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;

/**
 * Screenshot hook for automated checks. Completely inert unless the JVM is started with
 * -Dapexmenu.verify=true, which no player does.
 *
 * Stage 0 gets the client into a world so the screens are checked over real terrain instead of
 * the title screen. Stages 1-4 then advance one step each time a file named "apex-next" appears
 * in the game directory:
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
   private static boolean worldTried;
   private static int stage;
   private static boolean heartbeat;

   private VerifyHook() {
   }

   public static void start() {
      if (!ENABLED || started) {
         return;
      }

      started = true;
      System.out.println("[apex-verify] hook enabled: apexmenu " + ApexMenu.VERSION + " on minecraft " + ApexMenu.MC);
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

   /**
    * Stage 0 helper: get the client into a world. Loads the first save it finds. If there is no
    * save, or the load throws, it logs that plainly and the hook carries on from the title screen,
    * so a failed world load never looks like a pass.
    */
   private static void enterWorld(Minecraft var0) {
      try {
         if (var0.level != null) {
            System.out.println("[apex-verify] stage 0: already in a world");
            return;
         }

         Path var1 = var0.gameDirectory.toPath().resolve("saves");
         String var2 = null;
         if (Files.isDirectory(var1)) {
            try (Stream<Path> var3 = Files.list(var1)) {
               var2 = var3.filter(Files::isDirectory)
                  .filter(var4 -> Files.exists(var4.resolve("level.dat")))
                  .map(var4 -> var4.getFileName().toString())
                  .sorted()
                  .findFirst()
                  .orElse(null);
            }
         }

         if (var2 == null) {
            System.out.println("[apex-verify] stage 0: no save under " + var1 + ", staying on the title screen");
            return;
         }

         System.out.println("[apex-verify] stage 0: loading save '" + var2 + "'");
         var0.createWorldOpenFlows().openWorld(var2, () -> { });
      } catch (Throwable var5) {
         report("stage 0: could not enter a world", var5);
      }
   }

   private static void step(Minecraft var0) {
      try {
         if (!heartbeat) {
            heartbeat = true;
            Object var9 = null;
            try { var9 = var0.gui == null ? "gui null" : String.valueOf(var0.gui.screen()); } catch (Throwable var10) { var9 = "screen threw " + var10; }
            System.out.println("[apex-verify] heartbeat: screen=" + var9);
         }
         if (stage == 0) {
            // A client started straight into a world (quickPlay, or the launcher's own
            // launch) never shows a TitleScreen, and the old check waited for one
            // forever: the hook stayed silent and a capture job could pass without it.
            // A world that arrives after enterWorld does so behind a loading screen, with
            // level still null, so this used to return here on every tick and the hook sat
            // on stage 0 for the whole run. Advance on the world itself, not on the attempt.
            if (var0.level != null) {
               if (worldTried) {
                  System.out.println("[apex-verify] stage 0: the world finished loading, continuing over terrain");
               } else {
                  worldTried = true;
                  System.out.println("[apex-verify] stage 0: already in a world, continuing over terrain");
               }

               stage = 1;
               return;
            }
            if (var0.gui.screen() != null && var0.gui.screen().getClass().getSimpleName().equals("TitleScreen")) {
               if (!worldTried) {
                  worldTried = true;
                  enterWorld(var0);
                  return;
               }

               if (var0.level != null) {
                  System.out.println("[apex-verify] stage 0: in a world, continuing over terrain");
               } else {
                  System.out.println("[apex-verify] stage 0: no world, continuing on the title screen");
               }

               stage = 1;
               return;
            }

            return;
         }

         Path var1 = var0.gameDirectory.toPath().resolve("apex-next");
         if (!Files.exists(var1)) {
            return;
         }

         Files.deleteIfExists(var1);
         stage++;
         System.out.println("[apex-verify] advancing to stage " + stage);
         switch (stage) {
            case 2:
               var0.gui.setScreen(new ApexPauseScreen());
               break;
            case 3:
               var0.gui.setScreen(new ApexScreen(0));
               break;
            case 4:
               var0.gui.setScreen(new ApexScreen(1));
               break;
            case 5:
               var0.gui.setScreen(null);
         }
         System.out.println("[apex-verify] stage " + stage + ": setScreen returned without throwing");
      } catch (Throwable var2) {
         report("stage " + stage + " failed", var2);
      }
   }

   /**
    * A swallowed failure is a lie. When a screen cannot be put up, the hook has to
    * say what threw, where, and with which message - a capture job that reports
    * "nothing happened" and a job whose screen never opened look identical otherwise.
    */
   private static void report(String var0, Throwable var1) {
      System.out.println("[apex-verify] " + var0 + ": " + var1.getClass().getName() + ": " + var1.getMessage());
      StackTraceElement[] var2 = var1.getStackTrace();
      int var3 = var2.length < 8 ? var2.length : 8;
      for (int var4 = 0; var4 < var3; var4++) {
         System.out.println("[apex-verify]     at " + var2[var4]);
      }
      Throwable var5 = var1.getCause();
      if (var5 != null && var5 != var1) {
         System.out.println("[apex-verify]   caused by " + var5.getClass().getName() + ": " + var5.getMessage());
         StackTraceElement[] var6 = var5.getStackTrace();
         int var7 = var6.length < 6 ? var6.length : 6;
         for (int var8 = 0; var8 < var7; var8++) {
            System.out.println("[apex-verify]     at " + var6[var8]);
         }
      }
   }
}
