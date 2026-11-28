package io.github.gwsheridan.stepforward.config;

import io.github.gwsheridan.stepforward.effects.KineticCue;
import java.util.Map;

public record EffectPreferences(boolean reducedEffects, Map<KineticCue, Sound> sounds) {
    public static final EffectPreferences DEFAULT = new EffectPreferences(false, Map.of());

    public EffectPreferences {
        sounds = Map.copyOf(sounds);
    }

    public Sound sound(KineticCue cue) {
        return sounds.getOrDefault(cue, Sound.DEFAULT);
    }

    public record Sound(int volume, boolean muted) {
        public static final Sound DEFAULT = new Sound(55, false);

        public Sound {
            if (volume < 0 || volume > 100) {
                throw new IllegalArgumentException("Cue volume must be between 0 and 100");
            }
        }

        public float gain() {
            return muted ? 0 : volume / 100F;
        }
    }
}
