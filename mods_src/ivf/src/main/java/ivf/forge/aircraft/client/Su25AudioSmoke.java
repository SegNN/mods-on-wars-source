package ivf.forge.aircraft.client;

import ivf.forge.aircraft.Su25Entity;
import ivf.forge.client.KeyTap;
import ivf.forge.client.audio.VehicleAudioClient;
import ivf.forge.vehicle.VehicleAudioNetwork;
import ivf.humvee.VehicleAcoustics;
import ivf.physics.math.Vec3;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Su25AudioSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.su25CockpitSmoke");
   private static final int STOP = Integer.getInteger("ivf.su25AudioStop", 0);
   private static final int FLYBY = Integer.getInteger("ivf.su25AudioFlyby", 0);
   private static final int DROP = Integer.getInteger("ivf.su25AudioDrop", 0);
   private static final double FLYBY_SPEED = 200.0;
   private static final int FLYBY_STEPS = 50;
   private static final int FLYBY_PERIOD = 3;
   private static final UUID FLYBY_VOICE = UUID.randomUUID();
   private static final StringBuilder TEXT = new StringBuilder();
   private static int ticks;
   private static Vec3 listener;

   private Su25AudioSmoke() {
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (ENABLED && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && mc.player != null) {
            ticks++;
            if (STOP > 0 && ticks == STOP) {
               KeyTap.tap(Su25Client.ENGINES);
               TEXT.append("engine key pressed at t=").append(ticks).append('\n');
            }

            if (DROP > 0 && ticks == DROP) {
               IntegratedServer server = mc.getSingleplayerServer();
               net.minecraft.world.phys.Vec3 at = mc.player.position();
               server.execute(() -> {
                  ServerLevel level = server.overworld();
                  int x = (int)at.x + 30;
                  int z = (int)at.z + 30;
                  int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                  if (Su25Entity.spawn(level, x, y + 10, z, 0.0F) == null) {
                     throw new IllegalStateException("Su-25 drop spawn failed");
                  }
               });
               TEXT.append("second aircraft dropped from 10 m at t=").append(ticks).append('\n');
            }

            boolean flyby = FLYBY > 0 && ticks >= FLYBY && ticks <= FLYBY + 150 + 80;
            if (flyby) {
               flyby(mc);
            }

            if (ticks % (flyby ? 4 : 10) == 0) {
               List<String> voices = VehicleAudioClient.engineReport();
               Vec3 v = VehicleAudioClient.listenerVelocity();
               TEXT.append(
                  String.format(
                     Locale.ROOT,
                     "t=%d clock=%.2f cabin=%.2f listener=%.1f m/s pending=%d voices=%d%n",
                     ticks,
                     VehicleAudioClient.time(),
                     VehicleAudioClient.cabin(),
                     v.length(),
                     VehicleAudioClient.pending(),
                     voices.size()
                  )
               );

               for (String line : voices) {
                  TEXT.append("    ").append(line).append('\n');
               }

               if (ticks % 20 == 0) {
                  write();
               }
            }
         }
      }
   }

   private static void flyby(Minecraft mc) {
      int k = (ticks - FLYBY) / 3;
      if (ticks == FLYBY) {
         net.minecraft.world.phys.Vec3 c = mc.gameRenderer.getMainCamera().getPosition();
         listener = new Vec3(c.x, c.y, c.z);
         TEXT.append(String.format(Locale.ROOT, "flyby listener at %.1f %.1f %.1f%n", c.x, c.y, c.z));
      }

      if ((ticks - FLYBY) % 3 == 0 && k <= 50) {
         double x = -750.0 + 200.0 * k * 3.0 / 20.0;
         Vec3 at = listener.add(new Vec3(x, 25.0, 40.0));
         boolean last = k == 50;
         VehicleAudioClient.receive(
            new VehicleAudioNetwork.Cue(
               mc.level.dimension().location(),
               VehicleAcoustics.Kind.SU25_ENGINE,
               at,
               1.0F,
               k,
               FLYBY_VOICE,
               last ? 0.0F : 0.6F,
               !last,
               null,
               -1L,
               new Vec3(200.0, 0.0, 0.0)
            )
         );
         TEXT.append(String.format(Locale.ROOT, "flyby emit k=%d dx=%.0f distance=%.0f%s%n", k, x, at.subtract(listener).length(), last ? " (farewell)" : ""));
      }
   }

   static void flush() {
      if (ENABLED) {
         write();
      }
   }

   private static void write() {
      try {
         Path dir = Path.of(System.getProperty("ivf.trackedReport")).resolve("su25-cockpit");
         Files.createDirectories(dir);
         Files.writeString(dir.resolve("audio.txt"), TEXT + "\nLOG\n" + String.join("\n", VehicleAudioClient.log()) + "\n");
      } catch (IOException var1) {
         throw new UncheckedIOException(var1);
      }
   }
}
