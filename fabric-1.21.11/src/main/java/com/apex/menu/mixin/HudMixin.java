package com.apex.menu.mixin;

import com.apex.menu.ApexPauseScreen;
import com.apex.menu.ApexScreen;
import com.apex.menu.hud.Overlays;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Gui.class})
public class HudMixin {
   // the vanilla HUD - hotbar, hearts, the lot - renders behind a screen, so a
   // translucent panel let it read straight through the footer. Our own screens
   // draw over a blurred world with no HUD at all, like the reference does.
   @Inject(method = {"render"}, at = {@At("HEAD")}, cancellable = true)
   private void apex$hideVanillaHud(GuiGraphics var1, DeltaTracker var2, CallbackInfo var3) {
      Minecraft var4 = Minecraft.getInstance();
      if (var4 != null && (var4.screen instanceof ApexScreen || var4.screen instanceof ApexPauseScreen)) {
         var3.cancel();
      }
   }

   @Inject(method = {"render"}, at = {@At("TAIL")})
   private void apex$renderOverlays(GuiGraphics var1, DeltaTracker var2, CallbackInfo var3) {
      Overlays.render(var1);
      // the menu key is read where the client already ticks a frame
      com.apex.menu.ApexMenu.ensureMenuKey();
      if (com.apex.menu.ApexMenu.MENU_KEY != null && var4.level != null && var4.screen == null
         && com.apex.menu.ApexMenu.MENU_KEY.consumeClick()) {
         var4.setScreen(new com.apex.menu.SettingsScreen());
      }
   }
}
