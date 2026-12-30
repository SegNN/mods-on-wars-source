package ivf.forge.client.light;

import com.mojang.blaze3d.systems.RenderSystem;
import ivf.forge.client.LightBridge;
import ivf.forge.client.dash.DashRenderer;
import ivf.forge.client.toy.ToyRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class LightRenderEvents {
   private static final Logger LOGGER = LoggerFactory.getLogger(LightRenderEvents.class);
   private static final String BEAMS = System.getProperty("ivf.lights.beams", "auto");
   private static boolean glowBroken;
   private static boolean conesBroken;
   private static boolean sceneBroken;

   private LightRenderEvents() {
   }

   static void release() {
      HeadlightPost.release();
      LampGlow.invalidate();
      GarlandRenderer.invalidate();
      ToyRenderer.invalidate();
      DashRenderer.invalidate();
      LightTextures.invalidate();
      sceneBroken = false;
      conesBroken = false;
      glowBroken = false;
   }

   static boolean postMode() {
      return !BEAMS.equals("cones") && !BEAMS.equals("off") ? !HeadlightPost.broken() : false;
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (event.phase == Phase.START) {
         LightScene.nextFrame();
         GarlandRenderer.begin();
      }
   }

   @SubscribeEvent
   public static void unload(Unload event) {
      if (event.getLevel().isClientSide()) {
         if (RenderSystem.isOnRenderThread()) {
            release();
         } else {
            RenderSystem.recordRenderCall(LightRenderEvents::release);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void stage(RenderLevelStageEvent event) {
      Stage stage = event.getStage();
      if (stage == Stage.AFTER_ENTITIES) {
         GarlandRenderer.shine(false);
         if (sceneBroken) {
            return;
         }

         LightProfiler.begin(LightProfiler.Part.SCENE, false);

         label108: {
            try {
               LightScene.update(event);
               break label108;
            } catch (RuntimeException var10) {
               sceneBroken = true;
               LOGGER.error("IVF headlights: gathering the lights failed; lights are off on this client until the next reload", var10);
            } finally {
               LightProfiler.end(LightProfiler.Part.SCENE);
            }

            return;
         }

         LightProfiler.begin(LightProfiler.Part.GLOW, true);
         if (!glowBroken) {
            try {
               LampGlow.draw(event);
            } catch (RuntimeException var9) {
               glowBroken = true;
               LOGGER.error("IVF headlights: the lamp glow failed and is off until the next reload", var9);
            }
         }

         LightProfiler.end(LightProfiler.Part.GLOW);
      } else if (stage == Stage.AFTER_PARTICLES) {
         GarlandRenderer.shine(true);
         if (sceneBroken || conesBroken || postMode() || BEAMS.equals("off")) {
            return;
         }

         try {
            HeadlightCones.draw(event);
         } catch (RuntimeException var8) {
            conesBroken = true;
            LOGGER.error("IVF headlights: the beam cones failed and are off until the next reload", var8);
         }
      } else if (stage == Stage.AFTER_LEVEL) {
         if (sceneBroken || !postMode()) {
            return;
         }

         LightProfiler.begin(LightProfiler.Part.POST, true);
         HeadlightPost.render(event, LightBridge.shaderPackInUse());
         LightProfiler.end(LightProfiler.Part.POST);
      }
   }
}
