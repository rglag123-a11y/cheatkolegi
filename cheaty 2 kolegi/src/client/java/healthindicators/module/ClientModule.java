package healthindicators.module;

import healthindicators.features.AuraVisualsPack;
import healthindicators.main.ModClient;
import healthindicators.settings.Setting;
import healthindicators.utils.ClientLogger;
import healthindicators.utils.KeybindInputHelper;
import healthindicators.utils.StringDecryptor;
import healthindicators.utils.MemoryWiper;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.network.packet.Packet;

@Environment(EnvType.CLIENT)
public abstract class ClientModule {
   public MinecraftClient mc;
   private String nameEnc;
   private String descEnc;
   private byte[] nameBytes;
   private int nameKey;
   private byte[] descBytes;
   private int descKey;
   private ModuleCategory category;
   private int key;
   private boolean enabled;
   private int stateChangeDepth;
   private Integer defaultKey = null;
   private Boolean defaultEnabled = null;
   private final List<Setting> settings = new ArrayList<>();
   private final String internalId;
   private String cachedName;
   private String cachedDesc;
   private String cachedDisplayName;

   public ClientModule(String var1, String var2, ModuleCategory var3) {
      this.nameEnc = var1;
      this.descEnc = var2;
      this.category = var3;
      this.key = 0;
      this.enabled = false;
      this.internalId = Integer.toHexString(System.identityHashCode(this));

      try {
         this.mc = MinecraftClient.getInstance();
      } catch (Exception | NoClassDefFoundError var4) {
      }
   }

   public ClientModule(byte[] var1, int var2, byte[] var3, int var4, String var5, ModuleCategory var6) {
      this.nameBytes = var1;
      this.nameKey = var2;
      this.descBytes = var3;
      this.descKey = var4;
      this.nameEnc = var5;
      this.descEnc = "";
      this.category = var6;
      this.key = 0;
      this.enabled = false;
      this.internalId = Integer.toHexString(System.identityHashCode(this));

      try {
         this.mc = MinecraftClient.getInstance();
      } catch (Exception | NoClassDefFoundError var7) {
      }
   }

   public void addSetting(Setting var1) {
      this.settings.add(var1);
   }

   public List<Setting> getSettings() {
      return this.settings;
   }

   public void toggle() {
      this.setEnabled(!this.enabled);
   }

   public void onEnable() {
   }

   public void onDisable() {
   }

   public void onLocalBind() {
      this.toggle();
   }

   public void onTick() {
   }

   public String getDebugStatus() {
      return null;
   }

   public boolean onPacketSend(Packet<?> var1) {
      return false;
   }

   public boolean onPacketReceive(Packet<?> var1) {
      return false;
   }

   public String getName() {
      if (!ModClient.terminated && !MemoryWiper.isDestructing) {
         if (this.cachedName == null || this.cachedName.isEmpty() || this.cachedName.indexOf(0) >= 0) {
            if (this.nameBytes != null) {
               this.cachedName = StringDecryptor.x(this.nameBytes, this.nameKey);
            } else if (this.nameEnc != null) {
               this.cachedName = this.nameEnc;
            }

            if (this.cachedName != null) {
               MemoryWiper.track(this.cachedName);
            }
         }

         return this.cachedName != null ? this.cachedName : "";
      } else {
         return "";
      }
   }

   public String getNameEnc() {
      String plain = this.getName();
      return plain.isEmpty() ? "" : Base64.getEncoder().encodeToString(plain.getBytes(StandardCharsets.UTF_8));
   }

   public String getKeybindDisplayText(String var1, boolean var2) {
      return "";
   }

   public String getDisplayName(boolean var1, String var2) {
      if (!ModClient.terminated && !MemoryWiper.isDestructing) {
         if (this.cachedDisplayName == null || this.cachedDisplayName.isEmpty() || this.cachedDisplayName.indexOf(0) >= 0) {
            String var3 = this.getName();
            if (var1 && var3 != null) {
               String var4;
               MemoryWiper.track(var4 = var3.toLowerCase());
               var3 = var4;
            }

            if (var2 != null && !var2.isEmpty()) {
               String var5;
               MemoryWiper.track(var5 = var3 + " §7" + var2);
               var3 = var5;
            }

            this.cachedDisplayName = var3 != null ? var3 : "";
            MemoryWiper.track(this.cachedDisplayName);
         }

         return this.cachedDisplayName;
      } else {
         return "";
      }
   }

   public void invalidateHudCache() {
      if (this.cachedDisplayName != null) {
         MemoryWiper.wipeString(this.cachedDisplayName);
         this.cachedDisplayName = null;
      }
   }

   public void wipeModuleStrings() {
      if (this.cachedName != null) {
         MemoryWiper.wipeString(this.cachedName);
         this.cachedName = null;
      }

      if (this.cachedDesc != null) {
         MemoryWiper.wipeString(this.cachedDesc);
         this.cachedDesc = null;
      }

      if (this.cachedDisplayName != null) {
         MemoryWiper.wipeString(this.cachedDisplayName);
         this.cachedDisplayName = null;
      }

      if (this.nameBytes != null) {
         Arrays.fill(this.nameBytes, (byte)0);
         this.nameBytes = null;
      }

      if (this.descBytes != null) {
         Arrays.fill(this.descBytes, (byte)0);
         this.descBytes = null;
      }

      this.nameEnc = null;
      this.descEnc = null;
   }

   public String getInternalId() {
      return this.internalId;
   }

   public String getDescription() {
      if (!ModClient.terminated && !MemoryWiper.isDestructing) {
         if (this.cachedDesc == null || this.cachedDesc.indexOf(0) >= 0) {
            if (this.descBytes != null) {
               this.cachedDesc = StringDecryptor.x(this.descBytes, this.descKey);
            } else if (this.descEnc != null) {
               this.cachedDesc = this.descEnc;
            }

            if (this.cachedDesc != null) {
               MemoryWiper.track(this.cachedDesc);
            }
         }

         return this.cachedDesc != null ? this.cachedDesc : "";
      } else {
         return "";
      }
   }

   public ModuleCategory getCategory() {
      return this.category;
   }

   public int getKey() {
      return this.key;
   }

   public void setKey(int var1) {
      this.key = KeybindInputHelper.isValidBind(var1) ? var1 : 0;
      this.invalidateHudCache();
   }

   public void recordDefaults() {
      if (this.defaultKey == null) {
         this.defaultKey = this.key;
      }

      if (this.defaultEnabled == null) {
         this.defaultEnabled = this.enabled;
      }
   }

   public void resetToDefault() {
      this.recordDefaults();
      if (this.defaultEnabled != null && this.enabled != this.defaultEnabled) {
         this.setEnabled(this.defaultEnabled);
      }

      if (this.defaultKey != null) {
         this.setKey(this.defaultKey);
      }

      Iterator var1 = this.settings.iterator();

      while (var1.hasNext()) {
         ((Setting)var1.next()).resetToDefault();
      }
   }

   public boolean isEnabled() {
      if (this.mc == null) {
         try {
            this.mc = MinecraftClient.getInstance();
         } catch (Exception var1) {
         }
      }

      return this.enabled;
   }

   public void setEnabled(boolean var1) {
      boolean var2 = this.enabled;
      this.stateChangeDepth++;

      try {
         this.enabled = var1;
         this.invalidateHudCache();
         if (var1) {
            this.onEnable();
         } else {
            this.onDisable();
         }
      } finally {
         if (--this.stateChangeDepth == 0 && var2 != this.enabled) {
            try {
               AuraVisualsPack.DynamicIslandModule.moduleChanged(this, this.enabled);
            } catch (LinkageError | RuntimeException var6) {
               ClientLogger.failure("Module notification unavailable", var6);
            }
         }
      }
   }
}
