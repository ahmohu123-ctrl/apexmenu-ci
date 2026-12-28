package com.apex.menu;


import com.apex.menu.ui.Blur;
import com.apex.menu.ui.Draw;
import com.apex.menu.ui.Ease;
import com.apex.menu.ui.Sfx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * The window every client panel is drawn in: the card, the top bar with the mark and the
 * wordmark, the search field, the window buttons, the category sidebar with its footer
 * line, and the two buttons at the bottom right.
 *
 * The measurements are the ones taken off his references, in the 1334x750 frame, and are
 * multiplied by the screen's own scale, so a panel keeps its proportions at any
 * resolution and either GUI scale.
 *
 * A subclass supplies the categories, the heading, the body and what its two buttons do;
 * everything above that is the same window in both panels, which is what he asked for.
 */
public abstract class ShellScreen extends Screen {
   protected static final String NAME = "ACLINTE";

   private static final int REF_W = 1334;
   private static final int REF_H = 750;
   private static final int PANEL_X = 167;
   private static final int PANEL_Y = 55;
   private static final int PANEL_W = 1001;
   private static final int PANEL_H = 640;
   private static final int BAR_H = 80;
   private static final int SIDE_X = 14;
   private static final int SIDE_Y = 91;
   private static final int SIDE_W = 239;
   private static final int SIDE_ROW_H = 44;
   private static final int MAIN_X = 267;
   private static final int MAIN_Y = 91;

   protected static final int GREEN = 0xFF3A9A63;
   protected static final int GREEN_LINE = 0xFF57C98C;
   protected static final int CYAN = 0xFF7FE3FF;
   protected static final int TEXT = 0xFFEDEDF2;
   protected static final int TEXT_DIM = 0xFF9C9CA8;
   protected static final int TEXT_FAINT = 0xFF75757F;
   protected static final int AMBER = 0xFFE8C46A;

   protected float scale = 1.0F;
   protected int originX;
   protected int originY;
   protected int panelW;
   protected int panelH;

   protected String query = "";
   protected boolean searchFocused;
   protected int hoveredNav = -1;
   protected int hoveredButton = -1;
   protected long openNanos;
   protected String toast = "";
   protected long toastUntil;
   protected final List<int[]> navBoxes = new ArrayList<>();
   protected int scroll;
   private int framesDrawn;

   protected ShellScreen() {
      super(Component.literal(NAME));
   }

   // ---------------------------------------------------------------- what a panel supplies
   protected abstract List<String> categories();

   protected abstract String selectedCategory();

   protected abstract void selectCategory(String category);

   protected abstract String heading();

   protected abstract String subtitle();

   protected String searchPlaceholder() {
      return "Search...";
   }

   /** Left and right button labels, left first. */
   protected abstract String[] buttonLabels();

   protected abstract void onButton(int index);

   /** The panel's own content, inside the box it is given. */
   protected abstract void body(GuiGraphics g, int x, int y, int w, int h, int mouseX, int mouseY);

   /** What the cross and the minimise dash do: both leave this panel. */
   protected void closePanel() {
      this.onClose();
   }

   protected String frameName() {
      return "apex-shell.png";
   }

   // ---------------------------------------------------------------- lifecycle
   @Override
   protected void init() {
      this.scale = Math.min(this.width / (float) REF_W, this.height / (float) REF_H);
      this.panelW = u(PANEL_W);
      this.panelH = u(PANEL_H);
      this.originX = (this.width - this.panelW) / 2;
      this.originY = (this.height - this.panelH) / 2;
      this.openNanos = System.nanoTime();
      this.layoutSidebar();

      if (Boolean.getBoolean("apexmenu.verify")) {
         System.out.println("[apex-screen] " + this.getClass().getSimpleName() + " opened "
            + this.width + "x" + this.height + " categories=" + this.categories().size());
      }
      Sfx.open();
   }

   protected void layoutSidebar() {
      this.navBoxes.clear();
      int x = this.originX + u(SIDE_X);
      int w = u(SIDE_W);
      int y = this.originY + u(SIDE_Y) + u(8);
      int rowH = u(SIDE_ROW_H);
      for (int i = 0; i < this.categories().size(); i++) {
         this.navBoxes.add(new int[] { x + u(8), y, w - u(16), rowH, i });
         y += rowH + u(2);
      }
   }

   // ---------------------------------------------------------------- drawing
   @Override
   public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
      // the world behind the window is blurred and dimmed the way vanilla does it
      if (Blur.once()) {
         super.renderBackground(g, mouseX, mouseY, partial);
      }
   }

   @Override
   public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
      if (Boolean.getBoolean("apexmenu.verify") && this.framesDrawn < 60) {
         this.framesDrawn++;
         if (this.framesDrawn == 5) {
            ApexTitleScreen.writeFrameTo(this.frameName());
         }
      }

      float open = Ease.outCubic(Math.min(1.0F, (System.nanoTime() - this.openNanos) / 1.8E8F));
      int lift = Math.round((1.0F - open) * 10 * this.scale);

      Draw.roundedRect(g, this.originX, this.originY + lift, this.panelW, this.panelH, u(14), 0xF00B0D10);
      Draw.roundedBorder(g, this.originX - 1, this.originY + lift - 1, this.panelW + 2, this.panelH + 2, u(15), 0x5548B07A);
      Draw.roundedBorder(g, this.originX, this.originY + lift, this.panelW, this.panelH, u(14), 0x22FFFFFF);

      this.topBar(g, lift);
      int barH = u(BAR_H);
      g.fill(this.originX, this.originY + lift + barH, this.originX + this.panelW, this.originY + lift + barH + 1, 0x33FFFFFF);

      this.sidebar(g, lift);
      this.mainArea(g, mouseX, mouseY, lift);
      this.bottomBar(g, mouseX, mouseY, lift);
      this.toastBox(g);
   }

   protected void topBar(GuiGraphics g, int lift) {
      int x = this.originX + u(20);
      int y = this.originY + lift + u(16);
      int tile = u(34);

      Draw.roundedRect(g, x, y, tile, tile, u(8), 0xFF17301F);
      Draw.roundedBorder(g, x, y, tile, tile, u(8), 0x664FC98A);
      this.mark(g, x + tile / 4, y + tile / 5, tile / 2);

      int nameSize = u(17);
      int nx = x + tile + u(12);
      int capHeight = Math.round(nameSize * 0.78F);
      int markW = Math.round(capHeight * 0.86F);
      this.mark(g, nx, y + u(2) + (nameSize - capHeight), capHeight);
      this.text(g, NAME.substring(1), nx + markW + 1, y + u(2), nameSize, 0xFFFFFFFF, true);
      this.text(g, "v" + ApexMenu.VERSION, nx + 1, y + u(2) + nameSize + u(6), u(11), CYAN, false);

      int fieldW = u(246);
      int fieldH = u(24);
      int fieldX = this.originX + this.panelW - u(20) - u(60) - u(16) - fieldW;
      int fieldY = this.originY + lift + u(24);
      Draw.roundedRect(g, fieldX, fieldY, fieldW, fieldH, u(6), 0x33FFFFFF);
      Draw.roundedBorder(g, fieldX, fieldY, fieldW, fieldH, u(6), this.searchFocused ? 0x884FC98A : 0x22FFFFFF);
      this.magnifier(g, fieldX + u(8), fieldY + fieldH / 2 - u(4), u(9));
      String shown = this.query.isEmpty() ? this.searchPlaceholder() : this.query;
      this.text(g, shown, fieldX + u(22), fieldY + (fieldH - u(11)) / 2, u(11),
         this.query.isEmpty() ? TEXT_FAINT : TEXT, false);

      int dashX = this.originX + this.panelW - u(20) - u(42);
      int crossX = this.originX + this.panelW - u(20) - u(14);
      g.fill(dashX, fieldY + fieldH / 2, dashX + u(10), fieldY + fieldH / 2 + 1, TEXT_DIM);
      for (int i = 0; i < u(9); i++) {
         g.fill(crossX + i, fieldY + fieldH / 2 - u(4) + i, crossX + i + 1, fieldY + fieldH / 2 - u(4) + i + 1, TEXT_DIM);
         g.fill(crossX + i, fieldY + fieldH / 2 + u(4) - i, crossX + i + 1, fieldY + fieldH / 2 + u(4) - i + 1, TEXT_DIM);
      }
   }

   protected void sidebar(GuiGraphics g, int lift) {
      int x = this.originX + u(SIDE_X);
      int y = this.originY + lift + u(SIDE_Y);
      int w = u(SIDE_W);
      int h = this.panelH - u(SIDE_Y) - u(13);

      Draw.roundedRect(g, x, y, w, h, u(12), 0xAA14161A);
      Draw.roundedBorder(g, x, y, w, h, u(12), 0x1AFFFFFF);

      List<String> items = this.categories();
      for (int[] box : this.navBoxes) {
         int i = box[4];
         if (i >= items.size()) {
            continue;
         }
         String label = items.get(i);
         boolean selected = label.equals(this.selectedCategory());
         int bx = box[0];
         int by = box[1] + lift;
         int bw = box[2];
         int bh = box[3];

         if (selected) {
            Draw.roundedRect(g, bx, by, bw, bh, u(8), 0x332F7D4F);
            Draw.roundedBorder(g, bx, by, bw, bh, u(8), 0xAA57C98C);
         } else if (i == this.hoveredNav) {
            Draw.roundedRect(g, bx, by, bw, bh, u(8), 0x18FFFFFF);
         }

         int iconSize = u(15);
         int ix = bx + u(12);
         int iy = by + (bh - iconSize) / 2;
         this.navIcon(g, i, ix, iy, iconSize, selected ? GREEN_LINE : TEXT_DIM);

         int labelSize = u(13);
         int textX = ix + iconSize + u(11);
         int textW = bw - (textX - bx) - u(38);
         List<String> lines = this.wrap(label, textW, labelSize);
         int lineY = by + (bh - lines.size() * labelSize) / 2;
         for (String line : lines) {
            this.text(g, line, textX, lineY, labelSize, selected ? 0xFFDFF7E7 : TEXT_DIM, false);
            lineY += labelSize;
         }
         this.badge(g, i, bx, by, bw, bh);
      }

      int fy = y + h - u(26);
      g.fill(x + u(14), fy - u(12), x + w - u(14), fy - u(12) + 1, 0x22FFFFFF);
      this.footerLine(g, x + w / 2, fy);
   }

   /** A category may put a count on the right of its row; most do not. */
   protected void badge(GuiGraphics g, int index, int x, int y, int w, int h) {
   }

   protected void footerLine(GuiGraphics g, int cx, int y) {
      int size = u(11);
      String left = NAME + " v" + ApexMenu.VERSION;
      String right = "Main Menu";
      int lw = this.textWidth(left, size);
      int rw = this.textWidth(right, size);
      int gap = u(7);
      int total = lw + gap + 1 + gap + rw;
      int tx = cx - total / 2;
      this.text(g, left, tx, y, size, CYAN, false);
      g.fill(tx + lw + gap, y, tx + lw + gap + 1, y + size, 0x66FFFFFF);
      this.text(g, right, tx + lw + gap + 1 + gap, y, size, CYAN, false);
   }

   protected void mainArea(GuiGraphics g, int mouseX, int mouseY, int lift) {
      int x = this.originX + u(MAIN_X);
      int y = this.originY + lift + u(MAIN_Y);
      int w = this.panelW - u(MAIN_X) - u(14);
      int h = this.panelH - u(MAIN_Y) - u(60);

      // the title is the one run drawn above 1x: an integer 2x, translated to whole
      // pixels first, with the air the reference leaves under the divider
      this.textScaled(g, this.heading(), x, y + u(12), 2, TEXT);
      this.text(g, this.subtitle(), x, y + u(44), 9, TEXT_DIM, false);

      int bodyY = y + u(58);
      int bodyH = y + h - bodyY;
      this.body(g, x, bodyY, w, bodyH, mouseX, mouseY);
   }

   protected void bottomBar(GuiGraphics g, int mouseX, int mouseY, int lift) {
      String[] labels = this.buttonLabels();
      int h = u(34);
      int y = this.originY + lift + this.panelH - h - u(14);

      int rightW = Math.max(u(110), this.textWidth(labels[1], u(12)) + u(40));
      int leftW = Math.max(u(110), this.textWidth(labels[0], u(12)) + u(44));
      int rightX = this.originX + this.panelW - u(14) - rightW;
      int leftX = rightX - u(14) - leftW;

      this.hoveredButton = -1;
      if (this.inside(mouseX, mouseY, leftX, y, leftW, h)) {
         this.hoveredButton = 0;
      }
      if (this.inside(mouseX, mouseY, rightX, y, rightW, h)) {
         this.hoveredButton = 1;
      }

      boolean hotLeft = this.hoveredButton == 0;
      Draw.roundedRect(g, leftX, y, leftW, h, u(8), hotLeft ? 0xF02A2E34 : 0xE024282E);
      Draw.roundedBorder(g, leftX, y, leftW, h, u(8), hotLeft ? 0x66FFFFFF : 0x22FFFFFF);
      int arrow = u(11);
      Draw.triangleLeft(g, leftX + u(14), y + (h - arrow) / 2, arrow, TEXT);
      this.text(g, labels[0], leftX + u(32), y + (h - u(12)) / 2, u(12), TEXT, true);

      boolean hotRight = this.hoveredButton == 1;
      Draw.roundedRectGradient(g, rightX, y, rightW, h, u(8), hotRight ? 0xFF3FAE71 : GREEN, 0xFF2F7D4F);
      Draw.roundedBorder(g, rightX, y, rightW, h, u(8), hotRight ? 0xAA8FE6B4 : 0x664FC98A);
      this.textCentered(g, labels[1], rightX + rightW / 2, y + (h - u(12)) / 2, u(12), 0xFFFFFFFF, true);
   }

   protected void toastBox(GuiGraphics g) {
      if (this.toast.isEmpty() || System.currentTimeMillis() > this.toastUntil) {
         return;
      }
      int size = u(12);
      int w = this.textWidth(this.toast, size) + u(24);
      int h = u(28);
      int x = this.originX + (this.panelW - w) / 2;
      int y = this.originY + this.panelH - u(58);
      Draw.roundedRect(g, x, y, w, h, u(8), 0xF01A2A20);
      Draw.roundedBorder(g, x, y, w, h, u(8), 0x8857C98C);
      this.textCentered(g, this.toast, x + w / 2, y + (h - size) / 2, size, 0xFFDFF7E7, false);
   }

   protected void say(String message) {
      this.toast = message;
      this.toastUntil = System.currentTimeMillis() + 4000L;
   }

   // ---------------------------------------------------------------- input
   @Override
   public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent click, boolean doubled) {
      if (click.button() != 0) {
         return super.mouseClicked(click, doubled);
      }
      double mx = click.x();
      double my = click.y();

      int fieldW = u(246);
      int fieldH = u(24);
      int fieldX = this.originX + this.panelW - u(20) - u(60) - u(16) - fieldW;
      int fieldY = this.originY + u(24);
      boolean onField = this.inside(mx, my, fieldX, fieldY, fieldW, fieldH);
      this.searchFocused = onField;

      int crossX = this.originX + this.panelW - u(20) - u(14);
      if (this.inside(mx, my, crossX - u(6), fieldY, u(22), fieldH)) {
         Sfx.click();
         this.closePanel();
         return true;
      }
      int dashX = this.originX + this.panelW - u(20) - u(42);
      if (this.inside(mx, my, dashX - u(6), fieldY, u(22), fieldH)) {
         Sfx.click();
         this.closePanel();
         return true;
      }

      for (int[] box : this.navBoxes) {
         if (this.inside(mx, my, box[0], box[1], box[2], box[3])) {
            List<String> items = this.categories();
            if (box[4] < items.size()) {
               Sfx.click();
               this.selectCategory(items.get(box[4]));
               this.scroll = 0;
            }
            return true;
         }
      }

      int h = u(34);
      int y = this.originY + this.panelH - h - u(14);
      String[] labels = this.buttonLabels();
      int rightW = Math.max(u(110), this.textWidth(labels[1], u(12)) + u(40));
      int leftW = Math.max(u(110), this.textWidth(labels[0], u(12)) + u(44));
      int rightX = this.originX + this.panelW - u(14) - rightW;
      int leftX = rightX - u(14) - leftW;
      if (this.inside(mx, my, leftX, y, leftW, h)) {
         Sfx.click();
         this.onButton(0);
         return true;
      }
      if (this.inside(mx, my, rightX, y, rightW, h)) {
         Sfx.click();
         this.onButton(1);
         return true;
      }

      return super.mouseClicked(click, doubled);
   }

   @Override
   public void mouseMoved(double mx, double my) {
      int nav = -1;
      for (int[] box : this.navBoxes) {
         if (this.inside(mx, my, box[0], box[1], box[2], box[3])) {
            nav = box[4];
         }
      }
      if (nav != this.hoveredNav && nav >= 0) {
         Sfx.hover();
      }
      this.hoveredNav = nav;
   }

   @Override
   public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
      int key = event.key();
      if (this.searchFocused) {
         if (key == 259 && !this.query.isEmpty()) {
            this.query = this.query.substring(0, this.query.length() - 1);
            return true;
         }
         if (key == 256) {
            if (!this.query.isEmpty()) {
               this.query = "";
               return true;
            }
            this.searchFocused = false;
            return true;
         }
      }
      return super.keyPressed(event);
   }

   @Override
   public boolean charTyped(net.minecraft.client.input.CharacterEvent event) {
      char ch = (char) event.codepoint();
      if (this.searchFocused && this.query.length() < 40 && ch >= ' ' && ch != 127) {
         this.query += ch;
         return true;
      }
      return super.charTyped(event);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   // ---------------------------------------------------------------- helpers
   protected int u(int reference) {
      return Math.max(1, Math.round(reference * this.scale));
   }

   protected boolean inside(double mx, double my, int x, int y, int w, int h) {
      return mx >= x && mx <= x + w && my >= y && my <= y + h;
   }

   protected int hitBox(List<int[]> boxes, double mx, double my) {
      for (int[] box : boxes) {
         if (this.inside(mx, my, box[0], box[1], box[2], box[3])) {
            return box[4];
         }
      }
      return -1;
   }

   /** Text is drawn at whole multiples of the font's own 9px line, never a fraction of it. */
   protected int textFactor(int size) {
      // the GUI is already in GUI units: a run drawn at 1x is whole pixels on screen at
      // every guiScale, so nothing is scaled here. Size still drives spacing and width.
      return 1;
   }

   protected int textWidth(String text, int size) {
      return this.font.width(text) * this.textFactor(size);
   }

   protected void text(GuiGraphics g, String text, int x, int y, int size, int color, boolean bold) {
      float s = this.textFactor(size);
      g.pose().pushMatrix();
      // the glyph box starts above the line box, so a scaled run is nudged down by the
      // scale it gained: without this its top row is cut off
      g.pose().translate(Math.round(x), Math.round(y) + (int) s - 1);
      g.pose().scale(s, s);
      Draw.textRaw(g, this.font, text, 0, 0, color);
      if (bold) {
         Draw.textRaw(g, this.font, text, 1, 0, color);
      }
      g.pose().popMatrix();
   }

   /** A run at a whole multiple of the font line, drawn from an integer origin. */
   protected void textScaled(GuiGraphics g, String text, int x, int y, int factor, int color) {
      g.pose().pushMatrix();
      g.pose().translate(Math.round(x), Math.round(y));
      g.pose().scale(factor, factor);
      Draw.textRaw(g, this.font, text, 0, 0, color);
      g.pose().popMatrix();
   }

   protected void textCentered(GuiGraphics g, String text, int cx, int y, int size, int color, boolean bold) {
      this.text(g, text, cx - this.textWidth(text, size) / 2, y, size, color, bold);
   }

   protected String fit(String text, int maxW, int size) {
      if (this.textWidth(text, size) <= maxW) {
         return text;
      }
      String out = text;
      while (out.length() > 1 && this.textWidth(out + "...", size) > maxW) {
         out = out.substring(0, out.length() - 1);
      }
      return out + "...";
   }

   protected List<String> wrap(String text, int maxW, int size) {
      ArrayList<String> lines = new ArrayList<>();
      StringBuilder line = new StringBuilder();
      for (String word : text.split(" ")) {
         String candidate = line.isEmpty() ? word : line + " " + word;
         if (this.textWidth(candidate, size) > maxW && !line.isEmpty()) {
            lines.add(line.toString());
            line = new StringBuilder(word);
         } else {
            line = new StringBuilder(candidate);
         }
      }
      if (!line.isEmpty()) {
         lines.add(line.toString());
      }
      return lines;
   }

   /** The A of the wordmark: two strokes and a crossbar, in the client's violet. */
   protected void mark(GuiGraphics g, int x, int y, int size) {
      int thick = Math.max(1, Math.round(size * 0.17F));
      int w = Math.max(thick * 2 + 1, Math.round(size * 0.86F));
      for (int i = 0; i < size; i++) {
         float t = i / (float) Math.max(1, size - 1);
         int color = blend(0xFF7FE3FF, 0xFFE07FE0, t);
         int half = Math.round((w - thick) * 0.5F * t);
         int cx = x + w / 2;
         g.fill(cx - half, y + i, cx - half + thick, y + i + 1, color);
         g.fill(cx + half, y + i, cx + half + thick, y + i + 1, color);
      }
      int barY = y + Math.round(size * 0.62F);
      g.fill(x + Math.round(w * 0.12F), barY, x + w - Math.round(w * 0.12F),
         barY + Math.max(1, Math.round(size * 0.13F)), 0xFFC08BF0);
   }

   protected static int blend(int a, int b, float t) {
      int ar = (a >> 16) & 0xFF;
      int ag = (a >> 8) & 0xFF;
      int ab = a & 0xFF;
      int br = (b >> 16) & 0xFF;
      int bg = (b >> 8) & 0xFF;
      int bb = b & 0xFF;
      return 0xFF000000
         | (Math.round(ar + (br - ar) * t) << 16)
         | (Math.round(ag + (bg - ag) * t) << 8)
         | Math.round(ab + (bb - ab) * t);
   }

   protected void magnifier(GuiGraphics g, int x, int y, int size) {
      int r = size / 2;
      for (int i = 0; i < 24; i++) {
         double a = Math.PI * 2 * i / 24.0;
         int ax = x + r + (int) Math.round(Math.cos(a) * r);
         int ay = y + r + (int) Math.round(Math.sin(a) * r);
         g.fill(ax, ay, ax + 1, ay + 1, TEXT_DIM);
      }
      g.fill(x + size - 1, y + size - 1, x + size + 1, y + size + 1, TEXT_DIM);
   }

   protected void navIcon(GuiGraphics g, int index, int x, int y, int s, int color) {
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
         default -> {  // cube: a hexagon with a notch
            g.fill(x + s / 4, y, x + s - s / 4, y + s / 3, color);
            g.fill(x, y + s / 3, x + s, y + s - s / 3, color);
            g.fill(x + s / 4, y + s - s / 3, x + s - s / 4, y + s, color);
            g.fill(cx - 1, y + s / 3, cx + 1, y + s - s / 3, 0xFF12151A);
         }
      }
   }


   /** A filled disc, the building block of the small glyphs. */
   protected void disc(GuiGraphics g, int cx, int cy, int r, int color) {
      for (int yy = -r; yy <= r; yy++) {
         int half = (int) Math.round(Math.sqrt(Math.max(0, r * r - yy * yy)));
         g.fill(cx - half, cy + yy, cx + half + 1, cy + yy + 1, color);
      }
   }


   /** A ring of the given thickness, optionally with a gap at the top. */
   protected void ring(GuiGraphics g, int cx, int cy, int r, int thickness, int color, boolean gapTop) {
      int inner = Math.max(1, r - thickness);
      for (int yy = -r; yy <= r; yy++) {
         for (int xx = -r; xx <= r; xx++) {
            int d2 = xx * xx + yy * yy;
            boolean gap = gapTop && yy < 0 && Math.abs(xx) <= thickness;
            if (d2 <= r * r && d2 >= inner * inner && !gap) {
               g.fill(cx + xx, cy + yy, cx + xx + 1, cy + yy + 1, color);
            }
         }
      }
   }

}
