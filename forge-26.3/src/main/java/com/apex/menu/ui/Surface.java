package com.apex.menu.ui;

import net.minecraft.client.gui.Font;
import org.joml.Matrix3x2fStack;

/**
 * The one drawing surface the screens talk to.
 *
 * 1.21.x hands a screen a Surface that draws as it is called. 26.x hands it
 * a GuiGraphicsExtractor that records the frame and renders it afterwards. The
 * screens do not need to know which: they draw through this, and the version
 * tree supplies the backend. The verbs below are exactly the ones the screens
 * use, so a backend is a thin adapter and not a second copy of the UI.
 */
public interface Surface {
   void fill(int x1, int y1, int x2, int y2, int color);

   void fillGradient(int x1, int y1, int x2, int y2, int top, int bottom);

   int drawString(Font font, String text, int x, int y, int color);

   void enableScissor(int x1, int y1, int x2, int y2);

   void disableScissor();

   int guiWidth();

   int guiHeight();

   Matrix3x2fStack pose();
}
