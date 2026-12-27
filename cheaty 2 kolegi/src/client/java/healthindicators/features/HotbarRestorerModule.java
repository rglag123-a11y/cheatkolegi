package healthindicators.features;

import healthindicators.module.ModuleCategory;
import healthindicators.module.ClientModule;
import healthindicators.settings.KeybindSetting;
import healthindicators.settings.NumberSetting;
import healthindicators.settings.ModeSetting;
import healthindicators.settings.TextSetting;
import healthindicators.ui.HudModule;
import healthindicators.utils.InventoryHelper;
import healthindicators.utils.KeybindInputHelper;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.Potion;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.entry.RegistryEntry.Reference;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Identifier;

@Environment(EnvType.CLIENT)
public final class HotbarRestorerModule extends ClientModule {
   private static final String NONE = "None";
   final Map<String, HotbarRestorerModule.PotionSignature> choices = buildChoices();
   final ModeSetting category = new ModeSetting("Item category", "All", "All", "Blocks", "Combat", "Food", "Potions", "Tools", "Other");
   final TextSetting search = new TextSetting("Item search", "");
   private final ModeSetting item = new HotbarRestorerModule.SlotTemplate();
   private final NumberSetting destination = new NumberSetting("Hotbar slot", 2.0, 1.0, 9.0, 1.0);
   private final NumberSetting cooldown = new NumberSetting("Cooldown (ms)", 250.0, 0.0, 5000.0, 25.0);
   private final ModeSetting activation = new ModeSetting("Activation", "Automatic", "Automatic", "On bind");
   private final KeybindSetting actionBind = new KeybindSetting("Restock bind", 0);
   private ClientPlayerEntity lastPlayer;
   private long lastSwap;
   private boolean bindHeld;

   public HotbarRestorerModule() {
      super("Hotbar Restorer", "Refills an empty hotbar slot automatically. Restock bind can replace its contents.",
         ModuleCategory.PLAYER
      );
      this.addSetting(this.category);
      this.addSetting(this.search);
      this.addSetting(this.item);
      this.addSetting(this.destination);
      this.addSetting(this.activation);
      this.addSetting(this.actionBind);
      this.addSetting(this.cooldown);
   }

   static List<String> allOptions(Map<String, HotbarRestorerModule.PotionSignature> var0) {
      return Stream.concat(Stream.of("None"), var0.keySet().stream()).toList();
   }

   private static Map<String, HotbarRestorerModule.PotionSignature> buildChoices() {
      TreeMap var0 = new TreeMap();
      Iterator var1 = Registries.ITEM.iterator();

      while (var1.hasNext()) {
         Item var2;
         if ((var2 = (Item)var1.next()) != Items.AIR) {
            String var3 = displayId(Registries.ITEM.getId(var2));
            String var4 = group(var2);
            var0.put(var3, new HotbarRestorerModule.PotionSignature(var2, null, var4));
            if (var4.equals("Potions")) {
               Registries.POTION
                  .streamEntries()
                  .forEach(var4x -> var0.put(var3 + " · " + displayId(var4x.registryKey().getValue()), new HotbarRestorerModule.PotionSignature(var2, var4x, var4)));
            }
         }
      }

      return var0;
   }

   private static String displayId(Identifier var0) {
      return var0.getNamespace().equals("minecraft") ? var0.getPath() : var0.toString();
   }

   private static String group(Item var0) {
      if (var0 != Items.POTION && var0 != Items.SPLASH_POTION && var0 != Items.LINGERING_POTION && var0 != Items.TIPPED_ARROW) {
         ItemStack var1;
         if ((var1 = var0.getDefaultStack()).contains(DataComponentTypes.WEAPON)
            || var1.contains(DataComponentTypes.EQUIPPABLE)
            || var0 == Items.BOW
            || var0 == Items.CROSSBOW
            || var0 == Items.SHIELD) {
            return "Combat";
         } else if (var1.contains(DataComponentTypes.FOOD)) {
            return "Food";
         } else if (var0 instanceof BlockItem) {
            return "Blocks";
         } else {
            return !var1.contains(DataComponentTypes.TOOL) && !var1.isDamageable() ? "Other" : "Tools";
         }
      } else {
         return "Potions";
      }
   }

   @Override
   public final void onLocalBind() {
      if (this.actionBind.getKeyCode() == 0 && this.isEnabled()) {
         this.restock(true);
      } else {
         super.onLocalBind();
      }
   }

   @Override
   public final void onEnable() {
      this.bindHeld = KeybindInputHelper.isBindDown(super.mc, this.actionBind.getKeyCode());
   }

   @Override
   public final void onDisable() {
      this.lastPlayer = null;
   }

   @Override
   public final void onTick() {
      boolean var1;
      boolean var2 = (var1 = KeybindInputHelper.isBindDown(super.mc, this.actionBind.getKeyCode())) && !this.bindHeld;
      this.bindHeld = var1;
      if (var2 || this.activation.is("Automatic")) {
         this.restock(var2);
      }
   }

   private void restock(boolean var1) {
      if (InventoryHelper.inGame(super.mc)) {
         HotbarRestorerModule.PotionSignature var2;
         if ((var2 = this.choices.get(this.item.getMode())) == null) {
            if (var1) {
               notifyPlayer("Choose an item in the module settings.");
            }
         } else {
            long var3 = System.nanoTime();
            if (this.lastPlayer != super.mc.player || var3 - this.lastSwap >= (long)this.cooldown.getValue() * 1000000L) {
               int var5 = (int)this.destination.getValue() - 1;
               PlayerInventory var6;
               ItemStack var7 = (var6 = super.mc.player.getInventory()).getStack(var5);
               if (!var2.matches(var7) && (var1 || var7.isEmpty())) {
                  for (int var8 = 9; var8 < 36; var8++) {
                     if (var2.matches(var6.getStack(var8))) {
                        this.swap(var8, var5, var3);
                        return;
                     }
                  }

                  if (var1) {
                     notifyPlayer("No matching item in the main inventory.");
                  }
               }
            }
         }
      }
   }

   private void swap(int var1, int var2, long var3) {
      if (InventoryHelper.reserve(super.mc, 2)) {
         InventoryHelper.click(super.mc, InventoryHelper.menuSlot(var1), var2, SlotActionType.SWAP);
         this.lastPlayer = super.mc.player;
         this.lastSwap = var3;
      }
   }

   private static void notifyPlayer(String var0) {
      HudModule.showNotification("Hotbar Restorer: " + var0);
   }

   @Environment(EnvType.CLIENT)
   public record PotionSignature(Item item, RegistryEntry<Potion> potion, String category) {
      final boolean matches(ItemStack var1) {
         return !var1.isOf(this.item)
            ? false
            : this.potion == null || var1.getOrDefault(DataComponentTypes.POTION_CONTENTS, PotionContentsComponent.DEFAULT).matches(this.potion);
      }

      final boolean matchesSearch(String var1, String var2) {
         var2 = var2.replace('_', ' ');
         if (var1.replace('_', ' ').contains(var2)) {
            return true;
         } else {
            RegistryEntry var3 = this.potion;
            if (this.potion instanceof Reference) {
               if ((var1 = ((Reference)var3).registryKey().getValue().getPath()).equals("healing")) {
                  return "instant health i".contains(var2);
               }

               if (var1.equals("strong_healing")) {
                  return "instant health ii instant health 2".contains(var2);
               }
            }

            return false;
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public final class SlotTemplate extends ModeSetting {
      private String previousCategory;
      private String previousSearch;
      private List<String> filtered = List.of();

      SlotTemplate() {
         super("SXRlbQ==", "None", HotbarRestorerModule.allOptions(HotbarRestorerModule.this.choices), () -> Boolean.TRUE);
      }

      @Override
      public final List<String> visibleModes() {
         String var1 = HotbarRestorerModule.this.category.getMode();
         String var2 = HotbarRestorerModule.this.search.getText().strip().toLowerCase(Locale.ROOT);
         if (var1.equals(this.previousCategory) && var2.equals(this.previousSearch)) {
            return this.filtered;
         } else {
            this.previousCategory = var1;
            this.previousSearch = var2;
            this.filtered = this.getModes()
               .stream()
               .filter(
                  var3 -> var3.equals("None")
                     || (var1.equals("All") || HotbarRestorerModule.this.choices.get(var3).category().equals(var1))
                        && HotbarRestorerModule.this.choices.get(var3).matchesSearch(var3, var2)
               )
               .toList();
            return this.filtered;
         }
      }
   }
}
