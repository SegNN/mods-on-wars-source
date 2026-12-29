package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.entity.CommandPostEntity;
import com.irondrone.entity.FireRules;
import com.irondrone.entity.SirenEntity;
import com.irondrone.entity.Strela10Entity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record CommandPostPayload(int post, byte action, int a, int b) implements CustomPacketPayload {
    public static final byte SITE_MODE = 4;
    public static final byte ALL_MODE = 5;
    public static final byte DESIGNATE = 6;
    public static final byte AUTO = 8;
    public static final byte RULES = 9;
    public static final byte DEPLOY = 10;
    public static final byte STORE_REACH = 11;
    public static final byte ALTITUDE = 12;
    public static final byte RULES_ROW = 13;
    public static final byte ALERT_MODE = 14;
    public static final byte ALERT = 15;
    public static final byte VOICE = 16;
    public static final byte OWN_ALERTS = 17;
    public static final Type<CommandPostPayload> TYPE = new Type(IronDrone.id("command_post"));
    public static final StreamCodec<ByteBuf, CommandPostPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT,
        CommandPostPayload::post,
        ByteBufCodecs.BYTE,
        CommandPostPayload::action,
        ByteBufCodecs.INT,
        CommandPostPayload::a,
        ByteBufCodecs.INT,
        CommandPostPayload::b,
        CommandPostPayload::new
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static CommandPostPayload rules(int post, FireRules rules) {
        long packed = rules.pack();
        return new CommandPostPayload(post, (byte)9, (int)packed, (int)(packed >>> 32));
    }

    private static Strela10Entity.Mode mode(int ordinal) {
        return Strela10Entity.Mode.values()[Math.floorMod(ordinal, Strela10Entity.Mode.values().length)];
    }

    public static void handle(CommandPostPayload payload, IPayloadContext context) {
        context.enqueueWork(
            () -> {
                if (context.player() instanceof ServerPlayer player
                    && player.level().getEntity(payload.post()) instanceof CommandPostEntity post
                    && !post.isRemoved()
                    && !post.isWreck()) {
                    if (post.controlledBy(player)) {
                        switch (payload.action()) {
                            case 4:
                                post.setSiteMode(player, payload.a(), mode(payload.b()));
                                break;
                            case 5:
                                post.setAllModes(player, mode(payload.b()));
                                break;
                            case 6:
                                post.designate(player, payload.a(), payload.b());
                            case 7:
                            default:
                                break;
                            case 8:
                                post.setAuto(payload.a() != 0);
                                break;
                            case 9:
                                post.setRules(FireRules.unpack(Integer.toUnsignedLong(payload.a()) | (long)payload.b() << 32).withOwn(post.rules().own()));
                                break;
                            case 10:
                                post.deploy(player, payload.a(), payload.b() != 0);
                                break;
                            case 11:
                                post.setStoreReach(player, payload.a(), payload.b());
                                break;
                            case 12:
                                post.setDroneAltitude(player, payload.a(), payload.b());
                                break;
                            case 13:
                                post.setRules(post.rules().withRow(payload.a(), payload.b()));
                                break;
                            case 14:
                                post.setAutoAlerts(payload.a() != 0);
                                break;
                            case 15:
                                if (payload.a() >= 0 && payload.a() < SirenEntity.Alert.values().length) {
                                    post.sound(SirenEntity.Alert.values()[payload.a()]);
                                }
                                break;
                            case 16:
                                post.setVoice((byte)payload.a());
                                break;
                            case 17:
                                post.setOwnAlerts(payload.a() != 0);
                        }
                    }
                }
            }
        );
    }
}
