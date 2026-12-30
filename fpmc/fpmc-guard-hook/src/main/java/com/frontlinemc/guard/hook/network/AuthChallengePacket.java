package com.frontlinemc.guard.hook.network;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/**
 * Server-to-client auth challenge. The only field is the server nonce.
 */
public final class AuthChallengePacket {
    private static final int MAX_NONCE_LENGTH = 256;
    private static final String SESSION_TOKEN_PROPERTY = "fpmc.session.token";
    private static final String SESSION_TOKEN_ENV = "FPMC_SESSION_TOKEN";
    private static final String SESSION_TOKEN_FILE = "fpmc_session.dat";

    private final String nonce;

    public AuthChallengePacket(String nonce) {
        this.nonce = nonce != null ? nonce : "";
    }

    public String nonce() {
        return this.nonce;
    }

    public static void encode(AuthChallengePacket packet, FriendlyByteBuf buffer) {
        buffer.writeUtf(packet.nonce, MAX_NONCE_LENGTH);
    }

    public static AuthChallengePacket decode(FriendlyByteBuf buffer) {
        return new AuthChallengePacket(buffer.readUtf(MAX_NONCE_LENGTH));
    }

    public static void handle(AuthChallengePacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            if (TicketBrokerClient.isConfigured()) {
                respondWithTicket(context, packet.nonce());
                return;
            }
            respondWithSessionToken(packet);
        });
        context.setPacketHandled(true);
    }

    /**
     * Legacy path: reads the launcher session token from a JVM property, an
     * environment variable, the game directory or the working directory, and
     * replies with {@code token:nonce}.
     */
    private static void respondWithSessionToken(AuthChallengePacket packet) {
        String token = System.getProperty(SESSION_TOKEN_PROPERTY);
        String source = "JVM_PROPERTY";
        if (token == null || token.trim().isEmpty()) {
            token = System.getenv(SESSION_TOKEN_ENV);
            source = "ENV_VAR";
        }
        if (token == null || token.trim().isEmpty()) {
            try {
                Path file = FMLPaths.GAMEDIR.get().resolve(SESSION_TOKEN_FILE);
                if (Files.exists(file)) {
                    String content = new String(Files.readAllBytes(file), StandardCharsets.UTF_8).trim();
                    if (!content.isEmpty()) {
                        token = content;
                        source = "FML_GAMEDIR_FILE";
                    }
                }
            } catch (Throwable ignored) {
                // fall through to the next source
            }
        }
        if (token == null || token.trim().isEmpty()) {
            try {
                File file = new File(SESSION_TOKEN_FILE);
                if (file.exists() && file.isFile()) {
                    String content = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8).trim();
                    if (!content.isEmpty()) {
                        token = content;
                        source = "CWD_FILE";
                    }
                }
            } catch (Throwable ignored) {
                // fall through to the not-found branch
            }
        }
        if (token == null || token.trim().isEmpty()) {
            token = "";
            source = "NOT_FOUND";
            System.err.println("[FrontPole Guard Hook] \u26A0\uFE0F CRITICAL: "
                    + "Launcher session token could NOT be found via any source!");
        } else {
            System.out.println("[FrontPole Guard Hook] \uD83D\uDEE1\uFE0F Launcher session token resolved from "
                    + source + " (length: " + token.length() + ")");
        }

        String nonce = packet.nonce();
        String payload = nonce != null && !nonce.trim().isEmpty()
                ? token + ":" + nonce.trim()
                : token;
        System.out.println("[FrontPole Guard Hook] Received server auth challenge. "
                + "Responding with launcher session token and nonce...");
        GuardNetwork.CHANNEL.sendToServer(new AuthReplyPacket(payload));
    }

    /**
     * Ticket-broker path: asks the local launcher broker for a one-time ticket
     * bound to the challenge nonce and replies with {@code ticket:nonce}.
     */
    private static void respondWithTicket(NetworkEvent.Context context, String challengeNonce) {
        String nonce = challengeNonce != null ? challengeNonce.trim() : "";
        Thread thread = new Thread(() -> {
            String ticket = TicketBrokerClient.requestTicket(nonce);
            if (ticket == null) {
                System.err.println("[FrontPole Guard Hook] \u26A0\uFE0F Launcher ticket broker "
                        + "returned no ticket for this challenge.");
            } else {
                System.out.println("[FrontPole Guard Hook] \uD83C\uDFAB Responding to server auth challenge "
                        + "with a one-time launcher ticket...");
            }
            String payload = (ticket != null ? ticket : "") + ":" + nonce;
            context.enqueueWork(() -> GuardNetwork.CHANNEL.sendToServer(new AuthReplyPacket(payload)));
        }, "FPMC-Guard-Ticket");
        thread.setDaemon(true);
        thread.start();
    }
}
