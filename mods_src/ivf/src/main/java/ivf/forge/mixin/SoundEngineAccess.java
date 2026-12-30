package ivf.forge.mixin;

import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({SoundEngine.class})
public interface SoundEngineAccess {
   @Accessor("channelAccess")
   ChannelAccess ivf$channelAccess();

   @Accessor("loaded")
   boolean ivf$loaded();
}
