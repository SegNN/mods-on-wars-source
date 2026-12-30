package com.flpv.inbound.registry;

import com.flpv.inbound.strike.Loadout;
import java.util.List;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

public final class ModDataComponents {
   private static final String LOADOUT = "inbound:loadout";
   private static final String ROUNDS = "inbound:rounds";
   private static final String LAUNCHERS = "inbound:launchers";

   public static Loadout loadout(ItemStack var0) {
      CompoundTag var1 = var0.getTagElement("inbound:loadout");
      return var1 == null ? Loadout.DEFAULT : Loadout.CODEC.parse(NbtOps.INSTANCE, var1).result().orElse(Loadout.DEFAULT);
   }

   public static void loadout(ItemStack var0, Loadout var1) {
      Loadout.CODEC.encodeStart(NbtOps.INSTANCE, var1).result().ifPresent(var1x -> var0.addTagElement("inbound:loadout", var1x));
   }

   public static boolean hasRounds(ItemStack var0) {
      return var0.hasTag() && var0.getTag().contains("inbound:rounds", 3);
   }

   public static int rounds(ItemStack var0, int var1) {
      return hasRounds(var0) ? var0.getTag().getInt("inbound:rounds") : var1;
   }

   public static void setRounds(ItemStack var0, int var1) {
      var0.getOrCreateTag().putInt("inbound:rounds", var1);
   }

   public static void removeRounds(ItemStack var0) {
      if (var0.hasTag()) {
         var0.getTag().remove("inbound:rounds");
      }
   }

   public static List<GlobalPos> launchers(ItemStack var0) {
      Tag var1 = var0.hasTag() ? var0.getTag().get("inbound:launchers") : null;
      return var1 == null
         ? List.of()
         : GlobalPos.CODEC
            .listOf()
            .parse(NbtOps.INSTANCE, var1)
            .result()
            .map(var0x -> var0x.size() <= 16 ? List.copyOf(var0x) : List.copyOf(var0x.subList(0, 16)))
            .orElse(List.of());
   }

   public static void launchers(ItemStack var0, List<GlobalPos> var1) {
      GlobalPos.CODEC.listOf().encodeStart(NbtOps.INSTANCE, var1).result().ifPresent(var1x -> var0.addTagElement("inbound:launchers", var1x));
   }

   public static void removeLaunchers(ItemStack var0) {
      if (var0.hasTag()) {
         var0.getTag().remove("inbound:launchers");
      }
   }

   private ModDataComponents() {
   }
}
