package com.flpv.diag;

import com.flpv.ivf.IvfFleet;
import com.flpv.server.perf.AsyncLog;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent.Open;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class DiagEvents {
   private static final ThreadMXBean THREADS = ManagementFactory.getThreadMXBean();
   private static final boolean CPU = THREADS.isCurrentThreadCpuTimeSupported();
   private static final Map<ResourceKey<Level>, String> DIMS = new HashMap<>();
   private static final Map<UUID, String> HANDS = new HashMap<>();

   private DiagEvents() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onStarted(ServerStartedEvent var0) {
      AsyncLog.install(var0.getServer());

      try {
         FLPVDiag.started(var0.getServer());
      } catch (Throwable var2) {
         DiagFaults.note("start", var2);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onStopping(ServerStoppingEvent var0) {
      try {
         FLPVDiag.stopping(var0.getServer());
      } catch (Throwable var2) {
         DiagFaults.note("stop", var2);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onStopped(ServerStoppedEvent var0) {
      try {
         FLPVDiag.stopped();
      } catch (Throwable var2) {
         DiagFaults.note("stop", var2);
      }

      AsyncLog.uninstall();
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onTickStart(ServerTickEvent var0) {
      if (var0.phase == Phase.START && FLPVDiag.on) {
         FLPVDiag.LOAD.tickStart(System.nanoTime());
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onTickEnd(ServerTickEvent var0) {
      if (var0.phase == Phase.END && FLPVDiag.on) {
         try {
            FLPVDiag.LOAD.tickEnd(System.nanoTime(), CPU ? THREADS.getCurrentThreadCpuTime() : -1L, FLPVDiag::minute);
            FLPVDiag.step();
         } catch (Throwable var2) {
            DiagFaults.note("tick", var2);
         }
      }
   }

   private static String dim(Level var0) {
      return DIMS.computeIfAbsent(var0.dimension(), var0x -> var0x.location().toString());
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onLevelStart(LevelTickEvent var0) {
      if (var0.phase == Phase.START && FLPVDiag.on && var0.level instanceof ServerLevel var1) {
         FLPVDiag.LOAD.dim = dim(var1);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onLevelEnd(LevelTickEvent var0) {
      if (var0.phase == Phase.END && FLPVDiag.on && var0.level instanceof ServerLevel) {
         FLPVDiag.LOAD.dim = null;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (FLPVDiag.on && var0.getEntity() instanceof ServerPlayer var1) {
         try {
            FLPVDiag.TRAIL.joined(var1.getUUID(), var1.getGameProfile().getName(), System.currentTimeMillis());
            if (FLPVDiag.crashes != null) {
               FLPVDiag.crashes.joined(var1.getUUID());
            }

            DiagNet.joined(var1);
         } catch (Throwable var3) {
            DiagFaults.note("login", var3);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onLogout(PlayerLoggedOutEvent var0) {
      if (FLPVDiag.on && var0.getEntity() instanceof ServerPlayer var1) {
         try {
            FLPVDiag.TRAIL.leaves(var1.getUUID(), var1.getGameProfile().getName(), System.currentTimeMillis());
            if (FLPVDiag.crashes != null) {
               FLPVDiag.crashes.left(var1.getUUID());
            }

            DiagNet.left(var1.getUUID());
            HANDS.remove(var1.getUUID());
         } catch (Throwable var3) {
            DiagFaults.note("logout", var3);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST,
      receiveCanceled = true
   )
   public static void onDeath(LivingDeathEvent var0) {
      if (FLPVDiag.on && var0.getEntity() instanceof ServerPlayer var1) {
         FLPVDiag.act(var1, (var0.isCanceled() ? "упал раненым: " : "умер: ") + var0.getSource().getMsgId());
      }
   }

   @SubscribeEvent
   public static void onRespawn(PlayerRespawnEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         FLPVDiag.act(var1, "возродился");
      }
   }

   @SubscribeEvent
   public static void onDimension(PlayerChangedDimensionEvent var0) {
      if (FLPVDiag.on && var0.getEntity() instanceof ServerPlayer var1) {
         FLPVDiag.act(var1, "перешёл в " + var0.getTo().location());
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onMount(EntityMountEvent var0) {
      if (FLPVDiag.on && !var0.getLevel().isClientSide && var0.getEntityMounting() instanceof ServerPlayer var1 && var0.getEntityBeingMounted() != null) {
         try {
            Entity var5 = var0.getEntityBeingMounted();
            Object var3 = IvfFleet.isIvfVehicle(var5) ? IvfFleet.modelId(var5) : null;
            FLPVDiag.act(var1, (var0.isMounting() ? "сел в " : "вышел из ") + (var3 == null ? BuiltInRegistries.ENTITY_TYPE.getKey(var5.getType()) : var3));
            if (!var0.isMounting()) {
               DiagWorld.leftVehicle(var5);
            }
         } catch (Throwable var4) {
            DiagFaults.note("mount", var4);
         }
      }
   }

   @SubscribeEvent
   public static void onWindow(Open var0) {
      if (FLPVDiag.on && var0.getEntity() instanceof ServerPlayer var1) {
         FLPVDiag.act(var1, "окно " + var0.getContainer().getClass().getSimpleName());
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onBlock(RightClickBlock var0) {
      if (FLPVDiag.on && var0.getEntity() instanceof ServerPlayer var1 && var0.getHand() == InteractionHand.MAIN_HAND) {
         ResourceLocation var3 = BuiltInRegistries.BLOCK.getKey(var1.level().getBlockState(var0.getPos()).getBlock());
         if (!var3.getNamespace().equals("minecraft")) {
            FLPVDiag.act(var1, "ПКМ " + var3);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onEntity(EntityInteract var0) {
      if (FLPVDiag.on && var0.getEntity() instanceof ServerPlayer var1 && var0.getHand() == InteractionHand.MAIN_HAND) {
         ResourceLocation var3 = BuiltInRegistries.ENTITY_TYPE.getKey(var0.getTarget().getType());
         if (!var3.getNamespace().equals("minecraft")) {
            FLPVDiag.act(var1, "ПКМ " + var3);
         }
      }
   }

   @SubscribeEvent
   public static void onHand(LivingEquipmentChangeEvent var0) {
      if (FLPVDiag.on && var0.getSlot() == EquipmentSlot.MAINHAND && var0.getEntity() instanceof ServerPlayer var1) {
         try {
            ItemStack var7 = var0.getTo();
            CompoundTag var3 = var7.getTag();
            String var4 = var3 == null ? "" : var3.getString("GunId");
            if (var4.isEmpty()) {
               ResourceLocation var5 = BuiltInRegistries.ITEM.getKey(var7.getItem());
               var4 = var5.getNamespace().equals("minecraft") ? "" : var5.toString();
            } else if (var3.contains("FlpvSkin")) {
               var4 = var4 + " скин " + var3.getString("FlpvSkin");
            }

            if (var4.equals(HANDS.put(var1.getUUID(), var4)) || var4.isEmpty()) {
               return;
            }

            FLPVDiag.act(var1, "в руках " + var4);
         } catch (Throwable var6) {
            DiagFaults.note("hand", var6);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onBlast(Detonate var0) {
      if (FLPVDiag.on && var0.getLevel() instanceof ServerLevel var1) {
         try {
            Vec3 var6 = var0.getExplosion().getPosition();

            for (ServerPlayer var4 : var1.players()) {
               if (var4.distanceToSqr(var6) < 9216.0) {
                  FLPVDiag.act(var4, "взрыв рядом");
               }
            }
         } catch (Throwable var5) {
            DiagFaults.note("blast", var5);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onCommand(CommandEvent var0) {
      if (FLPVDiag.on) {
         try {
            CommandSourceStack var1 = (CommandSourceStack)var0.getParseResults().getContext().getSource();
            String var2 = var0.getParseResults().getReader().getString();
            if (var1.getEntity() instanceof ServerPlayer var3) {
               int var7 = var2.indexOf(32);
               FLPVDiag.act(var3, "команда " + (var7 < 0 ? var2 : var2.substring(0, var7)));
            }

            DiagCommands var6 = FLPVDiag.commands;
            if (var6 == null || !var1.hasPermission(2)) {
               return;
            }

            String var8 = var6.accept(var1.getTextName(), var2, System.currentTimeMillis());
            if (var8 != null) {
               FLPVDiag.io(() -> var6.append(var8));
            }
         } catch (Throwable var5) {
            DiagFaults.note("command", var5);
         }
      }
   }
}
