package ivf.forge.client;

import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveePicker;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeSpec;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import ivf.physics.world.StepProfile;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.lwjgl.opengl.GL11C;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class VehicleInteractionSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.interactionSmoke");
   private static final boolean HITBOX_CHECK = Boolean.getBoolean("ivf.hitboxSmoke");
   private static long hitboxDraws;
   private static int ticks;
   private static int stage;
   private static int since;
   private static int index;
   private static UUID vehicleId;
   private static CompletableFuture<Void> action;
   private static BlockPos mined;
   private static volatile Vec3 aimedEye;
   private static boolean finished;
   private static long uploads;
   private static final int CYCLE_START = 8;
   private static final int CYCLE_END = 14;
   private static final int SEAT_CHECK = 14;
   private static final int FIST_CHECK = 15;
   private static final int WRENCH_CHECK = 16;
   private static final int PICKUP_CHECK = 17;
   private static final int CHECKS = 18;
   private static int closedBodies;
   private static int closedJoints;
   private static long lastCycleFrame;
   private static final List<Double> cycleFrames = new ArrayList<>();
   private static final List<String> results = new ArrayList<>();

   private VehicleInteractionSmoke() {
   }

   private static HumveeEntity vehicle(Minecraft mc) {
      if (mc.level != null && vehicleId != null) {
         for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof HumveeEntity h && h.getUUID().equals(vehicleId)) {
               return h;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent e) {
      if (ENABLED && !finished && e.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               for (String key : new String[]{"hint.ivf.open.door", "hint.ivf.sit", "hint.ivf.pickup", "item.ivf.wrench", "key.ivf.engine"}) {
                  if (!I18n.exists(key)) {
                     throw new IllegalStateException("Missing interaction/controls translation: " + key);
                  }
               }

               Files.createDirectories(Path.of(System.getProperty("ivf.interactionSmokeReport")).resolve("screenshots"));
               mc.options.renderDistance().set(4);
               mc.options.simulationDistance().set(5);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF interaction smoke", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-interaction-smoke-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(1167L, false, false),
                     a -> ((WorldPreset)a.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               stage = 1;
               since = ticks;
            } else if (stage == 1 && mc.player != null && mc.level != null && mc.hasSingleplayerServer()) {
               IntegratedServer server = mc.getSingleplayerServer();
               UUID player = mc.player.getUUID();
               action = CompletableFuture.runAsync(() -> {
                  ServerLevel level = server.overworld();

                  for (int x = -2; x <= 2; x++) {
                     for (int z = -2; z <= 3; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  int ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  ServerPlayer p = server.getPlayerList().getPlayer(player);
                  p.teleportTo(level, 4.0, ground + 2, 8.0, 90.0F, 0.0F);
                  p.getAbilities().flying = true;
                  p.onUpdateAbilities();
                  level.setDayTime(6000L);
                  HumveeEntity h = HumveeEntity.spawn(level, 0.0, ground + 0.4, 8.0, 0.0F);
                  if (h == null) {
                     throw new IllegalStateException("Spawn");
                  } else {
                     vehicleId = h.getUUID();
                     PhysicsWorld world = VehicleWorld.get(level).physics();
                     h.rig();
                     closedBodies = world.simulatedBodyCount();
                     closedJoints = world.simulatedJointCount();
                     world.setStepProfiling(true);
                  }
               }, server);
               stage = 2;
               since = ticks;
            } else if (stage == 2 && action.isDone() && vehicle(mc) != null && vehicle(mc).poseBuffer.ready() && ticks - since > 100) {
               HumveeClient.assembly(vehicle(mc));
               uploads = ForgeModelResources.get().uploads();
               if (HITBOX_CHECK) {
                  BodyState root = VehicleWorld.get(mc.level).root(vehicle(mc));
                  Vec3 eye = root.worldPoint(new Vec3(6.0, 3.0, 6.0));
                  Vec3 target = root.worldPoint(new Vec3(0.0, 1.1, 0.0));
                  Vec3 direction = target.subtract(eye).normalized();
                  float yaw = (float)Math.toDegrees(Math.atan2(-direction.x(), direction.z()));
                  float pitch = (float)(-Math.toDegrees(Math.asin(direction.y())));
                  IntegratedServer server = mc.getSingleplayerServer();
                  UUID player = mc.player.getUUID();
                  double eyeHeight = mc.player.getEyeHeight();
                  action = CompletableFuture.runAsync(
                     () -> server.getPlayerList().getPlayer(player).teleportTo(server.overworld(), eye.x(), eye.y() - eyeHeight, eye.z(), yaw, pitch), server
                  );
                  mc.setScreen(null);
                  mc.getEntityRenderDispatcher().setRenderHitBoxes(false);
                  stage = 20;
               } else {
                  prepare(mc);
                  stage = 3;
               }

               since = ticks;
            } else if (stage == 20 && action.isDone() && ticks - since > 30) {
               if (VehicleHitboxes.smokeDraws() != 0L || VehicleHitboxes.smokeCompilations() != 0L) {
                  throw new IllegalStateException("F3+B disabled must not draw/compile debug geometry");
               }

               Screenshot.grab(Path.of(System.getProperty("ivf.interactionSmokeReport")).toFile(), "hitboxes-off.png", mc.getMainRenderTarget(), c -> {});
               mc.getEntityRenderDispatcher().setRenderHitBoxes(true);
               stage = 21;
               since = ticks;
            } else if (stage == 21 && ticks - since > 30) {
               if (VehicleHitboxes.smokeDraws() == 0L || VehicleHitboxes.smokeCompilations() != 1L) {
                  throw new IllegalStateException("F3+B hook did not draw cached regions");
               }

               Screenshot.grab(Path.of(System.getProperty("ivf.interactionSmokeReport")).toFile(), "hitboxes-on.png", mc.getMainRenderTarget(), c -> {});
               results.add("F3+B overview: off has zero debug work; on invokes exact-region renderer");
               prepare(mc);
               stage = 3;
               since = ticks;
            } else if (stage == 3 && action.isDone() && ticks - since > 12) {
               mc.setScreen(null);
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               checkAndClick(mc);
               stage = 4;
               since = ticks;
            } else if (stage == 4 && ticks - since > (cycling() ? (index % 2 == 0 ? 100 : 50) : 30)) {
               verify(mc);
               action = cycling() ? verifyServerDoor(mc) : CompletableFuture.completedFuture(null);
               stage = 5;
            } else if (stage == 5 && action.isDone()) {
               index++;
               if (index == 18) {
                  finish(mc, "PASS");
               } else {
                  prepare(mc);
                  stage = 3;
                  since = ticks;
               }
            }

            if (ticks > 1800) {
               throw new IllegalStateException("Timeout stage=" + stage + " check=" + index);
            }
         } catch (Throwable var12) {
            var12.printStackTrace();
            finish(mc, "FAIL " + var12);
         }
      }
   }

   private static boolean cycling() {
      return index >= 8 && index < 14;
   }

   @SubscribeEvent
   public static void rendered(Post e) {
      if (ENABLED && !finished && cycling()) {
         long now = System.nanoTime();
         if (lastCycleFrame != 0L) {
            cycleFrames.add((now - lastCycleFrame) / 1000000.0);
         }

         lastCycleFrame = now;
      } else {
         lastCycleFrame = 0L;
      }
   }

   private static void prepare(Minecraft mc) {
      if (HITBOX_CHECK) {
         mc.getEntityRenderDispatcher().setRenderHitBoxes(index % 2 == 1);
         hitboxDraws = VehicleHitboxes.smokeDraws();
      }

      IntegratedServer server = mc.getSingleplayerServer();
      UUID player = mc.player.getUUID();
      mc.options.keyShift.setDown(false);
      action = CompletableFuture.runAsync(
         () -> {
            ServerLevel level = server.overworld();
            ServerPlayer p = server.getPlayerList().getPlayer(player);
            p.stopRiding();
            HumveeEntity h = (HumveeEntity)level.getEntity(vehicleId);
            VehicleWorld manager = VehicleWorld.get(level);
            BodyState root = manager.root(h);
            Vec3 eye;
            Vec3 point;
            if (index == 0) {
               eye = root.worldPoint(new Vec3(2.0, 0.32, 0.0));
               point = root.worldPoint(new Vec3(0.0, -0.05, 0.0));
            } else if ((index < 1 || index > 7) && !cycling()) {
               if (index == 14) {
                  eye = root.worldPoint(new Vec3(-2.5, 1.3, HumveeSpec.SEATS.get(2).z()));
                  point = root.worldPoint(HumveeSpec.SEATS.get(2).add(new Vec3(0.0, 0.3, 0.0)));
               } else {
                  eye = root.worldPoint(new Vec3(0.0, 1.0, 4.0));
                  point = root.worldPoint(new Vec3(0.0, 1.0, 2.0));
               }
            } else {
               int panel = cycling() ? 0 : index - 1;
               HumveeRig.Door d = h.rig().doors().get(panel);
               BodyState pose = manager.physics().state(d.body());
               Vec3 source = panel >= 4
                  ? (panel == 4 ? new Vec3(0.0, 1.65, -2.45) : (panel == 5 ? new Vec3(0.0, 1.2, -2.63) : new Vec3(0.0, 2.27, 0.0)))
                  : new Vec3(panel != 1 && panel != 2 ? 1.3 : -1.3, 1.1, panel < 2 ? 0.55 : -0.55);
               Vec3 normal = panel >= 4 ? (panel < 6 ? new Vec3(0.0, 0.0, -1.0) : Vec3.Y) : new Vec3(panel != 1 && panel != 2 ? 1.0 : -1.0, 0.0, 0.0);
               point = pose.worldPoint(source.subtract(d.spec().pivot()));
               eye = point.add(pose.rotation().rotate(normal).multiply(panel == 6 ? 2.0 : 1.0));
            }

            Vec3 direction = point.subtract(eye).normalized();
            float yaw = (float)Math.toDegrees(Math.atan2(-direction.x(), direction.z()));
            float pitch = (float)(-Math.toDegrees(Math.asin(direction.y())));
            aimedEye = eye;
            p.teleportTo(level, eye.x(), eye.y() - p.getEyeHeight(), eye.z(), yaw, pitch);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            Inventory var10000 = p.getInventory();
            ItemStack var10002 = index >= 16 ? new ItemStack((ItemLike)VehicleRegistry.WRENCH.get()) : ItemStack.EMPTY;
            var10000.setItem(p.getInventory().selected, var10002);
            p.inventoryMenu.broadcastChanges();
            p.setShiftKeyDown(false);
         },
         server
      );
   }

   private static void checkAndClick(Minecraft mc) {
      HumveeEntity h = vehicle(mc);
      mc.gameRenderer.pick(1.0F);
      VehiclePicking.Selection selected = VehiclePicking.selected();
      if (index == 0) {
         if (mc.hitResult.getType() != Type.BLOCK || selected != null) {
            throw new IllegalStateException("Ground ray intercepted by tracking envelope: " + mc.hitResult + " " + selected);
         }

         BlockHitResult hit = (BlockHitResult)mc.hitResult;
         mined = hit.getBlockPos();
         if (!h.getBoundingBox().inflate(0.1).contains(hit.getLocation().add(0.0, 0.1, 0.0))) {
            throw new IllegalStateException("Ground test must actually be under the vehicle envelope");
         }

         mc.gameMode.startDestroyBlock(mined, hit.getDirection());
         results.add("ground under hull: vanilla block pick and mining");
      } else {
         if (!(mc.hitResult instanceof EntityHitResult hit) || hit.getEntity() != h || selected == null) {
            throw new IllegalStateException("Missing exact vehicle selection " + index + ": " + mc.hitResult);
         }

         if (index > 7 && !cycling()) {
            if (index == 14) {
               if (selected.hit().kind() != HumveePicker.Kind.SEAT || selected.hit().seat() != 2) {
                  throw new IllegalStateException("Wrong seat: " + selected);
               }

               mc.gameMode.interactAt(mc.player, h, hit, InteractionHand.MAIN_HAND);
               results.add("rear left seat: explicit click");
            } else {
               if (index >= 16 && !VehicleRegistry.isWrench(mc.player.getMainHandItem())) {
                  throw new IllegalStateException("Wrench inventory did not reach client");
               }

               mc.player.input.shiftKeyDown = index == 17;
               mc.player.setShiftKeyDown(index == 17);
               mc.gameMode.attack(mc.player, h);
               results.add(
                  index == 15
                     ? "creative fist leaves vehicle intact"
                     : (index == 16 ? "wrench without sneak leaves vehicle intact" : "sneaking wrench picks up hull")
               );
            }
         } else {
            String panel = cycling() ? "hatch1" : HumveeSpec.PANELS.get(index - 1).mesh();
            if (selected.hit().kind() != HumveePicker.Kind.PANEL || !selected.hit().part().equals(panel)) {
               throw new IllegalStateException(
                  "Wrong panel at check "
                     + index
                     + " (want "
                     + panel
                     + "): "
                     + selected
                     + " aimed eye="
                     + aimedEye
                     + " eye="
                     + mc.player.getEyePosition(1.0F)
                     + " look="
                     + mc.player.getViewVector(1.0F)
               );
            }

            mc.player.input.shiftKeyDown = true;
            mc.player.setShiftKeyDown(true);
            mc.gameMode.interactAt(mc.player, h, hit, InteractionHand.MAIN_HAND);
            results.add("door/hatch " + panel + ": precise sneaking click, no boarding, check=" + index);
         }
      }

      Screenshot.grab(Path.of(System.getProperty("ivf.interactionSmokeReport")).toFile(), "selection-" + index + ".png", mc.getMainRenderTarget(), c -> {});
   }

   private static void verify(Minecraft mc) {
      if (HITBOX_CHECK && index != 17) {
         boolean enabled = index % 2 == 1;
         if (VehicleHitboxes.smokeDraws() > hitboxDraws != enabled) {
            throw new IllegalStateException("F3+B toggle mismatch at check " + index);
         }

         if (VehicleHitboxes.smokeCompilations() != 1L) {
            throw new IllegalStateException("Door animation recompiled debug geometry");
         }

         int error = GL11C.glGetError();
         if (error != 0) {
            throw new IllegalStateException("Debug lines GL error " + error);
         }

         results.add("F3+B " + (enabled ? "on" : "off") + ": check=" + index + ", interpolated outlines, one cached compilation, no GL errors");
      }

      HumveeEntity h = vehicle(mc);
      if (index == 17) {
         if (h != null) {
            throw new IllegalStateException("Wrench packet did not remove vehicle");
         } else {
            int count = mc.player
               .getInventory()
               .items
               .stream()
               .filter(s -> s.is((Item)VehicleRegistry.HUMVEE_ITEM.get()))
               .mapToInt(ItemStack::getCount)
               .sum();
            if (count != 1) {
               throw new IllegalStateException("Expected one returned vehicle item: " + count);
            }
         }
      } else if (h == null) {
         throw new IllegalStateException("Vehicle removed by ordinary interaction");
      } else if (index == 0 && !mc.level.getBlockState(mined).isAir()) {
         throw new IllegalStateException("Mining packet could not break the block underneath");
      } else {
         if (index >= 1 && index <= 7) {
            int expected = (1 << index) - 1;
            if (h.telemetry.doors() != expected || mc.player.getVehicle() != null) {
               throw new IllegalStateException("Panels must open independently without mounting: doors=" + h.telemetry.doors() + " expected=" + expected);
            }
         }

         if (cycling() && (h.telemetry.doors() != (index % 2 == 0 ? 126 : 127) || mc.player.getVehicle() != null)) {
            throw new IllegalStateException("Repeated door click did not toggle exactly hatch1: " + h.telemetry.doors());
         } else if (index == 14 && (mc.player.getVehicle() != h || h.seat(mc.player) != 2)) {
            throw new IllegalStateException("Client/server did not select rear left seat");
         } else if (index > 0 && ForgeModelResources.get().uploads() != uploads) {
            throw new IllegalStateException("Interaction rebuilt immutable GPU geometry");
         }
      }
   }

   private static CompletableFuture<Void> verifyServerDoor(Minecraft mc) {
      int check = index;
      IntegratedServer server = mc.getSingleplayerServer();
      return CompletableFuture.runAsync(
         () -> {
            HumveeEntity entity = (HumveeEntity)server.overworld().getEntity(vehicleId);
            HumveeRig rig = entity.rig();
            PhysicsWorld world = VehicleWorld.get(entity.level()).physics();
            HumveeRig.Door panel = rig.doors().get(0);
            boolean opened = check % 2 != 0;
            if (world.welded(panel.body()) != opened && rig.open("hatch1") == opened) {
               int added = opened ? 7 : 6;
               if (world.simulatedBodyCount() == closedBodies + added && world.simulatedJointCount() == closedJoints + added) {
                  double error = world.state(rig.car().chassis())
                     .worldPoint(panel.hinge().anchorA())
                     .subtract(world.state(panel.body()).worldPoint(panel.hinge().anchorB()))
                     .length();
                  if (error > 0.01) {
                     throw new IllegalStateException("Reopened door fell off its hinge: " + error);
                  } else if (opened && Math.abs(world.hingeAngle(panel.hinge().id()) - panel.spec().angle()) > 0.1) {
                     throw new IllegalStateException("Reopened door lost its motor/reference");
                  } else {
                     StepProfile profile = world.lastStepProfile().orElseThrow();
                     results.add(
                        "server door check="
                           + check
                           + " opened="
                           + opened
                           + " bodies="
                           + world.simulatedBodyCount()
                           + " joints="
                           + world.simulatedJointCount()
                           + " anchorErrorM="
                           + error
                           + " stepMs="
                           + profile.elapsedNanos() / 1000000.0
                           + " microsteps="
                           + profile.microsteps()
                     );
                  }
               } else {
                  throw new IllegalStateException("Door cycles leaked active bodies or constraints");
               }
            } else {
               throw new IllegalStateException("Door did not restore/latch on server: check=" + check);
            }
         },
         server
      );
   }

   private static void finish(Minecraft mc, String result) {
      if (!finished) {
         finished = true;
         mc.options.keyShift.setDown(false);

         try {
            Path out = Path.of(System.getProperty("ivf.interactionSmokeReport"));
            Files.createDirectories(out);
            double[] sorted = cycleFrames.stream().mapToDouble(Double::doubleValue).sorted().toArray();
            String timing = sorted.length == 0
               ? ""
               : String.format(
                  Locale.ROOT,
                  "door cycle frames=%d meanMs=%.3f p99Ms=%.3f maxMs=%.3f over50Ms=%d",
                  sorted.length,
                  Arrays.stream(sorted).average().orElseThrow(),
                  sorted[Math.min(sorted.length - 1, (int)Math.ceil(sorted.length * 0.99) - 1)],
                  sorted[sorted.length - 1],
                  Arrays.stream(sorted).filter(v -> v > 50.0).count()
               );
            Files.writeString(out.resolve("result.txt"), result + "\n" + String.join("\n", results) + "\n" + timing + "\n");
         } catch (IOException var5) {
            throw new UncheckedIOException(var5);
         }

         System.out.println("IVF INTERACTION CLIENT SMOKE " + result);
         mc.stop();
      }
   }
}
