package store.frontpolemc.servers.mixin;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.Optional;
import net.minecraft.client.multiplayer.resolver.ResolvedServerAddress;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.multiplayer.resolver.ServerNameResolver;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import store.frontpolemc.servers.DohResolver;

@Mixin({ServerNameResolver.class})
public abstract class ServerNameResolverMixin {
    private static final boolean DOH_ONLY = Boolean.getBoolean("fpservers.dohOnly");

    @Inject(
        method = {"resolveAddress"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private void fpservers$dohFallback(ServerAddress address, CallbackInfoReturnable<Optional<ResolvedServerAddress>> cir) {
        if (!((Optional)cir.getReturnValue()).isPresent() || DOH_ONLY) {
            try {
                String host = address.getHost();
                if (isLiteralIp(host)) {
                    return;
                }

                InetAddress ip = DohResolver.resolve(host);
                if (ip != null) {
                    cir.setReturnValue(Optional.of(ResolvedServerAddress.from(new InetSocketAddress(ip, address.getPort()))));
                }
            } catch (Throwable var5) {
            }
        }
    }

    private static boolean isLiteralIp(String host) {
        return host.indexOf(58) >= 0 || host.matches("[0-9.]+");
    }
}
