package ivf.forge.client;

import ivf.forge.ForgeGeometry;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.Bmp2Interaction;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveePicker;
import ivf.humvee.HumveeVariant;
import ivf.physics.body.BodyState;
import ivf.physics.tracks.Bmp2Boarding;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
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
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class VehiclePicking {
   private static VehiclePicking.Selection selected;
   private static VehiclePicking.TrackedSelection trackedSelected;

   public static VehiclePicking.TrackedSelection trackedSelected() {
      return trackedSelected;
   }

   private VehiclePicking() {
   }

   public static VehiclePicking.Selection selected() {
      return selected;
   }

   @SubscribeEvent
   public static void unloaded(Unload e) {
      if (selected != null && selected.vehicle().level() == e.getLevel()) {
         selected = null;
      }

      if (trackedSelected != null && trackedSelected.vehicle().level() == e.getLevel()) {
         trackedSelected = null;
      }
   }

   public static void pick(float partial) {
      selected = null;
      trackedSelected = null;
      Minecraft mc = Minecraft.getInstance();
      Entity camera = mc.getCameraEntity();
      if (mc.level != null && mc.player != null && mc.gameMode != null && camera != null) {
         double reach = mc.player.getEntityReach();
         if (!(reach <= 0.0)) {
            Bmp2Entity riding = mc.player.getVehicle() instanceof Bmp2Entity own ? own : null;
            Vec3 start = riding == null ? camera.getEyePosition(partial) : mc.gameRenderer.getMainCamera().getPosition();
            Vec3 end = start.add(
               (riding == null
                     ? camera.getViewVector(1.0F)
                     : new Vec3(mc.gameRenderer.getMainCamera().getLookVector().x(), mc.gameRenderer.getMainCamera().getLookVector().y(), mc.gameRenderer.getMainCamera().getLookVector().z()))
                  .scale(reach)
            );
            AABB ray = new AABB(start, end).inflate(1.0);
            AABB search = ray.inflate(8.0);
            List<HumveeEntity> candidates = mc.level.getEntitiesOfClass(HumveeEntity.class, search, v -> !v.isRemoved() && v.isPickable() && v.getBoundingBox().intersects(ray));
            List<Bmp2Entity> tracked = mc.level.getEntitiesOfClass(Bmp2Entity.class, search, v -> !v.isRemoved() && v.isPickable() && v.getBoundingBox().intersects(ray));
            ru.front.field.client.CometRenderer.pick(mc,start,end,partial);
            if (!candidates.isEmpty() || !tracked.isEmpty()) {
               double limit = reach;
               if (mc.hitResult != null && mc.hitResult.getType() != Type.MISS) {
                  limit = Math.min(reach, start.distanceTo(mc.hitResult.getLocation()));
               }

               BlockHitResult block = mc.level.clip(new ClipContext(start, end, Block.OUTLINE, Fluid.NONE, camera));
               if (block.getType() != Type.MISS) {
                  limit = Math.min(limit, start.distanceTo(block.getLocation()));
               }

               boolean seats = !VehicleRegistry.isWrench(mc.player.getMainHandItem());
               ivf.physics.math.Vec3 a = ForgeGeometry.physics(start);
               ivf.physics.math.Vec3 b = ForgeGeometry.physics(end);
               VehicleWorld manager = VehicleWorld.get(mc.level);

               for (HumveeEntity vehicle : candidates) {
                  HumveePicker.Hit hit = manager.pickRendered(vehicle, partial, a, b, seats && mc.player.getVehicle() != vehicle);
                  if (hit != null && reach * hit.fraction() < limit - 1.0E-6) {
                     limit = reach * hit.fraction();
                     selected = new VehiclePicking.Selection(vehicle, hit);
                  }
               }

               if (selected != null) {
                  mc.hitResult = new EntityHitResult(selected.vehicle(), ForgeGeometry.minecraft(selected.hit().point()));
                  mc.crosshairPickEntity = selected.vehicle();
               }

               for (Bmp2Entity vehiclex : tracked) {
                  Bmp2Interaction.Hit hit = Bmp2Interaction.pick(vehiclex, vehiclex.assembly().binding().renderFrame(partial).snapshot().bodies(), a, b);
                  if (hit != null && (vehiclex != riding || hit.hatch() >= 0) && reach * hit.fraction() < limit - 1.0E-6) {
                     limit = reach * hit.fraction();
                     selected = null;
                     trackedSelected = new VehiclePicking.TrackedSelection(vehiclex, hit);
                     mc.hitResult = new EntityHitResult(vehiclex, ForgeGeometry.minecraft(hit.point()));
                     mc.crosshairPickEntity = vehiclex;
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void overlay(Post e) {
      if (ActionHint.enabled()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null && !mc.options.hideGui && mc.screen == null && !mc.player.isSpectator()) {
            ItemStack held = mc.player.getMainHandItem();
            boolean wrench = VehicleRegistry.isWrench(held);
            if (wrench || held.isEmpty() || !"ivf".equals(ForgeRegistries.ITEMS.getKey(held.getItem()).getNamespace())) {
               if (selected != null) {
                  HumveePicker.Hit hit = selected.hit();
                  HumveeEntity v = selected.vehicle();
                  boolean aboard = mc.player.getVehicle() == v;
                  if (wrench) {
                     if (!aboard) {
                        ActionHint.offer(Component.translatable("hint.ivf.key.pickup"), Component.translatable("hint.ivf.pickup"));
                     }
                  } else if (hit.kind() == HumveePicker.Kind.PANEL) {
                     if (!aboard || Math.abs(v.rig().speed()) < 2.0) {
                        ActionHint.offer(
                           Component.translatable("hint.ivf." + (v.rig().open(hit.part()) ? "close." : "open.") + panel(v.variant(), hit.part())), null, true
                        );
                     }
                  } else if (hit.kind() == HumveePicker.Kind.SEAT) {
                     if (!aboard) {
                        seat(v, v.variant().freeSeatFor(hit.seat(), v.takenSeats()));
                     }
                  } else if (!aboard && v.variant().custom()) {
                     BodyState root = VehicleWorld.get(v.level()).rendered(v, e.getPartialTick()).snapshot().bodies().get(v.rig().car().chassis().id());
                     ivf.physics.math.Vec3 local = root.rotation().conjugate().rotate(hit.point().subtract(root.position()));
                     if (!v.variant().boardingSeats(local).isEmpty()) {
                        seat(v, v.variant().hullBoardingSeat(local, i -> !v.takenSeats().contains(i) && !v.seatBlocked(i)));
                     }
                  }
               } else if (trackedSelected != null) {
                  Bmp2Interaction.Hit hit = trackedSelected.hit();
                  Bmp2Entity v = trackedSelected.vehicle();
                  if (wrench) {
                     if (mc.player.getVehicle() != v) {
                        ActionHint.offer(Component.translatable("hint.ivf.key.pickup"), Component.translatable("hint.ivf.pickup"));
                     }
                  } else if (hit.seat() >= 0) {
                     boolean taken = v.getPassengers().stream().anyMatch(p -> v.seat(p) == hit.seat());
                     if (taken) {
                        ActionHint.offer(Component.translatable("message.ivf.seat_occupied"), null, false);
                     } else {
                        ActionHint.offer(
                           Component.translatable("hint.ivf.sit"),
                           Component.translatable("seat.ivf.role." + v.spec().seat(hit.seat()).role().name().toLowerCase(Locale.ROOT)),
                           true
                        );
                     }
                  } else if (hit.hatch() >= 0) {
                     boolean rear = Bmp2Boarding.portals(v.spec()).stream().anyMatch(p -> p.hatch() == hit.hatch() && p.rear());
                     ActionHint.offer(
                        Component.translatable("hint.ivf." + (v.crew().open(hit.hatch()) ? "close." : "open.") + (rear ? "rear" : "hatch")), null, true
                     );
                  }
               } else if (mc.crosshairPickEntity != null && mc.crosshairPickEntity.getVehicle() instanceof HumveeEntity v && mc.player.getVehicle() != v && held.isEmpty()) {
                  int seat = v.variant().freeSeatFor(v.seat(mc.crosshairPickEntity), v.takenSeats());
                  if (seat >= 0) {
                     seat(v, seat);
                  }
               }
            }
         }
      }
   }

   private static void seat(HumveeEntity v, int seat) {
      if (seat < 0) {
         ActionHint.offer(Component.translatable("message.ivf.seat_occupied"), null, false);
      } else if (seat == 0 && !v.variant().enclosedSeat(0)) {
         ActionHint.offer(Component.translatable("hint.ivf.drive"), null, true);
      } else {
         ActionHint.offer(Component.translatable("hint.ivf.sit"), Component.translatable(v.variant().seatKey(seat)), true);
      }
   }

   private static String panel(HumveeVariant variant, String mesh) {
      return switch (mesh) {
         case "hood" -> "hood";
         case "trunk", "liftglass" -> "trunk";
         case "stand" -> "stand";
         case "wheel_hatch" -> "wheel";
         case "luk_gun" -> "hatch";
         case "tailgate" -> "tailgate";
         case "bagaz_2" -> variant.armored() && variant.custom() ? "rear" : "tailgate";
         case "bagaz" -> variant.custom() ? "hatch" : "trunk";
         default -> HumveePicker.flatPanel(variant, mesh) ? "hatch" : "door";
      };
   }

   public record Selection(HumveeEntity vehicle, HumveePicker.Hit hit) {
   }

   public record TrackedSelection(Bmp2Entity vehicle, Bmp2Interaction.Hit hit) {
   }
}
