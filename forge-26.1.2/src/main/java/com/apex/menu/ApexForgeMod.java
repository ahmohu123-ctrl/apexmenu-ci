package com.apex.menu;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;

/**
 * Forge 26.1.2 entry point. The screens and the HUD are hooked with mixins, the
 * same ones the fabric tree uses, because this generation no longer exposes a GUI
 * render event to hang them on; this class only starts the mod.
 */
@Mod(ApexMenu.MOD_ID)
public class ApexForgeMod {
   public ApexForgeMod() {
      System.out.println("[apex-forge] entry point constructed, starting the mod");
      ApexMenu.init();
      System.out.println("[apex-forge] init returned");
   }
}
