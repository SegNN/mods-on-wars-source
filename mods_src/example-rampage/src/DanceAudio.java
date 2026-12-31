package example.rampage;

import io.github.kosmx.emotes.executor.emotePlayer.IEmotePlayer;
import io.github.kosmx.emotes.executor.emotePlayer.IEmotePlayerEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.sounds.EntityBoundSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="examplerampage", value=Dist.CLIENT)
public final class DanceAudio {
    private static final SoundEvent MUSIC = SoundEvent.m_262824_(new ResourceLocation("examplerampage", "rampage1"));
    private static AbstractClientPlayer owner;
    private static IEmotePlayer playing;
    private static EntityBoundSoundInstance sound;

    private static IEmotePlayer current(AbstractClientPlayer player) {
        return player instanceof IEmotePlayerEntity<?> performer ? performer.getEmote() : null;
    }

    @SubscribeEvent public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.m_91087_();
        var level = mc.f_91073_;
        var me = mc.f_91074_;
        boolean ready = level != null && me != null;
        if (sound != null && (!ready || owner.m_213877_() || !level.m_6907_().contains(owner)
                || current(owner) != playing || !Dance.active(playing))) stop(mc);
        if (!ready) return;

        // Only one music channel per listener. Local playback takes priority.
        if (owner == me) return;
        IEmotePlayer local = current(me);
        if (Dance.justStarted(local)) {
            start(mc, me, local);
        } else if (sound == null) {
            double nearest = 16.0 * 16.0;
            AbstractClientPlayer best = null;
            for (var player : level.m_6907_()) {
                double d = me.m_20280_(player);
                if (d < nearest && player != me && Dance.justStarted(current(player))) {
                    best = player;
                    nearest = d;
                }
            }
            if (best != null) start(mc, best, current(best));
        }
    }

    private static void start(Minecraft mc, AbstractClientPlayer dancer, IEmotePlayer emote) {
        if (sound != null) stop(mc);
        owner = dancer;
        playing = emote;
        sound = new EntityBoundSoundInstance(MUSIC, SoundSource.RECORDS, 0.82F, 1.0F, dancer, 1L);
        mc.m_91106_().m_120367_(sound);
    }

    private static void stop(Minecraft mc) {
        mc.m_91106_().m_120399_(sound);
        sound = null;
        owner = null;
        playing = null;
    }
}
