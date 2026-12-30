package ivf.forge.vehicle;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@EventBusSubscriber(
   modid = "ivf"
)
public final class RiderKnockdown {
   private static final Logger LOG = LogManager.getLogger("ivf");
   public static final int TICKS = 100;
   public static final double SLOW_SPEED = 5.0;
   public static final double FAST_SPEED = 14.0;
   public static final double MAX_DRIFT = 12.0;
   private static final Map<UUID, RiderKnockdown.Down> DOWN = new HashMap<>();
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("ivf", "knockdown"), () -> "1", "1"::equals, "1"::equals
   );
   public static Consumer<RiderKnockdown.Start> clientStart = s -> {};
   public static Consumer<RiderKnockdown.End> clientEnd = e -> {};
   public static final double BAIL_SPEED = 5.0;
   public static final double BAIL_TELEPORT = 60.0;
   private static final Map<UUID, Vec3> BAIL = new HashMap<>();
   private static boolean probed;
   private static Constructor<?> packetConstructor;
   private static Method register;
   private static Method startApi;
   private static Method stopApi;
   private static Field downedMap;

   public static float damage(double speed) {
      double t = Math.max(0.0, Math.min(1.0, (speed - 5.0) / 9.0));
      return (float)(Math.round((2.0 + 2.0 * t) * 2.0) / 2.0);
   }

   private RiderKnockdown() {
   }

   public static void register() {
      CHANNEL.registerMessage(0, RiderKnockdown.Start.class, (s, b) -> {
         b.writeVarInt(s.entity());
         b.writeVarInt(s.ticks());
         b.writeBoolean(s.ragdoll());
      }, b -> new RiderKnockdown.Start(b.readVarInt(), b.readVarInt(), b.readBoolean()), (s, context) -> {
         Context c = (Context)context.get();
         c.enqueueWork(() -> clientStart.accept(s));
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      CHANNEL.registerMessage(1, RiderKnockdown.End.class, (e, b) -> {
         b.writeVarInt(e.entity());
         b.writeDouble(e.x());
         b.writeDouble(e.y());
         b.writeDouble(e.z());
         b.writeBoolean(e.dead());
      }, b -> new RiderKnockdown.End(b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble(), b.readBoolean()), (e, context) -> {
         Context c = (Context)context.get();
         c.enqueueWork(() -> clientEnd.accept(e));
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      CHANNEL.registerMessage(2, RiderKnockdown.Torso.class, (t, b) -> {
         b.writeDouble(t.x());
         b.writeDouble(t.y());
         b.writeDouble(t.z());
      }, b -> new RiderKnockdown.Torso(b.readDouble(), b.readDouble(), b.readDouble()), (t, context) -> {
         Context c = (Context)context.get();
         c.enqueueWork(() -> torso(c.getSender(), t));
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
   }

   public static boolean isDown(Player player) {
      return player != null && DOWN.containsKey(player.getUUID());
   }

   public static boolean knock(ServerPlayer player, Vec3 velocity, double speed) {
      if (player != null && !player.isSpectator() && player.isAlive() && !DOWN.containsKey(player.getUUID())) {
         Vec3 at = player.position();
         float yaw = player.getYRot();
         player.stopRiding();
         player.hurt(player.damageSources().flyIntoWall(), damage(speed));
         if (!player.isDeadOrDying() && !downedByRevive(player)) {
            boolean ragdoll = startRagdoll(player, at, yaw, velocity);
            if (!ragdoll) {
               player.setDeltaMovement(velocity.scale(0.05));
               player.hurtMarked = true;
            } else {
               player.setDeltaMovement(Vec3.ZERO);
            }

            DOWN.put(player.getUUID(), new RiderKnockdown.Down(player.level().getGameTime() + 100L, player.position(), ragdoll));
            send(player, new RiderKnockdown.Start(player.getId(), 100, ragdoll));
            return true;
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   private static void torso(ServerPlayer player, RiderKnockdown.Torso t) {
      if (player != null) {
         RiderKnockdown.Down down = DOWN.get(player.getUUID());
         if (down != null && Double.isFinite(t.x() + t.y() + t.z())) {
            Vec3 p = new Vec3(t.x(), t.y(), t.z());
            if (p.distanceTo(down.start) <= 12.0) {
               down.torso = p;
            }
         }
      }
   }

   public static void bailedOut(Entity vehicle, Entity passenger) {
      if (passenger instanceof ServerPlayer p
         && vehicle != null
         && !vehicle.level().isClientSide
         && !vehicle.isRemoved()
         && !p.isSpectator()
         && p.isAlive()
         && !DOWN.containsKey(p.getUUID())) {
         Vec3 v = vehicle.position().subtract(vehicle.xo, vehicle.yo, vehicle.zo).scale(20.0);
         double speed = v.horizontalDistance();
         if (!(speed < 5.0) && !(speed > 60.0)) {
            BAIL.put(p.getUUID(), new Vec3(v.x * 0.8, Math.max(0.0, v.y) * 0.8 + 1.5, v.z * 0.8));
         }
      }
   }

   public static boolean bailPending(Player player) {
      return player != null && BAIL.containsKey(player.getUUID());
   }

   @SubscribeEvent
   public static void tick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         MinecraftServer server = event.getServer();
         if (!BAIL.isEmpty()) {
            HashMap<UUID, Vec3> bails = new HashMap<>(BAIL);
            BAIL.clear();
            bails.forEach((id, velocity) -> {
               ServerPlayer playerx = server.getPlayerList().getPlayer(id);
               if (playerx != null && !playerx.isPassenger()) {
                  knock(playerx, velocity, velocity.horizontalDistance() / 0.8);
               }
            });
         }

         if (!DOWN.isEmpty()) {
            Iterator<Entry<UUID, RiderKnockdown.Down>> it = DOWN.entrySet().iterator();

            while (it.hasNext()) {
               Entry<UUID, RiderKnockdown.Down> entry = it.next();
               RiderKnockdown.Down down = entry.getValue();
               ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
               if (player == null) {
                  it.remove();
               } else if (!player.isAlive()) {
                  it.remove();
                  end(player, down, true);
               } else {
                  player.fallDistance = 0.0F;
                  if (down.ragdoll) {
                     Vec3 v = player.getDeltaMovement();
                     player.setDeltaMovement(0.0, Math.min(0.0, v.y), 0.0);
                  }

                  if (player.level().getGameTime() >= down.until) {
                     it.remove();
                     end(player, down, false);
                  }
               }
            }
         }
      }
   }

   private static void end(ServerPlayer player, RiderKnockdown.Down down, boolean dead) {
      if (down.ragdoll && !dead) {
         stopRagdoll(player.getId());
      }

      if (!dead && down.ragdoll) {
         Vec3 target = down.torso.add(0.0, -0.35, 0.0);
         AABB box = player.getBoundingBox().move(target.subtract(player.position()));
         if (target.distanceTo(down.start) <= 12.0 && player.level().noCollision(player, box)) {
            player.teleportTo(target.x, target.y, target.z);
         } else if (player.level().noCollision(player, box.move(0.0, 0.6, 0.0))) {
            player.teleportTo(target.x, target.y + 0.6, target.z);
         }
      }

      player.fallDistance = 0.0F;
      send(player, new RiderKnockdown.End(player.getId(), player.getX(), player.getY(), player.getZ(), dead));
   }

   private static void send(ServerPlayer player, Object message) {
      if (player.connection != null && player.connection.connection != null && player.connection.connection.channel() != null) {
         try {
            CHANNEL.send(PacketDistributor.DIMENSION.with(() -> player.level().dimension()), message);
         } catch (RuntimeException var3) {
            LOG.warn("IVF: knockdown packet not sent: {}", var3.toString());
         }
      }
   }

   @SubscribeEvent
   public static void fall(LivingFallEvent event) {
      if (event.getEntity() instanceof Player p && isDown(p)) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void mount(EntityMountEvent event) {
      if (event.isMounting() && event.getEntityMounting() instanceof Player p && isDown(p)) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void use(RightClickItem event) {
      if (isDown(event.getEntity()) && event.isCancelable()) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void useOn(RightClickBlock event) {
      if (isDown(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void useEntity(EntityInteract event) {
      if (isDown(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void attack(AttackEntityEvent event) {
      if (isDown(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void died(LivingDeathEvent event) {
      if (event.getEntity() instanceof ServerPlayer p) {
         RiderKnockdown.Down down = DOWN.remove(p.getUUID());
         if (down != null) {
            end(p, down, true);
         }
      }
   }

   @SubscribeEvent
   public static void loggedOut(PlayerLoggedOutEvent event) {
      RiderKnockdown.Down down = DOWN.remove(event.getEntity().getUUID());
      if (down != null && down.ragdoll) {
         stopRagdoll(event.getEntity().getId());
      }
   }

   @SubscribeEvent
   public static void stopping(ServerStoppingEvent event) {
      DOWN.clear();
   }

   private static synchronized void probe() {
      if (!probed) {
         probed = true;
         if (ModList.get().isLoaded("ragdollified")) {
            try {
               Class<?> packet = Class.forName("com.raiiiden.ragdollified.network.RagdollSpawnPacket");
               Class<?> sync = Class.forName("com.raiiiden.ragdollified.server.ServerRagdollSyncManager");
               Class<ItemStack> stack = ItemStack.class;
               packetConstructor = packet.getConstructor(
                  int.class,
                  boolean.class,
                  String.class,
                  float.class,
                  String.class,
                  String.class,
                  double.class,
                  double.class,
                  double.class,
                  float.class,
                  float.class,
                  double.class,
                  double.class,
                  double.class,
                  boolean.class,
                  stack,
                  stack,
                  stack,
                  stack
               );
               register = sync.getMethod("register", LivingEntity.class, packet, int.class);
            } catch (LinkageError | ReflectiveOperationException var5) {
               LOG.warn("IVF: Ragdollified spawn packet not found, thrown riders drop without a throw: {}", var5.toString());
               packetConstructor = null;
               register = null;
            }

            try {
               Class<?> api = Class.forName("com.raiiiden.ragdollified.api.RagdollifiedServerApi");
               startApi = api.getMethod("startPlayerRagdoll", ServerPlayer.class, Vec3.class, float.class, float.class, int.class);
               stopApi = api.getMethod("stopRagdoll", int.class);
            } catch (LinkageError | ReflectiveOperationException var4) {
               LOG.warn("IVF: Ragdollified server API not found: {}", var4.toString());
            }

            if (ModList.get().isLoaded("ragdollifiedpr")) {
               try {
                  downedMap = Class.forName("com.raiiiden.ragdollifiedpr.DownedManager").getDeclaredField("DOWNED");
                  downedMap.setAccessible(true);
               } catch (LinkageError | RuntimeException | ReflectiveOperationException var3) {
                  downedMap = null;
               }
            }
         }
      }
   }

   private static boolean startRagdoll(ServerPlayer player, Vec3 at, float yaw, Vec3 velocity) {
      probe();
      int lifetime = 140;
      if (packetConstructor != null && register != null) {
         try {
            Object packet = packetConstructor.newInstance(
               player.getId(),
               true,
               EntityType.getKey(player.getType()).toString(),
               1.0F,
               player.getUUID().toString(),
               player.getName().getString(),
               at.x,
               at.y + 0.1,
               at.z,
               yaw,
               0.0F,
               velocity.x,
               velocity.y,
               velocity.z,
               player.getPose() == Pose.SWIMMING,
               player.getItemBySlot(EquipmentSlot.HEAD).copy(),
               player.getItemBySlot(EquipmentSlot.CHEST).copy(),
               player.getItemBySlot(EquipmentSlot.LEGS).copy(),
               player.getItemBySlot(EquipmentSlot.FEET).copy()
            );
            register.invoke(null, player, packet, lifetime);
            return true;
         } catch (RuntimeException | ReflectiveOperationException var7) {
            LOG.warn("IVF: Ragdollified spawn packet failed: {}", var7.toString());
            packetConstructor = null;
         }
      }

      if (startApi != null) {
         try {
            startApi.invoke(null, player, at, yaw, 0.0F, lifetime);
            return true;
         } catch (RuntimeException | ReflectiveOperationException var6) {
            LOG.warn("IVF: Ragdollified startPlayerRagdoll failed: {}", var6.toString());
            startApi = null;
         }
      }

      return false;
   }

   private static void stopRagdoll(int entity) {
      probe();
      if (stopApi != null) {
         try {
            stopApi.invoke(null, entity);
         } catch (RuntimeException | ReflectiveOperationException var2) {
            LOG.warn("IVF: Ragdollified stopRagdoll failed: {}", var2.toString());
            stopApi = null;
         }
      }
   }

   private static boolean downedByRevive(ServerPlayer player) {
      probe();
      if (downedMap == null) {
         return false;
      } else {
         try {
            return downedMap.get(null) instanceof Map<?, ?> map && map.containsKey(player.getUUID());
         } catch (RuntimeException | ReflectiveOperationException var3) {
            return false;
         }
      }
   }

   private static final class Down {
      final long until;
      final Vec3 start;
      final boolean ragdoll;
      Vec3 torso;

      Down(long until, Vec3 start, boolean ragdoll) {
         this.until = until;
         this.start = start;
         this.ragdoll = ragdoll;
         this.torso = start;
      }
   }

   public record End(int entity, double x, double y, double z, boolean dead) {
   }

   public record Start(int entity, int ticks, boolean ragdoll) {
   }

   public record Torso(double x, double y, double z) {
   }
}
