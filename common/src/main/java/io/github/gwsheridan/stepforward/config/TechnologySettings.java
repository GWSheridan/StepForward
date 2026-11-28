package io.github.gwsheridan.stepforward.config;

public record TechnologySettings(int enabledMask) {
    public static final TechnologySettings DISABLED = new TechnologySettings(0);
    public static final TechnologySettings DEFAULT = new TechnologySettings((1 << Feature.values().length) - 1);

    public boolean enabled(Feature feature) {
        return (enabledMask & feature.mask()) != 0;
    }

    public enum Feature {
        WORKBENCH("workbench.enabled"),
        CHARGER("charger.enabled"),
        ANALYSER("analyser.enabled"),
        CALIBRATION("calibration.enabled"),
        ASSEMBLY("assembly.enabled"),
        CORE("core.enabled"),
        EQUIPMENT("equipment.enabled");

        private final String property;

        Feature(String property) {
            this.property = property;
        }

        public String property() {
            return property;
        }

        int mask() {
            return 1 << ordinal();
        }
    }
}
