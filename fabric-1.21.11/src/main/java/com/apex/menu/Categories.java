package com.apex.menu;

import java.util.List;

/** Which section of the mods panel a jar belongs in, read from what the jar says about itself. */
public final class Categories {
   private Categories() {
   }

   public static final String ALL = "All Mods";
   public static final String PERFORMANCE = "Performance & Optimization";
   public static final String VISUALS = "Visuals & Aesthetics";
   public static final String HUD = "HUD & UI";
   public static final String GAMEPLAY = "Gameplay / Quality of Life";
   public static final String CUSTOM = "Custom / Add-ons";
   public static final String DISABLED = "Disabled Mods";

   public static final List<String> SIDEBAR = List.of(ALL, PERFORMANCE, VISUALS, HUD, GAMEPLAY, CUSTOM, DISABLED);

   private static final String[] PERFORMANCE_WORDS = {
      "sodium", "lithium", "ferrite", "krypton", "c2me", "starlight", "performan", "optimi", "fps",
      "memory", "thread", "chunk", "render distance", "embeddium", "badoptimizations", "moreculling",
      "dynamic fps", "entityculling", "noisium", "scalablelux", "vulkan"
   };
   private static final String[] VISUAL_WORDS = {
      "iris", "shader", "optifine", "continuity", "indium", "texture", "cape", "cosmetic", "zoom",
      "visual", "animation", "emote", "resource pack", "skin", "particle", "light", "distant",
      "sodium extra", "fresh animations", "entity model", "3d skin", "wavey"
   };
   private static final String[] HUD_WORDS = {
      "hud", "keystroke", "armor", "durabilit", "minimap", "mini-map", "waypoint", "ping",
      "coordinate", "display", "overlay", "tooltip", "appleskin", "wthit", "jade", "status",
      "crosshair", "inventory hud", "scoreboard", "chat head", "nametag"
   };
   private static final String[] GAMEPLAY_WORDS = {
      "reconnect", "quality of life", "qol", "recipe", "craft", "auto", "tweak", "util",
      "mouse", "control", "sort", "chest", "trade", "villager", "harvest", "fast", "easy",
      "sleep", "spawn", "torch", "light level", "pickup"
   };

   /** The jar's own words decide; nothing is guessed from the file name alone unless it says something. */
   public static String of(String name, String id, String description) {
      String text = ((name == null ? "" : name) + " " + (id == null ? "" : id) + " "
         + (description == null ? "" : description)).toLowerCase();
      if (hits(text, PERFORMANCE_WORDS) > 0) {
         return PERFORMANCE;
      }
      if (hits(text, HUD_WORDS) > 0) {
         return HUD;
      }
      if (hits(text, VISUAL_WORDS) > 0) {
         return VISUALS;
      }
      if (hits(text, GAMEPLAY_WORDS) > 0) {
         return GAMEPLAY;
      }
      return CUSTOM;
   }

   private static int hits(String text, String[] words) {
      int n = 0;
      for (String w : words) {
         if (text.contains(w)) {
            n++;
         }
      }
      return n;
   }
}
