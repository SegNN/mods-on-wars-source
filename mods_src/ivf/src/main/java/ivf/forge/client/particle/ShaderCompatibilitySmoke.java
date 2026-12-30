package ivf.forge.client.particle;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.VertexConsumer;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.client.IrisCompat;
import ivf.forge.client.IvfClientEvents;
import ivf.forge.mixin.CameraPositionAccess;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class ShaderCompatibilitySmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.shaderSmoke");
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> LOG = new ArrayList<>();
   private static int ticks;
   private static int stage;
   private static int index;
   private static int wait;
   private static int ground;
   private static boolean done;
   private static Vec3 eye;
   private static Vec3 at;
   private static String pack = "vanilla";
   private static CompletableFuture<Void> action;
   private static boolean showMarks = true;
   private static boolean showFire = true;
   private static Particle fire;
   private static int[] covered;
   private static int[] background;
   private static final List<Particle> FIXTURES = new ArrayList<>();

   private ShaderCompatibilitySmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.shaderReport"));
   }

   @SubscribeEvent
   public static void camera(ComputeCameraAngles e) {
      if (ENABLED && !done && eye != null) {
         Vec3 d = at.subtract(eye).normalized();
         e.setYaw((float)Math.toDegrees(Math.atan2(-d.x(), d.z())));
         e.setPitch((float)Math.toDegrees(-Math.asin(d.y())));
         e.setRoll(0.0F);
         ((CameraPositionAccess)e.getCamera()).ivfPosition(eye.x(), eye.y(), eye.z());
      }
   }

   static void view(Vec3 p, Vec3 target) {
      eye = p.add(new Vec3(0.0, ground, 0.0));
      at = target.add(new Vec3(0.0, ground, 0.0));
      wait = ticks + 30;
   }

   static int floor() {
      return ground;
   }

   static String pack() {
      return pack;
   }

   static void pause(int count) {
      wait = ticks + count;
   }

   static void note(String line) {
      LOG.add(line);
      System.out.println("IVF SHADER " + line);
   }

   static void capture(String name, Minecraft mc) {
      try {
         Path dir = output().resolve(pack);
         Files.createDirectories(dir);
         NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

         try {
            image.writeToFile(dir.resolve(name + ".png"));
         } catch (Throwable var7) {
            if (image != null) {
               try {
                  image.close();
               } catch (Throwable var6) {
                  var7.addSuppressed(var6);
               }
            }

            throw var7;
         }

         if (image != null) {
            image.close();
         }
      } catch (Exception var8) {
         throw new RuntimeException(var8);
      }

      LOG.add(pack + " " + name);
   }

   private static void shaders(String name) {
      try {
         Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
         Object config = iris.getMethod("getIrisConfig").invoke(null);
         config.getClass().getMethod("setShadersEnabled", boolean.class).invoke(config, !name.equals("vanilla"));
         if (!name.equals("vanilla")) {
            config.getClass().getMethod("setShaderPackName", String.class).invoke(config, name);
         }

         config.getClass().getMethod("save").invoke(config);
         iris.getMethod("reload").invoke(null);
         pack = name.replace(".zip", "");
         wait = ticks + 70;
      } catch (Exception var3) {
         throw new IllegalStateException("Cannot switch shaders", var3);
      }
   }

   private static void verify() {
      try {
         Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
         boolean active = IrisCompat.shaderPackInUse();
         boolean fallback = (Boolean)iris.getMethod("isFallback").invoke(null);
         Object error = iris.getMethod("getStoredError").invoke(null);
         String line = pack + " active=" + active + " fallback=" + fallback + " error=" + error;
         LOG.add(line);
         System.out.println("IVF SHADER " + line);
         if (active == pack.equals("vanilla") || fallback || !((Optional)error).isEmpty()) {
            throw new IllegalStateException(line);
         }
      } catch (ReflectiveOperationException var5) {
         throw new RuntimeException(var5);
      }
   }

   static void clear(Minecraft mc) {
      showMarks = true;
      showFire = true;
      FIXTURES.forEach(Particle::remove);
      FIXTURES.clear();
      mc.particleEngine.setLevel(mc.level);
   }

   static Particle fixture(Minecraft mc, JsonObject d, Vec3 p) {
      try {
         Field field = VehicleParticleClient.class.getDeclaredField("sprites");
         field.setAccessible(true);
         SpriteSet sprites = (SpriteSet)field.get(null);
         VehicleParticleClient.Context context = new VehicleParticleClient.Context(
            p, Quat.IDENTITY, Vec3.ZERO, 1.0, BlockPos.containing(p.x(), p.y(), p.z()), Blocks.STONE.defaultBlockState(), null, k -> 0.0
         );
         final boolean surface = SourceParticleSettings.get(d).surface;
         final boolean flame = d.has("ivfProbeFire");
         var particle = new SourceParticle(mc.level, d, context, p, Quat.IDENTITY, Quat.IDENTITY, 1000, sprites) {
            @Override
            public void tick() {
            }

            @Override
            public ParticleRenderType getRenderType() {
               return surface && Boolean.getBoolean("ivf.shaderLegacyMarks") ? SourceParticleRenderTypes.TRANSLUCENT : super.getRenderType();
            }

            @Override
            public void render(VertexConsumer v, Camera c, float t) {
               if ((!surface || ShaderCompatibilitySmoke.showMarks) && (!flame || ShaderCompatibilitySmoke.showFire)) {
                  super.render(v, c, 0.0F);
               }
            }
         };
         FIXTURES.add(particle);
         mc.particleEngine.add(particle);
         return particle;
      } catch (Exception var9) {
         throw new RuntimeException(var9);
      }
   }

   private static void marks(Minecraft mc) {
      JsonObject original = SourceParticleDefinitions.profile("maxpro_wheel")
         .stream()
         .filter(dx -> dx.has("distance") && dx.has("texture"))
         .findFirst()
         .orElseThrow();
      JsonObject d = original.deepCopy();
      d.addProperty("transparency", 1);
      d.addProperty("scale", 3);
      d.addProperty("fadeOutTransparencyTime", 0);

      for (int z = 3; z <= 12; z += 2) {
         fixture(mc, d, new Vec3(55.0, ground + 0.02, z));
      }
   }

   private static void overlap(Minecraft mc) {
      clear(mc);
      JsonObject d = SourceParticleDefinitions.profile("maxpro_wheel")
         .stream()
         .filter(v -> v.has("distance") && v.has("texture"))
         .findFirst()
         .orElseThrow()
         .deepCopy();
      d.addProperty("scale", 18);
      d.addProperty("transparency", 1);
      d.addProperty("fadeOutTransparencyTime", 0);
      fixture(mc, d, new Vec3(55.0, ground + 0.02, 3.0));
      JsonObject s = new JsonObject();
      s.addProperty("type", "generic");
      s.addProperty("texture", "mts:textures/particles/big_smoke_4.png");
      s.addProperty("renderingOrientation", "player");
      s.addProperty("scale", 24);
      s.addProperty("transparency", 1);
      s.addProperty("color", "CCCCCC");

      for (int i = 0; i < 4; i++) {
         fixture(mc, s, new Vec3(61.0, ground + 1.5, 2.0 + i * 0.01));
      }

      wait = ticks + 35;
   }

   private static void smoke(Minecraft mc, boolean vanilla) {
      if (vanilla) {
         for (int x = -3; x <= 3; x++) {
            for (int y = 0; y < 4; y++) {
               final Particle p = mc.particleEngine.createParticle(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, 55.0 + x * 0.4, ground + 0.4 + y * 0.45, 2.0, 0.0, 0.0, 0.0);
               if (p != null) {
                  p.scale(4.0F);
                  p.remove();
                  var held = new Particle(mc.level, 55.0, ground + 1, 2.0) {
                     public void tick() {
                     }

                     public boolean shouldCull() {
                        return false;
                     }

                     public ParticleRenderType getRenderType() {
                        return p.getRenderType();
                     }

                     public void render(VertexConsumer v, Camera c, float t) {
                        p.render(v, c, 0.0F);
                     }
                  };
                  FIXTURES.add(held);
                  mc.particleEngine.add(held);
               }
            }
         }
      } else {
         JsonObject d = new JsonObject();
         d.addProperty("type", "generic");
         d.addProperty("texture", "mts:textures/particles/big_smoke_4.png");
         d.addProperty("renderingOrientation", "player");
         d.addProperty("scale", 8);
         d.addProperty("transparency", 1);
         d.addProperty("ignoreCollision", true);
         d.addProperty("color", "CCCCCC");

         for (int i = 0; i < 4; i++) {
            fixture(mc, d, new Vec3(55.0, ground + 1.5, 2.0 + i * 0.05));
         }
      }

      wait = ticks + 35;
   }

   private static int[] pixels(Minecraft mc) {
      NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

      int[] var7;
      try {
         int[] p = new int[image.getWidth() * image.getHeight()];

         for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
               p[y * image.getWidth() + x] = image.getPixelRGBA(x, y);
            }
         }

         var7 = p;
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

      return var7;
   }

   private static void covered(Minecraft mc) {
      covered = pixels(mc);
      showMarks = false;
      wait = ticks + 35;
   }

   private static Particle fire(Minecraft mc, int z) {
      JsonObject d = new JsonObject();
      d.addProperty("type", "generic");
      d.addProperty("texture", "mts:textures/particles/big_smoke_4.png");
      d.addProperty("renderingOrientation", "player");
      d.addProperty("scale", 8);
      d.addProperty("transparency", 0.8);
      d.addProperty("isBlended", true);
      d.addProperty("isBright", true);
      d.addProperty("color", "FF4400");
      d.addProperty("ivfProbeFire", true);
      return fixture(mc, d, new Vec3(55.0, ground + 1.5, z));
   }

   private static void compare(Minecraft mc, String name) {
      int[] clean = pixels(mc);
      int changed = 0;
      int peak = 0;
      double total = 0.0;
      int y0 = name.equals("off-axis-overlap") ? 355 : 380;
      int y1 = name.equals("off-axis-overlap") ? 375 : 420;
      int samples = (y1 - y0) * 60;

      for (int y = y0; y < y1; y++) {
         for (int x = 610; x < 670; x++) {
            int a = covered[y * 1280 + x];
            int b = clean[y * 1280 + x];
            int d = 0;

            for (int shift = 0; shift < 24; shift += 8) {
               d = Math.max(d, Math.abs((a >>> shift & 0xFF) - (b >>> shift & 0xFF)));
            }

            total += d;
            if (d > 4) {
               changed++;
            }

            peak = Math.max(peak, d);
         }
      }

      String result = String.format(
         Locale.ROOT,
         "%s %s covered pixels: >4 RGB pixels=%d/%d, mean max-channel difference=%.4f, peak=%d",
         pack,
         name,
         changed,
         samples,
         total / samples,
         peak
      );
      LOG.add(result);
      System.out.println("IVF SHADER " + result);
      capture(name + "-no-marks", mc);
      double limit = name.equals("vanilla-smoke") ? 12.0 : 3.0;
      if (!Boolean.getBoolean("ivf.shaderLegacyMarks") && total / samples > limit) {
         throw new IllegalStateException(result);
      } else if (Boolean.getBoolean("ivf.shaderLegacyMarks") && name.equals("off-axis-overlap") && total / samples < 20.0) {
         throw new IllegalStateException("Negative control did not expose marks through smoke: " + result);
      }
   }

   private static void visible(Minecraft mc, String name, int x0, int y0, int x1, int y1, int minimum) {
      int[] p = pixels(mc);
      int changed = 0;

      for (int y = y0; y < y1; y++) {
         for (int x = x0; x < x1; x++) {
            int a = p[y * 1280 + x];
            int b = background[y * 1280 + x];
            int d = 0;

            for (int shift = 0; shift < 24; shift += 8) {
               d = Math.max(d, Math.abs((a >>> shift & 0xFF) - (b >>> shift & 0xFF)));
            }

            if (d > 15) {
               changed++;
            }
         }
      }

      String line = pack + " " + name + " visible pixels=" + changed;
      LOG.add(line);
      System.out.println("IVF SHADER " + line);
      if (changed < minimum) {
         throw new IllegalStateException(line);
      }
   }

   private static void scenes() {
      SCRIPT.add(mc -> verify());
      SCRIPT.add(mc -> view(new Vec3(11.0, 6.0, 17.0), new Vec3(0.0, 2.0, 0.0)));
      SCRIPT.add(mc -> capture("su25", mc));
      SCRIPT.add(mc -> view(new Vec3(29.0, 5.0, 14.0), new Vec3(20.0, 2.0, 0.0)));
      SCRIPT.add(mc -> capture("viper", mc));
      SCRIPT.add(mc -> view(new Vec3(-12.0, 5.0, 11.0), new Vec3(-20.0, 1.3, 0.0)));
      SCRIPT.add(mc -> capture("bmp2", mc));
      SCRIPT.add(mc -> view(new Vec3(-34.0, 3.0, 9.0), new Vec3(-40.0, 1.0, 0.0)));
      SCRIPT.add(mc -> capture("humvee", mc));
      SCRIPT.add(mc -> {
         clear(mc);
         view(new Vec3(55.0, 2.0, -5.0), new Vec3(55.0, 0.2, 9.0));
      });
      SCRIPT.add(mc -> {
         capture("surface-empty", mc);
         background = pixels(mc);
         marks(mc);
         wait = ticks + 10;
      });
      SCRIPT.add(mc -> {
         capture("marks", mc);
         visible(mc, "marks", 500, 390, 780, 550, 500);
      });
      SCRIPT.add(mc -> smoke(mc, true));
      SCRIPT.add(mc -> {
         capture("marks-vanilla-smoke", mc);
         visible(mc, "vanilla smoke", 610, 330, 670, 350, 300);
      });
      SCRIPT.add(mc -> covered(mc));
      SCRIPT.add(mc -> compare(mc, "vanilla-smoke"));
      SCRIPT.add(mc -> {
         clear(mc);
         marks(mc);
         smoke(mc, false);
      });
      SCRIPT.add(mc -> {
         capture("marks-source-smoke", mc);
         visible(mc, "source smoke", 610, 330, 670, 350, 800);
      });
      SCRIPT.add(mc -> covered(mc));
      SCRIPT.add(mc -> compare(mc, "source-smoke"));
      SCRIPT.add(mc -> {
         fire = fire(mc, 4);
         wait = ticks + 35;
      });
      SCRIPT.add(mc -> {
         capture("fire-behind-smoke", mc);
         covered = pixels(mc);
         showFire = false;
         wait = ticks + 35;
      });
      SCRIPT.add(mc -> compare(mc, "fire-behind-smoke"));
      SCRIPT.add(mc -> {
         fire.remove();
         showFire = true;
         fire = fire(mc, 1);
         wait = ticks + 35;
      });
      SCRIPT.add(mc -> capture("fire-in-front-of-smoke", mc));
      SCRIPT.add(mc -> overlap(mc));
      SCRIPT.add(mc -> capture("off-axis-overlap", mc));
      SCRIPT.add(mc -> covered(mc));
      SCRIPT.add(mc -> compare(mc, "off-axis-overlap"));
      SCRIPT.add(mc -> {
         clear(mc);
         JsonObject d = new JsonObject();
         d.addProperty("model", "mtsofficialpack:objmodels/bullets/3dscrap/metalscrap1.obj");
         d.addProperty("texture", "mtsofficialpack:textures/bullets/3dscrap/metalscrap1.png");
         d.addProperty("scale", 4);
         d.addProperty("transparency", 1);
         d.addProperty("renderingOrientation", "fixed");
         fixture(mc, d, new Vec3(55.0, ground + 1, 5.0));
         wait = ticks + 10;
      });
      SCRIPT.add(mc -> {
         capture("model-particle", mc);
         visible(mc, "model particle", 570, 300, 710, 385, 150);
      });
      ParticleOrderAcceptance.add(SCRIPT);
   }

   private static void build() {
      if (Boolean.getBoolean("ivf.particleSortOnly")) {
         SCRIPT.add(mc -> shaders("vanilla"));
         SCRIPT.add(mc -> verify());
         SCRIPT.add(mc -> {
            try {
               System.setProperty("ivf.performanceReport", output().resolve("vanilla-batching").toString());
               ParticleBatchAcceptance.verify();
            } catch (Exception var2) {
               throw new RuntimeException(var2);
            }
         });
         SCRIPT.add(mc -> {
            clear(mc);
            view(new Vec3(55.0, 2.0, -5.0), new Vec3(55.0, 0.2, 9.0));
         });
         SCRIPT.add(mc -> overlap(mc));
         SCRIPT.add(mc -> capture("off-axis-overlap", mc));
         SCRIPT.add(mc -> covered(mc));
         SCRIPT.add(mc -> compare(mc, "off-axis-overlap"));
         ParticleOrderAcceptance.add(SCRIPT);
         if (!Boolean.getBoolean("ivf.shaderVanillaOnly")) {
            for (String name : List.of("Anti Aliasing (TAA, FXAA) - v1.0.9 (1).zip", "photon_v1.3b (1).zip", "miniature-shader-2.19.zip")) {
               SCRIPT.add(mc -> shaders(name));
               SCRIPT.add(mc -> verify());
               ParticleOrderAcceptance.add(SCRIPT);
            }
         }

         SCRIPT.add(mc -> shaders("vanilla"));
         SCRIPT.add(mc -> finish("PASS: insertion-independent sprite/model sorting and opaque foreground/background coverage", mc));
      } else if (Boolean.getBoolean("ivf.particlePerf")) {
         SCRIPT.add(mc -> shaders("vanilla"));
         SCRIPT.add(mc -> verify());
         SCRIPT.add(mc -> {
            clear(mc);
            view(new Vec3(55.0, 2.0, -5.0), new Vec3(55.0, 1.0, 6.0));
         });
         SCRIPT.add(mc -> {
            ParticleOrderBenchmark.start(mc, ground);
            wait = ticks + 100000;
         });
         SCRIPT.add(mc -> finish("PASS: completed swap timing, legacy/fixed/fixed/legacy in pure-sprite and mixed scenes", mc));
      } else if (Boolean.getBoolean("ivf.shaderModelOnly")) {
         SCRIPT.add(mc -> shaders("photon_v1.3b (1).zip"));
         SCRIPT.add(mc -> verify());
         SCRIPT.add(mc -> {
            clear(mc);
            view(new Vec3(55.0, 2.0, -5.0), new Vec3(55.0, 0.2, 9.0));
         });
         SCRIPT.add(mc -> {
            background = pixels(mc);
            JsonObject d = new JsonObject();
            d.addProperty("model", "mtsofficialpack:objmodels/bullets/3dscrap/metalscrap1.obj");
            d.addProperty("texture", "mtsofficialpack:textures/bullets/3dscrap/metalscrap1.png");
            d.addProperty("scale", 4);
            d.addProperty("transparency", 1);
            d.addProperty("renderingOrientation", "fixed");
            fixture(mc, d, new Vec3(55.0, ground + 1, 5.0));
            wait = ticks + 35;
         });
         SCRIPT.add(mc -> {
            capture("model-particle", mc);
            visible(mc, "model particle", 570, 300, 710, 385, 150);
            finish("PASS: Photon model particle visible", mc);
         });
      } else {
         SCRIPT.add(mc -> shaders("vanilla"));
         SCRIPT.add(mc -> {
            try {
               System.setProperty("ivf.performanceReport", output().resolve("vanilla-batching").toString());
               ParticleBatchAcceptance.verify();
               LOG.add("PASS: vanilla particle vertex/lighting/model batch acceptance");
            } catch (Exception var2) {
               throw new RuntimeException(var2);
            }
         });
         scenes();
         if (!Boolean.getBoolean("ivf.shaderVanillaOnly")) {
            for (String name : List.of("Anti Aliasing (TAA, FXAA) - v1.0.9 (1).zip", "photon_v1.3b (1).zip", "miniature-shader-2.19.zip")) {
               SCRIPT.add(mc -> shaders(name));
               scenes();
            }
         }

         SCRIPT.add(mc -> shaders("vanilla"));
         SCRIPT.add(
            mc -> {
               verify();
               finish(
                  "PASS: fleet, visible sprites/models, covered marks and fire; "
                     + (Boolean.getBoolean("ivf.shaderVanillaOnly") ? "vanilla only" : "three active shader packs and after disabling shaders"),
                  mc
               );
            }
         );
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent e) {
      if (ENABLED && !done && e.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (ticks > 7000) {
               throw new IllegalStateException("Timeout stage=" + stage + " step=" + index);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(7);
               mc.options.simulationDistance().set(5);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF shader compatibility", GameType.SPECTATOR, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-shaders-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(675L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               stage = 1;
               build();
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               IntegratedServer s = mc.getSingleplayerServer();
               action = CompletableFuture.runAsync(() -> {
                  ServerLevel level = s.overworld();

                  for (int x = -4; x <= 4; x++) {
                     for (int z = -2; z <= 3; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  ground = level.getHeight(Types.MOTION_BLOCKING, 0, 0);
                  level.setDayTime(6000L);
                  Su25Entity.spawn(level, 0.0, ground, 0.0, 0.0F);
                  Ah1zEntity.spawn(level, 20.0, ground, 0.0, 0.0F);
                  Bmp2Entity.spawn(level, -20.0, ground + 1.2, 0.0, 0.0F);
                  HumveeEntity.spawn(level, -40.0, ground + 1, 0.0, 0.0F);

                  for (int x = 51; x <= 59; x++) {
                     for (int z = -3; z <= 15; z++) {
                        level.setBlockAndUpdate(new BlockPos(x, ground - 1, z), Blocks.STONE.defaultBlockState());
                     }
                  }

                  s.getPlayerList().getPlayer(mc.player.getUUID()).connection.teleport(10.0, ground + 8, 0.0, 0.0F, 0.0F);
               }, s);
               mc.options.hideGui = true;
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               stage = 2;
               wait = ticks + 130;
            } else if (stage == 2 && action.isDone() && ticks >= wait) {
               stage = 3;
            } else if (stage == 3 && ticks >= wait && index < SCRIPT.size()) {
               SCRIPT.get(index++).accept(mc);
            }
         } catch (Throwable var4) {
            var4.printStackTrace();
            finish("FAIL: " + var4 + " step=" + index, mc);
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      done = true;

      try {
         Files.createDirectories(output());
         if (result.startsWith("FAIL")) {
            capture("failure", mc);
         }

         LOG.add(result);
         Files.writeString(output().resolve("result.txt"), String.join("\n", LOG) + "\n");
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF SHADER SMOKE " + result);
      mc.stop();
   }
}
