package ivf.forge.client.light;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.io.IOException;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class LightClientSetup {
   public static final KeyMapping LIGHTS = new KeyMapping("key.ivf.lights", 76, "key.categories.ivf");
   private static ShaderInstance post;
   private static ShaderInstance copy;

   private LightClientSetup() {
   }

   static ShaderInstance postShader() {
      return post;
   }

   static ShaderInstance copyShader() {
      return copy;
   }

   @SubscribeEvent
   public static void keys(RegisterKeyMappingsEvent event) {
      event.register(LIGHTS);
   }

   @SubscribeEvent
   public static void shaders(RegisterShadersEvent event) throws IOException {
      event.registerShader(
         new ShaderInstance(event.getResourceProvider(), new ResourceLocation("ivf", "headlight_post"), DefaultVertexFormat.POSITION),
         shader -> post = shader
      );
      event.registerShader(
         new ShaderInstance(event.getResourceProvider(), new ResourceLocation("ivf", "headlight_copy"), DefaultVertexFormat.POSITION),
         shader -> copy = shader
      );
   }

   @SubscribeEvent
   public static void reload(RegisterClientReloadListenersEvent event) {
      event.registerReloadListener((ResourceManagerReloadListener)manager -> LightRenderEvents.release());
   }
}
