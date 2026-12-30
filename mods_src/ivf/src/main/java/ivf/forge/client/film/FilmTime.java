package ivf.forge.client.film;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.util.function.LongSupplier;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class FilmTime {
   private static final long OFFSET = System.currentTimeMillis() - System.nanoTime() / 1000000L;
   static volatile LongSupplier clock = System::nanoTime;
   private static final Matrix4f VIEW = new Matrix4f();

   private FilmTime() {
   }

   public static long nanos() {
      return clock.getAsLong();
   }

   public static long millis() {
      return clock.getAsLong() / 1000000L + OFFSET;
   }

   public static void stage(RenderLevelStageEvent event) {
      if (event.getStage() != Stage.AFTER_LEVEL) {
         Matrix4f pose = event.getPoseStack().last().pose();
         if (Math.abs(pose.m33() - 1.0F) < 0.001F && Math.abs(pose.m23()) < 0.001F && Math.abs(pose.m30()) + Math.abs(pose.m31()) + Math.abs(pose.m32()) < 2.0F
            )
          {
            VIEW.set(pose);
         }
      }
   }

   public static PoseStack view(RenderLevelStageEvent event) {
      if (event.getStage() != Stage.AFTER_LEVEL) {
         return event.getPoseStack();
      } else {
         RenderSystem.setProjectionMatrix(event.getProjectionMatrix(), VertexSorting.DISTANCE_TO_ORIGIN);
         PoseStack view = new PoseStack();
         view.last().pose().set(VIEW);
         view.last().normal().set(new Matrix3f(VIEW));
         return view;
      }
   }
}
