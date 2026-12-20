package com.apex.menu.mixin;

import com.apex.menu.ApexPauseScreen;
import com.apex.menu.ApexScreen;
import com.apex.menu.hud.Overlays;
import com.apex.menu.ui.Surface;
import com.apex.menu.ui.Surface26;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 26.x moved the HUD out of Gui and into Hud, and drawing became extracting:
 * the frame is recorded and rendered afterwards, so this hooks the recorder.
 */
@Mixin({Hud.class})
public class HudMixin {
   // the vanilla HUD - hotbar, hearts, the lot - is extracted behind a screen, so
   // a translucent panel let it read straight through the footer
   @Inject(method = {"extractRenderState"}, at = {@At("HEAD")}, cancellable = true)
   private void apex$hideVanillaHud(GuiGraphicsExtractor var1, CallbackInfo var3) {
      Minecraft var4 = Minecraft.getInstance();
      // any pause screen, ours or vanilla's: vanilla hides the hotbar and the
      // hearts while the game is paused, and the vanilla-pause switch made ours
      // the only case that still drew them
      if (var4 != null && (var4.gui.screen() instanceof ApexScreen || var4.gui.screen() instanceof ApexPauseScreen
            || var4.gui.screen() instanceof net.minecraft.client.gui.screens.PauseScreen)) {
         var3.cancel();
      }
   }

   @Inject(method = {"extractRenderState"}, at = {@At("TAIL")})
   private void apex$renderOverlays(GuiGraphicsExtractor var1, CallbackInfo var3) {
      Surface var5 = new Surface26(var1);
      Overlays.render(var5);
   }
}
