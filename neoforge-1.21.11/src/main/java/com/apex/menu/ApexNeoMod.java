package com.apex.menu;

import com.apex.menu.hud.Overlays;
import net.minecraft.client.gui.screens.PauseScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

@Mod(value = ApexMenu.MOD_ID, dist = Dist.CLIENT)
public class ApexNeoMod {
   public ApexNeoMod() {
      System.out.println("[apex-neo] entry point constructed, starting the mod");
      ApexMenu.init();
      System.out.println("[apex-neo] init returned");
   }

   @EventBusSubscriber(modid = ApexMenu.MOD_ID, value = Dist.CLIENT)
   public static class ClientEvents {
      @SubscribeEvent
      public static void onScreenOpening(ScreenEvent.Opening var0) {
         if (var0.getNewScreen() instanceof PauseScreen && !ApexMenu.config.bool("menu.vanillaPause", false)) {
            var0.setNewScreen(new ApexPauseScreen());
         }
      }

      @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST)
      public static void onRenderGuiPre(RenderGuiEvent.Pre var0) {
         net.minecraft.client.Minecraft var1 = net.minecraft.client.Minecraft.getInstance();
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
