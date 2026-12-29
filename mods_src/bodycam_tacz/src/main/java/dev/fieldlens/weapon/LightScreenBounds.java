package dev.fieldlens.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class LightScreenBounds {
    public static LightScreenBounds.Rect cone(Matrix4f viewProjection, Vector3f origin, Vector3f forward, int width, int height) {
        Vector3f axis = new Vector3f(forward).normalize();
        Vector3f right = new Vector3f(axis).cross(Math.abs(axis.y) > 0.95F ? new Vector3f(1.0F, 0.0F, 0.0F) : new Vector3f(0.0F, 1.0F, 0.0F)).normalize();
        Vector3f up = new Vector3f(right).cross(axis).normalize();
        Vector3f end = new Vector3f(axis).mul(26.0F).add(origin);
        float radius = (float)(26.0 * Math.sqrt(0.17862031) / 0.9063);
        double minX = Double.POSITIVE_INFINITY;
        double minY = minX;
        double maxX = -minX;
        double maxY = -minX;

        for (int i = 0; i < 5; i++) {
            Vector3f point = i == 0 ? new Vector3f(origin) : new Vector3f(end).fma((i % 2 == 0 ? 1 : -1) * radius, right).fma((i <= 2 ? 1 : -1) * radius, up);
            Vector4f clip = new Vector4f(point, 1.0F).mul(viewProjection);
            if (!clip.isFinite() || clip.w <= 0.01) {
                return new LightScreenBounds.Rect(0, 0, width, height);
            }

            double x = (clip.x / clip.w * 0.5 + 0.5) * width;
            double y = (clip.y / clip.w * 0.5 + 0.5) * height;
            minX = Math.min(minX, x);
            maxX = Math.max(maxX, x);
            minY = Math.min(minY, y);
            maxY = Math.max(maxY, y);
        }

        int x = (int)Math.max(0.0, Math.min((double)width, Math.floor(minX) - 2.0));
        int y = (int)Math.max(0.0, Math.min((double)height, Math.floor(minY) - 2.0));
        int ex = (int)Math.max((double)x, Math.min((double)width, Math.ceil(maxX) + 2.0));
        int ey = (int)Math.max((double)y, Math.min((double)height, Math.ceil(maxY) + 2.0));
        return new LightScreenBounds.Rect(x, y, ex - x, ey - y);
    }

    public record Rect(int x, int y, int width, int height) {
        public boolean empty() {
            return this.width == 0 || this.height == 0;
        }
    }
}
