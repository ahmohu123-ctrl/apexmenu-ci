package com.apex.menu;

import com.apex.menu.hud.Overlays;
import com.apex.menu.ui.Surface;
import com.apex.menu.ui.Surface26;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** NeoForge on 26.x: same screens, NeoForge's events, an extractor for the HUD. */
@Mod(value = ApexMenu.MOD_ID, dist = Dist.CLIENT)
public class ApexNeoMod {
   public ApexNeoMod() {
      ApexMenu.init();
   }

   @EventBusSubscriber(modid = ApexMenu.MOD_ID, value = Dist.CLIENT)
   public static class ClientEvents {
      @SubscribeEvent
      public static void onScreenOpening(ScreenEvent.Opening var0) {
         if (var0.getNewScreen() instanceof PauseScreen && !ApexMenu.config.bool("menu.vanillaPause", false)) {
            var0.setNewScreen(new ApexPauseScreen());
         }
      }

      @SubscribeEvent(priority = EventPriority.HIGHEST)
      public static void onRenderGuiPre(RenderGuiEvent.Pre var0) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1 != null && (var1.gui.screen() instanceof ApexScreen || var1.gui.screen() instanceof ApexPauseScreen)) {
            var0.setCanceled(true);
         }
      }

      @SubscribeEvent
      public static void onRenderGuiPost(RenderGuiEvent.Post var0) {
         Surface var1 = new Surface26(var0.getGuiGraphics());
         Overlays.render(var1);
      }
   }
}
