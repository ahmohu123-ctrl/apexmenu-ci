package com.apex.menu;

import com.apex.menu.hud.Overlays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The Forge entry point: the same screens, opened and gated by Forge's events. */
@Mod(ApexMenu.MOD_ID)
public class ApexForgeMod {
   public ApexForgeMod() {
      ApexMenu.init();
   }

   @Mod.EventBusSubscriber(modid = ApexMenu.MOD_ID, value = Dist.CLIENT)
   public static class ClientEvents {
      @SubscribeEvent
      public static void onScreenOpening(ScreenEvent.Opening var0) {
         if (var0.getNewScreen() instanceof PauseScreen && !ApexMenu.config.bool("menu.vanillaPause", false)) {
            var0.setNewScreen(new ApexPauseScreen());
         }
      }

      @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
      public static void onRenderGuiPre(RenderGuiEvent.Pre var0) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1 != null && (var1.screen instanceof ApexScreen || var1.screen instanceof ApexPauseScreen)) {
            var0.setCanceled(true);
         }
      }

      @SubscribeEvent
      public static void onRenderGuiPost(RenderGuiEvent.Post var0) {
         Overlays.render(var0.getGuiGraphics());
      }
   }
}
