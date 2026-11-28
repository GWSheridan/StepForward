package io.github.gwsheridan.stepforward.config;

import io.github.gwsheridan.stepforward.movement.AttributeMode;
import io.github.gwsheridan.stepforward.movement.MovementMode;
import io.github.gwsheridan.stepforward.movement.StepPolicy;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class StepConfig {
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
    private static final String CLIENT_DEFAULTS = """
        # Step Forward visual preferences
        smooth-camera=true
        reduced-motion=false
        """;

    private StepConfig() {}

    public static StepPolicy server(Path path) throws IOException {
        Properties properties = read(path, SERVER_DEFAULTS);
        StepPolicy defaults = StepPolicy.DEFAULT;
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

    public static Visual client(Path path) throws IOException {
        Properties properties = read(path, CLIENT_DEFAULTS);
        return new Visual(flag(properties, "smooth-camera", true), flag(properties, "reduced-motion", false));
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

    private static boolean flag(Properties properties, String key, boolean fallback) {
        String value = properties.getProperty(key);
        if (value == null) {
            return fallback;
        }
        return switch (value) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException("Invalid boolean for " + key);
        };
    }

    public record Visual(boolean smoothCamera, boolean reducedMotion) {
        public static final Visual DEFAULT = new Visual(true, false);

        public boolean cameraEnabled() {
            return smoothCamera && !reducedMotion;
        }
    }
}
