package io.github.gwsheridan.stepforward.minecraft.client;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;

final class ConfirmedActionButton extends Button {
    ConfirmedActionButton(int x, int y, int width, int height, Component message, OnPress press) {
        super(x, y, width, height, message, press, DEFAULT_NARRATION);
    }

    @Override
    public void playDownSound(SoundManager sounds) {
        // The server confirms successful transactions before Step Forward plays the cue.
    }
}
