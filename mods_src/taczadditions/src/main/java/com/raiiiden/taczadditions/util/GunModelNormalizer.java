package com.raiiiden.taczadditions.util;

import com.tacz.guns.client.model.BedrockGunModel;
import com.tacz.guns.client.model.bedrock.BedrockPart;

public class GunModelNormalizer {
    public static void normalizeGunModel(BedrockGunModel model) {
        BedrockPart root = model.getRootNode();
        if (root != null) {
            root.offsetX = root.offsetX - root.x;
            root.offsetY = root.offsetY - root.y;
            root.offsetZ = root.offsetZ - root.z;
            root.x = 0.0F;
            root.y = 0.0F;
            root.z = 0.0F;
        }
    }
}
