package com.raiiiden.warborn.client.shader;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.raiiiden.warborn.common.item.WBArmorItem;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class ShaderRegistry {
   private static final ShaderRegistry INSTANCE = new ShaderRegistry();
   private static String cachedPassesFieldName = null;
   private final Map<String, ShaderRegistry.ShaderEntry> shaders = new LinkedHashMap<>();
   private String currentActiveShader = null;
   private boolean isProcessing = false;
   private long lastExternalShutdownAttempt = 0L;
   private int externalShutdownCount = 0;
   private static final long SHUTDOWN_ATTEMPT_WINDOW_MS = 5000L;
   private boolean suppressWarnings = false;

   private ShaderRegistry() {
   }

   public static ShaderRegistry getInstance() {
      return INSTANCE;
   }

   public static List<PostPass> getPasses(PostChain chain) {
      try {
         if (cachedPassesFieldName != null) {
            try {
               Field f = PostChain.class.getDeclaredField(cachedPassesFieldName);
               f.setAccessible(true);
               Object v = f.get(chain);
               if (v instanceof List) {
                  return (List<PostPass>)v;
               }

               cachedPassesFieldName = null;
            } catch (Throwable var10) {
               cachedPassesFieldName = null;
            }
         }

         String[] names = new String[]{"passes", "f_110007_", "m_110007_"};

         for (String name : names) {
            try {
               Field f = PostChain.class.getDeclaredField(name);
               f.setAccessible(true);
               Object v = f.get(chain);
               if (v instanceof List) {
                  cachedPassesFieldName = name;
                  return (List<PostPass>)v;
               }
            } catch (Throwable var9) {
            }
         }

         for (Field f : PostChain.class.getDeclaredFields()) {
            try {
               if (List.class.isAssignableFrom(f.getType())) {
                  f.setAccessible(true);
                  Object v = f.get(chain);
                  if (v instanceof List<?> list && !list.isEmpty() && list.get(0) instanceof PostPass) {
                     cachedPassesFieldName = f.getName();
                     return (List<PostPass>)v;
                  }
               }
            } catch (Throwable var8) {
            }
         }
      } catch (Throwable var11) {
      }

      return List.of();
   }

   public Set<String> getRegisteredShaderIds() {
      return new HashSet<>(this.shaders.keySet());
   }

   public boolean isShaderActive(String id) {
      ShaderRegistry.ShaderEntry entry = this.shaders.get(id);
      return entry == null ? false : entry.activationCondition.test(Minecraft.getInstance());
   }

   public boolean isShaderForceEnabled(String id) {
      ShaderRegistry.ShaderEntry entry = this.shaders.get(id);
      return entry == null ? false : Boolean.TRUE.equals(entry.forceEnabled);
   }

   public boolean setShaderEnabled(String id, boolean enabled) {
      ShaderRegistry.ShaderEntry entry = this.shaders.get(id);
      if (entry == null) {
         return false;
      } else {
         entry.forceEnabled = enabled;
         if (!enabled && id.equals(this.currentActiveShader)) {
            try {
               Minecraft.getInstance().gameRenderer.shutdownEffect();
            } catch (Throwable var5) {
            }

            this.currentActiveShader = null;
         }

         return true;
      }
   }

   public int removeShadersByPrefix(String prefix) {
      List<String> toRemove = new ArrayList<>();

      for (String id : this.shaders.keySet()) {
         if (id.startsWith(prefix)) {
            toRemove.add(id);
         }
      }

      for (String idx : toRemove) {
         this.unregisterShader(idx);
      }

      return toRemove.size();
   }

   public boolean registerShader(String id, ResourceLocation shaderLocation, Predicate<Minecraft> activationCondition, Consumer<PostChain> configurer) {
      if (this.shaders.containsKey(id)) {
         return false;
      } else {
         this.shaders.put(id, new ShaderRegistry.ShaderEntry(shaderLocation, activationCondition, configurer));
         return true;
      }
   }

   public void unregisterShader(String id) {
      ShaderRegistry.ShaderEntry entry = this.shaders.remove(id);
      if (entry != null && id.equals(this.currentActiveShader)) {
         try {
            Minecraft.getInstance().gameRenderer.shutdownEffect();
         } catch (Throwable var4) {
         }

         this.currentActiveShader = null;
      }
   }

   public void onExternalShutdownAttempt() {
      long now = System.currentTimeMillis();
      if (now - this.lastExternalShutdownAttempt > 5000L) {
         this.externalShutdownCount = 0;
         this.suppressWarnings = false;
      }

      this.lastExternalShutdownAttempt = now;
      this.externalShutdownCount++;
      if (this.externalShutdownCount >= 1 && !this.suppressWarnings) {
         System.err
            .println("[Warborn] Shader shutdown attempts detected " + this.externalShutdownCount + " times. Suppressing further warnings for this session.");
         this.suppressWarnings = true;
         StackTraceElement[] stack = Thread.currentThread().getStackTrace();

         for (StackTraceElement element : stack) {
            String className = element.getClassName();
            if (!className.startsWith("com.raiiiden.warborn")
               && !className.startsWith("net.minecraft")
               && !className.startsWith("java.")
               && !className.contains("EventBus")
               && !className.contains("mixin")) {
               System.err.println("[Warborn] Likely culprit: " + className + "." + element.getMethodName());
               break;
            }
         }
      } else if (!this.suppressWarnings) {
         System.err.println("[Warborn] External shader shutdown blocked (" + this.externalShutdownCount + " attempts)");
      }
   }

   public void processShaders() {
      if (!this.isProcessing) {
         this.isProcessing = true;

         try {
            this.processShaders_Internal();
         } finally {
            this.isProcessing = false;
         }
      }
   }

   private void processShaders_Internal() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && mc.player != null) {
         GameRenderer renderer = mc.gameRenderer;
         RenderTarget mainTarget = mc.getMainRenderTarget();
         ItemStack helmet = mc.player.getItemBySlot(EquipmentSlot.HEAD);
         if (helmet.getItem() instanceof WBArmorItem wbArmorItem && wbArmorItem.isTopOpen(helmet)) {
            if (this.currentActiveShader != null) {
               try {
                  renderer.shutdownEffect();
               } catch (Throwable var14) {
               }

               this.currentActiveShader = null;
            }
         } else {
            String shaderToActivate = null;
            ShaderRegistry.ShaderEntry entryToActivate = null;

            for (Entry<String, ShaderRegistry.ShaderEntry> e : this.shaders.entrySet()) {
               ShaderRegistry.ShaderEntry se = e.getValue();
               boolean forceEnabled = Boolean.TRUE.equals(se.forceEnabled);
               boolean forceDisabled = Boolean.FALSE.equals(se.forceEnabled);
               boolean cond = se.activationCondition.test(mc);
               boolean shouldBeActive = cond && !forceDisabled || forceEnabled;
               if (shouldBeActive) {
                  shaderToActivate = e.getKey();
                  entryToActivate = se;
                  break;
               }
            }

            if (shaderToActivate == null) {
               if (this.currentActiveShader != null) {
                  try {
                     renderer.shutdownEffect();
                  } catch (Throwable var15) {
                  }

                  this.currentActiveShader = null;
               }
            } else if (!shaderToActivate.equals(this.currentActiveShader)) {
               try {
                  renderer.shutdownEffect();
               } catch (Throwable var21) {
               }

               try {
                  renderer.loadEffect(entryToActivate.shaderLocation);
               } catch (Throwable var20) {
                  this.currentActiveShader = null;
                  return;
               }

               PostChain effect = renderer.currentEffect();
               if (effect != null) {
                  try {
                     entryToActivate.configurer.accept(effect);
                  } catch (Throwable var19) {
                  }
               }

               try {
                  mainTarget.bindWrite(true);
               } catch (Throwable var18) {
               }

               try {
                  RenderSystem.bindTextureForSetup(mainTarget.getColorTextureId());
               } catch (Throwable var17) {
               }

               try {
                  RenderSystem.bindTextureForSetup(mainTarget.getDepthTextureId());
               } catch (Throwable var16) {
               }

               this.currentActiveShader = shaderToActivate;
            }
         }
      }
   }

   private static class ShaderEntry {
      final ResourceLocation shaderLocation;
      final Predicate<Minecraft> activationCondition;
      final Consumer<PostChain> configurer;
      Boolean forceEnabled = null;

      ShaderEntry(ResourceLocation shaderLocation, Predicate<Minecraft> activationCondition, Consumer<PostChain> configurer) {
         this.shaderLocation = shaderLocation;
         this.activationCondition = activationCondition;
         this.configurer = configurer;
      }
   }
}
