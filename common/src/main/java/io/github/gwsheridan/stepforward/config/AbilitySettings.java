package io.github.gwsheridan.stepforward.config;

import io.github.gwsheridan.stepforward.movement.KineticAbility;
import java.util.EnumMap;
import java.util.Objects;
import java.util.Properties;

public final class AbilitySettings {
    public static final AbilitySettings DISABLED = new AbilitySettings(false, new Properties());
    private final boolean enabled;
    private final EnumMap<KineticAbility, KineticAbility.Rule> rules = new EnumMap<>(KineticAbility.class);

    public AbilitySettings(boolean enabled, Properties file) {
        this.enabled = enabled;
        for (KineticAbility ability : KineticAbility.values()) {
            String prefix = ability.id() + ".";
            var defaults = ability.defaults();
            rules.put(ability, new KineticAbility.Rule(
                StepConfig.flag(file, prefix + "enabled", defaults.enabled()),
                StepConfig.flag(file, prefix + "multiplayer", defaults.multiplayer()),
                Integer.parseInt(file.getProperty(prefix + "cooldown", Integer.toString(defaults.cooldownTicks()))),
                Float.parseFloat(file.getProperty(prefix + "strength", Float.toString(defaults.strength()))),
                Float.parseFloat(file.getProperty(prefix + "range", Float.toString(defaults.range()))),
                Integer.parseInt(file.getProperty(prefix + "duration", Integer.toString(defaults.durationTicks()))),
                file.getProperty(prefix + "required-item", defaults.requiredItem()),
                Integer.parseInt(file.getProperty(prefix + "energy-cost", Integer.toString(defaults.energyCost())))));
        }
    }

    public int mask(boolean multiplayer) {
        int mask = 0;
        if (enabled) {
            for (KineticAbility ability : KineticAbility.values()) {
                if (allows(ability, multiplayer)) {
                    mask |= ability.mask();
                }
            }
        }
        return mask;
    }

    public boolean allows(KineticAbility ability, boolean multiplayer) {
        var rule = rule(ability);
        return enabled && rule.enabled() && (!multiplayer || rule.multiplayer());
    }

    public KineticAbility.Rule rule(KineticAbility ability) {
        return Objects.requireNonNull(rules.get(ability));
    }

}
