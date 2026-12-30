package ivf.forge.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.PaintNetwork;
import ivf.forge.vehicle.Paintable;
import ivf.forge.vehicle.VehicleCustomization;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.humvee.VehiclePaints;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.joml.Quaternionf;

public final class PaintGunScreen extends Screen {
   private static final int WIDTH = 330;
   private static final int HEIGHT = 196;
   private static final int CORNER = 4;
   private static final int LIST_X = 10;
   private static final int LIST_Y = 24;
   private static final int LIST_WIDTH = 100;
   private static final int ROW = 13;
   private static final int DIVIDER_X = 118;
   private static final int WELL_X = 126;
   private static final int WELL_Y = 24;
   private static final int WELL_WIDTH = 130;
   private static final int WELL_HEIGHT = 118;
   private static final int DYES_X = 264;
   private static final float SMALL = 0.85F;
   private static final float TINY = 0.75F;
   private final Entity vehicle;
   private final List<VehiclePaints.Paint> paints;
   private int chosen;
   private double yaw = -0.7;
   private double pitch = 0.32;
   private boolean dragging;
   private final List<IvfUiButton> rows = new ArrayList<>();
   private IvfUiButton previous;
   private IvfUiButton next;
   private IvfUiButton confirm;
   static String previewed;

   PaintGunScreen(Entity vehicle) {
      super(Component.translatable("screen.ivf.paint.title"));
      this.vehicle = vehicle;
      this.paints = ((Paintable)vehicle).paints();
      this.chosen = Math.max(0, this.index(((Paintable)vehicle).livery()));
   }

   private int index(HumveeLivery slot) {
      for (int i = 0; i < this.paints.size(); i++) {
         if (this.paints.get(i).slot() == slot) {
            return i;
         }
      }

      return -1;
   }

   private int left() {
      return (this.width - 330) / 2;
   }

   private int top() {
      return (this.height - 196) / 2;
   }

   private static String tr(String key, Object... args) {
      return Component.translatable(key, args).getString();
   }

   VehiclePaints.Paint chosen() {
      return this.paints.get(this.chosen);
   }

   boolean choose(String id) {
      for (int i = 0; i < this.paints.size(); i++) {
         if (this.paints.get(i).id().equals(id)) {
            this.chosen = i;
            this.refresh();
            return true;
         }
      }

      return false;
   }

   void confirm() {
      if (this.confirm.active) {
         PaintNetwork.CHANNEL.sendToServer(new PaintNetwork.Choose(this.vehicle.getId(), this.chosen().id()));
         this.onClose();
      }
   }

   protected void init() {
      this.rows.clear();
      int left = this.left();
      int top = this.top();
      int shown = Math.min(this.paints.size(), 12);

      for (int i = 0; i < shown; i++) {
         int index = i;
         this.rows
            .add((IvfUiButton)this.addRenderableWidget(new IvfUiButton(left + 10, top + 24 + i * 13, 100, 12, tr("paint.ivf." + this.paints.get(i).id()), false, () -> {
               this.chosen = index;
               this.refresh();
            })));
      }

      this.previous = (IvfUiButton)this.addRenderableWidget(new IvfUiButton(left + 126, top + 24 + 118 + 4, 16, 14, "<", true, () -> {
         this.chosen = Math.floorMod(this.chosen - 1, this.paints.size());
         this.refresh();
      }));
      this.next = (IvfUiButton)this.addRenderableWidget(new IvfUiButton(left + 126 + 130 - 16, top + 24 + 118 + 4, 16, 14, ">", true, () -> {
         this.chosen = Math.floorMod(this.chosen + 1, this.paints.size());
         this.refresh();
      }));
      this.confirm = (IvfUiButton)this.addRenderableWidget(new IvfUiButton(left + 264, top + 196 - 30, 56, 18, tr("screen.ivf.paint.confirm"), true, this::confirm));
      this.refresh();
   }

   private void refresh() {
      if (this.confirm != null) {
         HumveeLivery worn = ((Paintable)this.vehicle).livery();

         for (int i = 0; i < this.rows.size(); i++) {
            this.rows.get(i).setChosen(i == this.chosen);
            this.rows.get(i).setLabel((this.paints.get(i).slot() == worn ? "• " : "") + tr("paint.ivf." + this.paints.get(i).id()));
         }

         this.confirm.active = this.chosen().slot() != worn
            && (this.creative() || VehicleCustomization.hasDyes(this.minecraft.player.getInventory(), this.chosen().dyes()));
      }
   }

   private boolean creative() {
      return this.minecraft.player != null && this.minecraft.player.getAbilities().instabuild;
   }

   public void tick() {
      if (!this.vehicle.isRemoved()
         && this.minecraft.player != null
         && this.vehicle.level() == this.minecraft.player.level()
         && !(this.minecraft.player.distanceToSqr(this.vehicle) > 196.0)) {
         this.refresh();
         if (!this.dragging) {
            this.yaw += 0.012;
         }
      } else {
         this.onClose();
      }
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(g);
      int left = this.left();
      int top = this.top();
      IvfUi.panel(g, left, top, 330, 196, 4, -1728053248, -1275068417);
      IvfUi.text(g, this.font, IvfUi.fit(this.font, this.vehicle.getDisplayName().getString(), 200, 0.85F), left + 10, top + 9, -1, 0.85F);
      IvfUi.textRight(g, this.font, tr("screen.ivf.paint.title"), left + 330 - 10, top + 9, -5921371, 0.85F);
      g.fill(left + 118, top + 22, left + 118 + 1, top + 196 - 10, -1);
      IvfUi.panel(g, left + 126, top + 24, 130, 118, 3, -1291845632, 1509949439);
      this.preview(g, left + 126 + 1, top + 24 + 1, 128, 116, partialTick);
      VehiclePaints.Paint paint = this.chosen();
      String name = tr("paint.ivf." + paint.id());
      int nameWidth = Math.round(this.font.width(name) * 0.85F);
      IvfUi.text(g, this.font, IvfUi.fit(this.font, name, 90, 0.85F), left + 126 + (130 - Math.min(nameWidth, 90)) / 2, top + 24 + 118 + 8, -1, 0.85F);
      IvfUi.text(g, this.font, tr("screen.ivf.paint.position", this.chosen + 1, this.paints.size()), left + 126, top + 24 + 118 + 24, -5921371, 0.75F);
      boolean worn = paint.slot() == ((Paintable)this.vehicle).livery();
      if (worn) {
         IvfUi.text(g, this.font, tr("screen.ivf.paint.worn"), left + 126, top + 24 + 118 + 36, -5921371, 0.75F);
      }

      IvfUi.text(g, this.font, tr("screen.ivf.paint.dyes"), left + 264, top + 24 + 2, -1, 0.85F);
      boolean free = this.creative();
      boolean missing = false;

      for (int i = 0; i < paint.dyes().size(); i++) {
         VehiclePaints.Dye dye = paint.dyes().get(i);
         ItemStack icon = VehicleCustomization.dyeIcon(dye);
         int x = left + 264;
         int y = top + 24 + 14 + i * 20;
         IvfUi.pixelPanel(g, x, y, 18, 18, 2, 1493172224);
         if (!icon.isEmpty()) {
            g.renderItem(icon, x + 1, y + 1);
         }

         int held = this.minecraft.player == null ? 0 : VehicleCustomization.dyesHeld(this.minecraft.player.getInventory(), dye.colour());
         boolean enough = free || held >= dye.count();
         missing |= !enough;
         IvfUi.text(g, this.font, "×" + dye.count(), x + 22, y + 2, enough ? -1 : -43691, 0.85F);
         if (!free) {
            IvfUi.text(g, this.font, tr("screen.ivf.paint.held", held), x + 22, y + 11, -5921371, 0.75F);
         }
      }

      String status = worn ? "" : (free ? tr("screen.ivf.paint.creative") : (missing ? tr("screen.ivf.paint.missing") : ""));
      if (!status.isEmpty()) {
         IvfUi.paragraph(g, this.font, status, left + 264, top + 196 - 56, 58, 2, free ? -5921371 : -8090, 0.75F);
      }

      super.render(g, mouseX, mouseY, partialTick);
   }

   private void preview(GuiGraphics g, int x, int y, int w, int h, float partial) {
      try {
         RenderAssembly assembly;
         RenderAssembly.Frame frame;
         String root;
         if (this.vehicle instanceof HumveeEntity humvee) {
            assembly = HumveeClient.assembly(humvee);
            frame = VehicleWorld.get(humvee.level()).rendered(humvee, partial);
            root = humvee.rig().car().chassis().id();
         } else {
            if (!(this.vehicle instanceof Bmp2Entity bmp)) {
               return;
            }

            assembly = Bmp2Client.assembly(bmp);
            frame = bmp.assembly().binding().renderFrame(partial);
            root = bmp.rig().hull().id();
         }

         BodyState hull = frame.snapshot().bodies().get(root);
         if (hull == null) {
            return;
         }

         Map<String, String> swap = this.textures(((Paintable)this.vehicle).livery(), this.chosen().slot());
         Quat inverse = hull.rotation().conjugate();
         ArrayList<RenderAssembly.Draw> draws = new ArrayList<>();
         double[] min = new double[]{1.0E9, 1.0E9, 1.0E9};
         double[] max = new double[]{-1.0E9, -1.0E9, -1.0E9};

         for (RenderAssembly.Draw draw : assembly.draws(frame, hull.position().add(new Vec3(0.0, 0.0, 1000.0)))) {
            RenderAssembly.Binding b = draw.binding();
            String texture = swap.getOrDefault(b.material().texture(), b.material().texture());
            RenderAssembly.Material material = texture.equals(b.material().texture())
               ? b.material()
               : new RenderAssembly.Material(texture, b.material().pass(), b.material().emissive(), b.material().doubleSided());
            draws.add(
               new RenderAssembly.Draw(
                  new RenderAssembly.Binding(b.model(), b.mesh(), b.body(), b.offset(), b.rotation(), b.scale(), material, b.animation()),
                  draw.position(),
                  draw.rotation(),
                  draw.worldBounds()
               )
            );
            bound(draw.worldBounds(), hull, inverse, min, max);
         }

         if (draws.isEmpty()) {
            return;
         }

         Vec3 center = new Vec3((min[0] + max[0]) / 2.0, (min[1] + max[1]) / 2.0, (min[2] + max[2]) / 2.0);
         double size = Math.max(max[0] - min[0], Math.max(max[1] - min[1], max[2] - min[2]));
         double scale = Math.min(w, h) / (size * 1.05);
         Quat view = Quat.axisAngle(Vec3.X, this.pitch).multiply(Quat.axisAngle(Vec3.Y, this.yaw));
         g.flush();
         PoseStack stack = OcpPreviewScreen.guiPose(x + w / 2.0, y + h / 2.0, scale);
         stack.mulPose(new Quaternionf((float)view.x(), (float)view.y(), (float)view.z(), (float)view.w()));
         stack.translate(-center.x(), -center.y(), -center.z());
         stack.mulPose(new Quaternionf((float)inverse.x(), (float)inverse.y(), (float)inverse.z(), (float)inverse.w()));
         g.enableScissor(x, y, x + w, y + h);
         RenderSystem.enableDepthTest();
         Lighting.setupForEntityInInventory();

         try {
            ForgeModelDraw.draw(draws, stack, hull.position(), RenderSystem.getProjectionMatrix(), 15728880, true);
         } finally {
            RenderSystem.disableDepthTest();
            Lighting.setupForFlatItems();
            g.disableScissor();
            RenderSystem.clear(256, Minecraft.ON_OSX);
         }

         previewed = this.chosen().id() + ":" + draws.stream().map(d -> d.binding().material().texture()).distinct().sorted().toList();
      } catch (RuntimeException var28) {
         IvfUi.paragraph(g, this.font, tr("screen.ivf.paint.no_preview"), x + 6, y + h / 2 - 4, w - 12, 2, -5921371, 0.75F);
      }
   }

   private static void bound(ObjModel.Bounds world, BodyState hull, Quat inverse, double[] min, double[] max) {
      for (int corner = 0; corner < 8; corner++) {
         Vec3 p = new Vec3(
            (corner & 1) == 0 ? world.min().x() : world.max().x(),
            (corner & 2) == 0 ? world.min().y() : world.max().y(),
            (corner & 4) == 0 ? world.min().z() : world.max().z()
         );
         Vec3 local = inverse.rotate(p.subtract(hull.position()));
         double[] v = new double[]{local.x(), local.y(), local.z()};

         for (int i = 0; i < 3; i++) {
            min[i] = Math.min(min[i], v[i]);
            max[i] = Math.max(max[i], v[i]);
         }
      }
   }

   private Map<String, String> textures(HumveeLivery worn, HumveeLivery chosen) {
      HashMap<String, String> result = new HashMap<>();
      if (worn == chosen) {
         return result;
      } else {
         if (this.vehicle instanceof HumveeEntity humvee) {
            HumveeVariant variant = humvee.variant();
            String family = variant.family();
            result.put(variant.texture(worn), variant.texture(chosen));
            String wornWheel = VehiclePaints.paint(family, worn).map(VehiclePaints.Paint::wheelTexture).orElse(null);
            String chosenWheel = VehiclePaints.paint(family, chosen).map(VehiclePaints.Paint::wheelTexture).orElse(null);
            if (wornWheel != null && chosenWheel != null) {
               result.putIfAbsent(wornWheel, chosenWheel);
            }

            result.putIfAbsent(variant.weaponTexture(worn), variant.weaponTexture(chosen));
         } else {
            String family = ((Paintable)this.vehicle).paintFamily();
            VehiclePaints.paint(family, worn).ifPresent(a -> VehiclePaints.paint(family, chosen).ifPresent(b -> result.put(a.texture(), b.texture())));
         }

         return result;
      }
   }

   public boolean mouseClicked(double x, double y, int button) {
      int left = this.left();
      int top = this.top();
      if (button == 0 && x >= left + 126 && x < left + 126 + 130 && y >= top + 24 && y < top + 24 + 118) {
         this.dragging = true;
         return true;
      } else {
         return super.mouseClicked(x, y, button);
      }
   }

   public boolean mouseReleased(double x, double y, int button) {
      this.dragging = false;
      return super.mouseReleased(x, y, button);
   }

   public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
      if (this.dragging) {
         this.yaw += dx * 0.02;
         this.pitch = Math.max(-0.2, Math.min(1.4, this.pitch + dy * 0.02));
         return true;
      } else {
         return super.mouseDragged(x, y, button, dx, dy);
      }
   }

   public boolean mouseScrolled(double x, double y, double delta) {
      this.chosen = Math.floorMod(this.chosen - (int)Math.signum(delta), this.paints.size());
      this.refresh();
      return true;
   }

   public boolean isPauseScreen() {
      return false;
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class Opener {
      private Opener() {
      }

      @SubscribeEvent
      public static void setup(FMLClientSetupEvent event) {
         PaintNetwork.clientReceiver = open -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && mc.level.getEntity(open.entity()) instanceof Paintable paintable && paintable.paints().size() > 1) {
               mc.setScreen(new PaintGunScreen(mc.level.getEntity(open.entity())));
            }
         };
      }
   }
}
