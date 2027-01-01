package ivf.forge.vehicle;

import ivf.physics.vehicle.FuelTank;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf"
)
public final class FuelPumps {
   private static final Map<String, FuelPumps.Connection> CONNECTIONS = new LinkedHashMap<>();
   static final double CONNECT_RANGE = 16.0;
   static final double KEEP_RANGE = 15.0;

   private FuelPumps() {
   }

   private static String key(Level level, BlockPos pos) {
      return level.dimension().location() + "|" + pos.asLong();
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void click(RightClickBlock event) {
      if (event.getHand() == InteractionHand.MAIN_HAND) {
         Player player = event.getEntity();
         Level level = event.getLevel();
         ItemStack held = player.getMainHandItem();
         BlockEntity block = level.getBlockEntity(event.getPos());
         if (block != null) {
            if (held.getItem() instanceof Jerrycan) {
               IFluidHandler tank = MtsCompat.fluidHandler(block);
               if (tank != null) {
                  event.setCanceled(true);
                  event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
                  if (!level.isClientSide) {
                     player.displayClientMessage(Jerrycan.exchange(held, tank, player.isShiftKeyDown(), MtsCompat.pump(block)), true);
                  }
               }
            } else if (held.isEmpty() && !level.isClientSide) {
               MtsCompat.Pump pump = MtsCompat.pump(block);
               if (pump != null) {
                  ServerLevel server = (ServerLevel)level;
                  String key = key(level, event.getPos());
                  if (CONNECTIONS.remove(key) != null) {
                     cancel(event);
                     player.displayClientMessage(Component.translatable("message.ivf.fuel_pump_disconnected"), true);
                  } else {
                     FluidStack inside = pump.tank().drain(1, FluidAction.SIMULATE);
                     if (!inside.isEmpty()) {
                        Vec3 centre = Vec3.atCenterOf(event.getPos());
                        Entity nearest = null;
                        double best = 16.0;

                        for (Entity e : server.getEntities(
                           (Entity)null,
                           new AABB(centre, centre).inflate(16.0),
                           ex -> ex instanceof ru.front.field.CometRig || ex instanceof HumveeEntity || ex instanceof Bmp2Entity || MtsCompat.vehicle(ex)
                        )) {
                           double d = e.position().distanceTo(centre);
                           if (d < best) {
                              best = d;
                              nearest = e;
                           }
                        }

                        if (nearest != null && !MtsCompat.vehicle(nearest)) {
                           cancel(event);
                           FuelTank tank = FuelService.tank(nearest);
                           String fluid = FuelService.name(inside.getFluid());
                           if (FuelService.potency(tank.spec().fuel(), fluid) <= 0.0) {
                              player.displayClientMessage(
                                 Component.translatable("message.ivf.fuel_wrong", new Object[]{FuelService.vehicleName(nearest), FuelService.displayName(fluid)}),
                                 true
                              );
                           } else if (tank.full()) {
                              player.displayClientMessage(
                                 Component.translatable(
                                    "message.ivf.fuel_full", new Object[]{FuelService.litres(tank.litres()), FuelService.litres(tank.capacity())}
                                 ),
                                 true
                              );
                           } else {
                              CONNECTIONS.put(key, new FuelPumps.Connection(level.dimension(), event.getPos().immutable(), nearest.getUUID(), player.getUUID()));
                              player.displayClientMessage(Component.translatable("message.ivf.fuel_pump_connected", new Object[]{FuelService.vehicleName(nearest)}), true);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static void cancel(RightClickBlock event) {
      event.setCanceled(true);
      event.setCancellationResult(InteractionResult.CONSUME);
   }

   @SubscribeEvent
   public static void tick(ServerTickEvent event) {
      if (event.phase == Phase.END && !CONNECTIONS.isEmpty()) {
         MinecraftServer server = event.getServer();
         Iterator<FuelPumps.Connection> it = CONNECTIONS.values().iterator();

         while (it.hasNext()) {
            FuelPumps.Connection c = it.next();
            Component end = pump(server, c);
            if (end != null) {
               it.remove();
               Player player = server.getPlayerList().getPlayer(c.player());
               if (player != null) {
                  player.displayClientMessage(end, true);
               }
            }
         }
      }
   }

   private static Component pump(MinecraftServer server, FuelPumps.Connection c) {
      MutableComponent gone = Component.translatable("message.ivf.fuel_pump_disconnected");
      ServerLevel level = server.getLevel(c.level());
      if (level != null && level.isLoaded(c.pump())) {
         MtsCompat.Pump pump = MtsCompat.pump(level.getBlockEntity(c.pump()));
         if (pump == null) {
            return gone;
         } else {
            Entity vehicle = level.getEntity(c.vehicle());
            if (FuelService.tank(vehicle) != null && !vehicle.isRemoved()) {
               return (Component)(vehicle.position().distanceTo(Vec3.atCenterOf(c.pump())) > 15.0
                  ? Component.translatable("message.ivf.fuel_pump_too_far")
                  : transfer(pump, vehicle, level.getGameTime() % 10L == 0L ? server.getPlayerList().getPlayer(c.player()) : null));
            } else {
               return gone;
            }
         }
      } else {
         return gone;
      }
   }

   public static Component transfer(MtsCompat.Pump pump, Entity vehicle, Player progress) {
      FuelTank tank = FuelService.tank(vehicle);
      FluidStack inside = pump.tank().drain(1, FluidAction.SIMULATE);
      double worth = inside.isEmpty() ? 0.0 : FuelService.potency(tank.spec().fuel(), FuelService.name(inside.getFluid()));
      double perLitre = FuelService.millibucketsPerLitre();
      if (!inside.isEmpty() && worth <= 0.0) {
         return Component.translatable(
            "message.ivf.fuel_wrong", new Object[]{FuelService.vehicleName(vehicle), FuelService.displayName(FuelService.name(inside.getFluid()))}
         );
      } else {
         int want = tank.full() ? 0 : (int)Math.min(pump.rate(), Math.ceil(tank.room() / worth * perLitre));
         FluidStack got = want <= 0 ? FluidStack.EMPTY : pump.tank().drain(new FluidStack(inside.getFluid(), want), FluidAction.EXECUTE);
         if (!got.isEmpty()) {
            pump.dispensed(got.getAmount());
            tank.fill(got.getAmount() / perLitre * worth);
            FuelService.changed(vehicle);
         }

         Object[] reading = new Object[]{FuelService.vehicleName(vehicle), FuelService.litres(tank.litres()), FuelService.litres(tank.capacity())};
         if (tank.full()) {
            return Component.translatable("message.ivf.fuel_pump_done", reading);
         } else if (!inside.isEmpty() && !got.isEmpty()) {
            if (progress != null) {
               progress.displayClientMessage(Component.translatable("message.ivf.fuel_level", reading), true);
            }

            return null;
         } else {
            return Component.translatable("message.ivf.fuel_pump_empty", reading);
         }
      }
   }

   public static boolean connected(Level level, BlockPos pos) {
      return CONNECTIONS.containsKey(key(level, pos));
   }

   private record Connection(ResourceKey<Level> level, BlockPos pump, UUID vehicle, UUID player) {
   }
}
