package com.apex.menu;

import java.util.ArrayList;
import java.util.List;

public final class Settings {
   public static final int TOGGLE = 0;
   public static final int DROPDOWN = 1;
   public static final int SLIDER = 2;
   public static final int ACTION = 3;
   public static final int KEY = 4;
   public static final String[] TABS = new String[]{"MODS", "HUD OVERLAYS", "PERFORMANCE", "KEYSTROKES", "COSMETICS", "KEYBINDS", "PROFILES"};

   private static Settings.Def toggle(String var0, String var1, String var2, String var3, String var4) {
      return new Settings.Def(var0, var1, var2, var3, 0, null, 0, 0, var4, false);
   }

   private static Settings.Def soon(String var0, String var1, String var2, String var3) {
      return new Settings.Def(var0, var1, var2, var3, 0, null, 0, 0, "false", true);
   }

   private static Settings.Def drop(String var0, String var1, String var2, String var3, String var4, String... var5) {
      return new Settings.Def(var0, var1, var2, var3, 1, var5, 0, 0, var4, false);
   }

   private static Settings.Def slider(String var0, String var1, String var2, String var3, int var4, int var5, String var6) {
      return new Settings.Def(var0, var1, var2, var3, 2, null, var4, var5, var6, false);
   }

   private static Settings.Def action(String var0, String var1, String var2, String var3) {
      return new Settings.Def(var0, var1, var2, var3, 3, null, 0, 0, "", false);
   }

   private static Settings.Def key(String var0, String var1, String var2, String var3, String var4) {
      return new Settings.Def(var0, var1, var2, var3, 4, null, 0, 0, var4, false);
   }

   public static String[] groups(int var0) {
      switch (var0) {
         case 1:
            return new String[]{"General", "Keystrokes", "FPS & Ping", "Minimap & Radar", "Armor Status", "Crosshair"};
         case 2:
            return new String[]{"General", "Rendering", "Entities"};
         case 3:
            return new String[]{"Overlay", "Layout"};
         case 4:
            return new String[]{"Theme", "Panel", "Effects"};
         case 5:
            return new String[]{"Menu", "Vanilla"};
         case 6:
            return new String[]{"Profiles"};
         default:
            return new String[]{"Library", "Keystrokes", "FPS Counter"};
      }
   }

   public static List<Settings.Def> defs(int var0) {
      ArrayList var1 = new ArrayList();
      switch (var0) {
         case 1:
            var1.add(toggle("hud.background", "General", "HUD Background", "Soft panel behind every overlay", "true"));
            var1.add(toggle("hud.coords", "General", "Coordinates", "Show XYZ under the overlays", "false"));
            var1.add(slider("hud.coords.x", "General", "Coordinates X", "Across the screen, in percent", 0, 100, "2"));
            var1.add(slider("hud.coords.y", "General", "Coordinates Y", "Down the screen, in percent", 0, 100, "12"));
            var1.add(slider("hud.coords.scale", "General", "Coordinates Size", "Text size, in percent", 50, 300, "100"));
            var1.add(toggle("hud.keystrokes", "Keystrokes", "Keystrokes Mod", "WASD keys, lit while pressed", "true"));
            var1.add(drop("hud.layout", "Keystrokes", "Layout", "Key arrangement", "Default Layout", "Default Layout", "Compact", "Minimal"));
            var1.add(toggle("hud.fps", "FPS & Ping", "FPS Counter", "Live frames per second", "true"));
            var1.add(drop("hud.fpsstyle", "FPS & Ping", "Style", "How the counter is drawn", "Boxed", "Boxed", "Plain"));
            var1.add(slider("hud.fps.x", "FPS & Ping", "FPS X", "Across the screen, in percent", 0, 100, "2"));
            var1.add(slider("hud.fps.y", "FPS & Ping", "FPS Y", "Down the screen, in percent", 0, 100, "2"));
            var1.add(slider("hud.fps.scale", "FPS & Ping", "FPS Size", "Text size, in percent", 50, 300, "100"));
            var1.add(toggle("hud.ping", "FPS & Ping", "Ping Counter", "Server latency in ms", "false"));
            var1.add(slider("hud.ping.x", "FPS & Ping", "Ping X", "Across the screen, in percent", 0, 100, "2"));
            var1.add(slider("hud.ping.y", "FPS & Ping", "Ping Y", "Down the screen, in percent", 0, 100, "7"));
            var1.add(slider("hud.ping.scale", "FPS & Ping", "Ping Size", "Text size, in percent", 50, 300, "100"));
            var1.add(soon("hud.minimap", "Minimap & Radar", "Minimap & Radar", "Not in this build yet"));
            var1.add(soon("hud.armor", "Armor Status", "Armor Status", "Not in this build yet"));
            var1.add(soon("hud.crosshair", "Crosshair", "Crosshair Editor", "Not in this build yet"));
            break;
         case 2:
            var1.add(slider("perf.fpscap", "General", "FPS Limit", "Caps the frame rate", 30, 260, "120"));
            var1.add(slider("perf.dist", "Rendering", "Render Distance", "Chunks drawn around you", 2, 16, "8"));
            var1.add(drop("perf.particles", "Rendering", "Particles", "Particle density", "All", "All", "Decreased", "Minimal"));
            var1.add(toggle("perf.shadows", "Entities", "Entity Shadows", "Shadow under each entity", "true"));
            var1.add(toggle("perf.bob", "Entities", "View Bobbing", "Camera bob while walking", "true"));
            var1.add(toggle("perf.anim", "Rendering", "APEX Animations", "Motion inside APEX screens", "true"));
            break;
         case 3:
            var1.add(toggle("keys.show", "Overlay", "Keystrokes Overlay", "Master switch for the overlay", "true"));
            var1.add(toggle("keys.background", "Overlay", "Key Background", "Draw a panel behind the keys", "true"));
            var1.add(slider("keys.size", "Layout", "Key Size", "Scale of the key boxes", 50, 150, "100"));
            var1.add(drop("keys.layout", "Layout", "Layout", "Key arrangement", "Default Layout", "Default Layout", "Compact", "Minimal"));
            var1.add(toggle("keys.sprint", "Overlay", "Sprint Key", "Show the sprint key", "false"));
            break;
         case 4:
            var1.add(drop("cosm.accent", "Theme", "Accent Color", "Highlight colour", "Apex Green", "Apex Green", "Cyan", "Violet", "Amber"));
            var1.add(slider("cosm.radius", "Panel", "Corner Radius", "Roundness of panels and rows", 0, 12, "6"));
            var1.add(slider("cosm.opacity", "Panel", "Panel Opacity", "Darkness of the glass panels", 40, 100, "88"));
            var1.add(toggle("cosm.glow", "Effects", "Glow Effects", "Soft glow on active elements", "true"));
            var1.add(toggle("cosm.blur", "Effects", "Menu Blur", "Blur the world behind the menu", "true"));
            break;
         case 5:
            var1.add(key("bind.open", "Menu", "Open APEX Menu", "Shortcut stored by APEX", "RIGHT SHIFT"));
            var1.add(key("bind.update", "Menu", "Open Update Screen", "Shortcut stored by APEX", "NONE"));
            var1.add(action("bind.vanilla", "Vanilla", "Minecraft Controls...", "Open the vanilla controls screen"));
            var1.add(toggle("menu.vanillaPause", "Vanilla", "Vanilla Pause Menu", "Use Minecraft's own pause screen, with APEX CLIENT SETTINGS inside it", "false"));
            var1.add(toggle("menu.vanillaTitle", "Vanilla", "Vanilla Title Screen", "Use Minecraft's own title screen instead of the APEX one", "false"));
            break;
         case 6:
            var1.add(action("prof.update", "Profiles", "Check for Updates", "Open the APEX update screen"));
            var1.add(action("prof.save", "Profiles", "Save Current Settings", "Store this setup as a profile"));
      }

      return var1;
   }

   public static Settings.Def find(int var0, String var1) {
      for (Settings.Def var3 : defs(var0)) {
         if (var3.id.equals(var1)) {
            return var3;
         }
      }

      return null;
   }

   public static final class Def {
      public final String id;
      public final String group;
      public final String label;
      public final String sub;
      public final int kind;
      public final String[] opts;
      public final int min;
      public final int max;
      public final String def;
      public final boolean soon;

      Def(String var1, String var2, String var3, String var4, int var5, String[] var6, int var7, int var8, String var9, boolean var10) {
         this.id = var1;
         this.group = var2;
         this.label = var3;
         this.sub = var4;
         this.kind = var5;
         this.opts = var6;
         this.min = var7;
         this.max = var8;
         this.def = var9;
         this.soon = var10;
      }
   }
}
