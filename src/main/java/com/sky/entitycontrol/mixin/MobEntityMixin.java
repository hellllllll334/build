package com.sky.entitycontrol.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.sky.entitycontrol.modules.EntityControlPlus;
import net.minecraft.entity.mob.MobEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MobEntity.class)
public abstract class MobEntityMixin {
    @ModifyReturnValue(method = "hasSaddleEquipped", at = @At("RETURN"))
    private boolean ecplus$hasSaddleEquipped(boolean original) {
        EntityControlPlus m = EntityControlPlus.instance();
        return (m != null && m.spoofSaddle()) || original;
    }
}
