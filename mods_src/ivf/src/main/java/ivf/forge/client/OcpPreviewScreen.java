package ivf.forge.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.WorldSnapshot;
import ivf.render.model.ObjModel;
import ivf.render.scene.OcpMustangPreview;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;

final class OcpPreviewScreen extends Screen {
   private static final UUID PREVIEW_ID = UUID.fromString("de2f5378-a653-46d5-a52c-5cfe6f24cb53");
   private static final BodyHandle BODY = new BodyHandle(PREVIEW_ID, "preview", 1L);
   private double yaw = -0.65;
   private double pitch = 0.25;
   private double zoom = 1.0;
   private long generation = -1L;
   private RenderAssembly assembly;
   private ObjModel model;
   private String failure;

   OcpPreviewScreen() {
      super(Component.translatable("screen.ivf.preview.title"));
   }

   public void render(GuiGraphics graphics, int mouseX, int mouseY, float alpha) {
      this.renderBackground(graphics);
      graphics.drawCenteredString(this.font, this.title, this.width / 2, 12, 16777215);
      graphics.flush();

      try {
         ForgeModelResources resources = ForgeModelResources.get();
         if (this.generation != resources.generation()) {
            this.model = resources.model("ivf:objmodels/ocp/fordmustang69.obj");
            this.assembly = OcpMustangPreview.assembly(this.model, BODY);
            this.generation = resources.generation();
            this.failure = null;
         }

         Quat q = Quat.axisAngle(Vec3.X, this.pitch).multiply(Quat.axisAngle(Vec3.Y, this.yaw));
         BodyState pose = new BodyState(Vec3.ZERO, q, Vec3.ZERO, Vec3.ZERO, Vec3.ZERO, false);
         RenderAssembly.Frame frame = new RenderAssembly.Frame(new WorldSnapshot(PREVIEW_ID, 0L, 0L, 0.0, Map.of("preview", pose)), Set.of(BODY));
         double scale = Math.min(this.width / (this.model.bounds().size().length() * 1.35), this.height / (this.model.bounds().size().length() * 1.35))
            * this.zoom;
         PoseStack stack = guiPose(this.width / 2.0, this.height / 2.0, scale);
         Vec3 center = q.rotate(this.model.bounds().center());
         stack.translate(-center.x(), -center.y(), -center.z());
         RenderSystem.enableDepthTest();
         Lighting.setupForEntityInInventory();

         try {
            ForgeModelDraw.draw(this.assembly.draws(frame, new Vec3(0.0, 0.0, 1000.0)), stack, Vec3.ZERO, RenderSystem.getProjectionMatrix(), 15728880, true);
         } finally {
            RenderSystem.disableDepthTest();
            Lighting.setupForFlatItems();
         }

         graphics.drawCenteredString(this.font, Component.translatable("screen.ivf.preview.note"), this.width / 2, this.height - 37, 13421772);
         graphics.drawCenteredString(this.font, Component.translatable("screen.ivf.preview.controls"), this.width / 2, this.height - 22, 16777215);
         graphics.drawString(
            this.font,
            Component.translatable("screen.ivf.preview.stats", new Object[]{this.assembly.bindings().size(), this.model.triangleCount(), resources.uploads()}),
            12,
            32,
            11184810
         );
      } catch (RuntimeException | IOException var17) {
         this.failure = var17.getMessage();
         graphics.drawCenteredString(
            this.font,
            Component.translatable("screen.ivf.preview.error", new Object[]{String.valueOf(this.failure)}),
            this.width / 2,
            this.height / 2,
            16742263
         );
      }

      super.render(graphics, mouseX, mouseY, alpha);
   }

   static PoseStack guiPose(double x, double y, double scale) {
      PoseStack stack = new PoseStack();
      stack.mulPoseMatrix(new Matrix4f(RenderSystem.getModelViewMatrix()));
      stack.translate(x, y, 100.0);
      stack.scale((float)scale, (float)(-scale), (float)scale);
      return stack;
   }

   public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
      if (button == 0) {
         this.yaw += dx * 0.01;
         this.pitch = Math.max(-1.5, Math.min(1.5, this.pitch + dy * 0.01));
         return true;
      } else {
         return super.mouseDragged(x, y, button, dx, dy);
      }
   }

   public boolean mouseScrolled(double x, double y, double delta) {
      this.zoom = Math.max(0.25, Math.min(4.0, this.zoom * Math.pow(1.12, delta)));
      return true;
   }
}
