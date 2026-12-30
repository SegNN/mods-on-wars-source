package ivf.forge.aircraft.preflight.client;

import ivf.forge.aircraft.preflight.ChuteEntity;
import ivf.forge.client.ForgeModelResources;
import ivf.forge.client.ForgePhysicsModelRenderer;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.WorldSnapshot;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Set;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;

final class ChuteRenderer {
   private ChuteRenderer() {
   }

   static ForgePhysicsModelRenderer<ChuteEntity> create(Context context) {
      return new ForgePhysicsModelRenderer<>(context, new ResourceLocation("ivf:textures/preflight/preflight.png"), ChuteRenderer::view);
   }

   private static ForgePhysicsModelRenderer.View view(ChuteEntity e, Float partial) {
      try {
         ObjModel model = PreflightModel.lying(ForgeModelResources.get());
         BodyHandle handle = new BodyHandle(e.getUUID(), "preflight-chute/" + e.getId(), 0L);
         ArrayList<RenderAssembly.Binding> bindings = new ArrayList<>();

         for (ObjModel.Mesh mesh : model.meshes()) {
            bindings.add(new RenderAssembly.Binding(model, mesh.id(), handle, new Vec3(0.0, 0.01, 0.0), Quat.IDENTITY, 1.0, PreflightModel.MATERIAL));
         }

         Vec3 at = new Vec3(e.getX(), e.getY(), e.getZ());
         Quat turn = Quat.axisAngle(Vec3.Y, -Math.toRadians(e.getYRot()));
         LinkedHashMap<String, BodyState> bodies = new LinkedHashMap<>();
         bodies.put(handle.id(), new BodyState(at, turn, at, Vec3.ZERO, Vec3.ZERO, true));
         return new ForgePhysicsModelRenderer.View(
            new RenderAssembly(bindings), new RenderAssembly.Frame(new WorldSnapshot(handle.worldId(), 0L, 0L, 0.0, bodies), Set.of(handle))
         );
      } catch (IOException var8) {
         throw new IllegalStateException("brake chute model", var8);
      }
   }
}
