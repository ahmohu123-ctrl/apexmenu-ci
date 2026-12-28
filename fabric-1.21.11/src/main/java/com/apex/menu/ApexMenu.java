package com.apex.menu;

import com.apex.menu.ui.Theme;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ParticleStatus;

public class ApexMenu implements ClientModInitializer {
   public static final String MOD_ID = "apexmenu";
   /**
    * The product version, read from the jar at runtime. It is written into the jar by the
    * build (see processResources in build.gradle), so the number on screen is the number
    * that was built and cannot drift away from it. A missing resource says "unknown"
    * rather than printing a number nobody measured.
    */
   public static final String VERSION = readVersion();

   private static String readVersion() {
      try (java.io.InputStream in = ApexMenu.class.getResourceAsStream("/apexmenu-version.txt")) {
         if (in == null) {
            return "unknown";
         }
         String v = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).trim();
         return v.isEmpty() ? "unknown" : v;
      } catch (Throwable t) {
         return "unknown";
      }
   }
   /** Build stamp: printed at screen open so a frame can be tied to the jar that drew it. */
   public static final String BUILD = "b2026-12-22-1840";
   // APEX Client product version: the one the screens print. One place, one story.
   public static final String MC = "1.21.11";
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
   // Per-frame logging is off in the build a player gets: it cost frame time and
   // buried the real error in the log we ask him to send. Set "debug": "true" in
   // config/apexmenu.json to get it back.
   public static boolean DEBUG = false;
   /** Set while the client still owes the player its start-up screen; the title screen shows it once. */
   public static boolean PREPARE_PENDING = true;
   /** The client menu key, registered into Minecraft's own key list so it can be rebound. */
   public static net.minecraft.client.KeyMapping MENU_KEY;
   /** Set by -Dapexmenu.verify=true: prints the numbers a frame is judged by. */
   public static final boolean VERIFY = Boolean.getBoolean("apexmenu.verify");

   public void onInitializeClient() {
      VerifyHook.start();
      config = ApexConfig.load();
      DEBUG = config.bool("debug", false);
      applyRuntimeSettings();
   }

   /**
    * Registers the menu key once, into Minecraft's own key mapping list, so the vanilla
    * controls screen can rebind it. The client ships without Fabric API, whose key-binding
    * helper would otherwise do this; appending to the options array is the same thing.
    */
   public static void ensureMenuKey() {
      if (MENU_KEY != null) {
         return;
      }
      try {
         net.minecraft.client.Minecraft client = net.minecraft.client.Minecraft.getInstance();
         if (client == null || client.options == null) {
            return;
         }
         net.minecraft.client.KeyMapping mapping = new net.minecraft.client.KeyMapping(
            "key.aclinte.menu", org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_SHIFT, "category.aclinte");
         net.minecraft.client.KeyMapping[] old = client.options.keyMappings;
         net.minecraft.client.KeyMapping[] grown = java.util.Arrays.copyOf(old, old.length + 1);
         grown[old.length] = mapping;
         client.options.keyMappings = grown;
         MENU_KEY = mapping;
      } catch (Throwable e) {
         System.err.println("[aclinte] could not register the menu key: " + e);
      }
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

   }

   // The PERFORMANCE rows are this mod's; the vanilla video settings are the
   // player's. Writing our defaults into vanilla options on every config change
   // reset his render distance and particles whenever he touched an unrelated
   // switch, and Reset to Default pushed distance 8 and particles All. Only a
   // perf row he changes is applied, and only keys he actually set.
   public static void applyPerfSettings() {
      applyPerfSettings((String)null);
   }

   public static void applyPerfSettings(String id) {
      try {
         Minecraft var1 = Minecraft.getInstance();
         if (var1 == null || var1.options == null) return;
            if ((id == null || "perf.fpscap".equals(id)) && config.values.containsKey("perf.fpscap")) var1.options.framerateLimit().set(config.num("perf.fpscap", 120));
            if ((id == null || "perf.dist".equals(id)) && config.values.containsKey("perf.dist")) var1.options.renderDistance().set(config.num("perf.dist", 8));
            if ((id == null || "perf.particles".equals(id)) && config.values.containsKey("perf.particles")) {
               String var5 = config.str("perf.particles", "All");
               ParticleStatus var3 = "Minimal".equals(var5) ? ParticleStatus.MINIMAL : ("Decreased".equals(var5) ? ParticleStatus.DECREASED : ParticleStatus.ALL);
               var1.options.particles().set(var3);
            }
            if ((id == null || "perf.shadows".equals(id)) && config.values.containsKey("perf.shadows")) var1.options.entityShadows().set(config.bool("perf.shadows", true));
            if ((id == null || "perf.bob".equals(id)) && config.values.containsKey("perf.bob")) var1.options.bobView().set(config.bool("perf.bob", true));
      } catch (Throwable var4) {
      }
   }

}
