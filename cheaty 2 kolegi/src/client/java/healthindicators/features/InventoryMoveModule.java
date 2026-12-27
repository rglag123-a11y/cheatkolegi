package healthindicators.features;

import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.utils.StringDecryptor;
import java.lang.reflect.Field;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.Window;

@Environment(EnvType.CLIENT)
public class InventoryMoveModule extends ClientModule {
   private Field isDownField = null;
   private boolean fieldSearched = false;

   public InventoryMoveModule() {
      super("InventoryMove", "Allows moving while in inventory", ModuleCategory.MOVEMENT);
      this.setEnabled(true);
   }

   @Override
   public void onTick() {
      if (super.mc.player != null && super.mc.currentScreen != null && !(super.mc.currentScreen instanceof ChatScreen)) {
         Window var1 = super.mc.getWindow();
         this.forceKeyDown(super.mc.options.forwardKey, InputUtil.isKeyPressed(var1, 87));
         this.forceKeyDown(super.mc.options.backKey, InputUtil.isKeyPressed(var1, 83));
         this.forceKeyDown(super.mc.options.leftKey, InputUtil.isKeyPressed(var1, 65));
         this.forceKeyDown(super.mc.options.rightKey, InputUtil.isKeyPressed(var1, 68));
         this.forceKeyDown(super.mc.options.jumpKey, InputUtil.isKeyPressed(var1, 32));
         this.forceKeyDown(super.mc.options.sprintKey, InputUtil.isKeyPressed(var1, 341));
      }
   }

   private void forceKeyDown(KeyBinding var1, boolean var2) {
      try {
         if (!this.fieldSearched) {
            this.fieldSearched = true;
            Field[] var3;
            int var4 = (var3 = KeyBinding.class.getDeclaredFields()).length;

            for (int var5 = 0; var5 < var4; var5++) {
               Field var6;
               if ((var6 = var3[var5]).getType() == boolean.class) {
                  var6.setAccessible(true);
                  this.isDownField = var6;
                  break;
               }
            }
         }

         if (this.isDownField != null) {
            this.isDownField.setBoolean(var1, var2);
         }
      } catch (Exception var7) {
      }
   }
}
