package dev.fieldlens;

public final class SettingsLayout {
    private SettingsLayout() {
    }

    public static int top(int height) {
        return Math.max(5, (height - 222) / 2);
    }

    public static int settingsFooter(int height, int contentTop) {
        int stride = Math.max(20, Math.min(32, (height - contentTop - 48) / 6));
        return footerY(height, contentTop + 5 * stride + 20);
    }

    public static SettingsLayout.Content groupedContent(int height, int contentTop, int groups) {
        int footer = settingsFooter(height, contentTop);
        int available = footer - contentTop - 1;
        int row = Math.max(20, Math.min(27, (available - 10 * groups) / 4));
        int header = Math.max(10, Math.min(row, (available - 4 * row) / groups));
        return new SettingsLayout.Content(row, header, footer);
    }

    public static int footerY(int height, int contentBottom) {
        return Math.max(contentBottom + 4, Math.min(height - 24, contentBottom + (height - contentBottom - 20) / 2));
    }

    public static int[] footerWidths(int available, int resetText, int helpText, int doneText) {
        int[] widths = new int[]{resetText + 12, helpText + 12, doneText + 12};
        int spare = available - 8 - widths[0] - widths[1] - widths[2];

        for (int i = 0; i < 3; i++) {
            int share = spare / (3 - i);
            widths[i] += share;
            spare -= share;
        }

        return widths;
    }

    public record Content(int rowStep, int headerStep, int footer) {
    }
}
