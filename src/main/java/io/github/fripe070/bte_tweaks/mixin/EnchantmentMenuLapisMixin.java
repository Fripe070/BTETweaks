package io.github.fripe070.bte_tweaks.mixin;

import com.mojang.datafixers.util.Pair;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.stream.Stream;

@Mixin(EnchantmentMenu.class)
public abstract class EnchantmentMenuLapisMixin extends AbstractContainerMenu {
    @Unique
    private static final TagKey<Item> ENCHANTING_FUELS = Tags.Items.ENCHANTING_FUELS;

    protected EnchantmentMenuLapisMixin(@Nullable MenuType<?> menuType, int containerId) {
        super(menuType, containerId);
    }

    @Shadow
    @Final
    private Container enchantSlots;

    @Shadow
    @Final
    static ResourceLocation EMPTY_SLOT_LAPIS_LAZULI;

    @Inject(
        method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V",
        at = @At(value = "TAIL")
    )
    public void init(int containerId, Inventory playerInventory, ContainerLevelAccess access, CallbackInfo ci) {
        Slot newSlot = new Slot(this.enchantSlots, 1, 35, 47) {
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ENCHANTING_FUELS);
            }
            public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
                return Pair.of(InventoryMenu.BLOCK_ATLAS, EMPTY_SLOT_LAPIS_LAZULI);
            }
        };
        newSlot.index = 1;
        this.slots.set(1, newSlot);
    }

    @Redirect(
        method = "quickMoveStack",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"
        )
    )
    private boolean quickMoveStack(ItemStack instance, Item originalItemParam) {
        if (originalItemParam != Items.LAPIS_LAZULI) {
            return instance.is(originalItemParam);
        }
        return instance.is(ENCHANTING_FUELS);
    }
}
