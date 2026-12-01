package io.github.gwsheridan.stepforward.config;

import io.github.gwsheridan.stepforward.effects.KineticCue;
import io.github.gwsheridan.stepforward.movement.AttributeMode;
import io.github.gwsheridan.stepforward.movement.EnergyProfile;
import io.github.gwsheridan.stepforward.movement.KineticAbility;
import io.github.gwsheridan.stepforward.movement.MomentumProfile;
import io.github.gwsheridan.stepforward.movement.MovementMode;
import io.github.gwsheridan.stepforward.movement.StepPolicy;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Properties;
import java.util.stream.Collectors;

public final class StepConfig {
    public static final String PRESET_FILE = "stepforward-preset.properties";
    public static final String ASCENDANT_LANDING_FILE = "stepforward-ascendant-landing.properties";
    private static final String PRESET_HEADER = "# World preset: classic, vanilla-plus, or technology\n";
    private static final String SERVER_DEFAULTS = """
        # Step Forward movement policy for this world
        mode=adaptive
        height=1.25
        max-height=1.25
        sprinting=true
        sneaking=false
        edge-protection=true
        preserve-external-height=true
        attribute-mode=adaptive
        suppress-auto-jump=true
        allow-player-modes=true
        """;
    private static final String MOMENTUM_DEFAULTS = """
        # Optional input acceleration and traction
        momentum.enabled=false
        momentum.acceleration=0.36
        momentum.braking=0.48
        momentum.turning=0.32
        momentum.sprint-grip=0.84
        momentum.air-control=0.55
        momentum.swim-control=0.8
        momentum.climb-control=0.9
        momentum.landing-retention=0.82
        """;
    private static final String CLIENT_DEFAULTS = """
        # Step Forward visual preferences
        smooth-camera=true
        reduced-motion=false
        """;
    private static final String ENERGY_DEFAULTS = """
        # Kinetic Energy policy for this world
        enabled=false
        allow-unequipped-generation=true
        capacity=100
        emergency-reserve=8
        energy-per-block=1.5
        generation-limit-per-second=6.0
        passive-regeneration-per-second=0.0
        death-retention=0.5
        """;
    private static final String HUD_DEFAULTS = """
        # Step Forward HUD preferences
        visible=false
        position=top-left
        scale=100
        reduced-motion=false
        """;

    private StepConfig() {}

    public static WorldPreset preset(Path path) throws IOException {
        String id = read(path, presetProperties(WorldPreset.VANILLA_PLUS)).getProperty("preset", WorldPreset.VANILLA_PLUS.id());
        return WorldPreset.byId(id).orElseThrow(() -> new IllegalArgumentException("Unknown world preset: " + id));
    }

    public static void savePreset(Path path, WorldPreset preset) throws IOException {
        writeAtomically(path, presetProperties(preset));
    }

    private static String presetProperties(WorldPreset preset) {
        return PRESET_HEADER + "preset=" + preset.id() + "\n";
    }

    public static WorldMovementSettings world(Path directory, WorldPreset preset) throws IOException {
        return new WorldMovementSettings(
            server(directory.resolve("stepforward.properties"), preset.stepping()),
            momentum(directory.resolve("stepforward-momentum.properties")),
            abilities(directory.resolve("stepforward-abilities.properties")),
            energy(directory.resolve("stepforward-energy.properties"), preset.energy()),
            technology(directory.resolve("stepforward-technology.properties"), preset.technologyEnabled()));
    }

    public static StepPolicy server(Path path) throws IOException {
        return server(path, StepPolicy.DEFAULT);
    }

    public static StepPolicy server(Path path, StepPolicy defaults) throws IOException {
        Properties properties = readOverrides(path, SERVER_DEFAULTS);
        MovementMode mode = MovementMode.byId(properties.getProperty("mode", defaults.mode().id()))
            .orElseThrow(() -> new IllegalArgumentException("Invalid mode"));
        AttributeMode attributeMode = AttributeMode.byId(
            properties.getProperty("attribute-mode", defaults.attributeMode().id()))
            .orElseThrow(() -> new IllegalArgumentException("Invalid attribute-mode"));
        return new StepPolicy(
            mode,
            Float.parseFloat(properties.getProperty("height", Float.toString(defaults.height()))),
            Float.parseFloat(properties.getProperty("max-height", Float.toString(defaults.limit()))),
            flag(properties, "sprinting", defaults.sprinting()),
            flag(properties, "sneaking", defaults.sneaking()),
            flag(properties, "edge-protection", defaults.edgeProtection()),
            flag(properties, "preserve-external-height", defaults.preserveExternalHeight()),
            flag(properties, "suppress-auto-jump", defaults.suppressAutoJump()),
            flag(properties, "allow-player-modes", defaults.allowPlayerModes()),
            attributeMode);
    }

    public static MomentumProfile momentum(Path path) throws IOException {
        Properties properties = readOverrides(path, MOMENTUM_DEFAULTS);
        MomentumProfile defaultsMomentum = MomentumProfile.DEFAULT;
        return new MomentumProfile(
            flag(properties, "momentum.enabled", defaultsMomentum.enabled()),
            decimal(properties, "momentum.acceleration", defaultsMomentum.acceleration()),
            decimal(properties, "momentum.braking", defaultsMomentum.braking()),
            decimal(properties, "momentum.turning", defaultsMomentum.turning()),
            decimal(properties, "momentum.sprint-grip", defaultsMomentum.sprintGrip()),
            decimal(properties, "momentum.air-control", defaultsMomentum.airControl()),
            decimal(properties, "momentum.swim-control", defaultsMomentum.swimControl()),
            decimal(properties, "momentum.climb-control", defaultsMomentum.climbControl()),
            decimal(properties, "momentum.landing-retention", defaultsMomentum.landingRetention()));
    }

    public static Visual client(Path path) throws IOException {
        Properties properties = read(path, CLIENT_DEFAULTS);
        return new Visual(flag(properties, "smooth-camera", true), flag(properties, "reduced-motion", false));
    }

    public static HudPreferences hud(Path path) throws IOException {
        Properties values = read(path, HUD_DEFAULTS);
        var defaults = HudPreferences.DEFAULT;
        var position = HudPreferences.Anchor.valueOf(values.getProperty("position", defaults.anchor().id())
            .replace('-', '_').toUpperCase(Locale.ROOT));
        var scale = HudPreferences.Scale.atPercent(Integer.parseInt(values.getProperty("scale", "100")));
        return new HudPreferences(flag(values, "visible", defaults.visible()), position, scale,
            flag(values, "reduced-motion", defaults.reducedMotion()));
    }

    public static void saveHud(Path path, HudPreferences settings) throws IOException {
        String content = "# Step Forward HUD preferences\nvisible=" + settings.visible()
            + "\nposition=" + settings.anchor().id() + "\nscale=" + settings.scale().percent()
            + "\nreduced-motion=" + settings.reducedMotion() + "\n";
        writeAtomically(path, content);
    }

    public static EffectPreferences effects(Path path) throws IOException {
        Properties values = read(path, effectProperties(EffectPreferences.DEFAULT));
        var defaults = EffectPreferences.Sound.DEFAULT;
        var sounds = new EnumMap<KineticCue, EffectPreferences.Sound>(KineticCue.class);
        for (KineticCue cue : KineticCue.values()) {
            String prefix = cue.id() + ".";
            int volume = Integer.parseInt(values.getProperty(prefix + "volume", Integer.toString(defaults.volume())));
            sounds.put(cue, new EffectPreferences.Sound(volume, flag(values, prefix + "muted", defaults.muted())));
        }
        return new EffectPreferences(flag(values, "reduced-effects", false), sounds);
    }

    public static void saveEffects(Path path, EffectPreferences settings) throws IOException {
        writeAtomically(path, effectProperties(settings));
    }

    private static String effectProperties(EffectPreferences settings) {
        var content = new StringBuilder("# Step Forward sound and effect preferences\nreduced-effects=")
            .append(settings.reducedEffects()).append('\n');
        for (KineticCue cue : KineticCue.values()) {
            var sound = settings.sound(cue);
            content.append(cue.id()).append(".volume=").append(sound.volume()).append('\n');
            content.append(cue.id()).append(".muted=").append(sound.muted()).append('\n');
        }
        return content.toString();
    }

    private static void writeAtomically(Path path, String content) throws IOException {
        Path target = path.toAbsolutePath();
        Files.createDirectories(target.getParent());
        Path temporary = Files.createTempFile(target.getParent(), "stepforward-", ".tmp");
        try {
            Files.writeString(temporary, content, StandardCharsets.UTF_8);
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    public static AbilitySettings abilities(Path path) throws IOException {
        StringBuilder template = new StringBuilder("# Optional movement abilities for this world\nenabled=false\n");
        for (KineticAbility ability : KineticAbility.values()) {
            var defaults = ability.defaults();
            String prefix = ability.id() + ".";
            template.append('\n')
                .append(prefix).append("enabled=true\n")
                .append(prefix).append("multiplayer=true\n")
                .append(prefix).append("cooldown=").append(defaults.cooldownTicks()).append('\n')
                .append(prefix).append("strength=").append(defaults.strength()).append('\n')
                .append(prefix).append("range=").append(defaults.range()).append('\n')
                .append(prefix).append("duration=").append(defaults.durationTicks()).append('\n')
                .append(prefix).append("required-item=\n")
                .append(prefix).append("energy-cost=").append(defaults.energyCost()).append('\n');
        }
        Properties properties = readOverrides(path, template.toString());
        return new AbilitySettings(flag(properties, "enabled", false), properties);
    }

    public static EnergyProfile energy(Path path) throws IOException {
        return energy(path, EnergyProfile.DEFAULT);
    }

    public static EnergyProfile energy(Path path, EnergyProfile defaults) throws IOException {
        Properties properties = readOverrides(path, ENERGY_DEFAULTS);
        return new EnergyProfile(flag(properties, "enabled", defaults.enabled()),
            flag(properties, "allow-unequipped-generation", defaults.allowUnequipped()),
            Integer.parseInt(properties.getProperty("capacity", Integer.toString(defaults.capacity()))),
            Integer.parseInt(properties.getProperty("emergency-reserve", Integer.toString(defaults.emergencyReserve()))),
            decimal(properties, "energy-per-block", defaults.perBlock()),
            decimal(properties, "generation-limit-per-second", defaults.generationLimit()),
            decimal(properties, "passive-regeneration-per-second", defaults.passiveRegeneration()),
            decimal(properties, "death-retention", defaults.deathRetention()));
    }

    public static TechnologySettings technology(Path path) throws IOException {
        return technology(path, true);
    }

    public static ExternalEnergySettings externalEnergy(Path path) throws IOException {
        var fallback = ExternalEnergySettings.DEFAULT;
        Properties values = read(path, "# Optional external power input for the Kinetic Charger\nenabled=" + fallback.enabled()
            + "\nmilli-ke-per-unit=" + fallback.milliKePerUnit() + "\ninput-per-tick=" + fallback.inputPerTick() + "\n");
        return new ExternalEnergySettings(flag(values, "enabled", fallback.enabled()),
            Integer.parseInt(values.getProperty("milli-ke-per-unit", Integer.toString(fallback.milliKePerUnit()))),
            Integer.parseInt(values.getProperty("input-per-tick", Integer.toString(fallback.inputPerTick()))));
    }

    public static AscendantLandingSettings ascendantLanding(Path path) throws IOException {
        var defaults = AscendantLandingSettings.DEFAULT;
        Properties values = read(path, "# Powered landings for the full Ascendant set\n# enabled=" + defaults.enabled()
            + "\n# energy-cost=" + defaults.energyCost() + "\n# minimum-damage=" + defaults.minimumDamage()
            + "\n# reduction-percent=" + defaults.reductionPercent() + "\n");
        return new AscendantLandingSettings(flag(values, "enabled", defaults.enabled()),
            Integer.parseInt(values.getProperty("energy-cost", Integer.toString(defaults.energyCost()))),
            Integer.parseInt(values.getProperty("minimum-damage", Integer.toString(defaults.minimumDamage()))),
            Integer.parseInt(values.getProperty("reduction-percent", Integer.toString(defaults.reductionPercent()))));
    }

    public static TechnologySettings technology(Path path, boolean defaultMasterEnabled) throws IOException {
        StringBuilder defaults = new StringBuilder("# Kinetic technology policy for this world\ntechnology.enabled=true\n");
        for (TechnologySettings.Feature feature : TechnologySettings.Feature.values()) {
            defaults.append(feature.property()).append("=true\n");
        }
        Properties values = readOverrides(path, defaults.toString());
        boolean masterEnabled = flag(values, "technology.enabled", defaultMasterEnabled);
        int enabled = 0;
        for (TechnologySettings.Feature feature : TechnologySettings.Feature.values()) {
            if (flag(values, feature.property(), true) && masterEnabled) {
                enabled |= feature.mask();
            }
        }
        return new TechnologySettings(enabled);
    }

    private static Properties readOverrides(Path path, String examples) throws IOException {
        String template = examples.lines().map(line -> line.isBlank() || line.startsWith("#") ? line : "# " + line)
            .collect(Collectors.joining("\n", "# Uncomment settings to override the world preset. Examples use Vanilla Plus.\n", "\n"));
        return read(path, template);
    }

    private static Properties read(Path path, String defaults) throws IOException {
        if (Files.notExists(path)) {
            Files.createDirectories(path.toAbsolutePath().getParent());
            Files.writeString(path, defaults, StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.CREATE_NEW);
        }
        Properties properties = new Properties();
        try (var reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        return properties;
    }

    static boolean flag(Properties properties, String key, boolean fallback) {
        return switch (properties.getProperty(key, Boolean.toString(fallback))) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException("Invalid boolean for " + key);
        };
    }

    private static float decimal(Properties properties, String key, float fallback) {
        return Float.parseFloat(properties.getProperty(key, Float.toString(fallback)));
    }

    public record Visual(boolean smoothCamera, boolean reducedMotion) {
        public static final Visual DEFAULT = new Visual(true, false);

        public boolean cameraEnabled() {
            return smoothCamera && !reducedMotion;
        }
    }
}
