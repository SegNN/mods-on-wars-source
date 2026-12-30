package ivf.forge.vehicle;

import ivf.physics.math.Vec3;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;

@EventBusSubscriber(
   modid = "ivf"
)
public final class WelderService {
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("ivf", "welder"), () -> "1", "1"::equals, "1"::equals
   );
   public static Consumer<WelderService.Status> clientReceiver = s -> {};
   static final int PULSE_TICKS = 5;
   private static final Map<UUID, Long> PULSES = new HashMap<>();
   private static final Map<UUID, WelderService.Status> SENT = new HashMap<>();

   private WelderService() {
   }

   public static void register() {
      CHANNEL.registerMessage(0, WelderService.Pulse.class, (m, b) -> b.writeBoolean(m.down()), b -> new WelderService.Pulse(b.readBoolean()), (m, c) -> {
         Context ctx = (Context)c.get();
         ctx.enqueueWork(() -> {
            if (ctx.getSender() != null) {
               pulse(ctx.getSender(), m.down());
            }
         });
         ctx.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
      CHANNEL.registerMessage(1, WelderService.Status.class, (m, b) -> {
         b.writeVarInt(m.vehicle());
         b.writeUtf(m.zone(), 24);
         b.writeFloat(m.health());
         b.writeByte(m.state());
      }, b -> new WelderService.Status(b.readVarInt(), b.readUtf(24), b.readFloat(), b.readUnsignedByte()), (m, c) -> {
         Context ctx = (Context)c.get();
         ctx.enqueueWork(() -> clientReceiver.accept(m));
         ctx.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
   }

   public static void pulse(ServerPlayer player, boolean down) {
      if (down) {
         PULSES.put(player.getUUID(), player.level().getGameTime());
      } else {
         PULSES.remove(player.getUUID());
      }
   }

   @SubscribeEvent
   public static void tick(PlayerTickEvent e) {
      if (e.phase == Phase.END && e.player instanceof ServerPlayer player && player.level() instanceof ServerLevel level) {
         if (Welder.is(player.getMainHandItem()) && player.isAlive() && !player.isSpectator()) {
            tick(player, level);
         } else {
            if (SENT.remove(player.getUUID()) != null) {
               send(player, new WelderService.Status(-1, "", 0.0F, 0));
            }

            PULSES.remove(player.getUUID());
         }
      }
   }

   public static Welding.Target tick(ServerPlayer player, ServerLevel level) {
      long now = level.getGameTime();
      Long pulse = PULSES.get(player.getUUID());
      boolean down = pulse != null && now - pulse <= 5L && !player.isPassenger();
      Welding.Target target = Welding.find(player);
      boolean welding = false;
      if (down && target != null && target.block() == Welding.Block.NONE && target.damaged() && ru.front.field.Service.can(player, target.vehicle(), target.part())) {
         welding = true;
         Entity vehicle = ru.front.field.Service.weld(player, target);
         sparks(level, player, target, now);
         if (vehicle != target.vehicle()) {
            target = Welding.find(player);
         }

         ItemStack stack = player.getMainHandItem();
         if (!player.getAbilities().instabuild) {
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(InteractionHand.MAIN_HAND));
         }
      }

      int var10000;
      if (target == null) {
         var10000 = 0;
      } else {
         switch (target.block()) {
            case MOVING:
               var10000 = 2;
               break;
            case CREW:
               var10000 = 3;
               break;
            case WRECK:
               var10000 = 4;
               break;
            default:
               var10000 = welding ? 1 : 0;
         }
      }

      int state = var10000;
      WelderService.Status status = target == null
         ? new WelderService.Status(-1, "", 0.0F, 0)
         : new WelderService.Status(target.vehicle().getId(), target.zone(), (float)target.health(), state);
      WelderService.Status last = SENT.get(player.getUUID());
      if (!status.equals(last) && (welding || last == null || now % 4L == 0L || last.vehicle() != status.vehicle() || !last.zone().equals(status.zone()))
         || status.vehicle() >= 0 && now % 10L == 0L) {
         SENT.put(player.getUUID(), status);
         send(player, status);
      }

      return target;
   }

   private static void sparks(ServerLevel level, ServerPlayer player, Welding.Target t, long now) {
      Vec3 p = t.point();
      net.minecraft.world.phys.Vec3 eye = player.getEyePosition();
      net.minecraft.world.phys.Vec3 back = new net.minecraft.world.phys.Vec3(eye.x - p.x(), eye.y - p.y(), eye.z - p.z())
         .normalize()
         .scale(0.06);
      double x = p.x() + back.x;
      double y = p.y() + back.y;
      double z = p.z() + back.z;
      level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 3, 0.02, 0.02, 0.02, 0.2);
      if (now % 7L == 0L) {
         level.sendParticles(ParticleTypes.LAVA, x, y, z, 1, 0.01, 0.01, 0.01, 0.0);
      }

      if (now % 6L == 0L) {
         level.sendParticles(ParticleTypes.SMOKE, x, y + 0.05, z, 1, 0.03, 0.03, 0.03, 0.01);
      }

      if (now % 6L == 0L) {
         level.playSound(null, x, y, z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.25F, 1.6F + level.random.nextFloat() * 0.4F);
      }

      if (now % 4L == 2L) {
         level.playSound(null, x, y, z, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.PLAYERS, 0.9F, 1.4F + level.random.nextFloat() * 0.3F);
      }

      if (now % 10L == 0L) {
         player.swing(InteractionHand.MAIN_HAND, true);
      }
   }

   private static void send(ServerPlayer p, WelderService.Status s) {
      if (!(p instanceof FakePlayer)) {
         CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), s);
      }
   }

   @SubscribeEvent
   public static void logout(PlayerLoggedOutEvent e) {
      PULSES.remove(e.getEntity().getUUID());
      SENT.remove(e.getEntity().getUUID());
   }

   public record Pulse(boolean down) {
   }

   public record Status(int vehicle, String zone, float health, int state) {
      public Status(int vehicle, String zone, float health, int state) {
         Objects.requireNonNull(zone);
         if (zone.length() <= 24 && state >= 0 && state <= 4 && Float.isFinite(health)) {
            this.vehicle = vehicle;
            this.zone = zone;
            this.health = health;
            this.state = state;
         } else {
            throw new IllegalArgumentException("Welder status");
         }
      }
   }
}
