package com.raiiiden.taczadditions.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.raiiiden.taczadditions.config.TacZAdditionsConfig;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.model.BedrockGunModel;
import com.tacz.guns.client.model.bedrock.BedrockPart;
import it.unimi.dsi.fastutil.objects.ObjectListIterator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
    value = {BedrockGunModel.class},
    remap = false
)
public class MagazineTextOverlayMixin {
    private static final Map<ItemStack, List<Float>> recentDistances = new WeakHashMap<>();
    private static final Map<ItemStack, Float> idleDistances = new WeakHashMap<>();
    private static final Map<ItemStack, Boolean> activated = new WeakHashMap<>();
    private static final Map<ItemStack, Float> maxDistances = new WeakHashMap<>();

    @Inject(
        method = {"render"},
        at = {@At("TAIL")}
    )
    private void injectText(PoseStack poseStack, ItemStack gunItem, ItemDisplayContext context, RenderType renderType, int light, int overlay, CallbackInfo ci) {
        if ((Boolean)TacZAdditionsConfig.CLIENT.magazineText.get()) {
            IGun iGun = IGun.getIGunOrNull(gunItem);
            if (iGun != null) {
                BedrockGunModel model = (BedrockGunModel)(Object)this;
                BedrockPart magPart = this.getPartByName(model.getRootNode(), "bullet_in_mag");
                if (magPart == null) {
                    String[] fallbacks = new String[]{
                        "mag_and_lefthand", "lefthand_and_mag", "mag_and_lh", "mag_extended_1", "mag_extended_2", "mag_extended_3", "mag_standard"
                    };

                    for (String name : fallbacks) {
                        magPart = this.getPartByName(model.getRootNode(), name);
                        if (magPart != null) {
                            break;
                        }
                    }
                }

                BedrockPart basePart = this.getPartByName(model.getRootNode(), "gun_and_righthand");
                if (basePart == null) {
                    String[] fallbacks = new String[]{
                        "righthand_and_gun", "gun", "gun_body", "body", "mag_release", "magrelease", "righthand", "righthand_pos"
                    };

                    for (String namex : fallbacks) {
                        basePart = this.getPartByName(model.getRootNode(), namex);
                        if (basePart != null) {
                            break;
                        }
                    }
                }

                if (magPart != null && basePart != null) {
                    int ammo = iGun.getCurrentAmmoCount(gunItem);
                    if (ammo >= 0) {
                        float currentDist = this.getDistanceBetweenParts(magPart, basePart);
                        List<Float> history = recentDistances.computeIfAbsent(gunItem, k -> new ArrayList<>());
                        Boolean isActivated = activated.getOrDefault(gunItem, false);
                        if (!isActivated) {
                            if (history.size() < 10) {
                                history.add(currentDist);
                                return;
                            }

                            float avg = 0.0F;

                            for (float f : history) {
                                avg += f;
                            }

                            avg /= history.size();
                            idleDistances.put(gunItem, avg);
                            maxDistances.put(gunItem, currentDist);
                            if (!(Math.abs(currentDist - avg) > 0.3F)) {
                                return;
                            }

                            activated.put(gunItem, true);
                        }

                        float idle = idleDistances.getOrDefault(gunItem, 1.0F);
                        float max = maxDistances.getOrDefault(gunItem, idle + 0.01F);
                        if (currentDist > max) {
                            maxDistances.put(gunItem, currentDist);
                            max = currentDist;
                        }

                        float percent = max != idle ? (currentDist - idle) / (max - idle) : 0.0F;
                        percent = Math.max(0.0F, Math.min(1.0F, percent));
                        if (!(percent < 0.05F)) {
                            Font font = Minecraft.getInstance().font;
                            BufferSource bufferSource = Minecraft.getInstance().renderBuffers().bufferSource();
                            poseStack.pushPose();
                            this.applyCompleteTransformChain(poseStack, magPart);
                            poseStack.translate(0.0F, -0.05F, 0.1F);
                            poseStack.scale(0.01115F, -0.01115F, 0.0115F);
                            Vector3f normal = new Vector3f(0.0F, 1.0F, 0.0F);
                            Vector3f magDir = this.getPartDirection(magPart);
                            Vector3f magDirNorm = new Vector3f(magDir).normalize();
                            float angle = (float)Math.toDegrees(Math.acos(normal.dot(magDirNorm)));
                            if (magDir.x < 0.0F) {
                                angle = -angle;
                            }

                            poseStack.mulPose(Axis.XP.rotationDegrees(-angle));
                            poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
                            String ammoText = String.valueOf(ammo);
                            float textWidth = font.width(ammoText) * 0.5F;
                            font.drawInBatch(
                                ammoText, -textWidth, -4.0F, 65280, false, poseStack.last().pose(), bufferSource, DisplayMode.NORMAL, 0, light
                            );
                            poseStack.popPose();
                            bufferSource.endBatch();
                        }
                    }
                }
            }
        }
    }

    private float getDistanceBetweenParts(BedrockPart a, BedrockPart b) {
        Vector3f apos = this.getAnimatedPosition(a);
        Vector3f bpos = this.getAnimatedPosition(b);
        return apos.sub(bpos).length();
    }

    private Vector3f getAnimatedPosition(BedrockPart part) {
        PoseStack stack = new PoseStack();
        this.applyCompleteTransformChain(stack, part);
        Matrix4f mat = stack.last().pose();
        Vector3f out = new Vector3f();
        mat.getTranslation(out);
        return out;
    }

    private void applyCompleteTransformChain(PoseStack stack, BedrockPart part) {
        for (BedrockPart p : this.getTransformChain(part)) {
            p.translateAndRotateAndScale(stack);
        }
    }

    private List<BedrockPart> getTransformChain(BedrockPart part) {
        List<BedrockPart> chain = new ArrayList<>();

        while (part != null) {
            chain.add(part);
            part = part.getParent();
        }

        Collections.reverse(chain);
        return chain;
    }

    private Vector3f getPartDirection(BedrockPart part) {
        PoseStack stack = new PoseStack();
        this.applyCompleteTransformChain(stack, part);
        Matrix4f mat = stack.last().pose();
        Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F);
        mat.transformDirection(up);
        return up;
    }

    private BedrockPart getPartByName(BedrockPart root, String name) {
        if (root == null) {
            return null;
        } else if (name.equals(root.name)) {
            return root;
        } else {
            ObjectListIterator var3 = root.children.iterator();

            while (var3.hasNext()) {
                BedrockPart child = (BedrockPart)var3.next();
                BedrockPart found = this.getPartByName(child, name);
                if (found != null) {
                    return found;
                }
            }

            return null;
        }
    }
}
