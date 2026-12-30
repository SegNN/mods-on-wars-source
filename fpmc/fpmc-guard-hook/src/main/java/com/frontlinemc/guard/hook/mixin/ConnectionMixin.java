package com.frontlinemc.guard.hook.mixin;

import com.frontlinemc.guard.hook.net.DirectConnectRouter;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.ChannelFuture;
import java.net.InetAddress;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Redirects the Netty bootstrap call inside
 * {@code Connection#connect(InetSocketAddress, boolean, Connection)}
 * (SRG name {@code m_290025_}) through {@link DirectConnectRouter}.
 */
@Mixin(value = {Connection.class}, remap = false)
public abstract class ConnectionMixin {
    @Redirect(
            method = {"m_290025_"},
            require = 0,
            remap = false,
            at = @At(
                    value = "INVOKE",
                    remap = false,
                    target = "Lio/netty/bootstrap/Bootstrap;connect(Ljava/net/InetAddress;I)Lio/netty/channel/ChannelFuture;"
            )
    )
    private static ChannelFuture fpmcguard$connect(Bootstrap bootstrap, InetAddress address, int port) {
        return DirectConnectRouter.connect(bootstrap, address, port);
    }
}
