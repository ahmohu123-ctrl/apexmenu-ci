package com.apex.menu.hotload;

import java.lang.instrument.Instrumentation;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Which of a mod's mixin targets the running game has already loaded.
 *
 * <p>This is the whole safety rule of runtime mixin application: a class that is
 * already loaded cannot gain the members a mixin adds, and retransforming it is
 * how a half-applied mixin turns into a crash later. So the answer has to be
 * exact, and when it cannot be exact the caller must treat the mod as needing a
 * restart rather than guess in the permissive direction.
 */
public final class ApexLoadedClasses {
   private ApexLoadedClasses() {
   }

   /**
    * A published mod names its targets in the loader's intermediary namespace
    * (net.minecraft.class_339), while the running game may be using a different one.
    * Fabric's own mapping resolver is the authority on that, so it is asked rather
    * than guessed at; when it cannot answer, the name is left exactly as it came.
    */
   private static String toRuntimeName(String name) {
      try {
         net.fabricmc.loader.api.MappingResolver resolver =
            net.fabricmc.loader.api.FabricLoader.getInstance().getMappingResolver();
         String mapped = resolver.unmapClassName("intermediary", name);
         return mapped == null || mapped.isEmpty() ? name : mapped;
      } catch (Throwable ignored) {
         return name;
      }
   }

   /**
    * @return the targets that are already loaded, or null when the JVM will not
    *         tell us - null is not "none of them"
    */
   public static List<String> alreadyLoaded(List<String> binaryNames) {
      if (binaryNames.isEmpty()) {
         return List.of();
      }
      List<String> runtimeNames = new ArrayList<>();
      for (String name : binaryNames) {
         runtimeNames.add(toRuntimeName(name));
      }
      binaryNames = runtimeNames;
      Instrumentation inst = ApexAgent.get();
      if (inst == null) {
         return null;
      }
      Set<String> loaded = new HashSet<>();
      try {
         for (Class<?> type : inst.getAllLoadedClasses()) {
            loaded.add(type.getName());
         }
      } catch (Throwable t) {
         return null;
      }
      List<String> out = new ArrayList<>();
      for (String name : binaryNames) {
         if (loaded.contains(name)) {
            out.add(name);
         }
      }
      return out;
   }
}
