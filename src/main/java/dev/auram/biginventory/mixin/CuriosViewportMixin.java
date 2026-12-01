package dev.auram.biginventory.mixin;

import dev.auram.biginventory.BackpackViewport;
import dev.auram.biginventory.MenuStorageAccess;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.common.inventory.CurioSlot;
import top.theillusivec4.curios.common.inventory.container.CuriosContainerV2;

@Pseudo
@Mixin(value = CuriosContainerV2.class, remap = false)
abstract class CuriosViewportMixin extends InventoryMenu {
    @Unique private static final int BIG_INVENTORY_CURIO_START = SHIELD_SLOT + 1
            + BackpackViewport.MAX_CELLS - BackpackViewport.NATIVE_CELLS;
    @Unique private boolean bigInventory$playerSlotsBuilt;

    CuriosViewportMixin(Inventory inventory, boolean active, Player player) {
        super(inventory, active, player);
    }

    @Redirect(method = "setPage", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/NonNullList;clear()V", remap = true))
    private void bigInventory$clearCurioSlots(NonNullList<?> list) {
        // Curios clears the slots and both synchronization lists on every page or cosmetics change.
        // The fixed player prefix must keep its bindings, coordinates and remote baselines.
        if (bigInventory$playerSlotsBuilt) list.subList(BIG_INVENTORY_CURIO_START, list.size()).clear();
        else list.clear();
    }

    @Redirect(method = "setPage", at = @At(value = "INVOKE",
            target = "Ltop/theillusivec4/curios/common/inventory/container/CuriosContainerV2;addSlot(Lnet/minecraft/world/inventory/Slot;)Lnet/minecraft/world/inventory/Slot;",
            remap = true))
    private Slot bigInventory$keepPlayerSlot(CuriosContainerV2 menu, Slot slot) {
        if (slot instanceof CurioSlot) {
            bigInventory$reserveBackpack();
            return addSlot(slot);
        }
        return bigInventory$playerSlotsBuilt ? slot : addSlot(slot);
    }

    @Inject(method = "setPage", at = @At("RETURN"))
    private void bigInventory$finishPage(int page, CallbackInfo ci) {
        bigInventory$reserveBackpack();
        resetQuickCraft();
    }

    @Unique
    private void bigInventory$reserveBackpack() {
        if (bigInventory$playerSlotsBuilt) return;
        var offhand = getSlot(SHIELD_SLOT);
        ((MenuStorageAccess) this).bigInventory$reserveViewportSlots((Inventory) offhand.container, BackpackViewport.MAX_CELLS);
        bigInventory$playerSlotsBuilt = true;
    }

    @ModifyConstant(method = "quickMoveStack", constant = @Constant(intValue = SHIELD_SLOT + 1, ordinal = 1), remap = true)
    private int bigInventory$startCurioTransfer(int nativeStart) {
        // Only the destination range starts after the reserved cells. The offhand stays at 45.
        return BIG_INVENTORY_CURIO_START;
    }
}
