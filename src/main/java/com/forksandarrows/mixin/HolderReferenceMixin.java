package com.forksandarrows.mixin;

import com.forksandarrows.item.TridentRangeModifier;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Holder.Reference.class)
public abstract class HolderReferenceMixin<T> {
    @Shadow
    private T value;

    @ModifyVariable(method = "bindComponents", at = @At("HEAD"), argsOnly = true)
    private DataComponentMap forksAndArrows$modifyTridentComponents(DataComponentMap components) {
        if (this.value == Items.TRIDENT) {
            return TridentRangeModifier.modifyComponents(components);
        }
        return components;
    }
}
