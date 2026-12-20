package com.apex.menu;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;

/**
 * Forge 26.4.1 has no RenderGuiEvent any more - the GUI events were reworked and
 * the HUD is not exposed as a before/after pair. The screens and the HUD are
 * therefore hooked the same way the fabric tree hooks them, with mixins (Forge
 * ships Mixin and reads the config from mods.toml), and this class is only the
 * entry point that starts the mod.
 */
@Mod(ApexMenu.MOD_ID)
public class ApexForgeMod {
   public ApexForgeMod() {
      System.out.println("[apex-forge] entry point constructed, starting the mod");
      ApexMenu.init();
      System.out.println("[apex-forge] init returned");
   }
}
