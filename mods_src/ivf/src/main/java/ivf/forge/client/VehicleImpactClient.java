package ivf.forge.client;

import ivf.forge.IvfClientConfig;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.humvee.ImpactFx;
import ivf.humvee.ImpactWatch;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class VehicleImpactClient {
   private static final double SEEN = 40.0;
   private static final int SCRAPE_SOUND_TICKS = 8;
   private static final ImpactFx.Budget BUDGET = new ImpactFx.Budget();
   private static long lastScrape = -1000000L;
   public static long played;
   private static final List<VehicleImpactClient.Arriving> ARRIVING = new ArrayList<>(8);

   private VehicleImpactClient() {
   }

   @SubscribeEvent
   public static void setup(FMLClientSetupEvent event) {
      VehicleNetwork.impactReceiver = VehicleImpactClient::receive;
   }

   public static void receive(VehicleNetwork.Impact p) {
      Minecraft mc = Minecraft.getInstance();
      ClientLevel level = mc.level;
      if (level != null) {
         ImpactWatch.Kind kind = ImpactWatch.Kind.values()[p.code() & 3];
         boolean vehicle = (p.code() & 4) != 0;
         double kg = ImpactFx.massOf(ImpactFx.massClassOf(p.code()));
         double s = ImpactFx.dequantize(p.strength());
         double x = ImpactFx.unpackPosition(p.x());
         double y = ImpactFx.unpackPosition(p.y());
         double z = ImpactFx.unpackPosition(p.z());
         double dx = ImpactFx.headingX(p.heading());
         double dz = ImpactFx.headingZ(p.heading());
         long now = level.getGameTime();
         played++;
         Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
         double cx = camera.x - x;
         double cy = camera.y - y;
         double cz = camera.z - z;
         double distance = Math.sqrt(cx * cx + cy * cy + cz * cz);
         if (kind != ImpactWatch.Kind.SCRAPE || now - lastScrape >= 8L) {
            if (kind == ImpactWatch.Kind.SCRAPE) {
               lastScrape = now;
            }

            ImpactFx.Surface surface = !vehicle && kind != ImpactWatch.Kind.SCRAPE
               ? struck(level, kind, ImpactFx.hullOf(p.code()), x, y, z, dx, dz)
               : ImpactFx.Surface.NONE;
            ImpactFx.Layer[] layers = ImpactFx.layers(kind, ImpactFx.hullOf(p.code()), surface, vehicle, s, kg, level.random.nextDouble());
            int delay = ImpactFx.delayTicks(distance);
            if (delay <= 0) {
               play(level, layers, x, y, z);
            } else if (ARRIVING.size() < 24) {
               ARRIVING.add(new VehicleImpactClient.Arriving(level, now + delay, layers, x, y, z));
            }
         }

         if (!(distance > 40.0)) {
            double felt = ImpactFx.felt(s, kg);
            int sparks = ImpactFx.sparks(kind, felt);
            int parts = ImpactFx.debris(kind, felt);
            int wanted = sparks + parts;
            int granted = BUDGET.take(now, wanted);
            if (granted > 0) {
               if (granted < wanted) {
                  sparks = Math.min(sparks, granted);
                  parts = granted - sparks;
               }

               BlockState touched = null;
               if (!vehicle && (kind == ImpactWatch.Kind.HIT || kind == ImpactWatch.Kind.LANDING)) {
                  touched = level.getBlockState(BlockPos.containing(x + dx * 0.35, kind == ImpactWatch.Kind.LANDING ? y - 0.35 : y, z + dz * 0.35));
               }

               Vec3 normal = kind == ImpactWatch.Kind.LANDING ? new Vec3(0.0, 1.0, 0.0) : new Vec3(-dx, 0.0, -dz);
               VehicleParticleClient.knock(x, y, z, normal, touched, (sparks + 2) / 3, sparks, parts, granted > 0 && ImpactFx.flash(kind, felt));
            }
         }
      }
   }

   private static ImpactFx.Surface struck(ClientLevel level, ImpactWatch.Kind kind, ImpactFx.Hull hull, double x, double y, double z, double dx, double dz) {
      MutableBlockPos at = new MutableBlockPos();
      boolean landing = kind == ImpactWatch.Kind.LANDING;

      for (int i = 0; i < 6; i++) {
         if (landing) {
            at.set(Math.floor(x), Math.floor(y - 0.35 - i * 0.5), Math.floor(z));
         } else {
            double out = i < 3 ? 0.35 : 0.95;
            at.set(Math.floor(x + dx * out), Math.floor(y + i % 3 * 0.8 - (i % 3 == 2 ? 2.2 : 0.0)), Math.floor(z + dz * out));
         }

         BlockState state = level.getBlockState(at);
         if (!state.isAir() && !state.getCollisionShape(level, at).isEmpty()) {
            return surface(state);
         }
      }

      if (!landing && hull == ImpactFx.Hull.ARMOUR) {
         for (double out = 1.5; out <= 5.5; out += 0.5) {
            at.set(Math.floor(x + dx * out), Math.floor(y + 0.8), Math.floor(z + dz * out));
            BlockState state = level.getBlockState(at);
            if (!state.isAir() && !state.getCollisionShape(level, at).isEmpty()) {
               return surface(state);
            }
         }
      }

      return ImpactFx.Surface.NONE;
   }

   static ImpactFx.Surface surface(BlockState state) {
      SoundType sound = state.getSoundType();
      if (sound == SoundType.GLASS
         || sound == SoundType.METAL
         || sound == SoundType.NETHERITE_BLOCK
         || sound == SoundType.CHAIN
         || sound == SoundType.COPPER
         || sound == SoundType.WOOL) {
         return ImpactFx.Surface.NONE;
      } else if (state.is(BlockTags.MINEABLE_WITH_AXE) || state.is(BlockTags.LEAVES)) {
         return ImpactFx.Surface.WOOD;
      } else if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
         return ImpactFx.Surface.DIRT;
      } else if (!state.is(BlockTags.BASE_STONE_OVERWORLD) && !state.is(BlockTags.BASE_STONE_NETHER) && sound != SoundType.GRAVEL) {
         return state.is(BlockTags.MINEABLE_WITH_PICKAXE) ? ImpactFx.Surface.CONCRETE : ImpactFx.Surface.NONE;
      } else {
         return ImpactFx.Surface.STONE;
      }
   }

   private static void play(ClientLevel level, ImpactFx.Layer[] layers, double x, double y, double z) {
      float master = ((Double)IvfClientConfig.WEAPON_VOLUME.get()).floatValue();

      for (ImpactFx.Layer layer : layers) {
         float volume = layer.volume() * master;
         if (!(volume <= 0.01F)) {
            level.playLocalSound(x, y, z, (SoundEvent)VehicleRegistry.IMPACT_SOUNDS.get(layer.voice()).get(), SoundSource.PLAYERS, volume, layer.pitch(), false);
         }
      }
   }

   private record Arriving(ClientLevel level, long due, ImpactFx.Layer[] layers, double x, double y, double z) {
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT}
   )
   public static final class Ticks {
      private Ticks() {
      }

      @SubscribeEvent
      public static void tick(ClientTickEvent event) {
         if (event.phase == Phase.END && !VehicleImpactClient.ARRIVING.isEmpty()) {
            ClientLevel level = Minecraft.getInstance().level;
            if (level == null) {
               VehicleImpactClient.ARRIVING.clear();
            } else {
               long now = level.getGameTime();

               for (int i = VehicleImpactClient.ARRIVING.size() - 1; i >= 0; i--) {
                  VehicleImpactClient.Arriving a = VehicleImpactClient.ARRIVING.get(i);
                  if (a.level() != level) {
                     VehicleImpactClient.ARRIVING.remove(i);
                  } else if (now >= a.due()) {
                     VehicleImpactClient.ARRIVING.remove(i);
                     VehicleImpactClient.play(level, a.layers(), a.x(), a.y(), a.z());
                  }
               }
            }
         }
      }
   }
}
