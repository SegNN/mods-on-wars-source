package ivf.forge.aircraft.frame;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class Surface {
   private Surface() {
   }

   public static LevelChunk chunk(Level level, int x, int z) {
      return level.getChunkSource().getChunkNow(x >> 4, z >> 4);
   }

   public static double top(Level level, double x, double z) {
      int bx = (int)Math.floor(x);
      int bz = (int)Math.floor(z);
      LevelChunk chunk = chunk(level, bx, bz);
      return chunk != null && !chunk.isEmpty() ? chunk.getHeight(Types.MOTION_BLOCKING, bx & 15, bz & 15) + 1 : Double.NaN;
   }
}
