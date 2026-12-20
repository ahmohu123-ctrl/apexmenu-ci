package com.apex.menu.ui;

/**
 * Vanilla allows exactly one screen blur per frame and throws
 * "Can only blur once per frame" on the second. Two of our screens can render
 * in the same frame - opening settings from the pause screen is one - so the
 * blur goes through this gate: the first caller in a frame wins and every other
 * caller in that same frame is told no.
 */
public final class Blur {
   private static final long MIN_GAP_NANOS = 5000000L; // a frame is ~16ms
   private static long lastNanos = 0L;

   private Blur() {
   }

   public static boolean once() {
      long now = System.nanoTime();
      if (now - lastNanos < MIN_GAP_NANOS) {
         return false;
      }
      lastNanos = now;
      return true;
   }
}
