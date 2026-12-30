package com.frontlinemc.guard.hook.mixin;

import com.frontlinemc.guard.hook.net.DirectConnectRouter;
import de.maxhenkel.voicechat.api.ClientVoicechatSocket;
import java.net.InetAddress;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Publishes the voice-chat server address to {@link DirectConnectRouter} for
 * the duration of {@code ClientVoicechatSocket.open()}, so the socket mixin
 * knows which remote address the UDP socket will talk to.
 */
@Pseudo
@Mixin(targets = {"de.maxhenkel.voicechat.voice.client.ClientVoicechatConnection"}, remap = false)
public abstract class VoiceConnectionMixin {
    @Shadow(remap = false)
    @Final
    private InetAddress address;

    @Redirect(
            method = {"<init>"},
            require = 0,
            remap = false,
            at = @At(
                    value = "INVOKE",
                    remap = false,
                    target = "Lde/maxhenkel/voicechat/api/ClientVoicechatSocket;open()V"
            )
    )
    private void fpmcguard$open(ClientVoicechatSocket socket) throws Exception {
        DirectConnectRouter.setVoiceTarget(this.address);
        try {
            socket.open();
        } finally {
            DirectConnectRouter.setVoiceTarget(null);
        }
    }
}
