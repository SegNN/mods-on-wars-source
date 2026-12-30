package com.flpv.client.guitar;

import com.flpv.client.kpk.AppHostScreen;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.network.chat.Component;

public final class GuitarScreen extends AppHostScreen {
   public GuitarScreen() {
      super(Component.literal("Гитара"), GuitarApp::new);
   }

   public void onFilesDrop(List<Path> var1) {
      this.app.filesDropped(var1);
   }

   public void tick() {
      if (!GuitarClient.mayPlay() && this.minecraft != null) {
         this.minecraft.setScreen(null);
      }
   }
}
