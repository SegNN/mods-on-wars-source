package dev.fieldlens.weapon;

import dev.fieldlens.SettingsLayout;

public final class IndependentSettingsLayout {
    private IndependentSettingsLayout() {
    }

    public static IndependentSettingsLayout.Metrics plan(int height, int contentTop) {
        return plan(height, contentTop, 5);
    }

    public static IndependentSettingsLayout.Metrics plan(int height, int contentTop, int groups) {
        int footer = SettingsLayout.settingsFooter(height, contentTop);
        int available = footer - contentTop - 2;
        boolean compact = available < groups * 20 + 88;
        int headers = compact ? (groups + 1) / 2 : groups;
        int step = Math.min(25, (available - (compact ? 2 : 0)) / (headers + 4));
        return new IndependentSettingsLayout.Metrics(step, step, footer, compact);
    }

    public record Metrics(int rowStep, int headerStep, int footer, boolean compact) {
    }
}
