package com.apex.menu;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

public class ApexConfig {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   public Map<String, String> values = new LinkedHashMap<>();

   public static Path dir() {
      return FabricLoader.getInstance().getConfigDir();
   }

   public static Path file() {
      return dir().resolve("apexmenu.json");
   }

   public static ApexConfig load() {
      Path var0 = file();
      if (Files.exists(var0)) {
         try (BufferedReader var1 = Files.newBufferedReader(var0, StandardCharsets.UTF_8)) {
            ApexConfig var2 = (ApexConfig)GSON.fromJson(var1, ApexConfig.class);
            if (var2 != null) {
               if (var2.values == null) {
                  var2.values = new LinkedHashMap<>();
               }

               return var2;
            }

            return new ApexConfig();
         } catch (Exception var6) {
            // A settings file that cannot be read is not an empty settings file.
            // Say so, and keep the unreadable file under another name, so the next
            // save cannot quietly write defaults over what the player had.
            System.err.println("[apex-config] could not read the settings file: " + var6);
            try {
               Path var3 = var0.resolveSibling("apexmenu.json.broken-" + System.currentTimeMillis());
               Files.move(var0, var3);
               System.err.println("[apex-config] the unreadable file was kept as " + var3);
            } catch (Exception var7) {
               System.err.println("[apex-config] the unreadable file could not be kept aside: " + var7);
            }
         }
      }

      return new ApexConfig();
   }

   public boolean save() {
      try {
         Path var1 = file();
         Files.createDirectories(var1.getParent());

         try (BufferedWriter var2 = Files.newBufferedWriter(var1, StandardCharsets.UTF_8)) {
            GSON.toJson(this, var2);
         }
         return true;
      } catch (Exception var7) {
         // A settings change that cannot be written must not look saved.
         System.err.println("[apex-config] could not write the settings file: " + var7);
         return false;
      }
   }

   public String str(String var1, String var2) {
      String var3 = this.values.get(var1);
      return var3 == null ? var2 : var3;
   }

   public boolean bool(String var1, boolean var2) {
      return "true".equals(this.str(var1, var2 ? "true" : "false"));
   }

   public int num(String var1, int var2) {
      try {
         return Integer.parseInt(this.str(var1, Integer.toString(var2)));
      } catch (Exception var4) {
         return var2;
      }
   }

   public void set(String var1, String var2) {
      this.values.put(var1, var2);
   }

   public void saveTo(Path var1) {
      try {
         Files.createDirectories(var1.getParent());

         try (BufferedWriter var2 = Files.newBufferedWriter(var1, StandardCharsets.UTF_8)) {
            GSON.toJson(this, var2);
         }
      } catch (Exception var7) {
         // A settings change that cannot be written must not look saved.
         System.err.println("[apex-config] could not write the settings file: " + var7);
      }
   }

   public static ApexConfig loadFrom(Path var0) {
      if (!Files.exists(var0)) {
         return null;
      } else {
         try (BufferedReader var1 = Files.newBufferedReader(var0, StandardCharsets.UTF_8)) {
            ApexConfig var2 = (ApexConfig)GSON.fromJson(var1, ApexConfig.class);
            if (var2 != null) {
               if (var2.values == null) {
                  var2.values = new LinkedHashMap<>();
               }

               return var2;
            } else {
               return null;
            }
         } catch (Exception var6) {
            return null;
         }
      }
   }
}
