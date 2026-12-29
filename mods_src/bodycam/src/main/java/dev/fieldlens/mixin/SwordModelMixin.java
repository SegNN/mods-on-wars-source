package dev.fieldlens.mixin;

import dev.fieldlens.ModPresence;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Set;
import net.minecraft.client.renderer.block.model.BlockElement;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockFaceUV;
import net.minecraft.client.renderer.block.model.ItemModelGenerator;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.core.Direction;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({ItemModelGenerator.class})
abstract class SwordModelMixin {
    @Unique
    private static final Set<String> bodycam$swords = Set.of(
        "item/wooden_sword", "item/stone_sword", "item/iron_sword", "item/golden_sword", "item/diamond_sword", "item/netherite_sword"
    );

    @Inject(
        method = {"processFrames"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void bodycam$closeSwordSeams(int tint, String texture, SpriteContents sprite, CallbackInfoReturnable<List<BlockElement>> result) {
        if ("minecraft".equals(sprite.name().getNamespace())
            && bodycam$swords.contains(sprite.name().getPath())
            && sprite.width() == 16
            && sprite.height() == 16
            && !ModPresence.loaded("modelfix")
            && !ModPresence.loaded("itemmodelfix")) {
            int[] frames = sprite.getUniqueFrames().limit(2L).toArray();
            if (frames.length == 1) {
                int frame = frames[0];
                ArrayList<BlockElement> elements = new ArrayList<>();

                for (int y = 0; y < 16; y++) {
                    for (int x = 0; x < 16; x++) {
                        if (!sprite.isTransparent(frame, x, y)) {
                            EnumMap<Direction, BlockElementFace> faces = new EnumMap<>(Direction.class);
                            BlockElementFace face = new BlockElementFace(
                                null, tint, texture, new BlockFaceUV(new float[]{x + 0.5F, y + 0.5F, x + 0.5F, y + 0.5F}, 0)
                            );
                            faces.put(Direction.NORTH, face);
                            faces.put(Direction.SOUTH, face);
                            if (x == 0 || sprite.isTransparent(frame, x - 1, y)) {
                                faces.put(Direction.WEST, face);
                            }

                            if (x == 15 || sprite.isTransparent(frame, x + 1, y)) {
                                faces.put(Direction.EAST, face);
                            }

                            if (y == 0 || sprite.isTransparent(frame, x, y - 1)) {
                                faces.put(Direction.UP, face);
                            }

                            if (y == 15 || sprite.isTransparent(frame, x, y + 1)) {
                                faces.put(Direction.DOWN, face);
                            }

                            elements.add(new BlockElement(new Vector3f(x, 15 - y, 7.5F), new Vector3f(x + 1, 16 - y, 8.5F), faces, null, true));
                        }
                    }
                }

                result.setReturnValue(elements);
            }
        }
    }
}
