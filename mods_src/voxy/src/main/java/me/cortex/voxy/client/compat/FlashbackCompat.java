package me.cortex.voxy.client.compat;

import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Path;
import me.cortex.voxy.common.Logger;
import net.fabricmc.loader.api.FabricLoader;

public class FlashbackCompat {
   public static final boolean FLASHBACK_INSTALLED = FabricLoader.getInstance().isModLoaded("flashback");

   public static Path getReplayStoragePath() {
      return !FLASHBACK_INSTALLED ? null : getReplayStoragePath0();
   }

   private static Path getReplayStoragePath0() {
      try {
         Class<?> flashbackClass = Class.forName("com.moulberry.flashback.Flashback");
         Method getReplayServer = flashbackClass.getMethod("getReplayServer");
         Object replayServer = getReplayServer.invoke(null);
         if (replayServer == null) {
            return null;
         }

         Object meta = replayServer.getClass().getMethod("getMetadata").invoke(replayServer);
         if (meta != null) {
            File path = ((IFlashbackMeta)meta).getVoxyPath();
            if (path != null) {
               Logger.info("Flashback replay server exists and meta exists");
               if (path.exists()) {
                  Logger.info("Flashback voxy path exists in filesystem, using this as lod data source");
                  return path.toPath();
               }

               Logger.warn("Flashback meta had voxy path saved but path doesnt exist");
            }
         }
      } catch (NoSuchMethodException | IllegalAccessException | ClassNotFoundException var5) {
         Logger.warn("Flashback compatibility could not inspect replay metadata", var5);
      } catch (InvocationTargetException var6) {
         Logger.warn("Flashback replay metadata lookup threw an exception", var6.getCause() != null ? var6.getCause() : var6);
      } catch (ClassCastException var7) {
         Logger.warn("Flashback metadata did not implement IFlashbackMeta", var7);
      }

      return null;
   }
}
