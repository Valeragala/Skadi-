package dev.dimasik.client.module.autobuy.autoparser;

import dev.dimasik.client.module.autobuy.AutoBuy;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

public final class DiscountSliderWidget extends AbstractSliderButton {
    private final AutoBuy owner;

    public DiscountSliderWidget(int x, int y, int width, int height, AutoBuy owner) {
        super(x, y, width, height, Component.empty(), owner.m_3935() / 100.0);
        this.owner = owner;
        updateMessage();
    }

    @Override
    protected void updateMessage() {
        setMessage(Component.literal("Скидка: " + Math.round(value * 100) + "%"));
    }

    @Override
    protected void applyValue() {
        owner.m_3919((int)Math.round(value * 100));
    }
}
