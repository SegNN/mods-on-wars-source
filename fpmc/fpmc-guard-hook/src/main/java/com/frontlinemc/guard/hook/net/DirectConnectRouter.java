package com.frontlinemc.guard.hook.net;

import io.netty.bootstrap.Bootstrap;
import io.netty.channel.ChannelFuture;
import java.io.IOException;
import java.net.DatagramSocket;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Optional "direct route" support for game and voice-chat sockets.
 *
 * <p>When {@code FPMC_DIRECT_BIND} contains a public IPv4 address, an outgoing
 * game connection is first probed with a temporary TCP socket bound to that
 * address. If the probe succeeds, the Netty {@link Bootstrap} and the voice
 * chat sockets are also bound to it so the traffic bypasses the VPN. On any
 * failure the connection falls back to the normal, VPN-routed path.</p>
 */
public final class DirectConnectRouter {
    private static final Pattern IPV4_LITERAL = Pattern.compile("\\d{1,3}(\\.\\d{1,3}){3}");
    private static final String ENV_DIRECT_BIND = "FPMC_DIRECT_BIND";
    private static final int DIRECT_PROBE_TIMEOUT_MS = 3000;

    /** Local address that successfully routed the last game connection. */
    private static volatile InetAddress directBindAddress;

    /** Remote address -> whether the direct route worked for it. */
    private static final Map<InetAddress, Boolean> directRouteResults = new ConcurrentHashMap<>();

    /** Remote voice-chat address for the current thread (set around socket open). */
    private static final ThreadLocal<InetAddress> voiceTarget = new ThreadLocal<>();

    private DirectConnectRouter() {
    }

    /**
     * Parses a dotted IPv4 literal and rejects special-purpose addresses.
     */
    public static InetAddress parseIpv4Literal(String text) {
        if (text == null) {
            return null;
        }
        String trimmed = text.trim();
        if (!trimmed.matches(IPV4_LITERAL.pattern())) {
            return null;
        }
        try {
            InetAddress address = InetAddress.getByName(trimmed);
            if (!(address instanceof Inet4Address)
                    || address.isLoopbackAddress()
                    || address.isAnyLocalAddress()
                    || address.isMulticastAddress()
                    || address.isLinkLocalAddress()) {
                return null;
            }
            return address;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    /**
     * Returns true only for a globally routable IPv4 address (also rejects
     * site-local addresses such as 192.168.x.x / 10.x.x.x).
     */
    public static boolean isPublicIpv4(InetAddress address) {
        return address instanceof Inet4Address
                && !address.isLoopbackAddress()
                && !address.isSiteLocalAddress()
                && !address.isLinkLocalAddress()
                && !address.isAnyLocalAddress()
                && !address.isMulticastAddress();
    }

    /**
     * Tries to open a TCP connection from {@code local} to {@code remote:port}.
     *
     * @return {@code null} on success, otherwise a human-readable error string
     */
    public static String probeDirectConnect(InetAddress local, InetAddress remote, int port, int timeoutMs) {
        try (Socket socket = new Socket()) {
            socket.bind(new InetSocketAddress(local, 0));
            socket.connect(new InetSocketAddress(remote, port), timeoutMs);
            return null;
        } catch (IOException | RuntimeException e) {
            return e.getClass().getSimpleName()
                    + (e.getMessage() == null ? "" : ": " + e.getMessage());
        }
    }

    /**
     * Intercepts {@code Bootstrap.connect(InetAddress, int)} in
     * {@code net.minecraft.network.Connection}.
     */
    public static ChannelFuture connect(Bootstrap bootstrap, InetAddress remote, int port) {
        InetAddress local = parseIpv4Literal(System.getenv(ENV_DIRECT_BIND));
        if (local == null || !isPublicIpv4(remote)) {
            return bootstrap.connect(remote, port);
        }
        return connectDirect(bootstrap, local, remote, port, DIRECT_PROBE_TIMEOUT_MS);
    }

    static ChannelFuture connectDirect(Bootstrap bootstrap, InetAddress local, InetAddress remote,
                                       int port, int timeoutMs) {
        String error = probeDirectConnect(local, remote, port, timeoutMs);
        if (error == null) {
            directBindAddress = local;
            directRouteResults.put(remote, Boolean.TRUE);
            System.out.println("[FrontPole Net] Сервер " + remote.getHostAddress() + ":" + port
                    + ": соединение через обычную сеть (" + local.getHostAddress() + "), мимо VPN.");
            return bootstrap.localAddress(new InetSocketAddress(local, 0)).connect(remote, port);
        }
        directRouteResults.put(remote, Boolean.FALSE);
        System.out.println("[FrontPole Net] Соединение мимо VPN не прошло (" + error
                + "), подключение как обычно, через VPN.");
        return bootstrap.connect(remote, port);
    }

    /**
     * Sets (or clears, with {@code null}) the voice-chat target address for the
     * calling thread. Called from the voicechat mixins around socket creation.
     */
    public static void setVoiceTarget(InetAddress address) {
        if (address == null) {
            voiceTarget.remove();
        } else {
            voiceTarget.set(address);
        }
    }

    /**
     * Creates a UDP socket for the voice chat. It binds to the direct-route
     * address only if the game connection to the same server also went direct.
     */
    public static DatagramSocket createVoiceSocket() throws SocketException {
        InetAddress target = voiceTarget.get();
        InetAddress local = directBindAddress;
        if (target == null || !isPublicIpv4(target)) {
            return new DatagramSocket();
        }
        if (local == null || Boolean.FALSE.equals(directRouteResults.get(target))) {
            if (parseIpv4Literal(System.getenv(ENV_DIRECT_BIND)) != null) {
                System.out.println("[FrontPole Net] Голосовой чат " + target.getHostAddress()
                        + ": через VPN, как и игра.");
            }
            return new DatagramSocket();
        }
        return createVoiceSocket(local, target);
    }

    static DatagramSocket createVoiceSocket(InetAddress local, InetAddress target) throws SocketException {
        try {
            DatagramSocket socket = new DatagramSocket(new InetSocketAddress(local, 0));
            System.out.println("[FrontPole Net] Голосовой чат " + target.getHostAddress()
                    + ": через обычную сеть (" + local.getHostAddress() + "), мимо VPN.");
            return socket;
        } catch (IOException | RuntimeException e) {
            String detail = e.getClass().getSimpleName()
                    + (e.getMessage() == null ? "" : ": " + e.getMessage());
            System.out.println("[FrontPole Net] Голосовой чат мимо VPN не прошёл (" + detail
                    + "), как обычно, через VPN.");
            return new DatagramSocket();
        }
    }
}
