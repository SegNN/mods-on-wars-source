package dev.fieldlens.weapon;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.client.model.bedrock.BedrockCube;
import com.tacz.guns.client.model.bedrock.BedrockCubeBox;
import com.tacz.guns.client.model.bedrock.BedrockCubePerFace;
import com.tacz.guns.client.model.bedrock.BedrockPart;
import dev.fieldlens.ScopePassBridge;
import it.unimi.dsi.fastutil.objects.ObjectListIterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public final class ScopeRimProjection {
    private static final Matrix4f viewProjection = new Matrix4f();
    private static final Matrix4f partTransform = new Matrix4f();
    private static final Vector4f corner = new Vector4f();
    private static float halfWidth;
    private static float halfHeight;
    private static int cubesLeft;
    private static boolean valid;

    private ScopeRimProjection() {
    }

    public static void capture(PoseStack pose, List<BedrockPart> ring) {
        ScopePassBridge.beginRim();
        if (ring != null && !ring.isEmpty() && !ScopePassBridge.secondary() && ScopePassBridge.magnifiedPassAllowed()) {
            RenderTarget target = Minecraft.getInstance().getMainRenderTarget();
            halfWidth = target.width * 0.5F;
            halfHeight = target.height * 0.5F;
            viewProjection.set(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix());
            cubesLeft = 128;
            valid = true;
            pose.pushPose();

            try {
                for (int i = 0; i < ring.size() - 1; i++) {
                    ring.get(i).translateAndRotateAndScale(pose);
                }

                collect(pose, ring.get(ring.size() - 1));
            } finally {
                pose.popPose();
                if (!valid) {
                    ScopePassBridge.beginRim();
                }
            }
        }
    }

    private static void collect(PoseStack pose, BedrockPart part) {
        pose.pushPose();

        try {
            part.translateAndRotateAndScale(pose);
            partTransform.set(viewProjection).mul(pose.last().pose());
            ObjectListIterator var2 = part.cubes.iterator();

            while (var2.hasNext()) {
                BedrockCube cube = (BedrockCube)var2.next();
                if (cubesLeft-- <= 0) {
                    valid = false;
                    return;
                }

                if (cube instanceof BedrockCubeBox box) {
                    project(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
                } else if (cube instanceof BedrockCubePerFace box) {
                    project(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
                }

                if (!valid) {
                    return;
                }
            }

            var2 = part.children.iterator();

            do {
                if (!var2.hasNext()) {
                    return;
                }

                BedrockPart child = (BedrockPart)var2.next();
                collect(pose, child);
            } while (valid);
        } finally {
            pose.popPose();
        }
    }

    private static void project(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
        for (int i = 0; i < 8; i++) {
            corner.set(((i & 1) == 0 ? minX : maxX) / 16.0F, ((i & 2) == 0 ? minY : maxY) / 16.0F, ((i & 4) == 0 ? minZ : maxZ) / 16.0F, 1.0F);
            partTransform.transform(corner);
            if (corner.w <= 0.001F) {
                valid = false;
                return;
            }

            ScopePassBridge.rimPoint((corner.x / corner.w + 1.0F) * halfWidth, (corner.y / corner.w + 1.0F) * halfHeight);
        }
    }
}
