package dev.dimasik.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.dimasik.client.module.misc.SkullFix;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.renderer.item.SpecialModelWrapper;
import net.minecraft.client.renderer.special.PlayerHeadSpecialRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SpecialModelWrapper.class)
public abstract class SkullSpecialModelMixin {
    @Shadow @Final
    private SpecialModelRenderer<?> specialRenderer;

    // Vanilla 26.2 items/player_head.json. Older server packs omit this transform.
    @Unique
    private static final Matrix4fc dimasik$headTransform = new Matrix4f()
            .translation(0.5f, 0.0f, 0.5f)
            .rotate(new Quaternionf(1.0f, 0.0f, 0.0f, 0.0f));

    @WrapOperation(method = "update", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/item/ModelRenderProperties;applyToLayer(Lnet/minecraft/client/renderer/item/ItemStackRenderState$LayerRenderState;Lnet/minecraft/world/item/ItemDisplayContext;)V"))
    private void dimasik$fixGuiHead(ModelRenderProperties properties,
                                    ItemStackRenderState.LayerRenderState layer,
                                    ItemDisplayContext context,
                                    Operation<Void> original,
                                    ItemStackRenderState state, ItemStack stack,
                                    ItemModelResolver resolver, ItemDisplayContext displayContext,
                                    ClientLevel level, ItemOwner owner, int seed) {
        original.call(properties, layer, context);
        SkullFix fix = SkullFix.getInstance();
        if (context != ItemDisplayContext.GUI || fix == null || !fix.shouldFixGui(stack)
                || !(specialRenderer instanceof PlayerHeadSpecialRenderer)) {
            return;
        }

        // template_skull GUI translation is stored in model units (JSON pixels / 16).
        // Positive GUI Y moves down, whereas positive model Y moves up.
        ItemTransform guiTransform = new ItemTransform(new Vector3f(30.0f, 45.0f, 0.0f),
                new Vector3f(0.0f, (3.0f - fix.getHotbarYOffset()) / 16.0f, 0.0f),
                new Vector3f(fix.getHotbarScale()));
        layer.setLocalTransform(dimasik$headTransform);
        layer.setItemTransform(guiTransform);
        // GUI item images are cached by identity; toggles/sliders must produce a new key.
        state.appendModelIdentityElement(guiTransform);
    }
}
