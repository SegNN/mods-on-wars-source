package com.flpv.couple;

import com.flpv.compat.FLPVBusyGuard;
import com.flpv.data.FLPVTeam;
import com.flpv.knock.FLPVKnockState;
import com.flpv.kpk.FLPVKpkState;
import com.flpv.kpz.FLPVExecution;
import com.flpv.kpz.FLPVKpz;
import com.flpv.look.FLPVLook;
import com.flpv.network.FLPVAppS2CPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVAreas;
import com.flpv.server.FLPVCapture;
import com.flpv.server.FLPVSpawnZone;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVZones;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.combat.FLPVFriendlyFire;
import com.flpv.server.combat.PvPManager;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.StartTracking;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVCarry {
   private static final Map<UUID, FLPVCarry.Run> BY = new ConcurrentHashMap<>();
   private static final Map<UUID, Vec3> PLACE = new ConcurrentHashMap<>();
   private static final double[][] AROUND = new double[][]{
      {0.35, 0.75}, {0.0, 0.9}, {0.85, 0.3}, {-0.35, 0.75}, {-0.85, 0.3}, {0.9, -0.3}, {-0.9, -0.3}, {0.0, -0.9}
   };
   private static final double TELEPORT = 6.0;

   private FLPVCarry() {
   }

   public static boolean busy(UUID var0) {
      return !BY.isEmpty() && var0 != null && BY.containsKey(var0);
   }

   public static boolean carries(UUID var0) {
      FLPVCarry.Run var1 = var0 == null ? null : BY.get(var0);
      return var1 != null && var1.man.getUUID().equals(var0);
   }

   public static boolean carried(UUID var0) {
      FLPVCarry.Run var1 = var0 == null ? null : BY.get(var0);
      return var1 != null && var1.woman.getUUID().equals(var0);
   }

   public static boolean together(Entity var0, Entity var1) {
      if (!BY.isEmpty() && var0 != null && var1 != null) {
         FLPVCarry.Run var2 = BY.get(var0.getUUID());
         return var2 != null && (var2.man == var0 && var2.woman == var1 || var2.man == var1 && var2.woman == var0);
      } else {
         return false;
      }
   }

   public static boolean rides(Entity var0, Entity var1) {
      FLPVCarry.Run var2 = BY.isEmpty() ? null : BY.get(var0.getUUID());
      return var2 != null && var2.woman == var0 && var2.man == var1;
   }

   public static Vec3 takePlace(Entity var0) {
      return PLACE.isEmpty() ? null : PLACE.remove(var0.getUUID());
   }

   static void clear() {
      BY.clear();
      PLACE.clear();
   }

   static String unfit(ServerPlayer var0, boolean var1) {
      String var2 = tied(var0);
      if (var2 == null) {
         return unsafe(var0);
      } else {
         return var1 ? Character.toUpperCase(var2.charAt(0)) + var2.substring(1) : FLPVCouples.name(var0) + ": " + var2;
      }
   }

   private static String tied(ServerPlayer var0) {
      if (!var0.isAlive() || var0.isSpectator() || FLPVKnockState.isKnocked(var0.getUUID()) || var0.isSleeping()) {
         return "сейчас нельзя.";
      } else if (FLPVKpz.isCuffed(var0.getUUID()) || FLPVKpz.isJailed(var0.getUUID())) {
         return "в наручниках нельзя.";
      } else if (FLPVExecution.active(var0.getUUID()) || busy(var0.getUUID()) || FLPVHugs.busy(var0.getUUID())) {
         return "сейчас нельзя.";
      } else if (var0.isPassenger() || var0.isVehicle()) {
         return "не в технике.";
      } else if (var0.isInWater()) {
         return "не в воде.";
      } else if (FLPVKpkState.isOpen(var0.getUUID())) {
         return "сначала нужно убрать планшет.";
      } else {
         return FLPVKpkState.handsFree(var0) && !FLPVBusyGuard.busy(var0) ? null : "нужны свободные руки.";
      }
   }

   static String unsafe(ServerPlayer var0) {
      if (PvPManager.isInCombat(var0.getUUID())) {
         return "В бою нельзя: подождите минуту.";
      } else {
         if (var0.level().dimension() == Level.OVERWORLD && FLPVCapture.phase(System.currentTimeMillis()).fighting()) {
            double[] var1 = FLPVCapture.activeArea();
            if (var1 != null && var0.getX() >= var1[0] && var0.getX() <= var1[2] && var0.getZ() >= var1[1] && var0.getZ() <= var1[3]
               || FLPVCapture.inAnyPoint(var0.getX(), var0.getZ())) {
               return "Здесь идёт бой за квадрат.";
            }
         }

         return foreign(var0, var0.getX(), var0.getY(), var0.getZ()) ? "В чужой зоне нельзя." : null;
      }
   }

   private static boolean foreign(ServerPlayer var0, double var1, double var3, double var5) {
      List<FLPVAreas.Area> var7 = FLPVAreas.allAt(var0.level().dimension().location().toString(), var1, var3, var5);
      if (var7.isEmpty()) {
         return false;
      } else {
         FLPVOrgs.Org var8 = FLPVOrgs.of(var0.getUUID());
         boolean var9 = var8 != null && var8.isPmc();
         FLPVTeam var10 = FLPVTeams.teamOf(var0);
         if (!var9 && !var10.isPlayable()) {
            return false;
         } else {
            String var11 = var9 ? "" : FLPVAreas.teamId(var10);

            for (FLPVAreas.Area var13 : var7) {
               if (FLPVAreas.isPmcArea(var13) ? FLPVAreas.closedForPmc(var0, var13) : !var11.equals(var13.team)) {
                  return true;
               }
            }

            return false;
         }
      }
   }

   private static boolean friends(ServerPlayer var0, ServerPlayer var1) {
      return FLPVFriendlyFire.sameFaction(var0, var1)
         ? true
         : FLPVCouples.couple(var0.getUUID(), var1.getUUID())
            && (
               FLPVSpawnZone.neutralAt(var0.level(), var0.getX(), var0.getY(), var0.getZ())
                  || !FLPVFriendlyFire.hostile(var0.getUUID(), var1.getUUID())
            );
   }

   private static boolean hiding(ServerPlayer var0) {
      return FLPVZones.hidingZoneAt(var0.level().dimension().location().toString(), var0.getX(), var0.getY(), var0.getZ());
   }

   private static String refusal(ServerPlayer var0, ServerPlayer var1, boolean var2) {
      CoupleConfig.Data var3 = CoupleConfig.get();
      if (!var3.enabled) {
         return "Сейчас это отключено.";
      } else if (var0 == var1) {
         return "Себя на руки не взять.";
      } else if (!FLPVLook.female(var1)) {
         return "На руки можно взять только персонажа-женщину.";
      } else if (FLPVCouples.closed(var1.getUUID())) {
         return FLPVCouples.name(var1) + " не хочет на руки.";
      } else if (var0.level() == var1.level() && !(var0.distanceToSqr(var1) > var3.carryReach * var3.carryReach) && var0.hasLineOfSight(var1)) {
         String var4 = unfit(var0, !var2);
         if (var4 == null) {
            var4 = unfit(var1, false);
         }

         if (var4 != null) {
            return var4;
         } else if (!hiding(var0) && !hiding(var1)) {
            return friends(var0, var1) ? null : "Только со своей стороны.";
         } else {
            return "Здесь игроки не видят друг друга.";
         }
      } else {
         return "Подойдите ближе.";
      }
   }

   static String ask(ServerPlayer var0, ServerPlayer var1) {
      if (busy(var0.getUUID())) {
         stop(var0.getUUID(), "");
         return null;
      } else {
         String var2 = refusal(var0, var1, false);
         if (var2 != null) {
            return var2;
         } else if (FLPVCouples.couple(var0.getUUID(), var1.getUUID())) {
            return start(var0, var1, false);
         } else {
            var2 = FLPVCouples.tooSoon(var0, var1, 33);
            if (var2 != null) {
               return var2;
            } else {
               FLPVCouples.offer(var0, var1, 33, 0, "хочет взять вас на руки");
               FLPVCouples.say(var0, "§6[Пара] §fВы спросили игрока §e" + FLPVCouples.name(var1) + "§f. Ответ ждём " + CoupleConfig.get().askSeconds + " с.");
               return null;
            }
         }
      }
   }

   static String start(ServerPlayer var0, ServerPlayer var1, boolean var2) {
      String var3 = refusal(var0, var1, var2);
      if (var3 != null) {
         return var3;
      } else {
         for (ServerPlayer var7 : new ServerPlayer[]{var0, var1}) {
            if (var7.containerMenu != var7.inventoryMenu) {
               var7.closeContainer();
            }

            var7.setSprinting(false);
         }

         FLPVCarry.Run var8 = new FLPVCarry.Run(var0, var1);
         BY.put(var0.getUUID(), var8);
         BY.put(var1.getUUID(), var8);
         FLPVAppS2CPacket var9 = carryPacket(var8);
         FLPVNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> var0), var9);
         if (var1.connection != null) {
            FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var1), var9);
         }

         var8.own = true;
         boolean var10 = var1.startRiding(var0, true);
         var8.own = false;
         if (!var10) {
            conclude(var8, "");
            PLACE.remove(var1.getUUID());
            return "Сейчас не получается.";
         } else {
            passengers(var8, new int[]{var1.getId()});
            var0.displayClientMessage(Component.literal("§7SHIFT: §fпоставить на землю"), true);
            var1.displayClientMessage(Component.literal("§7SHIFT: §fслезть с рук"), true);
            FLPVActionLog.log(FLPVCouples.name(var0), FLPVCouples.name(var1), "взял на руки");
            return null;
         }
      }
   }

   private static void passengers(FLPVCarry.Run var0, int[] var1) {
      FriendlyByteBuf var2 = new FriendlyByteBuf(Unpooled.buffer());
      var2.writeVarInt(var0.man.getId());
      var2.writeVarIntArray(var1);
      ClientboundSetPassengersPacket var3 = new ClientboundSetPassengersPacket(var2);
      if (var0.man.connection != null) {
         var0.man.connection.send(var3);
      }

      if (var0.woman.connection != null) {
         var0.woman.connection.send(var3);
      }
   }

   public static void stop(UUID var0, String var1) {
      FLPVCarry.Run var2 = BY.get(var0);
      if (var2 != null) {
         end(var2, var1);
      }
   }

   private static void end(FLPVCarry.Run var0, String var1) {
      var0.own = true;
      conclude(var0, var1);
      var0.woman.setShiftKeyDown(false);
      if (var0.woman.getVehicle() == var0.man) {
         var0.woman.stopRiding();
      }

      PLACE.remove(var0.woman.getUUID());
      var0.woman.fallDistance = 0.0F;
   }

   private static void conclude(FLPVCarry.Run var0, String var1) {
      BY.remove(var0.man.getUUID(), var0);
      BY.remove(var0.woman.getUUID(), var0);
      Vec3 var2 = place(var0);
      PLACE.put(var0.woman.getUUID(), var2);
      FLPVAppS2CPacket var3 = packet(4, var1x -> {
         var1x.writeVarInt(var0.man.getId());
         var1x.writeVarInt(var0.woman.getId());
      });
      FLPVNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> var0.man), var3);
      if (var0.woman.connection != null) {
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0.woman), var3);
      }

      passengers(var0, new int[0]);

      for (ServerPlayer var7 : new ServerPlayer[]{var0.man, var0.woman}) {
         var7.displayClientMessage(Component.literal(var1.isEmpty() ? "" : "§c" + var1), true);
      }
   }

   private static Vec3 place(FLPVCarry.Run var0) {
      ServerPlayer var1 = var0.man;
      ServerPlayer var2 = var0.woman;
      Vec3 var3 = var1.position();
      if (var1.level() == var2.level() && !(var3.distanceToSqr(var0.last) > 36.0)) {
         if (!foreign(var2, var3.x, var3.y, var3.z) && !hiding(var1)) {
            double var4 = Math.toRadians(var1.getYRot());
            double var6 = Math.sin(var4);
            double var8 = Math.cos(var4);
            Vec3 var10 = var3.add(0.0, 1.2, 0.0);

            for (double[] var14 : AROUND) {
               double var15 = var3.x - var8 * var14[0] - var6 * var14[1];
               double var17 = var3.z - var6 * var14[0] + var8 * var14[1];

               for (double var22 : new double[]{1.0, 0.0}) {
                  AABB var24 = var2.getDimensions(Pose.STANDING).makeBoundingBox(var15, var3.y + var22, var17).deflate(1.0E-4);
                  if (var2.level().noCollision(var2, var24)) {
                     double var25 = -(1.0 + var22);
                     double var27 = Shapes.collide(Axis.Y, var24, var2.level().getBlockCollisions(var2, var24.expandTowards(0.0, var25, 0.0)), var25);
                     if (!(var27 <= var25 + 1.0E-6)) {
                        Vec3 var29 = new Vec3(var15, var3.y + var22 + var27 + 1.0E-4, var17);
                        var24 = var24.move(0.0, var27, 0.0);
                        if (!var2.level().containsAnyLiquid(var24)
                           && !foreign(var2, var29.x, var29.y, var29.z)
                           && var2.level().clip(new ClipContext(var10, var29.add(0.0, 1.0, 0.0), Block.COLLIDER, Fluid.NONE, var1)).getType()
                              == Type.MISS) {
                           return var29;
                        }
                     }
                  }
               }
            }

            return var3;
         } else {
            return var0.allowed;
         }
      } else {
         return var0.last;
      }
   }

   static void tick(MinecraftServer var0) {
      if (!BY.isEmpty()) {
         for (FLPVCarry.Run var2 : new ArrayList<>(BY.values())) {
            if (BY.containsKey(var2.man.getUUID()) && var2.age != var0.getTickCount()) {
               var2.age = var0.getTickCount();
               String var3 = broken(var2, var2.age % 5 == 0);
               if (var3 != null) {
                  end(var2, var3);
               } else {
                  var2.last = var2.man.position();
               }
            }
         }
      }
   }

   private static String broken(FLPVCarry.Run var0, boolean var1) {
      ServerPlayer var2 = var0.man;
      ServerPlayer var3 = var0.woman;
      if (var0.ending != null) {
         return var0.ending;
      } else if (var2.isRemoved()
         || var3.isRemoved()
         || !var2.isAlive()
         || !var3.isAlive()
         || var2.isSpectator()
         || var3.isSpectator()
         || var3.getVehicle() != var2
         || var2.isPassenger()) {
         return "";
      } else if (var2.level() != var3.level() || var2.position().distanceToSqr(var0.last) > 36.0) {
         return "";
      } else if (var2.isInWater()) {
         return "В воде на руках не нести.";
      } else if (FLPVKpkState.handsFree(var2) && var3.getMainHandItem().isEmpty() && var3.getOffhandItem().isEmpty()) {
         for (ServerPlayer var7 : new ServerPlayer[]{var2, var3}) {
            UUID var8 = var7.getUUID();
            if (FLPVKnockState.isKnocked(var8) || FLPVKpz.isCuffed(var8) || FLPVKpz.isJailed(var8)) {
               return "";
            }

            if (var7.isSprinting()) {
               var7.setSprinting(false);
            }
         }

         if (hiding(var2)) {
            return "Здесь игроки не видят друг друга.";
         } else if (!var1) {
            return null;
         } else {
            String var9 = unsafe(var2);
            if (var9 == null) {
               var9 = unsafe(var3);
            }

            if (var9 == null && !friends(var2, var3)) {
               var9 = "Дальше на руках нельзя.";
            }

            if (var9 == null) {
               var0.allowed = var2.position();
            }

            return var9;
         }
      } else {
         return "";
      }
   }

   static FLPVAppS2CPacket packet(int var0, Consumer<FriendlyByteBuf> var1) {
      FriendlyByteBuf var2 = new FriendlyByteBuf(Unpooled.buffer());
      var1.accept(var2);
      byte[] var3 = new byte[var2.readableBytes()];
      var2.readBytes(var3);
      return new FLPVAppS2CPacket("couple", var0, var3);
   }

   private static FLPVAppS2CPacket carryPacket(FLPVCarry.Run var0) {
      return packet(3, var1 -> {
         var1.writeVarInt(var0.man.getId());
         var1.writeVarInt(var0.woman.getId());
         var1.writeVarInt((int)Math.min(600000L, System.currentTimeMillis() - var0.began));
         var1.writeFloat((float)var0.from.x);
         var1.writeFloat((float)var0.from.y);
         var1.writeFloat((float)var0.from.z);
         var1.writeFloat(var0.yaw);
         var1.writeFloat((float)CoupleConfig.get().carrySpeed);
      });
   }

   @SubscribeEvent
   public static void onTrack(StartTracking var0) {
      if (!BY.isEmpty() && var0.getTarget() instanceof ServerPlayer var1 && var0.getEntity() instanceof ServerPlayer var2 && var2.connection != null) {
         FLPVCarry.Run var5 = BY.get(var1.getUUID());
         if (var5 != null && var5.man == var1) {
            FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var2), carryPacket(var5));
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onMount(EntityMountEvent var0) {
      if (!BY.isEmpty() && !var0.getLevel().isClientSide && var0.getEntityMounting() instanceof ServerPlayer var1) {
         FLPVCarry.Run var3 = BY.get(var1.getUUID());
         if (var3 != null && !var3.own) {
            if (var0.isMounting()) {
               var0.setCanceled(true);
            } else if (var1 == var3.woman) {
               var3.own = true;
               conclude(var3, "");
               var1.fallDistance = 0.0F;
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onLogout(PlayerLoggedOutEvent var0) {
      stop(var0.getEntity().getUUID(), "");
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onHurt(LivingHurtEvent var0) {
      if (!BY.isEmpty() && !(var0.getAmount() <= 0.0F) && var0.getEntity() instanceof ServerPlayer var1) {
         FLPVCarry.Run var3 = BY.get(var1.getUUID());
         if (var3 != null) {
            var3.ending = "";
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onAttack(LivingAttackEvent var0) {
      if (!BY.isEmpty()) {
         DamageSource var1 = var0.getSource();
         if (var1.getEntity() instanceof Player var2 && busy(var2.getUUID()) && var1.getDirectEntity() == var2) {
            var0.setCanceled(true);
         } else if (var0.getEntity() instanceof ServerPlayer var3
            && carried(var3.getUUID())
            && (
               var1.is(DamageTypes.IN_WALL)
                  || var1.is(DamageTypes.CRAMMING)
                  || var1.is(DamageTypes.FALL)
                  || var1.is(DamageTypes.FLY_INTO_WALL)
            )) {
            var0.setCanceled(true);
         }
      }
   }

   private static boolean bound(Player var0) {
      return var0 instanceof ServerPlayer && busy(var0.getUUID());
   }

   public static boolean opens(BlockState var0) {
      return var0.is(BlockTags.DOORS)
         || var0.is(BlockTags.FENCE_GATES)
         || var0.is(BlockTags.TRAPDOORS)
         || var0.is(BlockTags.BUTTONS);
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void hit(AttackEntityEvent var0) {
      if (bound(var0.getEntity())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void pickup(EntityItemPickupEvent var0) {
      if (bound(var0.getEntity())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void toss(ItemTossEvent var0) {
      if (bound(var0.getPlayer())) {
         ItemStack var1 = var0.getEntity().getItem();
         var0.getPlayer().getInventory().add(var1);
         if (var1.isEmpty()) {
            var0.setCanceled(true);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void useBlock(RightClickBlock var0) {
      if (bound(var0.getEntity())) {
         BlockPos var1 = var0.getPos();
         if (!carries(var0.getEntity().getUUID()) || !opens(var0.getLevel().getBlockState(var1))) {
            var0.setCanceled(true);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void useItem(RightClickItem var0) {
      if (bound(var0.getEntity())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void useEntity(EntityInteract var0) {
      if (bound(var0.getEntity())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void useEntityAt(EntityInteractSpecific var0) {
      if (bound(var0.getEntity())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void hitBlock(LeftClickBlock var0) {
      if (bound(var0.getEntity())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void breakBlock(BreakEvent var0) {
      if (bound(var0.getPlayer())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void placeBlock(EntityPlaceEvent var0) {
      if (var0.getEntity() instanceof Player var1 && bound(var1)) {
         var0.setCanceled(true);
      }
   }

   private static final class Run {
      final ServerPlayer man;
      final ServerPlayer woman;
      final long began = System.currentTimeMillis();
      final Vec3 from;
      final float yaw;
      Vec3 last;
      Vec3 allowed;
      boolean own;
      String ending;
      int age;

      Run(ServerPlayer var1, ServerPlayer var2) {
         this.man = var1;
         this.woman = var2;
         this.from = var2.position().subtract(var1.position());
         this.yaw = var2.yBodyRot;
         this.last = this.allowed = var1.position();
      }
   }
}
