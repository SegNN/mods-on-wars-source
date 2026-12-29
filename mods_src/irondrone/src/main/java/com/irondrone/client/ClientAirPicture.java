package com.irondrone.client;

import com.irondrone.network.AirPicturePayload;
import java.util.HashMap;
import java.util.Map;
import org.jetbrains.annotations.Nullable;

public final class ClientAirPicture {
    private static final float INTERVAL = 0.5F;
    private static final long STALE_MILLIS = 2500L;
    private static final float CARRY = 0.6F;
    @Nullable
    private static AirPicturePayload picture;
    private static long received;
    private static Map<Integer, float[]> velocity = Map.of();

    private ClientAirPicture() {
    }

    public static void accept(AirPicturePayload next) {
        Map<Integer, float[]> v = new HashMap<>();
        if (picture != null && picture.post() == next.post()) {
            Map<Integer, AirPicturePayload.Blip> before = new HashMap<>();

            for (AirPicturePayload.Blip b : picture.blips()) {
                before.put(b.id(), b);
            }

            for (AirPicturePayload.Blip b : next.blips()) {
                AirPicturePayload.Blip a = before.get(b.id());
                if (a != null) {
                    v.put(b.id(), new float[]{(b.x() - a.x()) / 0.5F, (b.y() - a.y()) / 0.5F, (b.z() - a.z()) / 0.5F});
                }
            }
        }

        ConsoleLog.next(picture, next);
        picture = next;
        velocity = v;
        received = System.currentTimeMillis();
    }

    @Nullable
    public static AirPicturePayload of(int post) {
        return picture != null && picture.post() == post && System.currentTimeMillis() - received < 2500L ? picture : null;
    }

    @Nullable
    public static float[] velocity(AirPicturePayload.Blip b) {
        return velocity.get(b.id());
    }

    public static float[] position(AirPicturePayload.Blip b) {
        float[] v = velocity.get(b.id());
        float t = Math.min(0.6F, (float)(System.currentTimeMillis() - received) / 1000.0F);
        return v == null ? new float[]{b.x(), b.y(), b.z()} : new float[]{b.x() + v[0] * t, b.y() + v[1] * t, b.z() + v[2] * t};
    }

    public static void clear() {
        picture = null;
        velocity = Map.of();
    }
}
