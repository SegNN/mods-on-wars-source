package me.cortex.voxy.client.mixin;

import java.io.InputStream;
import java.util.List;
import java.util.Set;
import me.cortex.voxy.common.Logger;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public class ClientVoxyMixinPlugin implements IMixinConfigPlugin {
   private static boolean sodiumLegacy = true;
   private static boolean valkyrienSkiesInstalled;
   private static boolean nvidiumInstalled;
   private static boolean flashbackInstalled;

   public void onLoad(String mixinPackage) {
      valkyrienSkiesInstalled = FabricLoader.getInstance().isModLoaded("valkyrienskies");
      nvidiumInstalled = FabricLoader.getInstance().isModLoaded("nvidium");
      flashbackInstalled = FabricLoader.getInstance().isModLoaded("flashback");

      try (InputStream stream = this.getClass().getClassLoader().getResourceAsStream("me/jellysquid/mods/sodium/client/render/SodiumWorldRenderer.class")) {
         if (stream != null) {
            ClassReader reader = new ClassReader(stream);
            ClassNode node = new ClassNode();
            reader.accept(node, 0);

            for (MethodNode method : node.methods) {
               if (method.name.equals("drawChunkLayer") && method.desc.contains("ChunkRenderMatrices")) {
                  sodiumLegacy = false;
                  break;
               }
            }
         } else {
            Logger.error("SodiumWorldRenderer class not found");
         }
      } catch (Exception var9) {
         Logger.error(var9);
      }
   }

   public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
      if (mixinClassName.endsWith("flashback.MixinFlashbackMeta") || mixinClassName.endsWith("flashback.MixinFlashbackRecorder")) {
         return flashbackInstalled;
      } else {
         return mixinClassName.endsWith("nvidium.MixinRenderPipeline") ? nvidiumInstalled : true;
      }
   }

   public List<String> getMixins() {
      return valkyrienSkiesInstalled && !nvidiumInstalled
         ? List.of(sodiumLegacy ? "sodium.MixinSodiumWorldRendererLegacy" : "sodium.MixinSodiumWorldRenderer")
         : List.of("sodium.MixinDefaultChunkRenderer");
   }

   public String getRefMapperConfig() {
      return null;
   }

   public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
   }

   public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
   }

   public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
   }
}
