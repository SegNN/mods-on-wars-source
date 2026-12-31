package example.rampage;

import java.util.UUID;
import io.github.kosmx.emotes.executor.emotePlayer.IEmotePlayer;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;

final class Dance {
    static final UUID ID = UUID.fromString("ac8fbd4c-9a9e-4ef0-81c3-2057e6bf334e");

    static boolean active(IEmotePlayer emote) {
        return emote != null && emote.isRunning() && ID.equals(emote.getData().getUuid());
    }

    static boolean justStarted(IEmotePlayer emote) {
        // This Emotecraft build subclasses KeyframeAnimationPlayer. Do not start
        // a track at zero if the client first sees a player halfway through.
        return active(emote) && emote instanceof KeyframeAnimationPlayer p && p.getCurrentTick() <= 4;
    }
}
