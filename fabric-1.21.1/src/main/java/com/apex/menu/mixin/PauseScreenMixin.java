package com.apex.menu.mixin;

import com.apex.menu.ui.ApexPauseButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({PauseScreen.class})
public abstract class PauseScreenMixin extends Screen {
   protected PauseScreenMixin(Component var1) {
      super(var1);
   }

   @Inject(
      method = {"init"},
      at = {@At("TAIL")}
   )
   private void apex$addApexButton(CallbackInfo var1) {
      PauseScreen var2 = (PauseScreen)(Object)this;
      if (var2.showsPauseMenu() && com.apex.menu.ApexMenu.config.bool("menu.vanillaPause", false)) {
         int var3 = 0;

         for (GuiEventListener var5 : this.children()) {
            if (var5 instanceof AbstractWidget var6) {
               int var7 = var6.getY() + var6.getHeight();
               if (var7 > var3 && var6.getY() > this.height / 4) {
                  var3 = var7;
               }
            }
         }

         int var8 = var3 > 0 ? var3 + 8 : this.height / 2 + 100;
         if (var8 + 20 > this.height - 6) {
            var8 = this.height - 26;
         }

         this.addRenderableWidget(new ApexPauseButton(this.width / 2 - 102, var8, 204, 20));
      }
   }
}
