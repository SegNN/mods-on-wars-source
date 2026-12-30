package ivf.forge.client;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.InspectionNetwork;
import ivf.forge.vehicle.InspectionService;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeInspectionLayout;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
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
public final class InspectionClientSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.inspectionSmoke");
   private static int stage;
   private static int ticks;
   private static int since;
   private static int frames;
   private static UUID own;
   private static UUID enemy;
   private static UUID launcher;
   private static UUID bike;
   private static boolean done;
   private static CompletableFuture<Void> action;
   private static final List<Long> times = new ArrayList<>();
   private static int animationFrames;
   private static long lastAnimationFrame;
   private static String animationDirectory = "animation";

   private InspectionClientSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.inspectionReport"));
   }

   private static void next(int s) {
      stage = s;
      since = ticks;
      System.out.println("IVF INSPECTION stage=" + s);
   }

   private static void server(Consumer<MinecraftServer> operation) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> operation.accept(s), s);
   }

   private static HumveeEntity own() {
      return InspectionClient.live(own);
   }

   private static void look(ServerPlayer p, Vec3 position, Vec3 target) {
      Vec3 delta = target.subtract(position.add(new Vec3(0.0, p.getEyeHeight(), 0.0)));
      float yaw = (float)(-Math.toDegrees(Math.atan2(delta.x(), delta.z())));
      float pitch = (float)(-Math.toDegrees(Math.atan2(delta.y(), Math.hypot(delta.x(), delta.z()))));
      p.teleportTo(p.serverLevel(), position.x(), position.y(), position.z(), yaw, pitch);
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void tick(ClientTickEvent e) {
      if (ENABLED && !done && e.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (ticks > 2600 || stage > 0 && ticks - since > 300) {
               throw new IllegalStateException("Timeout " + stage + " screen=" + mc.screen);
            }

            if (stage == 3 && ticks - since > 5 && mc.screen != null && !(mc.screen instanceof InspectionScreen)) {
               throw new IllegalStateException("Unexpected inspection screen " + mc.screen);
            }

            mc.getToasts().clear();
            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(6);
               mc.options.simulationDistance().set(5);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF inspection acceptance", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-inspection-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(1114L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               next(1);
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               UUID id = mc.player.getUUID();
               server(
                  s -> {
                     ServerLevel level = s.overworld();

                     for (int x = -3; x <= 3; x++) {
                        for (int z = -3; z <= 4; z++) {
                           level.getChunk(x, z);
                        }
                     }

                     int ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                     level.setDayTime(6000L);
                     HumveeEntity v = HumveeEntity.spawn(level, 0.0, ground + 0.036283750000000003 + 0.04, 8.0, 0.0F, HumveeVariant.M1114_M2, HumveeLivery.SAND);
                     own = v.getUUID();
                     v.damagePart(HumveeDamage.Part.LEFT_FRONT, 10000.0, level.damageSources().generic());
                     v.damagePart(HumveeDamage.Part.ENGINE, 900.0, level.damageSources().generic());
                     v.damagePart(HumveeDamage.Part.HATCH2, 600.0, level.damageSources().generic());
                     HumveeEntity target = HumveeEntity.spawn(
                        level, 0.0, ground + 0.036283750000000003 + 0.04, 30.0, 0.0F, HumveeVariant.M1167_M2, HumveeLivery.GREEN
                     );
                     enemy = target.getUUID();
                     launcher = HumveeEntity.spawn(level, -8.0, ground + 0.036283750000000003 + 0.04, 8.0, 0.0F, HumveeVariant.M1046_TOW, HumveeLivery.GREEN)
                        .getUUID();

                     for (int seat : new int[]{0, 1, 4}) {
                        int seed = seat;

                        UUID skin;
                        do {
                           skin = new UUID(1114L, ++seed);
                        } while (!DefaultPlayerSkin.getSkinModelName(skin).equals(seat == 1 ? "slim" : "default"));

                        FakePlayer fake = FakePlayerFactory.get(level, new GameProfile(skin, "IVFSeat" + seat));
                        if (seat == 1) {
                           fake.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                           fake.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                           fake.setMainArm(HumanoidArm.LEFT);
                           fake.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
                        }

                        v.mount(fake, seat);
                     }

                     Map<Integer, CompoundTag> appearance = InspectionService.view(v).crew();
                     if (appearance.size() == 3 && appearance.get(4).getBoolean("Standing") && appearance.get(1).getBoolean("LeftHanded")) {
                        v.rig().input(HumveeRig.Input.parked());
                        ServerPlayer p = s.getPlayerList().getPlayer(id);
                        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)VehicleRegistry.WRENCH.get()));
                        p.getInventory().add(new ItemStack(Items.IRON_INGOT, 12));
                        BodyState root = VehicleWorld.get(level).root(v);
                        look(p, new Vec3(0.0, ground, 12.1), root.worldPoint(new Vec3(0.0, 1.0, 2.1)));
                     } else {
                        throw new IllegalStateException("Native crew appearance/pose missing");
                     }
                  }
               );
               next(2);
            } else if (stage == 2 && action.isDone() && ticks - since > 30 && own() != null) {
               mc.options.keyUse.setDown(true);
               next(3);
            } else if (stage == 3 && mc.screen instanceof InspectionScreen) {
               mc.options.keyUse.setDown(false);
               next(4);
            } else if (stage == 4 && ticks - since > 20) {
               if (!InspectionCrew.seenNormal || !InspectionCrew.seenSlim || !InspectionCrew.seenArmor || !InspectionCrew.seenStanding) {
                  throw new IllegalStateException("Native standard/slim/equipment/standing crew renderer was not exercised");
               }

               InspectionDepthAcceptance.verify(((InspectionScreen)mc.screen).data.crew(), output().resolve("crew-depth"));
               InspectionScreen screen = (InspectionScreen)mc.screen;
               capture("inspection", mc);
               screen.mouseDragged(0.0, 0.0, 0, 80.0, -20.0);
               screen.mouseScrolled(0.0, 0.0, 1.0);
               next(5);
            } else if (stage == 5 && ticks - since > 20) {
               capture("inspection-rotated", mc);
               mc.setScreen(null);
               UUID id = mc.player.getUUID();
               server(
                  s -> {
                     ServerPlayer p = s.getPlayerList().getPlayer(id);
                     HumveeEntity v = (HumveeEntity)s.overworld().getEntity(own);
                     BodyState root = VehicleWorld.get(v.level()).root(v);
                     Vec3 target = root.worldPoint(HumveeInspectionLayout.anchor(v.variant(), HumveeDamage.Part.LEFT_FRONT));
                     look(
                        p,
                        new Vec3(target.x() - 2.2, s.overworld().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)target.x(), (int)target.z()), target.z()),
                        target
                     );
                  }
               );
               next(6);
            } else if (stage == 6 && action.isDone() && ticks - since > 20) {
               mc.options.keyShift.setDown(true);
               mc.player.setShiftKeyDown(true);
               mc.options.keyUse.setDown(true);
               next(7);
            } else if (stage == 7 && ticks - since > 35) {
               capture("repair-progress", mc);
               next(8);
            } else if (stage == 8 && ticks - since > 160) {
               mc.options.keyUse.setDown(false);
               mc.options.keyShift.setDown(false);
               mc.player.setShiftKeyDown(false);
               if (own().damageState().broken(HumveeDamage.Part.LEFT_FRONT)) {
                  throw new IllegalStateException("Wheel not repaired through real hold input");
               }

               UUID id = mc.player.getUUID();
               server(
                  s -> {
                     ServerPlayer p = s.getPlayerList().getPlayer(id);
                     HumveeEntity v = (HumveeEntity)s.overworld().getEntity(own);
                     if (!v.damageState().broken(HumveeDamage.Part.LEFT_FRONT)
                        && v.rig()
                           .car()
                           .attached(v.rig().car().wheels().stream().filter(w -> w.definition().id().equals("left-front")).findFirst().orElseThrow())) {
                        HumveeEntity target = (HumveeEntity)s.overworld().getEntity(enemy);
                        BodyState root = VehicleWorld.get(target.level()).root(target);
                        look(p, new Vec3(6.0, p.getY() + 2.0, 36.0), root.worldPoint(new Vec3(0.0, 1.0, 0.0)));
                        MountedWeapons.testRound(
                           v, p, HumveeWeaponSystem.Weapon.M2, root.worldPoint(new Vec3(0.0, 0.9, 4.0)), root.rotation().rotate(new Vec3(0.0, 0.0, -460.0))
                        );
                     } else {
                        throw new IllegalStateException("Native wheel mount not restored");
                     }
                  }
               );
               next(9);
            } else if (stage == 9 && action.isDone() && ticks - since > 12) {
               if (InspectionClient.replay() == null || InspectionClient.replay().path().stream().noneMatch(p -> p.outcome() >= 0)) {
                  throw new IllegalStateException("Actual ballistic report missing");
               }

               capture("hit-replay", mc);
               next(10);
            } else if (stage == 10 && ticks - since > 35) {
               capture("hit-replay-end", mc);
               mc.options.keyUse.setDown(false);
               UUID id = mc.player.getUUID();
               server(s -> {
                  ServerPlayer p = s.getPlayerList().getPlayer(id);
                  HumveeEntity v = (HumveeEntity)s.overworld().getEntity(own);
                  BodyState root = VehicleWorld.get(v.level()).root(v);
                  look(p, new Vec3(0.0, s.overworld().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 12), 12.1), root.worldPoint(new Vec3(0.0, 1.0, 2.1)));
               });
               next(11);
            } else if (stage == 11 && action.isDone() && ticks - since > 20) {
               mc.options.keyUse.setDown(true);
               next(12);
            } else if (stage == 12 && mc.screen instanceof InspectionScreen) {
               mc.options.keyUse.setDown(false);
               next(13);
            } else if (stage == 13 && ticks - since > 15) {
               capture("inspection-repaired", mc);
               mc.setScreen(null);
               InspectionClient.clearReplay();
               animationFrames = 0;
               animationDirectory = "tow-animation";
               UUID id = mc.player.getUUID();
               server(
                  s -> {
                     ServerPlayer p = s.getPlayerList().getPlayer(id);
                     HumveeEntity target = (HumveeEntity)s.overworld().getEntity(enemy);
                     HumveeEntity source = (HumveeEntity)s.overworld().getEntity(launcher);
                     BodyState root = VehicleWorld.get(target.level()).root(target);
                     look(p, new Vec3(6.0, p.getY() + 2.0, 36.0), root.worldPoint(new Vec3(0.0, 1.0, 0.0)));
                     MountedWeapons.testRound(
                        source, p, HumveeWeaponSystem.Weapon.TOW, root.worldPoint(new Vec3(0.0, 0.9, 6.0)), root.rotation().rotate(new Vec3(0.0, 0.0, -65.0))
                     );
                  }
               );
               next(14);
            } else if (stage == 14 && action.isDone() && ticks - since > 20) {
               InspectionNetwork.Message report = InspectionClient.replay();
               if (report == null
                  || report.path().stream().noneMatch(p -> p.outcome() == 1)
                  || report.path().stream().noneMatch(p -> p.part() == HumveeDamage.Part.ENGINE.ordinal())) {
                  throw new IllegalStateException("TOW replay must contain actual penetration and engine hit");
               }

               capture("tow-hit-replay", mc);
               next(15);
            } else if (stage == 15 && ticks - since > 35) {
               capture("tow-hit-replay-end", mc);
               InspectionClient.clearReplay();
               animationFrames = 0;
               animationDirectory = "bike-animation";
               UUID id = mc.player.getUUID();
               server(
                  s -> {
                     ServerLevel level = s.overworld();
                     ServerPlayer p = s.getPlayerList().getPlayer(id);
                     HumveeEntity v = (HumveeEntity)level.getEntity(own);
                     HumveeEntity target = HumveeEntity.spawn(
                        level,
                        8.0,
                        level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 8, 30) + HumveeVariant.PITBIKE.rootGround() + 0.04,
                        30.0,
                        0.0F,
                        HumveeVariant.PITBIKE,
                        HumveeLivery.GREEN
                     );
                     bike = target.getUUID();
                     BodyState root = VehicleWorld.get(level).root(target);
                     look(p, new Vec3(14.0, p.getY() + 2.0, 36.0), root.worldPoint(new Vec3(0.0, 0.6, 0.0)));
                     MountedWeapons.testRound(
                        v, p, HumveeWeaponSystem.Weapon.M2, root.worldPoint(new Vec3(0.0, 0.6, 4.0)), root.rotation().rotate(new Vec3(0.0, 0.0, -460.0))
                     );
                  }
               );
               next(16);
            } else if (stage == 16 && action.isDone() && ticks - since > 12) {
               if (InspectionClient.replay() == null) {
                  throw new IllegalStateException("Pit bike M2 report missing");
               }

               capture("bike-hit-replay", mc);
               next(17);
            } else if (stage == 17 && ticks - since > 35) {
               capture("bike-hit-replay-end", mc);
               finish(
                  "PASS: real hold inspection, rotation/zoom, native wheel replacement, server M2 stop and TOW penetration/engine replays, live repaired scheme, M2 replay on a pit bike; warmed model pass median="
                     + median() / 1000000.0
                     + " ms; captures=10",
                  mc
               );
            }
         } catch (Throwable var4) {
            finish("FAIL: " + var4 + " stage=" + stage, mc);
         }
      }
   }

   @SubscribeEvent
   public static void render(RenderTickEvent e) {
      if (ENABLED && !done && e.phase == Phase.END) {
         if ((stage == 4 || stage == 5 || stage == 13) && ++frames > 12 && InspectionRenderer.lastRenderNanos > 0L) {
            times.add(InspectionRenderer.lastRenderNanos);
         }

         if ((stage == 9 || stage == 10 || stage == 14 || stage == 15 || stage == 16 || stage == 17)
            && InspectionClient.replay() != null
            && animationFrames < 50
            && System.nanoTime() - lastAnimationFrame >= 50000000L) {
            try {
               lastAnimationFrame = System.nanoTime();
               capture(String.format(Locale.ROOT, animationDirectory + "/frame-%04d", animationFrames++), Minecraft.getInstance());
            } catch (Exception var2) {
               finish("FAIL: animation capture " + var2, Minecraft.getInstance());
            }
         }
      }
   }

   private static long median() {
      times.sort(Long::compare);
      return times.isEmpty() ? 0L : times.get(times.size() / 2);
   }

   private static void capture(String name, Minecraft mc) throws IOException {
      Path path = output().resolve(name + ".png");
      Files.createDirectories(path.getParent());
      NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

      try {
         image.writeToFile(path);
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
   }

   private static void finish(String result, Minecraft mc) {
      done = true;
      mc.options.keyUse.setDown(false);
      mc.options.keyShift.setDown(false);

      try {
         Files.createDirectories(output());
         if (result.startsWith("FAIL")) {
            capture("failure", mc);
         }

         Files.writeString(output().resolve("result.txt"), result + "\n");
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF INSPECTION " + result);
      mc.stop();
   }
}
