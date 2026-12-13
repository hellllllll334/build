package com.sky.entitycontrol.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.sky.entitycontrol.modules.EntityControlPlus;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.JumpingMount;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {
    @ModifyReturnValue(method = "getMountJumpStrength", at = @At("RETURN"))
    private float ecplus$modifyMountJumpStrength(float original) {
        EntityControlPlus m = EntityControlPlus.instance();
        if (m != null && m.maxJump()) return 1f;
        return original;
    }

    @Inject(method = "getJumpingMount", at = @At("RETURN"), cancellable = true)
    private void ecplus$changeJumpingMount(CallbackInfoReturnable<JumpingMount> info) {
        EntityControlPlus m = EntityControlPlus.instance();
        if (m != null && m.cancelJump()) info.setReturnValue(null);
    }
}
