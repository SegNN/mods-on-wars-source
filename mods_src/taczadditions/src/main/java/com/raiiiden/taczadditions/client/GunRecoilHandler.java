package com.raiiiden.taczadditions.client;

public class GunRecoilHandler {
    public static float recoilX = 0.0F;
    public static float recoilY = 0.0F;
    public static float recoilZ = 0.0F;
    public static long lastRecoilTime = 0L;

    public static void trigger(float x, float y, float z) {
        recoilX = x;
        recoilY = y;
        recoilZ = z;
        lastRecoilTime = System.currentTimeMillis();
    }
}
