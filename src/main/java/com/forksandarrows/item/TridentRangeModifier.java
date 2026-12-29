package com.forksandarrows.item;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.AttackRange;

public final class TridentRangeModifier {
    public static final float TRIDENT_MIN_REACH = 0.0f;
    public static final float TRIDENT_MAX_REACH = 3.45f;

    private TridentRangeModifier() {
    }

    public static void init() {
        Holder.Reference<Item> holder = Items.TRIDENT.builtInRegistryHolder();
        if (holder.areComponentsBound()) {
            holder.bindComponents(holder.components());
        }
    }

    public static DataComponentMap modifyComponents(DataComponentMap base) {
        DataComponentMap.Builder builder = DataComponentMap.builder();
        for (TypedDataComponent<?> entry : base) {
            if (entry.type() == DataComponents.ATTACK_RANGE) {
                continue;
            }
            copyInto(builder, entry);
        }
        builder.set(DataComponents.ATTACK_RANGE, new AttackRange(
                TRIDENT_MIN_REACH,
                TRIDENT_MAX_REACH,
                TRIDENT_MIN_REACH,
                TRIDENT_MAX_REACH,
                0.125f,
                1.0f
        ));
        return builder.build();
    }

    private static <T> void copyInto(DataComponentMap.Builder builder, TypedDataComponent<T> component) {
        builder.set(component.type(), component.value());
    }
}
