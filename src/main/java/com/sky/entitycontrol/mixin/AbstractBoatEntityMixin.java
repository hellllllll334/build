package com.sky.entitycontrol.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.sky.entitycontrol.modules.EntityControlPlus;
import net.minecraft.entity.vehicle.AbstractBoatEntity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractBoatEntity.class)
public abstract class AbstractBoatEntityMixin {
    @ModifyExpressionValue(method = "updatePaddles", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/vehicle/AbstractBoatEntity;pressingLeft:Z", opcode = Opcodes.GETFIELD))
    private boolean ecplus$modifyPressingLeft(boolean original) {
        if (EntityControlPlus.lockingYaw()) return false;
        return original;
    }

    @ModifyExpressionValue(method = "updatePaddles", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/vehicle/AbstractBoatEntity;pressingRight:Z", opcode = Opcodes.GETFIELD))
    private boolean ecplus$modifyPressingRight(boolean original) {
        if (EntityControlPlus.lockingYaw()) return false;
        return original;
    }
}
