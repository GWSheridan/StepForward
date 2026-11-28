package io.github.gwsheridan.stepforward.config;

import java.util.Locale;

public record HudPreferences(boolean visible, Anchor anchor, Scale scale, boolean reducedMotion) {
    public static final HudPreferences DEFAULT = new HudPreferences(false, Anchor.TOP_LEFT, Scale.NORMAL, false);

    public enum Anchor {
        TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT;

        public String id() {
            return name().toLowerCase(Locale.ROOT).replace('_', '-');
        }
    }

    public enum Scale {
        SMALL(75), NORMAL(100), LARGE(125), EXTRA_LARGE(150);

        private final int percent;

        Scale(int percent) {
            this.percent = percent;
        }

        public int percent() {
            return percent;
        }

        public static Scale atPercent(int percent) {
            for (Scale scale : values()) {
                if (scale.percent == percent) {
                    return scale;
                }
            }
            throw new IllegalArgumentException("Invalid HUD scale");
        }
    }
}
