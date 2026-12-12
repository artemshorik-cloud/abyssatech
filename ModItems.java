package com.abyssaltech.registry;

import com.abyssaltech.AbyssalTech;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/** One line per item: add new items here, nowhere else needs to change (plus model, texture, lang). */
public final class ModItems {

    public static final Item LEVIATHAN_SCALE = register("leviathan_scale", new Item(new Item.Properties().rarity(Rarity.RARE)));
    public static final Item DEEP_PEARL = register("deep_pearl", new Item(new Item.Properties().rarity(Rarity.RARE)));
    public static final Item ABYSS_HEART = register("abyss_heart", new Item(new Item.Properties().rarity(Rarity.EPIC).stacksTo(16)));

    public static final CreativeModeTab MAIN_TAB = Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB,
            AbyssalTech.id("main"),
            FabricItemGroup.builder()
                    .title(Component.translatable("itemGroup.abyssaltech.main"))
                    .icon(() -> new ItemStack(LEVIATHAN_SCALE))
                    .displayItems((parameters, output) -> {
                        output.accept(LEVIATHAN_SCALE);
                        output.accept(DEEP_PEARL);
                        output.accept(ABYSS_HEART);
                    })
                    .build());

    private ModItems() {
    }

    private static Item register(String name, Item item) {
        return Registry.register(BuiltInRegistries.ITEM, AbyssalTech.id(name), item);
    }

    /** Called from the mod initializer so the static fields above are created. */
    public static void register() {
    }
}
