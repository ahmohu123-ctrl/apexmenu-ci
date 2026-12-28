package com.apex.menu;

import com.apex.menu.ui.Draw;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The client's small category glyphs, in one place so every panel draws the same shapes the
 * same way: filled rectangles on whole pixels, because an outline at this size is mush.
 */
public final class Glyphs {
   private Glyphs() {
   }

   public static void disc(GuiGraphics g, int cx, int cy, int r, int color) {
      for (int yy = -r; yy <= r; yy++) {
         int half = (int) Math.round(Math.sqrt(Math.max(0, r * r - yy * yy)));
         g.fill(cx - half, cy + yy, cx + half + 1, cy + yy + 1, color);
      }
   }

   public static void draw(GuiGraphics g, int index, int x, int y, int s, int color) {
      // built from filled rectangles on whole pixels, because an outline at this size is
      // mush: the silhouette has to carry the shape
      int q = Math.max(2, s / 5);
      int cx = x + s / 2;
      int cy = y + s / 2;
      switch (index) {
         case 0 -> {   // gear: a square body with four short nubs and a hole
            int a = Math.max(1, s / 5);
            g.fill(x + a, y + a, x + s - a, y + s - a, color);
            int nub = Math.max(1, s / 6);
            g.fill(cx - nub / 2, y, cx + nub / 2 + 1, y + a, color);
            g.fill(cx - nub / 2, y + s - a, cx + nub / 2 + 1, y + s, color);
            g.fill(x, cy - nub / 2, x + a, cy + nub / 2 + 1, color);
            g.fill(x + s - a, cy - nub / 2, x + s, cy + nub / 2 + 1, color);
            int hole = Math.max(2, s / 5);
            g.fill(cx - hole / 2, cy - hole / 2, cx + hole / 2, cy + hole / 2, 0xFF12151A);
         }
         case 1 -> {   // eye: a flat almond with a pupil
            int lens = Math.max(3, (s * 3) / 5);
            int top = cy - lens / 2;
            int bottom = cy + lens / 2;
            for (int i = top; i <= bottom; i++) {
               int d = Math.abs(i - cy);
               int w = s - (d * s) / Math.max(1, lens);
               if (w > 1) {
                  g.fill(cx - w / 2, i, cx + w / 2, i + 1, color);
               }
            }
            int pupil = Math.max(2, lens / 2);
            g.fill(cx - pupil / 2, cy - pupil / 2, cx + pupil / 2, cy + pupil / 2, 0xFF12151A);
            int dot = Math.max(1, pupil / 2);
            g.fill(cx - dot / 2, cy - dot / 2, cx + dot / 2, cy + dot / 2, color);
         }
         case 2 -> {   // monitor: a filled screen with a gap, and a stand
            g.fill(x, y, x + s, y + s - 2 * q, color);
            g.fill(x + q / 2, y + q, x + s - q / 2, y + s - 2 * q - q / 2, 0xFF12151A);
            g.fill(cx - q / 2, y + s - 2 * q, cx + q / 2 + 1, y + s, color);
         }
         case 3 -> {   // bolt: three filled steps
            int step = Math.max(2, s / 3);
            g.fill(cx - q, y, cx + q, y + step, color);
            g.fill(cx - q - step / 2, y + step, cx + q - step / 2, y + 2 * step, color);
            g.fill(cx - q - step, y + 2 * step, cx + q - step, y + s, color);
         }
         case 4 -> {   // keyboard: a filled bar with three dots
            g.fill(x, y + s / 3, x + s, y + s - s / 3, color);
            int dot = Math.max(1, s / 8);
            for (int i = 0; i < 3; i++) {
               int dx = x + s / 4 + i * (s / 4) - dot / 2;
               g.fill(dx, cy - dot / 2, dx + dot, cy - dot / 2 + dot, 0xFF12151A);
            }
         }
         case 5 -> {   // person: a circle over a trapezoid
            disc(g, cx, y + s / 3, Math.max(2, s / 4), color);
            for (int i = 0; i < s / 2; i++) {
               int w = s - i;
               g.fill(cx - w / 2, y + s / 2 + i, cx + w / 2, y + s / 2 + i + 1, color);
            }
         }
         case 8 -> {   // a four-point sparkle
            for (int i = 0; i < s; i++) {
               int d = Math.abs(i - s / 2);
               int w = Math.max(1, (s / 2 - d));
               g.fill(cx - w, y + i, cx + w, y + i + 1, color);
               g.fill(x + i, cy - w, x + i + 1, cy + w, color);
            }
         }
         case 9 -> {   // a puzzle piece: a body with a nub on top and a notch cut out
            g.fill(x + s / 4, y, x + 3 * s / 4, y + s / 3, color);
            g.fill(x, y + s / 3, x + s, y + s, color);
            g.fill(cx - q / 2, y + s / 2, cx + q / 2, y + s - q / 2, 0xFF12151A);
         }
         case 7 -> {   // a struck-through box, for disabled things
            g.fill(x, y, x + s, y + q / 2, color);
            g.fill(x, y + s - q / 2, x + s, y + s, color);
            g.fill(x, y, x + q / 2, y + s, color);
            g.fill(x + s - q / 2, y, x + s, y + s, color);
            for (int i = 0; i < s; i++) {
               g.fill(x + i, y + s - i, x + i + 1, y + s - i + 1, color);
            }
         }
         default -> {  // cube: a hexagon with a notch
            g.fill(x + s / 4, y, x + s - s / 4, y + s / 3, color);
            g.fill(x, y + s / 3, x + s, y + s - s / 3, color);
            g.fill(x + s / 4, y + s - s / 3, x + s - s / 4, y + s, color);
            g.fill(cx - 1, y + s / 3, cx + 1, y + s - s / 3, 0xFF12151A);
         }
      }
   }}
