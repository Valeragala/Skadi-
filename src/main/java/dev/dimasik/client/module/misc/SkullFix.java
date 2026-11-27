package dev.dimasik.client.module.misc;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.HandViewEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PlayerHeadItem;

public class SkullFix extends Module {
    private static final String NAME = "SkullFix";
    private static final String DESCRIPTION = "Фиксит отображение голов";

    private static SkullFix instance;

    private final CheckboxSetting fixHand = new CheckboxSetting("Фикс в руке", true);
    private final CheckboxSetting fixHotbar = new CheckboxSetting("Фикс в хотбаре", true);

    private final SliderSetting handScale = new SliderSetting("Масштаб в руке", 0.78F, 0.4F, 1.4F).m_828(0.01F);
    private final SliderSetting handX = new SliderSetting("X в руке", 0.0F, -1.0F, 1.0F).m_828(0.01F);
    private final SliderSetting handY = new SliderSetting("Y в руке", -0.18F, -1.0F, 1.0F).m_828(0.01F);
    private final SliderSetting handZ = new SliderSetting("Z в руке", -0.12F, -1.0F, 1.0F).m_828(0.01F);

    private final SliderSetting hotbarScale = new SliderSetting("Масштаб в хотбаре", 0.9F, 0.4F, 1.5F).m_828(0.01F);
    private final SliderSetting hotbarY = new SliderSetting("Смещение Y хотбар", 0.0F, -8.0F, 8.0F).m_828(0.1F);

    private final AhEvent2<HandViewEvent> handViewListener = this::onHandView;

    public SkullFix() {
        super(NAME, DESCRIPTION, Category.MISC);
        instance = this;
        this.m_795(
                this.fixHand,
                this.fixHotbar,
                this.handScale,
                this.handX,
                this.handY,
                this.handZ,
                this.hotbarScale,
                this.hotbarY
        );
    }

    public static SkullFix getInstance() {
        return instance;
    }

    public boolean isSkull(ItemStack stack) {
        return stack != null && !stack.isEmpty()
                && (stack.getItem() instanceof PlayerHeadItem || stack.getItem() == Items.PLAYER_HEAD);
    }

    private void onHandView(HandViewEvent event) {
        if (!this.m_776() || !this.fixHand.m_8768()) {
            return;
        }

        ItemStack stack = event.stack();
        if (!this.isSkull(stack)) {
            return;
        }

        PoseStack poseStack = event.matrices();
        float scale = this.handScale.m_8768();
        poseStack.translate(this.handX.m_8768(), this.handY.m_8768(), this.handZ.m_8768());
        poseStack.scale(scale, scale, scale);
    }

    public boolean shouldFixGui(ItemStack stack) {
        return this.m_776() && this.fixHotbar.m_8768() && this.isSkull(stack);
    }

    public float getHotbarScale() {
        return !this.m_776() || !this.fixHotbar.m_8768() ? 1.0F : this.hotbarScale.m_8768();
    }

    public float getHotbarYOffset() {
        return !this.m_776() || !this.fixHotbar.m_8768() ? 0.0F : this.hotbarY.m_8768();
    }
}
