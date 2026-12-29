package dev.fieldlens.weapon.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.client.animation.statemachine.LuaAnimationStateMachine;
import com.tacz.guns.client.animation.statemachine.GunAnimationStateContext;
import com.tacz.guns.client.resource.GunDisplayInstance;
import dev.fieldlens.weapon.GunPresentation;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
    targets = {"com.tacz.guns.client.renderer.item.GunItemRendererWrapper"},
    remap = false
)
public abstract class TaczAnimationRecoveryMixin {
    @ModifyVariable(
        method = {"renderFirstPerson"},
        at = @At("HEAD"),
        argsOnly = true
    )
    private float bodycam$pausedPartial(float value) {
        return GunPresentation.partial(value);
    }

    @Shadow
    public abstract void tryInit(ItemStack var1, Player var2, float var3);

    @Inject(
        method = {"renderFirstPerson"},
        at = {@At("HEAD")}
    )
    private void bodycam$recover(
        LocalPlayer player, ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, float partial, CallbackInfo ci
    ) {
        if (context.firstPerson()) {
            GunDisplayInstance display = (GunDisplayInstance)TimelessAPI.getGunDisplay(stack).orElse(null);
            LuaAnimationStateMachine<GunAnimationStateContext> machine = display == null ? null : display.getAnimationStateMachine();
            if (machine != null && !machine.isInitialized() && machine.getContext() == null) {
                this.tryInit(stack, player, partial);
            }
        }
    }
}
