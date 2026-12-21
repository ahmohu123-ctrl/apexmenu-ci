package com.apex.menu.hotload;

import java.lang.instrument.Instrumentation;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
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
   private static String lastAttachApiFailure;

   private ApexAgent() {
   }

   /** Loaded by the JVM as an agent, when that happens. */
   public static void premain(String args, Instrumentation inst) {
      instrumentation = inst;
   }

   /** Also used when the JVM attaches us at runtime. */
   public static void agentmain(String args, Instrumentation inst) {
      instrumentation = inst;
      adopt(inst);
   }

   /**
    * When the agent is loaded from a jar the JDK builds, it is a second copy of this
    * class with its own static fields, so setting ours here tells the game nothing.
    * The copy the game already has is found by name and handed the same instance.
    */
   private static void adopt(Instrumentation inst) {
      try {
         for (Class<?> type : inst.getAllLoadedClasses()) {
            if (type == ApexAgent.class || !"com.apex.menu.hotload.ApexAgent".equals(type.getName())) {
               continue;
            }
            java.lang.reflect.Field field = type.getDeclaredField("instrumentation");
            field.setAccessible(true);
            field.set(null, inst);
            System.out.println("[apex-agent] instrumentation handed to the game's own copy");
         }
      } catch (Throwable t) {
         System.out.println("[apex-agent] could not hand over instrumentation: " + t);
      }
   }

   public static synchronized Instrumentation get() {
      if (instrumentation != null) {
         return instrumentation;
      }
      if (failure != null) {
         return null;
      }
      // Attaching to a running JVM is not guaranteed to return: the JDK's own
      // loader can block inside the attach, and a probe that waits there forever
      // says nothing at all. The attach runs on its own thread, this call gives it
      // five seconds, and a wait that does not end is reported as the failure it is.
      final Throwable[] thrown = new Throwable[1];
      Thread attach = new Thread(() -> {
         try {
            attachNow();
         } catch (Throwable t) {
            thrown[0] = t;
         }
      }, "apex-agent-attach");
      attach.setDaemon(true);
      attach.start();
      try {
         attach.join(5000L);
      } catch (InterruptedException ignored) {
         Thread.currentThread().interrupt();
      }
      if (attach.isAlive()) {
         failure = "the attach did not return within 5s";
      } else if (thrown[0] != null) {
         failure = thrown[0].getClass().getSimpleName() + ": " + thrown[0].getMessage()
            + (lastAttachApiFailure == null ? "" : " (attach api: " + lastAttachApiFailure + ")");
      } else if (instrumentation == null) {
         failure = "the JDK accepted the jar but returned no Instrumentation (attach api: " + lastAttachApiFailure + ")";
      }
      return instrumentation;
   }

   private static void attachNow() throws Throwable {
      Path self = agentJar(Path.of(ApexAgent.class.getProtectionDomain().getCodeSource().getLocation().toURI()));

      // The supported route first: the JDK's own attach API, pointed at our own
      // process. It goes through the same agent loading the java launcher uses, and
      // it is the one that survives a module system that will not hand out
      // sun.instrument's internals.
      try {
         Class<?> vmClass = Class.forName("com.sun.tools.attach.VirtualMachine");
         String pid = String.valueOf(ProcessHandle.current().pid());
         Object vm = vmClass.getMethod("attach", String.class).invoke(null, pid);
         try {
            vmClass.getMethod("loadAgent", String.class).invoke(vm, self.toString());
         } finally {
            try {
               vmClass.getMethod("detach").invoke(vm);
            } catch (Throwable ignored) {
               // detaching is tidy, not required
            }
         }
         // the attach either worked or it did not: falling through to the older
         // route after a successful attach only hides which one failed
         return;
      } catch (Throwable attachFailed) {
         // fall through: the older route may still work, and if neither does the
         // caller reports both reasons rather than a bare null
         Throwable cause = attachFailed;
         while (cause instanceof java.lang.reflect.InvocationTargetException && cause.getCause() != null) {
            cause = cause.getCause();
         }
         lastAttachApiFailure = cause.getClass().getSimpleName() + ": " + cause.getMessage();
      }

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
      java.lang.invoke.MethodHandle loadAgent = trusted.findStatic(impl, "loadAgent",
         java.lang.invoke.MethodType.methodType(void.class, String.class));
      // a static handle takes the jar path and nothing else: passing a null receiver
      // as well is what produced "cannot convert MethodHandle(String)void to
      // (Void,String)void", and the attach never happened
      loadAgent.invoke(self.toString());
   }


   /**
    * The JDK can only load an agent from a jar. In a shipped build that is the mod's
    * own jar, but in a development client the classes live in a directory, and the
    * attach then fails with "Agent JAR not found or no Agent-Class attribute" - which
    * is what happened here. A directory becomes a small jar holding this one class.
    */
   private static Path agentJar(Path self) throws Exception {
      if (Files.isRegularFile(self)) {
         return self;
      }
      Path out = Files.createTempFile("apex-agent-", ".jar");
      out.toFile().deleteOnExit();
      String entry = ApexAgent.class.getName().replace('.', '/') + ".class";
      byte[] bytes;
      try (java.io.InputStream in = ApexAgent.class.getClassLoader().getResourceAsStream(entry)) {
         if (in == null) {
            throw new IllegalStateException("no class bytes for " + entry);
         }
         bytes = in.readAllBytes();
      }
      java.util.jar.Manifest manifest = new java.util.jar.Manifest();
      manifest.getMainAttributes().put(java.util.jar.Attributes.Name.MANIFEST_VERSION, "1.0");
      manifest.getMainAttributes().put(new java.util.jar.Attributes.Name("Agent-Class"), ApexAgent.class.getName());
      manifest.getMainAttributes().put(new java.util.jar.Attributes.Name("Premain-Class"), ApexAgent.class.getName());
      manifest.getMainAttributes().put(new java.util.jar.Attributes.Name("Can-Redefine-Classes"), "true");
      manifest.getMainAttributes().put(new java.util.jar.Attributes.Name("Can-Retransform-Classes"), "true");
      try (java.util.jar.JarOutputStream jar = new java.util.jar.JarOutputStream(Files.newOutputStream(out), manifest)) {
         jar.putNextEntry(new java.util.jar.JarEntry(entry));
         jar.write(bytes);
         jar.closeEntry();
      }
      return out;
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
