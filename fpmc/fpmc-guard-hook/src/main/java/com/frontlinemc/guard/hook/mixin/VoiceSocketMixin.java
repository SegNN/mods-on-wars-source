package com.frontlinemc.guard.hook.mixin;

import com.frontlinemc.guard.hook.net.DirectConnectRouter;
import java.net.DatagramSocket;
import java.net.SocketException;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Replaces the plain {@code new DatagramSocket()} in the voice chat socket
 * implementation with the direct-route-aware factory.
 */
@Pseudo
@Mixin(targets = {"de.maxhenkel.voicechat.plugins.impl.ClientVoicechatSocketImpl"}, remap = false)
public abstract class VoiceSocketMixin {
    @Redirect(
            method = {"open"},
            require = 0,
            remap = false,
            at = @At(
                    value = "NEW",
                    remap = false,
                    target = "()Ljava/net/DatagramSocket;"
            )
    )
    private DatagramSocket fpmcguard$newSocket() throws SocketException {
        return DirectConnectRouter.createVoiceSocket();
    }
}
