package ivf.forge.aircraft.frame.client;

import ivf.aircraft.frame.AnimationState;
import ivf.forge.ForgeGeometry;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.frame.AircraftHitboxes;
import ivf.forge.aircraft.frame.AircraftInteraction;
import ivf.forge.aircraft.loadout.LoadoutService;
import ivf.forge.aircraft.loadout.StoreItem;
import ivf.forge.client.ActionHint;
import ivf.forge.vehicle.VehicleRegistry;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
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

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class AircraftPicking {
   private static AircraftPicking.Selection selected;
   private static AircraftPicking.HintSelection hintSelected;

   private AircraftPicking() {
   }

   public static AircraftPicking.Selection selected() {
      return selected;
   }

   public static AircraftPicking.HintSelection hintSelected() {
      return hintSelected;
   }

   @SubscribeEvent
   public static void unloaded(Unload e) {
      if (selected != null && selected.aircraft().level() == e.getLevel()) {
         selected = null;
      }

      if (hintSelected != null && hintSelected.aircraft().level() == e.getLevel()) {
         hintSelected = null;
      }
   }

   public static void pick(float partial) {
      selected = null;
      hintSelected = null;
      Minecraft mc = Minecraft.getInstance();
      Entity camera = mc.getCameraEntity();
      if (mc.level != null && mc.player != null && mc.gameMode != null && camera != null) {
         double reach = mc.player.getEntityReach();
         if (!(reach <= 0.0)) {
            Vec3 start = camera.getEyePosition(partial);
            Vec3 end = start.add(camera.getViewVector(1.0F).scale(reach));
            List<AircraftEntity> candidates = mc.level
               .getEntitiesOfClass(AircraftEntity.class, new AABB(start, end).inflate(1.0), v -> !v.isRemoved() && v.isPickable() && mc.player.getVehicle() != v);
            if (!candidates.isEmpty()) {
               double limit = reach;
               if (mc.hitResult != null && mc.hitResult.getType() != Type.MISS) {
                  limit = Math.min(reach, start.distanceTo(mc.hitResult.getLocation()));
               }

               BlockHitResult block = mc.level.clip(new ClipContext(start, end, Block.OUTLINE, Fluid.NONE, camera));
               if (block.getType() != Type.MISS) {
                  limit = Math.min(limit, start.distanceTo(block.getLocation()));
               }

               ivf.physics.math.Vec3 a = ForgeGeometry.physics(start);
               ivf.physics.math.Vec3 b = ForgeGeometry.physics(end);

               for (AircraftEntity aircraft : candidates) {
                  AircraftHitboxes.Hit hit = AircraftHitboxes.cast(
                     aircraft,
                     aircraft.assembly().binding().renderFrame(partial).snapshot().bodies(),
                     partial,
                     a,
                     b,
                     r -> AircraftInteraction.usable(aircraft, mc.player, r)
                  );
                  if (hit != null && reach * hit.fraction() < limit - 1.0E-6) {
                     limit = reach * hit.fraction();
                     selected = new AircraftPicking.Selection(aircraft, hit);
                     hintSelected = null;
                  }

                  if (aircraft instanceof Su25Entity su25 && mc.player.getMainHandItem().getItem() instanceof StoreItem item) {
                     Vec3 hintEnd = start.add(camera.getViewVector(1.0F).scale(Math.min(reach, 6.0)));
                     LoadoutService.HintHit hint = LoadoutService.hintTarget(su25, item.type(), start, hintEnd, partial);
                     if (hint != null && start.distanceTo(hint.point()) < limit - 1.0E-6) {
                        limit = start.distanceTo(hint.point());
                        selected = null;
                        hintSelected = new AircraftPicking.HintSelection(su25, hint);
                     }
                  }
               }

               if (selected != null) {
                  mc.hitResult = new EntityHitResult(selected.aircraft(), ForgeGeometry.minecraft(selected.hit().point()));
                  mc.crosshairPickEntity = selected.aircraft();
               } else if (hintSelected != null) {
                  mc.hitResult = new EntityHitResult(hintSelected.aircraft(), hintSelected.hit().point());
                  mc.crosshairPickEntity = hintSelected.aircraft();
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void overlay(Post e) {
      if (ActionHint.enabled()) {
         Minecraft mc = Minecraft.getInstance();
         AircraftPicking.Selection s = selected;
         if (hintSelected != null && mc.player != null && !mc.options.hideGui && mc.screen == null && hintSelected.aircraft().interactable()) {
            ActionHint.offer(Component.translatable("hint.ivf_aircraft.station", new Object[]{hintSelected.hit().station() + 1}), null, true);
         } else if (s != null && mc.player != null && !mc.options.hideGui && mc.screen == null && s.aircraft().interactable()) {
            AircraftHitboxes.Region region = s.hit().region();
            Component text = null;
            if (VehicleRegistry.isWrench(mc.player.getMainHandItem())) {
               ActionHint.offer(Component.translatable("hint.ivf.key.pickup"), Component.translatable("hint.ivf.pickup"));
            } else {
               switch (region.kind()) {
                  case CANOPY:
                     AnimationState a = s.aircraft().animations();
                     int i = region.animation();
                     text = Component.translatable(i >= 0 && a.target(i) ? "hint.ivf_aircraft.canopy_close" : "hint.ivf_aircraft.canopy_open");
                     break;
                  case SEAT:
                     ActionHint.offer(Component.translatable("hint.ivf.sit"), Component.translatable("hint.ivf_aircraft.seat"), true);
                     return;
                  case STATION:
                  case STORE:
                     text = Component.translatable("hint.ivf_aircraft.station", new Object[]{region.spec().index() + 1});
               }

               if (text != null) {
                  ActionHint.offer(text, null, true);
               }
            }
         }
      }
   }

   public record HintSelection(Su25Entity aircraft, LoadoutService.HintHit hit) {
   }

   public record Selection(AircraftEntity aircraft, AircraftHitboxes.Hit hit) {
   }
}
