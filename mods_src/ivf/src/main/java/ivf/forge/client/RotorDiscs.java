package ivf.forge.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import ivf.forge.aircraft.ah1z.client.Ah1zThermal;
import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
final class RotorDiscs {
   private static final ResourceLocation FOUR = new ResourceLocation("ivf:textures/qmp/ah1z/rotor_disc_pack4.png");
   private static final ResourceLocation FIVE = new ResourceLocation("ivf:textures/qmp/ah1z/rotor_disc_pack5.png");
   private static final List<RotorDiscs.Disc> WAITING = new ArrayList<>();

   private RotorDiscs() {
   }

   static boolean is(RenderAssembly.Material m) {
      return m.pass() == RenderAssembly.Pass.TRANSLUCENT && m.texture().endsWith("/rotor_disc.png");
   }

   static void add(ObjModel.Mesh mesh, Matrix4f view, int light) {
      if (!IrisCompat.shadowPass() && !Ah1zThermal.maskPass() && WAITING.size() < 256) {
         WAITING.add(new RotorDiscs.Disc(mesh, mesh.name().equals("rotor_disc") ? FOUR : FIVE, new Matrix4f(view), light));
      }
   }

   @SubscribeEvent
   public static void render(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_SKY) {
         WAITING.clear();
      } else if (event.getStage() == Stage.AFTER_PARTICLES && !WAITING.isEmpty()) {
         WAITING.sort(Comparator.comparingDouble(d -> d.view.m32()));
         Tesselator tesselator = Tesselator.getInstance();
         BufferBuilder builder = tesselator.getBuilder();
         Minecraft.getInstance().gameRenderer.lightTexture().turnOnLightLayer();
         RenderSystem.enableDepthTest();
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.disableCull();
         RenderSystem.depthMask(!IrisCompat.additiveMark());

         try {
            for (RotorDiscs.Disc disc : WAITING) {
               RenderSystem.setShader(IrisCompat::particleShader);
               RenderSystem.setShaderTexture(0, disc.texture);
               builder.begin(Mode.QUADS, DefaultVertexFormat.PARTICLE);
               List<ObjModel.Vertex> vertices = disc.mesh.vertices();

               for (int i = 0; i + 2 < vertices.size(); i += 3) {
                  for (int k = 0; k < 4; k++) {
                     ObjModel.Vertex v = vertices.get(i + Math.min(k, 2));
                     Vec3 p = v.position();
                     builder.vertex(disc.view, (float)p.x(), (float)p.y(), (float)p.z())
                        .uv((float)v.u(), (float)v.v())
                        .color(255, 255, 255, 255)
                        .uv2(disc.light)
                        .endVertex();
                  }
               }

               tesselator.end();
            }
         } finally {
            WAITING.clear();
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
         }
      }
   }

   private record Disc(ObjModel.Mesh mesh, ResourceLocation texture, Matrix4f view, int light) {
   }
}
