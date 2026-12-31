package ivf.forge.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import ivf.forge.aircraft.ah1z.client.Ah1zThermal;
import ivf.forge.client.cage.CageRenderer;
import ivf.forge.client.dash.DashRenderer;
import ivf.forge.client.light.GarlandRenderer;
import ivf.forge.client.marking.MarkingRenderer;
import ivf.forge.client.rope.TowRopeRenderer;
import ivf.forge.client.toy.ToyRenderer;
import ivf.humvee.SightClearance;
import ivf.render.scene.RenderAssembly;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.regex.Pattern;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.slf4j.LoggerFactory;

public final class ForgePhysicsModelRenderer<T extends Entity> extends EntityRenderer<T> {
   private static final Pattern HIDE = System.getProperty("ivf.debug.hide") == null ? null : Pattern.compile(System.getProperty("ivf.debug.hide"));
   private static final boolean LOG_MESHES = Boolean.getBoolean("ivf.debug.meshes");
   private static final Set<Object> LOGGED = Collections.newSetFromMap(new IdentityHashMap<>());
   private final BiFunction<T, Float, ForgePhysicsModelRenderer.View> provider;
   private final ResourceLocation texture;
   private boolean reportedShadow;

   public ForgePhysicsModelRenderer(Context context, ResourceLocation texture, BiFunction<T, Float, ForgePhysicsModelRenderer.View> provider) {
      super(context);
      this.texture = Objects.requireNonNull(texture);
      this.provider = Objects.requireNonNull(provider);
      this.shadowRadius = 1.25F;
      this.shadowStrength = 0.48F;
   }

   public ResourceLocation getTextureLocation(T entity) {
      return this.texture;
   }

   public ForgePhysicsModelRenderer.View view(T entity, float partial) {
      return this.provider.apply(entity, partial);
   }

   public void render(T entity, float yaw, float partialTick, PoseStack stack, MultiBufferSource buffers, int light) {
      long measured = PerformanceMetrics.start();

      try {
         ForgePhysicsModelRenderer.View view = this.provider.apply(entity, partialTick);
         Vec3 c = this.entityRenderDispatcher.camera.getPosition();
         ivf.physics.math.Vec3 camera = new ivf.physics.math.Vec3(c.x, c.y, c.z);
         ivf.physics.math.Vec3 anchor = new ivf.physics.math.Vec3(
            Mth.lerp(partialTick, entity.xOld, entity.getX()),
            Mth.lerp(partialTick, entity.yOld, entity.getY()),
            Mth.lerp(partialTick, entity.zOld, entity.getZ())
         );
         List<RenderAssembly.Draw> draws = view.assembly().drawsForRendering(view.frame(), camera);
         if (LOG_MESHES) {
            for (RenderAssembly.Draw d : draws) {
               if (LOGGED.add(d.binding().model())) {
                  LoggerFactory.getLogger(ForgePhysicsModelRenderer.class)
                     .info("IVFMESH {}: {}", entity.getClass().getSimpleName(), d.binding().model().meshes().stream().map(m -> m.name()).toList());
               }
            }
         }

         if (HIDE != null) {
            draws = draws.stream().filter(dx -> !HIDE.matcher(dx.binding().model().meshes().get(dx.binding().mesh()).name()).find()).toList();
         }

         if (!IrisCompat.shaderPackInUse() && !Ah1zThermal.maskPass()) {
            ForgeModelDraw.draw(draws, stack, anchor, RenderSystem.getProjectionMatrix(), light, false);
         } else {
            IrisModelDraw.draw(draws, stack, anchor, buffers, light);
         }

         if (IrisCompat.shadowPass()) {
            if (Boolean.getBoolean("ivf.weather.trace") && !reportedShadow) {
               reportedShadow = true;
               LoggerFactory.getLogger("ivf").info("IVF vehicle shadow pass {} batches for {}", draws.size(), entity.getClass().getSimpleName());
            }
            return;
         }
         if (!Ah1zThermal.maskPass()) {
            ivf.forge.aircraft.airfield.client.VehicleWeather.collect(entity, view.frame(), draws, partialTick, camera);
         }
         boolean whole = GunScope.clearance(entity) == SightClearance.WHOLE;
         if (!IrisCompat.shadowPass()) {
            if (whole) {
               HitMarkRenderer.draw(entity, view.frame(), stack, anchor, buffers, light);
            }

            GlassRenderer.draw(entity, view.frame(), stack, anchor, camera, buffers, light);
            if (whole) {
               MarkingRenderer.draw(entity, view.assembly(), view.assembly()::bindings, view.frame(), stack, anchor, buffers, light);
            }
         }

         if (whole) {
            CageRenderer.draw(entity, view.frame(), stack, anchor, camera, buffers, light);
         }

         TowRopeRenderer.draw(entity, partialTick, view.assembly(), view.frame(), stack, anchor, camera, buffers, light);
         GarlandRenderer.draw(entity, partialTick, view.frame(), stack, anchor, camera, buffers, light);
         ToyRenderer.draw(entity, partialTick, view.frame(), stack, anchor, camera, buffers, light);
         DashRenderer.draw(entity, partialTick, view.frame(), stack, anchor, camera, buffers, light);
         CabinWater.draw(entity, view.frame(), stack, anchor, camera, buffers);
         super.render(entity, yaw, partialTick, stack, buffers, light);
      } finally {
         PerformanceMetrics.vehicle(measured);
      }
   }

   public record View(RenderAssembly assembly, RenderAssembly.Frame frame) {
   }
}
