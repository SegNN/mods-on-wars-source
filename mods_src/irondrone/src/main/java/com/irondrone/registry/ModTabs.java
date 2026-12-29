package com.irondrone.registry;

import com.irondrone.item.MunitionItem;
import com.irondrone.item.VehicleItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModTabs {
    public static final DeferredRegister<CreativeModeTab> REGISTRY = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "irondrone");
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = REGISTRY.register(
        "main",
        () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.irondrone.air_defence"))
            .withTabsBefore(new ResourceKey[]{CreativeModeTabs.SPAWN_EGGS})
            .icon(() -> ((VehicleItem)ModItems.BUK_M3.get()).getDefaultInstance())
            .displayItems((params, output) -> {
                output.accept((ItemLike)ModItems.STRELA10.get());
                output.accept((ItemLike)ModItems.STRELA_MISSILE.get());
                output.accept((ItemLike)ModItems.AVENGER.get());
                output.accept((ItemLike)ModItems.AVENGER_MISSILE.get());
                output.accept((ItemLike)ModItems.ROLAND.get());
                output.accept((ItemLike)ModItems.ROLAND_MISSILE.get());
                output.accept((ItemLike)ModItems.OSA.get());
                output.accept((ItemLike)ModItems.OSA_MISSILE.get());
                output.accept((ItemLike)ModItems.TOR.get());
                output.accept((ItemLike)ModItems.TOR_M2KM.get());
                output.accept((ItemLike)ModItems.TOR_M2DT.get());
                output.accept((ItemLike)ModItems.TOR_MISSILE.get());
                output.accept((ItemLike)ModItems.BUK.get());
                output.accept((ItemLike)ModItems.BUK_MISSILE.get());
                output.accept((ItemLike)ModItems.BUK_M3.get());
                output.accept((ItemLike)ModItems.BUK_M3_MISSILE.get());
                output.accept((ItemLike)ModItems.IRIS_T.get());
                output.accept((ItemLike)ModItems.IRIS_T_MISSILE.get());
                output.accept((ItemLike)ModItems.S300.get());
                output.accept((ItemLike)ModItems.S300_RADAR.get());
                output.accept((ItemLike)ModItems.S300_MISSILE.get());
                output.accept((ItemLike)ModItems.PATRIOT.get());
                output.accept((ItemLike)ModItems.PATRIOT_RADAR.get());
                output.accept((ItemLike)ModItems.PATRIOT_MISSILE.get());
                output.accept((ItemLike)ModItems.SHILKA.get());
                output.accept((ItemLike)ModItems.TUNGUSKA.get());
                output.accept((ItemLike)ModItems.PANTSIR.get());
                output.accept((ItemLike)ModItems.PANTSIR_SA.get());
                output.accept((ItemLike)ModItems.GEPARD.get());
                output.accept((ItemLike)ModItems.SKYNEX.get());
                output.accept((ItemLike)ModItems.DERIVATSIYA.get());
                output.accept((ItemLike)ModItems.KAMAZ_KASTA.get());
                output.accept((ItemLike)ModItems.MAN_TRML.get());
                output.accept((ItemLike)ModItems.KAMAZ_KP.get());
                output.accept((ItemLike)ModItems.MAN_KP.get());
                output.accept((ItemLike)ModItems.HEMTT_KP.get());
                output.accept((ItemLike)ModItems.REPELLENT.get());
                output.accept((ItemLike)ModItems.POLE21.get());
                output.accept((ItemLike)ModItems.TRENCH_JAMMER.get());
                output.accept((ItemLike)ModItems.SIREN.get());
                output.accept((ItemLike)ModItems.CONTAINER_CAMO.get());
                output.accept((ItemLike)ModItems.AMMO_CRATE.get());
            })
            .build()
    );
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> VEHICLES = REGISTRY.register(
        "vehicles",
        () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.irondrone.vehicles"))
            .withTabsBefore(new ResourceKey[]{MAIN.getKey()})
            .icon(() -> ((VehicleItem)ModItems.HIMARS.get()).getDefaultInstance())
            .displayItems((params, output) -> {
                output.accept((ItemLike)ModItems.HIMARS.get());
                output.accept((ItemLike)ModItems.HIMARS_POD_HE.get());
                output.accept((ItemLike)ModItems.HIMARS_POD_CLUSTER.get());
                output.accept((ItemLike)ModItems.HIMARS_ATACMS.get());
                output.accept((ItemLike)ModItems.HIMARS_POD_ATACMS.get());
                output.accept((ItemLike)ModItems.TORNADO.get());
                output.accept((ItemLike)ModItems.TORNADO_ROCKETS_HE.get());
                output.accept((ItemLike)ModItems.TORNADO_ROCKETS_CLUSTER.get());
                output.accept((ItemLike)ModItems.TOS2.get());
                output.accept((ItemLike)ModItems.TOS2_ROCKETS.get());
                output.accept((ItemLike)ModItems.ISKANDER.get());
                output.accept((ItemLike)ModItems.ISKANDER_MISSILES.get());
                output.accept((ItemLike)ModItems.NEPTUNE.get());
                output.accept((ItemLike)ModItems.NEPTUNE_MISSILES.get());
                output.accept((ItemLike)ModItems.AKATSIYA.get());
                output.accept((ItemLike)ModItems.SHELL_152.get());
                output.accept((ItemLike)ModItems.M109.get());
                output.accept((ItemLike)ModItems.PZH2000.get());
                output.accept((ItemLike)ModItems.SHELL_155.get());
                output.accept((ItemLike)ModItems.SU24M.get());
                output.accept((ItemLike)ModItems.SU25.get());
                output.accept((ItemLike)ModItems.B8M1.get());
                output.accept((ItemLike)ModItems.FAB250.get());
                output.accept((ItemLike)ModItems.KH25ML.get());
                output.accept((ItemLike)ModItems.TU95MS.get());
                output.accept((ItemLike)ModItems.F16.get());
                output.accept((ItemLike)ModItems.AIM9.get());
                output.accept((ItemLike)ModItems.AIM120.get());
                output.accept((ItemLike)ModItems.MK82.get());
                output.accept((ItemLike)ModItems.MIG29.get());
                output.accept((ItemLike)ModItems.R73.get());
                output.accept((ItemLike)ModItems.R27.get());
                output.accept((ItemLike)ModItems.KAMAZ.get());
                output.accept((ItemLike)ModItems.MAN.get());
                output.accept((ItemLike)ModItems.TYPHOON.get());
                output.accept((ItemLike)ModItems.TIGR.get());
                output.accept((ItemLike)ModItems.HMMWV.get());
                output.accept((ItemLike)ModItems.HILUX_M2.get());
            })
            .build()
    );
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> DRONES = REGISTRY.register(
        "drones",
        () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.irondrone.drones"))
            .withTabsBefore(new ResourceKey[]{VEHICLES.getKey()})
            .icon(() -> ((MunitionItem)ModItems.GERAN2.get()).getDefaultInstance())
            .displayItems((params, output) -> {
                output.accept((ItemLike)ModItems.GERAN2.get());
                output.accept((ItemLike)ModItems.GERAN4.get());
                output.accept((ItemLike)ModItems.GERAN5.get());
                output.accept((ItemLike)ModItems.FP1.get());
                output.accept((ItemLike)ModItems.FP2.get());
                output.accept((ItemLike)ModItems.HORNET.get());
                output.accept((ItemLike)ModItems.LANCET.get());
                output.accept((ItemLike)ModItems.P1_SUN.get());
                output.accept((ItemLike)ModItems.YOLKA.get());
                output.accept((ItemLike)ModItems.DRONE_OPERATOR.get());
                output.accept((ItemLike)ModItems.YOLKA_OPERATOR.get());
                output.accept((ItemLike)ModItems.IGLA.get());
                output.accept((ItemLike)ModItems.STINGER.get());
                output.accept((ItemLike)ModItems.IGLA_GUNNER.get());
                output.accept((ItemLike)ModItems.STINGER_GUNNER.get());
                output.accept((ItemLike)ModItems.M2_GUNNER.get());
                output.accept((ItemLike)ModItems.FPV_GOGGLES.get());
                output.accept((ItemLike)ModItems.FPV_CONTROLLER.get());
                output.accept((ItemLike)ModItems.ORION.get());
                output.accept((ItemLike)ModItems.BANDEROL.get());
                output.accept((ItemLike)ModItems.MQ9.get());
                output.accept((ItemLike)ModItems.KH101.get());
                output.accept((ItemLike)ModItems.STORM_SHADOW.get());
                output.accept((ItemLike)ModItems.TAURUS.get());
                output.accept((ItemLike)ModItems.FP5.get());
                output.accept((ItemLike)ModItems.LAUNCH_RAMP.get());
                output.accept((ItemLike)ModItems.LIGHT_RAMP.get());
                output.accept((ItemLike)ModItems.CONTROL_TABLET.get());
                output.accept((ItemLike)ModItems.WRENCH.get());
                output.accept((ItemLike)ModItems.CAMO_NET.get());
                output.accept((ItemLike)ModItems.MARKING_KIT.get());
            })
            .build()
    );

    public static List<CreativeModeTab> grouped(List<CreativeModeTab> order) {
        List<CreativeModeTab> ours = new ArrayList<>();

        for (DeferredHolder<CreativeModeTab, ? extends CreativeModeTab> tab : REGISTRY.getEntries()) {
            if (tab.isBound()) {
                ours.add((CreativeModeTab)tab.get());
            }
        }

        if (!ours.isEmpty() && order.containsAll(ours)) {
            List<CreativeModeTab> out = new ArrayList<>(order);
            out.removeAll(ours);
            int at = out.indexOf(BuiltInRegistries.CREATIVE_MODE_TAB.get(CreativeModeTabs.SPAWN_EGGS));
            out.addAll(at < 0 ? out.size() : at + 1, ours);
            return out;
        } else {
            return order;
        }
    }

    private ModTabs() {
    }
}
