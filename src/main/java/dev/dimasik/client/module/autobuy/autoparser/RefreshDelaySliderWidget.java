package dev.dimasik.client.module.autobuy.autoparser;

import dev.dimasik.client.module.autobuy.AutoBuy;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

public final class RefreshDelaySliderWidget extends AbstractSliderButton {
    private final AutoBuy owner;

    public RefreshDelaySliderWidget(int x, int y, int width, int height, AutoBuy owner) {
        super(x, y, width, height, Component.empty(), (owner.getRefreshDelayMillis() - 100) / 4900.0);
        this.owner = owner;
        updateMessage();
    }

    private int millis() {
        return 100 + (int)Math.round(value * 98) * 50;
    }

    @Override
    protected void updateMessage() {
        setMessage(Component.literal("Обновл.: " + millis() + " мс"));
    }

    @Override
    protected void applyValue() {
        owner.setRefreshDelayMillis(millis());
    }
}
