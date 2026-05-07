package io.github.fripe070.bte_tweaks.mixin;

import com.google.common.collect.Lists;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.fripe070.bte_tweaks.Config;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedRandom;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;
import java.util.stream.Stream;

@Mixin(EnchantmentMenu.class)
public abstract class TableEnchantSelectionMixin extends AbstractContainerMenu {
    protected TableEnchantSelectionMixin(@Nullable MenuType<?> menuType, int containerId) {
        super(menuType, containerId);
    }

    @WrapOperation(
        method = "getEnchantmentList",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;selectEnchantment(Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/item/ItemStack;ILjava/util/stream/Stream;)Ljava/util/List;"
        )
    )
    public List<EnchantmentInstance> injectEnchantmentList(
        RandomSource random, ItemStack stack, int level, Stream<Holder<Enchantment>> possibleEnchantments,
        Operation<List<EnchantmentInstance>> original,
        @Local(argsOnly = true, ordinal = 0) int slot
    ) {
        List<EnchantmentInstance> list = Lists.newArrayList();
        int enchantability = stack.getEnchantmentValue();
        if (enchantability <= 0) return list;

        // triangular distribution random value between 0 and half the enchantability
        level += 1 + random.nextInt(enchantability / 4 + 1) + random.nextInt(enchantability / 4 + 1);
        // multiply by a value between 0.85 and 1.15
        float f = (random.nextFloat() + random.nextFloat() - 1.0F) * 0.15F;
        level = Mth.clamp(Math.round((float) level + (float) level * f), 1, Integer.MAX_VALUE);

        List<EnchantmentInstance> available = EnchantmentHelper.getAvailableEnchantmentResults(level, stack, possibleEnchantments);
        if (available.isEmpty()) return list;

        // Pick an amount of enchantments that equal the slot we clicked. First one will give 1 enchant, second 2, etc
        for (int i = 0; i <= slot; i++) {
            WeightedRandom.getRandomItem(random, available).ifPresent(list::add);
            if (available.isEmpty()) break;
            if (stack.is(Items.BOOK)) {
                // Have a random chance to return early for books
                if (random.nextFloat() < Config.bookEnchantCancelChance) break;
            } else {
                // Books can have conflicting enchantments. The anvil ensures things are fine before applying.
                EnchantmentHelper.filterCompatibleEnchantments(available, Util.lastOf(list));
            }
        }

        if (Config.onlyFirstLevelEnchants) {
            // Only return level 1 enchantments
            return list.stream()
                .map(instance -> new EnchantmentInstance(instance.enchantment, 1))
                .collect(java.util.stream.Collectors.toList());
        } else {
            return list;
        }
    }

    @ModifyExpressionValue(
        method = "getEnchantmentList",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z")
    )
    private boolean preventBookRemoval(boolean originalIsBook) {
        return false;
    }
}