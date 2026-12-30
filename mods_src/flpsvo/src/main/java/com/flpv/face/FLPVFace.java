package com.flpv.face;

import com.flpv.apps.FLPVApps;
import com.flpv.item.CigaretteItem;
import com.flpv.item.FLPVItems;
import com.flpv.item.VapeItem;
import com.flpv.knock.FLPVKnockState;
import com.flpv.kpz.FLPVKpz;
import com.flpv.weed.WeedNotes;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVFace {
   public static final String APP = "face";
   public static final int S_FLAGS = 1;
   public static final int S_LIGHTER = 2;
   public static final int S_DRAG = 3;
   public static final int S_DRINK = 4;
   public static final int S_MEDICINE = 5;
   public static final int C_DRAG = 1;
   public static final int C_EXHALE = 2;
   public static final int DRAG_MAX = 100;
   public static final int DRAG_BURNS = 2;
   public static final int HAS = 1;
   public static final int LIT = 2;
   public static final int JOINT = 4;
   public static final long BURN_TICKS = 2400L;
   private static final double RANGE = 64.0;
   private static final Map<UUID, Long> LIT_UNTIL = new ConcurrentHashMap<>();
   private static final Map<UUID, SmokeKind> LIT_KIND = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> DRAGS = new ConcurrentHashMap<>();
   private static final Map<UUID, Integer> SENT = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> LIGHTING = new ConcurrentHashMap<>();
   private static final Map<UUID, Boolean> HOLDING = new ConcurrentHashMap<>();

   private FLPVFace() {
   }

   public static boolean isLit(ServerPlayer var0) {
      return ticksLeft(var0) > 0L;
   }

   public static long ticksLeft(ServerPlayer var0) {
      Long var1 = LIT_UNTIL.get(var0.getUUID());
      if (var1 == null) {
         return 0L;
      } else {
         long var2 = var1 - var0.serverLevel().getGameTime();
         if (var2 <= 0L) {
            LIT_UNTIL.remove(var0.getUUID());
            LIT_KIND.remove(var0.getUUID());
            return 0L;
         } else {
            return var2;
         }
      }
   }

   public static void light(ServerPlayer var0) {
      light(var0, false);
   }

   public static void light(ServerPlayer var0, boolean var1) {
      light(var0, var1 ? SmokeKind.JOINT : SmokeKind.CIGARETTE);
   }

   public static void light(ServerPlayer var0, SmokeKind var1) {
      LIT_UNTIL.put(var0.getUUID(), var0.serverLevel().getGameTime() + var1.burn);
      LIT_KIND.put(var0.getUUID(), var1);
      update(var0, true);
   }

   public static boolean isVaping(ServerPlayer var0) {
      return isLit(var0) && LIT_KIND.get(var0.getUUID()) == SmokeKind.VAPE;
   }

   static SmokeKind kind(ServerPlayer var0) {
      if (isLit(var0)) {
         return LIT_KIND.getOrDefault(var0.getUUID(), SmokeKind.CIGARETTE);
      } else {
         return findCigarette(var0).getItem() instanceof CigaretteItem var1 ? var1.kind : SmokeKind.CIGARETTE;
      }
   }

   static boolean hasCigarette(ServerPlayer var0) {
      ItemStack var1 = findCigarette(var0);
      return var1.getItem() instanceof CigaretteItem var2 && !var2.kind.always() && !var0.getMainHandItem().is((Item)FLPVItems.LIGHTER.get())
         ? false
         : !var1.isEmpty() || hasIn(var0.getInventory().armor);
   }

   private static boolean hasIn(List<ItemStack> var0) {
      for (ItemStack var2 : var0) {
         if (var2.getItem() instanceof CigaretteItem) {
            return true;
         }
      }

      return false;
   }

   public static int flags(ServerPlayer var0) {
      boolean var1 = isLit(var0);
      boolean var2 = kind(var0) == SmokeKind.JOINT;
      int var3 = (hasCigarette(var0) ? 1 : 0) | (var1 ? 2 : 0);
      return var3 != 0 && var2 ? var3 | 4 : var3;
   }

   static void update(ServerPlayer var0, boolean var1) {
      int var2 = flags(var0);
      int var3 = var2 == 0 ? 0 : var2 | kind(var0).ordinal() << 8;
      Integer var4 = SENT.get(var0.getUUID());
      boolean var5 = (var4 == null ? 0 : var4) != var3;
      if (var5 || var1 && var2 != 0) {
         if (var2 == 0) {
            SENT.remove(var0.getUUID());
         } else {
            SENT.put(var0.getUUID(), var3);
         }

         broadcast(var0, var2);
      }
   }

   private static void broadcast(ServerPlayer var0, int var1) {
      int var2 = (var1 & 2) != 0 ? (int)ticksLeft(var0) : 0;
      int var3 = kind(var0).ordinal();

      for (ServerPlayer var5 : var0.serverLevel().players()) {
         if (var5 == var0 || !(var5.distanceToSqr(var0) > 4096.0)) {
            FLPVApps.send(var5, "face", 1, var4 -> {
               var4.writeVarInt(var0.getId());
               var4.writeByte(var1);
               var4.writeVarInt(var2);
               var4.writeVarInt(var3);
            });
         }
      }
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      long var3 = var0.serverLevel().getGameTime();
      Long var5 = DRAGS.get(var0.getUUID());
      if (var1 != 1) {
         if (var1 == 2) {
            int var9 = Math.max(0, Math.min(100, var2.readByte()));
            int var7 = var2.readVarInt();
            if (var5 == null) {
               return;
            }

            DRAGS.remove(var0.getUUID());
            var9 = (int)Math.min((long)var9, Math.max(0L, var3 - var5 + 10L));
            if (isLit(var0)) {
               Tobacco.drawn(var0, LIT_KIND.getOrDefault(var0.getUUID(), SmokeKind.CIGARETTE), var9);
            }

            Long var8 = LIT_UNTIL.get(var0.getUUID());
            if (var8 != null) {
               LIT_UNTIL.put(var0.getUUID(), var8 - var9 * 2L);
            }

            tellDrag(var0, 0, false, var9, var7);
         }
      } else {
         boolean var6 = var2.readBoolean() || FLPVKpz.handsTied(var0);
         if (!isLit(var0) || !var0.isAlive() || var0.isSpectator() || FLPVKnockState.isKnocked(var0.getUUID()) || var5 != null && var3 - var5 < 12L) {
            return;
         }

         if (var6 && isVaping(var0)) {
            return;
         }

         DRAGS.put(var0.getUUID(), var3);
         tellDrag(var0, 1, var6, 0, 0);
      }
   }

   private static void tellDrag(ServerPlayer var0, int var1, boolean var2, int var3, int var4) {
      for (ServerPlayer var6 : var0.serverLevel().players()) {
         if (var6 != var0 && !(var6.distanceToSqr(var0) > 4096.0)) {
            FLPVApps.send(var6, "face", 3, var5 -> {
               var5.writeVarInt(var0.getId());
               var5.writeByte(var1);
               if (var1 == 1) {
                  var5.writeBoolean(var2);
               } else {
                  var5.writeByte(var3);
                  var5.writeVarInt(var4);
               }
            });
         }
      }
   }

   public static boolean isLighting(ServerPlayer var0) {
      return LIGHTING.containsKey(var0.getUUID());
   }

   public static void startLighting(ServerPlayer var0, boolean var1) {
      if (!LIGHTING.containsKey(var0.getUUID())) {
         LIGHTING.put(var0.getUUID(), var0.serverLevel().getGameTime());
         broadcastLighter(var0, true);
      }
   }

   private static void stopLighting(ServerPlayer var0) {
      if (LIGHTING.remove(var0.getUUID()) != null) {
         broadcastLighter(var0, false);
      }
   }

   private static void broadcastLighter(ServerPlayer var0, boolean var1) {
      for (ServerPlayer var3 : var0.serverLevel().players()) {
         if (var3 == var0 || !(var3.distanceToSqr(var0) > 4096.0)) {
            FLPVApps.send(var3, "face", 2, var2 -> {
               var2.writeVarInt(var0.getId());
               var2.writeBoolean(var1);
            });
         }
      }
   }

   private static ItemStack findCigarette(ServerPlayer var0) {
      Inventory var1 = var0.getInventory();

      for (ItemStack var3 : var1.offhand) {
         if (var3.getItem() instanceof CigaretteItem) {
            return var3;
         }
      }

      for (ItemStack var5 : var1.items) {
         if (var5.getItem() instanceof CigaretteItem) {
            return var5;
         }
      }

      return ItemStack.EMPTY;
   }

   private static void tickLighter(ServerPlayer var0) {
      boolean var1 = var0.getMainHandItem().is((Item)FLPVItems.LIGHTER.get());
      boolean var2 = HOLDING.getOrDefault(var0.getUUID(), false);
      if (!var1 && var2) {
         stopLighting(var0);
      }

      if (var1) {
         HOLDING.put(var0.getUUID(), true);
      } else {
         HOLDING.remove(var0.getUUID());
      }

      Long var3 = LIGHTING.get(var0.getUUID());
      if (var3 != null) {
         long var4 = var0.serverLevel().getGameTime() - var3;
         if (var4 == 27L) {
            ItemStack var6 = findCigarette(var0);
            if (isLit(var0) && !isVaping(var0)) {
               var0.displayClientMessage(Component.literal("Вы уже курите"), true);
            } else if (var6.isEmpty()) {
               var0.displayClientMessage(Component.literal("У вас нет сигарет"), true);
            } else {
               SmokeKind var7 = ((CigaretteItem)var6.getItem()).kind;
               if (!var0.getAbilities().instabuild && !var7.pipe) {
                  var6.shrink(1);
               }

               boolean var8 = Tobacco.load(var0, var7);
               light(var0, var7);
               if (!var8) {
                  var0.displayClientMessage(Component.literal("Трубка без табака: один дым. Нужен табачный лист"), true);
               } else if (var7 == SmokeKind.JOINT) {
                  WeedNotes.info(var0, (Item)FLPVItems.JOINT.get(), "КОСЯК", "Зажми ПКМ: затяжка", "Тлеет 2 минуты");
               } else {
                  var0.displayClientMessage(Component.translatable("flpv.smoke.lit"), true);
               }
            }
         }

         if (var4 >= 56L) {
            stopLighting(var0);
         }
      }
   }

   private static boolean hasVape(ServerPlayer var0) {
      Inventory var1 = var0.getInventory();

      for (ItemStack var3 : var1.offhand) {
         if (var3.getItem() instanceof VapeItem) {
            return true;
         }
      }

      for (ItemStack var5 : var1.items) {
         if (var5.getItem() instanceof VapeItem) {
            return true;
         }
      }

      return false;
   }

   @SubscribeEvent
   public static void tick(PlayerTickEvent var0) {
      if (var0.phase == Phase.END && var0.player instanceof ServerPlayer var1) {
         tickLighter(var1);
         if (var1.tickCount % 10 == 0) {
            if (!LIT_KIND.isEmpty() && isVaping(var1) && !hasVape(var1)) {
               LIT_UNTIL.remove(var1.getUUID());
            }

            update(var1, var1.tickCount % 100 == 0);
         }
      }
   }

   @SubscribeEvent
   public static void death(LivingDeathEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         LIT_UNTIL.remove(var1.getUUID());
         LIT_KIND.remove(var1.getUUID());
         DRAGS.remove(var1.getUUID());
         Tobacco.forget(var1.getUUID());
         stopLighting(var1);
      }
   }

   @SubscribeEvent
   public static void logout(PlayerLoggedOutEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         LIT_UNTIL.remove(var1.getUUID());
         LIT_KIND.remove(var1.getUUID());
         DRAGS.remove(var1.getUUID());
         Tobacco.forget(var1.getUUID());
         LIGHTING.remove(var1.getUUID());
         HOLDING.remove(var1.getUUID());
         if (SENT.remove(var1.getUUID()) != null) {
            broadcast(var1, 0);
         }
      }
   }

   public static void testBurnOut(ServerPlayer var0) {
      LIT_UNTIL.remove(var0.getUUID());
   }

   public static void testSetLeft(ServerPlayer var0, long var1) {
      LIT_UNTIL.put(var0.getUUID(), var0.serverLevel().getGameTime() + var1);
   }

   public static void testReset() {
      LIT_UNTIL.clear();
      SENT.clear();
      LIGHTING.clear();
      HOLDING.clear();
   }

   public static void testTickLighter(ServerPlayer var0) {
      tickLighter(var0);
   }
}
