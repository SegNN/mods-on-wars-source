package ivf.forge.client;

import ivf.forge.ForgeCollisionScene;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.Jerrycan;
import ivf.forge.vehicle.VehicleCustomization;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class ShoveClient {
   static final double REACH = 4.5;
   static final double STUCK_MOVE = 0.35;
   static final double FREED = 1.5;
   static final double MAX_MASS = 8000.0;
   static final double CONE = 0.88;
   static final int STUCK_LEAN = 30;
   static final int REMEMBER = 300;
   static final int HOLD = 24;
   static final int COOLDOWN = 60;
   static final int SHOWN = 30;
   private static final long NEVER = -1000000000L;
   private static long tick;
   private static int leanId = -1;
   private static long leanStart;
   private static double lx;
   private static double ly;
   private static double lz;
   private static int stuckId = -1;
   private static long stuckAt;
   private static double sx;
   private static double sy;
   private static double sz;
   private static int targetId = -1;
   private static int hold;
   private static long shovedAt = -1000000000L;
   private static boolean suppress;
   static final int TAP = 6;
   private static int useId = -1;
   private static int useHold;
   private static EntityHitResult useHit;
   private static boolean useShoved;

   private ShoveClient() {
   }

   private static boolean still(HumveeEntity v) {
      double dx = v.getX() - v.xOld;
      double dy = v.getY() - v.yOld;
      double dz = v.getZ() - v.zOld;
      return dx * dx + dy * dy + dz * dz < 0.0025000000000000005;
   }

   private static boolean usesVehicle(ItemStack held) {
      return held.getItem() instanceof Jerrycan
         || VehicleCustomization.isPaintGun(held)
         || VehicleCustomization.kitOf(held).isPresent()
         || VehicleRegistry.isWrench(held)
         || VehicleRegistry.isTowRope(held);
   }

   @SubscribeEvent
   public static void use(InteractionKeyMappingTriggered event) {
      if (event.isUseItem()) {
         Minecraft mc = Minecraft.getInstance();
         LocalPlayer player = mc.player;
         if (useId >= 0) {
            event.setCanceled(true);
            event.setSwingHand(false);
         } else if (player != null && event.getHand() == InteractionHand.MAIN_HAND && !player.isPassenger() && !player.isSpectator() && mc.screen == null) {
            if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof HumveeEntity v) {
               if (shovable(v) && still(v) && !usesVehicle(player.getMainHandItem())) {
                  useId = v.getId();
                  useHold = 0;
                  useHit = hit;
                  useShoved = false;
                  event.setCanceled(true);
                  event.setSwingHand(false);
               }
            }
         }
      }
   }

   private static void useTick(Minecraft mc) {
      if (useId >= 0) {
         LocalPlayer player = mc.player;
         boolean down = mc.options.keyUse.isDown() && mc.screen == null;
         Entity e = mc.level.getEntity(useId);
         if (!down) {
            if (!useShoved && useHold < 6 && e instanceof HumveeEntity v && !v.isRemoved() && mc.gameMode != null) {
               InteractionResult r = mc.gameMode.interactAt(player, v, useHit, InteractionHand.MAIN_HAND);
               if (!r.consumesAction()) {
                  r = mc.gameMode.interact(player, v, InteractionHand.MAIN_HAND);
               }

               if (r.shouldSwing()) {
                  player.swing(InteractionHand.MAIN_HAND);
               }
            }

            useId = -1;
            useHit = null;
            useHold = 0;
         } else if (!(!useShoved && e instanceof HumveeEntity v) || !shovable(v) || !looksAt(mc, v)) {
            useHold = 0;
         } else if (tick - shovedAt >= 60L && ++useHold >= 24) {
            Vec3 look = player.getLookAngle();
            double x = look.x;
            double z = look.z;
            double h = Math.hypot(x, z);
            if (h < 0.3) {
               Vec3 c = v.getBoundingBox().getCenter();
               x = c.x - player.getX();
               z = c.z - player.getZ();
               h = Math.hypot(x, z);
            }

            if (h < 0.001) {
               useHold = 0;
            } else {
               VehicleNetwork.CHANNEL.sendToServer(new VehicleNetwork.Shove(useId, (float)(x / h), (float)(z / h)));
               shovedAt = tick;
               useShoved = true;
            }
         }
      }
   }

   private static boolean shovable(HumveeEntity v) {
      return !v.isRemoved() && v.getControllingPassenger() == null && v.variant().curbMass() <= 8000.0 && !v.isOverturned();
   }

   private static double far(HumveeEntity v, double x, double y, double z) {
      double dx = v.getX() - x;
      double dy = v.getY() - y;
      double dz = v.getZ() - z;
      return Math.sqrt(dx * dx + dy * dy + dz * dz);
   }

   private static void reset() {
      targetId = -1;
      stuckId = -1;
      leanId = -1;
      hold = 0;
      suppress = false;
   }

   static int[] state() {
      if (useId >= 0 && !useShoved && useHold >= 6) {
         return new int[]{useId, 2, Math.min(1000, useHold * 1000 / 24)};
      } else if (targetId < 0) {
         return tick - shovedAt < 30L ? new int[]{-1, 3, 1000} : new int[]{-1, 0, 0};
      } else if (tick - shovedAt < 30L) {
         return new int[]{targetId, 3, 1000};
      } else if (tick - shovedAt < 60L) {
         return new int[]{targetId, 4, (int)((tick - shovedAt) * 1000L / 60L)};
      } else {
         return hold > 0 ? new int[]{targetId, 2, Math.min(1000, hold * 1000 / 24)} : new int[]{targetId, 1, 0};
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         tick++;
         Minecraft mc = Minecraft.getInstance();
         LocalPlayer player = mc.player;
         if (player != null && mc.level != null) {
            useTick(mc);
         } else {
            useId = -1;
         }

         if (player != null && mc.level != null && FlipBackClient.external()) {
            VehicleWorld manager = VehicleWorld.find(mc.level);
            if (manager == null) {
               reset();
            } else {
               long now = mc.level.getGameTime();
               int leaned = ForgeCollisionScene.leanedVehicle;
               if (leaned < 0
                  || now - ForgeCollisionScene.leanedLast > 8L
                  || now < ForgeCollisionScene.leanedLast
                  || !(mc.level.getEntity(leaned) instanceof HumveeEntity v && manager.contains(v) && shovable(v))) {
                  leanId = -1;
               } else if (leaned == leanId && ForgeCollisionScene.leanedSince <= leanStart) {
                  if (far(v, lx, ly, lz) > 0.35) {
                     leanStart = now;
                     lx = v.getX();
                     ly = v.getY();
                     lz = v.getZ();
                  } else if (now - leanStart >= 30L) {
                     if (stuckId != leaned) {
                        sx = v.getX();
                        sy = v.getY();
                        sz = v.getZ();
                     }

                     stuckId = leaned;
                     stuckAt = tick;
                  }
               } else {
                  leanId = leaned;
                  leanStart = now;
                  lx = v.getX();
                  ly = v.getY();
                  lz = v.getZ();
               }

               HumveeEntity stuck = null;
               if (stuckId >= 0) {
                  if (mc.level.getEntity(stuckId) instanceof HumveeEntity v
                     && manager.contains(v)
                     && shovable(v)
                     && far(v, sx, sy, sz) < 1.5
                     && tick - stuckAt < 300L) {
                     stuck = v;
                  } else {
                     stuckId = -1;
                  }
               }

               targetId = stuck != null && looksAt(mc, stuck) ? stuck.getId() : -1;
               boolean down = FlipBackClient.externalDown();
               if (!down) {
                  suppress = false;
               }

               if (targetId < 0 || !down || suppress || tick - shovedAt < 60L) {
                  hold = 0;
               } else if (++hold >= 24) {
                  Vec3 look = player.getLookAngle();
                  double x = look.x;
                  double z = look.z;
                  double h = Math.hypot(x, z);
                  if (h < 0.3) {
                     Vec3 c = stuck.getBoundingBox().getCenter();
                     x = c.x - player.getX();
                     z = c.z - player.getZ();
                     h = Math.hypot(x, z);
                  }

                  if (h < 0.001) {
                     hold = 0;
                  } else {
                     VehicleNetwork.CHANNEL.sendToServer(new VehicleNetwork.Shove(targetId, (float)(x / h), (float)(z / h)));
                     shovedAt = tick;
                     hold = 0;
                     suppress = true;
                     stuckAt = tick;
                  }
               }
            }
         } else {
            reset();
         }
      }
   }

   private static boolean looksAt(Minecraft mc, HumveeEntity v) {
      LocalPlayer player = mc.player;
      if (mc.screen == null && !player.isPassenger() && player.isAlive() && !player.isSpectator()) {
         Vec3 eye = player.getEyePosition();
         AABB box = v.getBoundingBox().inflate(0.5);
         if (box.contains(eye)) {
            return true;
         } else {
            Vec3 end = eye.add(player.getLookAngle().scale(4.5));
            Optional<Vec3> hit = box.clip(eye, end);
            Vec3 aim;
            if (hit.isPresent()) {
               aim = hit.get();
            } else {
               double d = FlipBackClient.boxDistance(v.getBoundingBox(), eye);
               if (d > 4.5) {
                  return false;
               }

               Vec3 centre = v.getBoundingBox().getCenter();
               Vec3 to = centre.subtract(eye);
               double length = to.length();
               if (length > 0.001 && to.scale(1.0 / length).dot(player.getLookAngle()) < 0.88) {
                  return false;
               }

               aim = centre;
            }

            BlockHitResult block = mc.level.clip(new ClipContext(eye, aim, Block.COLLIDER, Fluid.NONE, player));
            return block.getType() == Type.MISS || eye.distanceTo(block.getLocation()) >= eye.distanceTo(aim) - 1.0;
         }
      } else {
         return false;
      }
   }
}
