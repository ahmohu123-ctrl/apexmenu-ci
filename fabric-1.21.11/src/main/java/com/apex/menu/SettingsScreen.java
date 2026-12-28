package com.apex.menu;

import com.mojang.blaze3d.platform.InputConstants;
import com.apex.menu.ui.Draw;
import com.apex.menu.ui.Sfx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.options.OptionsScreen;

/**
 * The settings screen, on the same window as the mods panel: the reference's shell with a
 * single column of full-width rows. Every row is a real setting out of Settings.defs, so
 * nothing is drawn that cannot be changed, and every change is written to the config and
 * saved before the screen closes.
 */
public class SettingsScreen extends ShellScreen {
   private static final String[] CATEGORIES = {
      "General", "Visuals", "HUD & Overlays", "Performance", "Keybinds", "Profiles", "Mods"
   };

   // which real settings each category shows, by the id they are stored under
   private static final String[][] ROWS = {
      { "menu.vanillaPause", "cosm.blur", "perf.anim" },
      { "cosm.accent", "cosm.radius", "cosm.opacity", "cosm.glow" },
      { "hud.background", "hud.coords", "hud.keystrokes", "keys.background", "keys.size", "keys.sprint", "hud.fps", "hud.fpsstyle", "hud.ping" },
      { "perf.fpscap", "perf.dist", "perf.particles", "perf.shadows", "perf.bob" },
      { "bind.open", "bind.update", "bind.vanilla" },
      { "prof.save", "prof.update" },
      {}
   };

   private String category = CATEGORIES[0];
   private final List<int[]> rowBoxes = new ArrayList<>();
   private int hoveredRow = -1;
   private int dragging = -1;
   /** Set while the player is choosing a key for this row; the next key press binds it. */
   private String pendingBind;

   public SettingsScreen() {
      super();
   }

   @Override
   protected String frameName() {
      return "apex-settings.png";
   }

   @Override
   protected void init() {
      String wanted = System.getProperty("apexmenu.category");
      if (wanted != null) {
         for (String name : CATEGORIES) {
            if (name.equalsIgnoreCase(wanted)) {
               this.category = name;
            }
         }
      }
      super.init();
   }

   @Override
   protected List<String> categories() {
      return List.of(CATEGORIES);
   }

   @Override
   protected String selectedCategory() {
      return this.category;
   }

   @Override
   protected void selectCategory(String category) {
      this.category = category;
      this.scroll = 0;
   }

   @Override
   protected String heading() {
      return NAME + " SETTINGS";
   }

   @Override
   protected String subtitle() {
      return "Configure your client visual & performance preferences";
   }

   @Override
   protected String searchPlaceholder() {
      return "Search settings...";
   }

   @Override
   protected String[] buttonLabels() {
      return new String[] { "BACK", "DONE / SAVE" };
   }

   @Override
   protected void onButton(int index) {
      if (index == 1) {
         ApexMenu.config.save();
         this.say("Saved.");
      }
      Minecraft.getInstance().setScreen(new ApexPauseScreen());
   }

   @Override
   protected void closePanel() {
      ApexMenu.config.save();
      Minecraft.getInstance().setScreen(new ApexPauseScreen());
   }

   private int index() {
      for (int i = 0; i < CATEGORIES.length; i++) {
         if (CATEGORIES[i].equals(this.category)) {
            return i;
         }
      }
      return 0;
   }

   private List<Settings.Def> defs() {
      ArrayList<Settings.Def> out = new ArrayList<>();
      int tab = this.index();
      for (String id : ROWS[tab]) {
         Settings.Def found = find(id);
         if (found != null) {
            out.add(found);
         }
      }
      return out;
   }

   private static Settings.Def find(String id) {
      for (int tab = 0; tab < Settings.TABS.length; tab++) {
         Settings.Def def = Settings.find(tab, id);
         if (def != null) {
            return def;
         }
      }
      return null;
   }

   private boolean isMods() {
      return "Mods".equals(this.category);
   }

   // ---------------------------------------------------------------- drawing
   @Override
   protected void body(GuiGraphics g, int x, int y, int w, int h, int mouseX, int mouseY) {
      this.rowBoxes.clear();
      this.hoveredRow = -1;

      if (this.isMods()) {
         this.modRows(g, x, y, w, h, mouseX, mouseY);
         return;
      }

      List<Settings.Def> list = this.defs();
      int rowH = u(44);
      int gap = u(8);
      g.enableScissor(x, y, x + w, y + h);
      for (int i = 0; i < list.size(); i++) {
         int ry = y + i * (rowH + gap) - this.scroll;
         if (ry + rowH < y || ry > y + h) {
            continue;
         }
         Settings.Def def = list.get(i);
         this.rowBoxes.add(new int[] { x, ry, w, rowH, i });
         boolean hot = mouseX >= x && mouseX <= x + w && mouseY >= ry && mouseY <= ry + rowH;
         if (hot) {
            this.hoveredRow = i;
         }
         this.row(g, def, x, ry, w, rowH, hot);
      }
      g.disableScissor();

      int contentH = list.size() * (rowH + gap) - gap;
      if (contentH > h) {
         int trackX = x + w - u(6);
         g.fill(trackX, y, trackX + u(3), y + h, 0x22FFFFFF);
         int thumbH = Math.max(u(24), h * h / contentH);
         int thumbY = y + (h - thumbH) * Math.max(0, this.scroll) / Math.max(1, contentH - h);
         Draw.roundedRect(g, trackX, thumbY, u(3), thumbH, u(2), 0x88FFFFFF);
      }
   }

   private void row(GuiGraphics g, Settings.Def def, int x, int y, int w, int h, boolean hot) {
      Draw.roundedRect(g, x, y, w, h, u(8), hot ? 0xF01B1F24 : 0xE0161A1E);
      Draw.roundedBorder(g, x, y, w, h, u(8), hot ? 0x33FFFFFF : 0x1AFFFFFF);
      this.text(g, def.label, x + u(16), y + (h - 9) / 2, 9, TEXT, false);

      int right = x + w - u(14);
      switch (def.kind) {
         case Settings.TOGGLE -> {
            boolean on = ApexMenu.config.bool(def.id, "true".equals(def.def));
            int sw = u(34);
            int sh = u(16);
            Draw.toggle(g, right - sw, y + (h - sh) / 2, sw, sh, on ? 1.0F : 0.0F, 0.0F);
         }
         case Settings.SLIDER -> {
            int value = ApexMenu.config.num(def.id, parseInt(def.def));
            String shown = value + this.suffix(def);
            int trackW = u(180);
            int trackX = right - trackW;
            int trackY = y + h / 2 - u(2);
            this.text(g, shown, trackX - u(10) - this.textWidth(shown, 9), y + (h - 9) / 2, 9, TEXT_DIM, false);
            Draw.roundedRect(g, trackX, trackY, trackW, u(4), u(2), 0x33FFFFFF);
            int span = Math.max(1, def.max - def.min);
            int filled = Math.round(trackW * (value - def.min) / (float) span);
            Draw.roundedRect(g, trackX, trackY, Math.max(u(4), filled), u(4), u(2), GREEN);
            int knobX = trackX + filled - u(5);
            Draw.roundedRect(g, knobX, trackY - u(3), u(10), u(10), u(5), 0xFFEAFBF0);
         }
         case Settings.DROPDOWN -> {
            String value = ApexMenu.config.str(def.id, def.def);
            int pillW = u(120);
            int pillH = u(24);
            int pillX = right - pillW;
            int pillY = y + (h - pillH) / 2;
            Draw.roundedRect(g, pillX, pillY, pillW, pillH, u(6), 0xF012161B);
            Draw.roundedBorder(g, pillX, pillY, pillW, pillH, u(6), 0x33FFFFFF);
            this.text(g, this.fit(value, pillW - u(26), 9), pillX + u(10), pillY + (pillH - 9) / 2, 9, TEXT, false);
            int cx = pillX + pillW - u(12);
            for (int i = 0; i < u(3); i++) {
               g.fill(cx - u(4) + i, pillY + pillH / 2 - u(2) + i, cx + u(4) - i, pillY + pillH / 2 - u(1) + i, TEXT_DIM);
            }
         }
         case Settings.KEY -> {
            // the key the game actually has, not a stored label: rebind it anywhere and this
            // row follows, and a mapping that could not be registered reads UNAVAILABLE
            boolean listening = def.id.equals(this.pendingBind);
            String bound = listening ? "PRESS A KEY" : Keybinds.label(def.id);
            int pillW = u(120);
            int pillH = u(24);
            int pillX = right - pillW;
            Draw.roundedRect(g, pillX, y + (h - pillH) / 2, pillW, pillH, u(6), listening ? 0x3348B07A : 0x22FFFFFF);
            if (listening) {
               Draw.roundedBorder(g, pillX, y + (h - pillH) / 2, pillW, pillH, u(6), 0x8848B07A);
            }
            this.textCentered(g, bound, pillX + pillW / 2, y + (h - 9) / 2, 9, TEXT, false);
         }
         default -> {
            int pillW = u(90);
            int pillH = u(24);
            int pillX = right - pillW;
            Draw.roundedRect(g, pillX, y + (h - pillH) / 2, pillW, pillH, u(6), 0x222F7D4F);
            Draw.roundedBorder(g, pillX, y + (h - pillH) / 2, pillW, pillH, u(6), 0x6657C98C);
            this.textCentered(g, "Open", pillX + pillW / 2, y + (h - 9) / 2, 9, 0xFFDFF7E7, false);
         }
      }
   }

   /** The mods category shows the instance's real jars, with the same switches as the panel. */
   private void modRows(GuiGraphics g, int x, int y, int w, int h, int mouseX, int mouseY) {
      List<ModEntry> mods = ModsFolder.scan();
      int rowH = u(44);
      int gap = u(8);
      g.enableScissor(x, y, x + w, y + h);
      if (mods.isEmpty()) {
         this.text(g, "No mods in this instance yet.", x, y + u(8), 9, TEXT_FAINT, false);
      }
      for (int i = 0; i < mods.size(); i++) {
         ModEntry entry = mods.get(i);
         int ry = y + i * (rowH + gap) - this.scroll;
         if (ry + rowH < y || ry > y + h) {
            continue;
         }
         this.rowBoxes.add(new int[] { x, ry, w, rowH, 1000 + i });
         Draw.roundedRect(g, x, ry, w, rowH, u(8), 0xE0161A1E);
         Draw.roundedBorder(g, x, ry, w, rowH, u(8), 0x1AFFFFFF);
         this.text(g, this.fit(entry.label(), w - u(220), 9), x + u(16), ry + u(10), 9, TEXT, false);
         this.text(g, entry.version == null ? "" : entry.version, x + u(16), ry + u(24), 9, TEXT_FAINT, false);
         int sw = u(34);
         int sh = u(16);
         Draw.toggle(g, x + w - u(14) - sw, ry + (rowH - sh) / 2, sw, sh, entry.enabled ? 1.0F : 0.0F, 0.0F);
      }
      g.disableScissor();
   }

   private String suffix(Settings.Def def) {
      return switch (def.id) {
         case "perf.fpscap" -> " FPS";
         case "perf.dist" -> " Chunks";
         case "keys.size" -> "%";
         case "cosm.radius" -> " px";
         case "cosm.opacity" -> "%";
         default -> "";
      };
   }

   private static int parseInt(String value) {
      try {
         return Integer.parseInt(value.trim());
      } catch (Exception e) {
         return 0;
      }
   }

   // ---------------------------------------------------------------- input
   @Override
   public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
      if (this.pendingBind != null) {
         String id = this.pendingBind;
         this.pendingBind = null;
         if (event.key() == 256) {                 // Esc keeps the key it had
            this.say("Kept " + Keybinds.label(id) + ".");
            return true;
         }
         if (Keybinds.bind(id, InputConstants.getKey(event))) {
            this.say("Bound to " + Keybinds.label(id) + ".");
         }
         return true;
      }
      return super.keyPressed(event);
   }

   @Override
   public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent click, boolean doubled) {
      // any click ends a key capture that was waiting, so a stray click cannot eat the next key
      this.pendingBind = null;
      if (click.button() == 0 && !this.isMods()) {
         for (int[] box : this.rowBoxes) {
            if (this.inside(click.x(), click.y(), box[0], box[1], box[2], box[3])) {
               this.change(this.defs().get(box[4]), click.x(), box);
               return true;
            }
         }
      } else if (click.button() == 0) {
         for (int[] box : this.rowBoxes) {
            if (this.inside(click.x(), click.y(), box[0], box[1], box[2], box[3])) {
               List<ModEntry> mods = ModsFolder.scan();
               int index = box[4] - 1000;
               if (index >= 0 && index < mods.size()) {
                  ModsFolder.toggle(mods.get(index));
                  Sfx.click();
                  this.say("Applies on the next launch.");
               }
               return true;
            }
         }
      }
      return super.mouseClicked(click, doubled);
   }

   private void change(Settings.Def def, double mouseX, int[] box) {
      Sfx.click();
      switch (def.kind) {
         case Settings.TOGGLE -> {
            boolean on = ApexMenu.config.bool(def.id, "true".equals(def.def));
            ApexMenu.config.set(def.id, Boolean.toString(!on));
            ApexMenu.config.save();
         }
         case Settings.SLIDER -> {
            int trackW = u(180);
            int trackX = box[0] + box[2] - u(14) - trackW;
            float t = (float) ((mouseX - trackX) / (double) trackW);
            t = Math.max(0.0F, Math.min(1.0F, t));
            int value = Math.round(def.min + t * (def.max - def.min));
            ApexMenu.config.set(def.id, Integer.toString(value));
            ApexMenu.config.save();
         }
         case Settings.DROPDOWN -> {
            String value = ApexMenu.config.str(def.id, def.def);
            int at = 0;
            for (int i = 0; i < def.opts.length; i++) {
               if (def.opts[i].equals(value)) {
                  at = i;
               }
            }
            ApexMenu.config.set(def.id, def.opts[(at + 1) % def.opts.length]);
            ApexMenu.config.save();
         }
         case Settings.KEY -> {
            if (Keybinds.isBound(def.id)) {
               this.pendingBind = def.id;
               this.say("Press the key you want for this row. Esc keeps the current one.");
            } else {
               this.say("This key needs Fabric API, which is missing from the instance.");
            }
         }
         default -> {
            if ("prof.save".equals(def.id)) {
               this.say("Settings saved as they are.");
               ApexMenu.config.save();
            } else if ("prof.update".equals(def.id)) {
               Minecraft.getInstance().setScreen(new UpdateScreen(this));
            } else if ("bind.vanilla".equals(def.id)) {
               Minecraft.getInstance().setScreen(new OptionsScreen(this, Minecraft.getInstance().options));
            }
         }
      }
   }

   @Override
   public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent click) {
      this.dragging = -1;
      return super.mouseReleased(click);
   }

   @Override
   public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent click, double dragX, double dragY) {
      return super.mouseDragged(click, dragX, dragY);
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double dx, double dy) {
      int rowH = u(44) + u(8);
      int count = this.isMods() ? ModsFolder.scan().size() : this.defs().size();
      int contentH = count * rowH;
      int viewH = this.panelH - u(91) - u(60) - u(58);
      int max = Math.max(0, contentH - viewH);
      this.scroll = Math.max(0, Math.min(max, this.scroll - (int) Math.round(dy * rowH)));
      return true;
   }
}
