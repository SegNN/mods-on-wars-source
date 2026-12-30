package ivf.forge.mixin;

import ivf.forge.aircraft.airfield.client.CockpitWeather;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biome.Precipitation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({LevelRenderer.class})
public abstract class CockpitWeatherMixin {
   @Redirect(
      method = {"renderSnowAndRain"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/biome/Biome;getPrecipitationAt(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/biome/Biome$Precipitation;"
      ),
      require = 0
   )
   private Precipitation ivf$noRainDrawnInCockpit(Biome biome, BlockPos pos) {
      return CockpitWeather.covers(pos.getX(), pos.getZ()) ? Precipitation.NONE : biome.getPrecipitationAt(pos);
   }

   @Redirect(
      method = {"tickRain"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/biome/Biome;getPrecipitationAt(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/biome/Biome$Precipitation;"
      ),
      require = 0
   )
   private Precipitation ivf$noSplashInCockpit(Biome biome, BlockPos pos) {
      return CockpitWeather.covers(pos.getX(), pos.getZ()) ? Precipitation.NONE : biome.getPrecipitationAt(pos);
   }

   @Redirect(
      method = {"tickRain"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/multiplayer/ClientLevel;playLocalSound(Lnet/minecraft/core/BlockPos;Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V"
      ),
      require = 0
   )
   private void ivf$muffledRain(ClientLevel level, BlockPos pos, SoundEvent sound, SoundSource source, float volume, float pitch, boolean distance) {
      level.playLocalSound(pos, sound, source, CockpitWeather.sheltered() ? volume * 0.35F : volume, pitch, distance);
   }
}
