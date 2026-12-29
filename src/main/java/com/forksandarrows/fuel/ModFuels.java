package com.forksandarrows.fuel;

import net.fabricmc.fabric.api.registry.FuelValueEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;

public final class ModFuels {
    private static final int TICKS_5_SEC = 100;   // 0.5 items in regular furnace
    private static final int TICKS_10_SEC = 200;  // 1.0 item in regular furnace
    private static final int TICKS_15_SEC = 300;  // 1.5 items in regular furnace
    private static final int TICKS_60_SEC = 1200; // 6.0 items in regular furnace

    private ModFuels() {
    }

    public static void register() {
        FuelValueEvents.BUILD.register((builder, context) -> {
            // 15 sec / 1.5 items
            builder.add(Items.ARMOR_STAND, TICKS_15_SEC);
            builder.add(Items.BEEHIVE, TICKS_15_SEC);
            builder.add(Items.BEE_NEST, TICKS_15_SEC);
            builder.add(Items.HAY_BLOCK, TICKS_15_SEC);

            // 5 sec / 0.5 items
            builder.add(Items.PAINTING, TICKS_5_SEC);
            builder.add(Items.ITEM_FRAME, TICKS_5_SEC);
            builder.add(Items.GLOW_ITEM_FRAME, TICKS_5_SEC);
            builder.add(Items.BUSH, TICKS_5_SEC);
            builder.add(Items.PALE_HANGING_MOSS, TICKS_5_SEC);
            builder.add(Items.SHORT_GRASS, TICKS_5_SEC);
            builder.add(Items.TALL_GRASS, TICKS_5_SEC);
            builder.add(Items.FERN, TICKS_5_SEC);
            builder.add(Items.LARGE_FERN, TICKS_5_SEC);
            builder.add(Items.PAPER, TICKS_5_SEC);
            builder.add(Items.LEAD, TICKS_5_SEC);
            builder.add(Items.MAP, TICKS_5_SEC);

            // 10 sec / 1.0 item
            builder.add(Items.BOOK, TICKS_10_SEC);

            // 60 sec / 6.0 items
            builder.add(ItemTags.BEDS, TICKS_60_SEC);
            builder.add(Items.BLAZE_POWDER, TICKS_60_SEC);
            builder.add(Items.FIRE_CHARGE, TICKS_60_SEC);
        });
    }
}
