package com.apex.menu;

import com.apex.menu.ui.Draw;
import com.apex.menu.ui.Ease;
import com.apex.menu.ui.Sfx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * The mods panel, laid out from his second reference (1334x750): a window with a top bar,
 * a category sidebar and a grid of cards. Every measurement below is in reference pixels
 * and multiplied by the screen's own scale, so the panel holds its proportions at any
 * resolution and either GUI scale.
 *
 * Everything on it is the instance's real state: the cards are the jars in this instance's
 * mods folder, the count is that number, and a toggle moves the jar out of the load path
 * for real.
 */
public class ModsScreen extends Screen {
   private static final boolean VERIFY = Boolean.getBoolean("apexmenu.verify");

   // the name on this panel, in one place: the top bar and the sidebar footer both read it
   private static final String NAME = "ACLINTE";

   // reference measurements, in the 1334x750 frame
   private static final int REF_W = 1334;
   private static final int REF_H = 750;
   private static final int PANEL_X = 167;
   private static final int PANEL_Y = 55;
   private static final int PANEL_W = 1001;
   private static final int PANEL_H = 596;
   private static final int BAR_H = 78;
   private static final int SIDE_X = 14;
   private static final int SIDE_Y = 94;
   private static final int SIDE_W = 239;
   private static final int SIDE_ROW_H = 40;
   private static final int MAIN_X = 267;
   private static final int CARD_W = 200;
   private static final int CARD_H = 125;
   private static final int CARD_GAP_X = 26;
   private static final int CARD_GAP_Y = 27;
   private static final int GRID_Y = 196;
   private static final int GRID_COLS = 3;

   private static final int GREEN = 0xFF3A9A63;
   private static final int GREEN_LINE = 0xFF57C98C;
   private static final int CYAN = 0xFF7FE3FF;
   private static final int TEXT = 0xFFEDEDF2;
   private static final int TEXT_DIM = 0xFF9C9CA8;
   private static final int TEXT_FAINT = 0xFF75757F;
   private static final int AMBER = 0xFFE8C46A;

   private float scale = 1.0F;
   private int px;
   private int py;
   private int pw;
   private int ph;

   private List<ModEntry> mods = new ArrayList<>();
   private final Map<String, Boolean> loadedAtOpen = new HashMap<>();
   private String category = Categories.ALL;
   private String query = "";
   private boolean searchFocused;
   private int scroll;
   private int hoveredCard = -1;
   private int hoveredNav = -1;
   private int hoveredButton = -1;
   private long openNanos;
   private int framesDrawn;
   private String toast = "";
   private long toastUntil;
   private final List<int[]> navBoxes = new ArrayList<>();
   private final List<int[]> cardBoxes = new ArrayList<>();

   public ModsScreen() {
      super(Component.literal(NAME));
   }

   @Override
   protected void init() {
      this.scale = Math.min(this.width / (float) REF_W, this.height / (float) REF_H);
      this.pw = Math.round(PANEL_W * this.scale);
      this.ph = Math.round(PANEL_H * this.scale);
      this.px = (this.width - this.pw) / 2;
      this.py = (this.height - this.ph) / 2;
      this.openNanos = System.nanoTime();
      this.reload();

      this.navBoxes.clear();
      int sideW = Math.round(SIDE_W * this.scale);
      int sideX = this.px + Math.round(SIDE_X * this.scale);
      int sideY = this.py + Math.round(SIDE_Y * this.scale);
      int rowH = Math.round(SIDE_ROW_H * this.scale);
      int y = sideY + Math.round(8 * this.scale);
      for (int i = 0; i < Categories.SIDEBAR.size(); i++) {
         this.navBoxes.add(new int[] { sideX + Math.round(8 * this.scale), y, sideW - Math.round(16 * this.scale), rowH, i });
         y += rowH + Math.round(3 * this.scale);
      }

      if (VERIFY) {
         System.out.println("[apex-screen] mods screen opened " + this.width + "x" + this.height
            + " mods=" + this.mods.size() + " class=" + this.getClass().getName());
      }
      Sfx.open();
   }

   private void reload() {
      this.mods = ModsFolder.scan();
      this.loadedAtOpen.clear();
      for (ModEntry entry : this.mods) {
         this.loadedAtOpen.put(entry.fileName, entry.enabled);
      }
      this.cardBoxes.clear();
   }

   private boolean pending(ModEntry entry) {
      Boolean was = this.loadedAtOpen.get(entry.fileName);
      return was != null && was != entry.enabled;
   }

   private boolean anyPending() {
      for (ModEntry entry : this.mods) {
         if (this.pending(entry)) {
            return true;
         }
      }
      return false;
   }

   private List<ModEntry> shown() {
      ArrayList<ModEntry> out = new ArrayList<>();
      String q = this.query.toLowerCase().trim();
      for (ModEntry entry : this.mods) {
         boolean inCategory = switch (this.category) {
            case Categories.DISABLED -> !entry.enabled;
            case Categories.ALL -> true;
            default -> this.category.equals(entry.category) && entry.enabled;
         };
         if (!inCategory) {
            continue;
         }
         if (!q.isEmpty()) {
            String hay = (entry.label() + " " + (entry.description == null ? "" : entry.description)
               + " " + (entry.id == null ? "" : entry.id)).toLowerCase();
            if (!hay.contains(q)) {
               continue;
            }
         }
         out.add(entry);
      }
      return out;
   }

   // ---------------------------------------------------------------- drawing
   @Override
   public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
      // the world behind the window is blurred and dimmed, as the reference shows
      if (com.apex.menu.ui.Blur.once()) {
         super.renderBackground(g, mouseX, mouseY, partial);
      }
   }

   @Override
   public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
      if (VERIFY && this.framesDrawn < 60) {
         this.framesDrawn++;
         if (this.framesDrawn == 5) {
            ApexTitleScreen.writeFrameTo("apex-mods.png");
         }
      }
      this.hoveredNav = this.hit(this.navBoxes, mouseX, mouseY);

      float open = Ease.outCubic(Math.min(1.0F, (System.nanoTime() - this.openNanos) / 1.8E8F));
      int lift = Math.round((1.0F - open) * 10 * this.scale);

      // the window: near black, a faint light edge, and the green glow along it
      Draw.roundedRect(g, this.px, this.py + lift, this.pw, this.ph, this.px(14), 0xF00B0D10);
      Draw.roundedBorder(g, this.px - 1, this.py + lift - 1, this.pw + 2, this.ph + 2, this.px(15), 0x5548B07A);
      Draw.roundedBorder(g, this.px, this.py + lift, this.pw, this.ph, this.px(14), 0x22FFFFFF);

      int barH = this.px(BAR_H);
      this.topBar(g, mouseX, mouseY, lift);
      g.fill(this.px, this.py + lift + barH, this.px + this.pw, this.py + lift + barH + 1, 0x33FFFFFF);

      this.sidebar(g, lift);
      this.main(g, mouseX, mouseY, lift);
      this.bottomBar(g, mouseX, mouseY, lift);
      this.toast(g);
   }

   private void topBar(GuiGraphics g, int mouseX, int mouseY, int lift) {
      int x = this.px + this.px(20);
      int y = this.py + lift + this.px(16);
      int tile = this.px(34);

      // the logo mark: the A on its own face
      Draw.roundedRect(g, x, y, tile, tile, this.px(8), 0xFF17301F);
      Draw.roundedBorder(g, x, y, tile, tile, this.px(8), 0x664FC98A);
      this.mark(g, x + tile / 4, y + tile / 5, tile / 2);

      int nameSize = this.px(17);
      int nx = x + tile + this.px(18);
      int nw = this.markWidth(nameSize);
      this.mark(g, nx, y + this.px(2), nameSize);
      this.text(g, NAME.substring(1), nx + nw + this.px(2), y + this.px(2), nameSize, 0xFFFFFFFF, true);
      this.text(g, "v" + ApexMenu.VERSION, nx + 1, y + nameSize + this.px(6), this.px(11), CYAN, false);

      // search, minimise, close
      int fieldW = this.px(246);
      int fieldH = this.px(24);
      int fieldX = this.px + this.pw - this.px(20) - this.px(60) - this.px(16) - fieldW;
      int fieldY = this.py + lift + this.px(24);
      Draw.roundedRect(g, fieldX, fieldY, fieldW, fieldH, this.px(6), 0x33FFFFFF);
      Draw.roundedBorder(g, fieldX, fieldY, fieldW, fieldH, this.px(6),
         this.searchFocused ? 0x884FC98A : 0x22FFFFFF);
      this.magnifier(g, fieldX + this.px(8), fieldY + fieldH / 2 - this.px(4), this.px(9));
      String shown = this.query.isEmpty() ? "Search mods..." : this.query;
      this.text(g, shown, fieldX + this.px(28), fieldY + (fieldH - this.px(11)) / 2, this.px(11),
         this.query.isEmpty() ? TEXT_FAINT : TEXT, false);

      int dashX = this.px + this.pw - this.px(20) - this.px(42);
      int crossX = this.px + this.pw - this.px(20) - this.px(14);
      g.fill(dashX, fieldY + fieldH / 2, dashX + this.px(10), fieldY + fieldH / 2 + 1, TEXT_DIM);
      for (int i = 0; i < this.px(9); i++) {
         g.fill(crossX + i, fieldY + fieldH / 2 - this.px(4) + i, crossX + i + 1, fieldY + fieldH / 2 - this.px(4) + i + 1, TEXT_DIM);
         g.fill(crossX + i, fieldY + fieldH / 2 + this.px(4) - i, crossX + i + 1, fieldY + fieldH / 2 + this.px(4) - i + 1, TEXT_DIM);
      }
   }

   private void sidebar(GuiGraphics g, int lift) {
      int x = this.px + this.px(SIDE_X);
      int y = this.py + lift + this.px(SIDE_Y);
      int w = this.px(SIDE_W);
      int h = this.ph - this.px(SIDE_Y) - this.px(13);

      Draw.roundedRect(g, x, y, w, h, this.px(12), 0xAA14161A);
      Draw.roundedBorder(g, x, y, w, h, this.px(12), 0x1AFFFFFF);

      for (int[] box : this.navBoxes) {
         int i = box[4];
         String label = Categories.SIDEBAR.get(i);
         boolean selected = label.equals(this.category);
         int bx = box[0];
         int by = box[1] + lift;
         int bw = box[2];
         int bh = box[3];

         if (selected) {
            Draw.roundedRect(g, bx, by, bw, bh, this.px(8), 0x332F7D4F);
            Draw.roundedBorder(g, bx, by, bw, bh, this.px(8), 0xAA57C98C);
         } else if (i == this.hoveredNav) {
            Draw.roundedRect(g, bx, by, bw, bh, this.px(8), 0x18FFFFFF);
         }

         int iconSize = this.px(15);
         int ix = bx + this.px(12);
         int iy = by + (bh - iconSize) / 2;
         this.navIcon(g, i, ix, iy, iconSize, selected ? GREEN_LINE : TEXT_DIM);

         int labelSize = this.px(14);
         int textX = ix + iconSize + this.px(11);
         int textW = bw - (textX - bx) - this.px(38);
         List<String> lines = this.wrap(label, textW, labelSize);
         int lineY = by + (bh - lines.size() * labelSize) / 2;
         for (String line : lines) {
            this.text(g, line, textX, lineY, labelSize, selected ? 0xFFDFF7E7 : TEXT_DIM, false);
            lineY += labelSize;
         }

         if (i == 0) {
            String count = String.valueOf(this.mods.size());
            int pillW = Math.max(this.px(22), this.textWidth(count, this.px(11)) + this.px(12));
            int pillH = this.px(17);
            int pillX = bx + bw - pillW - this.px(10);
            Draw.roundedRect(g, pillX, by + (bh - pillH) / 2, pillW, pillH, pillH / 2, 0xFF2F7D4F);
            this.textCentered(g, count, pillX + pillW / 2, by + (bh - this.px(11)) / 2, this.px(11), 0xFFEAFBF0, true);
         }
      }

      // the footer line the reference carries at the bottom of the sidebar
      int fy = y + h - this.px(26);
      g.fill(x + this.px(14), fy - this.px(12), x + w - this.px(14), fy - this.px(12) + 1, 0x22FFFFFF);
      String left = NAME + " v" + ApexMenu.VERSION;
      String right = "Main Menu";
      int size = this.px(11);
      int lw = this.textWidth(left, size);
      int rw = this.textWidth(right, size);
      int gap = this.px(7);
      int total = lw + gap + 1 + gap + rw;
      int tx = x + (w - total) / 2;
      this.text(g, left, tx, fy, size, CYAN, false);
      g.fill(tx + lw + gap, fy, tx + lw + gap + 1, fy + size, 0x66FFFFFF);
      this.text(g, right, tx + lw + gap + 1 + gap, fy, size, CYAN, false);
   }

   private void main(GuiGraphics g, int mouseX, int mouseY, int lift) {
      int x = this.px + this.px(MAIN_X);
      int y = this.py + lift + this.px(104);
      int w = this.pw - this.px(MAIN_X) - this.px(14);
      int h = this.ph - this.px(91) - this.px(60);

      this.text(g, "MODS & ADDONS", x, y, this.px(22), TEXT, true);
      this.text(g, "Manage installed client modifications and enhancements", x, y + this.px(30),
         this.px(12), TEXT_DIM, false);

      List<ModEntry> list = this.shown();
      int cardW = this.px(CARD_W);
      int cardH = this.px(CARD_H);
      int gapX = this.px(CARD_GAP_X);
      int gapY = this.px(CARD_GAP_Y);
      int gridTop = this.py + lift + this.px(GRID_Y);
      int gridBottom = this.py + lift + this.ph - this.px(72);

      this.cardBoxes.clear();
      this.hoveredCard = -1;
      if (list.isEmpty()) {
         this.text(g, this.mods.isEmpty() ? "No mods in this instance yet." : "Nothing here matches that.",
            x, gridTop + this.px(20), this.px(13), TEXT_FAINT, false);
         return;
      }

      for (int i = 0; i < list.size(); i++) {
         int col = i % GRID_COLS;
         int row = i / GRID_COLS;
         int cx = x + col * (cardW + gapX);
         int cy = gridTop + row * (cardH + gapY) - this.scroll;
         if (cy + cardH < gridTop || cy > gridBottom) {
            continue;
         }
         int[] box = new int[] { cx, cy, cardW, cardH };
         this.cardBoxes.add(new int[] { cx, cy, cardW, cardH, i });
         if (mouseX >= cx && mouseX <= cx + cardW && mouseY >= cy && mouseY <= cy + cardH
            && mouseY >= gridTop && mouseY <= gridBottom) {
            this.hoveredCard = i;
         }
      }

      // the grid is clipped to its own box: the cards scroll under the heading and the bar
      g.enableScissor(x, gridTop, x + w, gridBottom);
      for (int i = 0; i < list.size(); i++) {
         int col = i % GRID_COLS;
         int row = i / GRID_COLS;
         int cx = x + col * (cardW + gapX);
         int cy = gridTop + row * (cardH + gapY) - this.scroll;
         if (cy + cardH < gridTop || cy > gridBottom) {
            continue;
         }
         this.card(g, list.get(i), cx, cy, cardW, cardH, i == this.hoveredCard);
      }
      g.disableScissor();

      // the scrollbar, only when there is something to scroll
      int rows = (list.size() + GRID_COLS - 1) / GRID_COLS;
      int contentH = rows * (cardH + gapY) - gapY;
      int viewH = gridBottom - gridTop;
      if (contentH > viewH) {
         int trackX = x + w - this.px(10);
         g.fill(trackX, gridTop, trackX + this.px(3), gridBottom, 0x22FFFFFF);
         int thumbH = Math.max(this.px(24), viewH * viewH / contentH);
         int maxScroll = Math.max(1, contentH - viewH);
         int thumbY = gridTop + (viewH - thumbH) * this.scroll / maxScroll;
         Draw.roundedRect(g, trackX, thumbY, this.px(3), thumbH, this.px(2), 0x88FFFFFF);
      }
   }

   private void card(GuiGraphics g, ModEntry entry, int x, int y, int w, int h, boolean hot) {
      Draw.roundedRect(g, x, y, w, h, this.px(10), hot ? 0xF01B1F24 : 0xE0181B1F);
      Draw.roundedBorder(g, x, y, w, h, this.px(10), hot ? 0x44FFFFFF : 0x1FFFFFFF);

      int tile = this.px(28);
      int tx = x + this.px(12);
      int ty = y + this.px(12);
      Draw.roundedRect(g, tx, ty, tile, tile, this.px(7), this.tileColor(entry));
      String initial = entry.label().isEmpty() ? "?" : entry.label().substring(0, 1).toUpperCase();
      this.textCentered(g, initial, tx + tile / 2, ty + (tile - this.px(14)) / 2, this.px(14), 0xFFFFFFFF, true);

      int nameX = tx + tile + this.px(9);
      int nameSize = this.px(13);
      this.text(g, this.fit(entry.label(), x + w - this.px(12) - nameX, nameSize), nameX, ty + this.px(1),
         nameSize, TEXT, true);

      int descSize = this.px(11);
      String desc = entry.description == null || entry.description.isBlank()
         ? (entry.version == null ? "No description in this jar." : "Version " + entry.version)
         : entry.description;
      List<String> lines = this.wrap(desc, w - this.px(24), descSize);
      int dy = ty + tile + this.px(6);
      for (int i = 0; i < Math.min(2, lines.size()); i++) {
         this.text(g, lines.get(i), x + this.px(12), dy, descSize, TEXT_DIM, false);
         dy += descSize + this.px(2);
      }

      // status pill, and the plain truth when the change is not live yet
      int pillY = y + h - this.px(30);
      String status = entry.enabled ? "ENABLED" : "DISABLED";
      int statusSize = this.px(10);
      int pillW = this.textWidth(status, statusSize) + this.px(14);
      int pillH = this.px(16);
      int pillX = x + this.px(12);
      Draw.roundedRect(g, pillX, pillY, pillW, pillH, this.px(4),
         entry.enabled ? 0x222F7D4F : 0x1AFFFFFF);
      Draw.roundedBorder(g, pillX, pillY, pillW, pillH, this.px(4),
         entry.enabled ? 0xAA57C98C : 0x33FFFFFF);
      this.textCentered(g, status, pillX + pillW / 2, pillY + (pillH - statusSize) / 2, statusSize,
         entry.enabled ? 0xFF9FE6B4 : TEXT_FAINT, false);

      int switchW = this.px(30);
      int switchH = this.px(15);
      int switchX = x + w - switchW - this.px(12);
      int switchY = pillY + (pillH - switchH) / 2;
      Draw.toggle(g, switchX, switchY, switchW, switchH, entry.enabled ? 1.0F : 0.0F, 0.0F);

      if (this.pending(entry)) {
         this.text(g, "NEXT LAUNCH", switchX - this.px(6) - this.textWidth("NEXT LAUNCH", this.px(9)),
            pillY + (pillH - this.px(9)) / 2, this.px(9), AMBER, false);
      }
   }

   private void bottomBar(GuiGraphics g, int mouseX, int mouseY, int lift) {
      int h = this.px(34);
      int y = this.py + lift + this.ph - h - this.px(20);
      int applyW = this.px(136);
      int backW = this.px(176);
      int applyX = this.px + this.pw - this.px(14) - applyW;
      int backX = applyX - this.px(14) - backW;

      this.hoveredButton = -1;
      boolean onBack = this.inside(mouseX, mouseY, backX, y, backW, h);
      boolean onApply = this.inside(mouseX, mouseY, applyX, y, applyW, h);
      if (onBack) {
         this.hoveredButton = 0;
      }
      if (onApply) {
         this.hoveredButton = 1;
      }

      Draw.roundedRect(g, backX, y, backW, h, this.px(8), onBack ? 0xF02A2E34 : 0xE024282E);
      Draw.roundedBorder(g, backX, y, backW, h, this.px(8), onBack ? 0x66FFFFFF : 0x22FFFFFF);
      int arrow = this.px(11);
      Draw.triangleLeft(g, backX + this.px(16), y + (h - arrow) / 2, arrow, TEXT);
      this.text(g, "BACK TO SETTINGS", backX + this.px(34), y + (h - this.px(12)) / 2, this.px(12), TEXT, true);

      int top = this.anyPending() ? GREEN : 0xFF2C4B39;
      int bottom = this.anyPending() ? 0xFF2F7D4F : 0xFF24402F;
      Draw.roundedRectGradient(g, applyX, y, applyW, h, this.px(8), top, bottom);
      Draw.roundedBorder(g, applyX, y, applyW, h, this.px(8), onApply ? 0xAA8FE6B4 : 0x664FC98A);
      this.textCentered(g, "APPLY CHANGES", applyX + applyW / 2, y + (h - this.px(12)) / 2, this.px(12),
         0xFFFFFFFF, true);
   }

   private void toast(GuiGraphics g) {
      if (System.currentTimeMillis() > this.toastUntil || this.toast.isEmpty()) {
         return;
      }
      int size = this.px(12);
      int w = this.textWidth(this.toast, size) + this.px(24);
      int h = this.px(28);
      int x = this.px + (this.pw - w) / 2;
      int y = this.py + this.ph - this.px(58);
      Draw.roundedRect(g, x, y, w, h, this.px(8), 0xF01A2A20);
      Draw.roundedBorder(g, x, y, w, h, this.px(8), 0x8857C98C);
      this.textCentered(g, this.toast, x + w / 2, y + (h - size) / 2, size, 0xFFDFF7E7, false);
   }

   // ---------------------------------------------------------------- input
   @Override
   public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent click, boolean doubled) {
      if (click.button() != 0) {
         return super.mouseClicked(click, doubled);
      }
      double mx = click.x();
      double my = click.y();
      int lift = 0;

      // search field
      int fieldW = this.px(246);
      int fieldH = this.px(24);
      int fieldX = this.px + this.pw - this.px(20) - this.px(60) - this.px(16) - fieldW;
      int fieldY = this.py + lift + this.px(24);
      this.searchFocused = this.inside(mx, my, fieldX, fieldY, fieldW, fieldH);

      // close and minimise
      int crossX = this.px + this.pw - this.px(20) - this.px(14);
      if (this.inside(mx, my, crossX - this.px(6), fieldY, this.px(22), fieldH)) {
         Sfx.click();
         this.onClose();
         return true;
      }
      int dashX = this.px + this.pw - this.px(20) - this.px(42);
      if (this.inside(mx, my, dashX - this.px(6), fieldY, this.px(22), fieldH)) {
         Sfx.click();
         this.onClose();
         return true;
      }

      int nav = this.hit(this.navBoxes, mx, my);
      if (nav >= 0) {
         Sfx.click();
         this.category = Categories.SIDEBAR.get(nav);
         this.scroll = 0;
         return true;
      }

      List<ModEntry> list = this.shown();
      for (int[] box : this.cardBoxes) {
         if (!this.inside(mx, my, box[0], box[1], box[2], box[3])) {
            continue;
         }
         int cardH = box[3];
         int cardW = box[2];
         int switchW = this.px(30);
         int switchH = this.px(15);
         int switchX = box[0] + cardW - switchW - this.px(12);
         int switchY = box[1] + cardH - this.px(30) + (this.px(16) - switchH) / 2;
         ModEntry entry = list.get(box[4]);
         // the switch, or anywhere on the card's bottom row, flips it
         if (mx >= switchX - this.px(8) && my >= switchY - this.px(8)) {
            this.flip(entry);
            return true;
         }
         Sfx.click();
         return true;
      }

      int h = this.px(34);
      int y = this.py + lift + this.ph - h - this.px(14);
      int applyW = this.px(136);
      int backW = this.px(176);
      int applyX = this.px + this.pw - this.px(14) - applyW;
      int backX = applyX - this.px(14) - backW;
      if (this.inside(mx, my, backX, y, backW, h)) {
         Sfx.click();
         Minecraft.getInstance().setScreen(new ApexScreen());
         return true;
      }
      if (this.inside(mx, my, applyX, y, applyW, h)) {
         Sfx.click();
         this.apply();
         return true;
      }

      return super.mouseClicked(click, doubled);
   }

   private void flip(ModEntry entry) {
      Sfx.click();
      boolean wanted = !entry.enabled;
      boolean ended = ModsFolder.setEnabled(entry, wanted);
      this.reload();
      if (ended != wanted) {
         this.say("That jar could not be moved: is the game holding it open?");
         return;
      }
      if (wanted) {
         this.say(entry.label() + " will load on the next launch.");
      } else {
         this.say(entry.label() + " is out of the load path, and applies on the next launch.");
      }
   }

   private void apply() {
      if (!this.anyPending()) {
         this.say("Nothing to apply: these are the mods this session started with.");
         return;
      }
      this.say("Restart to load " + this.pendingCount() + " changed mod" + (this.pendingCount() == 1 ? "" : "s") + ".");
   }

   private int pendingCount() {
      int n = 0;
      for (ModEntry entry : this.mods) {
         if (this.pending(entry)) {
            n++;
         }
      }
      return n;
   }

   private void say(String message) {
      this.toast = message;
      this.toastUntil = System.currentTimeMillis() + 4000L;
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double dx, double dy) {
      List<ModEntry> list = this.shown();
      int rows = (list.size() + GRID_COLS - 1) / GRID_COLS;
      int contentH = rows * (this.px(CARD_H) + this.px(CARD_GAP_Y)) - this.px(CARD_GAP_Y);
      int viewH = this.ph - this.px(GRID_Y) - this.px(72);
      int max = Math.max(0, contentH - viewH);
      this.scroll = Math.max(0, Math.min(max, this.scroll - (int) Math.round(dy * this.px(28))));
      return true;
   }

   @Override
   public void mouseMoved(double mx, double my) {
      int nav = this.hit(this.navBoxes, mx, my);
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
            this.scroll = 0;
            return true;
         }
         if (key == 256) {
            if (!this.query.isEmpty()) {
               this.query = "";
               this.scroll = 0;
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
         this.scroll = 0;
         return true;
      }
      return super.charTyped(event);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   // ---------------------------------------------------------------- helpers
   private int px(int reference) {
      return Math.max(1, Math.round(reference * this.scale));
   }

   private boolean inside(double mx, double my, int x, int y, int w, int h) {
      return mx >= x && mx <= x + w && my >= y && my <= y + h;
   }

   private int hit(List<int[]> boxes, double mx, double my) {
      for (int[] box : boxes) {
         if (this.inside(mx, my, box[0], box[1], box[2], box[3])) {
            return box[4];
         }
      }
      return -1;
   }

   private int fontFactor(int size) {
      return 1;   // no scaled text: a run at 1x is whole pixels at every guiScale
   }

   private int textWidth(String text, int size) {
      return this.font.width(text) * this.fontFactor(size);
   }

   private void text(GuiGraphics g, String text, int x, int y, int size, int color, boolean bold) {
      float s = this.fontFactor(size);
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

   private void textCentered(GuiGraphics g, String text, int cx, int y, int size, int color, boolean bold) {
      this.text(g, text, cx - this.textWidth(text, size) / 2, y, size, color, bold);
   }

   private String fit(String text, int maxW, int size) {
      if (this.textWidth(text, size) <= maxW) {
         return text;
      }
      String out = text;
      while (out.length() > 1 && this.textWidth(out + "...", size) > maxW) {
         out = out.substring(0, out.length() - 1);
      }
      return out + "...";
   }

   private List<String> wrap(String text, int maxW, int size) {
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

   private int tileColor(ModEntry entry) {
      String key = entry.label().toLowerCase();
      int hash = Math.abs(key.hashCode());
      int[][] palette = {
         { 0xFF2F7D4F, 0xFF1E5A38 }, { 0xFF6A4BA8, 0xFF4A3080 }, { 0xFF2A6E9E, 0xFF1C4F76 },
         { 0xFF9E6B2A, 0xFF7A4E1C }, { 0xFF2F8A8A, 0xFF1F6363 }, { 0xFF8A3B5E, 0xFF66283F }
      };
      int[] pick = palette[hash % palette.length];
      return pick[0];
   }

   private int markWidth(int size) {
      return Math.round(size * 0.92F);
   }

   /** The A of the wordmark: two strokes and the crossbar, in the client's violet. */
   private void mark(GuiGraphics g, int x, int y, int size) {
      int thick = Math.max(1, Math.round(size * 0.16F));
      int w = this.markWidth(size);
      for (int i = 0; i < size; i++) {
         int half = Math.round(size * 0.10F + (i / (float) size) * w * 0.44F);
         int cx = x + w / 2;
         g.fill(cx - half, y + i, cx - half + thick, y + i + 1, 0xFFC77BF0);
         g.fill(cx + half - thick, y + i, cx + half, y + i + 1, 0xFF9B7BF0);
      }
      int barY = y + Math.round(size * 0.62F);
      g.fill(x, barY, x + w, barY + Math.max(1, Math.round(size * 0.11F)), 0xFFB98BF0);
   }

   private void magnifier(GuiGraphics g, int x, int y, int size) {
      int r = size / 2;
      for (int i = 0; i < 24; i++) {
         double a = Math.PI * 2 * i / 24.0;
         int ax = x + r + (int) Math.round(Math.cos(a) * r);
         int ay = y + r + (int) Math.round(Math.sin(a) * r);
         g.fill(ax, ay, ax + 1, ay + 1, TEXT_DIM);
      }
      g.fill(x + size - 1, y + size - 1, x + size + 1, y + size + 1, TEXT_DIM);
   }

   private void navIcon(GuiGraphics g, int index, int x, int y, int s, int color) {
      int t = Math.max(1, s / 8);
      switch (index) {
         case 0 -> {   // a cube, for every mod
            g.fill(x, y + s / 4, x + s, y + s / 4 + t, color);
            g.fill(x, y + 3 * s / 4 - t, x + s, y + 3 * s / 4, color);
            g.fill(x, y + s / 4, x + t, y + 3 * s / 4, color);
            g.fill(x + s - t, y + s / 4, x + s, y + 3 * s / 4, color);
            g.fill(x + s / 2 - t / 2, y, x + s / 2 + t, y + s / 4, color);
         }
         case 1 -> {   // a bolt, for performance
            for (int i = 0; i < s / 2; i++) {
               g.fill(x + s / 2 - i / 2, y + i, x + s / 2 - i / 2 + t, y + i + 1, color);
               g.fill(x + i / 2, y + s / 2 + i, x + i / 2 + t, y + s / 2 + i + 1, color);
            }
            g.fill(x + s / 4, y + s / 2 - t, x + s / 2, y + s / 2, color);
         }
         case 2 -> {   // a palette with its thumb hole, for visuals
            int cx = x + s / 2;
            int cy = y + s / 2;
            int r = s / 2;
            int inner = Math.max(1, r - t);
            for (int yy = -r; yy <= r; yy++) {
               for (int xx = -r; xx <= r; xx++) {
                  int d2 = xx * xx + yy * yy;
                  if (d2 <= r * r && d2 >= inner * inner) {
                     g.fill(cx + xx, cy + yy, cx + xx + 1, cy + yy + 1, color);
                  }
               }
            }
            g.fill(cx - s / 6, cy + s / 6, cx - s / 6 + t, cy + s / 6 + t, color);
         }
         case 3 -> {   // a monitor, for the HUD
            g.fill(x, y, x + s, y + 3 * s / 4, color);
            g.fill(x + t, y + t, x + s - t, y + 3 * s / 4 - t, 0xFF1A1D22);
            g.fill(x + s / 3, y + 3 * s / 4, x + 2 * s / 3, y + s, color);
         }
         case 4 -> {   // sparkles, for gameplay tweaks
            g.fill(x + s / 2 - t / 2, y, x + s / 2 + t, y + s, color);
            g.fill(x, y + s / 2 - t / 2, x + s, y + s / 2 + t, color);
            g.fill(x + s / 4, y + s / 4, x + s / 4 + t, y + s / 4 + t, color);
         }
         case 5 -> {   // a puzzle piece, for add-ons
            g.fill(x + s / 4, y, x + 3 * s / 4, y + s / 4, color);
            g.fill(x, y + s / 4, x + s, y + s, color);
            g.fill(x + s / 3, y + s / 3, x + 2 * s / 3, y + 3 * s / 4, 0xFF1A1D22);
         }
         default -> {  // a struck-through box, for the disabled
            g.fill(x, y, x + s, y + t, color);
            g.fill(x, y + s - t, x + s, y + s, color);
            g.fill(x, y, x + t, y + s, color);
            g.fill(x + s - t, y, x + s, y + s, color);
            for (int i = 0; i < s; i++) {
               g.fill(x + i, y + s - i, x + i + 1, y + s - i + 1, color);
            }
         }
      }
   }

}
