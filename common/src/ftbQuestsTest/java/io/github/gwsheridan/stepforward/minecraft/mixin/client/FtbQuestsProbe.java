package io.github.gwsheridan.stepforward.minecraft.mixin.client;

import io.github.gwsheridan.stepforward.minecraft.FtbQuestsPlaytest;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.core.UUIDUtil;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class FtbQuestsProbe {
    @Shadow @Final @Mutable private User user;
    @Unique private FtbQuestsPlaytest stepforward$questTest;

    @Inject(method = "tick", at = @At("TAIL"))
    private void stepforward$testQuests(CallbackInfo callback) {
        Minecraft game = (Minecraft) (Object) this;
        if (stepforward$questTest == null) {
            if (!game.isGameLoadFinished() || game.getOverlay() != null) {
                return;
            }
            String name = "StepQuestTester";
            user = new User(name, UUIDUtil.createOfflinePlayerUUID(name), "", Optional.empty(), Optional.empty(), User.Type.LEGACY);
            stepforward$questTest = new FtbQuestsPlaytest(game);
        } else {
            stepforward$questTest.tick(game);
        }
    }
}
