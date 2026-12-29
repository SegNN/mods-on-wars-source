package dev.fieldlens;

import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.fml.loading.LoadingModList;

public final class ModPresence {
    public static boolean loaded(String id) {
        LoadingModList mods = FMLLoader.getLoadingModList();
        return mods != null && mods.getModFileById(id) != null;
    }

    public static boolean iris() {
        return loaded("oculus") || loaded("iris");
    }
}
