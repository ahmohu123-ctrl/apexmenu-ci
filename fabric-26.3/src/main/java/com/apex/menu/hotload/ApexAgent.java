package com.apex.menu.hotload;

import java.lang.instrument.Instrumentation;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.jar.JarFile;

/**
 * Gives us java.lang.instrument.Instrumentation from inside a running game.
 *
 * <p>Fabric launches the game without a Java agent, so there is no instrumentation
 * to begin with. The JDK will still hand one out if the JVM is asked the way the
 * {@code java} launcher asks: put this jar on the system class path for
 * instrumentation, then call {@code sun.instrument.InstrumentationImpl.loadAgent}
 * with this jar's own path. Both calls are reached through a trusted lookup,
 * because {@code sun.instrument} is not exported to us.
 *
 * <p>Nothing here redefines anything yet. It answers one question honestly: do we
 * have instrumentation, and can it redefine classes.
 */
public final class ApexAgent {
   private static Instrumentation instrumentation;
   private static String failure;

   private ApexAgent() {
   }

   /** Loaded by the JVM as an agent, when that happens. */
   public static void premain(String args, Instrumentation inst) {
      instrumentation = inst;
   }

   /** Also used when the JVM attaches us at runtime. */
   public static void agentmain(String args, Instrumentation inst) {
      instrumentation = inst;
   }

   public static synchronized Instrumentation get() {
      if (instrumentation != null) {
         return instrumentation;
      }
      if (failure != null) {
         return null;
      }
      try {
         Path self = Path.of(ApexAgent.class.getProtectionDomain().getCodeSource().getLocation().toURI());
         ClassLoader system = ClassLoader.getSystemClassLoader();

         java.lang.invoke.MethodHandles.Lookup trusted = trustedLookup();

         // the system loader must be able to hand the jar to the instrumentation API
         java.lang.invoke.MethodHandle append = trusted.findVirtual(system.getClass(), "appendToClassPathForInstrumentation",
            java.lang.invoke.MethodType.methodType(void.class, String.class));
         try (JarFile jar = new JarFile(self.toFile())) {
            append.invoke(system, self.toString());
         } catch (Throwable ignored) {
            // already on the path, or the JDK does not need it
         }

         Class<?> impl = Class.forName("sun.instrument.InstrumentationImpl");
         java.lang.invoke.MethodHandle loadAgent = trusted.findStatic(impl, "loadAgent", java.lang.invoke.MethodType.methodType(void.class, String.class));
         loadAgent.invoke(null, self.toString());
         if (instrumentation == null) {
            failure = "the JDK accepted the jar but returned no Instrumentation";
         }
      } catch (Throwable t) {
         failure = t.getClass().getSimpleName() + ": " + t.getMessage();
      }
      return instrumentation;
   }

   public static String status() {
      Instrumentation inst = get();
      if (inst == null) {
         return "no instrumentation: " + failure;
      }
      return "instrumentation acquired, redefineClasses=" + inst.isRedefineClassesSupported()
         + ", retransformClasses=" + inst.isRetransformClassesSupported();
   }

   /** A lookup with private access, which is what reaches sun.instrument. */
   private static java.lang.invoke.MethodHandles.Lookup trustedLookup() throws Exception {
      Field impl = java.lang.invoke.MethodHandles.Lookup.class.getDeclaredField("IMPL_LOOKUP");
      impl.setAccessible(true);
      return (java.lang.invoke.MethodHandles.Lookup)impl.get(null);
   }
}
