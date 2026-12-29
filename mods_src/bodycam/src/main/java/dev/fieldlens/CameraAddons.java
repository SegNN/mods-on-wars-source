package dev.fieldlens;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

public final class CameraAddons {
    private static final Map<String, CameraAddons.Page> pages = new LinkedHashMap<>();
    private static volatile CameraAddons.View view;

    public static synchronized void register(CameraAddons.Page page) {
        pages.put(page.id(), page);
    }

    public static synchronized List<CameraAddons.Page> pages() {
        return List.copyOf(pages.values());
    }

    public static void registerView(CameraAddons.View extension) {
        view = extension;
    }

    public static void update(double dt) {
        if (view != null) {
            view.update(dt);
        }
    }

    public static boolean weaponView() {
        return view != null && view.active();
    }

    public static MotionModel.Pose pose(MotionModel.Pose body) {
        return weaponView() ? view.pose(body) : body;
    }

    public static Vec3 mount(Vec3 body, float yaw, float pitch) {
        return weaponView() ? view.mount(body, yaw, pitch) : body;
    }

    public record Page(String id, Component label, Function<Screen, Screen> screen) {
    }

    public interface View {
        default void update(double dt) {
        }

        boolean active();

        MotionModel.Pose pose(MotionModel.Pose var1);

        Vec3 mount(Vec3 var1, float var2, float var3);
    }
}
