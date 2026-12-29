package dev.fieldlens;

public record RenderResolution(int width, int height) {
    public static RenderResolution plan(int width, int height, double requested, int limit) {
        if (width > 0 && height > 0 && limit > 0) {
            double scale = Double.isFinite(requested) ? Compat.clamp(requested, 1.0, 4.0) : 1.0;
            scale = Math.min(scale, Math.min((double)limit / width, (double)limit / height));
            return new RenderResolution(Math.max(1, (int)Math.floor(width * scale)), Math.max(1, (int)Math.floor(height * scale)));
        } else {
            throw new IllegalArgumentException("Invalid framebuffer size");
        }
    }
}
