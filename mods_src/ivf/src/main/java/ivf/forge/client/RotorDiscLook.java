package ivf.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.client.Su25EjectionClient;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class RotorDiscLook {
   private static final String OUT = System.getProperty("ivf.rotorDiscLook");
   private static final int Y = 200;
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> LOG = new ArrayList<>();
   private static final UUID[] HELI = new UUID[2];
   private static int ticks;
   private static int index;
   private static int wait;
   private static boolean done;
   private static volatile Throwable failed;

   private RotorDiscLook() {
   }

   private static void log(String s) {
      LOG.add(s);
      System.out.println("IVF ROTOR LOOK " + s);
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      s.execute(() -> {
         try {
            job.accept(s);
         } catch (Throwable var3) {
            failed = var3;
         }
      });
   }

   private static Entity live(int i) {
      for (Entity e : Minecraft.getInstance().level.entitiesForRendering()) {
         if (e.getUUID().equals(HELI[i])) {
            return e;
         }
      }

      return null;
   }

   private static BodyState root(int i) {
      Entity e = live(i);
      if (e == null) {
         return null;
      } else {
         float t = Minecraft.getInstance().getFrameTime();
         return e instanceof Ah1zEntity a
            ? a.assembly().binding().renderFrame(t).snapshot().bodies().get(a.assembly().fuselage().id())
            : (e instanceof Mi8Entity m ? m.assembly().binding().renderFrame(t).snapshot().bodies().get(m.assembly().fuselage().id()) : null);
      }
   }

   private static void shot(String name, int heli, Vec3 from, Vec3 to) {
      SCRIPT.add(mc -> {
         Su25EjectionClient.watch = () -> {
            BodyState r = root(heli);
            return r == null ? null : new Vec3[]{r.worldPoint(from), r.worldPoint(to)};
         };
         wait = ticks + 12;
      });
      SCRIPT.add(mc -> picture(mc, name));
   }

   private static void picture(Minecraft mc, String name) {
      try {
         Files.createDirectories(Path.of(OUT));
         NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

         try {
            image.writeToFile(Path.of(OUT, name + ".png"));
         } catch (Throwable var6) {
            if (image != null) {
               try {
                  image.close();
               } catch (Throwable var5) {
                  var6.addSuppressed(var5);
               }
            }

            throw var6;
         }

         if (image != null) {
            image.close();
         }
      } catch (IOException var7) {
         throw new UncheckedIOException(var7);
      }
   }

   private static void build() {
      SCRIPT.add(
         mc -> {
            mc.options.hideGui = true;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.pauseOnLostFocus = false;
            server(
               s -> {
                  for (String c : new String[]{
                     "atmosphere clock vanilla", "time set 6000", "weather clear", "gamerule doDaylightCycle false", "gamemode creative @a"
                  }) {
                     s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), c);
                  }

                  ServerPlayer p = (ServerPlayer)s.getPlayerList().getPlayers().get(0);
                  ServerLevel level = p.serverLevel();
                  int x = p.getBlockX();
                  int z = p.getBlockZ();

                  for (int i = -30; i <= 70; i++) {
                     for (int k = -30; k <= 30; k++) {
                        level.setBlock(new BlockPos(x + i, 199, z + k), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                     }
                  }

                  p.teleportTo(level, x + 20, 201.0, z - 22, 0.0F, 0.0F);
                  p.getAbilities().flying = true;
                  p.onUpdateAbilities();
               }
            );
            wait = ticks + 100;
         }
      );
      SCRIPT.add(mc -> {
         server(s -> {
            ServerPlayer p = (ServerPlayer)s.getPlayerList().getPlayers().get(0);
            ServerLevel level = p.serverLevel();
            int x = p.getBlockX() - 20;
            int z = p.getBlockZ() + 22;
            Ah1zEntity a = Ah1zEntity.spawn(level, x, 200.0, z, 180.0F);
            Mi8Entity m = Mi8Entity.spawn(level, x + 42, 200.0, z, 180.0F);
            if (a != null && m != null) {
               HELI[0] = a.getUUID();
               HELI[1] = m.getUUID();
            } else {
               throw new IllegalStateException("not spawned");
            }
         });
         wait = ticks + 100;
      });
      SCRIPT.add(mc -> {
         if (root(0) != null && root(1) != null) {
            log("pack " + IrisCompat.shaderPackInUse() + ", ours " + IrisCompat.additiveMark());
         } else {
            throw new IllegalStateException("the helicopters are not seen");
         }
      });
      shot("ah1z-still", 0, new Vec3(13.0, 5.0, 14.0), new Vec3(0.0, 2.6, 0.0));
      shot("mi8-still", 1, new Vec3(17.0, 6.0, 15.0), new Vec3(0.0, 3.0, -3.0));
      SCRIPT.add(mc -> {
         server(s -> {
            for (ServerLevel l : s.getAllLevels()) {
               if (l.getEntity(HELI[0]) instanceof Ah1zEntity a) {
                  a.assembly().startEnginesForTest();
               }

               if (l.getEntity(HELI[1]) instanceof Mi8Entity m) {
                  m.assembly().startEnginesForTest();
               }
            }
         });
         wait = ticks + 100;
      });
      shot("ah1z-run", 0, new Vec3(13.0, 5.0, 14.0), new Vec3(0.0, 2.6, 0.0));
      shot("ah1z-above", 0, new Vec3(10.0, 16.0, 8.0), new Vec3(0.0, 2.6, 0.0));
      shot("ah1z-below", 0, new Vec3(6.0, 1.2, 9.0), new Vec3(0.0, 4.4, -1.0));
      shot("ah1z-tail", 0, new Vec3(5.0, 3.4, -13.0), new Vec3(0.0, 2.8, -9.5));
      shot("mi8-run", 1, new Vec3(17.0, 6.0, 15.0), new Vec3(0.0, 3.0, -3.0));
      shot("mi8-above", 1, new Vec3(14.0, 24.0, 10.0), new Vec3(0.0, 2.0, -4.0));
      shot("mi8-below", 1, new Vec3(8.0, 1.2, 12.0), new Vec3(0.0, 5.0, -2.0));
      shot("mi8-tail", 1, new Vec3(8.0, 4.0, -19.0), new Vec3(0.0, 4.0, -13.0));
      SCRIPT.add(mc -> {
         server(s -> {
            ServerPlayer p = (ServerPlayer)s.getPlayerList().getPlayers().get(0);
            if (!(p.serverLevel().getEntity(HELI[1]) instanceof Mi8Entity m && m.mount(p, 0))) {
               throw new IllegalStateException("not seated");
            }
         });
         Su25EjectionClient.watch = null;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         wait = ticks + 40;
      });
      SCRIPT.add(mc -> {
         mc.player.setXRot(-25.0F);
         wait = ticks + 5;
      });
      SCRIPT.add(mc -> picture(mc, "mi8-seat"));
      SCRIPT.add(mc -> finish("PASS", mc));
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (OUT != null && !done && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null && mc.hasSingleplayerServer()) {
            ticks++;
            if (mc.screen != null) {
               mc.setScreen(null);
            }

            if (ticks >= 160) {
               if (SCRIPT.isEmpty()) {
                  build();
               }

               try {
                  if (failed != null) {
                     throw failed;
                  }

                  if (ticks > 3000) {
                     throw new IllegalStateException("too long");
                  }

                  if (ticks >= wait && index < SCRIPT.size()) {
                     SCRIPT.get(index++).accept(mc);
                  }
               } catch (Throwable var3) {
                  var3.printStackTrace();
                  picture(mc, "failure");
                  finish("FAIL " + var3 + " step " + index, mc);
               }
            }
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      done = true;
      Su25EjectionClient.watch = null;
      log(result);

      try {
         Files.writeString(Path.of(OUT, "log.txt"), String.join("\n", LOG) + "\n");
      } catch (IOException var3) {
         throw new UncheckedIOException(var3);
      }

      mc.stop();
   }
}
