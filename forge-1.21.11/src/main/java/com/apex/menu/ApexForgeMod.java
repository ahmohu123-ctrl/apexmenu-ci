package com.apex.menu;

import net.minecraftforge.fml.common.Mod;

/**
 * Forge 1.21.11-61.2.6 has no RenderGuiEvent either - the universal jar carries
 * only the overlay-layer and tooltip events - so the screens and the HUD are
 * hooked with the same mixins the fabric tree uses (Forge ships Mixin and reads
 * MixinConfigs from the jar manifest), and this class only starts the mod.
 */
@Mod(ApexMenu.MOD_ID)
public class ApexForgeMod {
   public ApexForgeMod() {
      System.out.println("[apex-forge] entry point constructed, starting the mod");
      ApexMenu.init();
      System.out.println("[apex-forge] init returned");
   }
}
