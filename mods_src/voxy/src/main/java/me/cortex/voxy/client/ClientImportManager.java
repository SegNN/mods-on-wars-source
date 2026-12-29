package me.cortex.voxy.client;

import java.util.UUID;
import me.cortex.voxy.common.Logger;
import me.cortex.voxy.commonImpl.ImportManager;
import me.cortex.voxy.commonImpl.importers.IDataImporter;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;

public class ClientImportManager extends ImportManager {
   @Override
   protected synchronized ImportManager.ImportTask createImportTask(IDataImporter importer) {
      return new ClientImportManager.ClientImportTask(importer);
   }

   protected class ClientImportTask extends ImportManager.ImportTask {
      private final UUID bossbarUUID = UUID.randomUUID();
      private final LerpingBossEvent bossBar = new LerpingBossEvent(
         this.bossbarUUID, Component.nullToEmpty("Voxy world importer"), 0.0F, BossBarColor.GREEN, BossBarOverlay.PROGRESS, false, false, false
      );

      protected ClientImportTask(IDataImporter importer) {
         super(importer);
         Minecraft.getInstance().execute(() -> Minecraft.getInstance().gui.getBossOverlay().events.put(this.bossBar.getId(), this.bossBar));
      }

      @Override
      protected boolean onUpdate(int completed, int outOf) {
         if (!super.onUpdate(completed, outOf)) {
            return false;
         } else {
            Minecraft.getInstance().execute(() -> {
               this.bossBar.setProgress((float)((double)completed / (double)Math.max(1, outOf)));
               this.bossBar.setName(Component.nullToEmpty("Voxy import: " + completed + "/" + outOf + " chunks"));
            });
            return true;
         }
      }

      @Override
      protected void onCompleted(int total) {
         super.onCompleted(total);
         Minecraft.getInstance()
            .execute(
               () -> {
                  Minecraft.getInstance().gui.getBossOverlay().events.remove(this.bossbarUUID);
                  long delta = Math.max(System.currentTimeMillis() - this.startTime, 1L);
                  String msg = "Voxy world import finished in "
                     + delta / 1000L
                     + " seconds, averaging "
                     + (int)((float)total / ((float)delta / 1000.0F))
                     + " chunks per second";
                  Minecraft.getInstance().gui.getChat().addMessage(Component.literal(msg));
                  Logger.info(msg);
               }
            );
      }
   }
}
