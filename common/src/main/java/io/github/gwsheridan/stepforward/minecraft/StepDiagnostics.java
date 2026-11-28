package io.github.gwsheridan.stepforward.minecraft;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;

final class StepDiagnostics {
    private static final List<String> APOTHIC_MODS = List.of(
        "apotheosis", "apothic_attributes", "apothic_enchanting", "apothic_spawners");

    private StepDiagnostics() {}

    static int attributes(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        float effective = player.maxUpStep();
        StepAttributes step = ((StepHeightAccess) player).stepforward$stepAttributes();
        message(source, Component.translatable("stepforward.command.step_height",
            format(step.externalHeight()), format(effective)));
        for (Holder<Attribute> attribute : List.of(Attributes.STEP_HEIGHT, Attributes.MOVEMENT_SPEED,
            Attributes.JUMP_STRENGTH, Attributes.GRAVITY)) {
            var instance = player.getAttribute(attribute);
            if (instance == null) {
                continue;
            }
            message(source, Component.translatable("stepforward.command.attribute",
                Component.translatable(attribute.value().getDescriptionId()),
                format(instance.getBaseValue()), format(instance.getValue())));
            instance.getModifiers().stream()
                .sorted(Comparator.comparing(modifier -> modifier.id().toString()))
                .forEach(modifier -> message(source, Component.translatable("stepforward.command.modifier",
                    modifier.id().toString(), modifier.operation().getSerializedName(), format(modifier.amount()))));
        }
        return 1;
    }

    static int compatibility(CommandSourceStack source, Function<String, Optional<String>> modVersion) {
        List<String> installed = APOTHIC_MODS.stream()
            .flatMap(id -> modVersion.apply(id).stream().map(version -> id + " " + version))
            .toList();
        message(source, installed.isEmpty()
            ? Component.translatable("stepforward.command.compatibility_none")
            : Component.translatable("stepforward.command.compatibility", String.join(", ", installed)));
        return 1;
    }

    static int conflicts(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        player.maxUpStep();
        StepAttributes step = ((StepHeightAccess) player).stepforward$stepAttributes();
        var policy = StepAssist.activePolicy(player);
        var key = step.fallback() ? "stepforward.command.attribute_fallback" : "stepforward.command.attribute_mode";
        message(source, Component.translatable(key, policy.attributeMode().id()));
        return 1;
    }

    private static void message(CommandSourceStack source, Component text) {
        source.sendSuccess(() -> text, false);
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.3f", value);
    }
}
