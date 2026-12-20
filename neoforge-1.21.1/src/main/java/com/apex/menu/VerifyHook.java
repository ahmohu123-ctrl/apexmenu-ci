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
         enterSave(var0, var2);
      } catch (Throwable var5) {
         System.out.println("[apex-verify] stage 0: could not enter a world: " + var5);
      }
   }

   private static void step(Minecraft var0) {
      try {
         if (stage == 0) {
            // A client started straight into a world (quickPlay, or the launcher's own
            // launch) never shows a TitleScreen, and the old check waited for one
            // forever: the hook stayed silent and a capture job could pass without it.
            if (var0.level != null && !worldTried) {
               worldTried = true;
               System.out.println("[apex-verify] stage 0: already in a world, continuing over terrain");
               stage = 1;
               return;
            }
            if (var0.screen != null && var0.screen.getClass().getSimpleName().equals("TitleScreen")) {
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

   private static void enterSave(Minecraft var0, String var1) {
      Object var2 = var0.createWorldOpenFlows();
      for (java.lang.reflect.Method var3 : var2.getClass().getMethods()) {
         if (!var3.getName().equals("openWorld") && !var3.getName().equals("loadLevel")) continue;
         Class<?>[] var4 = var3.getParameterTypes();
         if (var4.length != 2) continue;
         Object[] var5 = new Object[2];
         for (int var6 = 0; var6 < 2; var6++) {
            if (var4[var6] == String.class) var5[var6] = var1;
            else if (var4[var6] == Runnable.class) var5[var6] = (Runnable)() -> { };
            else if (var4[var6].isInstance(var0.screen)) var5[var6] = var0.screen;
            else var5[var6] = null;
         }
         try {
            var3.invoke(var2, var5);
            System.out.println("[apex-verify] stage 0: entered the save with " + var3.getName());
            return;
         } catch (Throwable var7) {
            System.out.println("[apex-verify] stage 0: " + var3.getName() + " failed: " + var7);
         }
      }
      System.out.println("[apex-verify] stage 0: no usable openWorld/loadLevel on this loader");
   }
}
