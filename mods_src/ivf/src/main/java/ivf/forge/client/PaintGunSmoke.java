package ivf.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleCustomization;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class PaintGunSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.paintSmoke");
   private static int stage;
   private static int ticks;
   private static int since;
   private static int ground;
   private static boolean done;
   private static String pending;
   private static UUID tank;
   private static UUID humvee;
   private static CompletableFuture<Void> action;
   private static final List<String> notes = new ArrayList<>();

   private PaintGunSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.paintReport"));
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static ServerPlayer player(MinecraftServer s) {
      return s.getPlayerList().getPlayer(Minecraft.getInstance().player.getUUID());
   }

   private static void next(int s) {
      stage = s;
      since = ticks;
      System.out.println("IVF PAINT stage=" + s);
   }

   private static Entity client(UUID id) {
      for (Entity e : Minecraft.getInstance().level.entitiesForRendering()) {
         if (e.getUUID().equals(id)) {
            return e;
         }
      }

      return null;
   }

   private static void look(MinecraftServer s, UUID id, double distance, double side) {
      ServerPlayer p = player(s);
      Entity v = s.overworld().getEntity(id);
      double x = v.getX() + side * distance;
      double z = v.getZ() - distance * 0.55;
      double y = ground + 2.2;
      p.teleportTo(s.overworld(), x, y, z, 0.0F, 0.0F);
      double dx = v.getX() - x;
      double dz = v.getZ() - z;
      double dy = v.getY() + 1.0 - (y + 1.62);
      p.setYRot((float)Math.toDegrees(Math.atan2(-dx, dz)));
      p.setXRot((float)(-Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)))));
      p.connection.teleport(x, y, z, p.getYRot(), p.getXRot());
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !done && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (ticks > 6000 || stage > 0 && ticks - since > 1200) {
               throw new IllegalStateException("Paint smoke timeout, stage " + stage);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(6);
               mc.options.simulationDistance().set(6);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF paint acceptance", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-paint-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(2207L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               next(1);
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               server(s -> {
                  ServerLevel level = s.overworld();

                  for (int x = -3; x <= 3; x++) {
                     for (int z = -3; z <= 3; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  level.setDayTime(6000L);
                  Bmp2Entity bx = Bmp2Entity.spawn(level, 0.5, ground + 0.05, 8.5, 0.0F);
                  if (bx == null) {
                     throw new IllegalStateException("BMP-2 spawn");
                  } else {
                     tank = bx.getUUID();
                     HumveeEntity hx = HumveeEntity.spawn(level, 14.5, ground + 0.4, 8.5, 0.0F, HumveeVariant.M1114, HumveeLivery.GREEN);
                     if (hx == null) {
                        throw new IllegalStateException("Humvee spawn");
                     } else {
                        humvee = hx.getUUID();
                        player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)VehicleRegistry.PAINT_GUN.get()));
                        look(s, tank, 9.0, -1.0);
                     }
                  }
               });
               next(2);
            } else if (stage == 2 && action.isDone() && ticks - since > 80) {
               pending = "bmp2-before";
               next(3);
            } else if (stage == 3 && pending == null) {
               server(s -> VehicleCustomization.paintGun(s.overworld().getEntity(tank), player(s)));
               next(4);
            } else if (stage == 4 && mc.screen instanceof PaintGunScreen screen) {
               if (!screen.choose("camo")) {
                  throw new IllegalStateException("No three-colour paint on the screen");
               }

               next(5);
            } else if (stage == 5 && ticks - since > 20) {
               if (PaintGunScreen.previewed == null || !PaintGunScreen.previewed.contains("bmp2_tricolor.png")) {
                  throw new IllegalStateException("The preview does not show the chosen atlas: " + PaintGunScreen.previewed);
               }

               notes.add("preview: " + PaintGunScreen.previewed);
               pending = "bmp2-screen-camo";
               next(6);
            } else if (stage == 6 && pending == null) {
               ((PaintGunScreen)mc.screen).confirm();
               next(7);
            } else if (stage == 7 && client(tank) instanceof Bmp2Entity b && b.livery() == HumveeLivery.CAMO && mc.screen == null) {
               notes.add("BMP-2 repainted on the client after " + (ticks - since) + " ticks");
               next(8);
            } else if (stage == 8 && ticks - since > 20) {
               pending = "bmp2-camo";
               next(9);
            } else if (stage == 9 && pending == null) {
               server(s -> {
                  look(s, humvee, 8.0, 1.0);
                  VehicleCustomization.paintGun(s.overworld().getEntity(humvee), player(s));
               });
               next(10);
            } else if (stage == 10 && mc.screen instanceof PaintGunScreen screen) {
               if (!screen.choose("sand")) {
                  throw new IllegalStateException("No sand paint for the Humvee");
               }

               next(11);
            } else if (stage == 11 && ticks - since > 20) {
               if (!PaintGunScreen.previewed.contains("humvee1.png")) {
                  throw new IllegalStateException("Humvee preview: " + PaintGunScreen.previewed);
               }

               notes.add("preview: " + PaintGunScreen.previewed);
               pending = "humvee-screen-sand";
               next(12);
            } else if (stage == 12 && pending == null) {
               ((PaintGunScreen)mc.screen).confirm();
               next(13);
            } else if (stage == 13 && client(humvee) instanceof HumveeEntity h && h.livery() == HumveeLivery.SAND && mc.screen == null) {
               notes.add("Humvee repainted on the client after " + (ticks - since) + " ticks");
               next(14);
            } else if (stage == 14 && ticks - since > 20) {
               pending = "humvee-sand";
               next(15);
            } else if (stage == 15 && pending == null) {
               finish("PASS", mc);
            }
         } catch (Throwable var8) {
            var8.printStackTrace();
            finish("FAIL: " + var8 + " stage=" + stage, mc);
         }
      }
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (ENABLED && !done && pending != null && event.phase == Phase.END) {
         try {
            Files.createDirectories(output());
            NativeImage image = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget());

            try {
               image.writeToFile(output().resolve(pending + ".png"));
            } catch (Throwable var5) {
               if (image != null) {
                  try {
                     image.close();
                  } catch (Throwable var4) {
                     var5.addSuppressed(var4);
                  }
               }

               throw var5;
            }

            if (image != null) {
               image.close();
            }

            notes.add("shot: " + pending);
            pending = null;
         } catch (Exception var6) {
            finish("FAIL: " + var6, Minecraft.getInstance());
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      done = true;

      try {
         Files.createDirectories(output());
         Files.writeString(output().resolve("result.txt"), result + "\n");
         Files.write(output().resolve("notes.txt"), notes);
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF PAINT " + result);
      notes.forEach(n -> System.out.println("IVF PAINT " + n));
      mc.stop();
   }
}
