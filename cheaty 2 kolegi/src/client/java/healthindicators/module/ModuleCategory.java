package healthindicators.module;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public enum ModuleCategory {
   COMBAT,
   MOVEMENT,
   PLAYER,
   RENDER,
   BLOCKS,
   CLIENT;
}
