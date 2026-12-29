package store.frontpolemc.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.Entity;

public final class DroneCameraHelper {
    private static final Class<?> FPV_DRONE_CLASS = loadOptional("com.fullfud.fullfud.common.entity.FpvDroneEntity");
    private static final Class<?> SHAHED_DRONE_CLASS = loadOptional("com.fullfud.fullfud.common.entity.ShahedDroneEntity");
    private static final Class<?> SHAHED_MONITOR_SCREEN_CLASS = loadOptional("com.fullfud.fullfud.client.screen.ShahedMonitorScreen");

    private DroneCameraHelper() {
    }

    public static boolean isViewingDrone(Object entity) {
        if (FPV_DRONE_CLASS == null && SHAHED_DRONE_CLASS == null) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || entity != mc.player) {
            return false;
        }
        Entity cameraEntity = mc.getCameraEntity();
        Screen screen = mc.screen;
        if (FPV_DRONE_CLASS != null && FPV_DRONE_CLASS.isInstance(cameraEntity) && screen == null) {
            return true;
        }
        return SHAHED_DRONE_CLASS != null
            && SHAHED_DRONE_CLASS.isInstance(cameraEntity)
            && SHAHED_MONITOR_SCREEN_CLASS != null
            && SHAHED_MONITOR_SCREEN_CLASS.isInstance(screen);
    }

    private static Class<?> loadOptional(String className) {
        try {
            return Class.forName(className, false, DroneCameraHelper.class.getClassLoader());
        } catch (LinkageError | ClassNotFoundException e) {
            return null;
        }
    }
}
