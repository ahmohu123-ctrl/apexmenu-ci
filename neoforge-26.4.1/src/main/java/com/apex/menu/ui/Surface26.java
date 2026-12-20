package com.apex.menu.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2fStack;

/** The 26.x backend: an extractor that records the frame instead of drawing it. */
public final class Surface26 implements Surface {
   private final GuiGraphicsExtractor ext;

   public Surface26(GuiGraphicsExtractor ext) {
      this.ext = ext;
   }

   @Override
   public void fill(int x1, int y1, int x2, int y2, int color) {
      this.ext.fill(x1, y1, x2, y2, color);
   }

   @Override
   public void fillGradient(int x1, int y1, int x2, int y2, int top, int bottom) {
      this.ext.fillGradient(x1, y1, x2, y2, top, bottom);
   }

   @Override
   public int drawString(Font font, String text, int x, int y, int color) {
      this.ext.text(font, text, x, y, color);
      return x + font.width(text);
   }

   @Override
   public void enableScissor(int x1, int y1, int x2, int y2) {
      // 26.x takes the scissor in the same space the pose draws in, so a caller
      // that multiplies by uiScale clips the right and bottom edges off. That is
      // what hid the mod toggles: the row drew, the toggle was cut away.
      this.ext.enableScissor(x1, y1, x2, y2);
   }

   @Override
   public void disableScissor() {
      this.ext.disableScissor();
   }

   @Override
   public int guiWidth() {
      return this.ext.guiWidth();
   }

   @Override
   public int guiHeight() {
      return this.ext.guiHeight();
   }

   @Override
   public Matrix3x2fStack pose() {
      return this.ext.pose();
   }
}
