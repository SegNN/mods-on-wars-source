package ivf.forge.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.blaze3d.vertex.PoseStack;
import io.netty.buffer.Unpooled;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WeaponNetwork;
import ivf.humvee.GunLaying;
import ivf.humvee.HumveeTurretAim;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.scene.RenderAssembly;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.InputEvent.Key;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class GunnerControlAcceptance {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.gunnerControlSmoke");
   private static final List<String> FRAMES = new ArrayList<>(
      List.of("seconds,yaw,elevation,server_yaw,server_elevation,camera_direction_error,model_direction_error")
   );
   private static HumveeEntity vehicle;
   private static int phase;
   private static int ticks;
   private static int phaseTick;
   private static int previousHotbar;
   private static int rendered;
   private static int interpolated;
   private static int hiddenHands;
   private static boolean done;
   private static String failure;
   private static double settledYawError;
   private static double settledElevationError;
   private static final GunLaying.Lay LOCAL = new GunLaying.Lay();

   private GunnerControlAcceptance() {
   }

   private static void next(int value) {
      phase = value;
      phaseTick = ticks;
   }

   private static void scroll(double delta) {
      MouseScrollingEvent event = new MouseScrollingEvent(delta, false, false, false, 0.0, 0.0);
      MinecraftForge.EVENT_BUS.post(event);
      if (!event.isCanceled()) {
         throw new IllegalStateException("Gunner scroll fell through to vanilla hotbar");
      }
   }

   private static void number(int number) {
      int key = 49 + number - 1;
      KeyMapping.click(Type.KEYSYM.getOrCreate(key));
      MinecraftForge.EVENT_BUS.post(new Key(key, 0, 1, 0));
   }

   public static void verifyHands(Minecraft mc, boolean hidden) {
      if (ENABLED) {
         for (InteractionHand hand : InteractionHand.values()) {
            for (ItemStack item : List.of(ItemStack.EMPTY, new ItemStack(Items.STONE))) {
               RenderHandEvent event = new RenderHandEvent(hand, new PoseStack(), mc.renderBuffers().bufferSource(), 0, 0.0F, 0.0F, 0.0F, 0.0F, item);
               MinecraftForge.EVENT_BUS.post(event);
               if (event.isCanceled() != hidden) {
                  throw new IllegalStateException("Hand visibility differs from MTS gun camera, expected hidden=" + hidden);
               }
            }
         }

         for (HumanoidArm arm : HumanoidArm.values()) {
            RenderArmEvent event = new RenderArmEvent(new PoseStack(), mc.renderBuffers().bufferSource(), 0, mc.player, arm);
            MinecraftForge.EVENT_BUS.post(event);
            if (event.isCanceled() != hidden) {
               throw new IllegalStateException("Empty arm visibility differs from gun camera");
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST,
      receiveCanceled = true
   )
   public static void hand(RenderHandEvent event) {
      if (ENABLED && phase == 10 && !done) {
         if (!event.isCanceled()) {
            failure = "Native gunner hand render was not suppressed";
         } else {
            hiddenHands++;
         }
      }
   }

   private static double lookElevation(Minecraft mc) {
      if (!VehicleAim.mountLocal(mc.player, mc.player.getYRot(), mc.player.getXRot(), LOCAL)) {
         throw new IllegalStateException("The gun station has no mount frame (no first-person frame drawn)");
      } else {
         return LOCAL.elevation;
      }
   }

   public static void verifyLimits(Minecraft mc, HumveeEntity h) {
      if (ENABLED) {
         HumveeWeaponSystem.Spec spec = h.weaponSystem().spec(h.weaponSystem().installed());

         for (int i = 0; i < 100; i++) {
            mc.player.turn(0.0, 300.0);
         }

         if (Math.abs(lookElevation(mc) - spec.minElevation()) > 0.05) {
            throw new IllegalStateException("Native mouse pitch passed the lower stop: " + lookElevation(mc));
         } else {
            double low = lookElevation(mc);
            mc.player.turn(0.0, -6.666666666666667);
            if (Math.abs(lookElevation(mc) - low - 1.0) > 0.05) {
               throw new IllegalStateException("Lower stop retained hidden mouse travel: " + (lookElevation(mc) - low));
            } else {
               for (int i = 0; i < 100; i++) {
                  mc.player.turn(0.0, -300.0);
               }

               if (Math.abs(lookElevation(mc) - spec.maxElevation()) > 0.05) {
                  throw new IllegalStateException("Native mouse pitch passed the upper stop: " + lookElevation(mc));
               } else {
                  double high = lookElevation(mc);
                  mc.player.turn(0.0, 6.666666666666667);
                  if (Math.abs(high - lookElevation(mc) - 1.0) > 0.05) {
                     throw new IllegalStateException("Upper stop retained hidden mouse travel: " + (high - lookElevation(mc)));
                  } else {
                     float before = mc.player.getYRot();
                     mc.player.turn(2400.0, 0.0);
                     if (Math.abs(mc.player.getYRot() - before - 360.0F) > 0.01) {
                        throw new IllegalStateException("A large yaw input did not turn the look as on foot");
                     } else {
                        mc.player.setXRot(0.0F);
                        mc.player.setYRot(h.getYRot());
                        System.out
                           .println(
                              "IVF GUNNER LIMITS PASS "
                                 + h.variant()
                                 + " pitch="
                                 + spec.minElevation()
                                 + ".."
                                 + spec.maxElevation()
                                 + " yaw="
                                 + spec.minYaw()
                                 + ".."
                                 + spec.maxYaw()
                           );
                     }
                  }
               }
            }
         }
      }
   }

   public static boolean tick(Minecraft mc, HumveeEntity h) throws Exception {
      if (!ENABLED || done) {
         return true;
      } else if (failure != null) {
         throw new IllegalStateException(failure);
      } else {
         ticks++;
         vehicle = h;
         if (phase == 0) {
            previousHotbar = mc.player.getInventory().selected;
            mc.player.getInventory().selected = 7;
            mc.setScreen(null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            verifyHands(mc, true);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            verifyHands(mc, false);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            next(1);
         } else if (phase == 1 && ticks - phaseTick > 10) {
            scroll(-1.0);
            next(2);
         } else if (phase == 2 && h.weaponSnapshot().selected() == HumveeWeaponSystem.Weapon.SMOKE && ticks - phaseTick > 4) {
            verifyLimits(mc, h);
            scroll(1.0);
            next(3);
         } else if (phase == 3 && h.weaponSnapshot().selected() == HumveeWeaponSystem.Weapon.M2 && ticks - phaseTick > 4) {
            for (int i = 0; i < 4; i++) {
               scroll(-0.25);
            }

            next(4);
         } else if (phase == 4 && h.weaponSnapshot().selected() == HumveeWeaponSystem.Weapon.SMOKE && ticks - phaseTick > 4) {
            number(1);
            next(5);
         } else if (phase == 5 && h.weaponSnapshot().selected() == HumveeWeaponSystem.Weapon.M2 && ticks - phaseTick > 4) {
            number(2);
            next(6);
         } else if (phase == 6 && h.weaponSnapshot().selected() == HumveeWeaponSystem.Weapon.SMOKE && ticks - phaseTick > 4) {
            KeyMapping.click(Type.KEYSYM.getOrCreate(90));
            next(7);
         } else if (phase == 7 && mc.screen != null && mc.screen.getClass().getName().equals("ivf.forge.client.WeaponClient$Selector")) {
            mc.screen.mouseScrolled(0.0, 0.0, 1.0);
            mc.screen.keyPressed(50, 0, 0);
            next(8);
         } else if (phase == 8 && mc.screen == null && h.weaponSnapshot().selected() == HumveeWeaponSystem.Weapon.SMOKE && ticks - phaseTick > 4) {
            number(1);
            next(9);
         } else if (phase == 9 && h.weaponSnapshot().selected() == HumveeWeaponSystem.Weapon.M2 && ticks - phaseTick > 4) {
            mc.player.setYRot(h.getYRot() - 36.0F);
            mc.player.setXRot(-20.0F);
            next(10);
         } else if (phase == 10 && ticks - phaseTick > 60) {
            if (rendered < 20 || interpolated < 5 || hiddenHands < 20) {
               throw new IllegalStateException("Missing native camera/model/hand frames: " + rendered + " / " + interpolated + " / " + hiddenHands);
            }

            lookElevation(mc);
            HumveeWeaponSystem.Snapshot server = h.weaponSnapshot();
            settledYawError = Math.abs(HumveeTurretAim.wrap(server.yaw() - LOCAL.yaw));
            settledElevationError = Math.abs(server.elevation() - LOCAL.elevation);
            if (settledYawError > 0.5 || settledElevationError > 0.5) {
               throw new IllegalStateException(
                  "The server's gun did not settle on the look: " + server.yaw() + "/" + server.elevation() + " vs " + LOCAL.yaw + "/" + LOCAL.elevation
               );
            }

            mc.player.setYRot(h.getYRot());
            mc.player.setXRot(0.0F);
            next(11);
         } else if (phase == 11 && ticks - phaseTick > 30) {
            verifyAimPackets(h);
            Path path = Path.of(System.getProperty("ivf.armamentSmokeReport"));
            Files.createDirectories(path);
            Files.write(path.resolve("gunner-control-frames.csv"), FRAMES);
            Files.writeString(
               path.resolve("gunner-controls.txt"),
               String.format(
                  Locale.ROOT,
                  "PASS: wheel both directions, fractional scroll, direct 1/2 keys, Z selector wheel and number choice; authoritative selection packets; native lower/upper mouse stops in the mount frame and immediate reversal; unchanged hotbar; %d native camera/model frames (camera = the look, model = the laid gun), %d frames with the gun still catching up; %d native hidden hand events; empty/held main/off-hand and both arms hidden only in first-person gunner camera; ordinary/third-person hands retained. Server gun settled on the look within %.3f / %.3f degrees; aim-point control/state codec roundtrip.%n",
                  rendered,
                  interpolated,
                  hiddenHands,
                  settledYawError,
                  settledElevationError
               )
            );
            mc.player.getInventory().selected = previousHotbar;
            done = true;
            return true;
         }

         if (mc.player.getInventory().selected != 7) {
            throw new IllegalStateException("Mounted weapon input changed the hotbar");
         } else if (ticks > 390) {
            throw new IllegalStateException("Gunner control acceptance timeout phase=" + phase);
         } else {
            return false;
         }
      }
   }

   private static void verifyAimPackets(HumveeEntity h) {
      for (Vec3 target : Arrays.asList(null, new Vec3(1000000.0, 64.0, -1000000.0), new Vec3(-12.5, 70.25, 33.125))) {
         FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

         try {
            WeaponNetwork.Controls controls = new WeaponNetwork.Controls(h.getId(), 10L, HumveeWeaponSystem.Weapon.M2, -170.5, 10.0F, true, false, target);
            WeaponNetwork.encodeControls(controls, buffer);
            if (!controls.equals(WeaponNetwork.decodeControls(buffer))) {
               throw new IllegalStateException("Weapon controls lost the aim point " + target);
            }

            buffer.clear();
            HumveeWeaponSystem.Snapshot source = h.weaponSnapshot();
            HumveeWeaponSystem.Snapshot snapshot = new HumveeWeaponSystem.Snapshot(
               source.selected(),
               source.ammo(),
               source.reserve(),
               source.reloadTicks(),
               source.cooldownTicks(),
               -170.5F,
               source.elevation(),
               source.heat(),
               source.overheated(),
               source.shots(),
               source.installedAmmo(),
               source.installedReloadTicks()
            );
            WeaponNetwork.State state = new WeaponNetwork.State(h.getId(), h.getUUID(), 10L, snapshot, 549.5);
            WeaponNetwork.encodeState(state, buffer);
            if (!state.equals(WeaponNetwork.decodeState(buffer))) {
               throw new IllegalStateException("Weapon state lost rotation winding");
            }
         } finally {
            buffer.release();
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void rendered(Post event) {
      if (ENABLED && !done && phase == 10 && failure == null) {
         try {
            Minecraft mc = Minecraft.getInstance();
            HumveeEntity h = vehicle;
            HumveeTurretAim.Angles aim = WeaponAimClient.sample(h);
            RenderAssembly.Frame frame = VehicleWorld.get(mc.level).rendered(h, mc.getFrameTime());
            Camera camera = mc.gameRenderer.getMainCamera();
            float partial = event.getPartialTick();
            Vec3 look = VehicleAim.view(VehicleAim.lookYaw(mc.player, partial), VehicleAim.lookPitch(mc.player, partial)).rotate(Vec3.Z);
            Vector3f forward = camera.getLookVector();
            double cameraDirection = new Vec3(forward.x(), forward.y(), forward.z()).subtract(look).length();
            Quat rotation = HumveeWeaponSystem.aimRotation(aim.yaw(), aim.elevation());
            RenderAssembly.Binding binding = HumveeClient.assembly(h)
               .bindings()
               .stream()
               .filter(b -> b.animation() != null && b.model().meshes().get(b.mesh()).name().equals("m2"))
               .findFirst()
               .orElseThrow();
            RenderAssembly.LocalPose pose = binding.animation().sample(frame);
            double modelError = pose.rotation().rotate(Vec3.Z).subtract(rotation.rotate(Vec3.Z)).length();
            if (cameraDirection > 5.0E-4 || modelError > 1.0E-5) {
               throw new IllegalStateException("Camera is not the look, or the model is not the laid gun: " + cameraDirection + " / " + modelError);
            }

            HumveeWeaponSystem.Snapshot server = h.weaponSnapshot();
            rendered++;
            if (Math.abs(HumveeTurretAim.wrap(aim.yaw() - server.yaw())) > 0.001 || Math.abs(aim.elevation() - server.elevation()) > 0.001) {
               interpolated++;
            }

            FRAMES.add(
               String.format(
                  Locale.ROOT,
                  "%.9f,%.9f,%.9f,%.9f,%.9f,%.9f,%.9f",
                  WeaponRecoilClient.time(),
                  aim.yaw(),
                  aim.elevation(),
                  server.yaw(),
                  server.elevation(),
                  cameraDirection,
                  modelError
               )
            );
         } catch (Exception var17) {
            failure = var17.toString();
         }
      }
   }
}
