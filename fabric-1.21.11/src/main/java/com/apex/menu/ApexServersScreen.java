package com.apex.menu;

import com.apex.menu.ui.Draw;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;

/**
 * APEX SERVERS & REALMS: the servers this client already knows, opened from the
 * title screen so a player does not have to go through the vanilla multiplayer
 * screen to reach them. It reads the same servers.dat the vanilla list writes,
 * so nothing here is a second copy of the truth.
 */
public class ApexServersScreen extends Screen {

   private boolean stamped;
   private final Screen parent;
   private final List<ServerData> servers = new ArrayList<ServerData>();
   private final List<int[]> boxes = new ArrayList<int[]>();
   private String note = "";
   private int hovered = -1;

   public ApexServersScreen(Screen parent) {
      super(Component.literal("APEX SERVERS & REALMS"));
      this.parent = parent;
   }

   @Override
   protected void init() {
      this.servers.clear();
      this.boxes.clear();
      try {
         ServerList list = new ServerList(Minecraft.getInstance());
         list.load();
         for (int i = 0; i < list.size(); i++) this.servers.add(list.get(i));
      } catch (Throwable t) {
         this.note = "The server list could not be read: " + t.getMessage();
      }
      int w = Math.round(this.width * 0.52F);
      int x = (this.width - w) / 2;
      int y = Math.round(this.height * 0.30F);
      int rowH = Math.round(this.height * 0.058F);
      int gap = Math.round(this.height * 0.010F);
      for (int i = 0; i < this.servers.size() && i < 8; i++) {
         this.boxes.add(new int[] { x, y + i * (rowH + gap), w, rowH });
      }
      this.boxes.add(new int[] { x, y + Math.max(1, Math.min(8, this.servers.size())) * (rowH + gap) + gap, w, rowH });
      if (Boolean.getBoolean("apexmenu.verify")) {
         System.out.println("[apex-screen] servers screen opened " + this.width + "x" + this.height + " servers=" + this.servers.size());
      }
   }

   @Override
   public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
      if (!this.stamped) {
         this.stamped = true;
         // the capture harness reads this to tie a frame to the jar it came from
         System.out.println("[APEX LAYOUT] screen=servers build=" + com.apex.menu.ApexMenu.BUILD);
      }
      g.fill(0, 0, this.width, this.height, 0xE0101014);
      Draw.textCentered(g, this.font, "APEX SERVERS & REALMS", this.width / 2, Math.round(this.height * 0.16F), 0xFFE8E8EE);
      if (this.servers.isEmpty()) {
         Draw.textCentered(g, this.font, this.note.isEmpty() ? "No servers saved yet - add one in MULTIPLAYER and it appears here." : this.note,
            this.width / 2, Math.round(this.height * 0.24F), 0xFF9A9AA5);
      }
      this.hovered = -1;
      for (int i = 0; i < this.boxes.size(); i++) {
         int[] b = this.boxes.get(i);
         boolean inside = mouseX >= b[0] && mouseX <= b[0] + b[2] && mouseY >= b[1] && mouseY <= b[1] + b[3];
         if (inside) this.hovered = i;
         Draw.roundedRect(g, b[0], b[1], b[2], b[3], 5, inside ? 0xFF33343C : 0xFF292A2F);
         Draw.roundedBorder(g, b[0], b[1], b[2], b[3], 5, i == this.boxes.size() - 1 ? 0xFF52966F : 0xFF44444E);
         String label = i < this.servers.size() ? this.servers.get(i).name + "   " + this.servers.get(i).ip : "BACK";
         Draw.textCentered(g, this.font, label, b[0] + b[2] / 2, b[1] + (b[3] - this.font.lineHeight) / 2, 0xFFE8E8EE);
      }
      super.render(g, mouseX, mouseY, partial);
   }

   @Override
   public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubled) {
      double mx = event.x();
      double my = event.y();
      if (event.button() == 0) {
         for (int i = 0; i < this.boxes.size(); i++) {
            int[] b = this.boxes.get(i);
            if (mx >= b[0] && mx <= b[0] + b[2] && my >= b[1] && my <= b[1] + b[3]) {
               Minecraft mc = Minecraft.getInstance();
               if (i >= this.servers.size()) {
                  mc.setScreen(this.parent);
               } else {
                  ServerData data = this.servers.get(i);
                  ConnectScreen.startConnecting(this, mc, ServerAddress.parseString(data.ip), data, false, null);
               }
               return true;
            }
         }
      }
      return super.mouseClicked(event, doubled);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
