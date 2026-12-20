package com.apex.menu.hotload;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * Reads what a mod asks the loader to change, before we promise it can run.
 *
 * <p>Mixin configs name the packages they touch. A mod that only adds its own
 * screens, commands or HUD code names none, and those are the mods that can start
 * live. A mod that names game packages changes classes that are already loaded,
 * and nothing in the JVM lets those gain the members a mixin adds.
 */
public final class ApexMixinScan {
   public record Result(List<String> configs, List<String> packages) {
      public boolean touchesGame() {
         return !packages.isEmpty();
      }

      public String line() {
         if (configs.isEmpty()) {
            return "no mixins";
         }
         return configs.size() + " mixin config(s) touching " + packages.size() + " package(s): "
            + String.join(", ", packages.subList(0, Math.min(4, packages.size())));
      }
   }

   private ApexMixinScan() {
   }

   public static Result scan(JarFile jar, JsonObject meta) {
      List<String> configs = new ArrayList<>();
      if (meta.has("mixins")) {
         JsonElement mixins = meta.get("mixins");
         if (mixins.isJsonArray()) {
            for (JsonElement element : mixins.getAsJsonArray()) {
               if (element.isJsonPrimitive()) {
                  configs.add(element.getAsString());
               } else if (element.isJsonObject() && element.getAsJsonObject().has("config")) {
                  configs.add(element.getAsJsonObject().get("config").getAsString());
               }
            }
         } else if (mixins.isJsonPrimitive()) {
            configs.add(mixins.getAsString());
         }
      }
      List<String> packages = new ArrayList<>();
      for (String config : configs) {
         String name = config.endsWith(".json") ? config : config + ".json";
         JarEntry entry = jar.getJarEntry(name);
         if (entry == null) {
            continue;
         }
         try (InputStream in = jar.getInputStream(entry)) {
            JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            if (json.has("package")) {
               packages.add(json.get("package").getAsString());
            }
            if (json.has("mixins")) {
               JsonArray list = json.getAsJsonArray("mixins");
               for (JsonElement element : list) {
                  String target = element.isJsonObject()
                     ? (element.getAsJsonObject().has("class") ? element.getAsJsonObject().get("class").getAsString() : "")
                     : element.getAsString();
                  String pkg = target.contains(".") ? target.substring(0, target.lastIndexOf('.')) : target;
                  if (!pkg.isEmpty() && !packages.contains(pkg)) {
                     packages.add(pkg);
                  }
               }
            }
         } catch (Throwable ignored) {
            // a config we cannot read is still a config, so it still counts
            packages.add(config);
         }
      }
      return new Result(List.copyOf(configs), List.copyOf(packages));
   }
}
