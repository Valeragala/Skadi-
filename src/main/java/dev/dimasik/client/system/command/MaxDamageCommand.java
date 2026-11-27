package dev.dimasik.client.system.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.combat.Aura;
import dev.dimasik.client.system.aura.MaxDamageText;
import dev.dimasik.client.system.core.MinecraftContext;
import dev.dimasik.client.system.feature.AiTesterUtils;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

public final class MaxDamageCommand extends ClientCommand implements MinecraftContext {
    public MaxDamageCommand() { super("maxdamage", "md"); }

    private Aura aura() { return DimasikClient.m_9057().m_9049().m_2801().m_3576(); }

    @Override
    public void build(LiteralArgumentBuilder<ClientSuggestionProvider> root) {
        root.executes(context -> info());
        root.then(m_7628("add").executes(context -> aura().addMaxDamageFromHand(false))
            .then(m_7628("offhand").executes(context -> aura().addMaxDamageFromHand(true))));
        root.then(m_7628("set").then(m_7624("name", StringArgumentType.greedyString()).executes(context -> {
            String name = MaxDamageText.filter(StringArgumentType.getString(context, "name"));
            if (name.isEmpty()) return 0;
            aura().getMaxDamageSelection().setFilter(name);
            aura().setMaxDamageEnabled(true);
            aura().saveMaxDamage();
            AiTesterUtils.m_6731("MaxDamage включён. Фильтр: " + name + ". Для ударов включи Aura.");
            return 1;
        })));
        root.then(m_7628("remove").executes(context -> {
            if (f_11537.player == null || f_11537.player.getMainHandItem().isEmpty()) {
                AiTesterUtils.m_6731("MaxDamage: возьми предмет в правую руку или укажи название после remove.");
                return 0;
            }
            return remove(f_11537.player.getMainHandItem().getHoverName().getString());
        }).then(m_7624("name", StringArgumentType.greedyString()).executes(context ->
            remove(MaxDamageText.filter(StringArgumentType.getString(context, "name"))))));
        root.then(m_7628("clear").executes(context -> {
            aura().getMaxDamageSelection().clear();
            aura().saveMaxDamage();
            AiTesterUtils.m_6731("MaxDamage: список и фильтр очищены. Автовыбор по бонусу урона, как в DLC.");
            return 1;
        }));
        root.then(m_7628("on").executes(context -> enabled(true)));
        root.then(m_7628("off").executes(context -> enabled(false)));
        root.then(m_7628("info").executes(context -> info()));
        root.then(m_7628("list").executes(context -> info()));
    }

    private int remove(String name) {
        boolean removed = aura().getMaxDamageSelection().remove(name);
        if (removed) aura().saveMaxDamage();
        AiTesterUtils.m_6731("MaxDamage: " + (removed ? "удалён " : "не найден ") + MaxDamageText.clean(name));
        return removed ? 1 : 0;
    }

    private int enabled(boolean enabled) {
        aura().setMaxDamageEnabled(enabled);
        aura().saveMaxDamage();
        AiTesterUtils.m_6731("MaxDamage " + (enabled ? "включён. Для ударов включи Aura." : "выключен."));
        return 1;
    }

    private int info() {
        var selection = aura().getMaxDamageSelection();
        AiTesterUtils.m_6731("MaxDamage: " + (aura().isMaxDamageEnabled() ? "включён" : "выключен"));
        if (!selection.names().isEmpty()) {
            for (String name : selection.names()) AiTesterUtils.m_6731(" • " + name);
        } else {
            AiTesterUtils.m_6731(selection.filter().isEmpty() ? "Автовыбор по бонусу урона." : "Фильтр: " + selection.filter());
        }
        AiTesterUtils.m_6731(".maxdamage add [offhand] — добавить название из руки; list | remove [название] | clear | on | off");
        AiTesterUtils.m_6731(".maxdamage set <название> — заменить список текстовым фильтром.");
        return 1;
    }
}
