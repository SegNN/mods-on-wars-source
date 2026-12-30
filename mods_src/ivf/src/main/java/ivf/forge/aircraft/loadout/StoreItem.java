package ivf.forge.aircraft.loadout;

import ivf.aircraft.fuel.JetFuel;
import ivf.aircraft.mi8.Mi8Stores;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreCatalog;
import ivf.aircraft.stores.StoreType;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public final class StoreItem extends Item {
   static final String ROUNDS = "IvfStoreRounds";
   static final String FUEL = "IvfStoreFuel";
   private final StoreType type;

   StoreItem(StoreType type) {
      super(new Properties().stacksTo(1));
      this.type = type;
   }

   public StoreType type() {
      return this.type;
   }

   static String id(StoreType type) {
      if (type.id().startsWith("f16_")) {
         return type.id();
      } else {
         return !type.id().startsWith("ah1z_") && !type.id().startsWith("mi8_") ? "su25_" + type.id() : type.id();
      }
   }

   public static String key(StoreType type) {
      return "item.ivf." + id(type);
   }

   public static Loadout.Slot slot(ItemStack stack) {
      StoreType type = ((StoreItem)stack.getItem()).type;
      CompoundTag tag = stack.getTag();
      if (tag != null && tag.contains("IvfStoreRounds")) {
         int rounds = Math.max(0, Math.min(type.rounds(), tag.getInt("IvfStoreRounds")));
         double fuel = Math.max(0.0, Math.min(type.fuelLitres() * 0.78, tag.getDouble("IvfStoreFuel")));
         return new Loadout.Slot(type, rounds, fuel);
      } else {
         return Loadout.Slot.full(type);
      }
   }

   public static ItemStack stack(Loadout.Slot slot) {
      ItemStack stack = new ItemStack(LoadoutItems.item(slot.type()));
      if (!slot.equals(Loadout.Slot.full(slot.type()))) {
         stack.getOrCreateTag().putInt("IvfStoreRounds", slot.rounds());
         stack.getOrCreateTag().putDouble("IvfStoreFuel", slot.fuel());
      }

      return stack;
   }

   public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
      Loadout.Slot slot = slot(stack);
      lines.add(Component.translatable("item.ivf.su25_store.mass", new Object[]{String.format(Locale.ROOT, "%.0f", slot.mass())}).withStyle(ChatFormatting.GRAY));
      if (this.type.rounds() > 1) {
         lines.add(Component.translatable("item.ivf.su25_store.rounds", new Object[]{slot.rounds(), this.type.rounds()}).withStyle(ChatFormatting.GRAY));
      }

      if (this.type.fuelLitres() > 0.0) {
         lines.add(
            Component.translatable(
                  "item.ivf.su25_store.fuel",
                  new Object[]{String.format(Locale.ROOT, "%.0f", JetFuel.litres(slot.fuel())), String.format(Locale.ROOT, "%.0f", this.type.fuelLitres())}
               )
               .withStyle(ChatFormatting.GRAY)
         );
      }

      if (this.type.id().startsWith("f16_")) {
         lines.add(Component.translatable("item.ivf.f16_store.help").withStyle(ChatFormatting.DARK_GRAY));
      } else {
         lines.add(
            Component.translatable(
                  this.type.id().startsWith("ah1z_")
                     ? "item.ivf.ah1z_store.help"
                     : (this.type.id().startsWith("mi8_") ? "item.ivf.mi8_store.help" : "item.ivf.su25_store.help")
               )
               .withStyle(ChatFormatting.DARK_GRAY)
         );
         if (Mi8Stores.ACCEPTED.contains(this.type) && !this.type.id().startsWith("mi8_")) {
            lines.add(Component.translatable("item.ivf.mi8_store.also").withStyle(ChatFormatting.DARK_GRAY));
         }

         if (!this.type.realSu25()) {
            lines.add(Component.translatable("item.ivf.su25_store.pack_only").withStyle(ChatFormatting.GOLD));
         }
      }
   }

   static List<String> ids() {
      return StoreCatalog.all().stream().map(StoreItem::id).toList();
   }
}
