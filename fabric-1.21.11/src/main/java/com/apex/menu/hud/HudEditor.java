package com.apex.menu.hud;

import com.apex.menu.ApexConfig;
import com.apex.menu.ApexMenu;
import com.apex.menu.ui.Draw;
import com.apex.menu.ui.Theme;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Moves the HUD blocks with a grid under them.
 *
 * <p>Dragging by eye is how two blocks end up four pixels apart. Every block snaps to a
 * grid step while it is dragged, the grid is drawn only while something is moving so it
 * never sits on the game, and the position it will be saved at is printed under the
 * pointer. Shift drags freely for the cases the grid cannot express; the block still
 * says where it is.
 */
public class HudEditor extends Screen {
   /** One step of the grid, in GUI pixels. Eight divides the common HUD scales evenly. */
   public static final int STEP = 8;

   private static final String[] BLOCKS = new String[] { "fps", "ping", "coords", "keys" };

   private final Screen parent;
   private final Map<String, int[]> pos = new LinkedHashMap<>();
   private final Map<String, int[]> size = new LinkedHashMap<>();
   private String dragging = null;
   private int grabX = 0;
   private int grabY = 0;
   private boolean moved = false;

   public HudEditor(Screen parent) {
      super(Component.literal("HUD layout"));
      this.parent = parent;
   }

   private ApexConfig cfg() {
      return ApexMenu.config;
   }

   private int[] defaults(String id, int w, int h) {
      switch (id) {
         case "fps": return new int[] { 6, 6 };
         case "ping": return new int[] { 6, 24 };
         case "coords": return new int[] { 6, 42 };
         default: return new int[] { 6, Math.max(6, h - 60) };
      }
   }

   private void loadPositions() {
      this.pos.clear();
      this.size.clear();
      int w = this.width;
      int h = this.height;
      for (String id : BLOCKS) {
         String label = Lang.block(id);
         // the box is as wide as its own shaped text: a fixed width clipped "البينج"
         int bw = Math.max("keys".equals(id) ? 60 : 46, Draw.width(this.font, label) + 12);
         // the box is as tall as its own line, not a fixed 14: a fixed height left the
         // label sitting low in a frame that was taller than the text it held
         int lineH = this.font.lineHeight;
         int bh = "keys".equals(id) ? lineH * 3 + 10 : lineH + 6;
         int[] d = defaults(id, w, h);
         int x = cfg().num("hud." + id + ".x", d[0]);
         int y = cfg().num("hud." + id + ".y", d[1]);
         this.pos.put(id, new int[] { x, y });
         this.size.put(id, new int[] { bw, bh });
      }
   }

   @Override
   protected void init() {
      loadPositions();
   }

   private boolean enabled(String id) {
      switch (id) {
         case "fps": return cfg().bool("hud.fps", true);
         case "ping": return cfg().bool("hud.ping", false);
         case "coords": return cfg().bool("hud.coords", false);
         default: return cfg().bool("hud.keystrokes", true);
      }
   }

   private static int snap(int v) {
      return Math.round((float) v / STEP) * STEP;
   }

   @Override
   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      g.fill(0, 0, this.width, this.height, 0x8c000000);

      // the grid is only on screen while a block is being moved
      if (this.dragging != null) {
         for (int x = 0; x <= this.width; x += STEP) {
            g.fill(x, 0, x + 1, this.height, 0x22ffffff);
         }
         for (int y = 0; y <= this.height; y += STEP) {
            g.fill(0, y, this.width, y + 1, 0x22ffffff);
         }
      }

      for (String id : BLOCKS) {
         int[] p = this.pos.get(id);
         int[] s = this.size.get(id);
         boolean on = enabled(id);
         boolean held = id.equals(this.dragging);
         int fill = held ? 0x6639d75a : (on ? 0x44101010 : 0x22000000);
         int line = held ? Theme.ACCENT : (on ? 0xff8a8a96 : 0xff4a4a52);
         Draw.roundedRect(g, p[0], p[1], s[0], s[1], 4, fill);
         Draw.roundedBorder(g, p[0], p[1], s[0], s[1], 4, line);
         String label = Lang.block(id) + (on ? "" : Lang.off());
         Draw.text(g, this.font, label, p[0] + 4, p[1] + 3, on ? 0xffe8e8ee : 0xff9a9aa4);
         if (held) {
            // Latin letters around the numbers: an Arabic screen otherwise renders the
            // pair backwards, and the mark that fixes that has no glyph in this font and
            // drew a box. "X 104  Y 56" reads the same in both languages.
            String at = "X " + p[0] + "  Y " + p[1];
            Draw.text(g, this.font, at, p[0], p[1] - 10, Theme.ACCENT);
         }
      }

      String hint = Lang.hint(STEP);
      Draw.text(g, this.font, hint, 8, this.height - 14, 0xffb8b8c2);
      super.render(g, mouseX, mouseY, partialTick);
   }

   private String hit(double mx, double my) {
      for (String id : BLOCKS) {
         int[] p = this.pos.get(id);
         int[] s = this.size.get(id);
         if (mx >= p[0] && mx <= p[0] + s[0] && my >= p[1] && my <= p[1] + s[1]) {
            return id;
         }
      }
      return null;
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (event.button() == 1) {
         this.onClose();
         return true;
      }
      String id = hit(event.x(), event.y());
      if (id != null) {
         this.dragging = id;
         this.grabX = (int) event.x() - this.pos.get(id)[0];
         this.grabY = (int) event.y() - this.pos.get(id)[1];
         this.moved = false;
         return true;
      }
      return super.mouseClicked(event, doubleClick);
   }

   @Override
   public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
      if (this.dragging == null) {
         return super.mouseDragged(event, dragX, dragY);
      }
      int[] s = this.size.get(this.dragging);
      int nx = (int) Math.round(event.x()) - this.grabX;
      int ny = (int) Math.round(event.y()) - this.grabY;
      // this version's Screen has no hasShiftDown(); the input event carries its own
      // modifiers, and the same call ApexScreen uses works here
      if (!event.hasShiftDown()) {
         nx = snap(nx);
         ny = snap(ny);
      }
      nx = Math.max(0, Math.min(this.width - s[0], nx));
      ny = Math.max(0, Math.min(this.height - s[1], ny));
      this.pos.get(this.dragging)[0] = nx;
      this.pos.get(this.dragging)[1] = ny;
      this.moved = true;
      return true;
   }

   @Override
   public boolean mouseReleased(MouseButtonEvent event) {
      if (this.dragging != null) {
         save(this.dragging);
         System.out.println("[apex-hud] " + this.dragging + " at " + this.pos.get(this.dragging)[0] + "," + this.pos.get(this.dragging)[1] + " moved=" + this.moved);
         this.dragging = null;
         return true;
      }
      return super.mouseReleased(event);
   }

   private void save(String id) {
      int[] p = this.pos.get(id);
      cfg().set("hud." + id + ".x", Integer.toString(p[0]));
      cfg().set("hud." + id + ".y", Integer.toString(p[1]));
      cfg().save();
   }

   @Override
   public void onClose() {
      for (String id : BLOCKS) {
         save(id);
      }
      if (this.minecraft != null) {
         this.minecraft.setScreen(this.parent);
      }
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   /** The positions the editor would show, for a harness that has no mouse. */
   public Map<String, int[]> positions() {
      return this.pos;
   }

   /** Moves a block the way a drag would, snapping included: used by the verify hook. */
   public void moveTo(String id, int x, int y) {
      if (!this.pos.containsKey(id)) {
         return;
      }
      // hold the block as if the mouse had it, so the grid and the position label are
      // on screen for the frame - that is what the player sees mid-drag
      this.dragging = id;
      this.moved = true;
      int[] s = this.size.get(id);
      int nx = snap(Math.max(0, Math.min(this.width - s[0], x)));
      int ny = snap(Math.max(0, Math.min(this.height - s[1], y)));
      this.pos.get(id)[0] = nx;
      this.pos.get(id)[1] = ny;
      save(id);
      System.out.println("[apex-hud] " + id + " snapped to " + nx + "," + ny + " (asked " + x + "," + y + ", step " + STEP + ")");
   }
}
