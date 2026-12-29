package com.irondrone.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

final class GlowMasks {
    private static final Map<ResourceLocation, Boolean> LIT = new HashMap<>();

    private GlowMasks() {
    }

    static boolean lit(ResourceLocation texture) {
        return LIT.computeIfAbsent(texture, GlowMasks::read);
    }

    static void clear() {
        LIT.clear();
    }

    private static boolean read(ResourceLocation texture) {
        ResourceLocation mask = ResourceLocation.fromNamespaceAndPath(texture.getNamespace(), texture.getPath().replace(".png", "_glowmask.png"));
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(mask);
        if (resource.isEmpty()) {
            return false;
        } else {
            try {
                try (InputStream in = resource.get().open()) {
                    NativeImage image;
                    label108: {
                        image = NativeImage.read(in);

                        boolean var7;
                        try {
                            int y = 0;

                            label78:
                            while (true) {
                                if (y >= image.getHeight()) {
                                    break label108;
                                }

                                for (int x = 0; x < image.getWidth(); x++) {
                                    if (image.getPixelRGBA(x, y) >>> 24 != 0) {
                                        var7 = true;
                                        break label78;
                                    }
                                }

                                y++;
                            }
                        } catch (Throwable var10) {
                            if (image != null) {
                                try {
                                    image.close();
                                } catch (Throwable var9) {
                                    var10.addSuppressed(var9);
                                }
                            }

                            throw var10;
                        }

                        if (image != null) {
                            image.close();
                        }

                        return var7;
                    }

                    if (image != null) {
                        image.close();
                    }
                }

                return false;
            } catch (Exception var12) {
                return false;
            }
        }
    }
}
