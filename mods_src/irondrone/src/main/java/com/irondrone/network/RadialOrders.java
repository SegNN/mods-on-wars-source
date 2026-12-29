package com.irondrone.network;

import com.irondrone.entity.AirDefence;
import com.irondrone.entity.ContainerEntity;
import com.irondrone.entity.GroundVehicle;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.HimarsEntity;
import com.irondrone.entity.HowitzerEntity;
import com.irondrone.entity.JammerEntity;
import com.irondrone.entity.LaunchRampEntity;
import com.irondrone.entity.MunitionTypes;
import com.irondrone.entity.Nettable;
import com.irondrone.entity.P1SunEntity;
import com.irondrone.entity.Packable;
import com.irondrone.entity.SirenEntity;
import com.irondrone.entity.Stores;
import com.irondrone.entity.Strela10Entity;
import com.irondrone.entity.Su24mEntity;
import com.irondrone.entity.Su25Entity;
import com.irondrone.entity.WheeledVehicle;
import com.irondrone.item.AmmoCrateItem;
import com.irondrone.item.CamoNetItem;
import com.irondrone.item.Carried;
import com.irondrone.item.FpvControllerItem;
import com.irondrone.item.MarkingKitItem;
import com.irondrone.item.WrenchItem;
import com.irondrone.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class RadialOrders {
    private static final double JET_BESIDE = 8.0;
    public static final int CRATE = 0;
    public static final int MISSILES = 1;
    public static final int CRATES = 2;

    private RadialOrders() {
    }

    public static boolean byHand(Entity e) {
        return e instanceof SirenEntity || e instanceof JammerEntity || e instanceof LaunchRampEntity;
    }

    static boolean handle(ServerPlayer player, @Nullable Entity e, byte action, int arg) {
        if (action == 2 || action >= 13 && action <= 21) {
            if (e != null
                && !e.isRemoved()
                && !player.isPassenger()
                && !player.isSpectator()
                && !(e instanceof GroundVehicle v && v.isWreck())
                && (MarkingKitItem.inReach(player, e) || e instanceof Su24mEntity jet && jet.beside(player, 8.0))) {
                switch (action) {
                    case 2:
                        if (e instanceof GuidedMunition drone && drone.isIdle() && !drone.isPassenger()) {
                            player.level()
                                .playSound(
                                    null, e.getX(), e.getY() + 0.5, e.getZ(), (SoundEvent)SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 1.0F, 1.3F
                                );
                            drone.takeUp(player);
                            return true;
                        }

                        if (e instanceof Packable packable && (byHand(e) || Carried.has(player, WrenchItem.class))) {
                            player.level()
                                .playSound(
                                    null, e.getX(), e.getY() + 1.0, e.getZ(), (SoundEvent)SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 1.0F, 1.3F
                                );
                            packable.packUp();
                        }
                    case 3:
                    case 4:
                    case 5:
                    case 6:
                    case 7:
                    case 8:
                    case 9:
                    case 10:
                    case 11:
                    case 12:
                    default:
                        break;
                    case 13:
                        load(player, e, arg);
                        break;
                    case 14:
                        if (e instanceof Nettable nettable) {
                            net(player, (Entity & Nettable)e, nettable.netted());
                        }
                        break;
                    case 15:
                        if (e instanceof WheeledVehicle wheeled && wheeled.overturned()) {
                            wheeled.putBackUp();
                        }
                        break;
                    case 16:
                        if (e instanceof SirenEntity siren) {
                            siren.toggle(player);
                        } else if (e instanceof JammerEntity jammer) {
                            jammer.toggle(player);
                        }
                        break;
                    case 17:
                        if (e instanceof ContainerEntity container) {
                            container.openStore(player);
                        }
                        break;
                    case 18:
                        ItemStack laptop = Carried.find(player, (Item)ModItems.CONTROL_TABLET.get());
                        if (!laptop.isEmpty() && (e instanceof LaunchRampEntity ? e.getFirstPassenger() : e) instanceof GuidedMunition drone) {
                            drone.link(player, laptop);
                        }
                        break;
                    case 19:
                        ItemStack controller = Carried.find(player, (Item)ModItems.FPV_CONTROLLER.get());
                        if (!controller.isEmpty() && e instanceof P1SunEntity drone && !drone.isPassenger()) {
                            FpvControllerItem.bind(player, controller, drone);
                        }
                        break;
                    case 20:
                        hang(player, e, arg);
                        break;
                    case 21:
                        if (e instanceof Su25Entity jetx) {
                            jetx.takeOff(player, Su25Entity.Store.ALL[Mth.clamp(arg, 0, Su25Entity.Store.ALL.length - 1)]);
                        } else if (e instanceof Stores.Carrier carrier) {
                            MunitionTypes[] all = MunitionTypes.values();
                            Stores.unload(carrier, player, all[Mth.clamp(arg, 0, all.length - 1)]);
                        }
                }

                return true;
            } else {
                return true;
            }
        } else {
            return false;
        }
    }

    private static void load(ServerPlayer player, Entity e, int arg) {
        if (e instanceof HimarsEntity launcher) {
            HimarsEntity.Ammo[] all = HimarsEntity.Ammo.values();
            Item pod = launcher.podItem(all[Mth.clamp(arg, 0, all.length - 1)]);
            if (pod != null) {
                launcher.loadPod(player, Carried.orNew(player, pod));
            }
        } else if (e instanceof HowitzerEntity howitzer) {
            howitzer.loadShells(player, Carried.orNew(player, howitzer.gun.shell()));
        } else if (e instanceof LaunchRampEntity ramp) {
            MunitionTypes[] all = MunitionTypes.values();
            ItemStack drone = Carried.orNew(player, all[Mth.clamp(arg, 0, all.length - 1)].item());
            if (!drone.isEmpty()) {
                ramp.load(player, drone);
            }
        } else if (arg == 1 && e instanceof Strela10Entity sam) {
            sam.loadMissiles(player, Carried.orNew(player, sam.missile()));
        } else if (e instanceof AirDefence site) {
            ItemStack crate = Carried.find(player, AmmoCrateItem.class);
            if (!crate.isEmpty() || player.getAbilities().instabuild) {
                AmmoCrateItem.load(player, site, crate, arg == 2);
            }
        }
    }

    private static <T extends Entity & Nettable> void net(ServerPlayer player, T vehicle, boolean on) {
        if (on) {
            CamoNetItem.uncover(player, vehicle);
        } else {
            ItemStack net = Carried.orNew(player, (Item)ModItems.CAMO_NET.get());
            if (!net.isEmpty()) {
                CamoNetItem.cover(player, vehicle, net);
            }
        }
    }

    private static void hang(ServerPlayer player, Entity e, int arg) {
        if (e instanceof Su25Entity jet) {
            Item store = Su25Entity.Store.ALL[Mth.clamp(arg, 0, Su25Entity.Store.ALL.length - 1)].item();
            if (store != null) {
                jet.hang(player, Carried.orNew(player, store));
            }
        } else if (e instanceof Stores.Carrier carrier) {
            MunitionTypes[] all = MunitionTypes.values();
            Stores.load(carrier, player, Carried.orNew(player, all[Mth.clamp(arg, 0, all.length - 1)].item()));
        }
    }
}
