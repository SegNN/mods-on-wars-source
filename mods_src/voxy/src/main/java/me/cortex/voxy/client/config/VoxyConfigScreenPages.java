package me.cortex.voxy.client.config;

import com.google.common.collect.ImmutableList;
import java.util.ArrayList;
import java.util.List;
import me.cortex.voxy.client.ClientSessionEvents;
import me.cortex.voxy.client.core.IGetVoxyRenderSystem;
import me.cortex.voxy.client.core.SSAO;
import me.cortex.voxy.client.core.VoxyRenderSystem;
import me.cortex.voxy.client.core.util.IrisUtil;
import me.cortex.voxy.commonImpl.VoxyCommon;
import me.cortex.voxy.commonImpl.VoxyInstance;
import me.jellysquid.mods.sodium.client.gui.options.OptionFlag;
import me.jellysquid.mods.sodium.client.gui.options.OptionGroup;
import me.jellysquid.mods.sodium.client.gui.options.OptionImpact;
import me.jellysquid.mods.sodium.client.gui.options.OptionImpl;
import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import me.jellysquid.mods.sodium.client.gui.options.control.CyclingControl;
import me.jellysquid.mods.sodium.client.gui.options.control.SliderControl;
import me.jellysquid.mods.sodium.client.gui.options.control.TickBoxControl;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;

public abstract class VoxyConfigScreenPages {
   private static final Component[] SSAO_MODE_LABELS = new Component[]{
      Component.translatable("voxy.config.general.ssao_mode.auto"),
      Component.translatable("voxy.config.general.ssao_mode.basic"),
      Component.translatable("voxy.config.general.ssao_mode.better"),
      Component.translatable("voxy.config.general.ssao_mode.best")
   };
   public static OptionPage voxyOptionPage = null;
   private static final int SUBDIV_IN_MAX = 100;
   private static final double SUBDIV_MIN = 28.0;
   private static final double SUBDIV_MAX = 256.0;
   private static final double SUBDIV_CONST = Math.log(9.142857142857142) / Math.log(2.0);

   private VoxyConfigScreenPages() {
   }

   public static OptionPage page() {
      List<OptionGroup> groups = new ArrayList<>();
      VoxyConfig storage = VoxyConfig.CONFIG;
      groups.add(
         OptionGroup.createBuilder()
            .add(
               OptionImpl.createBuilder(boolean.class, storage)
                  .setName(Component.translatable("voxy.config.general.enabled"))
                  .setTooltip(Component.translatable("voxy.config.general.enabled.tooltip"))
                  .setControl(TickBoxControl::new)
                  .setBinding((s, v) -> {
                     s.enabled = v;
                     if (v && ClientSessionEvents.inSession) {
                        VoxyCommon.createInstance();
                     }

                     if (!v) {
                        IGetVoxyRenderSystem vrsh = (IGetVoxyRenderSystem)Minecraft.getInstance().levelRenderer;
                        if (vrsh != null) {
                           vrsh.voxy$shutdownRenderer();
                        }

                        VoxyCommon.shutdownInstance();
                     }

                     try {
                        IrisUtil.reload();
                     } catch (Throwable var3) {
                     }
                  }, s -> s.enabled)
                  .setFlags(new OptionFlag[]{OptionFlag.REQUIRES_RENDERER_RELOAD})
                  .build()
            )
            .build()
      );
      groups.add(
         OptionGroup.createBuilder()
            .add(
               OptionImpl.createBuilder(int.class, storage)
                  .setName(Component.translatable("voxy.config.general.serviceThreads"))
                  .setTooltip(Component.translatable("voxy.config.general.serviceThreads.tooltip"))
                  .setControl(
                     opt -> new SliderControl(opt, 1, Runtime.getRuntime().availableProcessors() * 2, 1, v -> Component.literal(Integer.toString(v)))
                  )
                  .setBinding((s, v) -> {
                     s.serviceThreads = v;
                     VoxyInstance instance = VoxyCommon.getInstance();
                     if (instance != null) {
                        instance.updateDedicatedThreads();
                     }
                  }, s -> s.serviceThreads)
                  .setImpact(OptionImpact.HIGH)
                  .build()
            )
            .add(
               OptionImpl.createBuilder(boolean.class, storage)
                  .setName(Component.translatable("voxy.config.general.useSodiumBuilder"))
                  .setTooltip(Component.translatable("voxy.config.general.useSodiumBuilder.tooltip"))
                  .setControl(TickBoxControl::new)
                  .setImpact(OptionImpact.VARIES)
                  .setFlags(new OptionFlag[]{OptionFlag.REQUIRES_RENDERER_RELOAD})
                  .setBinding((s, v) -> {
                     s.dontUseSodiumBuilderThreads = !v;
                     VoxyInstance instance = VoxyCommon.getInstance();
                     if (instance != null) {
                        instance.updateDedicatedThreads();
                     }
                  }, s -> !s.dontUseSodiumBuilderThreads)
                  .build()
            )
            .add(
               OptionImpl.createBuilder(boolean.class, storage)
                  .setName(Component.translatable("voxy.config.general.ingest"))
                  .setTooltip(Component.translatable("voxy.config.general.ingest.tooltip"))
                  .setControl(TickBoxControl::new)
                  .setBinding((s, v) -> s.ingestEnabled = v, s -> s.ingestEnabled)
                  .setImpact(OptionImpact.MEDIUM)
                  .build()
            )
            .build()
      );
      groups.add(
         OptionGroup.createBuilder()
            .add(
               OptionImpl.createBuilder(boolean.class, storage)
                  .setName(Component.translatable("voxy.config.general.rendering"))
                  .setTooltip(Component.translatable("voxy.config.general.rendering.tooltip"))
                  .setControl(TickBoxControl::new)
                  .setBinding((s, v) -> {
                     s.enableRendering = v;
                     IGetVoxyRenderSystem vrsh = (IGetVoxyRenderSystem)Minecraft.getInstance().levelRenderer;
                     if (vrsh != null) {
                        if (v) {
                           vrsh.voxy$createRenderer();
                        } else {
                           vrsh.voxy$shutdownRenderer();
                        }
                     }

                     try {
                        IrisUtil.reload();
                     } catch (Throwable var4) {
                     }
                  }, s -> s.enableRendering)
                  .setImpact(OptionImpact.HIGH)
                  .setFlags(new OptionFlag[]{OptionFlag.REQUIRES_RENDERER_RELOAD})
                  .build()
            )
            .add(
               OptionImpl.createBuilder(int.class, storage)
                  .setName(Component.translatable("voxy.config.general.subDivisionSize"))
                  .setTooltip(Component.translatable("voxy.config.general.subDivisionSize.tooltip"))
                  .setControl(opt -> new SliderControl(opt, 0, 100, 1, v -> Component.literal(Integer.toString(Math.round(ln2subDiv(v))))))
                  .setBinding((s, v) -> s.subDivisionSize = ln2subDiv(v), s -> subDiv2ln(s.subDivisionSize))
                  .setImpact(OptionImpact.HIGH)
                  .build()
            )
            .add(
               OptionImpl.createBuilder(int.class, storage)
                  .setName(Component.translatable("voxy.config.general.renderDistance"))
                  .setTooltip(Component.translatable("voxy.config.general.renderDistance.tooltip"))
                  .setControl(opt -> new SliderControl(opt, 10, 1024, 1, v -> Component.literal(Integer.toString(v * 2))))
                  .setBinding((s, v) -> {
                     s.sectionRenderDistance = (int)((float)v.intValue() / 16.0F);
                     IGetVoxyRenderSystem vrsh = (IGetVoxyRenderSystem)Minecraft.getInstance().levelRenderer;
                     if (vrsh != null) {
                        VoxyRenderSystem vrs = vrsh.voxy$getRenderSystem();
                        if (vrs != null) {
                           vrs.setRenderDistance((float)s.sectionRenderDistance);
                        }
                     }
                  }, s -> Math.round((float)(s.sectionRenderDistance * 16)))
                  .setImpact(OptionImpact.LOW)
                  .setFlags(new OptionFlag[]{OptionFlag.REQUIRES_RENDERER_RELOAD})
                  .build()
            )
            .build()
      );
      groups.add(
         OptionGroup.createBuilder()
            .add(
               OptionImpl.createBuilder(boolean.class, storage)
                  .setName(Component.translatable("voxy.config.general.render_fog"))
                  .setTooltip(Component.translatable("voxy.config.general.render_fog.tooltip"))
                  .setControl(TickBoxControl::new)
                  .setBinding((s, v) -> s.renderVanillaFog = v, s -> s.renderVanillaFog)
                  .setFlags(new OptionFlag[]{OptionFlag.REQUIRES_RENDERER_RELOAD})
                  .build()
            )
            .add(
               OptionImpl.<VoxyConfig, SSAO.SSAOMode>createBuilder(SSAO.SSAOMode.class, storage)
                  .setName(Component.translatable("voxy.config.general.ssao_mode"))
                  .setTooltip(Component.translatable("voxy.config.general.ssao_mode.tooltip"))
                  .setControl(opt -> new CyclingControl<>(opt, SSAO.SSAOMode.class, SSAO_MODE_LABELS))
                  .setBinding((s, v) -> {
                     s.setSSAOMode(v);
                     reloadActiveRenderer();
                  }, VoxyConfig::getSSAOMode)
                  .setImpact(OptionImpact.HIGH)
                  .setFlags(new OptionFlag[]{OptionFlag.REQUIRES_RENDERER_RELOAD})
                  .build()
            )
            .build()
      );
      return new OptionPage(Component.translatable("voxy.config.title"), ImmutableList.copyOf(groups));
   }

   private static void reloadActiveRenderer() {
      try {
         Minecraft minecraft = Minecraft.getInstance();
         IGetVoxyRenderSystem renderer = (IGetVoxyRenderSystem)minecraft.levelRenderer;
         if (renderer != null && minecraft.level != null && VoxyConfig.CONFIG.isRenderingEnabled()) {
            renderer.voxy$shutdownRenderer();
            renderer.voxy$createRenderer();
         }
      } catch (Throwable var3) {
      }

      try {
         IrisUtil.reload();
      } catch (Throwable var2) {
      }
   }

   private static float ln2subDiv(int in) {
      return (float)(28.0 * Math.pow(2.0, SUBDIV_CONST * ((double)in / 100.0)));
   }

   private static int subDiv2ln(float in) {
      return (int)(Math.log((double)in / 28.0) / Math.log(2.0) / SUBDIV_CONST * 100.0);
   }
}
