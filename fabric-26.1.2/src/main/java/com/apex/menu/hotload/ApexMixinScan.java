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
   public record Result(List<String> configs, List<String> packages, List<String> targets,
                        boolean unreadable) {
      public boolean touchesGame() {
         return !packages.isEmpty() || !targets.isEmpty();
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
      List<String> targets = new ArrayList<>();
      boolean unreadable = false;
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
            String pkg = json.has("package") ? json.get("package").getAsString() : "";
            // a config lists its mixins under "mixins", "client", "server" or "common"
            // depending on where they may apply - Mod Menu uses "client" only, and
            // reading just "mixins" made it look like a mod that changes nothing
            for (String key : new String[]{"mixins", "client", "server", "common"}) {
               if (!json.has(key) || !json.get(key).isJsonArray()) {
                  continue;
               }
               JsonArray list = json.getAsJsonArray(key);
               for (JsonElement element : list) {
                  String target = element.isJsonObject()
                     ? (element.getAsJsonObject().has("class") ? element.getAsJsonObject().get("class").getAsString() : "")
                     : element.getAsString();
                  String mixinPkg = target.contains(".") ? target.substring(0, target.lastIndexOf('.')) : target;
                  if (!mixinPkg.isEmpty() && !packages.contains(mixinPkg)) {
                     packages.add(mixinPkg);
                  }
                  targetsIn(jar, pkg, target, targets);
               }
            }
         } catch (Throwable ignored) {
            // a config we cannot read is still a config, so it still counts, and the
            // caller is told so instead of being handed an empty target list
            packages.add(config);
            unreadable = true;
         }
      }
      return new Result(List.copyOf(configs), List.copyOf(packages), List.copyOf(targets), unreadable);
   }

   /** The game classes a config's mixins actually change, from their @Mixin annotations. */
   private static List<String> targetsIn(JarFile jar, String pkg, String mixinName, List<String> into) {
      String dir = pkg.isEmpty() ? "" : pkg.replace('.', '/') + "/";
      JarEntry entry = jar.getJarEntry(dir + mixinName.replace('.', '/') + ".class");
      if (entry == null) {
         return into;
      }
      try (InputStream in = jar.getInputStream(entry)) {
         byte[] bytes = in.readAllBytes();
         new org.objectweb.asm.ClassReader(bytes).accept(new org.objectweb.asm.ClassVisitor(org.objectweb.asm.Opcodes.ASM9) {
            @Override
            public org.objectweb.asm.AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
               if (!"Lorg/spongepowered/asm/mixin/Mixin;".equals(descriptor)) {
                  return null;
               }
               return new org.objectweb.asm.AnnotationVisitor(org.objectweb.asm.Opcodes.ASM9) {
                  @Override
                  public void visit(String name, Object value) {
                     if ("value".equals(name) && value instanceof org.objectweb.asm.Type type) {
                        add(type.getInternalName());
                     }
                  }

                  @Override
                  public org.objectweb.asm.AnnotationVisitor visitArray(String name) {
                     return new org.objectweb.asm.AnnotationVisitor(org.objectweb.asm.Opcodes.ASM9) {
                        @Override
                        public void visit(String element, Object value) {
                           if (value instanceof org.objectweb.asm.Type type && "value".equals(name)) {
                              add(type.getInternalName());
                           } else if (value instanceof String text && "targets".equals(name)) {
                              add(text.replace('.', '/'));
                           }
                        }
                     };
                  }
               };
            }

            private void add(String internalName) {
               String binary = internalName.replace('/', '.');
               if (!binary.isEmpty() && !into.contains(binary)) {
                  into.add(binary);
               }
            }
         }, org.objectweb.asm.ClassReader.SKIP_CODE | org.objectweb.asm.ClassReader.SKIP_DEBUG
            | org.objectweb.asm.ClassReader.SKIP_FRAMES);
      } catch (Throwable ignored) {
         // a mixin we cannot read is still a mixin, and the caller fails closed on that
      }
      return into;
   }
}
