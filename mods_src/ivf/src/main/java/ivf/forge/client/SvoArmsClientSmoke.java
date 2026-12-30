package ivf.forge.client;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.datafixers.util.Either;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.forge.client.audio.VehicleAudioClient;
import ivf.forge.client.audio.WeaponFxAudio;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.forge.fire.GroundFires;
import ivf.forge.launcher.LauncherRegistry;
import ivf.forge.launcher.TowedGunEntity;
import ivf.forge.launcher.Zu23Entity;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.Bmp2Weapons;
import ivf.forge.vehicle.HitMarks;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.IvfSettings;
import ivf.forge.vehicle.ModuleHits;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.TrackedNetwork;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WeaponNetwork;
import ivf.forge.vehicle.WinterGround;
import ivf.forge.wreck.VehicleWreckEntity;
import ivf.forge.wreck.VehicleWrecks;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.humvee.RocketFlight;
import ivf.physics.tracks.TrackedSpec;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.Holder.Kind;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class SvoArmsClientSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.svoSmoke");
   private static final String ATGM = System.getProperty("ivf.svoAtgm", "false");
   private static final boolean ATGM_ON = ATGM.equals("true") || ATGM.equals("only");
   private static final boolean ATGM_ONLY = ATGM.equals("only");
   private static final String TRACERS = System.getProperty("ivf.svoTracers", "false");
   private static final boolean TRACERS_ON = TRACERS.equals("true") || TRACERS.equals("only");
   private static final boolean TRACERS_ONLY = TRACERS.equals("only");
   private static final String COOKOFF = System.getProperty("ivf.svoCookOff", "false");
   private static final boolean COOKOFF_ON = COOKOFF.equals("true") || COOKOFF.equals("only");
   private static final boolean COOKOFF_ONLY = COOKOFF.equals("only");
   private static final String TOWED = System.getProperty("ivf.svoTowed", "false");
   private static final boolean TOWED_ON = TOWED.equals("true") || TOWED.equals("only");
   private static final boolean TOWED_ONLY = TOWED.equals("only");
   private static final String SPRUT_TOS = System.getProperty("ivf.svoSprutTos", "false");
   private static final boolean SPRUT_TOS_ON = SPRUT_TOS.equals("true") || SPRUT_TOS.equals("only");
   private static final boolean SPRUT_TOS_ONLY = SPRUT_TOS.equals("only");
   private static final String WRECK = System.getProperty("ivf.svoWreck", "false");
   private static final boolean WRECK_ON = WRECK.equals("true") || WRECK.equals("only");
   private static final boolean WRECK_ONLY = WRECK.equals("only");
   private static final String R145K = System.getProperty("ivf.svoR145k", "false");
   private static final boolean R145K_ON = R145K.equals("true") || R145K.equals("only");
   private static final boolean R145K_ONLY = R145K.equals("only");
   private static final String R145L = System.getProperty("ivf.svoR145l", "false");
   private static final boolean R145L_ON = R145L.equals("true") || R145L.equals("only");
   private static final boolean R145L_ONLY = R145L.equals("only");
   private static final String R145N = System.getProperty("ivf.svoR145n", "false");
   private static final boolean R145N_ON = R145N.equals("true") || R145N.equals("only");
   private static final boolean R145N_ONLY = R145N.equals("only");
   private static final String R145O = System.getProperty("ivf.svoR145o", "false");
   private static final boolean R145O_ON = R145O.equals("true") || R145O.equals("only");
   private static final boolean R145O_ONLY = R145O.equals("only");
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> notes = new ArrayList<>();
   private static final Map<String, UUID> ids = new ConcurrentHashMap<>();
   private static final AtomicInteger vehicleHits = new AtomicInteger();
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static int ground;
   private static boolean done;
   private static String pending;
   private static BooleanSupplier until;
   private static int untilEnd;
   private static CompletableFuture<Void> action;
   private static final Object[][] COOKOFF_LANES = new Object[][]{
      {"co-bmp", TrackedSpec.BMP2, TrackedSpec.BMP2, Bmp2Weapons.Ammo.AP, 2, -150},
      {"co-t72", TrackedSpec.T72A, TrackedSpec.T72A, Bmp2Weapons.Ammo.APFSDS_125, 1, -190},
      {"co-btr", TrackedSpec.BMP2, null, Bmp2Weapons.Ammo.AP, 2, -230}
   };
   private static long aimSequence = 1L;
   private static Vec3 tosPoint = Vec3.ZERO;
   private static final List<Vec3> tosBursts = new CopyOnWriteArrayList<>();
   private static long sprutSequence = 1L;
   private static int vanillaHeard;
   private static Vec3 k82 = Vec3.ZERO;
   private static Vec3 k120 = Vec3.ZERO;
   private static Vec3 kPoint = Vec3.ZERO;
   private static final Object[][] R145N_VEHICLES = new Object[][]{
      {"bmp2", TrackedSpec.BMP2},
      {"bmp2m", TrackedSpec.BMP2M},
      {"t72a", TrackedSpec.T72A},
      {"t64b", TrackedSpec.T64B},
      {"t64bm2", TrackedSpec.T64BM2},
      {"t84", TrackedSpec.T84},
      {"leo", TrackedSpec.LEOPARD2A6},
      {"m1a2", TrackedSpec.M1A2},
      {"m2a3", TrackedSpec.M2A3},
      {"bmd4m", TrackedSpec.BMD4M},
      {"tos", TrackedSpec.TOS1A},
      {"btr80up", HumveeVariant.BTR80UP},
      {"btr80a", HumveeVariant.BTR80A},
      {"sprut", HumveeVariant.SPRUTB},
      {"m2", HumveeVariant.M1167_M2},
      {"dshk", HumveeVariant.M1167_DSHK},
      {"mk19", HumveeVariant.M1167_MK19},
      {"crows", HumveeVariant.M1167_CROWS},
      {"tigr", HumveeVariant.TIGR_M},
      {"s60", HumveeVariant.URAL4320_S60},
      {"grad", HumveeVariant.BM21}
   };
   private static Vec3 podnosLanding = Vec3.ZERO;
   private static final List<Vec3> towedBursts = new CopyOnWriteArrayList<>();
   private static final Object[][] WRECK_LANES = new Object[][]{
      {"w-humvee", HumveeVariant.M1167, null, 300},
      {"w-btr", HumveeVariant.BTR80UP, null, 314},
      {"w-t72", null, TrackedSpec.T72A, 330},
      {"w-bmp", null, TrackedSpec.BMP2, 346}
   };

   private SvoArmsClientSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.svoReport", "svo-smoke"));
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static ServerPlayer player(MinecraftServer s) {
      return s.getPlayerList().getPlayer(Minecraft.getInstance().player.getUUID());
   }

   private static void step(int delay, Consumer<Minecraft> body) {
      SCRIPT.add(mc -> {
         body.accept(mc);
         wait = ticks + delay;
      });
   }

   private static void shot(String name) {
      pending = name;
   }

   private static void note(String line) {
      synchronized (notes) {
         notes.add(line);
      }

      System.out.println("IVF SVO smoke: " + line);
   }

   private static Entity client(Minecraft mc, String key) {
      UUID id = ids.get(key);
      if (id != null && mc.level != null) {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e.getUUID().equals(id)) {
               return e;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static Entity serverEntity(MinecraftServer s, String key) {
      UUID id = ids.get(key);
      return id == null ? null : s.overworld().getEntity(id);
   }

   private static void lookAt(Minecraft mc, Vec3 point) {
      Vec3 d = point.subtract(mc.player.getEyePosition());
      mc.player.setYRot((float)(-Math.toDegrees(Math.atan2(d.x, d.z))));
      mc.player.setXRot((float)(-Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)))));
      mc.player.setYHeadRot(mc.player.getYRot());
   }

   private static void camera(ServerLevel level, String key, Vec3 at, Vec3 look) {
      ArmorStand stand = new ArmorStand(level, at.x, at.y - 1.62 + 0.0, at.z);
      Vec3 d = look.subtract(at);
      float yaw = (float)(-Math.toDegrees(Math.atan2(d.x, d.z)));
      float pitch = (float)(-Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))));
      stand.setInvisible(true);
      stand.setNoGravity(true);
      stand.setYRot(yaw);
      stand.setYHeadRot(yaw);
      stand.setYBodyRot(yaw);
      stand.setXRot(pitch);
      level.addFreshEntity(stand);
      ids.put(key, stand.getUUID());
   }

   private static void diag(Minecraft mc, String label) {
      Camera cam = mc.gameRenderer.getMainCamera();
      Entity ce = mc.getCameraEntity();
      note(
         label
            + ": camera "
            + (ce == null ? "null" : ce.getClass().getSimpleName() + " " + ce.position())
            + " eye "
            + cam.getPosition()
            + " yaw "
            + cam.getYRot()
            + " pitch "
            + cam.getXRot()
            + "; player "
            + mc.player.position()
            + " on "
            + mc.player.getVehicle()
            + "; screen "
            + mc.screen
            + "; paused "
            + mc.isPaused()
            + "; attack "
            + mc.options.keyAttack.isDown()
            + "; sections "
            + mc.levelRenderer.getChunkStatistics()
      );
      IntegratedServer s = mc.getSingleplayerServer();
      s.execute(
         () -> {
            Zu23Entity gun = (Zu23Entity)serverEntity(s, "zu");
            ServerPlayer p = player(s);

            String trigger;
            try {
               Field f = Zu23Entity.class.getDeclaredField("trigger");
               f.setAccessible(true);
               trigger = String.valueOf(f.get(gun));
            } catch (ReflectiveOperationException var6) {
               trigger = "?";
            }

            note(
               label
                  + " server: gun "
                  + gun.position()
                  + " ammo "
                  + gun.ammo()
                  + " shots "
                  + gun.shots()
                  + " reload "
                  + gun.reloadTicks()
                  + " trigger "
                  + trigger
                  + " rider "
                  + gun.getFirstPassenger()
                  + " yaw "
                  + gun.turretYaw()
                  + " pitch "
                  + gun.pitch()
                  + " age "
                  + gun.tickCount
                  + "; player "
                  + p.position()
                  + " on "
                  + p.getVehicle()
                  + "; rounds "
                  + MountedWeapons.rounds(s.overworld())
            );
         }
      );
   }

   private static void trigger(Minecraft mc, boolean down) {
      IntegratedServer s = mc.getSingleplayerServer();
      s.execute(() -> ((Zu23Entity)serverEntity(s, "zu")).setTrigger(down));
   }

   private static void view(Minecraft mc, String key) {
      Entity e = client(mc, key);
      if (e != null) {
         lattice(e);
         mc.setCameraEntity(e);
      } else {
         note("no camera " + key);
      }
   }

   private static void ownView(Minecraft mc) {
      lattice(null);
      mc.setCameraEntity(mc.player);
   }

   private static void lattice(Entity e) {
      try {
         Class<?> client = Class.forName("dev.lazurite.lattice.impl.client.LatticeClient");
         if (e == null) {
            client.getMethod("resetViewPointToPlayer").invoke(null);
         } else {
            Object packet = Class.forName("dev.lazurite.lattice.impl.network.SetViewPointPacket")
               .getConstructor(boolean.class, int.class)
               .newInstance(true, e.getId());
            client.getMethod("handleSetViewPointPacket", packet.getClass()).invoke(null, packet);
         }
      } catch (ClassNotFoundException var3) {
      } catch (RuntimeException | ReflectiveOperationException var4) {
         note("Lattice view point: " + var4);
      }
   }

   private static void wall(ServerLevel level, int x0, int x1, int y0, int y1, int z) {
      for (int x = x0; x <= x1; x++) {
         for (int y = y0; y <= y1; y++) {
            level.setBlockAndUpdate(new BlockPos(x, y, z), Blocks.STONE.defaultBlockState());
         }
      }
   }

   private static Entity foreign(ServerLevel level, String id, double x, double y, double z) {
      EntityType<?> type = (EntityType<?>)ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(id));
      if (type != null && new ResourceLocation(id).equals(ForgeRegistries.ENTITY_TYPES.getKey(type))) {
         Entity e = type.create(level);
         if (e == null) {
            return null;
         } else {
            e.moveTo(x, y, z, 0.0F, 0.0F);
            return e;
         }
      } else {
         return null;
      }
   }

   private static void build() {
      if (R145O_ONLY) {
         r145o();
         step(20, mc -> finish("PASS", mc));
      } else if (R145N_ONLY) {
         r145n();
         step(20, mc -> finish("PASS", mc));
      } else if (R145L_ONLY) {
         r145l();
         step(20, mc -> finish("PASS", mc));
      } else if (R145K_ONLY) {
         r145k();
         step(20, mc -> finish("PASS", mc));
      } else if (WRECK_ONLY) {
         wrecks();
         step(20, mc -> finish("PASS", mc));
      } else if (SPRUT_TOS_ONLY) {
         sprutTos();
         step(20, mc -> finish("PASS", mc));
      } else if (TOWED_ONLY) {
         towed();
         step(20, mc -> finish("PASS", mc));
      } else if (COOKOFF_ONLY) {
         cookOffs();
         step(20, mc -> finish("PASS", mc));
      } else if (TRACERS_ONLY) {
         tracers();
         step(20, mc -> finish("PASS", mc));
      } else if (ATGM_ONLY) {
         atgm();
         step(20, mc -> finish("PASS", mc));
      } else {
         step(10, mc -> server(s -> {
            ServerPlayer p = player(s);
            Zu23Entity gun = (Zu23Entity)serverEntity(s, "zu");
            gun.setAmmo(100);
            p.startRiding(gun, true);
         }));
         step(20, mc -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            Entity h = client(mc, "humvee");
            if (h != null) {
               lookAt(mc, h.getBoundingBox().getCenter());
            }
         });
         step(30, mc -> {
            diag(mc, "seat");
            view(mc, "camZu");
         });
         step(10, mc -> {
            diag(mc, "camZu");
            shot("01-zu23-ready");
         });
         step(2, mc -> trigger(mc, true));
         step(2, mc -> shot("02-zu23-fire-t2"));
         step(3, mc -> shot("03-zu23-fire-t5"));
         step(8, mc -> {
            diag(mc, "burst");
            shot("04-zu23-fire-t13");
         });
         step(10, mc -> {
            view(mc, "camHumvee");
            IntegratedServer s = mc.getSingleplayerServer();
            s.execute(() -> note("ZU after the first 13 ticks of the burst: " + ((Zu23Entity)serverEntity(s, "zu")).shots() + " shots"));
         });
         step(2, mc -> {
            diag(mc, "camHumvee");
            shot("05-zu23-hits-humvee");
         });
         step(5, mc -> shot("06-zu23-hits-humvee-2"));
         step(3, mc -> {
            trigger(mc, false);
            ownView(mc);
            mc.options.hideGui = false;
         });
         step(10, mc -> shot("07-zu23-seat-smoke"));
         step(20, mc -> {
            mc.options.hideGui = true;
            note("Humvee: " + vehicleHits.get() + " vehicle hits recorded after the first burst");
         });
         step(5, mc -> server(s -> ((Zu23Entity)serverEntity(s, "zu")).setAmmo(100)));
         step(30, mc -> {
            Entity d = client(mc, "shahed");
            if (d != null) {
               lookAt(mc, d.getBoundingBox().getCenter());
            } else {
               note("no Shahed on the client (Shaded War missing?)");
            }
         });
         step(20, mc -> view(mc, "camSky"));
         step(2, mc -> trigger(mc, true));
         step(4, mc -> shot("08-zu23-at-shahed"));
         step(8, mc -> shot("09-zu23-at-shahed-2"));
         step(10, mc -> shot("10-zu23-at-shahed-3"));
         step(
            20,
            mc -> {
               trigger(mc, false);
               server(
                  s -> {
                     Entity d = serverEntity(s, "shahed");
                     note(
                        "Shahed after the burst: "
                           + (d != null && !d.isRemoved() ? "alive, flags=" + flags(d) + " y=" + Math.round(d.getY() - ground) : "destroyed (removed)")
                     );
                  }
               );
            }
         );
         step(30, mc -> shot("11-zu23-shahed-after"));
         step(5, mc -> server(s -> ((Zu23Entity)serverEntity(s, "zu")).setAmmo(100)));
         step(30, mc -> {
            Entity h = client(mc, "mi8");
            if (h != null) {
               lookAt(mc, h.getBoundingBox().getCenter().add(0.0, 0.5, 0.0));
            }
         });
         step(2, mc -> {
            view(mc, "camMi8");
            trigger(mc, true);
         });
         step(10, mc -> shot("12-zu23-at-mi8"));
         step(40, mc -> shot("13-zu23-at-mi8-2"));
         step(
            10,
            mc -> {
               trigger(mc, false);
               server(
                  s -> note(
                     "Mi-8 after 100 rounds: " + (serverEntity(s, "mi8") instanceof Mi8Entity m ? (m.wrecked() ? "WRECKED" : "standing, not wrecked") : "gone")
                  )
               );
            }
         );
         step(5, mc -> server(s -> ((Zu23Entity)serverEntity(s, "zu")).setAmmo(100)));
         step(30, mc -> {
            ownView(mc);
            Entity d = client(mc, "fpv");
            if (d != null) {
               lookAt(mc, d.getBoundingBox().getCenter());
            } else {
               note("no FPV drone on the client");
            }
         });
         step(2, mc -> trigger(mc, true));
         step(4, mc -> shot("14-zu23-at-fpv"));
         step(12, mc -> {
            trigger(mc, false);
            server(s -> {
               Entity d = serverEntity(s, "fpv");
               note("FPV after the burst: " + (d != null && !d.isRemoved() ? "still there" : "destroyed (removed)"));
            });
         });
         step(5, mc -> server(s -> {
            s.overworld().setDayTime(18000L);
            ((Zu23Entity)serverEntity(s, "zu")).setAmmo(100);
         }));
         step(30, mc -> {
            mc.player.setYRot(20.0F);
            mc.player.setYHeadRot(20.0F);
            mc.player.setXRot(-38.0F);
         });
         step(25, mc -> {
            view(mc, "camNight");
            trigger(mc, true);
         });
         step(6, mc -> shot("15-zu23-night-tracers"));
         step(10, mc -> shot("16-zu23-night-tracers-2"));
         step(14, mc -> shot("17-zu23-night-bursts"));
         step(10, mc -> {
            trigger(mc, false);
            server(s -> s.overworld().setDayTime(6000L));
            ownView(mc);
         });
         step(10, mc -> server(s -> player(s).stopRiding()));
         tracked("t72", Bmp2Weapons.Ammo.HE_125, 1, 0);
         tracked("t72", Bmp2Weapons.Ammo.HEAT_125, 1, 1);
         tracked("abrams", Bmp2Weapons.Ammo.HEAT_120, 1, 0);
         tracked("bmp2", Bmp2Weapons.Ammo.HE, 10, 0);
         tracked("bradley", Bmp2Weapons.Ammo.HE_25, 6, 0);
         if (ATGM_ON) {
            atgm();
         }

         if (TRACERS_ON) {
            tracers();
         }

         if (COOKOFF_ON) {
            cookOffs();
         }

         if (TOWED_ON) {
            towed();
         }

         if (SPRUT_TOS_ON) {
            sprutTos();
         }

         if (WRECK_ON) {
            wrecks();
         }

         if (R145K_ON && !R145K_ONLY) {
            r145k();
         }

         if (R145L_ON && !R145L_ONLY) {
            r145l();
         }

         if (R145N_ON && !R145N_ONLY) {
            r145n();
         }

         if (R145O_ON && !R145O_ONLY) {
            r145o();
         }

         step(20, mc -> finish("PASS", mc));
      }
   }

   private static Entity cookOffTarget(MinecraftServer s, String key) {
      return serverEntity(s, key + "-target");
   }

   private static boolean clientCookingOff(Minecraft mc, String key) {
      Entity e = client(mc, key + "-target");
      return e instanceof Bmp2Entity b ? (b.fx() & 8) != 0 : e instanceof HumveeEntity h && (h.fx() & 8) != 0;
   }

   private static void cookOffs() {
      for (Object[] lane : COOKOFF_LANES) {
         trackedGunner((String)lane[0]);
      }

      step(5, mc -> server(s -> {
         ModuleHits.rolls = () -> 0.0;
         ModuleHits.chances = c -> note("cook-off chance rolled " + String.format(Locale.ROOT, "%.2f", c));
      }));

      for (String[] time : new String[][]{{"6000", "day"}, {"13000", "dusk"}}) {
         for (Object[] lane : COOKOFF_LANES) {
            String key = (String)lane[0];
            String tod = time[1];
            TrackedSpec targetSpec = (TrackedSpec)lane[2];
            Bmp2Weapons.Ammo ammo = (Bmp2Weapons.Ammo)lane[3];
            int rounds = (Integer)lane[4];
            int x = (Integer)lane[5];
            step(
               10,
               mc -> server(
                  s -> {
                     ServerLevel level = s.overworld();
                     level.setDayTime(Long.parseLong(time[0]));
                     Entity old = cookOffTarget(s, key);
                     if (old != null) {
                        old.discard();
                     }

                     Entity target = (Entity)(targetSpec != null
                        ? Bmp2Entity.spawn(level, x + 0.5, ground + 0.05, 60.5, 90.0F, targetSpec)
                        : HumveeEntity.spawn(level, x + 0.5, ground + 0.4, 60.5, 90.0F, HumveeVariant.BTR80UP, HumveeLivery.GREEN));
                     if (target == null) {
                        note(key + ": the target did not spawn");
                     } else {
                        ids.put(key + "-target", target.getUUID());
                     }

                     player(s).teleportTo(level, x + 0.5, ground, 22.0, 0.0F, 0.0F);
                  }
               )
            );
            step(40, mc -> server(s -> {
               Entity target = cookOffTarget(s, key);
               Bmp2Entity b = (Bmp2Entity)serverEntity(s, key);
               Entity gunner = b.getPassengers().stream().filter(p -> p instanceof Player plx && b.seat(plx) == b.gunnerSeat()).findFirst().orElse(null);
               ivf.physics.math.Vec3 at = target instanceof Bmp2Entity t ? t.stowagePoint() : (target instanceof HumveeEntity h ? h.stowagePoint() : null);
               if (at != null && gunner instanceof Player pl) {
                  b.control(pl, new TrackedNetwork.Controls(b.getId(), aimSequence++, 0.0F, 0.0F, false, false, false, 0.0F, 0.0F, false, -1, false, at));
               }

               note(key + "-" + tod + ": aims at the stowage " + at);
            }));
            step(30, mc -> {
               view(mc, key + "-cam");
               TracerClient.resetCost();
            });

            for (int i = 0; i < rounds; i++) {
               trackedRound(key, ammo, 3);
            }

            waitUntil(30, () -> clientCookingOff(Minecraft.getInstance(), key));
            step(1, mc -> server(s -> {
               Entity t = cookOffTarget(s, key);
               boolean on = t instanceof Bmp2Entity b ? b.cookingOff() : t instanceof HumveeEntity h && h.cookingOff();
               if (!on && t != null && !t.isRemoved()) {
                  DamageSource source = s.overworld().damageSources().explosion(null, null);
                  if (t instanceof Bmp2Entity bx) {
                     bx.startCookOff(source);
                  } else if (t instanceof HumveeEntity hx) {
                     hx.startCookOff(source);
                  }

                  note(key + "-" + tod + ": the burst did not set it off, started by hand");
               } else {
                  note(key + "-" + tod + ": " + (on ? "the hit set it off" : "the target is gone"));
               }
            }));
            waitUntil(40, () -> clientCookingOff(Minecraft.getInstance(), key));
            step(6, mc -> shot("co-" + tod + "-" + key + "-1-hit-burning"));
            long[] before = new long[2];
            step(1, mc -> before[0] = TracerClient.stowageBursts());
            waitUntil(60, () -> TracerClient.stowageBursts() > before[0]);
            step(1, mc -> shot("co-" + tod + "-" + key + "-2-burst"));
            step(1, mc -> before[1] = TracerClient.detonations());
            waitUntil(100, () -> TracerClient.detonations() > before[1]);
            step(0, mc -> shot("co-" + tod + "-" + key + "-3-flash"));
            step(2, mc -> shot("co-" + tod + "-" + key + "-4-fireball"));
            step(6, mc -> shot("co-" + tod + "-" + key + "-5-fireball-b"));
            step(14, mc -> {
               note(key + "-" + tod + " after the end: sparks alive " + TracerClient.sparksAlive() + "; " + TracerClient.frameCost());
               shot("co-" + tod + "-" + key + "-6-embers");
            });
            step(30, mc -> shot("co-" + tod + "-" + key + "-7-embers-falling"));
            step(60, mc -> {
               note(key + "-" + tod + " 5 s after: " + TracerClient.frameCost());
               shot("co-" + tod + "-" + key + "-8-wreck");
            });
            step(30, mc -> {
               ownView(mc);
               server(s -> {
                  Entity t = cookOffTarget(s, key);
                  note(key + "-" + tod + ": target " + (t != null && !t.isRemoved() ? "still there" : "destroyed"));
               });
            });
         }
      }

      step(10, mc -> {
         server(s -> {
            ModuleHits.rolls = null;
            ModuleHits.chances = c -> {};
            s.overworld().setDayTime(6000L);
         });
         note("cook-offs in all: " + TracerClient.diagnostics());
      });
   }

   private static void trackedGunner(String key) {
      step(
         5,
         mc -> server(
            s -> {
               Bmp2Entity b = (Bmp2Entity)serverEntity(s, key);
               if (b == null) {
                  note(key + ": no vehicle");
               } else {
                  if (b.getPassengers().stream().noneMatch(p -> b.seat(p) == b.gunnerSeat())) {
                     FakePlayer gunner = FakePlayerFactory.get(
                        s.overworld(), new GameProfile(UUID.nameUUIDFromBytes(("ivf-svo-" + key).getBytes()), "ivf-svo-" + key)
                     );
                     gunner.moveTo(b.getX(), b.getY() + 1.0, b.getZ());
                     if (!b.mount(gunner, b.gunnerSeat())) {
                        note(key + ": the fake gunner was not seated");
                     }
                  }
               }
            }
         )
      );
   }

   private static void trackedRound(String key, Bmp2Weapons.Ammo ammo, int wait) {
      step(wait, mc -> server(s -> {
         Bmp2Entity b = (Bmp2Entity)serverEntity(s, key);
         Entity gunner = b.getPassengers().stream().filter(p -> p instanceof Player pl && b.seat(pl) == b.gunnerSeat()).findFirst().orElse(null);
         if (!(gunner instanceof LivingEntity l && MountedWeapons.fireTracked(b, l, ammo))) {
            note(key + ": " + ammo + " not fired");
         }

         b.resupply();
      }));
   }

   private static void trackedAim(String key, double x, double y, double z, int wait) {
      step(
         wait,
         mc -> server(
            s -> {
               Bmp2Entity b = (Bmp2Entity)serverEntity(s, key);
               Entity gunner = b.getPassengers().stream().filter(p -> p instanceof Player plx && b.seat(plx) == b.gunnerSeat()).findFirst().orElse(null);
               if (gunner instanceof Player pl) {
                  b.control(
                     pl,
                     new TrackedNetwork.Controls(
                        b.getId(), aimSequence++, 0.0F, 0.0F, false, false, false, 0.0F, 0.0F, false, -1, false, new ivf.physics.math.Vec3(x, ground + y, z)
                     )
                  );
               }
            }
         )
      );
   }

   private static void tracerShot(String name) {
      note(name + ": " + TracerClient.diagnostics());
      shot(name);
   }

   private static void tracers() {
      trackedGunner("tr-bmp");
      trackedGunner("tr-t72");
      trackedGunner("t72");
      trackedAim("tr-bmp", -59.5, 14.0, 420.0, 2);
      trackedAim("tr-t72", -99.5, 12.0, 480.0, 2);
      step(10, mc -> server(s -> {
         Zu23Entity gun = (Zu23Entity)serverEntity(s, "zu");
         gun.setAmmo(100);
         player(s).startRiding(gun, true);
      }));
      step(20, mc -> {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         mc.player.setYRot(20.0F);
         mc.player.setYHeadRot(20.0F);
         mc.player.setXRot(-38.0F);
      });
      String[][] times = new String[][]{{"6000", "day"}, {"13000", "dusk"}, {"18000", "night"}};

      for (String[] time : times) {
         String tod = time[1];
         step(30, mc -> server(s -> s.overworld().setDayTime(Long.parseLong(time[0]))));
         step(20, mc -> view(mc, "tr-side"));

         for (int i = 0; i < 8; i++) {
            trackedRound("tr-bmp", Bmp2Weapons.Ammo.AP, 2);
         }

         waitUntil(20, () -> TracerClient.seen(TracerClient.Kind.CANNON));
         step(1, mc -> tracerShot("tr-" + tod + "-1-bmp-30mm-side"));
         step(20, mc -> view(mc, "tr-behind-bmp"));

         for (int i = 0; i < 16; i++) {
            trackedRound("tr-bmp", Bmp2Weapons.Ammo.PKT, 2);
         }

         waitUntil(20, () -> TracerClient.seen(TracerClient.Kind.RIFLE));
         step(1, mc -> tracerShot("tr-" + tod + "-2-bmp-pkt-behind"));
         step(40, mc -> note("next"));

         for (int i = 0; i < 8; i++) {
            trackedRound("tr-bmp", Bmp2Weapons.Ammo.AP, 2);
         }

         waitUntil(20, () -> TracerClient.seen(TracerClient.Kind.CANNON));
         step(1, mc -> tracerShot("tr-" + tod + "-3-bmp-30mm-behind"));
         step(30, mc -> view(mc, "tr-side"));
         trackedRound("tr-t72", Bmp2Weapons.Ammo.APFSDS_125, 0);
         waitUntil(40, () -> TracerClient.seen(TracerClient.Kind.TANK));
         step(1, mc -> tracerShot("tr-" + tod + "-4-t72-apfsds-side"));
         step(30, mc -> view(mc, "tr-behind-t72"));
         trackedRound("tr-t72", Bmp2Weapons.Ammo.HE_125, 0);
         waitUntil(40, () -> TracerClient.seen(TracerClient.Kind.TANK));
         step(2, mc -> tracerShot("tr-" + tod + "-5-t72-he-behind"));
         step(40, mc -> note("next"));

         for (int i = 0; i < 12; i++) {
            trackedRound("tr-t72", Bmp2Weapons.Ammo.NSVT, 2);
         }

         waitUntil(20, () -> TracerClient.seen(TracerClient.Kind.HMG));
         step(1, mc -> tracerShot("tr-" + tod + "-6-t72-nsvt-behind"));
         step(20, mc -> view(mc, "camNight"));
         step(2, mc -> trigger(mc, true));
         step(8, mc -> tracerShot("tr-" + tod + "-7-zu23"));
         step(6, mc -> {
            trigger(mc, false);
            server(s -> ((Zu23Entity)serverEntity(s, "zu")).setAmmo(100));
         });
         step(40, mc -> ownView(mc));
      }

      trackedAim("tr-bmp", -59.5, 1.2, 75.5, 2);

      for (String[] time : new String[][]{{"6000", "day"}, {"13000", "dusk"}}) {
         step(30, mc -> server(s -> s.overworld().setDayTime(Long.parseLong(time[0]))));
         step(30, mc -> view(mc, "tr-armor"));
         long[] before = new long[1];
         step(1, mc -> before[0] = TracerClient.armorHits());

         for (int i = 0; i < 4; i++) {
            trackedRound("tr-bmp", Bmp2Weapons.Ammo.AP, 2);
         }

         waitUntil(40, () -> TracerClient.armorHits() > before[0]);
         step(1, mc -> tracerShot("tr-" + time[1] + "-9-armor-ap"));
         step(2, mc -> tracerShot("tr-" + time[1] + "-9-armor-ap-b"));
         step(30, mc -> before[0] = TracerClient.armorHits());

         for (int i = 0; i < 4; i++) {
            trackedRound("tr-bmp", Bmp2Weapons.Ammo.HE, 2);
         }

         waitUntil(40, () -> TracerClient.armorHits() > before[0]);
         step(1, mc -> tracerShot("tr-" + time[1] + "-9-armor-he"));
         step(30, mc -> tracerShot("tr-" + time[1] + "-9-armor-after"));
         step(40, mc -> ownView(mc));
      }

      trackedAim("tr-bmp", -57.5, 0.0, 52.0, 2);

      for (String[] time : new String[][]{{"6000", "day"}, {"13000", "dusk"}}) {
         step(30, mc -> server(s -> s.overworld().setDayTime(Long.parseLong(time[0]))));
         step(30, mc -> view(mc, "tr-ground"));

         for (int i = 0; i < 3; i++) {
            trackedRound("tr-bmp", Bmp2Weapons.Ammo.HE, 2);
         }

         step(2, mc -> tracerShot("tr-" + time[1] + "-10-he-ground"));
         step(4, mc -> tracerShot("tr-" + time[1] + "-10-he-ground-b"));
         step(30, mc -> tracerShot("tr-" + time[1] + "-10-he-ground-after"));
         step(20, mc -> ownView(mc));
      }

      for (String[] time : new String[][]{{"18000", "night"}, {"6000", "day"}}) {
         step(30, mc -> server(s -> s.overworld().setDayTime(Long.parseLong(time[0]))));
         step(20, mc -> view(mc, "wall-t72"));
         long[] before = new long[1];
         step(1, mc -> before[0] = TracerClient.flashes());
         trackedRound("t72", Bmp2Weapons.Ammo.HE_125, 0);
         waitUntil(60, () -> TracerClient.flashes() > before[0]);
         step(1, mc -> tracerShot("tr-" + time[1] + "-8-t72-hit-flash"));
         step(40, mc -> ownView(mc));
      }

      step(10, mc -> {
         server(s -> player(s).stopRiding());
         note("tracers in all: " + TracerClient.diagnostics());
         note("projectiles: " + ProjectileClient.diagnostics());
         server(s -> s.overworld().setDayTime(6000L));
      });
   }

   private static void fireAtgm(String label, boolean fake) {
      server(
         s -> {
            Bmp2Entity b = (Bmp2Entity)serverEntity(s, "atgm");
            Entity gunner = (Entity)(fake
               ? b.getPassengers().stream().filter(p -> p instanceof Player pl && b.seat(pl) == b.gunnerSeat()).findFirst().orElse(null)
               : player(s));
            int before = vehicleHits.get();
            b.resupply();
            boolean ok = gunner instanceof LivingEntity l && MountedWeapons.fireTracked(b, l, Bmp2Weapons.Ammo.KORNET);
            note(
               label
                  + ": Kornet fired "
                  + ok
                  + " (rounds in the air "
                  + MountedWeapons.rounds(s.overworld())
                  + ", vehicle hits so far "
                  + before
                  + ", BMP-2M at "
                  + b.position()
                  + ")"
            );
         }
      );
   }

   private static void atgmGunner(boolean fake) {
      server(s -> {
         Bmp2Entity b = (Bmp2Entity)serverEntity(s, "atgm");
         ServerPlayer p = player(s);

         for (Entity rider : List.copyOf(b.getPassengers())) {
            if (b.seat(rider) == b.gunnerSeat()) {
               rider.stopRiding();
            }
         }

         if (fake) {
            if (p.getVehicle() == b) {
               p.stopRiding();
            }

            p.teleportTo(s.overworld(), 166.5, p.getY(), -4.0, 0.0F, 0.0F);
            FakePlayer gunner = FakePlayerFactory.get(s.overworld(), new GameProfile(UUID.nameUUIDFromBytes("ivf-svo-atgm".getBytes()), "ivf-svo-atgm"));
            gunner.moveTo(b.getX(), b.getY() + 1.0, b.getZ());
            if (!b.mount(gunner, b.gunnerSeat())) {
               note("atgm: the fake gunner was not seated");
            }
         } else if (!b.mount(p, b.gunnerSeat())) {
            note("atgm: the player was not seated as the gunner");
         }

         b.weapons().select(Bmp2Weapons.Ammo.KORNET);
      });
   }

   private static void targetBack() {
      server(s -> {
         Entity h = serverEntity(s, "atgmTarget");
         if (h == null || h.isRemoved()) {
            Entity b = serverEntity(s, "atgm");
            HumveeEntity target = HumveeEntity.spawn(s.overworld(), 160.5, b.getY() + 0.4, 160.5, 90.0F, HumveeVariant.M1167, HumveeLivery.GREEN);
            if (target != null) {
               ids.put("atgmTarget", target.getUUID());
            } else {
               note("atgm: the target was not spawned again");
            }
         }
      });
   }

   private static void aimAtTarget(Minecraft mc) {
      Entity h = client(mc, "atgmTarget");
      if (h != null) {
         lookAt(mc, h.getBoundingBox().getCenter());
      } else if (mc.player.getVehicle() != null) {
         Entity b = client(mc, "atgm");
         if (b != null) {
            lookAt(mc, new Vec3(160.5, b.getY() + 1.5, 170.0));
         }
      }
   }

   private static void atgmShot(String name) {
      note(name + ": " + AtgmClient.diagnostics());
      shot(name);
   }

   private static void waitUntil(int max, BooleanSupplier condition) {
      SCRIPT.add(mc -> {
         until = condition;
         untilEnd = ticks + max;
         wait = ticks;
      });
   }

   private static void atgm() {
      step(10, mc -> atgmGunner(false));
      step(20, mc -> {
         ownView(mc);
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         Bmp2Client.optics = true;
         mc.options.hideGui = false;
         aimAtTarget(mc);
      });
      step(
         60,
         mc -> {
            aimAtTarget(mc);
            note(
               "atgm gunner: seat "
                  + (
                     mc.player.getVehicle() instanceof Bmp2Entity b
                        ? b.seat(mc.player) + " of " + b.spec().modelId() + ", load " + b.weapons().selected()
                        : "none"
                  )
            );
         }
      );
      step(1, mc -> fireAtgm("warm-up", false));
      waitUntil(200, () -> AtgmClient.flying() == 0);
      step(10, mc -> targetBack());
      step(100, mc -> aimAtTarget(mc));
      step(1, mc -> fireAtgm("sight early", false));
      waitUntil(200, () -> AtgmClient.flown() > 20.0);
      step(1, mc -> atgmShot("atgm-01-sight-early"));
      waitUntil(200, () -> AtgmClient.flying() == 0);
      step(10, mc -> targetBack());
      step(30, mc -> aimAtTarget(mc));
      step(1, mc -> fireAtgm("sight mid", false));
      waitUntil(200, () -> AtgmClient.flown() > 75.0);
      step(1, mc -> atgmShot("atgm-02-sight-mid"));
      waitUntil(200, () -> AtgmClient.flying() == 0);
      step(2, mc -> {
         atgmShot("atgm-03-sight-hit");
         note("after the sight's Kornets: vehicle hits " + vehicleHits.get());
      });
      step(30, mc -> {
         mc.options.hideGui = true;
         Bmp2Client.optics = false;
         atgmGunner(true);
      });
      step(20, mc -> view(mc, "camAtgmSide"));
      step(1, mc -> fireAtgm("side early", true));
      waitUntil(200, () -> AtgmClient.flown() > 40.0);
      step(1, mc -> atgmShot("atgm-04-side-early"));
      waitUntil(200, () -> AtgmClient.flying() == 0);
      step(30, mc -> note("side: the next Kornet"));
      step(1, mc -> fireAtgm("side near", true));
      waitUntil(200, () -> AtgmClient.flown() > 55.0);
      step(1, mc -> atgmShot("atgm-05-side-near"));
      waitUntil(200, () -> AtgmClient.flying() == 0);
      step(3, mc -> atgmShot("atgm-06-side-hit"));
      step(30, mc -> atgmShot("atgm-07-side-wire-fading"));
      step(30, mc -> server(s -> s.overworld().setDayTime(18000L)));
      step(1, mc -> fireAtgm("night side", true));
      waitUntil(200, () -> AtgmClient.flown() > 60.0);
      step(1, mc -> atgmShot("atgm-08-night-side"));
      waitUntil(200, () -> AtgmClient.flying() == 0);
      step(10, mc -> targetBack());
      step(30, mc -> {
         ownView(mc);
         atgmGunner(false);
      });
      step(30, mc -> {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         mc.options.hideGui = false;
         Bmp2Client.optics = true;
         aimAtTarget(mc);
      });
      step(40, mc -> aimAtTarget(mc));
      step(1, mc -> fireAtgm("night sight", false));
      waitUntil(200, () -> AtgmClient.flown() > 60.0);
      step(1, mc -> atgmShot("atgm-09-night-sight"));
      waitUntil(200, () -> AtgmClient.flying() == 0);
      step(
         30,
         mc -> {
            note("after the Kornets: vehicle hits " + vehicleHits.get() + "; " + AtgmClient.diagnostics());
            mc.options.hideGui = true;
            Bmp2Client.optics = false;
            server(
               s -> {
                  s.overworld().setDayTime(6000L);
                  player(s).stopRiding();
                  note(
                     "ATGM target after the Kornets: "
                        + (serverEntity(s, "atgmTarget") instanceof HumveeEntity v ? (v.isRemoved() ? "removed" : "standing, hull " + v.hullHealth()) : "gone")
                  );
               }
            );
         }
      );
   }

   private static String flags(Entity drone) {
      try {
         return String.valueOf(drone.getClass().getMethod("getDamageFlags").invoke(drone));
      } catch (RuntimeException | ReflectiveOperationException var2) {
         return "?";
      }
   }

   private static void tracked(String key, Bmp2Weapons.Ammo ammo, int rounds, int take) {
      String name = key + "-" + ammo.name().toLowerCase(Locale.ROOT) + (take > 0 ? "-" + take : "");
      step(10, mc -> server(s -> {
         Bmp2Entity b = (Bmp2Entity)serverEntity(s, key);
         if (b.getPassengers().isEmpty()) {
            FakePlayer gunner = FakePlayerFactory.get(s.overworld(), new GameProfile(UUID.nameUUIDFromBytes(("ivf-svo-" + key).getBytes()), "ivf-svo-" + key));
            gunner.moveTo(b.getX(), b.getY() + 1.0, b.getZ());
            if (!b.mount(gunner, b.gunnerSeat())) {
               note(key + ": the fake gunner was not seated");
            }
         }
      }));
      step(10, mc -> view(mc, "cam-" + key));
      step(10, mc -> diag(mc, "cam-" + key));

      for (int i = 0; i < rounds; i++) {
         int n = i;
         step(rounds > 1 ? 3 : 1, mc -> server(s -> {
            Bmp2Entity b = (Bmp2Entity)serverEntity(s, key);
            Entity gunner = b.getPassengers().stream().filter(p -> p instanceof Player pl && b.seat(pl) == b.gunnerSeat()).findFirst().orElse(null);
            boolean ok = gunner instanceof LivingEntity l && MountedWeapons.fireTracked(b, l, ammo);
            if (n == 0) {
               note(name + ": fired " + ok);
            }
         }));
         if (i == 0) {
            step(1, mc -> shot(name + "-a-t1"));
         }

         if (i == 1 || rounds == 1) {
            step(1, mc -> shot(name + "-b-t2"));
         }
      }

      step(3, mc -> shot(name + "-c-t5"));
      step(20, mc -> shot(name + "-d-t25"));
      step(6, mc -> view(mc, "wall-" + key));
      step(2, mc -> shot(name + "-e-wall"));
      step(20, mc -> shot(name + "-f-wall-later"));
      step(2, mc -> ownView(mc));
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

            if (ticks > 12000) {
               throw new IllegalStateException("svo smoke timeout, step " + index);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options
                  .renderDistance()
                  .set(
                     !ATGM_ON && !TRACERS_ON && !COOKOFF_ON && !TOWED_ON && !SPRUT_TOS_ON && !WRECK_ON && !R145K_ON && !R145L_ON && !R145N_ON && !R145O_ON
                        ? 10
                        : 12
                  );
               mc.options.simulationDistance().set(8);
               mc.options.pauseOnLostFocus = false;

               try {
                  Class<?> dfps = Class.forName("dynamic_fps.impl.DynamicFPSMod");
                  note("Dynamic FPS: " + dfps.getMethod("powerState").invoke(null));
                  if (!(Boolean)dfps.getMethod("disabledByUser").invoke(null)) {
                     dfps.getMethod("toggleDisabled").invoke(null);
                  }
               } catch (ClassNotFoundException var4) {
               } catch (RuntimeException | ReflectiveOperationException var5) {
                  note("Dynamic FPS switch: " + var5);
               }

               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.options.guiScale().set(2);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               mc.resizeDisplay();
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_WEATHER_CYCLE)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF SVO arms", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-svo-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(1167L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               stage = 1;
               since = ticks;
               build();
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               MountedWeapons.vehicleHits = hit -> vehicleHits.incrementAndGet();
               server(
                  s -> {
                     ServerLevel level = s.overworld();

                     for (int x = -3; x <= 10; x++) {
                        for (int z = -2; z <= 9; z++) {
                           level.getChunk(x, z);
                        }
                     }

                     ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                     level.setDayTime(6000L);
                     int g = ground;
                     Zu23Entity zu = new Zu23Entity((EntityType<? extends Zu23Entity>)LauncherRegistry.ZU23_ENTITY.get(), level);
                     zu.setPos(0.5, g, 0.5);
                     zu.place(0.0F, ItemStack.EMPTY);
                     level.addFreshEntity(zu);
                     ids.put("zu", zu.getUUID());
                     HumveeEntity h = HumveeEntity.spawn(level, 6.0, g + 0.4, 45.0, 90.0F, HumveeVariant.M1167, HumveeLivery.GREEN);
                     if (h != null) {
                        ids.put("humvee", h.getUUID());
                     }

                     Mi8Entity mi8 = Mi8Entity.spawn(level, -25.0, g, 95.0, 0.0F);
                     if (mi8 != null) {
                        ids.put("mi8", mi8.getUUID());
                     }

                     Entity shahed = foreign(level, "fullfud:shahed_136", 22.0, g + 32, 110.0);
                     if (shahed != null) {
                        try {
                           shahed.getClass().getMethod("setTestHover", boolean.class).invoke(shahed, true);
                        } catch (RuntimeException | ReflectiveOperationException var17) {
                           note("Shahed test hover: " + var17);
                        }

                        shahed.setNoGravity(true);
                        level.addFreshEntity(shahed);
                        ids.put("shahed", shahed.getUUID());
                     } else {
                        note("Shaded War is not installed: no Shahed");
                     }

                     for (int y = g; y < g + 10; y++) {
                        level.setBlockAndUpdate(new BlockPos(-12, y, 60), Blocks.STONE.defaultBlockState());
                     }

                     Entity fpv = foreign(level, "fullfud:fpv_drone", -11.5, g + 10, 60.5);
                     if (fpv != null) {
                        level.addFreshEntity(fpv);
                        ids.put("fpv", fpv.getUUID());
                     }

                     camera(level, "camZu", new Vec3(5.5, g + 2.6, -4.5), new Vec3(0.0, g + 1.6, 8.0));
                     camera(level, "camHumvee", new Vec3(-6.0, g + 3.2, 36.0), new Vec3(6.0, g + 1.2, 45.0));
                     camera(level, "camSky", new Vec3(-3.5, g + 2.2, -5.0), new Vec3(22.0, g + 32, 110.0));
                     camera(level, "camMi8", new Vec3(-12.0, g + 4, 80.0), new Vec3(-25.0, g + 2, 95.0));
                     camera(level, "camNight", new Vec3(9.0, g + 2.5, -6.0), new Vec3(12.0, g + 30, 40.0));
                     Object[][] lanes = new Object[][]{
                        {"t72", TrackedSpec.T72A, 40}, {"abrams", TrackedSpec.M1A2, 70}, {"bmp2", TrackedSpec.BMP2, 100}, {"bradley", TrackedSpec.M2A3, 125}
                     };

                     for (Object[] lane : lanes) {
                        String key = (String)lane[0];
                        int x = (Integer)lane[2];
                        Bmp2Entity b = Bmp2Entity.spawn(level, x + 0.5, g + 0.05, 0.5, 0.0F, (TrackedSpec)lane[1]);
                        if (b == null) {
                           note("spawn failed " + key);
                        } else {
                           b.resupply();
                           ids.put(key, b.getUUID());
                           wall(level, x - 5, x + 5, g, g + 5, 46);
                           boolean big = key.equals("t72") || key.equals("abrams");
                           camera(level, "cam-" + key, new Vec3(x + (big ? 9.0 : 6.5), g + 2.4, big ? 5.0 : 4.0), new Vec3(x, g + 2, big ? 9.0 : 6.0));
                           camera(level, "wall-" + key, new Vec3(x + 9, g + 3.5, 36.0), new Vec3(x, g + 2.5, 46.0));
                        }
                     }

                     if (ATGM_ON) {
                        for (int x = 8; x <= 11; x++) {
                           for (int z = -2; z <= 12; z++) {
                              level.getChunk(x, z);
                           }
                        }

                        Bmp2Entity b = Bmp2Entity.spawn(level, 160.5, g + 0.05, 0.5, 0.0F, TrackedSpec.BMP2M);
                        if (b == null) {
                           note("spawn failed atgm");
                        } else {
                           b.resupply();
                           ids.put("atgm", b.getUUID());
                        }

                        HumveeEntity target = HumveeEntity.spawn(level, 160.5, g + 0.4, 160.5, 90.0F, HumveeVariant.M1167, HumveeLivery.GREEN);
                        if (target != null) {
                           ids.put("atgmTarget", target.getUUID());
                        }

                        wall(level, 150, 171, g, g + 6, 175);
                        camera(level, "camAtgmSide", new Vec3(175.0, g + 3.5, 74.0), new Vec3(160.5, g + 2.2, 60.0));
                     }

                     if (TRACERS_ON || R145L_ON) {
                        for (int x = -8; x <= -1; x++) {
                           for (int z = -2; z <= 14; z++) {
                              level.getChunk(x, z);
                           }
                        }

                        for (int x = -72; x <= -48; x++) {
                           for (int z = 30; z <= 220; z++) {
                              level.setBlockAndUpdate(new BlockPos(x, g - 1, z), Blocks.SNOW_BLOCK.defaultBlockState());
                           }
                        }

                        Bmp2Entity bmp = Bmp2Entity.spawn(level, -59.5, g + 0.05, 0.5, 0.0F, TrackedSpec.BMP2);
                        Bmp2Entity tank = Bmp2Entity.spawn(level, -99.5, g + 0.05, 0.5, 0.0F, TrackedSpec.T72A);
                        if (bmp != null) {
                           bmp.resupply();
                           ids.put("tr-bmp", bmp.getUUID());
                        } else {
                           note("spawn failed tr-bmp");
                        }

                        if (tank != null) {
                           tank.resupply();
                           ids.put("tr-t72", tank.getUUID());
                        } else {
                           note("spawn failed tr-t72");
                        }

                        camera(level, "tr-side", new Vec3(15.0, g + 4, 130.0), new Vec3(-75.0, g + 7, 175.0));
                        camera(level, "tr-behind-bmp", new Vec3(-57.5, g + 5.5, -12.0), new Vec3(-59.5, g + 4, 160.0));
                        camera(level, "tr-behind-t72", new Vec3(-97.0, g + 6, -15.0), new Vec3(-99.5, g + 4, 160.0));
                        Bmp2Entity target = Bmp2Entity.spawn(level, -59.5, g + 0.05, 75.5, 90.0F, TrackedSpec.T72A);
                        if (target != null) {
                           ids.put("tr-target", target.getUUID());
                        } else {
                           note("spawn failed tr-target");
                        }

                        camera(level, "tr-armor", new Vec3(-50.5, g + 2.4, 66.0), new Vec3(-59.5, g + 1.3, 75.2));
                        camera(level, "tr-ground", new Vec3(-50.5, g + 2.2, 43.0), new Vec3(-57.5, g + 0.5, 52.0));
                     }

                     if (COOKOFF_ON) {
                        for (int x = -16; x <= -8; x++) {
                           for (int z = -2; z <= 6; z++) {
                              level.getChunk(x, z);
                           }
                        }

                        for (Object[] lanex : COOKOFF_LANES) {
                           String key = (String)lanex[0];
                           int x = (Integer)lanex[5];

                           for (int bx = x - 24; bx <= x + 24; bx++) {
                              for (int bz = 36; bz <= 84; bz++) {
                                 level.setBlockAndUpdate(new BlockPos(bx, g - 1, bz), Blocks.SNOW_BLOCK.defaultBlockState());
                              }
                           }

                           Bmp2Entity bx = Bmp2Entity.spawn(level, x + 0.5, g + 0.05, 0.5, 0.0F, (TrackedSpec)lanex[1]);
                           if (bx != null) {
                              bx.resupply();
                              ids.put(key, bx.getUUID());
                           } else {
                              note("spawn failed " + key);
                           }

                           camera(level, key + "-cam", new Vec3(x + 19, g + 9, 46.0), new Vec3(x + 0.5, g + 1.8, 60.5));
                        }
                     }

                     if (TOWED_ON) {
                        towedLane(level, g);
                     }

                     if (SPRUT_TOS_ON) {
                        sprutTosLane(level, g);
                     }

                     if (WRECK_ON) {
                        wreckLane(level, g);
                     }

                     if (R145K_ON || R145L_ON) {
                        r145kLane(level, g);
                     }

                     if (R145N_ON) {
                        r145nLane(level, g);
                     }

                     if (R145O_ON) {
                        r145oLane(level, g);
                     }

                     player(s).teleportTo(level, 0.5, g, -3.0, 0.0F, 0.0F);
                  }
               );
               stage = 2;
               since = ticks;
            } else if (stage == 2 && action.isDone() && ticks - since > 100 && client(mc, "zu") != null) {
               mc.options.hideGui = true;
               stage = 3;
            } else if (stage == 3 && ticks >= wait && pending == null && (action == null || action.isDone())) {
               if (until != null && !until.getAsBoolean() && ticks < untilEnd) {
                  return;
               }

               if (until != null && ticks >= untilEnd) {
                  note("step " + index + ": waited out");
               }

               until = null;
               if (index < SCRIPT.size()) {
                  SCRIPT.get(index++).accept(mc);
               }
            }
         } catch (Throwable var6) {
            var6.printStackTrace();
            finish("FAIL: " + var6 + " step=" + index, mc);
         }
      }
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (ENABLED && !done && event.phase == Phase.END && pending != null) {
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

            note("shot: " + pending);
            pending = null;
         } catch (Exception var6) {
            finish("FAIL: " + var6, Minecraft.getInstance());
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      done = true;
      mc.options.keyAttack.setDown(false);

      try {
         Files.createDirectories(output());
         VehicleParticleClient.Diagnostics counts = VehicleParticleClient.diagnostics();
         note("particles: " + counts);
         note("vehicle hits in all: " + vehicleHits.get());
         Files.writeString(output().resolve("result.txt"), result + "\n");
         synchronized (notes) {
            Files.write(output().resolve("notes.txt"), notes);
         }
      } catch (Exception var6) {
         var6.printStackTrace();
      }

      System.out.println("IVF SVO SMOKE " + result);
      mc.stop();
   }

   private static void sprutTosLane(ServerLevel level, int g) {
      for (int x = 12; x <= 16; x++) {
         for (int z = -2; z <= 12; z++) {
            level.getChunk(x, z);
         }
      }

      HumveeEntity sprut = HumveeEntity.spawn(level, 205.5, g + 0.4, 0.5, 0.0F, HumveeVariant.SPRUTB, HumveeLivery.GREEN);
      if (sprut != null) {
         ids.put("sprut", sprut.getUUID());
      } else {
         note("spawn failed sprut");
      }

      Bmp2Entity tos = Bmp2Entity.spawn(level, 230.5, g + 0.05, 0.5, 0.0F, TrackedSpec.TOS1A);
      if (tos != null) {
         tos.resupply();
         ids.put("tos", tos.getUUID());
      } else {
         note("spawn failed tos");
      }

      wall(level, 199, 212, g, g + 5, 60);

      for (int x = 225; x <= 236; x++) {
         for (int z = 155; z <= 166; z++) {
            boolean edge = x == 225 || x == 236 || z == 155 || z == 166;

            for (int y = g; y < g + 3; y++) {
               if (edge) {
                  level.setBlockAndUpdate(new BlockPos(x, y, z), Blocks.STONE_BRICKS.defaultBlockState());
               }
            }

            if (z >= 161) {
               level.setBlockAndUpdate(new BlockPos(x, g + 3, z), Blocks.OAK_PLANKS.defaultBlockState());
            }
         }
      }

      tosPoint = new Vec3(230.5, g + 0.5, 160.5);
      camera(level, "st-sprut", new Vec3(211.0, g + 2.2, 6.0), new Vec3(205.5, g + 1, 1.5));
      camera(level, "st-sprut-side", new Vec3(217.0, g + 3, 12.0), new Vec3(205.5, g + 1.2, 9.0));
      camera(level, "st-tos", new Vec3(238.0, g + 3.5, 9.5), new Vec3(230.5, g + 1.8, 0.5));
      camera(level, "st-tos-side", new Vec3(252.0, g + 4, 2.0), new Vec3(230.5, g + 3.2, 2.0));
      camera(level, "st-flight", new Vec3(248.0, g + 7, 82.0), new Vec3(230.5, g + 4, 95.0));
      camera(level, "st-area", new Vec3(256.0, g + 22, 128.0), new Vec3(230.5, g + 1, 160.5));
      BiConsumer<Bmp2Entity, MountedWeapons.Effect> previous = MountedWeapons.trackedEffects;
      MountedWeapons.trackedEffects = (v, e) -> {
         previous.accept(v, e);
         if (v.spec() == TrackedSpec.TOS1A && e.impact() && e.hit() != null) {
            tosBursts.add(new Vec3(e.hit().x(), e.hit().y(), e.hit().z()));
         }
      };
   }

   private static ServerPlayer crew(MinecraftServer s, String key, int seat) {
      Entity vehicle = serverEntity(s, key);
      FakePlayer fake = FakePlayerFactory.get(
         s.overworld(), new GameProfile(UUID.nameUUIDFromBytes(("ivf-svo-" + key + seat).getBytes()), "ivf-svo-" + key + seat)
      );
      if (fake.getVehicle() != vehicle) {
         fake.moveTo(vehicle.getX(), vehicle.getY() + 1.0, vehicle.getZ());
         boolean seated = vehicle instanceof HumveeEntity h ? h.mount(fake, seat) : vehicle instanceof Bmp2Entity b && b.mount(fake, seat);
         if (!seated) {
            note(key + ": the fake crew member was not seated in " + seat);
         }
      }

      return fake;
   }

   private static void sprutDrive(float throttle) {
      server(
         s -> {
            HumveeEntity h = (HumveeEntity)serverEntity(s, "sprut");
            h.control(
               crew(s, "sprut", 0),
               new VehicleNetwork.Controls(h.getId(), sprutSequence++, throttle, throttle > 0.0F ? 0.0F : 1.0F, 0.0F, false, false, false)
            );
         }
      );
   }

   private static void sprutGun(boolean fire) {
      server(
         s -> {
            HumveeEntity h = (HumveeEntity)serverEntity(s, "sprut");
            h.weaponControl(
               crew(s, "sprut", 1),
               new WeaponNetwork.Controls(
                  h.getId(), sprutSequence++, HumveeWeaponSystem.Weapon.SPRUT_HE, 0.0, 0.0F, fire, false, new ivf.physics.math.Vec3(205.5, ground + 2, 60.0)
               )
            );
         }
      );
   }

   private static void tosControl(Vec3 point, boolean fire) {
      server(
         s -> {
            Bmp2Entity b = (Bmp2Entity)serverEntity(s, "tos");
            b.control(
               crew(s, "tos", b.gunnerSeat()),
               new TrackedNetwork.Controls(
                  b.getId(),
                  aimSequence++,
                  0.0F,
                  0.0F,
                  false,
                  false,
                  false,
                  0.0F,
                  0.0F,
                  fire,
                  Bmp2Weapons.Ammo.TOS_220.ordinal(),
                  false,
                  new ivf.physics.math.Vec3(point.x, point.y, point.z)
               )
            );
         }
      );
   }

   private static void tosState(String label) {
      server(
         s -> {
            Bmp2Entity b = (Bmp2Entity)serverEntity(s, "tos");
            RocketFlight.Solution fcs = b.rocketSolution();
            note(
               String.format(
                  Locale.ROOT,
                  "%s: TOS-1A rockets %d, fire control %.2f deg, %.2f s, reachable %s; bursts so far %d; damage mask %d",
                  label,
                  b.weapons().rounds(Bmp2Weapons.Ammo.TOS_220),
                  fcs.elevation,
                  fcs.time,
                  fcs.reachable,
                  tosBursts.size(),
                  b.damageMask()
               )
            );
         }
      );
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void vanillaBlast(PlaySoundEvent event) {
      SoundInstance o = event.getOriginalSound();
      if (ENABLED && R145L_ON && o != null && o.getLocation().equals(SoundEvents.GENERIC_EXPLODE.getLocation()) && event.getSound() != null) {
         vanillaHeard++;
      }
   }

   private static void r145lSounds(String label) {
      TreeMap<String, Long> fx = new TreeMap<>();
      WeaponFxAudio.diagnostics().forEach((k, v) -> {
         if (k.contains("blast") || k.contains("incoming") || k.contains("fragments")) {
            fx.put(k, v);
         }
      });
      note(label + ": vanilla explosions heard " + vanillaHeard + ", silenced " + VehicleAudioClient.vanillaSilenced + ", IVF layers " + fx);
      List<String> log = VehicleAudioClient.log().stream().filter(l -> l.contains("blast") || l.contains("incoming") || l.contains("explo")).toList();
      note(label + ": audio log " + log.subList(Math.max(0, log.size() - 12), log.size()));
   }

   private static void r145l() {
      step(10, mc -> server(s -> player(s).teleportTo(s.overworld(), -40.5, ground, 40.0, 0.0F, 0.0F)));
      step(100, mc -> mc.options.hideGui = true);
      trackedGunner("tr-bmp");
      trackedGunner("tr-t72");
      trackedAim("tr-bmp", -59.5, 14.0, 420.0, 2);
      trackedAim("tr-t72", -99.5, 12.0, 480.0, 2);

      for (String[] time : new String[][]{{"13000", "dusk"}, {"18000", "night"}}) {
         String tod = time[1];
         step(30, mc -> server(s -> s.overworld().setDayTime(Long.parseLong(time[0]))));
         step(20, mc -> view(mc, "tr-side"));

         for (int i = 0; i < 8; i++) {
            trackedRound("tr-bmp", Bmp2Weapons.Ammo.AP, 2);
         }

         waitUntil(20, () -> TracerClient.seen(TracerClient.Kind.CANNON));
         step(1, mc -> tracerShot("r145l-" + tod + "-1-bmp-30mm-side"));
         step(20, mc -> view(mc, "tr-behind-bmp"));

         for (int i = 0; i < 8; i++) {
            trackedRound("tr-bmp", Bmp2Weapons.Ammo.AP, 2);
         }

         waitUntil(20, () -> TracerClient.seen(TracerClient.Kind.CANNON));
         step(1, mc -> tracerShot("r145l-" + tod + "-2-bmp-30mm-behind"));
         step(30, mc -> view(mc, "tr-behind-t72"));
         trackedRound("tr-t72", Bmp2Weapons.Ammo.HE_125, 0);
         waitUntil(40, () -> TracerClient.seen(TracerClient.Kind.TANK));
         step(2, mc -> tracerShot("r145l-" + tod + "-3-t72-he-behind"));
         step(30, mc -> note("next"));

         for (int i = 0; i < 12; i++) {
            trackedRound("tr-t72", Bmp2Weapons.Ammo.NSVT, 2);
         }

         waitUntil(20, () -> TracerClient.seen(TracerClient.Kind.HMG));
         step(1, mc -> tracerShot("r145l-" + tod + "-4-t72-nsvt-behind"));
      }

      trackedAim("tr-bmp", -59.5, 1.2, 75.5, 2);
      step(30, mc -> server(s -> s.overworld().setDayTime(13000L)));
      step(30, mc -> view(mc, "tr-armor"));
      long[] before = new long[1];
      step(1, mc -> before[0] = TracerClient.armorHits());

      for (int i = 0; i < 4; i++) {
         trackedRound("tr-bmp", Bmp2Weapons.Ammo.AP, 2);
      }

      waitUntil(40, () -> TracerClient.armorHits() > before[0]);
      step(1, mc -> tracerShot("r145l-dusk-5-armor-ap"));
      step(3, mc -> tracerShot("r145l-dusk-5-armor-ap-b"));
      step(30, mc -> before[0] = TracerClient.armorHits());

      for (int i = 0; i < 4; i++) {
         trackedRound("tr-bmp", Bmp2Weapons.Ammo.HE, 2);
      }

      waitUntil(40, () -> TracerClient.armorHits() > before[0]);
      step(1, mc -> tracerShot("r145l-dusk-6-armor-he"));
      step(3, mc -> tracerShot("r145l-dusk-6-armor-he-b"));
      trackedAim("tr-bmp", -57.5, 0.0, 52.0, 30);
      step(10, mc -> view(mc, "tr-ground"));

      for (int i = 0; i < 3; i++) {
         trackedRound("tr-bmp", Bmp2Weapons.Ammo.HE, 2);
      }

      step(2, mc -> tracerShot("r145l-dusk-7-he-ground"));
      step(4, mc -> tracerShot("r145l-dusk-7-he-ground-b"));
      step(40, mc -> r145lSounds("after the guns"));
      step(10, mc -> server(s -> {
         player(s).teleportTo(s.overworld(), k120.x + 22.0, ground, k120.z - 10.0, 0.0F, 0.0F);
         s.overworld().setDayTime(6000L);
      }));
      step(60, mc -> view(mc, "k-mortar-cam"));
      long[] bursts = new long[1];
      step(1, mc -> bursts[0] = count("mortar_bursts"));
      step(
         1,
         mc -> server(
            s -> {
               if (MountedWeapons.fireMortar(
                     serverEntity(s, "k-mortar"),
                     player(s),
                     true,
                     8.0,
                     new ivf.physics.math.Vec3(k120.x, k120.y + 45.0, k120.z),
                     new ivf.physics.math.Vec3(0.0, -1.0, 0.0),
                     0.0
                  )
                  < 0L) {
                  note("the falling bomb was not dropped");
               }
            }
         )
      );
      waitUntil(120, () -> count("mortar_bursts") > bursts[0]);
      step(1, mc -> shot("r145l-8-mortar120-burst"));
      step(6, mc -> shot("r145l-8-mortar120-burst-b"));
      step(60, mc -> r145lSounds("after the falling bomb"));
      step(1, mc -> note("tracers in all: " + TracerClient.diagnostics()));
   }

   private static void r145kLane(ServerLevel level, int g) {
      if (!SPRUT_TOS_ON) {
         sprutTosLane(level, g);
      }

      for (int x = 14; x <= 20; x++) {
         for (int z = 6; z <= 15; z++) {
            level.getChunk(x, z);
         }
      }

      for (int x = 236; x <= 320; x++) {
         for (int z = 110; z <= 240; z++) {
            BlockPos pos = new BlockPos(x, g - 1, z);
            if (!level.getBlockState(pos).is(Blocks.STONE_BRICKS)) {
               level.setBlock(pos, Blocks.SNOW_BLOCK.defaultBlockState(), 2);
            }
         }
      }

      k82 = new Vec3(268.5, g, 196.5);
      k120 = new Vec3(256.5, g, 206.5);
      kPoint = new Vec3(250.5, g + 0.5, 175.5);
      towedGun(level, (EntityType<TowedGunEntity>)LauncherRegistry.MORTAR_2B14_ENTITY.get(), 262.5, g, 150.5, "k-mortar");
      TowedGunEntity tow = towedGun(level, (EntityType<TowedGunEntity>)LauncherRegistry.TOW_M220_ENTITY.get(), 290.5, g, 120.5, "k-tow");
      tow.setAmmo(1);
      HumveeEntity target = HumveeEntity.spawn(level, 290.5, g + 0.4, 230.5, 90.0F, HumveeVariant.M1167, HumveeLivery.GREEN);
      if (target != null) {
         ids.put("k-tow-target", target.getUUID());
      }

      HumveeEntity htow = HumveeEntity.spawn(level, 302.5, g + 0.4, 120.5, 0.0F, HumveeVariant.M1036_TOW, HumveeLivery.GREEN);
      if (htow != null) {
         ids.put("k-htow", htow.getUUID());
      } else {
         note("spawn failed k-htow");
      }

      Bmp2Entity bmp = Bmp2Entity.spawn(level, 314.5, g + 0.05, 120.5, 0.0F, TrackedSpec.BMP2);
      if (bmp != null) {
         bmp.resupply();
         bmp.weapons().select(Bmp2Weapons.Ammo.ATGM);
         ids.put("k-bmp", bmp.getUUID());
      } else {
         note("spawn failed k-bmp");
      }

      camera(level, "k-mortar-cam", new Vec3(280.0, g + 3.5, 180.0), new Vec3(262.0, g + 1.5, 201.0));
      camera(level, "k-tos-far", new Vec3(300.0, g + 8, 140.0), new Vec3(kPoint.x, g + 3, kPoint.z));
      camera(level, "k-tos-near", new Vec3(272.0, g + 4, 160.0), new Vec3(kPoint.x, g + 1.5, kPoint.z));
   }

   private static int fireBlocks(ServerLevel level, Vec3 at) {
      int n = 0;

      for (int x = -12; x <= 12; x++) {
         for (int y = -3; y <= 8; y++) {
            for (int z = -12; z <= 12; z++) {
               if (level.getBlockState(BlockPos.containing(at.x + x, at.y + y, at.z + z)).is(BlockTags.FIRE)) {
                  n++;
               }
            }
         }
      }

      return n;
   }

   private static void r145kBomb(boolean heavy, String name) {
      long[] before = new long[1];
      step(10, mc -> view(mc, "k-mortar-cam"));
      step(1, mc -> before[0] = count("mortar_bursts"));
      step(
         1,
         mc -> server(
            s -> {
               Vec3 at = heavy ? k120 : k82;
               long id = MountedWeapons.fireMortar(
                  serverEntity(s, "k-mortar"),
                  player(s),
                  heavy,
                  40.0,
                  new ivf.physics.math.Vec3(at.x, at.y + 12.0, at.z),
                  new ivf.physics.math.Vec3(0.0, -1.0, 0.0),
                  0.0
               );
               if (id < 0L) {
                  note(name + ": the bomb was not dropped");
               }
            }
         )
      );
      waitUntil(80, () -> count("mortar_bursts") > before[0]);
      step(
         1,
         mc -> note(
            name
               + ": mortar bursts "
               + before[0]
               + " -> "
               + count("mortar_bursts")
               + " at "
               + VehicleParticleClient.lastMortarBurst
               + " (aimed "
               + (heavy ? k120 : k82)
               + ")"
         )
      );
      step(1, mc -> shot("r145k-" + name + "-a-t0"));
      step(3, mc -> shot("r145k-" + name + "-b-t3"));
      step(8, mc -> shot("r145k-" + name + "-c-t11"));
      step(40, mc -> shot("r145k-" + name + "-d-smoke"));
   }

   private static void r145k() {
      long[] before = new long[2];
      step(10, mc -> server(s -> player(s).teleportTo(s.overworld(), 290.5, ground, 132.0, 0.0F, 0.0F)));
      step(100, mc -> mc.options.hideGui = true);
      step(10, mc -> server(s -> player(s).teleportTo(s.overworld(), 276.5, ground, 172.0, 0.0F, 0.0F)));
      r145kBomb(false, "mortar82");
      r145kBomb(true, "mortar120");
      step(10, mc -> server(s -> player(s).teleportTo(s.overworld(), 290.5, ground, 132.0, 0.0F, 0.0F)));

      for (int k = 0; k < 20; k++) {
         step(4, mc -> tosControl(kPoint, false));
      }

      step(1, mc -> tosState("TOS laid on the snow field"));
      step(1, mc -> {
         view(mc, "k-tos-far");
         before[1] = count("tos_bursts");
      });

      for (int k = 0; k < 8; k++) {
         step(4, mc -> tosControl(kPoint, true));
      }

      step(1, mc -> tosControl(kPoint, false));
      waitUntil(240, () -> count("tos_bursts") > before[1]);
      step(2, mc -> shot("r145k-tos-a-fireball"));
      step(5, mc -> shot("r145k-tos-b-fireball-2"));
      step(10, mc -> shot("r145k-tos-c-t17"));
      step(30, mc -> shot("r145k-tos-d-t47-mushroom"));
      step(2, mc -> view(mc, "k-tos-near"));
      step(40, mc -> shot("r145k-tos-e-near-t90"));
      step(
         1,
         mc -> server(s -> note("TOS burning ground after 4 s: " + GroundFires.burning(s.overworld()) + ", fire blocks " + fireBlocks(s.overworld(), kPoint)))
      );
      step(200, mc -> shot("r145k-tos-f-burning-14s"));
      step(1, mc -> view(mc, "k-tos-far"));
      step(300, mc -> shot("r145k-tos-g-burning-29s"));
      step(160, mc -> {
         shot("r145k-tos-h-out-37s");
         server(s -> note("TOS burning ground after 37 s: " + GroundFires.burning(s.overworld()) + ", fire blocks " + fireBlocks(s.overworld(), kPoint)));
      });
      long[] fired = new long[1];
      step(10, mc -> server(s -> {
         ServerPlayer p = player(s);
         p.stopRiding();
         p.startRiding(serverEntity(s, "k-tow"), true);
      }));
      step(30, mc -> {
         ownView(mc);
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         mc.options.hideGui = false;
         mc.options.keyUse.setDown(true);
         Entity h = client(mc, "k-tow-target");
         if (h != null) {
            lookAt(mc, h.getBoundingBox().getCenter());
         }
      });
      step(40, mc -> {
         Entity h = client(mc, "k-tow-target");
         if (h != null) {
            lookAt(mc, h.getBoundingBox().getCenter());
         }
      });
      step(1, mc -> shot("r145k-scope-a-tow-tripod"));
      step(1, mc -> fired[0] = mc.level.getGameTime());
      towedTrigger("k-tow");
      waitUntil(200, () -> AtgmClient.flown() > 40.0);
      step(1, mc -> shot("r145k-scope-b-tow-tripod-flight"));
      waitUntil(300, () -> AtgmClient.flying() == 0);
      step(
         1,
         mc -> note(
            String.format(
               Locale.ROOT,
               "TOW from the tripod: the missile flew about %.1f s to the Humvee 110 m off (QmpTowFlight: %.1f -> %.1f m/s)",
               (mc.level.getGameTime() - fired[0]) / 20.0,
               54.16666666666667,
               233.33333333333334
            )
         )
      );
      step(10, mc -> {
         mc.options.keyUse.setDown(false);
         server(s -> {
            ServerPlayer p = player(s);
            p.stopRiding();
            HumveeEntity h = (HumveeEntity)serverEntity(s, "k-htow");
            if (h == null || !h.mount(p, h.variant().gunnerSeat())) {
               note("k-htow: the player was not seated as the gunner");
            }
         });
      });
      step(40, mc -> {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         lookAt(mc, new Vec3(302.5, ground + 1.5, 220.0));
      });
      step(1, mc -> shot("r145k-scope-c-humvee-tow"));
      step(10, mc -> server(s -> {
         ServerPlayer p = player(s);
         p.stopRiding();
         Bmp2Entity b = (Bmp2Entity)serverEntity(s, "k-bmp");
         if (b != null && b.mount(p, b.gunnerSeat())) {
            b.weapons().select(Bmp2Weapons.Ammo.ATGM);
         } else {
            note("k-bmp: the player was not seated as the gunner");
         }
      }));
      step(40, mc -> {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         if (client(mc, "k-bmp") instanceof Bmp2Entity b) {
            b.weapons().select(Bmp2Weapons.Ammo.ATGM);
         }

         lookAt(mc, new Vec3(314.5, ground + 1.5, 220.0));
      });
      step(
         20,
         mc -> {
            note(
               "BMP-2 gunner: load "
                  + (
                     mc.player.getVehicle() instanceof Bmp2Entity b
                        ? b.weapons().selected() + ", optics " + Bmp2Optics.mode() + ", lens " + Bmp2Client.atgmScope()
                        : "not in the BMP-2"
                  )
            );
            shot("r145k-scope-d-bmp2-konkurs");
         }
      );
      step(10, mc -> {
         mc.options.hideGui = true;
         server(s -> player(s).stopRiding());
      });
   }

   private static void r145nLane(ServerLevel level, int g) {
      for (int x = -1; x <= 15; x++) {
         for (int z = 23; z <= 32; z++) {
            level.getChunk(x, z);
         }
      }

      for (int i = 0; i < R145N_VEHICLES.length; i++) {
         String key = "n-" + R145N_VEHICLES[i][0];
         double x = 5.5 + i * 11;
         Entity e = (Entity)(R145N_VEHICLES[i][1] instanceof TrackedSpec spec
            ? Bmp2Entity.spawn(level, x, g + 0.05, 400.5, 0.0F, spec)
            : HumveeEntity.spawn(level, x, g + 0.4, 400.5, 0.0F, (HumveeVariant)R145N_VEHICLES[i][1], HumveeLivery.GREEN));
         if (e instanceof Bmp2Entity b) {
            b.resupply();
         }

         if (e != null) {
            ids.put(key, e.getUUID());
         } else {
            note("spawn failed " + key);
         }

         Villager husk = (Villager)EntityType.VILLAGER.create(level);
         if (husk != null) {
            husk.moveTo(x, g, 480.5, 180.0F, 0.0F);
            husk.setNoAi(true);
            husk.setPersistenceRequired();
            level.addFreshEntity(husk);
            ids.put(key + "-target", husk.getUUID());
         }
      }

      HumveeEntity target = HumveeEntity.spawn(level, 27.5, g + 0.4, 470.5, 90.0F, HumveeVariant.M1167, HumveeLivery.GREEN);
      if (target != null) {
         ids.put("n-t72a-humvee", target.getUUID());
      }

      towedGun(level, (EntityType<TowedGunEntity>)LauncherRegistry.MORTAR_2B14_ENTITY.get(), 230.5, g, 400.5, "n-mortar");
      towedGun(level, (EntityType<TowedGunEntity>)LauncherRegistry.TOW_M220_ENTITY.get(), 242.5, g, 400.5, "n-tow").setAmmo(1);
   }

   private static void r145nSeat(String key) {
      step(10, mc -> {
         Bmp2Client.optics = false;
         GunScope.wheeledOptics = false;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         server(s -> {
            ServerPlayer p = player(s);
            p.stopRiding();
            Entity e = serverEntity(s, key);
            boolean ok = e instanceof Bmp2Entity b ? b.mount(p, b.gunnerSeat()) : e instanceof HumveeEntity h && h.mount(p, h.variant().gunnerSeat());
            if (!ok) {
               note(key + ": the player was not seated as the gunner");
            }
         });
      });
   }

   private static void r145nAim(Minecraft mc, String key) {
      Entity t = client(mc, key.equals("n-t72a") ? "n-t72a-humvee" : key + "-target");
      Vec3 point = t != null ? t.getBoundingBox().getCenter() : new Vec3(mc.player.getX(), mc.player.getEyeY(), mc.player.getZ() + 80.0);
      Vec3 d = point.subtract(mc.gameRenderer.getMainCamera().getPosition());
      mc.player.setYRot((float)(-Math.toDegrees(Math.atan2(d.x, d.z))));
      mc.player.setXRot((float)(-Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)))));
      mc.player.setYHeadRot(mc.player.getYRot());
   }

   private static void r145nFire(String key, Bmp2Weapons.Ammo ammo) {
      step(1, mc -> server(s -> {
         Bmp2Entity b = (Bmp2Entity)serverEntity(s, key);
         note(key + ": fired " + ammo + " " + MountedWeapons.fireTracked(b, player(s), ammo));
      }));
      step(14, mc -> {});
      step(1, mc -> shot("r145n-" + key.substring(2) + "-5-hit"));
   }

   private static void r145n() {
      step(10, mc -> server(s -> player(s).teleportTo(s.overworld(), 115.5, ground, 380.5, 0.0F, 0.0F)));
      step(100, mc -> mc.options.hideGui = false);

      for (Object[] v : R145N_VEHICLES) {
         String key = "n-" + v[0];
         String name = "r145n-" + v[0];
         r145nSeat(key);
         step(40, mc -> r145nAim(mc, key));
         step(20, mc -> r145nAim(mc, key));
         step(1, mc -> shot(name + "-1-gun"));
         step(20, mc -> {
            if (v[1] instanceof TrackedSpec) {
               Bmp2Client.optics = true;
            } else {
               GunScope.wheeledOptics = true;
            }

            r145nAim(mc, key);
         });
         step(1, mc -> {
            note(name + ": optics " + Bmp2Optics.mode() + ", scope " + GunScope.active() + ", fov " + String.format(Locale.ROOT, "%.2f", GunSight.fov()));
            shot(name + "-2-optics");
         });
         step(15, mc -> GunScope.nextPower(mc));
         step(1, mc -> shot(name + "-3-optics-power2"));
         step(5, mc -> GunScope.nextPower(mc));
         if (v[0].equals("bmp2")) {
            r145nFire(key, Bmp2Weapons.Ammo.AP);
         }

         if (v[0].equals("t72a")) {
            r145nFire(key, Bmp2Weapons.Ammo.APFSDS_125);
         }

         step(20, mc -> {
            Bmp2Client.optics = false;
            GunScope.wheeledOptics = false;
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         });
         step(1, mc -> shot(name + "-4-f5"));
         step(5, mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
      }

      for (String key : new String[]{"zu", "n-mortar", "n-tow"}) {
         String name = "r145n-" + (key.startsWith("n-") ? key.substring(2) : key);
         if (!key.equals("zu")) {
            step(30, mc -> server(s -> {
               ServerPlayer p = player(s);
               p.stopRiding();
               p.teleportTo(s.overworld(), key.equals("n-mortar") ? 230.5 : 242.5, ground, 397.5, 0.0F, 0.0F);
            }));
         }

         step(10, mc -> server(s -> {
            ServerPlayer p = player(s);
            p.stopRiding();
            Entity gun = serverEntity(s, key);
            if (gun == null || !p.startRiding(gun, true)) {
               note(key + ": the player was not put on the gun");
            }
         }));
         step(40, mc -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.keyUse.setDown(key.equals("n-tow"));
            lookAt(mc, new Vec3(mc.player.getX(), mc.player.getEyeY() + 2.0, mc.player.getZ() + 60.0));
         });
         step(1, mc -> {
            note(name + ": on " + mc.player.getVehicle());
            shot(name + "-2-optics");
         });
         step(20, mc -> {
            mc.options.keyUse.setDown(false);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         });
         step(1, mc -> shot(name + "-4-f5"));
         step(5, mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
      }

      step(10, mc -> {
         mc.options.hideGui = true;
         server(s -> player(s).stopRiding());
      });
   }

   private static void sprutTos() {
      step(10, mc -> server(s -> player(s).teleportTo(s.overworld(), 220.5, ground, -10.0, 0.0F, 0.0F)));
      step(100, mc -> mc.options.hideGui = true);
      step(10, mc -> view(mc, "st-sprut"));
      step(1, mc -> shot("sprut-tos-01-sprut"));
      step(10, mc -> view(mc, "st-tos"));
      step(1, mc -> shot("sprut-tos-02-tos"));
      step(10, mc -> view(mc, "st-sprut-side"));

      for (int k = 0; k < 14; k++) {
         int n = k;
         step(4, mc -> {
            sprutDrive(1.0F);
            if (n == 10) {
               shot("sprut-tos-03-sprut-moving");
            }
         });
      }

      for (int k = 0; k < 50; k++) {
         int n = k;
         step(4, mc -> {
            if (n == 0) {
               sprutDrive(0.0F);
            }

            if (n >= 4) {
               sprutGun(false);
            }
         });
      }

      step(2, mc -> sprutGun(true));
      step(2, mc -> shot("sprut-tos-04-sprut-fire"));
      step(6, mc -> shot("sprut-tos-05-sprut-fire-smoke"));
      step(4, mc -> server(s -> {
         HumveeEntity h = (HumveeEntity)serverEntity(s, "sprut");
         note("Sprut-B after its run and shot: at " + h.position() + ", gun " + h.weaponSystem().snapshot());
      }));
      step(10, mc -> view(mc, "st-tos-side"));

      for (int k = 0; k < 20; k++) {
         step(4, mc -> tosControl(new Vec3(230.5, ground, 900.5), false));
      }

      step(1, mc -> tosState("TOS raised for 900 m"));
      step(1, mc -> shot("sprut-tos-06-tos-raised"));

      for (int k = 0; k < 20; k++) {
         step(4, mc -> tosControl(tosPoint, false));
      }

      step(1, mc -> tosState("TOS laid on the base 160 m out"));

      for (int k = 0; k < 66; k++) {
         int n = k;
         step(4, mc -> {
            tosControl(tosPoint, true);
            if (n == 2) {
               shot("sprut-tos-07-tos-salvo-side");
            }

            if (n == 8) {
               shot("sprut-tos-08-tos-salvo-side-2");
            }

            if (n == 14) {
               view(mc, "st-flight");
            }

            if (n == 16) {
               shot("sprut-tos-09-tos-rocket-flight");
            }

            if (n == 18) {
               shot("sprut-tos-10-tos-rocket-flight-2");
            }

            if (n == 28) {
               view(mc, "st-area");
            }

            if (n == 31) {
               shot("sprut-tos-11-tos-area-coverage");
            }

            if (n == 45) {
               shot("sprut-tos-12-tos-area-coverage-2");
            }
         });
      }

      step(30, mc -> tosControl(tosPoint, false));
      step(
         1,
         mc -> {
            tosState("after the salvo");
            double sx = 0.0;
            double sz = 0.0;
            double worst = 0.0;

            for (Vec3 b : tosBursts) {
               sx += b.x - tosPoint.x;
               sz += b.z - tosPoint.z;
               worst = Math.max(worst, Math.hypot(b.x - tosPoint.x, b.z - tosPoint.z));
            }

            int nx = Math.max(1, tosBursts.size());
            note(
               String.format(
                  Locale.ROOT, "TOS bursts %d: centre %.1f / %.1f m from the point (x / z), the farthest %.1f m", tosBursts.size(), sx / nx, sz / nx, worst
               )
            );
            shot("sprut-tos-13-tos-area-after");
         }
      );
      step(10, mc -> server(s -> {
         Bmp2Entity b = (Bmp2Entity)serverEntity(s, "tos");
         ServerPlayer p = player(s);

         for (Entity rider : List.copyOf(b.getPassengers())) {
            if (b.seat(rider) == b.gunnerSeat()) {
               rider.stopRiding();
            }
         }

         b.resupply();
         if (!b.mount(p, b.gunnerSeat())) {
            note("tos: the player was not seated as the gunner");
         }
      }));
      step(30, mc -> {
         ownView(mc);
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         mc.options.hideGui = false;
         lookAt(mc, tosPoint);
      });

      for (int k = 0; k < 8; k++) {
         step(5, mc -> lookAt(mc, tosPoint));
      }

      step(1, mc -> tosState("the player's sight on the base"));
      step(
         1,
         mc -> {
            if (mc.player != null && mc.player.getVehicle() instanceof Bmp2Entity e) {
               note(
                  String.format(
                     Locale.ROOT,
                     "tos sight (client): seat %d, aim fresh %s at %.0f m, damage mask %d, load %s, optics %d",
                     e.seat(mc.player),
                     GunSight.aimFresh(),
                     GunSight.aimDistance(),
                     e.damageMask(),
                     e.weapons().selected(),
                     Bmp2Optics.mode()
                  )
               );
            } else {
               note("tos sight (client): the player is not in the TOS");
            }

            shot("sprut-tos-14-tos-sight");
         }
      );

      for (int k = 0; k < 6; k++) {
         step(5, mc -> lookAt(mc, tosPoint.add(0.0, 1.5, 6.0)));
      }

      step(1, mc -> shot("sprut-tos-15-tos-sight-2"));
      step(20, mc -> {
         mc.options.hideGui = true;
         server(s -> player(s).stopRiding());
      });
   }

   private static void towedLane(ServerLevel level, int g) {
      TowedGunEntity tow = towedGun(level, (EntityType<TowedGunEntity>)LauncherRegistry.TOW_M220_ENTITY.get(), -30.5, g, 0.5, "tow");
      TowedGunEntity podnos = towedGun(level, (EntityType<TowedGunEntity>)LauncherRegistry.MORTAR_2B14_ENTITY.get(), -38.5, g, 0.5, "podnos");
      towedGun(level, (EntityType<TowedGunEntity>)LauncherRegistry.MORTAR_2B11_ENTITY.get(), -44.5, g, 0.5, "sani");
      tow.setAmmo(1);
      podnos.lay(0.0F, 85.0F);
      double range = podnos.tableRange();
      Vec3 muzzle = podnos.turretPoint(TowedGunEntity.Kind.MORTAR_82.muzzle(), true, 1.0F);
      podnosLanding = new Vec3(muzzle.x, g, muzzle.z + range);
      note(
         String.format(
            Locale.ROOT,
            "2B14 table: main charge, 85 deg: %.1f m, the bomb should come down at %.1f %.1f",
            range,
            podnosLanding.x,
            podnosLanding.z
         )
      );
      HumveeEntity target = HumveeEntity.spawn(level, -30.5, g + 0.4, 70.5, 90.0F, HumveeVariant.M1167, HumveeLivery.GREEN);
      if (target != null) {
         ids.put("towTarget", target.getUUID());
      }

      camera(level, "camTow", new Vec3(-28.2, g + 1.7, 2.6), new Vec3(-30.5, g + 0.9, 0.5));
      camera(level, "camPodnos", new Vec3(-36.3, g + 1.8, 2.9), new Vec3(-38.5, g + 0.9, 0.7));
      camera(level, "camSani", new Vec3(-41.9, g + 2.0, 3.4), new Vec3(-44.5, g + 1.0, 0.7));
      camera(
         level,
         "camBurst",
         new Vec3(podnosLanding.x + 22.0, g + 7, podnosLanding.z - 18.0),
         new Vec3(podnosLanding.x, g + 2.5, podnosLanding.z)
      );
      camera(level, "camTowSide", new Vec3(-16.0, g + 3, 34.0), new Vec3(-30.5, g + 1.6, 30.0));
      BiConsumer<Entity, MountedWeapons.Effect> previous = MountedWeapons.aircraftEffects;
      MountedWeapons.aircraftEffects = (v, e) -> {
         previous.accept(v, e);
         if (v instanceof TowedGunEntity && e.impact() && e.hit() != null) {
            towedBursts.add(new Vec3(e.hit().x(), e.hit().y(), e.hit().z()));
            note("towed impact of " + ((TowedGunEntity)v).kind() + " at " + e.hit());
         }
      };
   }

   private static TowedGunEntity towedGun(ServerLevel level, EntityType<TowedGunEntity> type, double x, int g, double z, String key) {
      TowedGunEntity gun = (TowedGunEntity)type.create(level);
      gun.setPos(x, g, z);
      gun.place(0.0F, ItemStack.EMPTY);
      level.addFreshEntity(gun);
      ids.put(key, gun.getUUID());
      return gun;
   }

   private static void towedTrigger(String key) {
      step(4, mc -> server(s -> ((TowedGunEntity)serverEntity(s, key)).setTrigger(true)));
      step(4, mc -> server(s -> ((TowedGunEntity)serverEntity(s, key)).setTrigger(false)));
   }

   private static void towedTargetBack() {
      server(s -> {
         Entity h = serverEntity(s, "towTarget");
         if (h == null || h.isRemoved()) {
            Entity tow = serverEntity(s, "tow");
            HumveeEntity target = HumveeEntity.spawn(s.overworld(), -30.5, tow.getY() + 0.4, 70.5, 90.0F, HumveeVariant.M1167, HumveeLivery.GREEN);
            if (target != null) {
               ids.put("towTarget", target.getUUID());
            }
         }
      });
   }

   private static long count(String key) {
      return VehicleParticleClient.diagnostics().emitted().getOrDefault(key, 0L);
   }

   private static void towed() {
      long[] before = new long[2];
      step(40, mc -> view(mc, "camTow"));
      step(1, mc -> shot("towed-01-tow-m220"));
      step(30, mc -> view(mc, "camPodnos"));
      step(1, mc -> shot("towed-02-2b14"));
      step(30, mc -> view(mc, "camSani"));
      step(1, mc -> shot("towed-03-2b11"));
      step(10, mc -> server(s -> {
         TowedGunEntity gun = (TowedGunEntity)serverEntity(s, "podnos");
         player(s).startRiding(gun, true);
         gun.lay(0.0F, 85.0F);
         gun.setCharge(0);
      }));
      step(30, mc -> {
         ownView(mc);
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         mc.options.hideGui = false;
         mc.player.setYRot(0.0F);
         mc.player.setYHeadRot(0.0F);
         mc.player.setXRot(-20.0F);
      });
      step(
         30,
         mc -> {
            mc.player.setXRot(-20.0F);
            note(
               "2B14 sight: on "
                  + String.valueOf(mc.player.getVehicle())
                  + (
                     mc.player.getVehicle() instanceof TowedGunEntity t
                        ? ", laid " + t.pitch() + " deg, charge " + t.charge() + ", table " + t.tableRange()
                        : ""
                  )
            );
         }
      );
      step(1, mc -> shot("towed-04-2b14-sight"));
      step(1, mc -> before[0] = count("mortar_shots"));
      towedTrigger("podnos");
      waitUntil(60, () -> count("mortar_shots") > before[0]);
      step(2, mc -> shot("towed-05-2b14-fire"));
      step(20, mc -> {
         mc.options.hideGui = true;
         view(mc, "camBurst");
         before[1] = count("mortar_bursts");
      });
      waitUntil(420, () -> count("mortar_bursts") > before[1]);
      step(3, mc -> shot("towed-06-2b14-burst"));
      step(40, mc -> shot("towed-07-2b14-burst-smoke"));
      step(5, mc -> note("2B14 bursts seen by the server: " + towedBursts + ", expected near " + podnosLanding));
      step(10, mc -> server(s -> {
         ServerPlayer p = player(s);
         p.stopRiding();
         TowedGunEntity gun = (TowedGunEntity)serverEntity(s, "sani");
         p.startRiding(gun, true);
         gun.lay(0.0F, 80.0F);
      }));
      step(20, mc -> {
         mc.player.setYRot(0.0F);
         mc.player.setXRot(-17.5F);
         view(mc, "camSani");
         before[0] = count("mortar_shots");
      });
      towedTrigger("sani");
      waitUntil(60, () -> count("mortar_shots") > before[0]);
      step(2, mc -> shot("towed-08-2b11-fire"));
      step(
         700,
         mc -> server(
            s -> {
               TowedGunEntity gun = (TowedGunEntity)serverEntity(s, "sani");
               double range = gun.tableRange();
               int cx = (int)Math.floor(gun.getX()) >> 4;
               int cz = (int)Math.floor(gun.getZ() + range) >> 4;
               note(
                  String.format(
                     Locale.ROOT,
                     "2B11: table %.0f m; its landing chunk %d %d loaded after the flight: %s; rounds in flight %d",
                     range,
                     cx,
                     cz,
                     s.overworld().getChunkSource().getChunkNow(cx, cz) != null,
                     MountedWeapons.rounds(s.overworld())
                  )
               );
            }
         )
      );
      step(10, mc -> server(s -> {
         ServerPlayer p = player(s);
         p.stopRiding();
         TowedGunEntity gun = (TowedGunEntity)serverEntity(s, "tow");
         gun.setAmmo(1);
         p.startRiding(gun, true);
      }));
      step(30, mc -> {
         ownView(mc);
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         mc.options.hideGui = false;
         mc.options.keyUse.setDown(true);
         Entity h = client(mc, "towTarget");
         if (h != null) {
            lookAt(mc, h.getBoundingBox().getCenter());
         }
      });
      step(40, mc -> {
         Entity h = client(mc, "towTarget");
         if (h != null) {
            lookAt(mc, h.getBoundingBox().getCenter());
         }

         note("TOW sight: on " + mc.player.getVehicle() + ", the mouse scale " + GunScope.mouseScale());
      });
      step(1, mc -> shot("towed-09-tow-sight"));
      towedTrigger("tow");
      waitUntil(200, () -> AtgmClient.flown() > 30.0);
      step(1, mc -> atgmShot("towed-10-tow-sight-flight"));
      waitUntil(200, () -> AtgmClient.flying() == 0);
      step(2, mc -> atgmShot("towed-11-tow-sight-hit"));
      step(
         40,
         mc -> {
            mc.options.keyUse.setDown(false);
            mc.options.hideGui = true;
            server(
               s -> note(
                  "TOW target after the first missile: "
                     + (serverEntity(s, "towTarget") instanceof HumveeEntity v ? (v.isRemoved() ? "removed" : "standing, hull " + v.hullHealth()) : "gone")
               )
            );
            towedTargetBack();
         }
      );
      step(30, mc -> server(s -> ((TowedGunEntity)serverEntity(s, "tow")).setAmmo(1)));
      step(20, mc -> {
         Entity h = client(mc, "towTarget");
         if (h != null) {
            lookAt(mc, h.getBoundingBox().getCenter());
         }
      });
      step(
         20,
         mc -> {
            Entity h = client(mc, "towTarget");
            if (h != null) {
               lookAt(mc, h.getBoundingBox().getCenter());
            }

            view(mc, "camTowSide");
            server(
               s -> {
                  TowedGunEntity gun = (TowedGunEntity)serverEntity(s, "tow");
                  ServerPlayer p = player(s);
                  Entity t = serverEntity(s, "towTarget");
                  note(
                     String.format(
                        Locale.ROOT,
                        "TOW side shot: laid %.1f / %.1f deg, gunner looks %.1f / %.1f, on it %s, target %s",
                        gun.turretYaw(),
                        gun.pitch(),
                        p.getYRot(),
                        p.getXRot(),
                        p.getVehicle() == gun,
                        t instanceof HumveeEntity v ? (v.isRemoved() ? "removed" : "hull " + v.hullHealth() + " at " + v.position()) : "gone"
                     )
                  );
               }
            );
         }
      );
      towedTrigger("tow");
      waitUntil(200, () -> AtgmClient.flown() > 32.0);
      step(1, mc -> atgmShot("towed-12-tow-side-wire"));
      waitUntil(200, () -> AtgmClient.flying() == 0);
      step(3, mc -> atgmShot("towed-13-tow-side-hit"));
      step(
         20,
         mc -> {
            ownView(mc);
            server(
               s -> {
                  player(s).stopRiding();
                  note(
                     "TOW target after the missiles: "
                        + (serverEntity(s, "towTarget") instanceof HumveeEntity v ? (v.isRemoved() ? "removed" : "standing, hull " + v.hullHealth()) : "gone")
                        + "; vehicle hits "
                        + vehicleHits.get()
                  );
               }
            );
         }
      );
   }

   private static Entity wreckVehicle(ServerLevel level, Object[] lane, double z, int g) {
      int x = (Integer)lane[3];
      return (Entity)(lane[1] instanceof HumveeVariant v
         ? HumveeEntity.spawn(level, x + 0.5, g + Math.max(0.4, v.rootGround() + 0.1), z, 0.0F, v, HumveeLivery.GREEN)
         : Bmp2Entity.spawn(level, x + 0.5, g + 0.05, z, 0.0F, (TrackedSpec)lane[2]));
   }

   private static void wreckLane(ServerLevel level, int g) {
      for (int x = 17; x <= 23; x++) {
         for (int z = -4; z <= 4; z++) {
            level.getChunk(x, z);
         }
      }

      for (Object[] lane : WRECK_LANES) {
         String key = (String)lane[0];
         int x = (Integer)lane[3];
         Entity e = wreckVehicle(level, lane, 20.5, g);
         if (e != null) {
            ids.put(key, e.getUUID());
         } else {
            note("spawn failed " + key);
         }

         camera(level, key + "-cam", new Vec3(x - (lane[2] != null ? 7.5 : 6.0), g + (lane[2] != null ? 2.4 : 1.9), 21.5), new Vec3(x + 0.5, g + 1.2, 20.5));
      }

      for (String key : new String[]{"w-t72", "w-btr"}) {
         Object[] lane = Arrays.stream(WRECK_LANES).filter(l -> l[0].equals(key)).findFirst().orElseThrow();
         Entity e = wreckVehicle(level, lane, 34.5, g);
         if (e != null) {
            ids.put(key + "-ok", e.getUUID());
         }
      }

      HumveeEntity gunner = HumveeEntity.spawn(
         level, 330.5, g + Math.max(0.4, HumveeVariant.BTR80UP.rootGround() + 0.1), -20.5, 0.0F, HumveeVariant.BTR80UP, HumveeLivery.GREEN
      );
      if (gunner != null) {
         ids.put("w-gunner", gunner.getUUID());
      }

      camera(level, "w-far", new Vec3(323.0, g + 7, -14.0), new Vec3(323.0, g + 1, 24.0));
      camera(level, "w-compare", new Vec3(319.0, g + 3.2, 27.5), new Vec3(330.5, g + 1.2, 27.5));
      camera(level, "w-compare-btr", new Vec3(306.0, g + 2.8, 27.5), new Vec3(314.5, g + 1.2, 27.5));
   }

   private static DamageSource taczBullet(ServerLevel level, Entity bullet, Entity shooter) {
      final ResourceKey<DamageType> key = ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("tacz:bullet"));
      Optional<Reference<DamageType>> holder = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolder(key);
      if (holder.isPresent()) {
         return new DamageSource((Holder)holder.get(), bullet, shooter);
      } else {
         final DamageType type = new DamageType("bullet", 0.0F);
         Holder<DamageType> fake = new Holder<DamageType>() {
            public DamageType value() {
               return type;
            }

            public boolean isBound() {
               return true;
            }

            public boolean is(ResourceLocation id) {
               return key.location().equals(id);
            }

            public boolean is(ResourceKey<DamageType> other) {
               return key.equals(other);
            }

            public boolean is(Predicate<ResourceKey<DamageType>> filter) {
               return filter.test(key);
            }

            public boolean is(TagKey<DamageType> tag) {
               return false;
            }

            public Stream<TagKey<DamageType>> tags() {
               return Stream.empty();
            }

            public Either<ResourceKey<DamageType>, DamageType> unwrap() {
               return Either.left(key);
            }

            public Optional<ResourceKey<DamageType>> unwrapKey() {
               return Optional.of(key);
            }

            public Kind kind() {
               return Kind.REFERENCE;
            }

            public boolean canSerializeIn(HolderOwner<DamageType> owner) {
               return true;
            }
         };
         return new DamageSource(fake, bullet, shooter);
      }
   }

   private static void wreckBurst(String key, String ammo, float damage, boolean high) {
      step(1, mc -> server(s -> {
         ServerLevel level = s.overworld();
         Entity v = serverEntity(s, key);
         if (v != null && !v.isRemoved()) {
            MountedWeapons.ammoOf = e -> ammo;
            FakePlayer shooter = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes("ivf-svo-rifle".getBytes()), "ivf-svo-rifle"));
            RandomSource random = level.random;

            for (int k = 0; k < 2; k++) {
               double up = high ? 1.9 + random.nextDouble() * 0.5 : 0.8 + random.nextDouble() * 0.9;
               double along = (random.nextDouble() - 0.5) * 3.2;
               Vec3 to = new Vec3(v.getX(), ground + up, v.getZ() + along);
               Vec3 from = to.add(-5.0, (random.nextDouble() - 0.5) * 0.2, 0.0);
               Snowball bullet = (Snowball)EntityType.SNOWBALL.create(level);
               bullet.setPos(from.x, from.y, from.z);
               bullet.setDeltaMovement(to.subtract(from).normalize().scale(4.0));
               v.hurt(taczBullet(level, bullet, shooter), damage);
            }
         }
      }));
   }

   private static void wreckRound(String key, HumveeWeaponSystem.Weapon weapon, double up, double along, int wait) {
      step(wait, mc -> server(s -> {
         ServerLevel level = s.overworld();
         Entity v = serverEntity(s, key);
         HumveeEntity btr = (HumveeEntity)serverEntity(s, "w-gunner");
         if (v != null && btr != null) {
            FakePlayer gunner = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes("ivf-svo-kpvt".getBytes()), "ivf-svo-kpvt"));
            if (gunner.getVehicle() != btr && !btr.mount(gunner, btr.variant().gunnerSeat())) {
               note("the KPVT's gunner was not seated");
            }

            try {
               double speed = HumveeWeaponSystem.forVariant(HumveeVariant.BTR80UP).spec(weapon).velocity();
               ivf.physics.math.Vec3 to = new ivf.physics.math.Vec3(v.getX(), ground + up, v.getZ() + along);
               MountedWeapons.testRound(btr, gunner, weapon, to.add(new ivf.physics.math.Vec3(-8.0, 0.0, 0.0)), new ivf.physics.math.Vec3(speed, 0.0, 0.0));
            } catch (RuntimeException var14) {
               note(key + ": no " + weapon + " round: " + var14);
            }
         }
      }));
   }

   private static String marks(MinecraftServer s, String key) {
      if (serverEntity(s, key) instanceof HitMarks.Carrier c) {
         TreeMap<String, Integer> kinds = new TreeMap<>();

         for (HitMarks.Mark m : c.hitMarks().marks()) {
            kinds.merge(
               (m.kind() == 0 ? "hole " : (m.kind() == 2 ? "dent " : "scorch ")) + String.format(Locale.ROOT, "%.1f", m.radius() * 200.0F) + " cm",
               1,
               Integer::sum
            );
         }

         return key + ": " + kinds + " (small " + c.hitMarks().smallCount() + ", sent " + c.hitMarks().sends() + ")";
      } else {
         return key + ": no marks";
      }
   }

   private static void wrecks() {
      step(5, mc -> {
         note("wrecks: Dynamic FPS, the lane at x 300");
         server(s -> {
            ServerLevel level = s.overworld();
            level.setDayTime(6000L);
            player(s).teleportTo(level, 323.5, ground, 4.0, 0.0F, 0.0F);
         });
      });
      step(5, mc -> {
         mc.options.hideGui = false;
         mc.player.connection.sendCommand("ivf vehtroop");
      });
      step(5, mc -> mc.player.connection.sendCommand("ivf vehtroop true"));
      step(10, mc -> server(s -> note("/ivf vehtroop true typed: the world keeps wrecks = " + IvfSettings.get(s).wrecks())));
      step(5, mc -> shot("wr-cmd-chat"));
      step(1, mc -> mc.options.hideGui = true);
      step(60, mc -> server(s -> note("wreck lane: " + Arrays.stream(WRECK_LANES).map(l -> l[0] + " " + (serverEntity(s, (String)l[0]) != null)).toList())));
      String[][] bursts = new String[][]{{"w-humvee", "false"}, {"w-btr", "true"}, {"w-t72", "true"}};

      for (String[] b : bursts) {
         String key = b[0];
         boolean high = key.equals("w-t72");
         step(10, mc -> view(mc, key + "-cam"));
         step(20, mc -> shot("wr-" + key.substring(2) + "-0-clean"));
         if (key.equals("w-humvee")) {
            step(1, mc -> TracerClient.bulletPuff = false);

            for (int i = 0; i < 6; i++) {
               wreckBurst(key, i % 2 == 0 ? "tacz:545x39" : "tacz:762x54", i % 2 == 0 ? 6.0F : 12.0F, false);
            }

            step(0, mc -> shot("wr-humvee-1-burst-before"));

            for (int i = 0; i < 4; i++) {
               wreckBurst(key, "tacz:545x39", 6.0F, false);
            }

            step(30, mc -> TracerClient.bulletPuff = true);
         }

         for (int i = 0; i < 6; i++) {
            wreckBurst(key, i % 3 == 2 ? "tacz:762x54" : "tacz:545x39", i % 3 == 2 ? 12.0F : 6.0F, high);
         }

         step(0, mc -> shot("wr-" + key.substring(2) + "-2-burst-now"));

         for (int i = 0; i < 10; i++) {
            wreckBurst(
               key,
               i != 4 && i != 9 ? (i % 2 == 0 ? "tacz:545x39" : "tacz:762x54") : "tacz:50bmg",
               i != 4 && i != 9 ? (i % 2 == 0 ? 6.0F : 12.0F) : 55.0F,
               high && i % 2 == 0
            );
         }

         if (key.equals("w-t72")) {
            for (int i = 0; i < 4; i++) {
               wreckRound(key, HumveeWeaponSystem.Weapon.KPVT, 1.2 + i * 0.3, -1.0 + i * 0.6, 2);
            }

            for (int i = 0; i < 6; i++) {
               wreckRound(key, HumveeWeaponSystem.Weapon.PKT, 2.1, -1.5 + i * 0.5, 1);
            }

            step(1, mc -> shot("wr-t72-2b-mg-now"));
         }

         step(40, mc -> shot("wr-" + key.substring(2) + "-3-marks"));
         step(1, mc -> server(s -> note(marks(s, key))));
      }

      step(10, mc -> view(mc, "w-far"));
      step(20, mc -> shot("wr-w0-far-before"));
      step(
         1,
         mc -> server(
            s -> {
               ServerLevel level = s.overworld();
               DamageSource source = level.damageSources().generic();

               for (Object[] lanexx : WRECK_LANES) {
                  Entity e = serverEntity(s, (String)lanexx[0]);
                  if (e instanceof HumveeEntity h) {
                     h.applyWeaponDamage(100000.0F, source);
                  } else if (e instanceof Bmp2Entity t) {
                     t.applyHullDamage(100000.0F, source);
                  }
               }

               for (Object[] lanex : WRECK_LANES) {
                  Entity e = serverEntity(s, (String)lanex[0]);
                  Vec3 at = new Vec3(((Integer)lanex[3]).intValue() + 0.5, ground + 1, 20.5);
                  List<VehicleWreckEntity> found = level.getEntitiesOfClass(VehicleWreckEntity.class, new AABB(at, at).inflate(5.0));
                  if (!found.isEmpty()) {
                     ids.put(lanex[0] + "-wreck", found.get(0).getUUID());
                  }

                  note(
                     lanex[0]
                        + ": vehicle "
                        + (e != null && !e.isRemoved() ? "still there" : "gone")
                        + ", wreck "
                        + (
                           found.isEmpty()
                              ? "none"
                              : found.get(0).model()
                                 + " "
                                 + found.get(0).parts().size()
                                 + " parts, box "
                                 + found.get(0).getBoundingBox()
                                 + ", marks "
                                 + found.get(0).hitMarks().size()
                        )
                  );
               }
            }
         )
      );
      step(60, mc -> shot("wr-w1-far-burning"));
      step(1, mc -> note("client wrecks: " + Arrays.stream(WRECK_LANES).map(l -> l[0] + " " + (client(mc, l[0] + "-wreck") != null)).toList()));

      for (Object[] lane : WRECK_LANES) {
         String key = (String)lane[0];
         step(5, mc -> view(mc, key + "-cam"));
         step(15, mc -> shot("wr-w2-" + key.substring(2) + "-close-burning"));
      }

      step(5, mc -> view(mc, "w-compare"));
      step(15, mc -> shot("wr-w3-t72-beside-intact-burning"));
      step(
         1,
         mc -> server(
            s -> {
               ServerPlayer p = player(s);
               if (serverEntity(s, "w-bmp-wreck") instanceof VehicleWreckEntity wreck) {
                  p.getInventory().clearContent();
                  p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)VehicleRegistry.WRENCH.get()));
                  boolean var6x = wreck.hurt(s.overworld().damageSources().playerAttack(p), 1.0F);
                  p.setShiftKeyDown(true);
                  boolean taken = wreck.hurt(s.overworld().damageSources().playerAttack(p), 1.0F);
                  boolean again = wreck.hurt(s.overworld().damageSources().playerAttack(p), 1.0F);
                  p.setShiftKeyDown(false);
                  note(
                     "145m: wrench without sneaking took it "
                        + var6x
                        + "; sneaking took it "
                        + taken
                        + ", again "
                        + again
                        + ", removed "
                        + wreck.isRemoved()
                        + ", items "
                        + p.getInventory()
                           .items
                           .stream()
                           .filter(ix -> ix.is((Item)VehicleWrecks.WRECK_ITEM.get()))
                           .map(ix -> ix.getHoverName().getString())
                           .toList()
                  );
               } else {
                  note("145m: no BMP-2 wreck");
               }
            }
         )
      );
      step(5, mc -> view(mc, "w-bmp-cam"));
      step(15, mc -> shot("wr-m1-bmp-wreck-taken"));
      step(2, mc -> {
         ownView(mc);
         mc.options.hideGui = false;
         Inventory inv = mc.player.getInventory();

         for (int ix = 0; ix < 9; ix++) {
            if (((ItemStack)inv.items.get(ix)).is((Item)VehicleWrecks.WRECK_ITEM.get())) {
               inv.selected = ix;
            }
         }
      });
      step(10, mc -> shot("wr-m2-hotbar-wreck-item"));
      step(
         1,
         mc -> {
            mc.options.hideGui = true;
            server(
               s -> {
                  ServerPlayer p = player(s);
                  int slot = -1;

                  for (int ix = 0; ix < 9; ix++) {
                     if (((ItemStack)p.getInventory().items.get(ix)).is((Item)VehicleWrecks.WRECK_ITEM.get())) {
                        slot = ix;
                     }
                  }

                  if (slot < 0) {
                     note("145m: no wreck item");
                  } else {
                     p.getInventory().selected = slot;
                     p.setYRot(90.0F);
                     BlockPos below = new BlockPos(346, ground - 1, 20);
                     InteractionResult used = ((ItemStack)p.getInventory().items.get(slot))
                        .useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(new Vec3(346.5, ground, 20.5), Direction.UP, below, false)));
                     List<VehicleWreckEntity> put = s.overworld()
                        .getEntitiesOfClass(VehicleWreckEntity.class, new AABB(346.5, ground, 20.5, 346.5, ground + 1, 20.5).inflate(4.0), e -> !e.isRemoved());
                     note(
                        "145m: put down "
                           + used
                           + ", wrecks there "
                           + put.stream().map(w -> w.model() + " " + w.parts().size() + " parts, yaw " + Math.round(w.getYRot())).toList()
                     );
                  }
               }
            );
         }
      );
      step(10, mc -> view(mc, "w-bmp-cam"));
      step(15, mc -> shot("wr-m3-bmp-wreck-put-down"));
      step(400, mc -> view(mc, "w-far"));
      step(15, mc -> shot("wr-w4-far-smoke"));

      for (Object[] lane : WRECK_LANES) {
         String key = (String)lane[0];
         step(5, mc -> view(mc, key + "-cam"));
         step(15, mc -> shot("wr-w5-" + key.substring(2) + "-close-smoke"));
      }

      step(5, mc -> view(mc, "w-compare-btr"));
      step(15, mc -> shot("wr-w6-btr-beside-intact"));
      step(1300, mc -> view(mc, "w-compare"));
      step(15, mc -> shot("wr-w7-t72-beside-intact-cold"));

      for (Object[] lane : WRECK_LANES) {
         String key = (String)lane[0];
         step(5, mc -> view(mc, key + "-cam"));
         step(15, mc -> shot("wr-w8-" + key.substring(2) + "-close-cold"));
      }

      step(5, mc -> view(mc, "w-far"));
      step(15, mc -> shot("wr-w9-far-cold"));
      step(5, mc -> {
         ownView(mc);
         note("wrecks in all: " + TracerClient.diagnostics());
         mc.player.connection.sendCommand("ivf vehtroop false");
      });
      step(10, mc -> server(s -> note("/ivf vehtroop false typed: the world keeps wrecks = " + IvfSettings.get(s).wrecks())));
   }

   private static int r145oLayers(int x, int z) {
      double wave = 0.5 + 0.5 * Math.sin(x * 0.7) * Math.cos(z * 0.45);
      int jitter = Math.floorMod(x * 734287 + z * 912931, 3) - 1;
      return Math.max(3, Math.min(8, 3 + (int)Math.round(5.0 * wave) + jitter));
   }

   private static void r145oLane(ServerLevel level, int g) {
      for (int x = 17; x <= 23; x++) {
         for (int z = -2; z <= 7; z++) {
            level.getChunk(x, z);
         }
      }

      IvfSettings.get(level.getServer()).setWinterGround(false);

      for (int x = 296; x <= 316; x++) {
         for (int z = 20; z <= 44; z++) {
            boolean rim = x == 296 || x == 316 || z == 20 || z == 44;
            level.setBlock(new BlockPos(x, g - 3, z), Blocks.WATER.defaultBlockState(), 2);
            level.setBlock(new BlockPos(x, g - 2, z), Blocks.WATER.defaultBlockState(), 2);
            level.setBlock(new BlockPos(x, g - 1, z), (rim ? Blocks.PACKED_ICE : Blocks.ICE).defaultBlockState(), 2);
         }
      }

      Bmp2Entity tank = Bmp2Entity.spawn(level, 301.5, g + 0.05, 32.5, 0.0F, TrackedSpec.T72A);
      HumveeEntity car = HumveeEntity.spawn(level, 311.5, g + 0.4, 32.5, 0.0F, HumveeVariant.M1167, HumveeLivery.GREEN);
      Bmp2Entity bmp = Bmp2Entity.spawn(level, 333.5, g + 0.05, 4.5, 0.0F, TrackedSpec.BMP2);
      HumveeEntity ural = HumveeEntity.spawn(level, 345.5, g + 0.4, 5.5, 0.0F, HumveeVariant.URAL4320, HumveeLivery.GREEN);

      for (int x = 326; x <= 352; x++) {
         for (int z = 0; z <= 90; z++) {
            level.setBlock(new BlockPos(x, g, z), (BlockState)Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, r145oLayers(x, z)), 2);
         }
      }

      Object[][] all = new Object[][]{{"o-t72", tank}, {"o-humvee", car}, {"o-bmp", bmp}, {"o-ural", ural}};

      for (Object[] v : all) {
         if (v[1] instanceof Entity e) {
            ids.put((String)v[0], e.getUUID());
         } else {
            note("spawn failed " + v[0]);
         }
      }

      for (Entity e : new Entity[]{bmp, ural}) {
         if (e != null) {
            ArmorStand stand = new ArmorStand(level, e.getX(), e.getY() + 1.0, e.getZ());
            stand.setInvisible(true);
            stand.setSilent(true);
            stand.setInvulnerable(true);
            level.addFreshEntity(stand);
            boolean seated = e instanceof Bmp2Entity b ? fill(b) && b.mountBot(stand, 0) : e instanceof HumveeEntity h && fill(h) && h.mountBot(stand, 0);
            if (!seated) {
               note("no driver in " + e);
            }
         }
      }

      camera(level, "o-ice", new Vec3(306.5, g + 6, 14.0), new Vec3(306.5, g - 0.5, 32.5));
      camera(level, "o-ice-close", new Vec3(296.5, g + 2.6, 25.0), new Vec3(301.5, g, 32.5));
      camera(level, "o-snow-side", new Vec3(321.0, g + 3.5, 22.0), new Vec3(339.5, g + 0.5, 22.0));
      camera(level, "o-snow-start", new Vec3(339.5, g + 4, -9.0), new Vec3(339.5, g + 0.5, 8.0));
      camera(level, "o-snow-rut", new Vec3(339.5, g + 12, -4.0), new Vec3(339.5, g, 34.0));
      camera(level, "o-snow-rut-close", new Vec3(336.0, g + 2.2, 4.0), new Vec3(333.5, g, 16.0));
   }

   private static boolean fill(Bmp2Entity b) {
      b.fuelTank().set(b.fuelTank().capacity());
      return true;
   }

   private static boolean fill(HumveeEntity h) {
      h.fuelTank().set(h.fuelTank().capacity());
      return true;
   }

   private static void r145oState(String label) {
      step(
         1,
         mc -> server(
            s -> {
               ServerLevel level = s.overworld();
               StringBuilder b = new StringBuilder(label + ":");

               for (String key : new String[]{"o-t72", "o-humvee", "o-bmp", "o-ural"}) {
                  Entity e = serverEntity(s, key);
                  b.append(' ')
                     .append(key)
                     .append(e == null ? "=gone" : String.format(Locale.ROOT, "=(%.1f %.2f %.1f)", e.getX(), e.getY() - ground, e.getZ()));
                  if (e instanceof Bmp2Entity t) {
                     b.append(t.assembly().owner().physics().frozen(t.rig().hull()) ? " held" : " free");
                  }

                  if (e instanceof HumveeEntity h) {
                     b.append(VehicleWorld.get(level).physics().frozen(h.rig().car().chassis()) ? " held" : " free")
                        .append(VehicleWorld.get(level).dormantForTests(h) ? " dormant" : "");
                  }
               }

               ServerPlayer pl = player(s);
               b.append(String.format(Locale.ROOT, " player (%.1f %.1f %.1f)", pl.getX(), pl.getY() - ground, pl.getZ()));
               int ice = 0;
               int pressed = 0;

               for (int x = 297; x <= 315; x++) {
                  for (int z = 21; z <= 43; z++) {
                     if (level.getBlockState(new BlockPos(x, ground - 1, z)).is(Blocks.ICE)) {
                        ice++;
                     }
                  }
               }

               for (int x = 326; x <= 352; x++) {
                  for (int zx = 0; zx <= 90; zx++) {
                     BlockState st = level.getBlockState(new BlockPos(x, ground, zx));
                     if (st.is(Blocks.SNOW) && (Integer)st.getValue(SnowLayerBlock.LAYERS) == 1) {
                        pressed++;
                     }
                  }
               }

               b.append(" ice left ")
                  .append(ice)
                  .append("/")
                  .append(437)
                  .append(", snow columns pressed to 1 layer ")
                  .append(pressed)
                  .append(", broken ")
                  .append(WinterGround.iceBroken)
                  .append(", pressed ")
                  .append(WinterGround.snowPressed)
                  .append(", peak/tick ")
                  .append(WinterGround.peakPerTick);
               note(b.toString());
            }
         )
      );
   }

   private static void r145oDrive(int ticks, float gas) {
      for (int t = 0; t < ticks; t += 5) {
         step(5, mc -> server(s -> {
            if (serverEntity(s, "o-bmp") instanceof Bmp2Entity b) {
               b.driveBot(gas, 0.0F, gas <= 0.0F);
            }

            if (serverEntity(s, "o-ural") instanceof HumveeEntity h) {
               h.driveBot(gas, 0.0, gas <= 0.0F ? 1.0 : 0.0, false);
            }
         }));
      }
   }

   private static void r145o() {
      step(10, mc -> server(s -> {
         VehicleWorld.DORMANCY_FOR_TESTS = false;
         player(s).teleportTo(s.overworld(), 306.5, ground, 10.0, 0.0F, 0.0F);
      }));
      step(120, mc -> mc.options.hideGui = true);
      step(10, mc -> view(mc, "o-ice"));
      r145oState("ice before");
      step(1, mc -> shot("r145o-1-ice-before"));
      step(1, mc -> view(mc, "o-ice-close"));
      step(10, mc -> shot("r145o-2-ice-before-close"));
      step(1, mc -> server(s -> IvfSettings.get(s).setWinterGround(true)));
      step(1, mc -> view(mc, "o-ice"));
      step(26, mc -> {});
      r145oState("ice breaking");
      step(1, mc -> shot("r145o-3-ice-breaking"));
      step(120, mc -> {});
      r145oState("ice after");
      step(1, mc -> shot("r145o-4-ice-after"));
      step(1, mc -> view(mc, "o-ice-close"));
      step(10, mc -> shot("r145o-5-ice-after-close"));
      step(1, mc -> server(s -> player(s).teleportTo(s.overworld(), 322.5, ground, -14.0, 0.0F, 0.0F)));
      step(1, mc -> view(mc, "o-snow-start"));
      r145oState("snow before");
      step(10, mc -> shot("r145o-6-snow-before"));
      step(1, mc -> view(mc, "o-snow-side"));
      r145oDrive(100, 1.0F);
      r145oState("snow driving");
      step(1, mc -> shot("r145o-7-snow-driving"));
      r145oDrive(120, 1.0F);
      r145oDrive(20, 0.0F);
      r145oState("snow after");
      step(1, mc -> view(mc, "o-snow-rut"));
      step(10, mc -> shot("r145o-8-snow-ruts"));
      step(1, mc -> view(mc, "o-snow-rut-close"));
      step(10, mc -> shot("r145o-9-snow-ruts-close"));
      step(1, mc -> VehicleWorld.DORMANCY_FOR_TESTS = null);
      step(5, mc -> ownView(mc));
   }
}
