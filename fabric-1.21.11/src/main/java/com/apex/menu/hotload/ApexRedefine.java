package com.apex.menu.hotload;

import java.lang.instrument.ClassDefinition;
import java.lang.instrument.Instrumentation;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The only class-changing route the JVM allows without a class rebuild: swap the
 * body of a class that is already loaded, keeping its exact shape.
 *
 * <p>The JVM refuses a redefinition that adds or removes a field or a method, and
 * that is precisely what a mixin does to its target, so this covers a class whose
 * members are unchanged and nothing more. When it refuses, the refusal is passed
 * on with the JVM's own words instead of being hidden behind a success message.
 */
public final class ApexRedefine {
   public record Result(boolean ok, String reason) {
   }

   /** original bytes, kept for every class we are willing to put back */
   private static final Map<String, byte[]> ORIGINALS = new ConcurrentHashMap<>();

   private ApexRedefine() {
   }

   public static byte[] originalBytes(Class<?> type) {
      return ORIGINALS.computeIfAbsent(type.getName(), name -> {
         String path = name.replace('.', '/') + ".class";
         try (var in = type.getClassLoader() != null
                 ? type.getClassLoader().getResourceAsStream(path)
                 : ClassLoader.getSystemResourceAsStream(path)) {
            return in == null ? null : in.readAllBytes();
         } catch (Throwable t) {
            return null;
         }
      });
   }

   public static Result apply(Class<?> type, byte[] replacement) {
      Instrumentation inst = ApexAgent.get();
      if (inst == null) {
         return new Result(false, "no instrumentation: " + ApexAgent.status());
      }
      if (!inst.isRedefineClassesSupported()) {
         return new Result(false, "this JVM cannot redefine classes");
      }
      if (replacement == null || replacement.length == 0) {
         return new Result(false, "no bytes to apply");
      }
      try {
         inst.redefineClasses(new ClassDefinition(type, replacement));
         return new Result(true, "redefined " + type.getName());
      } catch (Throwable t) {
         // the JVM's message says exactly which member it would not accept
         return new Result(false, String.valueOf(t.getMessage()));
      }
   }

   /** Puts a class back the way it was loaded, if we ever captured it. */
   public static Result restore(Class<?> type) {
      byte[] original = ORIGINALS.get(type.getName());
      if (original == null) {
         return new Result(false, "no snapshot of " + type.getName());
      }
      return apply(type, original);
   }
}
