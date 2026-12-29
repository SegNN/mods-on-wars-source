package dev.fieldlens;

public final class SignalLayout {
    private SignalLayout() {
    }

    public static SignalLayout.Layout fit(int w, int h) {
        int width = Math.max(1, Math.min(w - 16, Math.round(w * 0.75F)));
        int height = Math.max(18, Math.min(52, h / 8));
        int action = Math.max(0, (h - height) / 2);
        int title = Math.max(0, h / 2 - Math.round(h / 40.0F));
        return new SignalLayout.Layout((w - width) / 2, width, title, action, height, Math.max(0, h - 30));
    }

    public record Layout(int left, int width, int titleY, int actionY, int actionHeight, int exitY) {
    }
}
