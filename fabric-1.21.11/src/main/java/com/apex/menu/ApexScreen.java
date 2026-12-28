package com.apex.menu;

import com.apex.menu.hud.Overlays;
import com.apex.menu.ui.Draw;
import com.apex.menu.ui.Strings;
import com.apex.menu.ui.Ease;
import com.apex.menu.ui.Sfx;
import com.apex.menu.ui.Theme;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

public class ApexScreen extends Screen {
   private static final int TAB_MODS = 0;
   private static final int TAB_PROFILES = 6;
   // The harness starts the client with -Dapexmenu.verify=true. No player sets it, so
   // a player's log is unchanged - but the layout and tab lines the checks wait for
   // are no longer tied to the debug switch, which defaults off.
   private static final boolean VERIFY = Boolean.getBoolean("apexmenu.verify");
   private int tab;
   private long tabSwitchNanos = System.nanoTime();
   private long lastTickNanos;
   private long openNanos;
   private long lastNanos;
   private long caretNanos;
   private final Map<String, Float> anim = new HashMap<>();
   private final Map<String, Long> press = new HashMap<>();
   private final List<ApexScreen.Hit> hits = new ArrayList<>();
   private float scroll;
   private float scrollTarget;
   private String query = "";
   private boolean searchFocused;
   private List<ModEntry> mods = new ArrayList<>();
   private List<String> profiles = new ArrayList<>();
   private String awaitingKey;
   private String draggingSlider;
   private int px;
   private int py;
   private int pw;
   private int ph;
   private int contentY;
   private int contentH;
   private int sideX;
   private int sideY;
   private int sideW;
   private int sideH;
   private int panelX;
   private int panelY;
   private int panelW;
   private int panelH;
   private int rx;
   private int rw;
   private boolean compact;
   private boolean savedOk = true;
   private long savedNanos;
   private GuiGraphics gfx;
   private int gfxMouseX;
   private float uiScale = 1.0F;
   private int gfxMouseY;

   public ApexScreen() {
      super(Component.literal("APEX CLIENT"));
   }

   public ApexScreen(int var1) {
      this();
      this.tab = var1;
   }

   private ApexConfig cfg() {
      return ApexMenu.config;
   }

   private int rad() {
      return Math.max(0, Math.min(12, this.cfg().num("cosm.radius", 6)));
   }

   @Override
   protected void init() {
      if (VERIFY) {
         // one line a shipped build emits when this screen opens, whatever the config says
         System.out.println("[apex-screen] settings screen opened " + this.width + "x" + this.height);
      }
      this.openNanos = System.nanoTime();
      this.caretNanos = this.openNanos;
      this.lastNanos = 0L;
      this.mods = ModsFolder.scan();
      this.profiles = ApexProfiles.list();
      this.computeLayout();
   }

   private void computeLayout() {
      // The panel is laid out in the pixels it occupies, not in a design space that is
      // then scaled: text rasterised at 690/1280 of its size and scaled up again is a
      // smear no font survives. The panel takes the room the window has, up to the size
      // the layout was drawn for, and only a window too small for even the compact
      // layout falls back to scaling the whole thing.
      float var0s = 1.0F;
      int varW = Math.min(690, this.width - 24);
      int varH = Math.min(336, this.height - 16 - 44);
      if (varW >= 380 && varH >= 170) {
         this.uiScale = 1.0F;
         this.pw = varW;
         this.ph = varH;
      } else {
         var0s = Math.min(1.0F, Math.min((this.width - 24.0F) / 690.0F, (this.height - 16.0F - 44.0F) / 336.0F));
         this.uiScale = var0s;
         this.pw = 690;
         this.ph = 336;
      }
      this.px = (int)((this.width / var0s - this.pw) / 2.0F);
      this.py = (int)((this.height / var0s - this.ph) / 2.0F);
      this.compact = this.ph < 250 || this.pw < 420;
      this.contentY = this.py + (this.compact ? 60 : 66);
      this.contentH = this.ph - (this.contentY - this.py) - (this.compact ? 26 : 32);
      this.sideX = this.px + 10;
      this.sideY = this.contentY;
      // the sidebar sizes itself to its longest label, the way the HUD blocks do: a card
      // that clips its own text is a card that lies about what it says. The width is taken
      // across every tab, not just the open one, so switching tabs never shifts the panel.
      int varNeed = 0;
      for (int varT = 0; varT < Settings.TABS.length; varT++) {
         for (String varG : Settings.groups(varT)) {
            varNeed = Math.max(varNeed, Draw.width(this.font, varG));
         }
      }
      this.sideW = Math.max(this.compact ? 96 : 118, Math.min(varNeed + 26, 160));
      this.sideW = Math.min(this.sideW, Math.max(80, this.pw - 24 - 140));
      this.sideH = this.contentH;
      this.panelX = this.sideX + this.sideW + 8;
      this.panelY = this.contentY;
      this.panelW = this.pw - (this.panelX - this.px) - 10;
      this.panelH = this.contentH;
      this.rx = this.panelX + 7;
      this.rw = this.panelW - 14;
      if (ApexMenu.DEBUG || VERIFY) System.out.println("[APEX LAYOUT] screen=" + this.width + "x" + this.height
         + " uiScale=" + this.uiScale + " pw=" + this.pw + " ph=" + this.ph
         + " panelX=" + this.panelX + " panelW=" + this.panelW + " panelH=" + this.panelH
         + " rx=" + this.rx + " rw=" + this.rw + " compact=" + this.compact
         + " tab=" + this.tab + "(" + Settings.TABS[this.tab] + ")" + " defs=" + Settings.defs(this.tab).size() + " probeHud=" + Settings.defs(1).size()
         + " build=" + ApexMenu.BUILD + " cls=" + ApexScreen.class.getName() + " origin=" + String.valueOf(ApexScreen.class.getResource("/com/apex/menu/ApexScreen.class")));
   }

   @Override
   public void renderBackground(GuiGraphics var1, int mouseX, int mouseY, float partialTick) {
      if (this.cfg().bool("cosm.blur", true) && com.apex.menu.ui.Blur.once()) {
         super.renderBackground(var1, mouseX, mouseY, partialTick);
      }

   }

   private int framesDrawn;

   @Override
   public void render(GuiGraphics var1, int mouseX, int mouseY, float partialTick) {
      if (VERIFY && ++this.framesDrawn == 5) {
         ApexTitleScreen.writeFrameTo("apex-mods.png");
      }
      // the blur the config promises: this screen draws its own widgets, so it
      // never called super.render and the setting was never read
      this.renderBackground(var1, mouseX, mouseY, partialTick);
      var1.pose().pushMatrix();
      var1.pose().scale(this.uiScale, this.uiScale);
      long var2 = System.nanoTime();
      float var4 = this.lastNanos == 0L ? 0.016F : Math.min(0.05F, (float)(var2 - this.lastNanos) / 1.0E9F);
      this.lastNanos = var2;
      this.computeLayout();
      this.gfx = var1;
      this.gfxMouseX = (int)(mouseX / this.uiScale);
      this.gfxMouseY = (int)(mouseY / this.uiScale);
      boolean var5 = this.cfg().bool("perf.anim", true);
      float var6 = var5 ? Ease.outCubic(Math.min(1.0F, (float)(var2 - this.openNanos) / 2.0E8F)) : 1.0F;
      this.hits.clear();
      var1.pose().pushMatrix();
      float var7 = var5 ? 0.97F + 0.03F * var6 : 1.0F;
      float var8 = this.px + this.pw / 2.0F;
      float var9 = this.py + this.ph / 2.0F;
      var1.pose().translate(var8, var9);
      var1.pose().scale(var7, var7);
      var1.pose().translate(-var8, -var9);
      this.drawPanel(var1, var6);
      this.drawHeader(var1, var6);
      this.drawTabs(var1, var4);
      this.drawSidebar(var1, var4);
      this.drawPanelBody(var1, var6);
      float var10 = var5 ? (1.0F - Ease.outCubic(this.anim.getOrDefault("tab", 1.0F))) * 12.0F : 0.0F;
      var1.pose().pushMatrix();
      var1.pose().translate(var10, 0.0F);
      if (this.tab == 0) {
         this.drawMods(var1, var2, var4);
      } else if (this.tab == 6) {
         this.drawProfiles(var1, var4);
      } else {
         this.drawRows(var1, var4);
      }

      var1.pose().popMatrix();
      this.drawFooter(var1, var4);
      var1.pose().popMatrix();
      this.anim.put("tab", Ease.approach(this.anim.getOrDefault("tab", 0.0F), 1.0F, var4, 0.18F));
      this.scroll = Ease.lerp(this.scroll, this.scrollTarget, Math.min(1.0F, var4 * 18.0F));
      if (Math.abs(this.scroll - this.scrollTarget) < 0.2F) {
         this.scroll = this.scrollTarget;
      }
   
      var1.pose().popMatrix();
   }

   private void drawPanel(GuiGraphics var1, float var2) {
      float var3 = this.cfg().num("cosm.opacity", 88) / 88.0F;
      Draw.roundedRectGradient(
         var1, this.px, this.py, this.pw, this.ph, this.rad() + 3, Theme.withAlpha(0xFF12141A, Math.min(1.0F, 0.82F * var3) * var2), Theme.withAlpha(0xFF12141A, Math.min(1.0F, 0.70F * var3) * var2)
      );
      Draw.roundedBorder(var1, this.px, this.py, this.pw, this.ph, this.rad() + 3, Theme.withAlpha(-14339541, var2));
      Draw.roundedRect(var1, this.px + 1, this.py + 1, this.pw - 2, 1, 0, Theme.withAlpha(587202559, var2));
   }

   private void drawHeader(GuiGraphics var1, float var2) {
      int var3 = this.px + 16;
      float var20 = 0.78F + 0.22F * (float)Math.sin(System.currentTimeMillis() / 700.0);
      Draw.roundedRect(var1, var3 + 1, this.py + 8, 9, 9, 4, Theme.withAlpha(-11214726, 0.16F * var20 * var2));
      Draw.triangle(var1, var3 + 5, this.py + 11, 13, Theme.withAlpha(Theme.ACCENT, 0.72F + 0.28F * var20));
      Draw.text(var1, this.font, "APEX", var3 + 17, this.py + 14, -1379860);
      Draw.text(var1, this.font, "CLIENT SETTINGS", var3 + 19 + Draw.measureRaw(this.font, com.apex.menu.ui.Strings.tr("APEX") + " "), this.py + 14, -7891572);
      int var4 = this.px + this.pw - 14;
      // the version is a number the jar carries, not a word: looking it up could only
      // ever miss and name it in the log as if something were untranslated
      String var5 = "v" + ApexMenu.VERSION;
      Draw.textRaw(var1, this.font, var5, var4 - Draw.measureRaw(this.font, var5), this.py + 14, -10720670);
      int var6 = Draw.width(this.font, "UPDATE") + 12;
      int var7 = var4 - Draw.measureRaw(this.font, var5) - 10 - var6;
      int var8 = this.py + 10;
      boolean var9 = this.isHover(var7, var8, var6, 14);
      float var10 = Ease.approach(this.anim.getOrDefault("upd", 0.0F), var9 ? 1.0F : 0.0F, 0.016F, 0.15F);
      this.anim.put("upd", var10);
      Draw.roundedRect(var1, var7, var8 + (this.isPressed("upd") ? 1 : 0), var6, 14, 4, Theme.mix(571918234, 1427556250, Math.max(var10, 0.4F)));
      Draw.roundedBorder(var1, var7, var8, var6, 14, 4, Theme.withAlpha(Theme.ACCENT_DIM, 0.9F));
      Draw.text(var1, this.font, "UPDATE", var7 + 6, var8 + 3, Theme.ACCENT);
      this.hits.add(new ApexScreen.Hit(var7, var8, var6, 14, () -> {
         this.press("upd");
         this.click();
         Minecraft.getInstance().setScreen(new UpdateScreen(this));
      }));
      var1.fill(this.px + 10, this.py + 34, this.px + this.pw - 10, this.py + 35, Theme.withAlpha(-14339541, var2));
   }

   private void drawTabs(GuiGraphics var1, float var2) {
      int var3 = this.pw - 28;
      int var4 = 0;

      for (String var8 : Settings.TABS) {
         var4 += Draw.width(this.font, var8);
      }

      int var17 = Settings.TABS.length;
      int var18 = Math.max(6, Math.min(16, (var3 - var4) / Math.max(1, var17 - 1)));
      float var19 = 1.0F;
      int var20 = var4 + var18 * (var17 - 1);
      if (var20 > var3) {
         var19 = Math.max(0.72F, (float)var3 / var20);
         var18 = Math.max(4, (int)(var18 * var19));
         var20 = (int)(var4 * var19) + var18 * (var17 - 1);
      }

      int var9 = this.px + (this.pw - var20) / 2;
      int var10 = this.py + 41;

      for (int var11 = 0; var11 < var17; var11++) {
         String var12 = Settings.TABS[var11];
         int var13 = (int)(Draw.width(this.font, var12) * var19);
         boolean var14 = this.tab == var11;
         float var15 = Ease.approach(
            this.anim.getOrDefault("th" + var11, 0.0F), !var14 && !this.isHover(var9 - 3, var10 - 4, var13 + 6, 16) ? 0.0F : 1.0F, var2, 0.15F
         );
         this.anim.put("th" + var11, var15);
         var1.pose().pushMatrix();
         var1.pose().translate(var9, var10);
         var1.pose().scale(var19, var19);
         Draw.text(var1, this.font, var12, 0, 0, var14 ? -1379860 : Theme.mix(-10720670, -7891572, var15));
         var1.pose().popMatrix();
         if (var14) {
            Draw.roundedRect(var1, var9 - 1, var10 + 10, var13 + 2, 3, 2, Theme.withAlpha(1431625850, 0.55F));
            Draw.roundedRect(var1, var9, var10 + 11, var13, 2, 1, Theme.ACCENT);
         }

         int var16 = var11;
         if (ApexMenu.DEBUG || VERIFY) System.out.println("[apex-tab] " + var12 + " " + (var9 - 3) + "," + (var10 - 4) + " " + (var13 + 6) + "x16");
         this.hits.add(new ApexScreen.Hit(var9 - 3, var10 - 4, var13 + 6, 16, () -> {
            if (this.tab != var16) {
               this.tab = var16;
               this.tabSwitchNanos = System.nanoTime();
               Sfx.tab();
               this.anim.put("tab", 0.0F);
               this.scroll = 0.0F;
               this.scrollTarget = 0.0F;
               this.searchFocused = false;
               this.awaitingKey = null;
               this.press("tab" + var16);
               this.click();
            }
         }));
         var9 += var13 + var18;
      }

      var1.fill(this.px + 10, this.py + 58, this.px + this.pw - 10, this.py + 59, Theme.withAlpha(-14339541, 0.6F));
   }

   private void drawSidebar(GuiGraphics var1, float var2) {
      float var90 = Ease.clamp((float)(System.nanoTime() - this.tabSwitchNanos) / 1.5E8F, 0.0F, 1.0F);
      var1.pose().pushMatrix();
      var1.pose().translate((1.0F - var90 * var90 * (3.0F - 2.0F * var90)) * 12.0F, 0.0F);

      String[] var3 = Settings.groups(this.tab);
      int var4 = var3.length;
      int var5 = this.compact ? 4 : 5;
      int var6 = Math.min(this.compact ? 30 : 46, (this.sideH - var5 * (var4 - 1)) / var4);
      int var7 = this.sideY;

      for (int var8 = 0; var8 < var4; var8++) {
         String var9 = var3[var8];
         this.card(var1, this.sideX, var7, this.sideW, var6, var8, var9, this.sidebarValue(var9), var8 == 0, "sc" + var8, var2);
         var7 += var6 + var5;
      }
   
      var1.pose().popMatrix();
   }

   private String sidebarValue(String var1) {
      switch (var1) {
         case "Library":
            int var4 = 0;

            for (ModEntry var6 : this.mods) {
               if (var6.enabled) {
                  var4++;
               }
            }

            String var20 = Strings.activeLine(var4);
            return var20 != null ? var20 : var4 + " active";
         case "Keystrokes":
         case "Keystrokes (WASD)":
            return this.cfg().bool("hud.keystrokes", true) ? "ON" : "OFF";
         case "FPS Counter":
         case "FPS & Ping":
            // a number here has to be one the client just measured and is actually showing:
            // outside a world, or with the counter switched off, the card says nothing
            boolean varLive = Minecraft.getInstance().level != null && this.cfg().bool("hud.fps", true);
            if (!varLive) {
               // nothing measured, so nothing to count: the card says so in words
               String none = Strings.count(0, "", "", "", "");
               return none != null ? none : "FPS: --";
            }
            // a counted noun in Arabic takes no article: "3 الفريمات" read as "3 the frames"
            String counted = Strings.count(Overlays.fps(), "فريم واحد", "فريمين", "فريمات", "فريم");
            return counted != null ? counted : "FPS: " + Overlays.fps();
         case "General":
            return "HUD";
         case "Minimap & Radar":
         case "Armor Status":
         case "Crosshair":
         case "Crosshair Editor":
            return "soon";
         case "Rendering":
            return this.cfg().num("perf.dist", 8) + " chunks";
         case "Entities":
            return this.cfg().bool("perf.shadows", true) ? "shadows" : "flat";
         case "Overlay":
            return this.cfg().bool("keys.show", true) ? "ON" : "OFF";
         case "Layout":
            return this.cfg().str("keys.layout", "Default Layout");
         case "Theme":
            return this.cfg().str("cosm.accent", "Apex Green");
         case "Panel":
            return this.cfg().num("cosm.opacity", 88) + "%";
         case "Effects":
            return this.cfg().bool("cosm.glow", true) ? "glow" : "flat";
         case "Menu":
            return this.cfg().str("bind.open", "RIGHT SHIFT");
         case "Vanilla":
            return "controls";
         case "Profiles":
            String var20b = Strings.savedLine(this.profiles.size());
            return var20b != null ? var20b : this.profiles.size() + " saved";
         default:
            return "";
      }
   }

   private void card(
      GuiGraphics var1, int var2, int var3, int var4, int var5, int var6, String var7, String var8, boolean var9, String var10, float var11
   ) {
      boolean var12 = this.isHover(var2, var3, var4, var5);
      float var13 = Ease.approach(this.anim.getOrDefault(var10, 0.0F), var12 ? 1.0F : 0.0F, var11, 0.15F);
      this.anim.put(var10, var13);
      int var14 = var3 + (this.isPressed(var10) ? 1 : 0);
      Draw.roundedRect(var1, var2, var14, var4, var5, this.rad(), Theme.mix(1712331029, -1725747160, Math.max(var13, var9 ? 0.4F : 0.0F)));
      Draw.roundedBorder(var1, var2, var14, var4, var5, this.rad(), var9 ? Theme.withAlpha(Theme.ACCENT_DIM, 0.9F) : Theme.withAlpha(-14339541, 0.7F));
      if (var9) {
         Draw.roundedRect(var1, var2, var14 + 5, 2, var5 - 10, 1, Theme.ACCENT);
      }

      int var15 = var9 ? Theme.ACCENT : Theme.mix(-10720670, -7891572, var13);
      Draw.text(var1, this.font, Draw.truncate(this.font, var7, var4 - 14), var2 + 7, var14 + 6, var9 ? -1 : -3353906);
      if (!this.compact) {
         this.cardPreview(var1, var7, var8, var2, var14, var4, var5, var9);
      }

      if (var12) {
         Draw.roundedRect(var1, var2, var14, var4, var5, this.rad(), Theme.withAlpha(16777215, 0.04F * var13));
      }

      this.hits.add(new ApexScreen.Hit(var2, var3, var4, var5, () -> {
         this.press(var10);
         this.click();
      }));
   }

   private void cardPreview(GuiGraphics var1, String var2, String var3, int var4, int var5, int var6, int var7, boolean var8) {
      int var9 = var8 ? Theme.ACCENT : -8421505;
      int var10 = var5 + var7 - 6;
      int var11 = var4 + var6 / 2;
      String var12 = var2.toLowerCase();
      if (var12.startsWith("keystrokes")) {
         byte var13 = 7;
         int var14 = var10 - 18;
         this.keyCap(var1, var11 - var13 / 2, var14, var13, var9);
         this.keyCap(var1, var11 - var13 - 2, var14 + var13 + 2, var13, var9);
         this.keyCap(var1, var11 - var13 / 2, var14 + var13 + 2, var13, var9);
         this.keyCap(var1, var11 + var13 / 2 + 2, var14 + var13 + 2, var13, var9);
         Draw.roundedRect(var1, var11 - 16, var10 - 3, 32, 2, 1, var9);
      } else if (var12.startsWith("fps")) {
         Draw.textCentered(var1, this.font, var3, var11, var10 - 10, var9);
      } else if (var12.startsWith("minimap")) {
         Draw.roundedRect(var1, var11 - 11, var10 - 16, 22, 14, 2, 855638016);
         Draw.roundedBorder(var1, var11 - 11, var10 - 16, 22, 14, 2, var9);
         var1.fill(var11 - 2, var10 - 11, var11, var10 - 9, var9);
         var1.fill(var11 + 4, var10 - 6, var11 + 5, var10 - 5, var9);
      } else if (var12.startsWith("armor")) {
         for (int var18 = 0; var18 < 3; var18++) {
            int var19 = var11 - 17 + var18 * 12;
            var1.fill(var19, var10 - 12, var19 + 8, var10 - 10, var9);
            var1.fill(var19 + 1, var10 - 10, var19 + 7, var10 - 4, var9);
            var1.fill(var19 + 2, var10 - 4, var19 + 6, var10 - 2, var9);
         }
      } else if (var12.startsWith("crosshair")) {
         int var20 = var10 - 8;
         var1.fill(var11 - 1, var20 - 6, var11 + 1, var20 - 2, var9);
         var1.fill(var11 - 1, var20 + 2, var11 + 1, var20 + 6, var9);
         var1.fill(var11 - 6, var20 - 1, var11 - 2, var20 + 1, var9);
         var1.fill(var11 + 2, var20 - 1, var11 + 6, var20 + 1, var9);
      } else {
         Draw.textCentered(var1, this.font, var3, var11, var10 - 10, var9);
      }
   }

   private void keyCap(GuiGraphics var1, int var2, int var3, int var4, int var5) {
      Draw.roundedRect(var1, var2, var3, var4, var4, 2, 855638016);
      Draw.roundedBorder(var1, var2, var3, var4, var4, 2, Theme.withAlpha(var5, 0.8F));
   }

   private void icon(GuiGraphics var1, int var2, int var3, int var4, int var5) {
      switch (var2) {
         case 1:
            var1.fill(var3 + 2, var4, var3 + 10, var4 + 4, var5);
            var1.fill(var3, var4 + 6, var3 + 4, var4 + 10, var5);
            var1.fill(var3 + 6, var4 + 6, var3 + 12, var4 + 10, var5);
            break;
         case 2:
            var1.fill(var3, var4 + 6, var3 + 3, var4 + 10, var5);
            var1.fill(var3 + 4, var4 + 3, var3 + 7, var4 + 10, var5);
            var1.fill(var3 + 8, var4, var3 + 11, var4 + 10, var5);
            break;
         case 3:
            var1.fill(var3, var4, var3 + 12, var4 + 2, var5);
            var1.fill(var3, var4 + 5, var3 + 8, var4 + 7, var5);
            var1.fill(var3, var4 + 10, var3 + 10, var4 + 12, var5);
            break;
         case 4:
            var1.fill(var3 + 1, var4 + 1, var3 + 11, var4 + 11, var5);
            var1.fill(var3 + 3, var4 + 3, var3 + 9, var4 + 9, -16052467);
            break;
         case 5:
            var1.fill(var3, var4, var3 + 12, var4 + 2, var5);
            var1.fill(var3, var4 + 10, var3 + 12, var4 + 12, var5);
            var1.fill(var3, var4, var3 + 2, var4 + 12, var5);
            var1.fill(var3 + 10, var4, var3 + 12, var4 + 12, var5);
            break;
         case 6:
            var1.fill(var3 + 4, var4, var3 + 8, var4 + 3, var5);
            var1.fill(var3 + 2, var4 + 4, var3 + 10, var4 + 7, var5);
            var1.fill(var3 + 1, var4 + 8, var3 + 11, var4 + 12, var5);
            break;
         default:
            var1.fill(var3, var4, var3 + 12, var4 + 3, var5);
            var1.fill(var3, var4 + 5, var3 + 12, var4 + 8, var5);
            var1.fill(var3, var4 + 10, var3 + 8, var4 + 13, var5);
      }
   }

   private void drawPanelBody(GuiGraphics var1, float var2) {
      Draw.roundedRect(var1, this.panelX, this.panelY, this.panelW, this.panelH, this.rad(), Theme.withAlpha(0xFF101014, 0.46F * var2));
      Draw.roundedBorder(var1, this.panelX, this.panelY, this.panelW, this.panelH, this.rad(), Theme.withAlpha(-14339541, 0.8F));
   }

   private void drawRows(GuiGraphics var1, float var2) {
      float var90 = Ease.clamp((float)(System.nanoTime() - this.tabSwitchNanos) / 1.5E8F, 0.0F, 1.0F);
      var1.pose().pushMatrix();
      var1.pose().translate((1.0F - var90 * var90 * (3.0F - 2.0F * var90)) * 12.0F, 0.0F);

      List<Settings.Def> var3 = Settings.defs(this.tab);
      int var4 = this.compact ? 28 : 42;
      int var5 = this.compact ? 3 : 4;
      int var6 = var3.size() * (var4 + var5);
      int var7 = this.panelH - 12;
      float var8 = Math.max(0, var6 - var7);
      this.scrollTarget = Ease.clamp(this.scrollTarget, 0.0F, var8);
      int var9 = this.panelY + 6 - Math.round(this.scroll);
      var1.enableScissor((int)(this.rx), (int)((this.panelY + 6)), (int)((this.rx + this.rw)), (int)((this.panelY + 6 + var7)));
      try {

      for (Settings.Def var11 : var3) {
         if (var9 + var4 >= this.panelY && var9 <= this.panelY + this.panelH) {
            this.row(var1, var11, this.rx, var9, this.rw, var4, var2);
         }

         var9 += var4 + var5;
      }

      } finally {
         var1.disableScissor();
      }
      if (var8 > 0.5F) {
         int var12 = Math.max(14, (int)(var7 * ((float)var7 / var6)));
         int var13 = this.panelY + 6 + (int)((var7 - var12) * (this.scroll / var8));
         Draw.roundedRect(var1, this.panelX + this.panelW - 4, this.panelY + 6, 2, var7, 1, 855638016);
         Draw.roundedRect(var1, this.panelX + this.panelW - 4, var13, 2, var12, 1, Theme.withAlpha(Theme.ACCENT_DIM, 0.9F));
      }
   
      var1.pose().popMatrix();
   }

   private void row(GuiGraphics var1, Settings.Def var2, int var3, int var4, int var5, int var6, float var7) {
      boolean var8 = this.isHover(var3, var4, var5, var6);
      float var9 = Ease.approach(this.anim.getOrDefault("r" + var2.id, 0.0F), var8 ? 1.0F : 0.0F, var7, 0.15F);
      this.anim.put("r" + var2.id, var9);
      Draw.roundedRect(var1, var3, var4, var5, var6, this.rad(), Theme.mix(1292769042, -1977866208, var9));
      Draw.roundedBorder(var1, var3, var4, var5, var6, this.rad(), Theme.withAlpha(-14339541, 0.55F + 0.3F * var9));
      int var10 = var5 - 116;
      Draw.text(var1, this.font, Draw.truncate(this.font, var2.label, var10), var3 + 8, var4 + (this.compact ? 4 : 6), var2.soon ? -7891572 : -1379860);
      if (!this.compact) {
         String var11 = var2.soon ? var2.sub + " - soon" : var2.sub;
         Draw.text(var1, this.font, Draw.truncate(this.font, var11, var10), var3 + 8, var4 + 17, -10720670);
      }

      if (var2.kind == 0) {
         byte var17 = 36;
         byte var12 = 14;
         int var13 = var3 + var5 - var17 - 9;
         int var14 = var4 + (var6 - var12) / 2;
         boolean var15 = this.cfg().bool(var2.id, "true".equals(var2.def));
         if (var2.soon) {
            Draw.textRight(var1, this.font, "SOON", var3 + var5 - 9, var4 + (var6 - 8) / 2, -10720670);
            return;
         }

         float var16 = Ease.approach(this.anim.getOrDefault("t" + var2.id, var15 ? 1.0F : 0.0F), var15 ? 1.0F : 0.0F, var7, 0.12F);
         this.anim.put("t" + var2.id, var16);
         Draw.toggle(var1, var13, var14, var17, var12, var16, var9);
         Draw.textCentered(var1, this.font, var15 ? "ON" : "OFF", var13 + var17 / 2, var14 + 4, var15 ? -16052467 : -10720670);
         this.hits.add(new ApexScreen.Hit(var13 - 6, var4, var17 + 14, var6, () -> {
            this.cfg().set(var2.id, Boolean.toString(!var15));
            this.cfg().save();
            this.press("t" + var2.id);
            this.click();
            ApexMenu.applyRuntimeSettings();
            ApexMenu.applyPerfSettings(var2.id);
         }));
      } else if (var2.kind == 1) {
         String var18 = this.cfg().str(var2.id, var2.def);
         byte var22 = 92;
         byte var26 = 16;
         int var30 = var3 + var5 - var22 - 9;
         int var34 = var4 + (var6 - var26) / 2;
         Draw.roundedRect(var1, var30, var34, var22, var26, 4, Theme.mix(1712331029, -1725747160, var9));
         Draw.roundedBorder(var1, var30, var34, var22, var26, 4, Theme.withAlpha(Theme.ACCENT_DIM, 0.5F + 0.4F * var9));
         Draw.text(var1, this.font, Draw.truncate(this.font, var18, var22 - 18), var30 + 6, var34 + 4, -7891572);
         var1.fill(var30 + var22 - 11, var34 + 6, var30 + var22 - 5, var34 + 7, -10720670);
         var1.fill(var30 + var22 - 10, var34 + 7, var30 + var22 - 6, var34 + 8, -10720670);
         var1.fill(var30 + var22 - 9, var34 + 8, var30 + var22 - 7, var34 + 9, -10720670);
         this.hits.add(new ApexScreen.Hit(var30, var34, var22, var26, () -> {
            int var3x = 0;

            for (int var4x = 0; var4x < var2.opts.length; var4x++) {
               if (var2.opts[var4x].equals(var18)) {
                  var3x = var4x;
               }
            }

            this.cfg().set(var2.id, var2.opts[(var3x + 1) % var2.opts.length]);
            this.cfg().save();
            this.press("r" + var2.id);
            this.click();
            ApexMenu.applyRuntimeSettings();
            ApexMenu.applyPerfSettings(var2.id);
         }));
      } else if (var2.kind == 2) {
         byte var19 = 96;
         int var23 = var3 + var5 - var19 - 10;
         int var27 = var4 + var6 / 2;
         int var31 = this.cfg().num(var2.id, Integer.parseInt(var2.def));
         float var35 = (float)(var31 - var2.min) / Math.max(1, var2.max - var2.min);
         Draw.roundedRect(var1, var23, var27 - 1, var19, 3, 1, 1157627903);
         Draw.roundedRect(var1, var23, var27 - 1, Math.max(2, Math.round(var19 * var35)), 3, 1, Theme.ACCENT);
         Draw.roundedRect(var1, var23 + Math.round(var19 * var35) - 3, var27 - 4, 7, 7, 3, -1);
         boolean var37 = var2.id.equals("cosm.opacity") || var2.id.equals("keys.size");
         Draw.textRight(var1, this.font, var31 + (var37 ? "%" : ""), var23 - 6, var4 + (var6 - 8) / 2, -7891572);
         this.hits.add(new ApexScreen.Hit(var23 - 6, var4, var19 + 14, var6, () -> {
            this.draggingSlider = var2.id;
            this.setSlider(var2, var23, var19);
         }));
         if (var2.id.equals(this.draggingSlider)) {
            this.setSlider(var2, var23, var19);
         }
      } else if (var2.kind == 4) {
         String var20 = this.cfg().str(var2.id, var2.def);
         byte var24 = 92;
         byte var28 = 16;
         int var32 = var3 + var5 - var24 - 9;
         int var36 = var4 + (var6 - var28) / 2;
         boolean var38 = var2.id.equals(this.awaitingKey);
         Draw.roundedRect(var1, var32, var36, var24, var28, 4, Theme.mix(1712331029, -1725747160, var9));
         Draw.roundedBorder(var1, var32, var36, var24, var28, 4, var38 ? Theme.ACCENT : Theme.withAlpha(-14339541, 0.8F));
         Draw.text(var1, this.font, Draw.truncate(this.font, var38 ? "PRESS A KEY" : var20, var24 - 10), var32 + 5, var36 + 4, var38 ? Theme.ACCENT : -7891572);
         this.hits.add(new ApexScreen.Hit(var32, var36, var24, var28, () -> {
            this.awaitingKey = var38 ? null : var2.id;
            this.click();
         }));
      } else {
         byte var21 = 92;
         byte var25 = 16;
         int var29 = var3 + var5 - var21 - 9;
         int var33 = var4 + (var6 - var25) / 2;
         Draw.roundedRect(var1, var29, var33, var21, var25, 4, Theme.mix(571918234, 1427556250, Math.max(var9, 0.5F)));
         Draw.roundedBorder(var1, var29, var33, var21, var25, 4, Theme.withAlpha(Theme.ACCENT_DIM, 0.9F));
         Draw.textCentered(var1, this.font, "OPEN", var29 + var21 / 2, var33 + 4, Theme.ACCENT);
         this.hits.add(new ApexScreen.Hit(var29, var33, var21, var25, () -> {
            this.press("r" + var2.id);
            this.click();
            this.runAction(var2);
         }));
      }
   }

   private void setSlider(Settings.Def var1, int var2, int var3) {
      float var4 = Ease.clamp((float)(this.gfxMouseX - var2) / var3, 0.0F, 1.0F);
      int var5 = Math.round(var1.min + var4 * (var1.max - var1.min));
      this.cfg().set(var1.id, Integer.toString(var5));
      ApexMenu.applyRuntimeSettings();
      ApexMenu.applyPerfSettings(var1.id);
   }

   private void runAction(Settings.Def var1) {
      if (var1.id.equals("hud.editor")) {
         Minecraft.getInstance().setScreen(new com.apex.menu.hud.HudEditor(this));
      } else if (var1.id.equals("bind.vanilla")) {
         Minecraft var2 = Minecraft.getInstance();
         var2.setScreen(new OptionsScreen(this, var2.options));
      } else if (var1.id.equals("prof.update")) {
         Minecraft.getInstance().setScreen(new UpdateScreen(this));
      } else if (var1.id.equals("prof.save")) {
         ApexProfiles.save("profile-" + (this.profiles.size() + 1));
         this.profiles = ApexProfiles.list();
         this.scrollTarget = 0.0F;
      }
   }

   private List<ModEntry> filtered() {
      ArrayList var1 = new ArrayList();
      String var2 = this.query.toLowerCase();

      for (ModEntry var4 : this.mods) {
         if (var2.isEmpty() || var4.fileName.toLowerCase().contains(var2) || var4.label().toLowerCase().contains(var2)) {
            var1.add(var4);
         }
      }

      return var1;
   }

   private void drawMods(GuiGraphics var1, long var2, float var4) {
      int var5 = this.rx;
      int var6 = this.panelY + 7;
      int var7 = this.rw;
      float var8 = Ease.approach(this.anim.getOrDefault("searchh", 0.0F), !this.isHover(var5, var6, var7, 18) && !this.searchFocused ? 0.0F : 1.0F, var4, 0.15F);
      this.anim.put("searchh", var8);
      Draw.roundedRect(var1, var5, var6, var7, 18, this.rad(), Theme.mix(1292769042, -1977866208, var8));
      Draw.roundedBorder(
         var1, var5, var6, var7, 18, this.rad(), this.searchFocused ? Theme.withAlpha(Theme.ACCENT_DIM, 0.9F) : Theme.withAlpha(-14339541, 0.8F)
      );
      String var9 = this.query.isEmpty() ? "Search mods..." : this.query;
      Draw.text(var1, this.font, Draw.truncate(this.font, var9, var7 - 16), var5 + 7, var6 + 5, this.query.isEmpty() ? -10720670 : -1379860);
      if (this.searchFocused && (var2 - this.caretNanos) / 500000000L % 2L == 0L) {
         int var10 = this.query.isEmpty() ? 0 : Draw.width(this.font, this.query);
         var1.fill(var5 + 7 + var10, var6 + 4, var5 + 8 + var10, var6 + 14, Theme.ACCENT);
      }

      this.hits.add(new ApexScreen.Hit(var5, var6, var7, 18, () -> {
         this.searchFocused = true;
         this.caretNanos = System.nanoTime();
         this.click();
      }));
      List<ModEntry> var21 = this.filtered();
      int var11 = 0;

      for (ModEntry var13 : this.mods) {
         if (!var13.enabled) {
            var11++;
         }
      }

      String var21line = Strings.modsLine(var21.size(), var11);
      if (var21line == null) {
         var21line = var21.size() + (var21.size() == 1 ? " mod  -  " : " mods  -  ") + var11 + " disabled";
      }
      Draw.text(var1, this.font, var21line, var5 + 1, var6 + 23, -10720670);
      int var22 = var6 + 34;
      int var23 = this.panelY + this.panelH - var22 - 26;
      byte var14 = 24;
      byte var15 = 2;
      int var16 = var21.size() * (var14 + var15);
      float var17 = Math.max(0, var16 - var23);
      this.scrollTarget = Ease.clamp(this.scrollTarget, 0.0F, var17);
      var1.enableScissor((int)(var5), (int)(var22), (int)((var5 + var7)), (int)((var22 + var23)));
      try {
      int var18 = var22 - Math.round(this.scroll);

      for (ModEntry var20 : var21) {
         if (var18 + var14 >= var22 && var18 <= var22 + var23) {
            this.modRow(var1, var20, var5, var18, var7, var14, var4);
         }

         var18 += var14 + var15;
      }

      } finally {
         var1.disableScissor();
      }
      if (var17 > 0.5F) {
         int var24 = Math.max(14, (int)(var23 * ((float)var23 / var16)));
         int var26 = var22 + (int)((var23 - var24) * (this.scroll / var17));
         Draw.roundedRect(var1, var5 + var7 - 3, var22, 3, var23, 1, 855638016);
         Draw.roundedRect(var1, var5 + var7 - 3, var26, 3, var24, 1, Theme.withAlpha(Theme.ACCENT_DIM, 0.9F));
      }

      int var25 = this.panelY + this.panelH - 21;
      int var26b = (var7 - 6) / 2;
      this.button(var1, "Download mods", var5, var25, var26b, 17, false, "downloadmods", () -> Minecraft.getInstance().setScreen(new ApexDownloadScreen(this)));
      this.button(var1, "Open mods folder", var5 + var26b + 6, var25, var26b, 17, false, "openfolder", () -> ModsFolder.openFolder());
   }

   private void modRow(GuiGraphics var1, ModEntry var2, int var3, int var4, int var5, int var6, float var7) {
      boolean var8 = this.isHover(var3, var4, var5, var6);
      float var9 = Ease.approach(this.anim.getOrDefault("m" + var2.fileName, 0.0F), var8 ? 1.0F : 0.0F, var7, 0.15F);
      this.anim.put("m" + var2.fileName, var9);
      Draw.roundedRect(var1, var3, var4, var5, var6, this.rad(), Theme.mix(1292769042, -1977866208, var9));
      Draw.roundedBorder(var1, var3, var4, var5, var6, this.rad(), Theme.withAlpha(-14339541, 0.5F + 0.3F * var9));
      // two lines in a row 24 high: the name at +4 and the version at +14 put the version
      // line's last two pixels under the row's bottom edge, which read as cut digits
      Draw.textRaw(var1, this.font, Draw.truncate(this.font, var2.label(), var5 - 70), var3 + 8, var4 + 3, var2.enabled ? -1379860 : -7891572);
      String var10 = var2.version != null && !var2.version.isBlank() ? var2.version : "unknown";
      // the mod's own version is a name and a number the jar carries, not a word of ours
      Draw.textRaw(var1, this.font, Draw.truncate(this.font, var10, var5 - 70), var3 + 8, var4 + 13, -10720670);
      byte var11 = 24;
      byte var12 = 12;
      int var13 = var3 + var5 - var11 - 9;
      int var14 = var4 + (var6 - var12) / 2;
      float var15 = Ease.approach(this.anim.getOrDefault("mt" + var2.fileName, var2.enabled ? 1.0F : 0.0F), var2.enabled ? 1.0F : 0.0F, var7, 0.12F);
      this.anim.put("mt" + var2.fileName, var15);
      Draw.toggle(var1, var13, var14, var11, var12, var15, var9);
      this.hits.add(new ApexScreen.Hit(var13 - 6, var4, var11 + 14, var6, () -> {
         ModsFolder.toggle(var2);
         this.mods = ModsFolder.scan();
         this.press("mt" + var2.fileName);
         this.click();
      }));
   }

   private void drawProfiles(GuiGraphics var1, float var2) {
      int var3 = this.panelY + 7;
      byte var4 = 26;
      int var5 = this.rx;
      int var6 = this.rw;

      for (Settings.Def var8 : Settings.defs(this.tab)) {
         this.row(var1, var8, var5, var3, var6, this.compact ? 24 : 26, var2);
         var3 += (this.compact ? 24 : 26) + 4;
      }

      var3 += 4;
      Draw.text(var1, this.font, "Saved profiles", var5 + 1, var3, -10720670);
      var3 += 12;
      if (this.profiles.isEmpty()) {
         Draw.text(var1, this.font, "No profiles yet", var5 + 1, var3 + 4, -7891572);
      }

      for (String var15 : this.profiles) {
         if (var3 + var4 > this.panelY + this.panelH - 30) {
            break;
         }

         boolean var9 = this.isHover(var5, var3, var6, var4);
         float var10 = Ease.approach(this.anim.getOrDefault("p" + var15, 0.0F), var9 ? 1.0F : 0.0F, var2, 0.15F);
         this.anim.put("p" + var15, var10);
         Draw.roundedRect(var1, var5, var3, var6, var4, this.rad(), Theme.mix(1292769042, -1977866208, var10));
         Draw.roundedBorder(var1, var5, var3, var6, var4, this.rad(), Theme.withAlpha(-14339541, 0.6F));
         Draw.text(var1, this.font, Draw.truncate(this.font, var15, var6 - 90), var5 + 8, var3 + 9, -1379860);
         Draw.textRight(var1, this.font, "LOAD", var5 + var6 - 10, var3 + 9, Theme.ACCENT);
         this.hits.add(new ApexScreen.Hit(var5, var3, var6, var4, () -> {
            ApexProfiles.load(var15);
            this.press("p" + var15);
            this.click();
         }));
         var3 += var4 + 4;
      }

      int var14 = this.panelY + this.panelH - 21;
      this.button(var1, "Save current settings", var5, var14, var6, 17, true, "psave", () -> {
         ApexProfiles.save("profile-" + (this.profiles.size() + 1));
         this.profiles = ApexProfiles.list();
      });
   }

   private void drawFooter(GuiGraphics var1, float var2) {
      int var3 = this.py + this.ph - (this.compact ? 24 : 30);
      int var4 = this.compact ? 16 : 18;
      // the footer buttons are sized to the words they carry, so an Arabic label wider
      // than its English one grows its button instead of running into the next one.
      int varPad = this.compact ? 7 : 10;
      int varPill = 30;
      int varGap = 6;
      int varResetW = Draw.width(this.font, "Reset to Default") + varPad * 2;
      // Draw.width reports less than the shaped Arabic line actually draws, so the save
      // button takes the larger of the measured width and a floor wide enough for the
      // label plus its pill. The label itself is truncated to what is left.
      int varSaveW = Math.max(Draw.width(this.font, "SAVE & APPLY") + varPad * 2 + varPill + 8, this.compact ? 104 : 118);
      int varBackW = Draw.width(this.font, "BACK TO MENU") + varPad * 2;
      int varRight = this.px + this.pw - 12;
      int varBackX = varRight - varBackW;
      int varSaveX = varBackX - varGap - varSaveW;
      int varResetX = this.px + 12;
      int varResetMax = varSaveX - varGap - varResetX;
      if (ApexMenu.DEBUG || VERIFY) System.out.println("[APEX FOOTER] saveW=" + varSaveW + " labelW=" + Draw.width(this.font, "SAVE & APPLY") + " resetW=" + varResetW + " backW=" + varBackW + " sideW=" + this.sideW);
      if (varResetW > varResetMax) {
         varResetW = Math.max(56, varResetMax);
      }
      this.button(var1, "Reset to Default", varResetX, var3, varResetW, var4, false, "reset", () -> {
         ApexMenu.config.values.clear();
         ApexMenu.config.save();
         ApexMenu.applyRuntimeSettings();
         ApexMenu.applyPerfSettings();
      });
      this.button(var1, "BACK TO MENU", varBackX, var3, varBackW, var4, false, "back", () -> Minecraft.getInstance().disconnect(new net.minecraft.client.gui.screens.TitleScreen(), false));
      int var6 = varSaveX;
      this.button(var1, "SAVE & APPLY", var6, var3, varSaveW, var4, true, "save", () -> {
         boolean varOk = ApexMenu.config.save();
         ApexMenu.applyRuntimeSettings();
         ApexMenu.applyPerfSettings();
         this.press("save");
         this.savedOk = varOk;
         this.savedNanos = System.nanoTime();
         System.out.println("[APEX SAVE] save wrote the file=" + varOk);
      });
      if (this.savedNanos > 0L && (System.nanoTime() - this.savedNanos) < 2000000000L) {
         // the screen used to say "Saved and applied" whether or not the file was
         // written: a settings change that failed looked saved and was gone after
         // a restart
         Draw.textCentered(var1, this.font, this.savedOk ? "Saved and applied" : "Could not save the settings file - the log has the reason",
            this.px + this.pw / 2, var3 - 11, this.savedOk ? -14814780 : -65536);
      }
   }

   private void button(GuiGraphics var1, String var2, int var3, int var4, int var5, int var6, boolean var7, String var8, Runnable var9) {
      this.buttonInset(var1, var2, var3, var4, var5, var6, var7, var8, 0, var9);
   }

   /** A button whose label is centred in the space left of {@code var10} pixels: the save
    *  button carries its ON pill there, and a centred label used to run underneath it. */
   private void buttonInset(GuiGraphics var1, String var2, int var3, int var4, int var5, int var6, boolean var7, String var8, int varInset, Runnable var9) {
      boolean var10 = this.isHover(var3, var4, var5, var6);
      float var11 = Ease.approach(this.anim.getOrDefault("b" + var8, 0.0F), var10 ? 1.0F : 0.0F, 0.016F, 0.15F);
      this.anim.put("b" + var8, var11);
      int var12 = var4 + (this.isPressed(var8) ? 1 : 0);
      if (var7) {
         Draw.roundedRectGradient(var1, var3, var12, var5, var6, 4, Theme.mix(-15304369, -14698377, var11), Theme.mix(-15836101, -15300774, var11));
         Draw.roundedBorder(var1, var3, var12, var5, var6, 4, Theme.withAlpha(Theme.ACCENT, 0.9F));
      } else {
         Draw.roundedRect(var1, var3, var12, var5, var6, 4, Theme.mix(1712331029, -1725747160, var11));
         Draw.roundedBorder(var1, var3, var12, var5, var6, 4, Theme.withAlpha(-14339541, 0.9F));
      }

      int varTextW = var5 - 8 - varInset;
      // the label is looked up first and cut second. Cutting the English and then looking
      // it up meant a cut string was never in the table, so an Arabic screen showed
      // "BACK TO M..." - and the Arabic may be narrower than the English it replaced.
      String label = com.apex.menu.ui.Strings.tr(var2);
      String cut = Draw.truncate(this.font, label, varTextW);
      if (varInset > 0) {
         // anchored to the left edge of the space it owns, so a label can never reach the
         // pill on the right however wide the shaped Arabic turns out to be
         Draw.textRaw(var1, this.font, cut, var3 + 6, var12 + (var6 - 8) / 2, var7 ? -1379860 : -7891572);
      } else {
         Draw.textCenteredRaw(var1, this.font, cut, var3 + var5 / 2, var12 + (var6 - 8) / 2, var7 ? -1379860 : -7891572);
      }
      this.hits.add(new ApexScreen.Hit(var3, var4, var5, var6, () -> {
         this.press(var8);
         this.click();
         var9.run();
      }));
   }

   private boolean isHover(int var1, int var2, int var3, int var4) {
      if (this.gfx == null) {
         return false;
      } else {
         int var5 = this.gfxMouseX;
         int var6 = this.gfxMouseY;
         return var5 >= var1 && var5 < var1 + var3 && var6 >= var2 && var6 < var2 + var4;
      }
   }

   private void press(String var1) {
      this.press.put(var1, System.nanoTime());
      long var2 = System.nanoTime();
      if (var2 - this.lastTickNanos > 120000000L) {
         this.lastTickNanos = var2;
         Sfx.tick();
      }
   }

   private boolean isPressed(String var1) {
      Long var2 = this.press.get(var1);
      return var2 != null && System.nanoTime() - var2 < 110000000L;
   }

   private void click() {
      Sfx.click();
   }

   private static String keyName(int var0) {
      try {
         Method var1 = Class.forName("org.lwjgl.glfw.GLFW").getMethod("glfwGetKeyName", int.class, int.class);
         Object var2 = var1.invoke(null, var0, 0);
         if (var2 != null) {
            return var2.toString().toUpperCase();
         }
      } catch (Throwable var4) {
      }

      String[] var5 = new String[]{
         "ESCAPE", "ENTER", "TAB", "BACKSPACE", "SPACE", "LEFT SHIFT", "RIGHT SHIFT", "LEFT CONTROL", "RIGHT CONTROL", "LEFT ALT", "RIGHT ALT"
      };
      int[] var6 = new int[]{256, 257, 258, 259, 32, 340, 344, 341, 345, 342, 346};

      for (int var3 = 0; var3 < var6.length; var3++) {
         if (var6[var3] == var0) {
            return var5[var3];
         }
      }

      return "KEY " + var0;
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent apexClick, boolean apexDoubled) {
      double mouseX = apexClick.x();
      double mouseY = apexClick.y();
      System.out.println("[apex-screen-click] x=" + mouseX + " y=" + mouseY + " uiScale=" + this.uiScale + " virtual=" + (mouseX / this.uiScale) + "," + (mouseY / this.uiScale) + " hits=" + this.hits.size() + " button=" + apexClick.button());
      int button = apexClick.button();
      if (button == 0 || button == 1) { // this version's MouseButtonEvent has no isLeftMouse();
         // the numbering is not proven here, so the old gate stays
         double var3 = mouseX / this.uiScale;
         double var5 = mouseY / this.uiScale;
         boolean var7 = this.searchFocused;
         this.searchFocused = false;

         for (int var8 = this.hits.size() - 1; var8 >= 0; var8--) {
            ApexScreen.Hit var9 = this.hits.get(var8);
            if (var3 >= var9.x && var3 < var9.x + var9.w && var5 >= var9.y && var5 < var9.y + var9.h) {
               System.out.println("[apex-hit] idx=" + var8 + " rect=" + var9.x + "," + var9.y + " " + var9.w + "x" + var9.h);
               var9.action.run();
               return true;
            }
         }

         if (var7) {
            return true;
         }
      }

      return super.mouseClicked(apexClick, apexDoubled);
   }

   @Override
   public boolean mouseReleased(MouseButtonEvent apexClick) {
      double mouseX = apexClick.x();
      double mouseY = apexClick.y();
      int button = apexClick.button();
      this.draggingSlider = null;
      return super.mouseReleased(apexClick);
   }

   @Override
   public boolean mouseDragged(MouseButtonEvent apexClick, double dx, double dy) {
      double mouseX = apexClick.x();
      double mouseY = apexClick.y();
      int button = apexClick.button();
      return this.draggingSlider != null ? true : super.mouseDragged(apexClick, dx, dy);
   }

   @Override
   public boolean mouseScrolled(double var1, double var3, double var5, double var7) {
      this.scrollTarget = Ease.clamp(this.scrollTarget - (float)var7 * 22.0F, 0.0F, 100000.0F);
      return true;
   }

   @Override
   public boolean charTyped(CharacterEvent apexChar) {
      char codePoint = (char)apexChar.codepoint();
      int modifiers = 0;
      if (this.searchFocused) {
         char var2 = codePoint;
         if (var2 >= ' ' && var2 != 127 && this.query.length() < 40) {
            this.query = this.query + var2;
            this.caretNanos = System.nanoTime();
            this.scrollTarget = 0.0F;
         }

         return true;
      } else {
         return super.charTyped(apexChar);
      }
   }

   @Override
   public boolean keyPressed(KeyEvent apexKey) {
      int keyCode = apexKey.key();
      int scanCode = 0;
      int modifiers = apexKey.modifiers();
      if (this.awaitingKey != null) {
         if (keyCode == 256) {
            this.awaitingKey = null;
            return true;
         } else {
            Settings.Def var2 = Settings.find(this.tab, this.awaitingKey);
            if (var2 != null) {
               String var3 = keyName(keyCode);
               this.cfg().set(var2.id, var3 == null ? "KEY " + keyCode : var3.toUpperCase());
               this.cfg().save();
            }

            this.awaitingKey = null;
            return true;
         }
      } else {
         if (this.searchFocused) {
            if (keyCode == 259) {
               if (!this.query.isEmpty()) {
                  this.query = this.query.substring(0, this.query.length() - 1);
               }

               this.caretNanos = System.nanoTime();
               return true;
            }

            if (keyCode == 257 || keyCode == 335) {
               this.searchFocused = false;
               return true;
            }
         }

         if (keyCode == 256) {
            this.onClose();
            return true;
         } else {
            return super.keyPressed(apexKey);
         }
      }
   }

   @Override
   public void onClose() {
      ApexMenu.config.save();
      Minecraft.getInstance().setScreen(new ApexPauseScreen());
   }

   @Override
   public boolean isPauseScreen() {
      return true;
   }

   private static final class Hit {
      final int x;
      final int y;
      final int w;
      final int h;
      final Runnable action;

      Hit(int var1, int var2, int var3, int var4, Runnable var5) {
         this.x = var1;
         this.y = var2;
         this.w = var3;
         this.h = var4;
         this.action = var5;
      }
   }
}
