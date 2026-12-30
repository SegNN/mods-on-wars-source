package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.compat.FLPVVehicleResupplyCompat;
import com.flpv.data.FLPVStructures;
import com.flpv.data.FLPVTeam;
import com.flpv.ivf.IvfFleet;
import com.flpv.ivf.IvfResupply;
import com.flpv.pvd.FLPVPvdPosts;
import com.flpv.pvd.PvdOwner;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

public final class FLPVAmmoSupply {
   public static final int AMMO_DEPOT_CONTAINER_SIZE = 27;
   private static final Map<Long, SimpleContainer> CONTAINERS = new ConcurrentHashMap<>();

   private FLPVAmmoSupply() {
   }

   public static SimpleContainer getOrCreateContainer(FLPVBuild.PlacedStructureState var0) {
      return var0 != null && var0.structure == FLPVStructures.AMMO ? CONTAINERS.computeIfAbsent(var0.id, var0x -> {
         SimpleContainer var1 = new SimpleContainer(27);
         populateDefaultAmmoSupply(var1);
         return var1;
      }) : null;
   }

   public static void openAmmoDepotMenu(ServerPlayer var0, FLPVBuild.PlacedStructureState var1) {
      if (var0 != null && var1 != null && var1.structure == FLPVStructures.AMMO && var1.complete()) {
         FLPVTeam var2 = FLPVTeams.teamOf(var0);
         FLPVPvdPosts.Post var3 = FLPVPvdPosts.postOf(var1.id);
         if (var3 != null ? PvdOwner.of(var0).equals(var3.side) : var1.team == null || !var1.team.isPlayable() || var1.team == var2) {
            if (FLPVVehicleResupplyCompat.getPlayerVehicle(var0) == null) {
               if (IvfFleet.ridden(var0) != null) {
                  String var5 = FLPVPvdPosts.canServe(var1);
                  if (var5 != null) {
                     var0.sendSystemMessage(Component.literal("§c[Боепитание] " + var5));
                     return;
                  }
               }

               if (IvfResupply.serve(var0)) {
                  if (IvfResupply.lastServed) {
                     FLPVPvdPosts.served(var1);
                  }
               } else {
                  var0.sendSystemMessage(Component.literal("§cВы должны находиться в технике для пополнения боезапаса."));
               }
            } else {
               SimpleContainer var4 = getOrCreateContainer(var1);
               var0.openMenu(new SimpleMenuProvider((var1x, var2x, var3x) -> ChestMenu.threeRows(var1x, var2x, var4), Component.literal("Пункт боепитания")));
            }
         } else {
            var0.sendSystemMessage(Component.literal("§cЭтот пункт боепитания принадлежит противнику."));
         }
      }
   }

   public static void populateDefaultAmmoSupply(SimpleContainer var0) {
      var0.clearContent();
      setSlotItem(var0, 0, "mts:qmp_a.rus_ammo_125mm_3bm60", 16, null);
      setSlotItem(var0, 1, "mts:qmp_a.sov_ammo_125mm_3of26", 16, null);
      setSlotItem(var0, 2, "mts:qmp_a.ger_ammo_120mm_dm53", 16, null);
      setSlotItem(var0, 3, "mts:qmp_a.ger_ammo_120mm_dm12", 16, null);
      setSlotItem(var0, 4, "mts:qmp_a.usa_ammo_105mm_m900", 16, null);
      setSlotItem(var0, 5, "mts:qmp_a.zov_qaw_he_100mm", 16, null);
      setSlotItem(var0, 6, "mts:qmp_a.40mm_smoke", 32, null);
      setSlotItem(var0, 7, "mts:qmp_a.40mm_smoke", 32, null);
      setSlotItem(var0, 8, "mts:qmp_a.sov_ammo_40mm_grenade", 32, null);
      setSlotItem(var0, 9, "mts:qmp_a.sov_ammo_30mm_apds", 64, null);
      setSlotItem(var0, 10, "mts:qmp_a.sov_ammo_30mm_he", 64, null);
      setSlotItem(var0, 11, "mts:qmp_a.usa_ammo_25mm_he", 64, null);
      setSlotItem(var0, 12, "mts:qmp_a.ammo_14x5mm_ap", 64, null);
      setSlotItem(var0, 13, "mts:qmp_a.ammo_127x108mm_ap", 64, null);
      setSlotItem(var0, 14, "mts:qmp_a.ammo_127x108mm_ap", 64, null);
      setSlotItem(var0, 15, "mts:qmp_a.ammo_762x54mm_ap", 64, null);
      setSlotItem(var0, 16, "mts:qmp_a.ammo_762x54mm_ap", 64, null);
      setSlotItem(var0, 17, "mts:mts.mtsofficialpack.bullet762", 64, null);
      setSlotItem(var0, 18, "mts:qmp_a.9m133", 4, null);
      setSlotItem(var0, 19, "mts:qmp_a.9m111", 4, null);
      setSlotItem(var0, 20, "mts:qmp_a.sov_ammo_73mmpg9", 12, null);
      setSlotItem(var0, 21, "mts:qmp_a.82mm_medium", 16, null);
      setSlotItem(var0, 22, "mts:qmp_a.120mm_medium", 16, null);
      setSlotItem(var0, 23, "ivf:rpg27", 1, null);
      setSlotItem(var0, 24, "ivf:rpg26", 1, null);
      setSlotItem(var0, 25, "ivf:rpo_a", 1, null);
      setSlotItem(var0, 26, "ivf:at4", 1, null);
   }

   private static void setSlotItem(SimpleContainer var0, int var1, String var2, int var3, String var4) {
      try {
         ResourceLocation var5 = new ResourceLocation(var2);
         Item var6 = (Item)ForgeRegistries.ITEMS.getValue(var5);
         if (var6 == null || var6 == Items.AIR) {
            FLPV.LOGGER.warn("Item not found in Forge registry: " + var2);
            return;
         }

         ItemStack var7 = new ItemStack(var6, Math.min(var3, stackSizeFor(var6, var3)));
         if (var4 != null && !var4.isBlank()) {
            CompoundTag var8 = TagParser.parseTag(var4);
            var7.setTag(var8);
         }

         var0.setItem(var1, var7);
      } catch (Throwable var9) {
         FLPV.LOGGER.error("Failed to populate slot " + var1 + " with " + var2, var9);
      }
   }

   private static int stackSizeFor(Item var0, int var1) {
      try {
         int var2 = var0.getMaxStackSize(new ItemStack(var0));
         return Math.max(1, Math.min(var1, var2));
      } catch (Throwable var3) {
         return var1;
      }
   }

   public static ListTag saveContainer(long var0) {
      SimpleContainer var2 = CONTAINERS.get(var0);
      return var2 == null ? new ListTag() : var2.createTag();
   }

   public static boolean hasContainer(long var0) {
      return CONTAINERS.containsKey(var0);
   }

   public static void loadContainer(long var0, ListTag var2) {
      loadContainer(var0, var2, false);
   }

   public static void loadContainer(long var0, ListTag var2, boolean var3) {
      if (var2 != null && (!var2.isEmpty() || var3)) {
         SimpleContainer var4 = new SimpleContainer(27);
         var4.fromTag(var2);
         CONTAINERS.put(var0, var4);
      }
   }

   public static void removeContainer(long var0) {
      CONTAINERS.remove(var0);
   }
}
