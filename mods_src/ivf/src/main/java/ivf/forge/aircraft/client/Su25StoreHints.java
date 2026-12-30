package ivf.forge.aircraft.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.loadout.LoadoutService;
import ivf.forge.aircraft.loadout.StoreItem;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Su25StoreHints {
   private static final double RANGE = 24.0;
   private static final float[] FREE = new float[]{0.15F, 1.0F, 0.25F};
   private static final float[] AIMED = new float[]{0.55F, 1.0F, 0.55F};
   private static final float[] REFUSED = new float[]{1.0F, 0.2F, 0.15F};
   private static final float FILL = 0.2F;
   private static final float FILL_AIMED = 0.45F;
   private static final float EDGE = 0.8F;

   private Su25StoreHints() {
   }

   @SubscribeEvent
   public static void render(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS) {
         Minecraft mc = Minecraft.getInstance();
         LocalPlayer player = mc.player;
         if (player != null && mc.level != null) {
            if (player.getMainHandItem().getItem() instanceof StoreItem item && !(player.getVehicle() instanceof Su25Entity)) {
               Vec3 camera = event.getCamera().getPosition();
               float partial = event.getPartialTick();
               PoseStack stack = null;
               BufferSource buffers = mc.renderBuffers().bufferSource();

               for (Entity entity : mc.level.entitiesForRendering()) {
                  if (entity instanceof Su25Entity e && !(entity.position().distanceToSqr(camera) > 576.0)) {
                     Map<String, BodyState> frame = e.assembly().binding().renderFrame(partial).snapshot().bodies();
                     BodyState root = frame.get(e.assembly().fuselage().id());
                     if (root != null && !(root.linearVelocity().length() > 0.5)) {
                        int aimed = LoadoutService.aimedStation(e, player, partial);

                        for (int s = 0; s < 10; s++) {
                           LoadoutService.Outcome refusal = LoadoutService.rules(e, s, item.type());
                           if (refusal == null || s == aimed) {
                              LoadoutService.HintBox box = LoadoutService.hintBox(e, s, item.type(), partial);
                              if (box != null) {
                                 ivf.physics.math.Vec3 centre = box.center();
                                 Quat q = box.rotation();
                                 if (stack == null) {
                                    stack = event.getPoseStack();
                                 }

                                 float[] colour = refusal != null ? REFUSED : (s == aimed ? AIMED : FREE);
                                 stack.pushPose();
                                 stack.translate(centre.x() - camera.x, centre.y() - camera.y, centre.z() - camera.z);
                                 stack.mulPose(new Quaternionf((float)q.x(), (float)q.y(), (float)q.z(), (float)q.w()));
                                 double grow = s == aimed ? 0.03 : 0.0;
                                 AABB area = new AABB(
                                    -box.half().x() - grow,
                                    -box.half().y() - grow,
                                    -box.half().z() - grow,
                                    box.half().x() + grow,
                                    box.half().y() + grow,
                                    box.half().z() + grow
                                 );
                                 fill(stack, buffers.getBuffer(Su25StoreHints.Types.FILL_TYPE), area, colour, s == aimed ? 0.45F : 0.2F);
                                 LevelRenderer.renderLineBox(stack, buffers.getBuffer(RenderType.lines()), area, colour[0], colour[1], colour[2], 0.8F);
                                 stack.popPose();
                              }
                           }
                        }
                     }
                  }
               }

               if (stack != null) {
                  buffers.endBatch(Su25StoreHints.Types.FILL_TYPE);
                  buffers.endBatch(RenderType.lines());
               }
            }
         }
      }
   }

   private static void fill(PoseStack stack, VertexConsumer v, AABB b, float[] c, float alpha) {
      Matrix4f m = stack.last().pose();
      float x0 = (float)b.minX;
      float y0 = (float)b.minY;
      float z0 = (float)b.minZ;
      float x1 = (float)b.maxX;
      float y1 = (float)b.maxY;
      float z1 = (float)b.maxZ;
      float[][] faces = new float[][]{
         {x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1},
         {x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0},
         {x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0},
         {x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1},
         {x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0},
         {x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1}
      };

      for (float[] f : faces) {
         for (int i = 0; i < 4; i++) {
            v.vertex(m, f[3 * i], f[3 * i + 1], f[3 * i + 2]).color(c[0], c[1], c[2], alpha).endVertex();
         }
      }
   }

   private static final class Types extends RenderType {
      static final RenderType FILL_TYPE = create(
         "ivf_su25_store_hint",
         DefaultVertexFormat.POSITION_COLOR,
         Mode.QUADS,
         1024,
         false,
         true,
         CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).createCompositeState(false)
      );

      private Types() {
         super("unused", DefaultVertexFormat.POSITION, Mode.QUADS, 256, false, false, () -> {}, () -> {});
      }
   }
}
