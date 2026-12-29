package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.entity.AirDefence;
import com.irondrone.entity.ArmyTruckEntity;
import com.irondrone.entity.CannonAirDefence;
import com.irondrone.entity.GroundVehicle;
import com.irondrone.entity.GunnerMissiles;
import com.irondrone.entity.HowitzerEntity;
import com.irondrone.entity.RadarTruckEntity;
import com.irondrone.entity.SamVehicle;
import com.irondrone.entity.SkynexEntity;
import com.irondrone.entity.Strela10Entity;
import com.irondrone.entity.Su24mEntity;
import com.irondrone.item.MarkingKitItem;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record StrelaCommandPayload(int entityId, byte action, byte arg) implements CustomPacketPayload {
    public static final byte MODE = 0;
    public static final byte SIT = 1;
    public static final byte PACK_UP = 2;
    public static final byte FIRE = 3;
    public static final byte DEPLOY = 4;
    public static final byte EXIT = 6;
    public static final byte HOLD = 7;
    public static final byte SWITCH = 8;
    public static final byte MISSILE = 9;
    public static final byte CRASH = 10;
    public static final byte ENTER = 11;
    public static final byte LEAVE = 12;
    public static final byte LOAD = 13;
    public static final byte NET = 14;
    public static final byte UPRIGHT = 15;
    public static final byte TOGGLE = 16;
    public static final byte STORE = 17;
    public static final byte LINK = 18;
    public static final byte BIND = 19;
    public static final byte HANG = 20;
    public static final byte UNHANG = 21;
    public static final Type<StrelaCommandPayload> TYPE = new Type(IronDrone.id("strela_command"));
    public static final StreamCodec<ByteBuf, StrelaCommandPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT,
        StrelaCommandPayload::entityId,
        ByteBufCodecs.BYTE,
        StrelaCommandPayload::action,
        ByteBufCodecs.BYTE,
        StrelaCommandPayload::arg,
        StrelaCommandPayload::new
    );
    private static final double JET_REACH = 14.0;
    private static final double JET_BESIDE = 8.0;

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(StrelaCommandPayload payload, IPayloadContext context) {
        context.enqueueWork(
            () -> {
                if (!(
                    context.player() instanceof ServerPlayer by
                        && RadialOrders.handle(by, by.level().getEntity(payload.entityId()), payload.action(), payload.arg())
                )) {
                    if (context.player() instanceof ServerPlayer p && p.level().getEntity(payload.entityId()) instanceof Su24mEntity jet && !jet.isRemoved()) {
                        if (payload.action() != 1 || p.isPassenger() || !(p.distanceToSqr(jet) < 196.0) && !jet.beside(p, 8.0)) {
                            if (payload.action() != 11 || p.isPassenger() || !(p.distanceToSqr(jet) < 196.0) && !jet.beside(p, 8.0)) {
                                if (payload.action() == 12) {
                                    jet.leave(p);
                                } else if (payload.action() == 6 && jet.hasPassenger(p)) {
                                    p.stopRiding();
                                }
                            } else {
                                jet.enter(p);
                            }
                        } else {
                            jet.board(p);
                        }
                    } else if (context.player() instanceof ServerPlayer player
                        && player.level().getEntity(payload.entityId()) instanceof GroundVehicle vehicle
                        && !vehicle.isRemoved()) {
                        boolean seated = vehicle.hasPassenger(player);
                        if (seated || MarkingKitItem.inReach(player, vehicle)) {
                            AirDefence site = vehicle instanceof AirDefence a ? a : null;
                            switch (payload.action()) {
                                case 0:
                                    if (site != null) {
                                        site.setMode(Strela10Entity.Mode.values()[Math.floorMod(payload.arg(), Strela10Entity.Mode.values().length)]);
                                    }
                                    break;
                                case 1:
                                    if (!player.isPassenger()) {
                                        int seat = payload.arg() - 1;
                                        if (vehicle instanceof CannonAirDefence gun) {
                                            if (seat < 0 ? !gun.boardAny(player) : !gun.board(player, seat & 1)) {
                                                return;
                                            }
                                        } else if (vehicle instanceof Strela10Entity strela) {
                                            if (seat < 0 ? !strela.boardAny(player) : !strela.board(player, seat & 1)) {
                                                return;
                                            }
                                        } else if (vehicle instanceof HowitzerEntity howitzer) {
                                            if (seat < 0 ? !howitzer.boardAny(player) : !howitzer.board(player, seat & 1)) {
                                                return;
                                            }
                                        } else if (vehicle instanceof ArmyTruckEntity truckx) {
                                            if (seat < 0) {
                                                truckx.board(player);
                                            } else {
                                                truckx.boardAs(player, seat);
                                            }
                                        }
                                    }
                                case 2:
                                case 5:
                                default:
                                    break;
                                case 3:
                                    if (site != null) {
                                        site.trigger(player, payload.arg() != 0);
                                    } else if (vehicle instanceof HowitzerEntity howitzer) {
                                        howitzer.trigger(player, payload.arg() != 0);
                                    }
                                    break;
                                case 4:
                                    if (vehicle instanceof CannonAirDefence gun) {
                                        gun.deploy(payload.arg() != 0);
                                    } else if (vehicle instanceof SamVehicle sam && seated) {
                                        sam.order(player, payload.arg() != 0);
                                    } else if (vehicle instanceof RadarTruckEntity radar && seated && !radar.deploy(payload.arg() != 0) && payload.arg() != 0) {
                                        player.displayClientMessage(
                                            Component.translatable("message.irondrone.radar.stop_first").withStyle(ChatFormatting.YELLOW), true
                                        );
                                    }
                                    break;
                                case 6:
                                    if (seated) {
                                        player.stopRiding();
                                    }
                                    break;
                                case 7:
                                    if (vehicle instanceof SkynexEntity skynex && skynex.operator() == player) {
                                        skynex.holdAim(player, payload.arg() != 0);
                                    }
                                    break;
                                case 8:
                                    if (seated) {
                                        if (vehicle instanceof ArmyTruckEntity truck) {
                                            if (payload.arg() > 0) {
                                                truck.boardAs(player, payload.arg() - 1);
                                            } else {
                                                truck.switchSeat(player);
                                            }
                                        } else if (vehicle instanceof HowitzerEntity howitzer) {
                                            howitzer.switchSeat(player);
                                        } else if (vehicle instanceof SamVehicle sam) {
                                            sam.switchSeat(player);
                                        } else if (vehicle instanceof CannonAirDefence gun) {
                                            gun.board(player, gun.driver() == player ? 0 : 1);
                                        } else if (vehicle instanceof Strela10Entity strela) {
                                            strela.board(player, strela.driver() == player ? 0 : 1);
                                        }
                                    }
                                    break;
                                case 9:
                                    if (seated && vehicle instanceof GunnerMissiles launcher) {
                                        launcher.gunnerLaunch(player);
                                    }
                                    break;
                                case 10:
                                    if (seated && vehicle.controller() == player) {
                                        vehicle.crashReported(payload.arg());
                                    }
                            }
                        }
                    }
                }
            }
        );
    }
}
