package dev.dimasik.client.ui.screen;

import dev.dimasik.client.system.network.proxy.ProxyManager;
import dev.dimasik.client.system.network.proxy.ProxySettings;
import java.io.IOException;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

/** Essence's multiplayer proxy form adapted to Minecraft 26.2. */
public final class ProxyScreen extends Screen {
    private final Screen parent;
    private ProxySettings draft;
    private EditBox address;
    private EditBox username;
    private EditBox password;
    private Checkbox enabled;
    private int top;
    private String error = "";

    public ProxyScreen(Screen parent) {
        super(Component.literal("Прокси"));
        this.parent = parent;
        this.draft = ProxyManager.settings();
    }

    @Override
    protected void init() {
        if (address != null) draft = readDraft();
        int left = width / 2 - 110;
        top = Math.max(28, (height - 220) / 2);
        address = field(left, top + 18, 1024, "Адрес:порт", draft.address());
        address.setHint(Component.literal("127.0.0.1:1080"));
        username = field(left, top + 60, 255, "Логин", draft.username());
        password = field(left, top + 102, 255, "Пароль", draft.password());
        password.addFormatter((text, offset) -> FormattedCharSequence.forward("*".repeat(text.length()), Style.EMPTY));
        password.active = draft.type() == ProxySettings.Type.SOCKS5;
        addRenderableWidget(Button.builder(Component.literal(draft.type().name()), button -> {
            ProxySettings value = readDraft();
            draft = new ProxySettings(value.enabled(), value.type() == ProxySettings.Type.SOCKS5
                    ? ProxySettings.Type.SOCKS4 : ProxySettings.Type.SOCKS5,
                    value.address(), value.username(), value.password());
            password.active = draft.type() == ProxySettings.Type.SOCKS5;
            button.setMessage(Component.literal(draft.type().name()));
            error = "";
        }).bounds(left, top + 132, 80, 20).build());
        enabled = addRenderableWidget(Checkbox.builder(Component.literal("Включить прокси"), font)
                .pos(left + 86, top + 132).selected(draft.enabled()).build());
        addRenderableWidget(Button.builder(Component.literal("Применить"), button -> apply())
                .bounds(left, top + 185, 108, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Отменить"), button -> onClose())
                .bounds(left + 112, top + 185, 108, 20).build());
        setInitialFocus(address);
    }

    private EditBox field(int x, int y, int maxLength, String label, String value) {
        EditBox field = new EditBox(font, x, y, 220, 20, Component.literal(label));
        field.setMaxLength(maxLength);
        field.setValue(value);
        field.setResponder(text -> error = "");
        return addRenderableWidget(field);
    }

    private ProxySettings readDraft() {
        return new ProxySettings(enabled.selected(), draft.type(), address.getValue(), username.getValue(), password.getValue());
    }

    private void apply() {
        try {
            ProxyManager.save(readDraft());
            onClose();
        } catch (IllegalArgumentException e) {
            error = e.getMessage() != null && e.getMessage().matches(".*[А-Яа-я].*")
                    ? e.getMessage() : "Неверный адрес или порт (1–65535)";
        } catch (IOException e) {
            error = "Не удалось сохранить настройки прокси";
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.centeredText(font, title, width / 2, top - 20, 0xFFFFFFFF);
        graphics.text(font, "Адрес:порт", width / 2 - 110, top + 5, 0xFFA0A0A0);
        graphics.text(font, "Логин (необязательно)", width / 2 - 110, top + 47, 0xFFA0A0A0);
        graphics.text(font, draft.type() == ProxySettings.Type.SOCKS4 ? "Пароль (не используется в SOCKS4)" : "Пароль (необязательно)",
                width / 2 - 110, top + 89, 0xFFA0A0A0);
        if (!error.isEmpty()) graphics.textWithWordWrap(font, Component.literal(error), width / 2 - 110, top + 157, 220, 0xFFFF5555);
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }
}
