package com.apex.menu.hotload;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import net.fabricmc.loader.impl.launch.FabricLauncherBase;

/**
 * Turns a mod jar that was downloaded while the game is running into a mod the
 * game is actually running.
 *
 * <p>Stage 1: the jar goes on Fabric Loader's classpath, its fabric.mod.json is
 * read, its entrypoints are constructed and initialised, and the result says
 * what happened. A jar that is copied into mods/ but whose entrypoint never ran
 * reports as not loaded - the whole point is to tell the truth about it.
 *
 * <p>A mod whose mixins change game classes cannot be completed here: those
 * mixins are applied by the loader at launch and nothing in stage 1 re-applies
 * them. Such a jar reports MIXINS_NEED_RESTART instead of pretending.
 */
public final class ApexHotLoad {
   public enum Outcome {
      /** running now: its entrypoints were constructed and initialised */
      LOADED,
      /** its mixins are registered and every class they change is still unloaded */
      MIXINS_PENDING,
      /** it cannot come up live, and the reason says which class or config stopped it */
      MIXINS_NEED_RESTART,
      FAILED
   }

   public record Result(Outcome outcome, String modId, String name, String version,
                        List<String> entrypoints, String detail) {
      public boolean ok() {
         return outcome == Outcome.LOADED;
      }

      public String line() {
         return switch (outcome) {
            case LOADED -> name + " " + version + " is running (" + String.join(", ", entrypoints) + ")";
            case MIXINS_PENDING -> name + " " + version + " is set up for the next class load: " + detail;
            case MIXINS_NEED_RESTART -> name + " " + version + " needs a restart: " + detail;
            case FAILED -> "not loaded: " + detail;
         };
      }
   }

   private static final List<Result> LOADED_THIS_SESSION = Collections.synchronizedList(new ArrayList<>());

   private ApexHotLoad() {
   }

   public static List<Result> loadedThisSession() {
      synchronized (LOADED_THIS_SESSION) {
         return List.copyOf(LOADED_THIS_SESSION);
      }
   }

   /** Copies the jar into mods/ so the next launch keeps it, then loads it now. */
   public static Result add(Path downloaded, Path modsDir) {
      String name = "unknown jar";
      String version = "?";
      String modId = "?";
      try {
         if (!Files.isRegularFile(downloaded)) {
            return new Result(Outcome.FAILED, modId, name, version, List.of(), "file is not there");
         }
         Files.createDirectories(modsDir);
         Path target = modsDir.resolve(downloaded.getFileName().toString());
         if (!target.equals(downloaded)) {
            Files.copy(downloaded, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
         }

         JsonObject meta;
         boolean hasMixins;
         ApexMixinScan.Result mixins = null;
         try (JarFile jar = new JarFile(target.toFile())) {
            JarEntry entry = jar.getJarEntry("fabric.mod.json");
            if (entry == null) {
               return new Result(Outcome.FAILED, modId, name, version, List.of(), "no fabric.mod.json, not a Fabric mod");
            }
            try (InputStream in = jar.getInputStream(entry)) {
               meta = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            }
            mixins = ApexMixinScan.scan(jar, meta);
            hasMixins = mixins.touchesGame();
         }

         modId = meta.has("id") ? meta.get("id").getAsString() : "?";
         name = meta.has("name") ? meta.get("name").getAsString() : modId;
         version = meta.has("version") ? meta.get("version").getAsString() : "?";
         if (hasMixins) {
            // The rule for a mod that changes game classes: apply only to a class the
            // game has not loaded yet. A loaded class cannot gain the members a mixin
            // adds, and retransforming one is how a half-applied mixin becomes a crash
            // later, so anything we cannot prove unloaded is reported as a restart.
            List<String> targets = mixins.targets();
            if (mixins.unreadable() || targets.isEmpty()) {
               return new Result(Outcome.MIXINS_NEED_RESTART, modId, name, version, List.of(),
                  "cannot tell which classes it changes (" + mixins.line() + ")");
            }
            List<String> loaded = ApexLoadedClasses.alreadyLoaded(targets);
            if (loaded == null) {
               return new Result(Outcome.MIXINS_NEED_RESTART, modId, name, version, List.of(),
                  "cannot tell whether " + targets.get(0) + " is loaded yet (" + ApexAgent.status() + ")");
            }
            if (!loaded.isEmpty()) {
               return new Result(Outcome.MIXINS_NEED_RESTART, modId, name, version, List.of(),
                  "changes " + loaded.get(0) + ", which the game has already loaded");
            }
            try {
               for (String config : mixins.configs()) {
                  org.spongepowered.asm.mixin.Mixins.addConfiguration(
                     config.endsWith(".json") ? config : config + ".json");
               }
            } catch (Throwable t) {
               return new Result(Outcome.MIXINS_NEED_RESTART, modId, name, version, List.of(),
                  "its mixins could not be registered in the running game: " + t);
            }
            return new Result(Outcome.MIXINS_PENDING, modId, name, version, List.of(),
               targets.size() + " class(es) still unloaded, starting with " + targets.get(0)
                  + " - registered, not yet seen working");
         }

         FabricLauncherBase.getLauncher().addToClassPath(target);

         List<String> entrypoints = new ArrayList<>();
         ClassLoader parent = ApexHotLoad.class.getClassLoader();
         try (URLClassLoader loader = new URLClassLoader(new URL[]{target.toUri().toURL()}, parent)) {
            for (String key : new String[]{"client", "main", "server"}) {
               for (String className : entrypointsOf(meta, key)) {
                  Class<?> type = Class.forName(className, true, loader);
                  Object instance = type.getDeclaredConstructor().newInstance();
                  invokeIfPresent(instance, "onInitializeClient");
                  invokeIfPresent(instance, "onInitialize");
                  entrypoints.add(className);
               }
            }
         }

         Result result = entrypoints.isEmpty()
            ? new Result(Outcome.FAILED, modId, name, version, List.of(), "no entrypoints to start")
            : new Result(Outcome.LOADED, modId, name, version, List.copyOf(entrypoints), "started now");
         if (result.ok()) {
            LOADED_THIS_SESSION.add(result);
         }
         return result;
      } catch (Throwable t) {
         return new Result(Outcome.FAILED, modId, name, version, List.of(),
            t.getClass().getSimpleName() + ": " + String.valueOf(t.getMessage()));
      }
   }

   private static List<String> entrypointsOf(JsonObject meta, String key) {
      List<String> out = new ArrayList<>();
      if (!meta.has("entrypoints")) {
         return out;
      }
      JsonObject entrypoints = meta.getAsJsonObject("entrypoints");
      if (!entrypoints.has(key)) {
         return out;
      }
      JsonArray list = entrypoints.getAsJsonArray(key);
      for (JsonElement element : list) {
         if (element.isJsonPrimitive()) {
            out.add(element.getAsString());
         } else if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            if (object.has("value")) {
               out.add(object.get("value").getAsString());
            }
         }
      }
      return out;
   }

   private static void invokeIfPresent(Object instance, String method) {
      try {
         Method m = instance.getClass().getMethod(method);
         m.invoke(instance);
      } catch (NoSuchMethodException ignored) {
         // entrypoint types are free to implement only the callbacks they need
      } catch (Throwable t) {
         throw new IllegalStateException(method + " failed: " + t, t);
      }
   }
}
