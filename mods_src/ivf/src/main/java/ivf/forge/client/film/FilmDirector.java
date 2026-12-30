package ivf.forge.client.film;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import ivf.aircraft.Su25Controls;
import ivf.aircraft.ah1z.Ah1zLoadout;
import ivf.aircraft.ah1z.Ah1zPoints;
import ivf.aircraft.ah1z.Ah1zStores;
import ivf.aircraft.ah1z.Ah1zTss;
import ivf.aircraft.gear.GearLegSpec;
import ivf.aircraft.gear.Su25Gear;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreCatalog;
import ivf.aircraft.stores.StoreType;
import ivf.aircraft.weapons.ReleaseMode;
import ivf.forge.ForgeAssemblyBinding;
import ivf.forge.aircraft.Su25Assembly;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.ah1z.Ah1zWeaponNetwork;
import ivf.forge.aircraft.ah1z.client.Ah1zThermal;
import ivf.forge.aircraft.ah1z.client.Ah1zTssClient;
import ivf.forge.client.AtgmScope;
import ivf.forge.client.GunScope;
import ivf.forge.client.IvfClientEvents;
import ivf.forge.client.audio.GameAudioCapture;
import ivf.forge.client.launcher.FilmSights;
import ivf.forge.launcher.LauncherRegistry;
import ivf.forge.launcher.TowedGunEntity;
import ivf.forge.launcher.Zu23Entity;
import ivf.forge.mixin.CameraPositionAccess;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.Bmp2Weapons;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.TrackedNetwork;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.humvee.VehicleKit;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.tracks.TrackedSpec;
import ivf.physics.world.PhysicsWorld;
import ivf.physics.world.WorldSnapshot;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.Timer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.client.event.RenderLivingEvent.Post;
import net.minecraftforge.client.event.RenderLivingEvent.Pre;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.Event.Result;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class FilmDirector {
   private static final String SCENE = System.getProperty("ivf.film");
   private static final boolean ENABLED = SCENE != null;
   private static final FilmClock CLOCK = ENABLED ? new FilmClock() : null;
   private static final int BOOT = 0;
   private static final int OPENING = 1;
   private static final int PREP = 2;
   private static final int SETTLE = 3;
   private static final int SETUP = 4;
   private static final int ROLL = 5;
   private static JsonObject scene;
   private static Path out;
   private static int stage;
   private static int ticks;
   private static int since;
   private static int takeIndex;
   private static int fps;
   private static int rollStart;
   private static int nativeWidth;
   private static int nativeHeight;
   private static volatile boolean done;
   private static CompletableFuture<Void> action;
   private static double ox;
   private static double oz;
   private static double heading;
   private static ivf.physics.math.Vec3 forward;
   private static ivf.physics.math.Vec3 right;
   private static volatile FilmDirector.Take take;
   private static FilmCapture capture;
   private static boolean recording;
   private static boolean clockInstalled;
   private static boolean overlayFailed;
   private static long wallStart;
   private static final List<String> report = new ArrayList<>();
   private static volatile boolean locked;
   private static final Semaphore permits = new Semaphore(0);
   private static final AtomicInteger serverDone = new AtomicInteger();
   private static int clientLocked;
   private static volatile FilmDirector.Shot shown;
   private static volatile boolean signalLost;
   private static final ConcurrentLinkedQueue<FilmDirector.FilmTracer> shotTracers = new ConcurrentLinkedQueue<>();
   private static final List<FilmDirector.FilmTracer> filmTracers = new ArrayList<>();
   private static final ConcurrentLinkedQueue<Vec3> bloomQueue = new ConcurrentLinkedQueue<>();
   private static final List<double[]> blooms = new ArrayList<>();
   private static final Map<String, Integer> seenShots = new HashMap<>();
   private static final Random tracerRandom = new Random(146L);
   private static volatile FilmDirector.View lastView;
   private static final Map<Long, Integer> dugGround = new HashMap<>();
   private static Method ragdollPush;
   private static boolean ragdollTried;
   private static final Map<Integer, Integer> flung = new HashMap<>();
   private static Method taczOperator;
   private static Method taczAimM;
   private static Method taczDraw;
   private static Method taczShootM;
   private static Method taczReload;
   private static boolean taczTried;
   private static Method visualPitch;
   private static Method visualRoll;
   private static final Map<String, FilmDirector.Eased> eased = new HashMap<>();
   private static boolean frameCall;
   private static volatile float lastPartial;
   private static Field filmAimF;
   private static boolean filmAimTried;
   private static boolean airPoseTried;
   private static final Map<String, Field> fields = new HashMap<>();
   private static volatile boolean flirOn;
   private static Method boreErrorM;
   private static final ConcurrentLinkedDeque<double[]> bursts = new ConcurrentLinkedDeque<>();
   private static double povFov = 70.0;
   private static final Set<Entity> RISEN = Collections.newSetFromMap(new IdentityHashMap<>());
   private static Method osd;
   private static Constructor<?> osdStatus;
   private static final FilmDirector.Shot PLAIN = new FilmDirector.Shot();
   private static Method fpvOsd;

   private FilmDirector() {
   }

   private static double num(JsonObject o, String key, double fallback) {
      return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsDouble() : fallback;
   }

   private static String text(JsonObject o, String key, String fallback) {
      return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsString() : fallback;
   }

   private static boolean flag(JsonObject o, String key, boolean fallback) {
      return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsBoolean() : fallback;
   }

   private static List<String> strings(JsonObject o, String key) {
      ArrayList<String> list = new ArrayList<>();
      if (o.has(key)) {
         for (JsonElement e : o.getAsJsonArray(key)) {
            list.add(e.getAsString());
         }
      }

      return list;
   }

   private static ivf.physics.math.Vec3 triple(JsonElement e) {
      JsonArray a = e.getAsJsonArray();
      return new ivf.physics.math.Vec3(a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble());
   }

   private static ivf.physics.math.Vec3 sceneVector(ivf.physics.math.Vec3 local) {
      return right.multiply(local.x()).add(ivf.physics.math.Vec3.Y.multiply(local.y())).add(forward.multiply(local.z()));
   }

   private static int ground(ServerLevel level, double x, double z) {
      level.getChunk(Mth.floor(x) >> 4, Mth.floor(z) >> 4);
      return level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
   }

   private static ivf.physics.math.Vec3 point(ServerLevel level, JsonElement e, boolean absolute) {
      ivf.physics.math.Vec3 local = triple(e);
      double x = ox + right.x() * local.x() + forward.x() * local.z();
      double z = oz + right.z() * local.x() + forward.z() * local.z();
      return new ivf.physics.math.Vec3(x, absolute ? local.y() : ground(level, x, z) + local.y(), z);
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static ServerPlayer player(MinecraftServer s) {
      return s.getPlayerList().getPlayer(Minecraft.getInstance().player.getUUID());
   }

   private static void command(MinecraftServer s, String line) {
      note("command: " + line);
      s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput().withPermission(4), line);
   }

   private static void note(String line) {
      synchronized (report) {
         report.add(line);
      }

      System.out.println("IVF FILM: " + line);
   }

   private static void next(int value) {
      stage = value;
      since = ticks;
      note("stage " + value);
   }

   private static void setup(MinecraftServer s, FilmDirector.Take t) {
      ServerLevel level = s.overworld();

      for (String line : strings(t.def, "commands")) {
         command(s, line);
      }

      if (t.def.has("snowCover")) {
         try {
            JsonObject c = t.def.getAsJsonObject("snowCover");
            Method grow = Class.forName("com.fpsvo.weather.SnowCover").getMethod("grow", ServerLevel.class, BlockPos.class, int.class, int.class, float.class);
            note(
               "snow cover: "
                  + grow.invoke(
                     null, level, BlockPos.containing(ox, 0.0, oz), (int)num(c, "radius", 8.0), (int)num(c, "passes", 60.0), (float)num(c, "strength", 1.0)
                  )
                  + " blocks changed"
            );
         } catch (Throwable var9) {
            note("snow cover: " + var9);
         }
      }

      if (t.def.has("dig")) {
         for (JsonElement e : t.def.getAsJsonArray("dig")) {
            FilmDirector.Cue c = new FilmDirector.Cue();
            c.def = e.getAsJsonObject();
            cue(s, t, c);
         }
      }

      if (t.def.has("actors")) {
         for (JsonElement e : t.def.getAsJsonArray("actors")) {
            FilmDirector.Actor a = new FilmDirector.Actor();
            a.def = e.getAsJsonObject();
            a.id = text(a.def, "id", "actor" + t.actors.size());
            spawn(level, t, a);
            t.actors.put(a.id, a);
         }
      }

      if (t.def.has("timeline")) {
         for (JsonElement e : t.def.getAsJsonArray("timeline")) {
            FilmDirector.Cue c = new FilmDirector.Cue();
            c.def = e.getAsJsonObject();
            c.at = num(c.def, "at", 0.0);
            t.cues.add(c);
         }
      }

      if (t.def.has("pov")) {
         FilmPov.setup(level, player(s), t.def.getAsJsonObject("pov"), (e, absolute) -> point(level, e, absolute), heading, FilmDirector::note);
         t.ready = true;
      } else {
         player(s).getInventory().clearContent();
         JsonArray cameras = t.def.getAsJsonArray("camera");

         for (int i = 0; i < cameras.size(); i++) {
            FilmDirector.Shot shot = new FilmDirector.Shot();
            shot.def = cameras.get(i).getAsJsonObject();
            shot.at = num(shot.def, "at", 0.0);
            shot.end = i + 1 < cameras.size() ? num(cameras.get(i + 1).getAsJsonObject(), "at", t.seconds) : t.seconds;
            JsonObject pos = shot.def.getAsJsonObject("pos");
            boolean absolute = flag(pos, "absolute", false);
            if (pos.has("fixed")) {
               shot.fixed = point(level, pos.get("fixed"), absolute);
            }

            if (pos.has("move")) {
               JsonArray m = pos.getAsJsonArray("move");
               shot.from = point(level, m.get(0), absolute);
               shot.to = point(level, m.get(1), absolute);
            }

            if (pos.has("orbit") && pos.get("orbit").isJsonArray()) {
               shot.centre = point(level, pos.get("orbit"), absolute);
            }

            JsonObject look = shot.def.getAsJsonObject("look");
            if (look != null && look.has("point")) {
               shot.lookPoint = point(level, look.get("point"), flag(look, "absolute", false));
            }

            if (look != null && look.has("from")) {
               shot.lookFrom = point(level, look.get("from"), flag(look, "absolute", false));
            }

            t.shots.add(shot);
         }

         FilmDirector.Shot first = t.shots.get(0);
         ivf.physics.math.Vec3 at = first.fixed != null ? first.fixed : (first.from != null ? first.from : first.centre);
         if (at == null) {
            JsonObject posx = first.def.getAsJsonObject("pos");
            FilmDirector.Actor a = t.actors.get(text(posx, posx.has("actor") ? "actor" : (posx.has("nose") ? "nose" : "orbit"), ""));
            if (a != null && a.entity != null) {
               at = new ivf.physics.math.Vec3(a.entity.getX(), a.entity.getY() + 6.0, a.entity.getZ());
            }
         }

         if (at != null) {
            player(s).teleportTo(level, at.x(), at.y(), at.z(), 0.0F, 0.0F);
         }

         t.ready = true;
      }
   }

   private static void spawn(ServerLevel level, FilmDirector.Take t, FilmDirector.Actor a) {
      JsonArray at = a.def.getAsJsonArray("at");
      double r = at.get(0).getAsDouble();
      double f = at.get(1).getAsDouble();
      double x = ox + right.x() * r + forward.x() * f;
      double z = oz + right.z() * r + forward.z() * f;
      float yaw = (float)Mth.wrapDegrees(heading + num(a.def, "yaw", 0.0));

      for (int cx = (Mth.floor(x) >> 4) - 2; cx <= (Mth.floor(x) >> 4) + 2; cx++) {
         for (int cz = (Mth.floor(z) >> 4) - 2; cz <= (Mth.floor(z) >> 4) + 2; cz++) {
            level.getChunk(cx, cz);
         }
      }

      int g = ground(level, x, z);
      String kind = text(a.def, "kind", "tracked");

      try {
         if (kind.equals("tracked")) {
            TrackedSpec spec = (TrackedSpec)TrackedSpec.class.getField(text(a.def, "spec", "T72A")).get(null);
            Bmp2Entity b = null;

            for (double lift : new double[]{num(a.def, "up", 0.05), 0.5, 1.0, 1.6, 2.4}) {
               b = Bmp2Entity.spawn(level, x, g + lift, z, yaw, spec);
               if (b != null) {
                  break;
               }
            }

            if (b == null) {
               note(a.id + ": no room to spawn at " + x + " " + g + " " + z);
               return;
            }

            b.resupply();
            a.entity = b;
            if (a.def.has("livery")) {
               b.setPaint(HumveeLivery.valueOf(text(a.def, "livery", "GREEN")));
            }

            if (a.def.has("kits")) {
               ArrayList<VehicleKit> kits = new ArrayList<>();

               for (JsonElement k : a.def.getAsJsonArray("kits")) {
                  kits.add(VehicleKit.valueOf(k.getAsString()));
               }

               b.setKits(kits);
            }

            if (flag(a.def, "crew", true)) {
               a.driver = helper(level, t, x, g + 1, z);
               if (!b.mountBot(a.driver, 0)) {
                  note(a.id + ": the driver was not seated");
               }

               a.gunner = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes(("ivf-film-" + a.id).getBytes()), "film-" + a.id));
               a.gunner.stopRiding();
               a.gunner.moveTo(x, g + 1, z);
               if (flag(a.def, "gunner", true) && !b.mount(a.gunner, b.gunnerSeat())) {
                  note(a.id + ": the gunner was not seated");
               }
            }
         } else if (kind.equals("soldier")) {
            Entity man = soldier(level, a.def, x, a.def.has("y") ? num(a.def, "y", g) : g + num(a.def, "up", 0.0), z, yaw);
            if (man == null) {
               return;
            }

            if (flag(a.def, "mortal", false)) {
               man.setInvulnerable(false);
               man.setSilent(false);
               if (man instanceof LivingEntity frail && a.def.has("health")) {
                  frail.setHealth((float)num(a.def, "health", 2.0));
               }
            }

            a.entity = man;
            if (a.def.has("ride")) {
               FilmDirector.Actor car = t.actors.get(text(a.def, "ride", ""));
               if (car == null || !(car.entity instanceof Bmp2Entity b && man instanceof LivingEntity rider)) {
                  note(a.id + ": no vehicle " + text(a.def, "ride", ""));
               } else if (!b.mountBot(rider, (int)num(a.def, "seat", 3.0))) {
                  note(a.id + ": not seated in " + car.id);
               }
            }

            if (text(a.def, "pose", "").equals("crouch")) {
               man.setPose(net.minecraft.world.entity.Pose.CROUCHING);
            }

            if (a.def.has("armor") && man instanceof LivingEntity l) {
               for (Entry<String, JsonElement> slot : a.def.getAsJsonObject("armor").entrySet()) {
                  Item item = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation(slot.getValue().getAsString()));
                  if (item != null && item != Items.AIR) {
                     String var62 = slot.getKey();

                     l.setItemSlot(switch (var62) {
                        case "head" -> EquipmentSlot.HEAD;
                        case "legs" -> EquipmentSlot.LEGS;
                        case "feet" -> EquipmentSlot.FEET;
                        default -> EquipmentSlot.CHEST;
                     }, new ItemStack(item));
                  } else {
                     note(a.id + ": no item " + slot.getValue().getAsString());
                  }
               }
            }
         } else if (kind.equals("humvee")) {
            HumveeEntity h = HumveeEntity.spawn(
               level,
               x,
               g + num(a.def, "up", 0.4),
               z,
               yaw,
               HumveeVariant.valueOf(text(a.def, "variant", "M1167")),
               HumveeLivery.valueOf(text(a.def, "livery", "GREEN"))
            );
            if (h == null) {
               note(a.id + ": no room to spawn");
               return;
            }

            a.entity = h;
            if (flag(a.def, "crew", true)) {
               a.driver = helper(level, t, x, g + 1, z);
               if (!h.mountBot(a.driver, 0)) {
                  note(a.id + ": the driver was not seated");
               }
            }

            if (flag(a.def, "gunner", false)) {
               a.gunBot = helper(level, t, x, g + 1, z);
               if (!h.mountBot(a.gunBot, h.variant().gunnerSeat())) {
                  note(a.id + ": the gunner was not seated");
                  a.gunBot = null;
               } else if (text(a.def, "variant", "").equals("BTR80A")) {
                  h.weaponSystem().input(0L, level.getGameTime(), HumveeWeaponSystem.Weapon.A72_HE, false, false);
               }
            }
         } else if (kind.equals("ah1z")) {
            Ah1zEntity hx = Ah1zEntity.spawn(level, x, g + num(a.def, "up", 40.0), z, yaw);
            if (hx == null) {
               note(a.id + ": no room to spawn");
               return;
            }

            a.entity = hx;
            hx.assembly().launch(ivf.physics.math.Vec3.ZERO);
            if (flag(a.def, "stores", false)) {
               for (int i = 0; i < Ah1zLoadout.STATIONS; i++) {
                  StoreType store = Ah1zPoints.tipStation(i) ? Ah1zStores.AIM9 : Ah1zStores.HELLFIRE_X4;
                  hx.hang(i, new Loadout.Slot(store, store.rounds(), 0.0));
               }
            }

            Field bf = hx.assembly().getClass().getDeclaredField("bodies");
            bf.setAccessible(true);
            List<BodyHandle> bodies = (List<BodyHandle>)bf.get(hx.assembly());
            PhysicsWorld world = hx.assembly().owner().physics();
            a.heliBodies = bodies;
            a.heliPose = new ArrayList<>();

            for (BodyHandle b : bodies) {
               a.heliPose.add(world.state(b));
            }

            a.heliRoot = Math.max(0, bodies.indexOf(hx.assembly().fuselage()));
            if (a.def.has("orbit")) {
               a.orbitAt = point(level, a.def.get("orbit"), false);
            }

            if (flag(a.def, "gunner", true)) {
               a.gunner = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes(("ivf-film-" + a.id).getBytes()), "film-" + a.id));
               a.gunner.moveTo(x, g + 1, z, yaw, 0.0F);
               if (!hx.mount(a.gunner, 1)) {
                  note(a.id + ": the gunner was not seated");
               }
            }
         } else if (kind.equals("su25")) {
            Su25Entity j = Su25Entity.spawn(level, x, g + num(a.def, "up", 60.0), z, yaw);
            if (j == null) {
               note(a.id + ": no room to spawn");
               return;
            }

            a.entity = j;
            double hxx = Math.toRadians(yaw);
            j.assembly().launchLevel(new ivf.physics.math.Vec3(-Math.sin(hxx), 0.0, Math.cos(hxx)).multiply(80.0));
            jet(a);
            PhysicsWorld world = j.assembly().owner().physics();
            a.heliBodies = j.assembly().bodies();
            a.heliPose = new ArrayList<>();

            for (BodyHandle b : a.heliBodies) {
               a.heliPose.add(world.state(b));
            }

            stowGear(a);
            a.heliRoot = Math.max(0, a.heliBodies.indexOf(j.assembly().fuselage()));
            a.gunner = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes(("ivf-film-" + a.id).getBytes()), "film-" + a.id));
            a.gunner.moveTo(x, g + 1, z, yaw, 0.0F);
            if (!j.mount(a.gunner)) {
               note(a.id + ": the pilot was not seated");
            }
         } else {
            if (kind.equals("fpv") || (kind.equals("shahed") || kind.equals("geran5")) && a.def.has("track")) {
               a.track = new ArrayList<>();

               for (JsonElement q : a.def.getAsJsonArray("track")) {
                  JsonArray w = q.getAsJsonArray();
                  a.track.add(new double[]{w.get(0).getAsDouble(), w.get(1).getAsDouble(), w.get(2).getAsDouble(), w.get(3).getAsDouble()});
               }

               if (a.def.get("target").isJsonArray()) {
                  a.trackPoint = point(level, a.def.get("target"), false);
               }

               note(a.id + ": fpv on " + a.def.get("target"));
               return;
            }

            if (!kind.equals("zu23")) {
               ResourceLocation id = new ResourceLocation(text(a.def, "entity", kind.equals("shahed") ? "fullfud:shahed_136" : "minecraft:armor_stand"));
               EntityType<?> type = (EntityType<?>)ForgeRegistries.ENTITY_TYPES.getValue(id);
               if (type == null || !id.equals(ForgeRegistries.ENTITY_TYPES.getKey(type))) {
                  note(a.id + ": no entity type " + id);
                  return;
               }

               Entity e = type.create(level);
               if (e == null) {
                  note(a.id + ": " + id + " was not created");
                  return;
               }

               e.moveTo(x, g + num(a.def, "up", 0.0), z, yaw, 0.0F);
               if (flag(a.def, "noGravity", false)) {
                  e.setNoGravity(true);
               }

               level.addFreshEntity(e);
               a.entity = e;
               if (kind.equals("shahed")) {
                  e.getClass().getMethod("setTestHover", boolean.class).invoke(e, true);
                  if (a.def.has("color")) {
                     Object c = Enum.valueOf((Class)Class.forName("com.fullfud.fullfud.common.entity.ShahedColor"), text(a.def, "color", "WHITE"));
                     e.getClass().getMethod("setColor", c.getClass()).invoke(e, c);
                  }

                  if (a.def.has("speedScale")) {
                     e.getClass().getMethod("setSpeedScale", double.class).invoke(e, num(a.def, "speedScale", 1.0));
                  }
               }
            } else {
               Zu23Entity zu = (Zu23Entity)((EntityType)LauncherRegistry.ZU23_ENTITY.get()).create(level);
               zu.moveTo(x, g + num(a.def, "up", 0.0), z, yaw, 0.0F);
               zu.place(yaw, ItemStack.EMPTY);
               zu.setAmmo((int)num(a.def, "ammo", 100.0));
               level.addFreshEntity(zu);
               a.entity = zu;
               a.seatDrop = num(a.def, "seatDrop", 0.55);
               a.gunner = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes(("ivf-film-" + a.id).getBytes()), "film-" + a.id));
               a.gunner.stopRiding();
               a.gunner.moveTo(x, g + 1, z, yaw, 0.0F);
               if (!a.gunner.startRiding(zu, true)) {
                  note(a.id + ": the gunner was not seated");
               }

               for (int i = 0; i < (int)num(a.def, "men", 2.0); i++) {
                  ArmorStand stand = seatStand(level, t, x, g, z);
                  Entity manx = soldier(level, a.def, x, g, z, yaw);
                  if (manx == null) {
                     stand.discard();
                     break;
                  }

                  if (flag(a.def, "sit", true) && !manx.startRiding(stand, true)) {
                     note(a.id + ": soldier " + i + " did not sit");
                  }

                  a.seats.add(stand);
                  a.crew.add(manx);
               }

               crewSeats(a, zu);
            }
         }

         a.netId = a.entity.getId();
         note(
            a.id
               + ": "
               + kind
               + " at "
               + String.format(Locale.ROOT, "%.1f %.1f %.1f yaw %.0f", a.entity.getX(), a.entity.getY(), a.entity.getZ(), yaw)
         );
      } catch (RuntimeException | ReflectiveOperationException var22) {
         note(a.id + ": spawn failed " + var22);
      }
   }

   private static ArmorStand helper(ServerLevel level, FilmDirector.Take t, double x, double y, double z) {
      ArmorStand stand = new ArmorStand(level, x, y, z);
      stand.setInvisible(true);
      stand.setSilent(true);
      stand.setInvulnerable(true);
      level.addFreshEntity(stand);
      t.hidden.add(stand.getUUID());
      return stand;
   }

   private static ArmorStand seatStand(ServerLevel level, FilmDirector.Take t, double x, double y, double z) {
      ArmorStand stand = new ArmorStand(level, x, y, z);
      CompoundTag tag = new CompoundTag();
      tag.putBoolean("Marker", true);
      tag.putBoolean("Invisible", true);
      stand.readAdditionalSaveData(tag);
      stand.setNoGravity(true);
      stand.setInvulnerable(true);
      stand.setSilent(true);
      level.addFreshEntity(stand);
      t.hidden.add(stand.getUUID());
      return stand;
   }

   private static Entity soldier(ServerLevel level, JsonObject def, double x, double y, double z, float yaw) {
      ResourceLocation id = new ResourceLocation(text(def, "soldier", "flpv:convoy_bot"));
      EntityType<?> type = (EntityType<?>)ForgeRegistries.ENTITY_TYPES.getValue(id);
      if (type != null && id.equals(ForgeRegistries.ENTITY_TYPES.getKey(type))) {
         Entity e = type.create(level);
         if (e == null) {
            return null;
         } else {
            e.moveTo(x, y, z, yaw, 0.0F);

            try {
               Object side = Enum.valueOf((Class)Class.forName("com.flpv.convoy.ConvoySide"), text(def, "side", "ISIL"));
               e.getClass().getMethod("init", side.getClass(), UUID.class, float.class, boolean.class).invoke(e, side, null, 25.0F, false);
            } catch (Throwable var25) {
               note("soldier not set up: " + var25);
            }

            e.setCustomName(null);
            e.setInvulnerable(true);
            e.setSilent(true);
            if (def.has("variant")) {
               try {
                  Field f = e.getClass().getDeclaredField("VARIANT");
                  f.setAccessible(true);
                  EntityDataAccessor<Integer> key = (EntityDataAccessor<Integer>)f.get(null);
                  e.getEntityData().set(key, (int)num(def, "variant", 0.0));
               } catch (ReflectiveOperationException var24) {
                  note("soldier variant: " + var24);
               }
            }

            if (e instanceof Mob m) {
               m.setNoAi(true);
               m.setPersistenceRequired();
            }

            Method spawning = null;

            try {
               spawning = Class.forName("com.flpv.convoy.ConvoyRuntime").getDeclaredMethod("spawning", boolean.class);
               spawning.setAccessible(true);
               spawning.invoke(null, true);
            } catch (Throwable var23) {
               note("convoy spawning flag: " + var23);
            }

            try {
               level.addFreshEntity(e);
            } finally {
               if (spawning != null) {
                  try {
                     spawning.invoke(null, false);
                  } catch (ReflectiveOperationException var22) {
                  }
               }
            }

            return e;
         }
      } else {
         note("no soldier type " + id);
         return null;
      }
   }

   private static void crewSeats(FilmDirector.Actor a, Zu23Entity zu) {
      Vec3 seat = Zu23Entity.GUNNER;
      float yaw = zu.turretYaw();

      for (int i = 0; i < a.seats.size(); i++) {
         Vec3 p = zu.turretPoint(i == 0 ? seat : new Vec3(-seat.x, seat.y, seat.z), false, 1.0F);
         ArmorStand stand = a.seats.get(i);
         stand.moveTo(p.x, p.y - a.seatDrop, p.z, yaw, 0.0F);
         Entity man = a.crew.get(i);
         if (!flag(a.def, "sit", true)) {
            man.moveTo(p.x, p.y - a.seatDrop, p.z, yaw, 0.0F);
         } else if (man.getVehicle() != stand && !stand.isRemoved()) {
            boolean sat = man.startRiding(stand, true);
            if (!a.reseated) {
               note(a.id + ": soldier " + i + " was off his seat, seated again " + sat + (man.getVehicle() == null ? "" : " (riding " + man.getVehicle() + ")"));
            }

            a.reseated = true;
         }

         man.setYRot(yaw);
         if (man instanceof LivingEntity l) {
            l.setYBodyRot(yaw);
            l.setYHeadRot(a.gunner == null ? yaw : a.gunner.getYRot());
         }

         man.setXRot(a.gunner == null ? 0.0F : Mth.clamp(a.gunner.getXRot(), -50.0F, 30.0F));
         if (i == 0 && man instanceof LivingEntity l && !l.getMainHandItem().isEmpty()) {
            l.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
         }
      }
   }

   private static Vec3 leadPoint(Vec3 muzzle, Entity target, double lead, double speed) {
      Vec3 c = target.getBoundingBox().getCenter();
      Vec3 v = target.getDeltaMovement().scale(20.0);
      Vec3 p = c;

      for (int i = 0; i < 3; i++) {
         p = c.add(v.scale(p.distanceTo(muzzle) / speed * lead));
      }

      return p;
   }

   private static void setField(Object o, String name, Object value) {
      Class<?> c = o.getClass();

      while (c != null) {
         try {
            Field f = c.getDeclaredField(name);
            f.setAccessible(true);
            f.set(o, value);
            return;
         } catch (NoSuchFieldException var5) {
            c = c.getSuperclass();
         } catch (ReflectiveOperationException var6) {
            note("field " + name + ": " + var6);
            return;
         }
      }

      note("no field " + name + " in " + o.getClass().getName());
   }

   private static void fly(ServerLevel level, FilmDirector.Actor a, JsonObject d) throws ReflectiveOperationException {
      Entity e = a.entity;
      double cruise = flag(d, "absolute", false) ? num(d, "height", 80.0) : ground(level, ox, oz) + num(d, "height", 60.0);
      ArrayList<Vec3> points = new ArrayList<>();

      for (JsonElement w : d.getAsJsonArray("fly")) {
         JsonArray p = w.getAsJsonArray();
         double r = p.get(0).getAsDouble();
         double f = p.get(1).getAsDouble();
         points.add(new Vec3(ox + right.x() * r + forward.x() * f, cruise, oz + right.z() * r + forward.z() * f));
      }

      Vec3 target = points.remove(points.size() - 1);
      Vec3 first = points.isEmpty() ? target : points.get(0);
      e.getClass().getMethod("setTestHover", boolean.class).invoke(e, false);
      setField(e, "remoteInitialized", false);
      setField(e, "armed", false);
      double y = e.getY();
      Method start = e.getClass().getMethod("startMission", List.class, Vec3.class, double.class);
      if (!(Boolean)start.invoke(e, points, target, cruise)) {
         note(a.id + ": the mission was refused");
      } else {
         Vec3 dir = new Vec3(first.x - e.getX(), 0.0, first.z - e.getZ()).normalize();
         float yaw = (float)Math.toDegrees(Math.atan2(-dir.x, dir.z));
         e.setPos(e.getX(), y, e.getZ());
         e.setYRot(yaw);
         e.setXRot(0.0F);
         e.yRotO = yaw;
         setField(e, "bodyYaw", (double)yaw);
         setField(e, "bodyPitch", 0.0);
         setField(e, "bodyPitchO", 0.0);
         setField(e, "boosterTicks", 0);
         setField(e, "launchTicks", 0);
         e.getClass().getMethod("setLaunchVelocity", Vec3.class).invoke(e, dir.scale(num(d, "speed", 31.0)));
         note(a.id + ": flies " + (points.size() + 1) + " points at y " + Math.round(cruise));
      }
   }

   private static double yawOf(FilmDirector.Actor a) {
      if (a.entity instanceof Bmp2Entity b) {
         ivf.physics.math.Vec3 f = b.hullPose().rotation().rotate(ivf.physics.math.Vec3.Z);
         return Math.toDegrees(Math.atan2(-f.x(), f.z()));
      } else {
         return a.entity.getYRot();
      }
   }

   private static void cue(MinecraftServer s, FilmDirector.Take t, FilmDirector.Cue c) {
      JsonObject d = c.def;
      ServerLevel level = s.overworld();
      FilmDirector.Actor a = t.actors.get(text(d, "actor", ""));
      if (d.has("command")) {
         command(s, d.get("command").getAsString());
      }

      if (d.has("time")) {
         level.setDayTime((long)num(d, "time", 6000.0));
      }

      if (d.has("explode")) {
         ivf.physics.math.Vec3 p = point(level, d.get("explode"), flag(d, "absolute", false));
         level.explode(
            null,
            p.x(),
            p.y(),
            p.z(),
            (float)num(d, "power", 4.0),
            flag(d, "fire", false),
            flag(d, "breaks", false) ? ExplosionInteraction.TNT : ExplosionInteraction.NONE
         );
      }

      if (d.has("smoke")) {
         ivf.physics.math.Vec3 p = point(level, d.get("smoke"), flag(d, "absolute", false));
         double sp = num(d, "spread", 1.5);
         particles(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, p.x(), p.y(), p.z(), (int)num(d, "count", 40.0), sp, 0.5, sp, 0.015);
         particles(level, ParticleTypes.LARGE_SMOKE, p.x(), p.y(), p.z(), (int)num(d, "count", 40.0) / 2, sp, 0.4, sp, 0.03);
      }

      if (d.has("trench")) {
         JsonArray pts = d.getAsJsonArray("trench");
         int depth = (int)num(d, "depth", 1.0);
         double half = num(d, "width", 1.2) / 2.0;
         BlockState air = Blocks.AIR.defaultBlockState();
         BlockState dirt = Blocks.COARSE_DIRT.defaultBlockState();

         for (int i = 0; i + 1 < pts.size(); i++) {
            JsonArray p0 = pts.get(i).getAsJsonArray();
            JsonArray p1 = pts.get(i + 1).getAsJsonArray();
            double r0 = p0.get(0).getAsDouble();
            double f0 = p0.get(1).getAsDouble();
            double r1 = p1.get(0).getAsDouble();
            double f1 = p1.get(1).getAsDouble();
            double len = Math.hypot(r1 - r0, f1 - f0);

            for (double k = 0.0; k <= len; k += 0.4) {
               for (double w = -half - 1.2; w <= half; w += 0.4) {
                  double r = r0 + (r1 - r0) * k / len;
                  double f = f0 + (f1 - f0) * k / len + w;
                  double x = ox + right.x() * r + forward.x() * f;
                  double z = oz + right.z() * r + forward.z() * f;
                  long col = (long)Mth.floor(x) << 32 ^ Mth.floor(z) & 4294967295L;
                  int g = dugGround.computeIfAbsent(col, q -> ground(level, x, z));
                  BlockPos pos = BlockPos.containing(x, g, z);
                  if (w < -half) {
                     if (w < -half - 0.6 && flag(d, "parapet", false)) {
                        level.setBlock(pos, dirt, 2);
                     }
                  } else {
                     for (int y = 0; y <= depth; y++) {
                        level.setBlock(pos.below(y), air, 2);
                     }
                  }
               }
            }
         }
      }

      if (d.has("mortar")) {
         ivf.physics.math.Vec3 p = point(level, d.get("mortar"), flag(d, "absolute", false));
         level.explode(null, p.x(), p.y(), p.z(), (float)num(d, "power", 2.2), false, ExplosionInteraction.NONE);
         BlockParticleOption snow = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState());
         BlockParticleOption earth = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COARSE_DIRT.defaultBlockState());

         for (int k = 0; k < 4; k++) {
            particles(level, snow, p.x(), p.y() + 0.5 + k * 1.2, p.z(), 40, 0.7 + k * 0.3, 0.6, 0.7 + k * 0.3, 0.25);
            particles(level, earth, p.x(), p.y() + 0.5 + k * 1.0, p.z(), 25, 0.5 + k * 0.3, 0.5, 0.5 + k * 0.3, 0.2);
         }

         particles(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, p.x(), p.y() + 1.0, p.z(), 8, 1.2, 0.6, 1.2, 0.012);
         particles(level, ParticleTypes.POOF, p.x(), p.y() + 0.5, p.z(), 20, 1.0, 0.4, 1.0, 0.08);
      }

      if (d.has("incendiary")) {
         ivf.physics.math.Vec3 p = point(level, d.get("incendiary"), flag(d, "absolute", false));
         double y = p.y() + num(d, "height", 22.0);
         Random rnd = new Random(Double.doubleToLongBits(c.at));
         particles(level, ParticleTypes.FLASH, p.x(), y, p.z(), 3, 1.0, 1.0, 1.0, 0.0);
         particles(level, ParticleTypes.FIREWORK, p.x(), y, p.z(), 120, 2.0, 2.0, 2.0, 0.6);

         for (int i = 0; i < (int)num(d, "count", 16.0); i++) {
            double ang = rnd.nextDouble() * Math.PI * 2.0;
            double out = 2.0 + rnd.nextDouble() * 7.0;
            t.comets.add(new double[]{p.x(), y, p.z(), Math.cos(ang) * out, -2.0 - rnd.nextDouble() * 4.0, Math.sin(ang) * out, 50 + rnd.nextInt(30)});
         }
      }

      if (a != null && a.entity != null) {
         if (d.has("drive")) {
            a.path = null;
            a.driving = true;
            a.gas = (float)num(d, "drive", 1.0);
            a.turn = (float)num(d, "turn", 0.0);
            a.brake = false;
         }

         if (d.has("turn") && !d.has("drive")) {
            a.turn = (float)num(d, "turn", 0.0);
         }

         if (flag(d, "stop", false)) {
            a.path = null;
            a.driving = true;
            a.gas = 0.0F;
            a.turn = 0.0F;
            a.brake = true;
         }

         if (d.has("reverse")) {
            boolean back = flag(d, "reverse", false);
            if (a.entity instanceof Bmp2Entity b) {
               b.driveBotReverse(back);
            } else if (a.entity instanceof HumveeEntity h) {
               h.driveBotReverse(back);
            }
         }

         if (d.has("hatch") && a.entity instanceof Bmp2Entity hb) {
            if (a.gunner == null) {
               a.gunner = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes(("ivf-film-" + a.id).getBytes()), "film-" + a.id));
            }

            int hi = (int)num(d, "hatch", 0.0);
            boolean want = flag(d, "open", !hb.crew().open(hi));
            if (hb.crew().open(hi) != want && !hb.toggleHatch(a.gunner, hi)) {
               note(a.id + ": hatch " + hi + " not toggled");
            }
         }

         if (flag(d, "probe", false) && a.entity instanceof Bmp2Entity pb) {
            StringBuilder sb = new StringBuilder(a.id + ": hatches");

            for (int i = 0; i < pb.spec().hatches().size(); i++) {
               sb.append(pb.crew().open(i) ? " O" : " -");
            }

            for (Entity p : pb.getPassengers()) {
               int st = pb.seat(p);
               if (flag(d, "glow", false)) {
                  p.setGlowingTag(true);
               }

               sb.append(
                  String.format(
                     Locale.ROOT,
                     "; %s seat %d dy %.2f lift %.2f",
                     p.getType().toShortString(),
                     st,
                     p.getY() - pb.getY(),
                     st < 0 ? 0.0 : pb.crew().lift(st, 1.0)
                  )
               );
            }

            note(sb.toString());
         }

         if (flag(d, "dismount", false) && a.entity != null && a.entity.getVehicle() != null) {
            Entity car = a.entity.getVehicle();
            double h = Math.toRadians(car.getYRot());
            double back = num(d, "back", 3.4);
            double side = num(d, "side", 0.0);
            double rx = car.getX() + Math.sin(h) * back - Math.cos(h) * side;
            double rz = car.getZ() - Math.cos(h) * back - Math.sin(h) * side;
            a.entity.stopRiding();
            a.entity.moveTo(rx, ground(level, rx, rz), rz, car.getYRot() + 180.0F, 0.0F);
            a.paceNow = num(d, "pace", 2.5);
            if (a.entity instanceof LivingEntity l) {
               l.setYBodyRot(car.getYRot() + 180.0F);
               l.setYHeadRot(car.getYRot() + 180.0F);
            }
         }

         if (flag(d, "kill", false) && a.entity instanceof LivingEntity man && man.isAlive()) {
            ivf.physics.math.Vec3 by = d.has("from") ? point(level, d.get("from"), flag(d, "absolute", false)) : null;
            double r = Math.toRadians(man.yBodyRot);
            a.killedBy = by != null
               ? new double[]{by.x(), by.y(), by.z(), t.serverTick}
               : new double[]{man.getX() - Math.sin(r) * 3.0, man.getY(), man.getZ() + Math.cos(r) * 3.0, t.serverTick};
            a.path = null;
            a.shootLeft = 0;
            man.setInvulnerable(false);
            man.invulnerableTime = 0;
            man.hurt(level.damageSources().generic(), 1000.0F);
            if (man.isAlive()) {
               man.kill();
            }

            note(String.format(Locale.ROOT, "%s killed by the scene at %.2f s", a.id, t.serverTick / 20.0 - t.preroll));
         }

         if (d.has("path")) {
            a.path = new ArrayList<>();
            a.pathAt = 0;
            a.pathGas = num(d, "speed", 1.0);

            for (JsonElement e : d.getAsJsonArray("path")) {
               JsonArray wx = e.getAsJsonArray();
               double r = wx.get(0).getAsDouble();
               double f = wx.get(1).getAsDouble();
               a.path.add(new double[]{ox + right.x() * r + forward.x() * f, oz + right.z() * r + forward.z() * f});
            }
         }

         if (d.has("aim")) {
            a.aim = null;
            a.aimActor = null;
            if (d.get("aim").isJsonArray()) {
               a.aim = point(level, d.get("aim"), flag(d, "absolute", false));
            } else if (d.get("aim").isJsonPrimitive()) {
               a.aimActor = d.get("aim").getAsString();
            }
         }

         if (d.has("fire")) {
            a.fireAt = d.has("at3") ? point(level, d.get("at3"), flag(d, "absolute", false)) : null;
            a.ammo = Bmp2Weapons.Ammo.valueOf(d.get("fire").getAsString());
            a.fireLeft = (int)num(d, "count", 1.0);
            a.fireEvery = Math.max(1, (int)Math.round(num(d, "every", 0.15) * 20.0));
            a.fireWait = 0;
         }

         if (d.has("gun")) {
            a.gunActor = d.get("gun").getAsString();
            a.gunTicks = (int)Math.round(num(d, "for", 1.5) * 20.0);
            a.heliWeapon = Ah1zTss.Weapon.valueOf(text(d, "weapon", "M197")).ordinal();
         }

         if (d.has("lead")) {
            a.lead = num(d, "lead", 1.0);
         }

         if (d.has("aimUp")) {
            a.aimUp = num(d, "aimUp", 0.0);
         }

         if (d.has("slew")) {
            a.slew = num(d, "slew", 0.0);
         }

         if (d.has("aimNoise")) {
            a.aimNoise = num(d, "aimNoise", 0.0);
         }

         if (d.has("leadWobble")) {
            a.leadWobble = num(d, "leadWobble", 0.0);
         }

         if (d.has("trigger")) {
            a.trigger = flag(d, "trigger", false);
         }

         if (flag(d, "cookOff", false)) {
            DamageSource source = level.damageSources().explosion(null, null);
            if (a.entity instanceof Bmp2Entity b) {
               b.startCookOff(source);
            } else if (a.entity instanceof HumveeEntity h) {
               h.startCookOff(source);
            }

            if (d.has("fuse")) {
               fuse(a, num(d, "fuse", 0.2));
            }
         }

         if (flag(d, "reload", false) && a.entity instanceof Zu23Entity zu) {
            zu.setAmmo(100);
         }

         if (d.has("bomb") && a.entity instanceof TowedGunEntity mortar) {
            ivf.physics.math.Vec3 p = point(level, d.get("bomb"), flag(d, "absolute", false));
            if (a.gunner == null) {
               a.gunner = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes(("ivf-film-" + a.id).getBytes()), "film-" + a.id));
            }

            if (MountedWeapons.fireMortar(
                  mortar,
                  a.gunner,
                  flag(d, "heavy", false),
                  40.0,
                  new ivf.physics.math.Vec3(p.x(), p.y() + num(d, "height", 30.0), p.z()),
                  new ivf.physics.math.Vec3(0.0, -1.0, 0.0),
                  0.0
               )
               < 0L) {
               note(a.id + ": the bomb was not dropped");
            }
         }

         if (d.has("fake")) {
            a.fakePoint = point(level, d.get("fake"), flag(d, "absolute", false));
            a.fakeLeft = (int)num(d, "count", 3.0);
            a.fakeEvery = Math.max(1, (int)Math.round(num(d, "every", 0.3) * 20.0));
            a.fakeWait = 0;
            a.fakeSpread = num(d, "spread", 1.2);
            a.fakePower = num(d, "power", 1.4);
         }

         if (d.has("shoot")) {
            a.shootActor = null;
            a.shootPoint = null;
            if (d.get("shoot").isJsonArray()) {
               a.shootPoint = point(level, d.get("shoot"), flag(d, "absolute", false));
            } else {
               a.shootActor = d.get("shoot").getAsString();
            }

            a.shootLeft = (int)num(d, "count", 8.0);
            a.shootEvery = Math.max(1, (int)Math.round(num(d, "every", 0.12) * 20.0));
            a.shootWait = 0;
            a.spread = num(d, "spread", 1.5);
         }

         if (d.has("hold")) {
            a.hold = text(d, "hold", "none");
            Su25Entity j = jet(a);
            if (j != null) {
               j.weapons().hold(a.hold.equals("gun"), a.hold.equals("rockets"));
            }
         }

         if (flag(d, "bombs", false) && a.entity instanceof Su25Entity j) {
            note(a.id + ": released " + j.weapons().release());
         }

         if (d.has("lay")) {
            a.lay = point(level, d.get("lay"), flag(d, "absolute", false));
         }

         if (d.has("lie")) {
            a.lieAt = Math.max(1, (int)Math.round(num(d, "lie", 0.3) * 20.0));
         }

         if (d.has("pose")) {
            String pose = text(d, "pose", "stand");
            a.entity
               .setPose(
                  pose.equals("crouch")
                     ? net.minecraft.world.entity.Pose.CROUCHING
                     : (pose.equals("prone") ? net.minecraft.world.entity.Pose.SWIMMING : net.minecraft.world.entity.Pose.STANDING)
               );
         }

         if (d.has("fly")) {
            try {
               fly(level, a, d);
            } catch (RuntimeException | ReflectiveOperationException var43) {
               note(a.id + ": no flight " + var43);
            }
         }

         if (d.has("down") && !a.entity.isRemoved()) {
            try {
               Vec3 at = a.entity.position();
               boolean blast = text(d, "down", "wing").equals("blast");
               if (blast) {
                  a.entity.getClass().getMethod("interceptedAt", Vec3.class, boolean.class).invoke(a.entity, at, true);
               } else {
                  a.entity.getClass().getMethod("shootDownByManpad", Vec3.class).invoke(a.entity, at);
               }

               note(a.id + ": brought down (" + (blast ? "blast" : "wing") + ")");
            } catch (RuntimeException | ReflectiveOperationException var42) {
               note(a.id + ": not brought down " + var42);
            }
         }

         if (flag(d, "remove", false)) {
            a.entity.discard();
            a.entity = null;
         }
      } else {
         if (d.has("actor")) {
            note("cue at " + c.at + ": no actor " + text(d, "actor", ""));
         }
      }
   }

   private static void act(FilmDirector.Take t, FilmDirector.Actor a) {
      if (a.entity == null && a.track != null && !a.struck) {
         fpvLaunch(t, a);
      }

      if (a.entity != null) {
         if (a.entity instanceof Su25Entity) {
            Su25Entity j;
            try {
               j = jet(a);
            } catch (RuntimeException var19) {
               return;
            }

            if (j != null) {
               airHold(t, a, j.assembly().owner().physics());
               j.weapons().hold(a.hold.equals("gun"), a.hold.equals("rockets"));
               if (a.gunner != null && j.getPassengers().isEmpty()) {
                  a.gunner.stopRiding();
                  j.mount(a.gunner);
               }
            }
         } else {
            if (a.lay != null && t.serverTick % 5 == 0 && a.entity instanceof Bmp2Entity lb) {
               for (Entity p : lb.getPassengers()) {
                  if (lb.seat(p) == lb.gunnerSeat() && p instanceof LivingEntity bot && !(p instanceof Player)) {
                     lb.botFire(bot, a.lay.x(), a.lay.y(), a.lay.z(), 0, false);
                  }
               }
            }

            if (a.entity.isRemoved()) {
               if (!a.goneNoted) {
                  a.goneNoted = true;
                  a.gonePos = a.entity.position();
                  if (a.track != null && !a.struck) {
                     for (Entity o : a.entity.level().getEntities(a.entity, a.entity.getBoundingBox().inflate(4.0))) {
                        note(a.id + ": by it " + o + " spectator " + o.isSpectator() + " pickable " + o.isPickable());
                     }
                  }

                  if (flag(scene, "drawnBloom", false)) {
                     bloomQueue.add(a.entity.getBoundingBox().getCenter());
                  }

                  note(String.format(Locale.ROOT, "%s gone at %.2f s: %s", a.id, t.serverTick / 20.0 - t.preroll, a.entity.getRemovalReason()));
               }
            } else {
               if (flag(scene, "trace", false) && t.serverTick % 10 == 0 && !(a.entity instanceof Zu23Entity)) {
                  note(
                     String.format(
                        Locale.ROOT,
                        "trace %.1f s: %s at %.0f %.0f %.0f moving %.1f b/s",
                        t.serverTick / 20.0 - t.preroll,
                        a.id,
                        a.entity.getX(),
                        a.entity.getY(),
                        a.entity.getZ(),
                        a.entity.getDeltaMovement().length() * 20.0
                     )
                  );
               }

               if (text(a.def, "kind", "").equals("soldier")) {
                  soldierAct(t, a);
               } else if (a.entity instanceof Ah1zEntity h) {
                  heliAct(t, a, h);
               } else if (a.track != null) {
                  fpvAct(t, a);
               } else {
                  if (a.path != null) {
                     double[] w = a.path.get(a.pathAt);
                     double dx = w[0] - a.entity.getX();
                     double dz = w[1] - a.entity.getZ();
                     if (dx * dx + dz * dz < 49.0 && ++a.pathAt >= a.path.size()) {
                        a.path = null;
                        a.gas = 0.0F;
                        a.turn = 0.0F;
                        a.brake = true;
                     } else {
                        w = a.path.get(a.pathAt);
                        dx = w[0] - a.entity.getX();
                        dz = w[1] - a.entity.getZ();
                        double error = Mth.wrapDegrees(Math.toDegrees(Math.atan2(-dx, dz)) - yawOf(a));
                        a.turn = (float)Mth.clamp(error / 30.0, -1.0, 1.0);
                        a.gas = (float)(a.pathGas * (Math.abs(error) > 45.0 ? 0.5 : 1.0));
                        a.brake = false;
                        a.driving = true;
                     }
                  }

                  if (a.entity instanceof Bmp2Entity b) {
                     if (a.driving) {
                        b.driveBot(a.gas, a.turn, a.brake);
                     }

                     if (a.fakeLeft > 0 && --a.fakeWait <= 0) {
                        a.fakeLeft--;
                        a.fakeWait = a.fakeEvery;
                        fakeShot(t, b, a);
                     }

                     if (a.gunner == null && a.fireLeft > 0 && flag(scene, "trace", false)) {
                        note(a.id + ": no gunner");
                        a.fireLeft = 0;
                     }

                     if (a.gunner != null) {
                        ivf.physics.math.Vec3 target = a.aim;
                        FilmDirector.Actor other = a.aimActor == null ? null : t.actors.get(a.aimActor);
                        if (other != null && other.entity != null) {
                           Vec3 c = other.entity.getBoundingBox().getCenter();
                           target = new ivf.physics.math.Vec3(c.x, c.y, c.z);
                        }

                        if (target != null && flag(scene, "manualLay", false)) {
                           BodyState hull = b.hullPose();
                           ivf.physics.math.Vec3 from = hull.worldPoint(b.spec().turret().pivot());
                           ivf.physics.math.Vec3 local = hull.rotation().conjugate().rotate(target.subtract(from)).normalized();
                           float yaw = (float)(num(scene, "laySign", 1.0) * Math.toDegrees(Math.atan2(local.x(), local.z())));
                           float elevation = (float)Math.toDegrees(Math.asin(Mth.clamp(local.y(), -1.0, 1.0))) + (float)num(scene, "layUp", 0.0);
                           b.control(
                              a.gunner,
                              new TrackedNetwork.Controls(
                                 b.getId(),
                                 a.sequence++,
                                 0.0F,
                                 0.0F,
                                 false,
                                 false,
                                 false,
                                 yaw,
                                 elevation,
                                 false,
                                 a.ammo == null ? -1 : a.ammo.ordinal(),
                                 false,
                                 null
                              )
                           );
                        } else if (target != null) {
                           b.control(
                              a.gunner,
                              new TrackedNetwork.Controls(
                                 b.getId(),
                                 a.sequence++,
                                 0.0F,
                                 0.0F,
                                 false,
                                 false,
                                 false,
                                 0.0F,
                                 0.0F,
                                 false,
                                 a.ammo == null ? -1 : a.ammo.ordinal(),
                                 false,
                                 target
                              )
                           );
                        }

                        if (a.fireAt == null && a.fireLeft > 0 && a.fireWait <= 1 && target != null && a.holdFire < 60) {
                           double err = boreError(b, a.ammo, target);
                           if (err > num(scene, "aimTolerance", 1.5)) {
                              if (a.holdFire++ % 10 == 0 && flag(scene, "trace", false)) {
                                 note(String.format(Locale.ROOT, "%s holds fire: bore off by %.1f", a.id, err));
                              }

                              a.fireWait = 1;
                           } else {
                              a.holdFire = 0;
                           }
                        }

                        if (a.fireLeft > 0 && --a.fireWait <= 0) {
                           a.holdFire = 0;
                           if (a.fireAt != null) {
                              filmAim(
                                 new ivf.physics.math.Vec3(
                                    a.fireAt.x() + tracerRandom.nextGaussian() * 1.2,
                                    a.fireAt.y() + tracerRandom.nextGaussian() * 0.4,
                                    a.fireAt.z() + tracerRandom.nextGaussian() * 1.2
                                 )
                              );
                           }

                           boolean fired;
                           try {
                              fired = MountedWeapons.fireTracked(b, a.gunner, a.ammo);
                           } finally {
                              if (a.fireAt != null) {
                                 filmAim(null);
                              }
                           }

                           if (!fired) {
                              note(a.id + ": the gun did not fire");
                           } else {
                              a.shotTimes.add((t.serverTick - 1) / 20.0 - t.preroll);
                              if (a.fireAt == null) {
                                 trackedTracer(t, b, a.ammo);
                              }
                           }

                           a.fireLeft--;
                           a.fireWait = a.fireEvery;
                        }
                     }
                  } else if (a.entity instanceof HumveeEntity h) {
                     if (a.driving) {
                        h.driveBot(a.gas, -a.turn, a.brake ? 1.0 : 0.0, false);
                     }

                     if (a.gunBot != null) {
                        ivf.physics.math.Vec3 targetx = a.aim;
                        FilmDirector.Actor otherx = a.aimActor == null ? null : t.actors.get(a.aimActor);
                        if (otherx != null && otherx.entity != null) {
                           Vec3 c = otherx.entity.getBoundingBox().getCenter();
                           targetx = new ivf.physics.math.Vec3(c.x, c.y, c.z);
                        }

                        int left = h.weaponSystem().snapshot().ammo();
                        if (a.gunAmmo > left && a.fireLeft > 0) {
                           a.fireLeft = a.fireLeft - (a.gunAmmo - left);
                           a.shotTimes.add((t.serverTick - 1) / 20.0 - t.preroll);
                        }

                        a.gunAmmo = left;
                        if (targetx != null && !h.botFire(a.gunBot, targetx.x(), targetx.y(), targetx.z(), a.fireLeft > 0) && t.serverTick % 20 == 0) {
                           note(a.id + ": the gunner cannot fire");
                        }
                     }
                  } else if (a.entity instanceof Zu23Entity zu && a.gunner != null) {
                     Vec3 muzzle = zu.position().add(0.0, 1.2, 0.0);
                     Vec3 targetxx = null;
                     FilmDirector.Actor otherxx = a.aimActor == null ? null : t.actors.get(a.aimActor);
                     double time = t.serverTick / 20.0;
                     double lead = a.lead + a.leadWobble * (0.7 * Math.sin(0.9 * time + 0.4) + 0.3 * Math.sin(2.3 * time + 1.9));
                     if (otherxx != null && otherxx.entity != null && !otherxx.entity.isRemoved()) {
                        targetxx = leadPoint(muzzle, otherxx.entity, lead, 980.0).add(0.0, a.aimUp, 0.0);
                     } else if (a.aim != null) {
                        targetxx = new Vec3(a.aim.x(), a.aim.y(), a.aim.z());
                     }

                     if (targetxx != null) {
                        Vec3 d = targetxx.subtract(muzzle);
                        double yaw = Math.toDegrees(Math.atan2(-d.x, d.z))
                           + a.aimNoise * (0.6 * Math.sin(1.7 * time + 0.3) + 0.3 * Math.sin(4.1 * time + 2.2) + 0.1 * Math.sin(9.3 * time));
                        double pitch = -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)))
                           + a.aimNoise * 0.7 * (0.6 * Math.sin(1.3 * time + 1.1) + 0.3 * Math.sin(3.7 * time + 0.5) + 0.1 * Math.sin(8.1 * time + 2.0));
                        if (a.slew > 0.0) {
                           yaw = a.gunner.getYRot() + Mth.clamp(Mth.wrapDegrees(yaw - a.gunner.getYRot()), -a.slew, a.slew);
                           pitch = a.gunner.getXRot() + Mth.clamp(pitch - a.gunner.getXRot(), -a.slew, a.slew);
                        }

                        a.gunner.setYRot((float)yaw);
                        a.gunner.setXRot((float)Mth.clamp(pitch, -85.0, 5.0));
                     }

                     zu.setTrigger(a.trigger);
                     crewSeats(a, zu);
                     if (flag(scene, "trace", false) && t.serverTick % 10 == 0) {
                        note(
                           String.format(
                              Locale.ROOT,
                              "trace %.1f s: zu yaw %.0f pitch %.0f ammo %d, view %.0f/%.0f, target %s, crew %s",
                              t.serverTick / 20.0 - t.preroll,
                              zu.turretYaw(),
                              zu.pitch(),
                              zu.ammo(),
                              a.gunner.getYRot(),
                              a.gunner.getXRot(),
                              targetxx == null ? "-" : String.format(Locale.ROOT, "%.0f %.0f %.0f", targetxx.x, targetxx.y, targetxx.z),
                              a.crew.isEmpty()
                                 ? "-"
                                 : String.format(
                                    Locale.ROOT,
                                    "%.1f %.1f %.1f riding %s, seat removed %s",
                                    a.crew.get(0).getX(),
                                    a.crew.get(0).getY(),
                                    a.crew.get(0).getZ(),
                                    a.crew.get(0).isPassenger(),
                                    a.seats.get(0).isRemoved()
                                 )
                           )
                        );
                     }
                  }
               }
            }
         }
      }
   }

   private static void fling(Minecraft mc, FilmDirector.Take t) {
      if (mc.level != null) {
         for (FilmDirector.Actor a : t.actors.values()) {
            if (a.netId >= 0 && text(a.def, "kind", "").equals("soldier") && mc.level.getEntity(a.netId) instanceof LivingEntity e && e.isDeadOrDying()) {
               int n = flung.merge(a.netId, 1, Integer::sum);
               if (n == 2) {
                  if (!ragdollTried) {
                     ragdollTried = true;

                     try {
                        ragdollPush = Class.forName("com.raiiiden.ragdollified.client.ClientRagdollManager")
                           .getMethod("enqueueImpulse", int.class, int.class, float.class, float.class, float.class);
                     } catch (ReflectiveOperationException var15) {
                        note("no Ragdollified push: " + var15);
                     }
                  }

                  if (ragdollPush != null) {
                     Random random = new Random(a.netId * 31L);
                     double[] by = a.killedBy;
                     double turn = by == null
                        ? random.nextDouble() * Math.PI * 2.0
                        : Math.atan2(e.getZ() - by[2], e.getX() - by[0]) + random.nextGaussian() * 0.3;
                     double out = num(a.def, "fling", num(scene, "fling", 110.0)) * (0.7 + 0.6 * random.nextDouble());
                     double up = num(a.def, "flingUp", num(scene, "flingUp", 85.0)) * (0.7 + 0.6 * random.nextDouble());

                     try {
                        ragdollPush.invoke(null, a.netId, 0, (float)(Math.cos(turn) * out), (float)up, (float)(Math.sin(turn) * out));
                        note(a.id + ": ragdoll flung");
                     } catch (ReflectiveOperationException var16) {
                        note("ragdoll push: " + var16);
                     }
                  }
               }
            }
         }
      }
   }

   private static void soldierAct(FilmDirector.Take t, FilmDirector.Actor a) {
      Entity e = a.entity;
      ServerLevel level = (ServerLevel)e.level();
      if (e instanceof LivingEntity dead && !dead.isAlive()) {
         if (dead.deathTime >= 16) {
            dead.discard();
         }
      } else if (!e.isPassenger()) {
         if (a.povHits >= (int)num(a.def, "hits", 2.0) && a.killedBy == null && e instanceof LivingEntity man) {
            ServerPlayer p = player(level.getServer());
            a.killedBy = new double[]{p.getX(), p.getY(), p.getZ(), 0.0};
            man.setInvulnerable(false);
            man.invulnerableTime = 0;
            man.hurt(level.damageSources().generic(), 1000.0F);
            if (man.isAlive()) {
               man.kill();
            }

            note(String.format(Locale.ROOT, "%s shot at %.2f s", a.id, t.serverTick / 20.0 - t.preroll));
         } else {
            if (flag(a.def, "mortal", false) && e instanceof LivingEntity man) {
               for (double[] b : bursts) {
                  if (!(t.serverTick - b[3] > 3.0) && !(e.distanceToSqr(b[0], b[1], b[2]) > Math.pow(num(scene, "lethal", 2.6), 2.0))) {
                     a.killedBy = b;
                     man.invulnerableTime = 0;
                     man.hurt(level.damageSources().explosion(null, null), 1000.0F);
                     if (man.isAlive()) {
                        man.kill();
                     }

                     note(String.format(Locale.ROOT, "%s killed at %.2f s", a.id, t.serverTick / 20.0 - t.preroll));
                     return;
                  }
               }
            }

            Vec3 target = null;
            FilmDirector.Actor other = a.shootActor == null ? null : t.actors.get(a.shootActor);
            if (other != null && other.entity != null && !other.entity.isRemoved()) {
               target = other.entity.getBoundingBox().getCenter();
            } else if (a.shootPoint != null) {
               target = new Vec3(a.shootPoint.x(), a.shootPoint.y(), a.shootPoint.z());
            }

            float yaw = e.getYRot();
            float pitch = e.getXRot();
            double want = 0.0;
            double rnd = Math.floorMod(a.id.hashCode(), 97) * 0.37;
            if (a.path != null) {
               double[] w = a.path.get(a.pathAt);
               double dx = w[0] - e.getX();
               double dz = w[1] - e.getZ();
               double dist = Math.sqrt(dx * dx + dz * dz);
               if (dist < 1.4 && ++a.pathAt >= a.path.size()) {
                  a.path = null;
               } else {
                  w = a.path.get(a.pathAt);
                  dx = w[0] - e.getX();
                  dz = w[1] - e.getZ();
                  float course = (float)(
                     Math.toDegrees(Math.atan2(-dx, dz)) + 10.0 * Math.sin(t.serverTick * 0.09 + rnd) + 5.0 * Math.sin(t.serverTick * 0.21 + rnd * 2.0)
                  );
                  yaw += Mth.clamp(Mth.wrapDegrees(course - yaw) * 0.28F, -16.0F, 16.0F);
                  pitch = 0.0F;
                  want = a.pathGas * (1.0 + 0.06 * Math.sin(t.serverTick * 0.13 + rnd));
               }
            }

            a.paceNow = a.paceNow + Mth.clamp(want - a.paceNow, -0.55, 0.4);
            if (a.paceNow > 0.05) {
               double h = Math.toRadians(yaw);
               double nx = e.getX() - Math.sin(h) * a.paceNow / 20.0;
               double nz = e.getZ() + Math.cos(h) * a.paceNow / 20.0;
               double ny = Math.max(e.getY() - 0.5, Math.min(e.getY() + 0.6, (double)ground(level, nx, nz)));
               e.setDeltaMovement(nx - e.getX(), ny - e.getY(), nz - e.getZ());
               e.setPos(nx, ny, nz);
            } else {
               a.paceNow = 0.0;
               e.setDeltaMovement(Vec3.ZERO);
            }

            if (a.lieAt > 0 && --a.lieAt == 0) {
               a.path = null;
               e.setPose(net.minecraft.world.entity.Pose.SWIMMING);
            }

            if (a.path == null && target != null) {
               Vec3 d = target.subtract(e.getEyePosition());
               yaw = (float)Math.toDegrees(Math.atan2(-d.x, d.z));
               pitch = (float)(-Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))));
            }

            e.setYRot(yaw);
            e.setXRot(pitch);
            if (e instanceof LivingEntity l) {
               l.setYBodyRot(yaw);
               l.setYHeadRot(yaw);
            }

            e.setSprinting(a.path != null && a.pathGas > 4.5);
            boolean aiming = a.path == null && target != null && a.shootLeft > 0;
            if (e instanceof Mob m && m.isAggressive() != aiming) {
               m.setAggressive(aiming);
               taczAim(m, aiming);
            }

            if (target != null && a.shootLeft > 0 && --a.shootWait <= 0) {
               a.shootLeft--;
               a.shootWait = a.shootEvery;
               a.shotTimes.add((t.serverTick - 1) / 20.0 - t.preroll);
               if (flag(scene, "taczShots", false) && e instanceof LivingEntity shooter) {
                  taczShoot(shooter, pitch, yaw, a.spread);
               }

               Vec3 look = Vec3.directionFromRotation(pitch, yaw);
               Vec3 from = e.getEyePosition().add(look.scale(0.7)).add(0.0, -0.15, 0.0);
               double sp = Math.toRadians(a.spread);
               Vec3 dir = target.subtract(from)
                  .normalize()
                  .add(tracerRandom.nextGaussian() * sp, tracerRandom.nextGaussian() * sp * 0.6, tracerRandom.nextGaussian() * sp)
                  .normalize();
               Vec3 hit = castTracer(t, level, from, dir, num(scene, "rifleSpeed", 420.0), e, false);
               particles(level, ParticleTypes.SMOKE, from.x, from.y, from.z, 2, 0.05, 0.05, 0.05, 0.01);
               if (hit != null) {
                  BlockState chip = level.getBlockState(BlockPos.containing(hit.add(dir.scale(0.2))));
                  if (!chip.isAir()) {
                     particles(
                        level, new BlockParticleOption(ParticleTypes.BLOCK, chip), hit.x, hit.y, hit.z, 7, 0.08, 0.06, 0.08, 0.12
                     );
                  }
               }
            }
         }
      }
   }

   private static Object tacz(LivingEntity e) {
      if (!taczTried) {
         taczTried = true;

         try {
            Class<?> op = Class.forName("com.tacz.guns.api.entity.IGunOperator");
            taczOperator = op.getMethod("fromLivingEntity", LivingEntity.class);
            taczAimM = op.getMethod("aim", boolean.class);
            taczDraw = op.getMethod("draw", Supplier.class);
            taczShootM = op.getMethod("shoot", Supplier.class, Supplier.class);
            taczReload = op.getMethod("reload");
         } catch (ReflectiveOperationException var3) {
            note("no TaCZ operator: " + var3);
            taczOperator = null;
         }
      }

      if (taczOperator == null) {
         return null;
      } else {
         try {
            return taczOperator.invoke(null, e);
         } catch (ReflectiveOperationException var2) {
            return null;
         }
      }
   }

   private static void taczAim(LivingEntity e, boolean aim) {
      Object op = tacz(e);
      if (op != null) {
         Supplier<ItemStack> hand = e::getMainHandItem;

         try {
            if (aim) {
               taczDraw.invoke(op, hand);
            }

            taczAimM.invoke(op, aim);
         } catch (ReflectiveOperationException var5) {
         }
      }
   }

   private static void taczShoot(LivingEntity e, float pitch, float yaw, double spread) {
      Object op = tacz(e);
      if (op != null) {
         float p = pitch + (float)(tracerRandom.nextGaussian() * spread);
         float y = yaw + (float)(tracerRandom.nextGaussian() * spread);
         Supplier<Float> sp = () -> p;
         Supplier<Float> sy = () -> y;
         Supplier<ItemStack> hand = e::getMainHandItem;

         try {
            String res = String.valueOf(taczShootM.invoke(op, sp, sy));
            if (res.equals("NO_AMMO")) {
               taczReload.invoke(op);
            } else if (res.equals("NOT_DRAW")) {
               taczDraw.invoke(op, hand);
            }
         } catch (ReflectiveOperationException var12) {
         }
      }
   }

   private static void particles(
      ServerLevel level, ParticleOptions type, double x, double y, double z, int count, double dx, double dy, double dz, double speed
   ) {
      for (ServerPlayer p : level.players()) {
         level.sendParticles(p, type, true, x, y, z, count, dx, dy, dz, speed);
      }
   }

   private static void comets(ServerLevel level, FilmDirector.Take t) {
      Iterator<double[]> it = t.comets.iterator();

      while (it.hasNext()) {
         double[] c = it.next();
         double nx = c[0] + c[3] / 20.0;
         double ny = c[1] + c[4] / 20.0;
         double nz = c[2] + c[5] / 20.0;
         c[4] -= 0.45;
         if (!(--c[6] <= 0.0) && !(ny <= ground(level, nx, nz))) {
            for (int k = 0; k < 3; k++) {
               particles(
                  level,
                  ParticleTypes.FLAME,
                  c[0] + (nx - c[0]) * k / 3.0,
                  c[1] + (ny - c[1]) * k / 3.0,
                  c[2] + (nz - c[2]) * k / 3.0,
                  2,
                  0.05,
                  0.05,
                  0.05,
                  0.005
               );
            }

            particles(level, ParticleTypes.SMOKE, c[0], c[1] + 0.3, c[2], 1, 0.1, 0.1, 0.1, 0.01);
            c[0] = nx;
            c[1] = ny;
            c[2] = nz;
         } else {
            particles(level, ParticleTypes.LAVA, nx, ground(level, nx, nz) + 0.2, nz, 4, 0.3, 0.1, 0.3, 0.0);
            particles(level, ParticleTypes.LARGE_SMOKE, nx, ground(level, nx, nz) + 0.5, nz, 3, 0.3, 0.3, 0.3, 0.02);
            it.remove();
         }
      }
   }

   private static void clear(MinecraftServer s, FilmDirector.Take t) {
      for (FilmDirector.Actor a : t.actors.values()) {
         if (a.gunner != null) {
            a.gunner.stopRiding();
         }

         if (a.driver != null) {
            a.driver.discard();
         }

         for (Entity e : a.crew) {
            e.discard();
         }

         for (ArmorStand e : a.seats) {
            e.discard();
         }

         if (a.entity != null) {
            a.entity.discard();
         }
      }
   }

   @SubscribeEvent
   public static void serverTick(ServerTickEvent event) {
      if (ENABLED && !done) {
         if (event.phase == Phase.START) {
            if (locked) {
               try {
                  permits.tryAcquire(3L, TimeUnit.SECONDS);
               } catch (InterruptedException var6) {
                  Thread.currentThread().interrupt();
               }
            }
         } else {
            FilmDirector.Take t = take;
            if (locked && t != null && t.ready) {
               try {
                  double time = t.serverTick++ / 20.0 - t.preroll;

                  for (FilmDirector.Cue c : t.cues) {
                     if (!c.fired && c.at <= time) {
                        c.fired = true;
                        cue(event.getServer(), t, c);
                     }
                  }

                  for (FilmDirector.Actor a : t.actors.values()) {
                     act(t, a);
                  }

                  comets(event.getServer().overworld(), t);
               } catch (Throwable var8) {
                  var8.printStackTrace();
                  note("timeline failed: " + var8);
               }
            }

            if (!locked && t != null && t.ready && t.serverTick == 0) {
               for (FilmDirector.Actor a : t.actors.values()) {
                  if (a.entity instanceof Su25Entity && a.heliPose != null) {
                     try {
                        Su25Entity j = jet(a);
                        if (j != null) {
                           airHold(t, a, j.assembly().owner().physics());
                        }
                     } catch (RuntimeException var7) {
                        if (!a.reseated) {
                           note(a.id + ": not held yet " + var7);
                        }

                        a.reseated = true;
                     }
                  }
               }
            }

            serverDone.incrementAndGet();
         }
      }
   }

   private static void lock() {
      permits.drainPermits();
      serverDone.set(0);
      clientLocked = 0;
      take.serverTick = 0;
      locked = true;
      CLOCK.lock(fps);
   }

   private static void unlock() {
      locked = false;
      CLOCK.unlock();
      permits.release(1000);
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void clientTickStart(ClientTickEvent event) {
      if (ENABLED && !done && event.phase == Phase.START && locked) {
         long limit = System.nanoTime() + 3000000000L;

         while (serverDone.get() < clientLocked && System.nanoTime() < limit) {
            LockSupport.parkNanos(200000L);
         }

         clientLocked++;
         permits.release();
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void clientTick(ClientTickEvent event) {
      if (ENABLED && !done && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;
         if (stage == 5 && take != null) {
            fling(mc, take);
         }

         if (stage == 5 && mc.level != null && ticks % 20 == 0 && Boolean.getBoolean("ivf.filmRiders")) {
            for (Entity e : mc.level.entitiesForRendering()) {
               if (e instanceof Bmp2Entity v) {
                  StringBuilder sb = new StringBuilder("client " + v.getId() + ":");

                  for (int i = 0; i < v.spec().hatches().size(); i++) {
                     sb.append(v.crew().open(i) ? " O" : " -");
                  }

                  for (Entity p : v.getPassengers()) {
                     sb.append(
                        String.format(Locale.ROOT, "; %s seat %d dy %.2f inv %s", p.getType().toShortString(), v.seat(p), p.getY() - v.getY(), p.isInvisible())
                     );
                  }

                  note(sb.toString());
               }
            }
         }

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (stage == 0 && mc.getOverlay() == null && mc.level == null && ticks > 100 && IvfClientEvents.shader() != null) {
               boot(mc);
            } else if (stage == 1) {
               if (mc.player != null && mc.level != null && mc.screen != null && ticks % 20 == 0) {
                  mc.setScreen(null);
               }

               if (mc.player != null && mc.level != null && mc.hasSingleplayerServer() && ticks - since > 200) {
                  prepare(mc);
               } else if (ticks - since > 4800) {
                  throw new IllegalStateException("the save did not open, screen " + mc.screen);
               }
            } else if (stage == 2 && action.isDone()) {
               next(3);
            } else if (stage == 3) {
               still(mc);
               if (ticks - since > num(scene, "settle", 15.0) * 20.0) {
                  begin(mc);
               }
            } else if (stage == 4) {
               still(mc);
               follow(mc);
               if (action.isDone() && ticks - since > num(take.def, "settle", num(scene, "takeSettle", 5.0)) * 20.0) {
                  lock();
                  rollStart = ticks;
                  wallStart = System.nanoTime();
                  next(5);
               }
            } else if (stage == 5) {
               still(mc);
               follow(mc);
               spawnTracers(mc, take);
               if (FilmPov.on()) {
                  FilmPov.tick(mc, (ticks - rollStart) / 20.0 - take.preroll, FilmDirector::note);
               }

               int at = ticks - rollStart;
               int start = (int)Math.round(take.preroll * 20.0);
               int end = start + (int)Math.round(take.seconds * 20.0);
               if (at == start) {
                  record(mc);
               } else if (at >= end) {
                  cut(mc);
               }
            }
         } catch (Throwable var8) {
            fail(mc, var8);
         }
      }
   }

   private static void boot(Minecraft mc) throws Exception {
      scene = JsonParser.parseString(Files.readString(Path.of(SCENE))).getAsJsonObject();
      out = Path.of(System.getProperty("ivf.filmOut", "film-out")).resolve(text(scene, "project", "film"));
      Files.createDirectories(out);
      if (scene.has("tough")) {
         System.setProperty("ivf.filmTough", String.valueOf(flag(scene, "tough", true)));
      }

      fps = (int)num(scene, "fps", 60.0);
      heading = num(scene, "heading", 0.0);
      JsonArray origin = scene.getAsJsonArray("origin");
      ox = origin.get(0).getAsDouble();
      oz = origin.get(1).getAsDouble();
      double h = Math.toRadians(heading);
      forward = new ivf.physics.math.Vec3(-Math.sin(h), 0.0, Math.cos(h));
      right = new ivf.physics.math.Vec3(-Math.cos(h), 0.0, -Math.sin(h));
      mc.options.renderDistance().set((int)num(scene, "renderDistance", 12.0));
      mc.options.simulationDistance().set((int)num(scene, "simulationDistance", 10.0));
      mc.options.entityDistanceScaling().set(5.0);
      mc.options.framerateLimit().set(fps);
      mc.options.enableVsync().set(false);
      mc.options.pauseOnLostFocus = false;
      mc.options.bobView().set(false);
      mc.options.fov().set(70);
      mc.options.getSoundSourceOptionInstance(SoundSource.MUSIC).set(0.0);
      mc.options.particles().set(ParticleStatus.ALL);
      mc.getTutorial().setStep(TutorialSteps.NONE);
      mc.getToasts().clear();

      for (Field field : Minecraft.class.getDeclaredFields()) {
         if (field.getType() == Timer.class) {
            field.setAccessible(true);
            field.set(mc, CLOCK);
            clockInstalled = true;
         }
      }

      if (!clockInstalled) {
         throw new IllegalStateException("the game's timer field was not found");
      } else {
         FilmTime.clock = CLOCK::nanos;
         VehicleWorld.frameNanos = CLOCK::nanos;
         GameAudioCapture.clock = CLOCK::nanos;
         WorldOpenFlows flows = mc.createWorldOpenFlows();
         boolean opened = false;

         for (Method m : flows.getClass().getDeclaredMethods()) {
            Class<?>[] p = m.getParameterTypes();
            if (p.length == 5 && p[1] == String.class && p[2] == boolean.class && p[3] == boolean.class && p[4] == boolean.class) {
               m.setAccessible(true);
               m.invoke(flows, mc.screen, text(scene, "world", "steppe"), false, false, true);
               opened = true;
               break;
            }
         }

         if (!opened) {
            throw new IllegalStateException("no world opening method");
         } else {
            note(
               "scene "
                  + SCENE
                  + " -> "
                  + out
                  + ", world "
                  + text(scene, "world", "steppe")
                  + ", window "
                  + mc.getWindow().getWidth()
                  + "x"
                  + mc.getWindow().getHeight()
            );
            nativeWidth = mc.getWindow().getWidth();
            nativeHeight = mc.getWindow().getHeight();
            next(1);
         }
      }
   }

   private static void prepare(Minecraft mc) {
      mc.options.hideGui = true;
      if (scene.has("shaders")) {
         try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object instance = api.getMethod("getInstance").invoke(null);
            Object config = api.getMethod("getConfig").invoke(instance);
            config.getClass().getMethod("setShadersEnabledAndApply", boolean.class).invoke(config, flag(scene, "shaders", true));
            note("shader pack in use: " + api.getMethod("isShaderPackInUse").invoke(instance));
         } catch (Throwable var4) {
            note("shaders not switched: " + var4);
         }
      }

      UUID id = mc.player.getUUID();
      server(s -> {
         ServerLevel level = s.overworld();
         ServerPlayer p = s.getPlayerList().getPlayer(id);

         try {
            Class.forName("com.flpv.server.FLPVAuthStorage").getMethod("setAuthenticated", UUID.class, boolean.class).invoke(null, id, true);
         } catch (Throwable var9) {
         }

         p.setGameMode(GameType.SPECTATOR);

         for (String line : List.of("gamerule doDaylightCycle false", "gamerule doWeatherCycle false", "gamerule doMobSpawning false")) {
            command(s, line);
         }

         for (String line : strings(scene, "commands")) {
            command(s, line);
         }

         int cx = Mth.floor(ox) >> 4;
         int cz = Mth.floor(oz) >> 4;
         int radius = (int)num(scene, "force", 8.0);

         for (int x = cx - radius; x <= cx + radius; x++) {
            for (int z = cz - radius; z <= cz + radius; z++) {
               level.setChunkForced(x, z, true);
            }
         }

         p.teleportTo(level, ox, ground(level, ox, oz) + 12, oz, (float)heading, 20.0F);
      });
      next(2);
   }

   private static void still(Minecraft mc) {
      if (mc.screen != null) {
         mc.setScreen(null);
      }

      airPose();
      mc.options.hideGui = !FilmPov.on();
   }

   private static void follow(Minecraft mc) {
      FilmDirector.Take t = take;
      if (t != null && t.ready && mc.player != null && !FilmPov.on()) {
         if (mc.player.getVehicle() == null) {
            FilmDirector.View v = view(mc, t, stage == 5 ? (ticks - rollStart) / 20.0 - t.preroll : -t.preroll, 1.0F);
            if (v != null) {
               double over = shown != null && shown.def.has("pos") && shown.def.get("pos").isJsonObject() && shown.def.getAsJsonObject("pos").has("fpv")
                  ? 8.0
                  : 0.0;
               mc.player.setPos(v.position().x(), v.position().y() - 1.62 + over, v.position().z());
               mc.player.setDeltaMovement(0.0, 0.0, 0.0);
               mc.player.xo = mc.player.getX();
               mc.player.yo = mc.player.getY();
               mc.player.zo = mc.player.getZ();
            }
         }
      }
   }

   private static void begin(Minecraft mc) {
      JsonArray takes = scene.getAsJsonArray("takes");
      String only = System.getProperty("ivf.filmTake");

      while (
         takeIndex < takes.size()
            && only != null
            && !only.isBlank()
            && !List.of(only.split(",")).contains(text(takes.get(takeIndex).getAsJsonObject(), "name", ""))
      ) {
         takeIndex++;
      }

      if (takeIndex >= takes.size()) {
         finish(mc, "DONE");
      } else {
         FilmDirector.Take t = new FilmDirector.Take();
         t.def = takes.get(takeIndex++).getAsJsonObject();
         t.name = text(t.def, "name", "take" + takeIndex);
         t.seconds = num(t.def, "seconds", 5.0);
         t.preroll = num(t.def, "preroll", 2.0);
         take = t;
         eased.clear();
         flung.clear();
         bursts.clear();
         filmTracers.clear();
         blooms.clear();
         bloomQueue.clear();
         shotTracers.clear();
         seenShots.clear();
         note("take " + t.name + ": " + t.seconds + " s after " + t.preroll + " s of preroll");
         size(mc, t.def);
         if (t.def.has("pov")) {
            FilmPov.begin(mc, t.def.getAsJsonObject("pov"));
         }

         server(s -> setup(s, t));
         next(4);
      }
   }

   private static void size(Minecraft mc, JsonObject t) {
      JsonArray a = t.has("size") ? t.getAsJsonArray("size") : (scene.has("size") ? scene.getAsJsonArray("size") : null);
      int w = a == null ? nativeWidth : a.get(0).getAsInt();
      int h = a == null ? nativeHeight : a.get(1).getAsInt();
      Window window = mc.getWindow();
      if (window.getWidth() != w || window.getHeight() != h) {
         window.setWidth(w);
         window.setHeight(h);
         mc.resizeDisplay();
         note("frame " + w + "x" + h);
      }
   }

   private static void record(Minecraft mc) throws Exception {
      RenderTarget target = mc.getMainRenderTarget();
      capture = new FilmCapture(
         System.getProperty("ivf.ffmpeg", "ffmpeg"),
         target,
         fps,
         (int)num(scene, "crf", 14.0),
         out.resolve(take.name + ".video.mp4"),
         out.resolve(take.name + ".ffmpeg.log")
      );

      try {
         GameAudioCapture.begin(out.resolve(take.name + ".wav"));
      } catch (Throwable var7) {
         note("no sound capture: " + var7);
      }

      if (flag(scene, "trace", false)) {
         for (FilmDirector.Actor a : take.actors.values()) {
            if (a.entity instanceof Zu23Entity zu) {
               for (Entity e : mc.level.entitiesForRendering()) {
                  if (e.distanceToSqr(zu.getX(), zu.getY(), zu.getZ()) < 36.0) {
                     note(
                        String.format(
                           Locale.ROOT,
                           "client near %s: %s at %.1f %.1f %.1f invisible %s vehicle %s",
                           a.id,
                           e.getType().getDescriptionId(),
                           e.getX(),
                           e.getY(),
                           e.getZ(),
                           e.isInvisible(),
                           e.getVehicle() == null ? "-" : e.getVehicle().getType().getDescriptionId()
                        )
                     );
                  }
               }
            }
         }
      }

      recording = true;
      note("recording " + take.name + " " + target.width + "x" + target.height + " at " + fps + " fps");
   }

   private static void cut(Minecraft mc) throws Exception {
      recording = false;
      FilmDirector.Take t = take;
      double wall = (System.nanoTime() - wallStart) * 1.0E-9;
      int frames = capture.frames();
      capture.close();
      capture = null;
      unlock();
      double sound = 0.0;

      try {
         sound = GameAudioCapture.end();
      } catch (Throwable var11) {
         note("sound: " + var11);
      }

      Path video = out.resolve(t.name + ".video.mp4");
      Path wav = out.resolve(t.name + ".wav");
      Path result = out.resolve(t.name + ".mp4");
      if (sound > 0.5 && Files.exists(wav)) {
         Process mux = new ProcessBuilder(
               System.getProperty("ivf.ffmpeg", "ffmpeg"),
               "-hide_banner",
               "-loglevel",
               "warning",
               "-y",
               "-i",
               video.toString(),
               "-i",
               wav.toString(),
               "-c:v",
               "copy",
               "-c:a",
               "aac",
               "-b:a",
               "256k",
               "-movflags",
               "+faststart",
               result.toString()
            )
            .redirectErrorStream(true)
            .redirectOutput(out.resolve(t.name + ".ffmpeg.log").toFile())
            .start();
         if (!mux.waitFor(120L, TimeUnit.SECONDS) || mux.exitValue() != 0) {
            throw new IllegalStateException("the sound was not joined to " + t.name);
         }

         Files.deleteIfExists(video);
      } else {
         Files.move(video, result, StandardCopyOption.REPLACE_EXISTING);
      }

      Files.deleteIfExists(wav);
      Files.deleteIfExists(out.resolve(t.name + ".ffmpeg.log"));
      note(
         String.format(
            Locale.ROOT,
            "take %s: %d frames (%.2f s of film, %.2f s of sound) in %.1f s of wall time with the preroll",
            t.name,
            frames,
            (double)frames / fps,
            sound,
            wall
         )
      );
      if (FilmPov.on()) {
         note("pov: " + FilmPov.shots() + " rounds");
         FilmPov.end(mc);
         server(s -> {
            player(s).setGameMode(GameType.SPECTATOR);
            clear(s, t);
         });
      } else {
         server(s -> clear(s, t));
      }

      take = null;
      stage = 3;
      since = ticks - (int)(num(scene, "settle", 15.0) * 20.0) + 40;
   }

   private static FilmDirector.Pose actor(Minecraft mc, FilmDirector.Take t, String id, float partial) {
      FilmDirector.Actor a = t.actors.get(id);
      if (a == null) {
         return null;
      } else {
         Entity e = a.netId >= 0 && mc.level != null ? mc.level.getEntity(a.netId) : null;
         if (e != null && !e.isRemoved()) {
            a.last = pose(e, partial);
         } else if (e == null && a.last == null && a.entity != null && !a.entity.isRemoved()) {
            return pose(a.entity, 1.0F);
         }

         return a.last;
      }
   }

   private static FilmDirector.Pose pose(Entity e, float partial) {
      if (!e.level().isClientSide) {
         Vec3 p = e.position();
         return new FilmDirector.Pose(
            new ivf.physics.math.Vec3(p.x, p.y, p.z), Quat.axisAngle(ivf.physics.math.Vec3.Y, -Math.toRadians(e.getYRot()))
         );
      } else {
         if (e instanceof Bmp2Entity b) {
            try {
               BodyState hull = b.assembly().binding().renderFrame(partial).snapshot().bodies().get(b.rig().hull().id());
               if (hull != null) {
                  return new FilmDirector.Pose(hull.position(), hull.rotation());
               }
            } catch (RuntimeException var5) {
            }
         }

         if (e instanceof HumveeEntity h) {
            try {
               BodyState hull = VehicleWorld.get(h.level()).rendered(h, partial).snapshot().bodies().get(h.rig().car().chassis().id());
               if (hull != null) {
                  return new FilmDirector.Pose(hull.position(), hull.rotation());
               }
            } catch (RuntimeException var4) {
            }
         }

         Vec3 p = e.getPosition(partial);
         return new FilmDirector.Pose(
            new ivf.physics.math.Vec3(p.x, p.y, p.z), Quat.axisAngle(ivf.physics.math.Vec3.Y, -Math.toRadians(e.getViewYRot(partial)))
         );
      }
   }

   private static ivf.physics.math.Vec3 offset(FilmDirector.Pose pose, ivf.physics.math.Vec3 local, String frame) {
      if (frame.equals("world")) {
         return sceneVector(local);
      } else {
         ivf.physics.math.Vec3 body = new ivf.physics.math.Vec3(-local.x(), local.y(), local.z());
         if (frame.equals("body")) {
            return pose.rotation().rotate(body);
         } else {
            ivf.physics.math.Vec3 f = pose.rotation().rotate(ivf.physics.math.Vec3.Z);
            return Quat.axisAngle(ivf.physics.math.Vec3.Y, Math.atan2(f.x(), f.z())).rotate(body);
         }
      }
   }

   private static Zu23Entity zuOf(Minecraft mc, FilmDirector.Take t, String id) {
      FilmDirector.Actor a = t.actors.get(id);
      return (a != null && a.netId >= 0 && mc.level != null ? mc.level.getEntity(a.netId) : null) instanceof Zu23Entity zu && !zu.isRemoved() ? zu : null;
   }

   private static ivf.physics.math.Vec3 gunPoint(Zu23Entity zu, ivf.physics.math.Vec3 local, float partial) {
      Vec3 p = zu.turretPoint(new Vec3(local.x(), local.y(), local.z()), true, partial);
      return new ivf.physics.math.Vec3(p.x, p.y, p.z);
   }

   private static FilmDirector.View nose(Minecraft mc, FilmDirector.Take t, FilmDirector.Shot shot, String id, float partial) {
      FilmDirector.Actor a = t.actors.get(id);
      if (a == null) {
         return null;
      } else {
         Entity e = a.netId >= 0 && mc.level != null ? mc.level.getEntity(a.netId) : null;
         if (e == null && a.entity != null && !a.entity.isRemoved()) {
            e = a.entity;
         }

         if (e != null && !e.isRemoved()) {
            float yaw = Mth.rotLerp(partial, e.yRotO, e.getYRot());
            float pitch = e.getViewXRot(partial);
            float roll = 0.0F;

            try {
               if (visualPitch == null) {
                  visualPitch = e.getClass().getMethod("getVisualPitch", float.class);
                  visualRoll = e.getClass().getMethod("getVisualRoll", float.class);
               }

               pitch = (Float)visualPitch.invoke(e, partial);
               roll = (Float)visualRoll.invoke(e, partial);
            } catch (RuntimeException | ReflectiveOperationException var19) {
            }

            Vec3 fwd = Vec3.directionFromRotation(pitch, yaw);
            Vec3 up = Vec3.directionFromRotation(pitch - 90.0F, yaw);
            Vec3 side = fwd.cross(up).normalize();
            double r = Math.toRadians(roll);
            Vec3 rolled = up.scale(Math.cos(r)).add(side.scale(Math.sin(r)));
            JsonObject pos = shot.def.getAsJsonObject("pos");
            Vec3 p = e.getPosition(partial).add(fwd.scale(num(pos, "ahead", 3.2))).add(rolled.scale(num(pos, "above", 0.3)));
            FilmDirector.View v = new FilmDirector.View(
               new ivf.physics.math.Vec3(p.x, p.y, p.z), (double)yaw, (double)pitch, (double)roll, num(shot.def, "fov", 70.0)
            );
            a.lastNose = v;
            signalLost = false;
            return v;
         } else {
            signalLost = true;
            return a.lastNose;
         }
      }
   }

   private static ivf.physics.math.Vec3 ease(String key, String of, ivf.physics.math.Vec3 z, double time, double tau) {
      FilmDirector.Eased e = eased.get(key);
      if (e != null && !(time < e.t - 1.0E-6) && !(time > e.t + 0.5)) {
         if (frameCall && time > e.t) {
            double dt = time - e.t;
            double th = Math.exp(-dt / tau);
            ivf.physics.math.Vec3 guess = e.x.add(e.v.multiply(dt));
            ivf.physics.math.Vec3 err = z.subtract(guess);
            if (!of.equals(e.of)) {
               e.jump = e.x.subtract(z).add(easedJump(e, time));
               e.jumpAt = time;
               e.of = of;
               e.x = z;
               e.v = ivf.physics.math.Vec3.ZERO;
            } else {
               e.x = guess.add(err.multiply(1.0 - th * th));
               e.v = e.v.add(err.multiply((1.0 - th) * (1.0 - th) / dt));
            }

            e.t = time;
         }

         return e.x.add(easedJump(e, e.t));
      } else if (!frameCall) {
         return z;
      } else {
         e = new FilmDirector.Eased();
         e.of = of;
         e.x = z;
         e.t = time;
         eased.put(key, e);
         return z;
      }
   }

   private static ivf.physics.math.Vec3 easedJump(FilmDirector.Eased e, double time) {
      double k = Mth.clamp((time - e.jumpAt) / 1.4, 0.0, 1.0);
      return e.jump.multiply(1.0 - k * k * k * (k * (k * 6.0 - 15.0) + 10.0));
   }

   private static FilmDirector.View view(Minecraft mc, FilmDirector.Take t, double time, float partial) {
      FilmDirector.Shot shot = t.shots.get(0);

      for (FilmDirector.Shot s : t.shots) {
         if (s.at <= time) {
            shot = s;
         }
      }

      if (shown != shot) {
         tssView(mc, flag(shot.def, "flir", false));
      }

      shown = shot;
      double local = Math.max(0.0, time - shot.at);
      double span = Math.max(0.05, shot.end - shot.at);
      double k = Mth.clamp(local / span, 0.0, 1.0);
      if (flag(shot.def, "ease", false)) {
         k = k * k * (3.0 - 2.0 * k);
      }

      JsonObject pos = shot.def.getAsJsonObject("pos");
      JsonObject look = shot.def.getAsJsonObject("look");
      if (pos.has("fpv")) {
         return fpvView(mc, t, shot, pos.get("fpv").getAsString(), time, partial);
      } else if (pos.has("nose")) {
         return nose(mc, t, shot, pos.get("nose").getAsString(), partial);
      } else {
         FilmDirector.Actor seat = pos.has("sensor") ? t.actors.get(text(pos, "sensor", "")) : null;
         FilmDirector.Actor beside = pos.has("beside") ? t.actors.get(text(pos, "beside", "")) : null;
         ivf.physics.math.Vec3 p;
         if (beside != null && beside.heliPose != null) {
            p = heliCentre(beside, airTime(beside, time)).add(heliYaw(beside, airTime(beside, time)).rotate(heliOffset(pos, k)));
         } else if (seat != null && seat.heliPose != null) {
            p = heliEye(seat, airTime(seat, time));
         } else if (text(pos, "frame", "").equals("gun")) {
            Zu23Entity zu = zuOf(mc, t, text(pos, "actor", ""));
            if (zu == null) {
               return null;
            }

            ivf.physics.math.Vec3 off = pos.has("offset") ? triple(pos.get("offset")) : ivf.physics.math.Vec3.ZERO;
            if (pos.has("offsetTo")) {
               off = off.lerp(triple(pos.get("offsetTo")), k);
            }

            p = gunPoint(zu, off, partial);
         } else if (shot.fixed != null) {
            p = shot.fixed;
         } else if (shot.from != null) {
            p = shot.from.lerp(shot.to, k);
         } else if (pos.has("orbit")) {
            ivf.physics.math.Vec3 centre = shot.centre;
            FilmDirector.Pose around = null;
            if (centre == null) {
               around = actor(mc, t, pos.get("orbit").getAsString(), partial);
               if (around == null) {
                  return null;
               }

               centre = around.position();
            }

            double angle = Math.toRadians(num(pos, "from", 0.0) + num(pos, "speed", 20.0) * local);
            double radius = num(pos, "radius", 10.0) + (num(pos, "radiusTo", num(pos, "radius", 10.0)) - num(pos, "radius", 10.0)) * k;
            ivf.physics.math.Vec3 arm = new ivf.physics.math.Vec3(
               Math.sin(angle) * radius,
               num(pos, "height", 3.0) + (num(pos, "heightTo", num(pos, "height", 3.0)) - num(pos, "height", 3.0)) * k,
               Math.cos(angle) * radius
            );
            p = centre.add(around == null ? sceneVector(arm) : offset(around, arm, text(pos, "frame", "world")));
         } else {
            FilmDirector.Pose a = actor(mc, t, text(pos, "actor", ""), partial);
            FilmDirector.Actor was = t.actors.get(text(pos, "actor", ""));
            if (was != null && was.gonePos != null) {
               a = new FilmDirector.Pose(new ivf.physics.math.Vec3(was.gonePos.x, was.gonePos.y, was.gonePos.z), Quat.IDENTITY);
            }

            if (a == null) {
               return null;
            }

            ivf.physics.math.Vec3 off = pos.has("offset") ? triple(pos.get("offset")) : ivf.physics.math.Vec3.ZERO;
            if (pos.has("offsetTo")) {
               off = off.lerp(triple(pos.get("offsetTo")), k);
            }

            p = (num(pos, "ease", 0.0) > 0.0 ? ease("pos", text(pos, "actor", ""), a.position(), time, num(pos, "ease", 0.0)) : a.position())
               .add(offset(a, off, text(pos, "frame", "yaw")));
         }

         FilmDirector.Actor sightOf = look.has("sight") ? t.actors.get(text(look, "sight", "")) : null;
         Vec3 sp = sightOf == null ? null : sightOf.sightPoint;
         FilmDirector.Pose aimed = sightOf != null && sightOf.gunActor != null ? actor(mc, t, sightOf.gunActor, partial) : null;
         FilmDirector.Actor flown = look.has("heli") ? t.actors.get(text(look, "heli", "")) : null;
         ivf.physics.math.Vec3 target;
         if (flown != null && flown.heliPose != null) {
            target = heliCentre(flown, airTime(flown, time)).add(heliYaw(flown, airTime(flown, time)).rotate(heliOffset(look, k)));
         } else if (aimed != null) {
            target = ease(
               "sight", sightOf.gunActor, aimed.position().add(new ivf.physics.math.Vec3(0.0, num(look, "up", 1.0), 0.0)), time, num(look, "ease", 0.3)
            );
         } else if (sp != null) {
            target = new ivf.physics.math.Vec3(sp.x, sp.y, sp.z);
         } else if (shot.lookPoint != null) {
            target = shot.lookPoint;
         } else if (look.has("fpv")) {
            FilmDirector.Actor ax = t.actors.get(text(look, "fpv", ""));
            if (ax == null || ax.track == null) {
               return null;
            }

            target = fpvAt(t, ax, time - num(look, "lag", 0.1), mc, partial);
            if (target == null) {
               return null;
            }
         } else if (text(look, "frame", "").equals("gun")) {
            Zu23Entity zux = zuOf(mc, t, text(look, "actor", ""));
            if (zux == null) {
               return null;
            }

            target = gunPoint(zux, look.has("offset") ? triple(look.get("offset")) : new ivf.physics.math.Vec3(0.0, 1.2, 60.0), partial);
         } else {
            FilmDirector.Pose axx = actor(mc, t, text(look, "actor", ""), partial);
            FilmDirector.Actor wasx = t.actors.get(text(look, "actor", ""));
            if (wasx != null && wasx.gonePos != null) {
               target = new ivf.physics.math.Vec3(wasx.gonePos.x, wasx.gonePos.y + 1.0, wasx.gonePos.z);
            } else {
               if (axx == null) {
                  return null;
               }

               target = (num(look, "ease", 0.0) > 0.0 ? ease("look", text(look, "actor", ""), axx.position(), time, num(look, "ease", 0.0)) : axx.position())
                  .add(offset(axx, look.has("offset") ? triple(look.get("offset")) : ivf.physics.math.Vec3.ZERO, text(look, "frame", "yaw")));
            }
         }

         if (shot.lookFrom != null && look.has("glide")) {
            JsonArray g = look.getAsJsonArray("glide");
            double q = Mth.clamp((time - g.get(0).getAsDouble()) / Math.max(0.05, g.get(1).getAsDouble() - g.get(0).getAsDouble()), 0.0, 1.0);
            target = shot.lookFrom.lerp(target, q * q * q * (q * (q * 6.0 - 15.0) + 10.0));
         }

         double loose = look == null ? 0.0 : num(look, "loose", 0.0);
         if (loose > 0.0 && look.has("settle")) {
            JsonArray st = look.getAsJsonArray("settle");
            double q = Mth.clamp((time - st.get(0).getAsDouble()) / Math.max(0.05, st.get(1).getAsDouble() - st.get(0).getAsDouble()), 0.0, 1.0);
            loose *= 1.0 - (1.0 - num(look, "steady", 0.08)) * q * q * (3.0 - 2.0 * q);
         }

         double[] kick = kicks(t, shot.def, time);
         if (loose > 0.0) {
            ivf.physics.math.Vec3 to = target.subtract(p);
            double flat = Math.max(0.001, Math.hypot(to.x(), to.z()));
            double seed = num(look, "seed", 0.0);
            double side = loose * (0.62 * Math.sin(0.9 * time + seed) + 0.38 * Math.sin(2.17 * time + 2.3 * seed));
            double up = 0.4 * loose * (0.6 * Math.sin(1.13 * time + 1.7 * seed) + 0.4 * Math.sin(2.6 * time + 0.4 * seed));
            target = target.add(new ivf.physics.math.Vec3(to.z() / flat * side, up, -to.x() / flat * side));
         }

         ivf.physics.math.Vec3 d = target.subtract(p);
         double shake = num(shot.def, "shake", 0.0);
         double yaw = Math.toDegrees(Math.atan2(-d.x(), d.z())) + shake * (0.6 * Math.sin(2.1 * time) + 0.4 * Math.sin(3.7 * time + 1.0));
         double pitch = Math.toDegrees(-Math.atan2(d.y(), Math.hypot(d.x(), d.z()))) + shake * (0.5 * Math.sin(2.9 * time + 2.0) + 0.3 * Math.sin(4.3 * time));
         double fov = num(shot.def, "fov", 60.0);
         fov += (num(shot.def, "fovTo", fov) - fov) * k;
         return new FilmDirector.View(
            p,
            yaw,
            pitch - kick[0],
            num(shot.def, "roll", 0.0) + (num(shot.def, "rollTo", num(shot.def, "roll", 0.0)) - num(shot.def, "roll", 0.0)) * k + kick[1],
            fov
         );
      }
   }

   private static FilmDirector.View frameView(float partial) {
      FilmDirector.Take t = take;
      Minecraft mc = Minecraft.getInstance();
      if (ENABLED && !done && t != null && t.ready && stage >= 4 && mc.level != null && !FilmPov.on()) {
         frameCall = true;

         FilmDirector.View v;
         try {
            v = view(mc, t, stage == 5 ? (ticks - rollStart + partial) / 20.0 - t.preroll : -t.preroll, Mth.clamp(partial, 0.0F, 1.0F));
         } finally {
            frameCall = false;
         }

         if (v != null) {
            lastView = v;
            lastPartial = partial;
         }

         return v;
      } else {
         return null;
      }
   }

   private static void spawnTracers(Minecraft mc, FilmDirector.Take t) {
      if (flag(scene, "filmTracers", false)) {
         double now = (ticks - rollStart) / 20.0;

         for (FilmDirector.Actor a : t.actors.values()) {
            Zu23Entity zu = zuOf(mc, t, a.id);
            if (zu != null) {
               int shots = zu.shots();
               Integer seen = seenShots.get(a.id);
               seenShots.put(a.id, shots);
               if (seen != null && shots > seen) {
                  for (int n = Math.max(seen, shots - 3); n < shots; n++) {
                     Vec3 m = zu.turretPoint(Zu23Entity.MUZZLES[n % 2], true, 1.0F);
                     Vec3 b = zu.bore();
                     Vec3 d = b.add(tracerRandom.nextGaussian() * 0.0025, tracerRandom.nextGaussian() * 0.0025, tracerRandom.nextGaussian() * 0.0025)
                        .normalize();
                     filmTracers.add(new FilmDirector.FilmTracer(now - (shots - 1 - n) * 0.05, m, d.scale(980.0), n % 2 == 1, 0.7836734693877551, false));
                  }
               }
            }
         }

         FilmDirector.FilmTracer q;
         while ((q = shotTracers.poll()) != null) {
            filmTracers.add(new FilmDirector.FilmTracer(now, q.muzzle(), q.velocity(), true, q.life(), q.white()));
         }

         filmTracers.removeIf(r -> now - r.born() > r.life() + (flirOn ? 0.6 : 0.1));

         Vec3 bq;
         while ((bq = bloomQueue.poll()) != null) {
            blooms.add(new double[]{now, bq.x, bq.y, bq.z});
         }

         blooms.removeIf(bx -> now - bx[0] > 60.0);
      }
   }

   private static void drawTracers(Minecraft mc, float w, float h) {
      FilmDirector.View v = lastView;
      if (v != null && (!filmTracers.isEmpty() || !blooms.isEmpty())) {
         double now = (ticks - rollStart + lastPartial) / 20.0;
         Vec3 f = Vec3.directionFromRotation((float)v.pitch(), (float)v.yaw());
         Vec3 up0 = Vec3.directionFromRotation((float)v.pitch() - 90.0F, (float)v.yaw());
         Vec3 r0 = f.cross(up0).normalize();
         double roll = Math.toRadians(v.roll());
         Vec3 up = up0.scale(Math.cos(roll)).add(r0.scale(Math.sin(roll)));
         Vec3 rt = r0.scale(Math.cos(roll)).subtract(up0.scale(Math.sin(roll)));
         Vec3 cam = new Vec3(v.position().x(), v.position().y(), v.position().z());
         double focal = h / 2.0F / Math.tan(Math.toRadians(v.fov()) / 2.0);
         double px = 1.0 / mc.getWindow().getGuiScale();
         BufferBuilder buf = Tesselator.getInstance().getBuilder();
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.disableDepthTest();
         RenderSystem.disableCull();
         RenderSystem.setShader(GameRenderer::getPositionColorShader);

         for (int pass = 0; pass < 2; pass++) {
            buf.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

            for (FilmDirector.FilmTracer tr : filmTracers) {
               if (flirOn && tr.white() && now - tr.born() >= tr.life() && now - tr.born() < tr.life() + 0.55) {
                  double[] c = project(at(tr, tr.life()), cam, f, up, rt, focal, w, h);
                  if (c != null) {
                     double gone = (now - tr.born() - tr.life()) / 0.55;
                     double hit = Math.max(3.0 * px, (0.7 + 0.9 * gone) * focal / at(tr, tr.life()).distanceTo(cam)) * (pass == 0 ? 2 : 1);
                     disc(buf, c, hit, (int)((pass == 0 ? 130 : 255) * Math.pow(1.0 - gone, 1.6)));
                  }
               } else {
                  double age = Math.min(now - tr.born(), tr.life() + 0.06);
                  if (!(now - tr.born() < 0.004) && !(now - tr.born() > tr.life() + 0.06)) {
                     double tail = Math.max(0.0, age - (tr.white() ? 0.05 : 0.026));
                     age = Math.min(age, tr.life());
                     Vec3 head = at(tr, age);
                     Vec3 end = at(tr, tail);
                     double[] a = project(end, cam, f, up, rt, focal, w, h);
                     double[] b = project(head, cam, f, up, rt, focal, w, h);
                     if (a != null && b != null) {
                        double dist = head.distanceTo(cam);
                        double core = (tr.white() ? Mth.clamp(110.0 / dist, 1.6, 4.5) : Mth.clamp(140.0 / dist, 2.5, 7.0)) * px;
                        double width = pass == 0 ? core * (tr.white() ? 3.2 : 4.2) : core;
                        double fade = Math.min(1.0, (tr.life() + 0.06 - (now - tr.born())) / 0.06);
                        if (!tr.white()) {
                           fade = Math.min(fade, Math.min(1.0, (0.7836734693877551 - age) / 0.15));
                        }

                        int ar = 255;
                        int ag = tr.white() ? (pass == 0 ? 205 : 250) : (pass == 0 ? 110 : (tr.bright() ? 235 : 200));
                        int ab = tr.white() ? (pass == 0 ? 160 : 238) : (pass == 0 ? 40 : (tr.bright() ? 170 : 120));
                        int aa = (int)(fade * (pass == 0 ? (tr.white() ? 60 : 70) : 245));
                        if (flirOn) {
                           width *= 1.5;
                           ab = 255;
                           ag = 255;
                        }

                        quad(buf, a, b, width, ar, ag, ab, aa);
                     }
                  }
               }
            }

            if (flirOn) {
               for (double[] bl : blooms) {
                  double age = now - bl[0];
                  if (!(age < 0.0)) {
                     Vec3 p = new Vec3(bl[1], bl[2] + Math.min(2.0, age * 1.5), bl[3]);
                     double[] c = project(p, cam, f, up, rt, focal, w, h);
                     if (c != null) {
                        double r = (1.5 + 4.5 * Math.min(1.0, age / 0.5)) * focal / p.distanceTo(cam) * (pass == 0 ? 1.7 : 1.0);
                        int al = (int)(Math.max(0.0, 1.0 - Math.max(0.0, age - 0.6) / 1.6) * 255.0);
                        if (age > 1.4 && pass == 1) {
                           disc(
                              buf,
                              c,
                              (1.3 + 0.25 * Math.sin(age * 23.0) + 0.2 * Math.sin(age * 41.0)) * focal / p.distanceTo(cam),
                              (int)(190.0 * Math.min(1.0, (age - 1.4) / 0.5))
                           );
                        }

                        if (al > 0) {
                           disc(buf, c, r, al);
                        }
                     }
                  }
               }
            }

            BufferUploader.drawWithShader(buf.end());
         }

         RenderSystem.enableDepthTest();
      }
   }

   private static void trackedTracer(FilmDirector.Take t, Bmp2Entity b, Bmp2Weapons.Ammo ammo) {
      boolean mg = ammo.group == Bmp2Weapons.Group.COAX || ammo.group == Bmp2Weapons.Group.ROOF || ammo.group == Bmp2Weapons.Group.LOADER;
      if (flag(scene, "filmTracers", false) && (ammo.group == Bmp2Weapons.Group.CANNON || mg)) {
         PhysicsWorld world = b.assembly().owner().physics();
         BodyState gun = world.state(b.rig().barrel());
         ivf.physics.math.Vec3 o = b.turretMuzzle(ammo)
            ? world.state(b.rig().turret()).worldPoint(b.boreMuzzle(ammo))
            : gun.worldPoint(b.boreMuzzle(ammo).subtract(b.spec().turret().pivot()));
         ivf.physics.math.Vec3 d = gun.rotation().rotate(ivf.physics.math.Vec3.Z).normalized();
         Vec3 from = new Vec3(o.x(), o.y(), o.z());
         Vec3 dir = new Vec3(d.x(), d.y(), d.z());
         if (mg) {
            double sp = 0.004;
            dir = dir.add(tracerRandom.nextGaussian() * sp, tracerRandom.nextGaussian() * sp, tracerRandom.nextGaussian() * sp).normalize();
         }

         castTracer(t, b.level(), from, dir, mg ? num(scene, "mgSpeed", 500.0) : num(scene, "tracerSpeed", 1100.0), b, !mg);
      }
   }

   private static Vec3 castTracer(FilmDirector.Take t, Level level, Vec3 from, Vec3 dir, double speed, Entity self, boolean white) {
      double reach = 1500.0;
      Vec3 to = from.add(dir.scale(reach));
      BlockHitResult hit = level.clip(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, null));
      double dist = hit.getType() == Type.MISS ? reach : hit.getLocation().distanceTo(from);

      for (FilmDirector.Actor other : t.actors.values()) {
         if (other.entity != null && other.entity != self) {
            Optional<Vec3> box = other.entity.getBoundingBox().clip(from, to);
            if (box.isPresent()) {
               dist = Math.min(dist, box.get().distanceTo(from));
            }
         }
      }

      if (flag(scene, "trace", false) && white) {
         note(
            String.format(
               Locale.ROOT,
               "tracer from %.0f %.0f %.0f flies %.0f m (%s)",
               from.x,
               from.y,
               from.z,
               dist,
               hit.getType() == Type.BLOCK ? "block " + level.getBlockState(hit.getBlockPos()).getBlock().getDescriptionId() + " at " + hit.getBlockPos().toShortString() : "no block"
            )
         );
      }

      shotTracers.add(new FilmDirector.FilmTracer(0.0, from, dir.scale(speed), true, dist / speed, white));
      return dist >= reach ? null : from.add(dir.scale(dist));
   }

   private static void fakeShot(FilmDirector.Take t, Bmp2Entity b, FilmDirector.Actor a) {
      ServerLevel level = (ServerLevel)b.level();
      Bmp2Weapons.Ammo ammo = Bmp2Weapons.Ammo.HE;
      if (b.spec().loads().stream().noneMatch(l -> l.startsWith("HE"))) {
         ammo = Bmp2Weapons.Ammo.HE;
      }

      PhysicsWorld world = b.assembly().owner().physics();
      BodyState hullPose = b.hullPose();
      ivf.physics.math.Vec3 m = hullPose.worldPoint(b.spec().turret().pivot());
      Vec3 from = new Vec3(m.x(), m.y() + 0.3, m.z());
      ivf.physics.math.Vec3 p = a.fakePoint;
      Vec3 to = new Vec3(
         p.x() + tracerRandom.nextGaussian() * a.fakeSpread,
         p.y() + tracerRandom.nextGaussian() * a.fakeSpread * 0.3,
         p.z() + tracerRandom.nextGaussian() * a.fakeSpread
      );
      Vec3 dir = to.subtract(from).normalize();
      from = from.add(dir.scale(3.2));
      double dist = to.distanceTo(from);
      double speed = num(scene, "tracerSpeed", 1100.0);
      if (flag(scene, "filmTracers", false)) {
         shotTracers.add(new FilmDirector.FilmTracer(0.0, from, dir.scale(speed), true, dist / speed, true));
      }

      particles(level, ParticleTypes.FLASH, from.x, from.y, from.z, 2, 0.0, 0.0, 0.0, 0.0);
      particles(
         level,
         ParticleTypes.EXPLOSION,
         from.x + dir.x * 0.6,
         from.y + dir.y * 0.6,
         from.z + dir.z * 0.6,
         1,
         0.0,
         0.0,
         0.0,
         0.0
      );

      for (int k = 0; k < 6; k++) {
         particles(
            level,
            ParticleTypes.FLAME,
            from.x + dir.x * k * 0.35,
            from.y + dir.y * k * 0.35,
            from.z + dir.z * k * 0.35,
            2,
            0.08,
            0.08,
            0.08,
            0.01
         );
      }

      particles(level, ParticleTypes.LARGE_SMOKE, from.x + dir.x, from.y, from.z + dir.z, 3, 0.25, 0.15, 0.25, 0.02);
      level.explode(null, to.x, to.y, to.z, (float)a.fakePower, false, ExplosionInteraction.NONE);
      particles(level, ParticleTypes.LARGE_SMOKE, to.x, to.y + 0.5, to.z, 5, 0.6, 0.4, 0.6, 0.02);
      level.playSound(null, from.x, from.y, from.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.5F, 1.8F);
   }

   private static void filmAim(ivf.physics.math.Vec3 point) {
      if (!filmAimTried) {
         filmAimTried = true;

         try {
            filmAimF = MountedWeapons.class.getField("filmAim");
         } catch (NoSuchFieldException var3) {
            note("no film aim in this IVF (build it with film_build.py)");
         }
      }

      if (filmAimF != null) {
         try {
            filmAimF.set(null, point);
         } catch (IllegalAccessException var2) {
         }
      }
   }

   private static double airTime(FilmDirector.Actor a, double time) {
      return time - num(a.def, "lag", 0.1);
   }

   private static void airPose() {
      if (!airPoseTried) {
         airPoseTried = true;
         Function<Object[], Object> pose = o -> {
            FilmDirector.Take t = take;
            Entity e = (Entity)o[0];
            WorldSnapshot w = (WorldSnapshot)o[1];
            if (t != null && t.ready && !done && e.level().isClientSide) {
               for (FilmDirector.Actor a : t.actors.values()) {
                  if (a.heliPose != null && a.entity != null && a.entity.getUUID().equals(e.getUUID()) && (a.def.has("fly") || a.orbitAt != null)) {
                     BodyState c = w.bodies().get((String)o[2]);
                     if (c == null) {
                        return w;
                     } else {
                        double at = airTime(a, stage == 5 ? (ticks - rollStart + (Double)o[3]) / 20.0 - t.preroll : -t.preroll);
                        ivf.physics.math.Vec3 to = heliCentre(a, at);
                        Quat turn = heliTurn(a, at).multiply(a.heliPose.get(a.heliRoot).rotation()).multiply(c.rotation().conjugate());
                        LinkedHashMap<String, BodyState> poses = new LinkedHashMap<>();
                        w.bodies()
                           .forEach(
                              (id, b) -> poses.put(
                                 id,
                                 new BodyState(
                                    to.add(turn.rotate(b.position().subtract(c.position()))),
                                    turn.multiply(b.rotation()),
                                    to.add(turn.rotate(b.centerOfMass().subtract(c.position()))),
                                    b.linearVelocity(),
                                    b.angularVelocity(),
                                    b.active()
                                 )
                              )
                           );
                        return new WorldSnapshot(w.worldId(), w.topologyRevision(), w.step(), w.time(), poses);
                     }
                  }
               }

               return w;
            } else {
               return w;
            }
         };

         try {
            ForgeAssemblyBinding.class.getField("filmPose").set(null, pose);
         } catch (ReflectiveOperationException var2) {
            note("no film pose in this IVF (snap171b.py)");
         }
      }
   }

   private static ivf.physics.math.Vec3 heliCentre(FilmDirector.Actor a, double time) {
      ivf.physics.math.Vec3 c = a.heliPose.get(a.heliRoot).position();
      if (a.def.has("fly")) {
         JsonArray f = a.def.getAsJsonArray("fly");
         double sway = num(a.def, "sway", 0.5);
         double seed = num(a.def, "seed", 0.0);
         return c.add(right.multiply(f.get(0).getAsDouble() * time))
            .add(forward.multiply(f.get(1).getAsDouble() * time))
            .add(new ivf.physics.math.Vec3(0.0, sway * Math.sin(time * 1.1 + seed) + (f.size() > 2 ? f.get(2).getAsDouble() * time : 0.0), 0.0));
      } else if (a.orbitAt == null) {
         return c;
      } else {
         double angle = Math.toRadians(num(a.def, "orbitSpeed", 8.0)) * time;
         ivf.physics.math.Vec3 p = a.orbitAt;
         return new ivf.physics.math.Vec3(p.x(), 0.0, p.z())
            .add(Quat.axisAngle(ivf.physics.math.Vec3.Y, angle).rotate(new ivf.physics.math.Vec3(c.x() - p.x(), 0.0, c.z() - p.z())))
            .add(new ivf.physics.math.Vec3(0.0, c.y() + 0.7 * Math.sin(time * 1.1), 0.0));
      }
   }

   private static Quat heliTurn(FilmDirector.Actor a, double time) {
      if (a.def.has("fly")) {
         Quat base = a.heliPose.get(a.heliRoot).rotation();
         double seed = num(a.def, "seed", 0.0);
         return Quat.axisAngle(
               base.rotate(ivf.physics.math.Vec3.X),
               Math.toRadians(num(a.def, "pitch", text(a.def, "kind", "").equals("su25") ? 0.0 : 6.0) + 0.7 * Math.sin(time * 0.9 + seed))
            )
            .multiply(Quat.axisAngle(base.rotate(ivf.physics.math.Vec3.Z), Math.toRadians(num(a.def, "bank", 0.0) + 1.6 * Math.sin(time * 0.8 + seed))));
      } else if (a.orbitAt == null) {
         return Quat.IDENTITY;
      } else {
         ivf.physics.math.Vec3 nose = a.heliPose.get(a.heliRoot).rotation().rotate(ivf.physics.math.Vec3.Z);
         return Quat.axisAngle(ivf.physics.math.Vec3.Y, Math.toRadians(num(a.def, "orbitSpeed", 8.0)) * time)
            .multiply(Quat.axisAngle(nose, Math.toRadians(num(a.def, "bank", 4.0) + 0.8 * Math.sin(time * 1.7))));
      }
   }

   private static Quat heliYaw(FilmDirector.Actor a, double time) {
      ivf.physics.math.Vec3 f = heliTurn(a, time).rotate(a.heliPose.get(a.heliRoot).rotation().rotate(ivf.physics.math.Vec3.Z));
      return Quat.axisAngle(ivf.physics.math.Vec3.Y, Math.atan2(f.x(), f.z()));
   }

   private static ivf.physics.math.Vec3 heliOffset(JsonObject def, double k) {
      ivf.physics.math.Vec3 off = def.has("offset") ? triple(def.get("offset")) : ivf.physics.math.Vec3.ZERO;
      if (def.has("offsetTo")) {
         off = off.lerp(triple(def.get("offsetTo")), k);
      }

      return new ivf.physics.math.Vec3(-off.x(), off.y(), off.z());
   }

   private static ivf.physics.math.Vec3 heliEye(FilmDirector.Actor a, double time) {
      return heliCentre(a, time).add(heliTurn(a, time).rotate(a.heliPose.get(a.heliRoot).rotation().rotate(Ah1zTss.SENSOR)));
   }

   private static ivf.physics.math.Vec3 fpvAt(FilmDirector.Take t, FilmDirector.Actor a, double time, Minecraft mc, float partial) {
      ivf.physics.math.Vec3 base = a.trackPoint;
      if (base == null) {
         String id = text(a.def, "target", "");
         FilmDirector.Actor to = t.actors.get(id);
         if (to == null) {
            return null;
         }

         if (mc != null) {
            FilmDirector.Pose pose = actor(mc, t, id, partial);
            if (pose == null) {
               return null;
            }

            base = ease("fpv-" + a.id, id, pose.position(), time, 0.25);
         } else {
            if (to.entity == null) {
               return null;
            }

            Vec3 p = to.gonePos != null ? to.gonePos : to.entity.position();
            base = new ivf.physics.math.Vec3(p.x, p.y, p.z);
         }
      }

      List<double[]> k = a.track;
      int n = k.size();
      double at = Mth.clamp(time, k.get(0)[0], k.get(n - 1)[0]);
      int i = 0;

      while (i < n - 2 && ((double[])k.get(i + 1))[0] <= at) {
         i++;
      }

      double[] p0 = k.get(i);
      double[] p1 = k.get(i + 1);
      double[] b = i > 0 ? k.get(i - 1) : p0;
      double[] c = i + 2 < n ? k.get(i + 2) : p1;
      double h = p1[0] - p0[0];
      double u = (at - p0[0]) / h;
      double u2 = u * u;
      double u3 = u2 * u;
      double[] o = new double[4];

      for (int q = 1; q < 4; q++) {
         double m0 = i > 0 ? (p1[q] - b[q]) / (p1[0] - b[0]) : (p1[q] - p0[q]) / h;
         double m1 = i + 2 < n ? (c[q] - p0[q]) / (c[0] - p0[0]) : (p1[q] - p0[q]) / h;
         o[q] = (2.0 * u3 - 3.0 * u2 + 1.0) * p0[q] + (u3 - 2.0 * u2 + u) * h * m0 + (-2.0 * u3 + 3.0 * u2) * p1[q] + (u3 - u2) * h * m1;
      }

      return base.add(sceneVector(new ivf.physics.math.Vec3(o[1], o[2], o[3])));
   }

   private static double[] fpvTurn(FilmDirector.Take t, FilmDirector.Actor a, double time, Minecraft mc, float partial) {
      ivf.physics.math.Vec3 p = fpvAt(t, a, time, mc, partial);
      if (p == null) {
         return null;
      } else {
         ivf.physics.math.Vec3 b = fpvAt(t, a, time - 0.1, mc, partial);
         ivf.physics.math.Vec3 f = fpvAt(t, a, time + 0.1, mc, partial);
         double end = a.track.get(a.track.size() - 1)[0];
         ivf.physics.math.Vec3 v = f.subtract(b);
         double[] last = a.track.get(a.track.size() - 1);
         double[] o = a.track.get(0);
         ivf.physics.math.Vec3 goal = fpvAt(t, a, end, mc, partial).subtract(p);
         double w = num(a.def, "watch", 0.55);
         double vl = Math.max(1.0E-6, v.length());
         double gl = goal.length();
         if (gl < 2.0) {
            w = 0.0;
         }

         ivf.physics.math.Vec3 d = v.multiply((1.0 - w) / vl).add(gl < 1.0E-6 ? ivf.physics.math.Vec3.ZERO : goal.multiply(w / gl));
         double yaw = Math.toDegrees(Math.atan2(-d.x(), d.z()));
         double pitch = -Math.toDegrees(Math.atan2(d.y(), Math.hypot(d.x(), d.z())));
         ivf.physics.math.Vec3 acc = f.add(b).subtract(p.multiply(2.0)).multiply(100.0);
         double r = Math.toRadians(yaw);
         double side = acc.x() * -Math.cos(r) + acc.z() * -Math.sin(r);
         return new double[]{yaw, pitch, Mth.clamp(Math.toDegrees(Math.atan(side / 9.8)) * num(a.def, "lean", 0.75), -55.0, 55.0)};
      }
   }

   private static Object field(Object o, String name) throws ReflectiveOperationException {
      Field f = fields.get(name);
      if (f == null) {
         f = o.getClass().getDeclaredField(name);
         f.setAccessible(true);
         fields.put(name, f);
      }

      return f.get(o);
   }

   private static void fpvLaunch(FilmDirector.Take t, FilmDirector.Actor a) {
      ServerLevel level = Minecraft.getInstance().getSingleplayerServer().overworld();
      ivf.physics.math.Vec3 p = fpvAt(t, a, t.serverTick / 20.0 - t.preroll, null, 1.0F);
      double[] turn = p == null ? null : fpvTurn(t, a, t.serverTick / 20.0 - t.preroll, null, 1.0F);
      if (turn == null) {
         note(a.id + ": no target");
         a.track = null;
      } else {
         try {
            String kind = text(a.def, "kind", "");
            Entity e = ((EntityType)ForgeRegistries.ENTITY_TYPES
                  .getValue(
                     new ResourceLocation(
                        text(a.def, "entity", kind.equals("shahed") ? "fullfud:shahed_136" : (kind.equals("geran5") ? "fullfud:geran5" : "fullfud:fpv_drone"))
                     )
                  ))
               .create(level);
            e.moveTo(p.x(), p.y(), p.z(), (float)turn[0], 0.0F);
            if (kind.equals("shahed") || kind.equals("geran5")) {
               e.getClass().getMethod("setTestHover", boolean.class).invoke(e, true);
               level.addFreshEntity(e);
               a.entity = e;
               a.netId = e.getId();
               return;
            }

            Object preset = Enum.valueOf((Class)Class.forName("com.fullfud.fullfud.common.entity.drone.DronePreset"), text(a.def, "preset", "STRIKE_7INCH"));
            e.getClass().getMethod("setDronePreset", preset.getClass()).invoke(e, preset);
            e.getClass().getMethod("setArmed", boolean.class).invoke(e, !flag(a.def, "safe", false));
            level.addFreshEntity(e);
            a.entity = e;
            a.netId = e.getId();
         } catch (RuntimeException | ReflectiveOperationException var8) {
            note(a.id + ": no drone " + var8);
            a.track = null;
         }
      }
   }

   private static void fpvAct(FilmDirector.Take t, FilmDirector.Actor a) {
      double time = t.serverTick / 20.0 - t.preroll;
      double end = a.track.get(a.track.size() - 1)[0];
      Entity e = a.entity;
      ivf.physics.math.Vec3 p = fpvAt(t, a, Math.min(time, end), null, 1.0F);
      double[] turn = fpvTurn(t, a, Math.min(time, end - 0.06), null, 1.0F);
      if (p != null && turn != null) {
         try {
            if (text(a.def, "kind", "").equals("geran5")) {
               Vec3 to = new Vec3(p.x(), p.y(), p.z());
               setField(e, "testHoverPos", to);
               e.setPos(to);
               e.setYRot((float)turn[0] - 180.0F);
               e.setXRot((float)turn[1]);
               setField(e, "bodyRoll", (float)(turn[2] * 0.6));
               if (time >= end && !a.struck) {
                  a.struck = true;
                  note(String.format(Locale.ROOT, "%s strikes at %.2f s", a.id, time));
                  e.getClass().getMethod("interceptedAt", Vec3.class).invoke(e, to);
                  fpvStruck(t, a);
               }

               return;
            }

            if (text(a.def, "kind", "").equals("shahed")) {
               Vec3 to = new Vec3(p.x(), p.y(), p.z());
               setField(e, "testHoverPos", to);
               e.setPos(to);
               setField(e, "bodyYaw", turn[0]);
               setField(e, "bodyPitch", turn[1]);
               setField(e, "bodyRoll", turn[2] * 0.6);
               e.setYRot((float)turn[0]);
               e.setXRot((float)turn[1]);
               if (time >= end && !a.struck) {
                  a.struck = true;
                  note(String.format(Locale.ROOT, "%s strikes at %.2f s", a.id, time));
                  e.getClass().getMethod("interceptedAt", Vec3.class, boolean.class).invoke(e, to, true);
                  fpvStruck(t, a);
               }

               return;
            }

            ((Quaternionf)field(e, "qRotation"))
               .identity()
               .rotateYXZ((float)Math.toRadians(-turn[0]), (float)Math.toRadians(turn[1] + num(a.def, "uptilt", 22.0)), (float)Math.toRadians(turn[2]));
            setField(e, "physicsInitialized", true);
            setField(e, "linearVelocity", Vec3.ZERO);
            setField(e, "targetThrottle", (float)num(a.def, "throttle", 0.6));
            Vec3 was = e.position();
            e.setDeltaMovement(Vec3.ZERO);
            e.setPos(p.x(), p.y(), p.z());
            e.setYRot((float)turn[0]);
            e.setXRot((float)turn[1]);
            if (time >= end && !a.struck) {
               a.struck = true;
               note(String.format(Locale.ROOT, "%s strikes at %.2f s", a.id, time));
               e.getClass().getMethod("setArmed", boolean.class).invoke(e, true);
               Method m = Class.forName("com.fullfud.fullfud.common.entity.FpvDroneImpact").getDeclaredMethod("destroyOnImpact", e.getClass(), Vec3.class);
               m.setAccessible(true);
               m.invoke(null, e, new Vec3(p.x(), p.y(), p.z()));
               fpvStruck(t, a);
            }
         } catch (RuntimeException | ReflectiveOperationException var11) {
            note(a.id + ": fpv " + var11);
            a.track = null;
         }
      }
   }

   private static void fuse(FilmDirector.Actor a, double seconds) {
      try {
         Field left = a.entity.getClass().getDeclaredField("cookOffTicks");
         left.setAccessible(true);
         left.setInt(a.entity, Math.max(2, (int)(seconds * 20.0)));
      } catch (ReflectiveOperationException var4) {
         note("no cook-off fuse: " + var4);
      }
   }

   private static void fpvStruck(FilmDirector.Take t, FilmDirector.Actor a) {
      FilmDirector.Actor to = a.def.get("target").isJsonArray() ? null : t.actors.get(text(a.def, "target", ""));
      if (to != null && to.entity != null && a.def.has("fuse")) {
         DamageSource src = to.entity.level().damageSources().explosion(null, null);
         if (to.entity instanceof Bmp2Entity b) {
            b.startCookOff(src);
         } else {
            if (!(to.entity instanceof HumveeEntity hv)) {
               return;
            }

            hv.startCookOff(src);
         }

         fuse(to, num(a.def, "fuse", 0.6));
         to.path = null;
         to.driving = true;
         to.gas = 0.0F;
         to.turn = 0.0F;
         to.brake = true;
         to.fireLeft = 0;
      }
   }

   private static FilmDirector.View fpvView(Minecraft mc, FilmDirector.Take t, FilmDirector.Shot shot, String id, double time, float partial) {
      FilmDirector.Actor a = t.actors.get(id);
      if (a != null && a.track != null) {
         double end = a.track.get(a.track.size() - 1)[0];
         signalLost = time >= end - 0.02;
         double at = Math.min(time, end - 0.03);
         ivf.physics.math.Vec3 p = fpvAt(t, a, at, mc, partial);
         double[] q = fpvTurn(t, a, at, mc, partial);
         if (p != null && q != null) {
            double j = num(shot.def, "jitter", 1.0);
            FilmDirector.View v = new FilmDirector.View(
               p.add(new ivf.physics.math.Vec3(0.0, 0.12, 0.0)),
               q[0] + j * (0.35 * Math.sin(5.1 * at) + 0.12 * Math.sin(17.3 * at)),
               q[1] + j * (0.3 * Math.sin(4.3 * at + 1.0) + 0.12 * Math.sin(21.7 * at)),
               q[2] + j * (0.9 * Math.sin(3.1 * at) + 0.25 * Math.sin(19.1 * at)),
               num(shot.def, "fov", 95.0)
            );
            a.lastNose = v;
            return v;
         } else {
            return a.lastNose;
         }
      } else {
         return null;
      }
   }

   private static double[] kicks(FilmDirector.Take t, JsonObject def, double time) {
      double up = 0.0;
      double roll = 0.0;
      FilmDirector.Actor a = def.has("kickOn") ? t.actors.get(text(def, "kickOn", "")) : null;
      if (a == null) {
         return new double[]{0.0, 0.0};
      } else {
         double size = num(def, "kick", 1.0);
         double tau = num(def, "kickFade", 0.16);

         for (double at : a.shotTimes) {
            double age = time - at - num(def, "kickLag", 0.08);
            if (!(age <= 0.0) && !(age > tau * 8.0)) {
               double rise = Math.min(1.0, age / 0.035);
               up += size * rise * Math.exp(-age / tau) * Math.cos(age * 9.0);
               roll += size * 0.45 * rise * Math.exp(-age / (tau * 1.3)) * Math.sin(age * 34.0);
            }
         }

         return new double[]{up, roll};
      }
   }

   static void povShot(Vec3 eye, Vec3 look) {
      FilmDirector.Take t = take;
      Minecraft mc = Minecraft.getInstance();
      if (t != null && mc.level != null) {
         Vec3 to = eye.add(look.scale(250.0));
         FilmDirector.Actor best = null;
         double near = 1.0E9;

         for (FilmDirector.Actor a : t.actors.values()) {
            if (a.netId >= 0 && flag(a.def, "mortal", false) && mc.level.getEntity(a.netId) instanceof LivingEntity e && e.isAlive()) {
               Optional<Vec3> at = e.getBoundingBox().inflate(0.12).clip(eye, to);
               if (at.isPresent() && at.get().distanceTo(eye) < near) {
                  near = at.get().distanceTo(eye);
                  best = a;
               }
            }
         }

         if (best != null) {
            best.povHits++;
         }
      }
   }

   @SubscribeEvent
   public static void names(RenderNameTagEvent event) {
      if (ENABLED && !done && stage >= 3) {
         event.setResult(Result.DENY);
      }
   }

   static ivf.physics.math.Vec3 where(String id, float partial) {
      FilmDirector.Take t = take;
      Minecraft mc = Minecraft.getInstance();
      if (t == null) {
         return null;
      } else {
         FilmDirector.Pose pose = actor(mc, t, id, partial);
         if (pose == null) {
            return null;
         } else {
            FilmDirector.Actor a = t.actors.get(id);
            return pose.position().add(new ivf.physics.math.Vec3(0.0, num(a.def, "aimAt", text(a.def, "kind", "").equals("soldier") ? 1.25 : 1.3), 0.0));
         }
      }
   }

   private static Su25Entity jet(FilmDirector.Actor a) {
      if (!(a.entity instanceof Su25Entity j)) {
         return null;
      } else {
         if (((ServerLevel)j.level()).getEntity(j.getUUID()) instanceof Su25Entity now && now != j) {
            j = now;
            a.entity = now;
            a.netId = now.getId();
         }

         if (j.isRemoved()) {
            return null;
         } else {
            Su25Assembly assembly = j.assembly();
            if (assembly == a.jetAssembly) {
               return j;
            } else {
               if (a.jetAssembly != null) {
                  note(a.id + ": its physics were made again");
               }

               a.jetAssembly = assembly;
               a.heliBodies = assembly.bodies();
               setField(j, "controls", new Su25Controls(0.0, 0.0, 0.0, 0.9, 0.9, true, 0.0, false, false, 0.0, 0.0));
               assembly.aircraft().airframe().startEngines(0.8);
               if (a.def.has("stores")) {
                  try {
                     StoreType store = (StoreType)StoreCatalog.class.getField(text(a.def, "stores", "B_8M1")).get(null);

                     for (int i = 1; i < 9; i++) {
                        try {
                           if (j.loadout().slot(i).empty()) {
                              j.hang(i, Loadout.Slot.full(store));
                           }
                        } catch (RuntimeException var6) {
                           note(a.id + ": station " + i + ": " + var6.getMessage());
                        }
                     }

                     j.weapons().select(store);
                     j.weapons().mode(ReleaseMode.valueOf(text(a.def, "mode", "SALVO")));
                  } catch (ReflectiveOperationException var7) {
                     note(a.id + ": " + var7);
                  }
               }

               j.weapons().hold(a.hold.equals("gun"), a.hold.equals("rockets"));
               return j;
            }
         }
      }
   }

   private static void stowGear(FilmDirector.Actor a) {
      for (GearLegSpec leg : Su25Gear.legs()) {
         String part = "/gear/" + leg.name() + "/";
         BodyState strut = null;

         for (int i = 0; i < a.heliBodies.size(); i++) {
            if (a.heliBodies.get(i).id().endsWith(part + "strut")) {
               strut = a.heliPose.get(i);
            }
         }

         if (strut != null) {
            ivf.physics.math.Vec3 pivot = strut.position();
            Quat up = Quat.axisAngle(strut.rotation().rotate(leg.retractAxis()), leg.stowedAngle());

            for (int ix = 0; ix < a.heliBodies.size(); ix++) {
               if (a.heliBodies.get(ix).id().contains(part)) {
                  BodyState b = a.heliPose.get(ix);
                  a.heliPose
                     .set(
                        ix,
                        new BodyState(
                           pivot.add(up.rotate(b.position().subtract(pivot))),
                           up.multiply(b.rotation()),
                           pivot.add(up.rotate(b.centerOfMass().subtract(pivot))),
                           b.linearVelocity(),
                           b.angularVelocity(),
                           b.active()
                        )
                     );
               }
            }
         }
      }
   }

   private static ivf.physics.math.Vec3 airHold(FilmDirector.Take t, FilmDirector.Actor a, PhysicsWorld world) {
      double at = t.serverTick / 20.0 - t.preroll;
      ivf.physics.math.Vec3 here = heliCentre(a, at);
      Quat turned = heliTurn(a, at);
      ivf.physics.math.Vec3 c0 = a.heliPose.get(a.heliRoot).position();
      ivf.physics.math.Vec3 speed = heliCentre(a, at + 0.05).subtract(here).multiply(20.0);

      for (int i = 0; i < a.heliBodies.size(); i++) {
         BodyState s = a.heliPose.get(i);
         world.restoreLoosePose(
            a.heliBodies.get(i),
            new BodyState(
               here.add(turned.rotate(s.position().subtract(c0))),
               turned.multiply(s.rotation()),
               here.add(turned.rotate(s.centerOfMass().subtract(c0))),
               speed,
               ivf.physics.math.Vec3.ZERO,
               true
            )
         );
      }

      return here;
   }

   private static void heliAct(FilmDirector.Take t, FilmDirector.Actor a, Ah1zEntity h) {
      PhysicsWorld world = h.assembly().owner().physics();
      double at = t.serverTick / 20.0 - t.preroll;
      ivf.physics.math.Vec3 here = heliCentre(a, at);
      Quat turned = heliTurn(a, at);
      ivf.physics.math.Vec3 c0 = a.heliPose.get(a.heliRoot).position();
      ivf.physics.math.Vec3 speed = heliCentre(a, at + 0.05).subtract(here).multiply(20.0);
      ivf.physics.math.Vec3 spin = a.orbitAt == null
         ? ivf.physics.math.Vec3.ZERO
         : new ivf.physics.math.Vec3(0.0, Math.toRadians(num(a.def, "orbitSpeed", 8.0)), 0.0);

      for (int i = 0; i < a.heliBodies.size(); i++) {
         BodyState s = a.heliPose.get(i);
         world.restoreLoosePose(
            a.heliBodies.get(i),
            new BodyState(
               here.add(turned.rotate(s.position().subtract(c0))),
               turned.multiply(s.rotation()),
               here.add(turned.rotate(s.centerOfMass().subtract(c0))),
               speed,
               spin,
               true
            )
         );
      }

      if (a.gunner != null && h.crewMember(1) == null) {
         a.gunner.stopRiding();
         boolean back = h.mount(a.gunner, 1);
         if (t.serverTick % 20 == 0) {
            note(a.id + ": the gunner was out, seated again " + back);
         }
      }

      FilmDirector.Actor target = a.gunActor == null ? null : t.actors.get(a.gunActor);
      if (target != null && target.entity != null && h.crewMember(1) instanceof ServerPlayer p) {
         Vec3 var34 = target.entity.getBoundingBox().getCenter();
         double step = num(a.def, "slew", 16.0) / 20.0;
         a.sightWas = a.sightPoint;
         if (a.sightPoint == null) {
            a.sightPoint = var34;
         } else {
            Vec3 d = var34.subtract(a.sightPoint);
            a.sightPoint = d.length() <= step ? var34 : a.sightPoint.add(d.normalize().scale(step));
         }

         Vec3 c = a.sightPoint;
         boolean onTarget = c.distanceTo(var34) < 2.5;
         BodyState root = world.state(h.assembly().fuselage());
         ivf.physics.math.Vec3 eye = root.worldPoint(Ah1zTss.SENSOR);
         double[] angles = Ah1zTss.worldAngles(new ivf.physics.math.Vec3(c.x, c.y, c.z).subtract(eye));
         boolean fire = onTarget && a.gunTicks > 0 && !target.entity.isRemoved() && !(target.entity instanceof LivingEntity l && !l.isAlive());
         if (fire) {
            a.gunTicks--;
         }

         boolean missile = a.heliWeapon != 0;
         boolean press = fire && (!missile || t.serverTick % 4 < 2);
         double spread = num(a.def, "spread", 0.0);
         if (fire && !missile && spread > 0.0) {
            Random r = new Random(a.heliSequence * 7919L);
            angles[0] += r.nextGaussian() * spread;
            angles[1] += r.nextGaussian() * spread * 0.8;
         }

         if (fire && !missile && a.gunTicks == 0 && flag(a.def, "cookOff", true)) {
            DamageSource src = h.level().damageSources().explosion(null, null);
            if (target.entity instanceof Bmp2Entity b) {
               b.startCookOff(src);
            } else if (target.entity instanceof HumveeEntity hv) {
               hv.startCookOff(src);
            }

            try {
               Field left = target.entity.getClass().getDeclaredField("cookOffTicks");
               left.setAccessible(true);
               left.setInt(target.entity, Math.max(2, (int)(num(a.def, "fuse", 0.6) * 20.0)));
            } catch (ReflectiveOperationException var30) {
               note("no cook-off fuse: " + var30);
            }

            target.path = null;
            target.driving = true;
            target.gas = 0.0F;
            target.turn = 0.0F;
            target.brake = true;
         }

         if (a.heliFired < 0) {
            h.weapons().gunFired();
         }

         a.heliFired = h.weapons().gunFired();
         h.weapons()
            .input(
               p,
               new Ah1zWeaponNetwork.Input(
                  h.getId(),
                  a.heliSequence++,
                  (float)Mth.wrapDegrees(angles[0]),
                  (float)Mth.clamp(angles[1], -89.0, 89.0),
                  a.heliWeapon,
                  true,
                  press,
                  false,
                  missile,
                  true
               )
            );
         if (fire && a.gunTicks % 10 == 0) {
            note(String.format(Locale.ROOT, "%s: M197 on %s, refusal %d, rounds fired %d", a.id, a.gunActor, h.weapons().refusal(), h.weapons().gunFired()));
         }
      }
   }

   private static void flirReticle(GuiGraphics g, int w, int h) {
      int cx = w / 2;
      int cy = h / 2;
      int c = -252381964;
      int gap = Math.max(5, h / 55);
      int ax = w / 7;
      int ay = h / 5;
      int t = Math.max(3, h / 60);
      g.fill(cx - ax, cy, cx - gap, cy + 1, c);
      g.fill(cx + gap, cy, cx + ax, cy + 1, c);
      g.fill(cx, cy - ay, cx + 1, cy - gap, c);
      g.fill(cx, cy + gap, cx + 1, cy + ay, c);
      g.fill(cx - ax, cy - t, cx - ax + 1, cy + t + 1, c);
      g.fill(cx + ax, cy - t, cx + ax + 1, cy + t + 1, c);
      g.fill(cx - t, cy - ay, cx + t + 1, cy - ay + 1, c);
      g.fill(cx - t, cy + ay, cx + t + 1, cy + ay + 1, c);
      Font f = Minecraft.getInstance().font;
      FilmDirector.View v = lastView;
      double yaw = v == null ? 0.0 : v.yaw();
      int heading = Math.floorMod((int)Math.round(yaw + 180.0), 360);

      for (int d = 0; d < 360; d += 10) {
         double off = Mth.wrapDegrees(d - (yaw + 180.0));
         if (!(Math.abs(off) > 75.0)) {
            int x = cx + (int)Math.round(off * w / 400.0);
            g.fill(x, h / 9, x + 1, h / 9 + (d % 30 == 0 ? 7 : 3), c);
            if (d % 30 == 0 && Math.abs(off) > 14.0) {
               String n = d == 0 ? "N" : (d == 90 ? "E" : (d == 180 ? "S" : (d == 270 ? "W" : String.valueOf(d / 10))));
               g.drawString(f, n, x - f.width(n) / 2, h / 9 - 11, c, false);
            }
         }
      }

      String hd = String.format(Locale.ROOT, "%03d", heading);
      g.drawString(f, hd, cx - f.width(hd) / 2, h / 9 - 11, c, false);
      g.fill(cx, h / 9 + 9, cx + 2, h / 9 + 16, c);
      int sec = Math.max(0, (ticks - rollStart) / 20);
      g.drawString(f, "TADS", w / 12, h / 14, c, false);
      g.drawString(f, String.format(Locale.ROOT, "14:59:%02d Z", (34 + sec) % 60), w / 12, h / 14 + 11, c, false);
      g.drawString(f, "FLIR", w / 7, h / 5, c, false);
      int rounds = 0;
      int range = 0;
      FilmDirector.Take t0 = take;
      if (t0 != null) {
         for (FilmDirector.Actor a : t0.actors.values()) {
            if (a.heliBodies != null) {
               rounds = Math.max(0, a.heliFired);
               Vec3 sp = a.sightPoint;
               if (sp != null && v != null) {
                  range = (int)new ivf.physics.math.Vec3(sp.x, sp.y, sp.z).subtract(v.position()).length();
               }
            }
         }
      }

      g.drawString(f, "TADS", w / 6, h - h / 9, c, false);
      g.drawString(f, "R " + range, w / 6 + 40, h - h / 9, c, false);
      g.drawString(f, "RECORDING", w / 6, h - h / 9 + 12, c, false);
      g.drawString(f, "ROUNDS " + (750 - rounds), cx + w / 7, h - h / 9 + 12, c, false);
      g.drawString(f, "T02", cx + w / 7, h - h / 9, c, false);
      int bx = w / 13;
      int by = h / 30;
      int y0 = h - h / 12;
      g.renderOutline(cx - bx, y0 - by, bx * 2, by * 2, c);
      g.renderOutline(cx - 7, y0 - 4, 14, 9, c);
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST,
      receiveCanceled = true
   )
   public static void mount(EntityMountEvent event) {
      if (ENABLED
         && event.isMounting()
         && (event.getEntityBeingMounted() instanceof Ah1zEntity || event.getEntityBeingMounted() instanceof Su25Entity)
         && event.getEntityMounting() instanceof ServerPlayer
         && event.isCanceled()) {
         note("mount was cancelled by the pack: allowed for the film");
         event.setCanceled(false);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void unhurt(LivingAttackEvent event) {
      if (ENABLED && event.getEntity() instanceof Player) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void undying(LivingDeathEvent event) {
      if (ENABLED && event.getEntity() instanceof Player p) {
         event.setCanceled(true);
         p.setHealth(p.getMaxHealth());
         if (!p.level().isClientSide) {
            note("the player was kept alive: " + event.getSource().getMsgId());
         }
      }
   }

   private static void tssView(Minecraft mc, boolean on) {
      try {
         Ah1zTssClient.class.getField("filmFlir").setBoolean(null, on);
         flirOn = on;
         if (on) {
            Field gain = Ah1zTssClient.class.getDeclaredField("gain");
            gain.setAccessible(true);
            gain.setInt(null, (int)num(scene, "flirGain", 0.0));
            Field level = Ah1zTssClient.class.getDeclaredField("level");
            level.setAccessible(true);
            level.setInt(null, (int)num(scene, "flirLevel", 0.0));
            Field image = Ah1zTssClient.class.getDeclaredField("image");
            image.setAccessible(true);
            image.set(null, flag(scene, "blackHot", false) ? Ah1zTss.Image.BLACK_HOT : Ah1zTss.Image.WHITE_HOT);
         }
      } catch (ReflectiveOperationException var5) {
         if (on) {
            note("no film FLIR in this IVF (build it with film_build.py)");
         }

         flirOn = false;
      }
   }

   private static double boreError(Bmp2Entity b, Bmp2Weapons.Ammo ammo, ivf.physics.math.Vec3 target) {
      try {
         if (boreErrorM == null) {
            boreErrorM = Bmp2Entity.class.getDeclaredMethod("boreError", Bmp2Weapons.Ammo.class, ivf.physics.math.Vec3.class);
            boreErrorM.setAccessible(true);
         }

         return (Double)boreErrorM.invoke(b, ammo, target);
      } catch (ReflectiveOperationException var4) {
         return 0.0;
      }
   }

   private static Vec3 at(FilmDirector.FilmTracer tr, double t) {
      return tr.muzzle().add(tr.velocity().scale(t)).add(0.0, -4.9 * t * t, 0.0);
   }

   private static double[] project(Vec3 p, Vec3 cam, Vec3 f, Vec3 up, Vec3 rt, double focal, float w, float h) {
      Vec3 d = p.subtract(cam);
      double z = d.dot(f);
      return z < 0.3 ? null : new double[]{w / 2.0F + d.dot(rt) / z * focal, h / 2.0F - d.dot(up) / z * focal};
   }

   private static void disc(BufferBuilder buf, double[] c, double r, int alpha) {
      for (int k = 0; k < 16; k++) {
         double a0 = k * Math.PI / 8.0;
         double a1 = (k + 1) * Math.PI / 8.0;
         buf.vertex(c[0], c[1], 0.0).color(255, 255, 255, alpha).endVertex();
         buf.vertex(c[0], c[1], 0.0).color(255, 255, 255, alpha).endVertex();
         buf.vertex(c[0] + Math.cos(a1) * r, c[1] + Math.sin(a1) * r, 0.0).color(255, 255, 255, 0).endVertex();
         buf.vertex(c[0] + Math.cos(a0) * r, c[1] + Math.sin(a0) * r, 0.0).color(255, 255, 255, 0).endVertex();
      }
   }

   private static void quad(BufferBuilder buf, double[] a, double[] b, double width, int r, int g, int bl, int alpha) {
      double dx = b[0] - a[0];
      double dy = b[1] - a[1];
      double len = Math.max(1.0E-6, Math.hypot(dx, dy));
      double nx = -dy / len * width / 2.0;
      double ny = dx / len * width / 2.0;
      if (len < width) {
         double k = (width - len) / 2.0 / len;
         a = new double[]{a[0] - dx * k, a[1] - dy * k};
         b = new double[]{b[0] + dx * k, b[1] + dy * k};
      }

      buf.vertex(a[0] + nx, a[1] + ny, 0.0).color(r, g, bl, alpha / 4).endVertex();
      buf.vertex(a[0] - nx, a[1] - ny, 0.0).color(r, g, bl, alpha / 4).endVertex();
      buf.vertex(b[0] - nx, b[1] - ny, 0.0).color(r, g, bl, alpha).endVertex();
      buf.vertex(b[0] + nx, b[1] + ny, 0.0).color(r, g, bl, alpha).endVertex();
   }

   public static void burst(double x, double y, double z) {
      FilmDirector.Take t = take;
      if (ENABLED && !done && t != null) {
         bursts.addLast(new double[]{x, y, z, t.serverTick});

         while (bursts.size() > 40) {
            bursts.pollFirst();
         }
      }
   }

   public static boolean steady() {
      return ENABLED && !done && take != null;
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void camera(ComputeCameraAngles event) {
      try {
         if (FilmPov.on() && take != null) {
            Vec3 eye = event.getCamera().getPosition();
            lastView = new FilmDirector.View(
               new ivf.physics.math.Vec3(eye.x, eye.y, eye.z),
               (double)event.getYaw(),
               (double)event.getPitch(),
               (double)event.getRoll(),
               povFov
            );
            lastPartial = (float)event.getPartialTick();
            return;
         }

         FilmDirector.View v = frameView((float)event.getPartialTick());
         if (v == null) {
            return;
         }

         event.setYaw((float)v.yaw());
         event.setPitch((float)v.pitch());
         event.setRoll((float)v.roll());
         ((CameraPositionAccess)event.getCamera()).ivfPosition(v.position().x(), v.position().y(), v.position().z());
         if (flirOn) {
            Camera c = event.getCamera();
            Quaternionf q = c.rotation().rotationYXZ((float)Math.toRadians(-v.yaw()), (float)Math.toRadians(v.pitch()), 0.0F);
            c.getLookVector().set(0.0F, 0.0F, 1.0F).rotate(q);
            c.getUpVector().set(0.0F, 1.0F, 0.0F).rotate(q);
            c.getLeftVector().set(1.0F, 0.0F, 0.0F).rotate(q);
         }
      } catch (Throwable var4) {
         fail(Minecraft.getInstance(), var4);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void fov(ComputeFov event) {
      if (FilmPov.on()) {
         povFov = event.getFOV();
      } else {
         try {
            FilmDirector.View v = frameView((float)event.getPartialTick());
            if (v != null) {
               event.setFOV(v.fov());
            }
         } catch (Throwable var2) {
            fail(Minecraft.getInstance(), var2);
         }
      }
   }

   @SubscribeEvent
   public static void loot(EntityJoinLevelEvent event) {
      if (ENABLED && !done && stage >= 3 && event.getEntity() instanceof ItemEntity) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void overlay(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre event) {
      if (ENABLED && !done && stage >= 3) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void gui(net.minecraftforge.client.event.RenderGuiEvent.Pre event) {
      if (ENABLED && !done && stage >= 3) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void hand(RenderHandEvent event) {
      if (ENABLED && !done && stage >= 3 && !FilmPov.on()) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void helper(Pre<?, ?> event) {
      FilmDirector.Take t = take;
      if (ENABLED && t != null) {
         if (stage >= 3) {
            event.getEntity().hurtTime = 0;
            event.getEntity().deathTime = 0;
         }

         UUID id = event.getEntity().getUUID();
         if (t.hidden.contains(id)) {
            event.setCanceled(true);
         } else if (event.getEntity() == Minecraft.getInstance().player && !FilmPov.on()) {
            event.setCanceled(true);
         } else {
            FilmDirector.Shot s = shown;
            FilmDirector.Actor a = s != null && s.def.has("hideCrew") ? t.actors.get(text(s.def, "hideCrew", "")) : null;
            if (a != null) {
               for (Entity man : a.crew) {
                  if (man.getUUID().equals(id)) {
                     event.setCanceled(true);
                     return;
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void rise(Pre<?, ?> event) {
      FilmDirector.Take t = take;
      LivingEntity e = event.getEntity();
      if (ENABLED && t != null) {
         for (FilmDirector.Actor a : t.actors.values()) {
            if (a.entity != null && a.entity.getUUID().equals(e.getUUID())) {
               if (e.getVehicle() == null) {
                  if (!a.shotTimes.isEmpty() && stage == 5 && e.isAlive()) {
                     double time = (ticks - rollStart + event.getPartialTick()) / 20.0 - t.preroll;
                     double push = 0.0;

                     for (double at : a.shotTimes) {
                        double age = time - at - 0.05;
                        if (age > 0.0 && age < 0.6) {
                           push += Math.min(1.0, age / 0.02) * Math.exp(-age / 0.07);
                        }
                     }

                     if (push < 0.01) {
                        return;
                     }

                     push = Math.min(1.6, push);
                     double r = Math.toRadians(e.yBodyRot);
                     double fx = -Math.sin(r);
                     double fz = Math.cos(r);
                     PoseStack ps = event.getPoseStack();
                     ps.pushPose();
                     ps.translate(-fx * 0.05 * push, 0.0, -fz * 0.05 * push);
                     ps.mulPose(new Quaternionf().rotateAxis((float)Math.toRadians(num(scene, "manKick", 2.4) * push), (float)(-fz), 0.0F, (float)fx));
                     RISEN.add(e);
                     return;
                  }

                  return;
               }

               if (a.def.has("rise")) {
                  event.getPoseStack().pushPose();
                  event.getPoseStack().translate(0.0, num(a.def, "rise", 0.0), 0.0);
                  RISEN.add(e);
               }

               return;
            }
         }
      }
   }

   @SubscribeEvent
   public static void risen(Post<?, ?> event) {
      if (RISEN.remove(event.getEntity())) {
         event.getPoseStack().popPose();
      }
   }

   private static void overlay(Minecraft mc) throws ReflectiveOperationException {
      FilmDirector.Take t = take;
      FilmDirector.Shot s = FilmPov.on() ? PLAIN : shown;
      if (t != null && s != null) {
         boolean flir = flag(s.def, "flir", false) && flirOn;
         if (flir) {
            Ah1zThermal.picture(null);
         }

         String kind = flir ? "flir" : text(s.def, "overlay", "");
         if (!kind.isEmpty() || !filmTracers.isEmpty()) {
            Window window = mc.getWindow();
            float w = (float)(window.getWidth() / window.getGuiScale());
            float h = (float)(window.getHeight() / window.getGuiScale());
            mc.getMainRenderTarget().bindWrite(true);
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0.0F, w, h, 0.0F, 1000.0F, 21000.0F), VertexSorting.ORTHOGRAPHIC_Z);
            PoseStack mv = RenderSystem.getModelViewStack();
            mv.pushPose();
            mv.setIdentity();
            mv.translate(0.0F, 0.0F, -11000.0F);
            RenderSystem.applyModelViewMatrix();
            RenderSystem.clear(256, Minecraft.ON_OSX);
            GuiGraphics g = new GuiGraphics(mc, mc.renderBuffers().bufferSource());

            try {
               drawTracers(mc, w, h);
               if (kind.equals("zu23")) {
                  Zu23Entity zu = zuOf(mc, t, text(s.def, "overlayActor", ""));
                  if (zu != null) {
                     FilmSights.zap23(g, zu, (int)w, (int)h);
                  }
               } else if (kind.equals("shahed")) {
                  shahedOsd(mc, g, t, s, (int)w, (int)h);
               } else if (kind.equals("fpv")) {
                  fpvOsd(mc, g, t, s, (int)w, (int)h);
               } else if (kind.equals("flir")) {
                  flirReticle(g, (int)w, (int)h);
               } else if (kind.equals("atgm")) {
                  AtgmScope.draw(g, (int)w, (int)h);
               } else if (kind.startsWith("scope:")) {
                  GunScope.film(g, kind.substring(6));
               }

               g.flush();
            } finally {
               mv.popPose();
               RenderSystem.applyModelViewMatrix();
            }
         }
      }
   }

   private static void fpvOsd(Minecraft mc, GuiGraphics g, FilmDirector.Take t, FilmDirector.Shot s, int w, int h) throws ReflectiveOperationException {
      FilmDirector.Actor a = t.actors.get(s.def.getAsJsonObject("pos").get("fpv").getAsString());
      if (a != null && a.track != null) {
         Entity e = a.netId < 0 ? null : mc.level.getEntity(a.netId);
         double time = (ticks - rollStart + lastPartial) / 20.0 - t.preroll;
         double end = a.track.get(a.track.size() - 1)[0];
         long frame = (long)Math.floor(time * 30.0);
         Random random = new Random(frame * 7919L + 31L);
         if (signalLost) {
            g.fill(0, 0, w, h, -16382458);

            for (int i = 0; i < 2600; i++) {
               int x = random.nextInt(w);
               int y = random.nextInt(h);
               int c = random.nextInt(170);
               g.fill(x, y, x + 1 + random.nextInt(9), y + 1, 0xFF000000 | c << 16 | c << 8 | c);
            }
         } else {
            if (e != null) {
               if (fpvOsd == null) {
                  for (Method m : Class.forName("com.fullfud.fullfud.client.FpvOsdHudRenderer").getDeclaredMethods()) {
                     if (m.getName().equals("render") && m.getParameterCount() == 8) {
                        m.setAccessible(true);
                        fpvOsd = m;
                     }
                  }
               }

               ivf.physics.math.Vec3 v = fpvAt(t, a, Math.min(time, end), mc, lastPartial);
               ivf.physics.math.Vec3 b = fpvAt(t, a, Math.min(time, end) - 0.1, mc, lastPartial);
               double speed = v != null && b != null ? v.subtract(b).length() * 10.0 : 0.0;
               if (fpvOsd != null) {
                  fpvOsd.invoke(null, g, mc, e, speed, speed * 3.6, num(s.def, "range", 1840.0) + time * speed * 0.4, 1.0F, (float)num(a.def, "throttle", 0.6));
               }

               g.flush();
            }

            double left = end - time;
            double bad = Mth.clamp(1.0 - left / 1.1, 0.0, 1.0) * 0.8 + 0.06;
            int lines = (int)(2.0 + bad * 26.0);

            for (int i = 0; i < lines; i++) {
               int y = random.nextInt(h);
               int c = 120 + random.nextInt(135);
               int x = random.nextInt(w);
               int l = w / 10 + random.nextInt(w / 2);
               g.fill(x, y, Math.min(w, x + l), y + 1, (int)(30.0 + 90.0 * bad * random.nextDouble()) << 24 | c << 16 | c << 8 | c);
            }

            if (random.nextDouble() < bad * 0.5) {
               int y = random.nextInt(h);
               g.fill(0, y, w, y + 2 + random.nextInt(h / 40 + 1), 954788072);
            }
         }
      }
   }

   private static void shahedOsd(Minecraft mc, GuiGraphics g, FilmDirector.Take t, FilmDirector.Shot s, int w, int h) throws ReflectiveOperationException {
      FilmDirector.Actor a = t.actors.get(s.def.getAsJsonObject("pos").get("nose").getAsString());
      Entity e = a != null && a.netId >= 0 ? mc.level.getEntity(a.netId) : null;
      if (e != null && !e.isRemoved() && !signalLost) {
         if (osd == null) {
            Class<?> renderer = Class.forName("com.fullfud.fullfud.client.ShahedOsdHudRenderer");
            osdStatus = Class.forName("com.fullfud.fullfud.core.network.packet.ShahedStatusPacket").getDeclaredConstructors()[0];

            for (Method m : renderer.getMethods()) {
               if (m.getName().equals("render") && m.getParameterCount() == 10) {
                  osd = m;
               }
            }

            if (osd == null) {
               throw new NoSuchMethodException("ShahedOsdHudRenderer.render");
            }
         }

         double vx = (e.getX() - e.xo) * 20.0;
         double vy = (e.getY() - e.yo) * 20.0;
         double vz = (e.getZ() - e.zo) * 20.0;
         double ground = Math.hypot(vx, vz) / 0.7;
         float thrust = 0.85F;

         try {
            thrust = (Float)e.getClass().getMethod("getThrust").invoke(e);
         } catch (ReflectiveOperationException var28) {
         }

         Object status = osdStatus.newInstance(
            e.getUUID(),
            e.getX(),
            e.getY(),
            e.getZ(),
            e.getYRot(),
            e.getXRot(),
            thrust,
            0.0F,
            false,
            (float)(Math.sqrt(vx * vx + vy * vy + vz * vz) / 0.7),
            (float)ground,
            (float)(vy / 0.7),
            0.0F,
            0.0F,
            (float)num(s.def, "fuel", 14.6),
            1.2F
         );
         int below = mc.level.getHeight(Types.MOTION_BLOCKING, Mth.floor(e.getX()), Mth.floor(e.getZ()));
         JsonArray at = a.def.getAsJsonArray("at");
         double sx = ox + right.x() * at.get(0).getAsDouble() + forward.x() * at.get(1).getAsDouble();
         double sz = oz + right.z() * at.get(0).getAsDouble() + forward.z() * at.get(1).getAsDouble();
         double range = num(s.def, "range", 41800.0) + Math.hypot(e.getX() - sx, e.getZ() - sz) / 0.7;
         double time = (ticks - rollStart) / 20.0 - t.preroll;
         osd.invoke(
            null,
            g,
            w,
            h,
            status,
            new Vec3(e.getX(), (e.getY() - below) / 0.7, e.getZ()),
            e.getYRot(),
            range,
            (long)(num(s.def, "clock", 2534.0) + time),
            text(s.def, "craft", "SH-136"),
            true
         );
      } else {
         g.fill(0, 0, w, h, -16448251);
         Random random = new Random(ticks * 7919L);

         for (int i = 0; i < 900; i++) {
            int x = random.nextInt(w);
            int y = random.nextInt(h);
            int c = random.nextInt(140);
            g.fill(x, y, x + 1 + random.nextInt(14), y + 1 + random.nextInt(2), 0xFF000000 | c << 16 | c << 8 | c);
         }

         g.pose().pushPose();
         g.pose().translate(w / 2.0F, h / 2.0F, 0.0F);
         g.pose().scale(2.0F, 2.0F, 1.0F);
         g.drawCenteredString(mc.font, text(s.def, "lostText", "NO SIGNAL"), 0, -4, -723730);
         g.pose().popPose();
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void frame(RenderTickEvent event) {
      if (ENABLED && !done) {
         Minecraft mc = Minecraft.getInstance();
         if (event.phase == Phase.START) {
            if (stage >= 4 && mc.screen != null && mc.level != null) {
               mc.setScreen(null);
            }

            if (FilmPov.on() && take != null && take.ready) {
               FilmPov.frame(mc, stage == 5 ? (ticks - rollStart + event.renderTickTime) / 20.0 - take.preroll : -take.preroll, event.renderTickTime);
            }
         } else {
            if (recording) {
               try {
                  overlay(mc);
               } catch (Throwable var4) {
                  if (!overlayFailed) {
                     overlayFailed = true;
                     var4.printStackTrace();
                     note("overlay failed: " + var4);
                  }
               }

               try {
                  capture.frame(mc.getMainRenderTarget());
               } catch (Throwable var3) {
                  fail(mc, var3);
               }
            }
         }
      }
   }

   private static void fail(Minecraft mc, Throwable e) {
      StringWriter trace = new StringWriter();
      e.printStackTrace(new PrintWriter(trace));
      e.printStackTrace();
      note("FAIL at stage " + stage + ": " + trace);
      finish(mc, "FAIL: " + e);
   }

   private static void finish(Minecraft mc, String result) {
      if (!done) {
         done = true;
         recording = false;
         if (locked) {
            unlock();
         }

         try {
            if (capture != null) {
               try {
                  capture.close();
               } catch (Throwable var5) {
               }
            }

            if (out != null) {
               synchronized (report) {
                  Files.write(out.resolve("report.txt"), report);
               }

               Files.writeString(out.resolve("result.txt"), result + "\n");
            }
         } catch (Exception var6) {
            var6.printStackTrace();
         }

         System.out.println("IVF FILM " + result);
         mc.stop();
      }
   }

   static {
      PLAIN.def = new JsonObject();
   }

   private static final class Actor {
      String id;
      JsonObject def;
      Entity entity;
      volatile int netId = -1;
      ArmorStand driver;
      ServerPlayer gunner;
      long sequence = 1L;
      volatile FilmDirector.Pose last;
      boolean driving;
      boolean brake;
      float gas;
      float turn;
      List<double[]> path;
      volatile double[] killedBy;
      int pathAt;
      int lieAt;
      double pathGas;
      double paceNow;
      ivf.physics.math.Vec3 aim;
      ivf.physics.math.Vec3 lay;
      String aimActor;
      Bmp2Weapons.Ammo ammo;
      int fireLeft;
      int fireEvery;
      int fireWait;
      LivingEntity gunBot;
      int gunAmmo = -1;
      final List<Entity> crew = new ArrayList<>();
      final List<ArmorStand> seats = new ArrayList<>();
      double lead = 1.0;
      double seatDrop = 0.55;
      double aimUp;
      double aimNoise;
      double leadWobble;
      double slew;
      boolean trigger;
      boolean reseated;
      boolean goneNoted;
      volatile FilmDirector.View lastNose;
      int holdFire;
      ivf.physics.math.Vec3 fireAt;
      ivf.physics.math.Vec3 fakePoint;
      int fakeLeft;
      int fakeEvery;
      int fakeWait;
      double fakeSpread;
      double fakePower;
      String shootActor;
      ivf.physics.math.Vec3 shootPoint;
      int shootLeft;
      int shootEvery;
      int shootWait;
      double spread = 1.5;
      List<BodyHandle> heliBodies;
      List<BodyState> heliPose;
      String gunActor;
      int gunTicks;
      long heliSequence = 1099511627776L;
      volatile Vec3 sightPoint;
      int heliFired = -1;
      int heliRoot;
      int heliWeapon;
      volatile Vec3 sightWas;
      volatile ivf.physics.math.Vec3 orbitAt;
      volatile Vec3 gonePos;
      final List<Double> shotTimes = new CopyOnWriteArrayList<>();
      String hold = "none";
      Object jetAssembly;
      volatile int povHits;
      List<double[]> track;
      ivf.physics.math.Vec3 trackPoint;
      volatile ivf.physics.math.Vec3 trackLast;
      boolean struck;
   }

   private static final class Cue {
      double at;
      JsonObject def;
      boolean fired;
   }

   private static final class Eased {
      String of;
      ivf.physics.math.Vec3 x;
      ivf.physics.math.Vec3 v = ivf.physics.math.Vec3.ZERO;
      ivf.physics.math.Vec3 jump = ivf.physics.math.Vec3.ZERO;
      double t;
      double jumpAt;
   }

   private record FilmTracer(double born, Vec3 muzzle, Vec3 velocity, boolean bright, double life, boolean white) {
   }

   private record Pose(ivf.physics.math.Vec3 position, Quat rotation) {
   }

   private static final class Shot {
      double at;
      double end;
      JsonObject def;
      ivf.physics.math.Vec3 fixed;
      ivf.physics.math.Vec3 from;
      ivf.physics.math.Vec3 to;
      ivf.physics.math.Vec3 centre;
      ivf.physics.math.Vec3 lookPoint;
      ivf.physics.math.Vec3 lookFrom;
   }

   private static final class Take {
      String name;
      double seconds;
      double preroll;
      JsonObject def;
      int serverTick;
      final Map<String, FilmDirector.Actor> actors = new LinkedHashMap<>();
      final List<FilmDirector.Cue> cues = new ArrayList<>();
      final List<FilmDirector.Shot> shots = new ArrayList<>();
      final Set<UUID> hidden = ConcurrentHashMap.newKeySet();
      final List<double[]> comets = new ArrayList<>();
      volatile boolean ready;
   }

   private record View(ivf.physics.math.Vec3 position, double yaw, double pitch, double roll, double fov) {
   }
}
