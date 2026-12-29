package dev.fieldlens;

import net.minecraft.resources.ResourceLocation;

public final class Res {
    public static ResourceLocation id(String namespace, String path) {
        return new ResourceLocation(namespace, path);
    }
}
