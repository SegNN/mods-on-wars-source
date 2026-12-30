package ivf.forge.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.io.IOException;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class IvfClientEvents {
   private static final KeyMapping PREVIEW = new KeyMapping(
      "key.ivf.preview", Boolean.getBoolean("ivf.devKeys") ? 297 : InputConstants.UNKNOWN.getValue(), "key.categories.ivf"
   );
   private static ShaderInstance modelShader;
   private static ShaderInstance instanceShader;
   private static ShaderInstance translucentShader;
   private static ShaderInstance projectileShader;
   private static ShaderInstance sourceParticleShader;
   private static ShaderInstance inspectionCrewShader;
   private static ShaderInstance inspectionCrewCompositeShader;

   private IvfClientEvents() {
   }

   public static ShaderInstance shader() {
      return modelShader;
   }

   static ShaderInstance instanceShader() {
      return instanceShader;
   }

   static ShaderInstance shader(boolean translucent) {
      return translucent ? translucentShader : modelShader;
   }

   static ShaderInstance projectileShader() {
      return projectileShader;
   }

   public static ShaderInstance sourceParticleShader() {
      return sourceParticleShader;
   }

   static ShaderInstance inspectionCrewShader() {
      return inspectionCrewShader;
   }

   static ShaderInstance inspectionCrewCompositeShader() {
      return inspectionCrewCompositeShader;
   }

   @SubscribeEvent
   public static void registerKeys(RegisterKeyMappingsEvent event) {
      event.register(PREVIEW);
      InspectionClient.register();
      WelderClient.register();
   }

   @SubscribeEvent
   public static void registerShaders(RegisterShadersEvent event) throws IOException {
      InspectionClient.register();
      event.registerShader(
         new ShaderInstance(event.getResourceProvider(), new ResourceLocation("ivf", "model"), DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL),
         shader -> modelShader = shader
      );
      event.registerShader(
         new ShaderInstance(event.getResourceProvider(), new ResourceLocation("ivf", "model_instances"), DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL),
         shader -> instanceShader = shader
      );
      event.registerShader(
         new ShaderInstance(event.getResourceProvider(), new ResourceLocation("ivf", "model_translucent"), DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL),
         shader -> translucentShader = shader
      );
      event.registerShader(
         new ShaderInstance(event.getResourceProvider(), new ResourceLocation("mts", "mts_entity_lights"), DefaultVertexFormat.NEW_ENTITY),
         shader -> projectileShader = shader
      );
      event.registerShader(
         new ShaderInstance(event.getResourceProvider(), new ResourceLocation("ivf", "source_particle"), DefaultVertexFormat.PARTICLE),
         shader -> sourceParticleShader = shader
      );
      event.registerShader(
         new ShaderInstance(event.getResourceProvider(), new ResourceLocation("ivf", "inspection_crew"), DefaultVertexFormat.NEW_ENTITY),
         shader -> inspectionCrewShader = shader
      );
      event.registerShader(
         new ShaderInstance(
            event.getResourceProvider(), new ResourceLocation("ivf", "inspection_crew_composite"), DefaultVertexFormat.POSITION_TEX
         ),
         shader -> inspectionCrewCompositeShader = shader
      );
   }

   @SubscribeEvent
   public static void reloadListeners(RegisterClientReloadListenersEvent event) {
      event.registerReloadListener((ResourceManagerReloadListener)manager -> ForgeModelResources.reload());
      event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener)DashboardStyle::reload);
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT}
   )
   public static final class Tick {
      private Tick() {
      }

      @SubscribeEvent
      public static void unload(Unload event) {
         if (event.getLevel().isClientSide()) {
            if (RenderSystem.isOnRenderThread()) {
               ForgeModelResources.reload();
            } else {
               RenderSystem.recordRenderCall(ForgeModelResources::reload);
            }
         }
      }

      @SubscribeEvent
      public static void tick(ClientTickEvent event) {
         if (event.phase == Phase.END) {
            Minecraft mc = Minecraft.getInstance();

            while (IvfClientEvents.PREVIEW.consumeClick()) {
               if (mc.level != null && mc.screen == null) {
                  mc.setScreen(new OcpPreviewScreen());
               }
            }
         }
      }
   }
}
