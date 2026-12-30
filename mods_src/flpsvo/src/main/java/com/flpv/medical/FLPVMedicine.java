package com.flpv.medical;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.item.EnergyDrinkItem;
import com.flpv.item.FLPVItems;
import com.flpv.item.MedicalItem;
import com.flpv.knock.FLPVKnockState;
import com.flpv.kpz.FLPVKpz;
import com.flpv.util.FLPVUtils;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

public final class FLPVMedicine {
   public static final float BANDAGE_HEALTH = 10.0F;
   public static final float LIFTED_BANDAGE = 10.0F;
   public static final float LIFTED_KIT = 14.0F;
   private static final double RANGE = 48.0;
   private static final int SILENT = 8;
   private static final Map<UUID, FLPVMedicine.Use> USING = new ConcurrentHashMap<>();
   private static final Map<UUID, FLPVMedicine.Lift> LIFTS = new ConcurrentHashMap<>();
   private static Map<Item, MedicalItem> old;

   private FLPVMedicine() {
   }

   public static boolean busy(ServerPlayer var0) {
      return USING.containsKey(var0.getUUID()) || LIFTS.containsKey(var0.getUUID());
   }

   public static void start(ServerPlayer var0, MedicalItem var1) {
      if (!busy(var0)) {
         boolean var2 = whole(var0);
         if (!var2 && can(var0)) {
            USING.put(var0.getUUID(), new FLPVMedicine.Use(var0.serverLevel().getGameTime(), var0.getInventory().selected, var1));
            tell(var0, var1.self(), -1);
         } else {
            tell(var0, var0, 0, -1);
            if (var2) {
               var0.displayClientMessage(Component.translatable("flpv.med.whole"), true);
            }
         }
      }
   }

   private static boolean can(ServerPlayer var0) {
      return var0.isAlive() && !var0.isSpectator() && !FLPVKnockState.isKnocked(var0.getUUID()) && !FLPVKpz.handsTied(var0) && !EnergyDrinkItem.handsTaken(var0);
   }

   static boolean whole(ServerPlayer var0) {
      return var0.getHealth() >= var0.getMaxHealth() - 0.05F && worst(var0) < 0 && !ru.front.field.Medicine.hasBleed(var0);
   }

   static int worst(ServerPlayer var0) {
      float[] var1 = FLPVBodyDamageSystem.getServerHealths(var0.getUUID());
      int var2 = -1;
      float var3 = 0.99F;

      for (int var4 = 0; var1 != null && var4 < var1.length; var4++) {
         float var5 = var1[var4] / FLPVBodyDamageSystem.getMaxHealth(var4);
         if (var5 < var3) {
            var3 = var5;
            var2 = var4;
         }
      }

      return var2;
   }

   static void heal(ServerPlayer var0, boolean var1) {
      ru.front.field.Medicine.flpvTreated(var0, var1);
      if (var1) {
         for (int var2 = 0; var2 < FLPVBodyDamageSystem.MAX_HEALTHS.length; var2++) {
            FLPVBodyDamageSystem.healPart(var0, var2, 0.0F, true);
         }

         var0.setHealth(var0.getMaxHealth());
      } else {
         int var4 = worst(var0);
         float var3 = var0.getHealth();
         if (var4 >= 0) {
            FLPVBodyDamageSystem.healPart(var0, var4, FLPVBodyDamageSystem.getMaxHealth(var4), false);
         }

         var0.setHealth(Math.min(var0.getMaxHealth(), var3 + 10.0F));
      }
   }

   public static void spend(ServerPlayer var0, ItemStack var1) {
      if (!var0.getAbilities().instabuild) {
         if (var1.isDamageableItem()) {
            var1.hurtAndBreak(1, var0, var0x -> var0x.broadcastBreakEvent(InteractionHand.MAIN_HAND));
         } else {
            var1.shrink(1);
         }
      }
   }

   static void tick(ServerPlayer var0) {
      FLPVMedicine.Lift var1 = LIFTS.isEmpty() ? null : LIFTS.get(var0.getUUID());
      if (var1 != null && var0.server.getTickCount() - var1.last > 8L) {
         LIFTS.remove(var0.getUUID());
         tell(var0, 0, -1);
      }

      FLPVMedicine.Use var2 = USING.isEmpty() ? null : USING.get(var0.getUUID());
      if (var2 != null) {
         ItemStack var3 = var0.getMainHandItem();
         if (can(var0) && var0.getInventory().selected == var2.slot && var3.is(var2.item)) {
            if (var0.serverLevel().getGameTime() - var2.since >= MedScript.doneAt(var2.item.self())) {
               USING.remove(var0.getUUID());
               spend(var0, var3);
               heal(var0, var2.item.kit);
               tell(var0, 100 + var2.item.self(), var0.getId());
               var0.displayClientMessage(Component.translatable(var2.item.kit ? "flpv.med.kit" : "flpv.med.bandage"), true);
            }
         } else {
            USING.remove(var0.getUUID());
            tell(var0, 0, -1);
         }
      }
   }

   public static int liftKind(ItemStack var0) {
      return !FLPVUtils.isBandage(var0) ? 3 : (isCase(var0) ? 5 : 4);
   }

   public static boolean isCase(ItemStack var0) {
      if (var0.getItem() instanceof MedicalItem var3) {
         return var3.kit;
      } else {
         ResourceLocation var1 = ForgeRegistries.ITEMS.getKey(var0.getItem());
         return var1 != null && modern(var1) == FLPVItems.MEDKIT.get();
      }
   }

   public static void lifting(ServerPlayer var0, ServerPlayer var1, int var2) {
      FLPVMedicine.Lift var3 = LIFTS.get(var0.getUUID());
      if (var3 != null && var3.kind == var2 && var3.target == var1.getId()) {
         var3.last = var0.server.getTickCount();
      } else {
         if (USING.remove(var0.getUUID()) != null) {
            tell(var0, 0, -1);
         }

         LIFTS.put(var0.getUUID(), new FLPVMedicine.Lift(var2, var1.getId(), var0.server.getTickCount()));
         tell(var0, var2, var1.getId());
      }
   }

   public static void lifted(ServerPlayer var0, ServerPlayer var1, int var2) {
      LIFTS.remove(var0.getUUID());
      ru.front.field.Medicine.flpvTreated(var1, var2 == 2);
      tell(var0, 100 + var2, var1.getId());
   }

   private static void tell(ServerPlayer var0, int var1, int var2) {
      for (ServerPlayer var4 : var0.serverLevel().players()) {
         if (var4 == var0 || var4.distanceToSqr(var0) <= 2304.0) {
            tell(var4, var0, var1, var2);
         }
      }
   }

   private static void tell(ServerPlayer var0, ServerPlayer var1, int var2, int var3) {
      FLPVApps.send(var0, "face", 5, var3x -> {
         var3x.writeVarInt(var1.getId());
         var3x.writeByte(var2);
         var3x.writeVarInt(var3);
      });
   }

   public static MedicalItem modern(ResourceLocation var0) {
      if (!"marbledsfirstaid".equals(var0.getNamespace())) {
         return null;
      } else {
         String var1 = var0.getPath();

         return switch (var1) {
            case "bandages", "bandaid", "bandaid_box" -> (MedicalItem)FLPVItems.BANDAGE.get();
            case "medkit", "medical_bag", "first_aid_kit" -> (MedicalItem)FLPVItems.MEDKIT.get();
            default -> null;
         };
      }
   }

   public static String modernId(String var0) {
      ResourceLocation var1 = var0 != null && var0.startsWith("marbledsfirstaid:") ? ResourceLocation.tryParse(var0) : null;
      MedicalItem var2 = var1 == null ? null : modern(var1);
      return var2 == null ? var0 : (var2.kit ? "flpv:medkit" : "flpv:bandage");
   }

   static void renew(ServerPlayer var0) {
      if (old == null) {
         HashMap var1 = new HashMap();

         for (Entry var3 : ForgeRegistries.ITEMS.getEntries()) {
            MedicalItem var4 = modern(((ResourceKey)var3.getKey()).location());
            if (var4 != null) {
               var1.put((Item)var3.getValue(), var4);
            }
         }

         old = var1;
      }

      if (!old.isEmpty()) {
         Inventory var8 = var0.getInventory();

         for (int var9 = 0; var9 < var8.getContainerSize(); var9++) {
            ItemStack var10 = var8.getItem(var9);
            MedicalItem var11 = var10.isEmpty() ? null : old.get(var10.getItem());
            if (var11 != null) {
               int var5 = var10.getCount();
               int var6 = var11.getMaxStackSize(new ItemStack(var11));
               var8.setItem(var9, new ItemStack(var11, Math.min(var5, var6)));

               for (int var12 = var5 - var6; var12 > 0; var12 -= var6) {
                  ItemStack var7 = new ItemStack(var11, Math.min(var12, var6));
                  if (!var8.add(var7) && !var7.isEmpty()) {
                     var0.drop(var7, false);
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void tick(PlayerTickEvent var0) {
      if (var0.phase == Phase.END && var0.player instanceof ServerPlayer var1) {
         if (!USING.isEmpty() || !LIFTS.isEmpty()) {
            tick(var1);
         }

         if (var1.tickCount % 40 == 17) {
            try {
               renew(var1);
            } catch (RuntimeException var3) {
               FLPV.LOGGER.warn("[Medicine] the old medicine of {} was not changed", var1.getGameProfile().getName(), var3);
            }
         }
      }
   }

   @SubscribeEvent
   public static void logout(PlayerLoggedOutEvent var0) {
      USING.remove(var0.getEntity().getUUID());
      LIFTS.remove(var0.getEntity().getUUID());
   }

   public static void testTick(ServerPlayer var0) {
      tick(var0);
   }

   public static void testRenew(ServerPlayer var0) {
      renew(var0);
   }

   private static final class Lift {
      final int kind;
      final int target;
      long last;

      Lift(int var1, int var2, long var3) {
         this.kind = var1;
         this.target = var2;
         this.last = var3;
      }
   }

   private record Use(long since, int slot, MedicalItem item) {
   }
}
