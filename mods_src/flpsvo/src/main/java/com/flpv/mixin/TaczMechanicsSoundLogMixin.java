package com.flpv.mixin;

import java.io.PrintStream;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(
   targets = {"ru.liko.tacz_mechanics.client.sound.SoundSourceTracker"},
   remap = false
)
public abstract class TaczMechanicsSoundLogMixin {
   @Redirect(
      method = {"put"},
      at = @At(
         value = "INVOKE",
         target = "Ljava/io/PrintStream;println(Ljava/lang/String;)V"
      ),
      require = 0
   )
   private static void flpv$quiet(PrintStream var0, String var1) {
   }
}
