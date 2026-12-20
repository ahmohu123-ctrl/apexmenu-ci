package com.apex.menu;

import com.apex.menu.ui.Theme;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;

public class ApexMenu implements ClientModInitializer {
   public static final String MOD_ID = "apexmenu";
   public static final String VERSION = "1.1.0";
   public static final String MC = "26.4.1";
   public static final String[] CHANGELOG = {
      "Seven tabs: MODS, HUD, PERFORMANCE, KEYS, COSMETICS, BINDS, PROFILES",
      "Sidebar groups with icons and live values",
      "Real toggles, dropdowns and draggable sliders",
      "Settings saved to config/apexmenu.json instantly",
      "PERFORMANCE drives vanilla FPS cap, distance, particles",
      "Keystrokes: layout, key size, background",
      "Profile snapshots you can save and reload",
      "Update screen with changelog and update check"
   };
   public static ApexConfig config = new ApexConfig();

   public void onInitializeClient() {
      config = ApexConfig.load();
      applyRuntimeSettings();
      VerifyHook.start();
   }

   public static void applyRuntimeSettings() {
      String var0 = config.str("cosm.accent", "Apex Green");
      switch (var0) {
         case "Cyan":
            Theme.ACCENT = -13248792;
            Theme.ACCENT_DIM = -14775399;
            break;
         case "Violet":
            Theme.ACCENT = -6587393;
            Theme.ACCENT_DIM = -9809980;
            break;
         case "Amber":
            Theme.ACCENT = -1002948;
            Theme.ACCENT_DIM = -5735906;
            break;
         default:
            Theme.ACCENT = -11212624;
            Theme.ACCENT_DIM = -13721993;
      }

      try {
         Minecraft var1 = Minecraft.getInstance();
         if (var1 != null && var1.options != null) {
            var1.options.framerateLimit().set(config.num("perf.fpscap", 120));
            var1.options.renderDistance().set(config.num("perf.dist", 8));
            var1.options.entityShadows().set(config.bool("perf.shadows", true));
            var1.options.bobView().set(config.bool("perf.bob", true));
         }
      } catch (Throwable var4) {
      }
   }
}
