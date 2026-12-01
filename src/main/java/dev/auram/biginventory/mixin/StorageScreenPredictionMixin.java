package dev.auram.biginventory.mixin;

import dev.auram.biginventory.BackpackViewport;
import dev.auram.biginventory.client.BackpackSettings;
import dev.auram.biginventory.client.ClientStorage;
import dev.auram.biginventory.client.ViewportScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

@Mixin(AbstractContainerScreen.class)
abstract class StorageScreenPredictionMixin implements ViewportScreen {
    @Shadow @Final protected AbstractContainerMenu menu;
    @Shadow @Final protected Set<Slot> quickCraftSlots;
    @Shadow protected Slot hoveredSlot;
    @Shadow protected boolean isQuickCrafting;
    @Shadow private Slot lastClickSlot;
    @Shadow private long lastClickTime;
    @Shadow private boolean doubleclick;
    @Shadow private boolean skipNextRelease;
    @Shadow private Slot clickedSlot;
    @Shadow private ItemStack draggingItem;
    @Shadow private ItemStack snapbackItem;

    @Override
    public void bigInventory$resetPageGesture() {
        hoveredSlot = null;
        lastClickSlot = null;
        lastClickTime = 0;
        doubleclick = false;
        quickCraftSlots.clear();
        isQuickCrafting = false;
        clickedSlot = null;
        draggingItem = ItemStack.EMPTY;
        snapbackItem = ItemStack.EMPTY;
        skipNextRelease = true;
    }

    @Inject(method = "isHovering(Lnet/minecraft/world/inventory/Slot;DD)Z", at = @At("HEAD"), cancellable = true)
    private void bigInventory$hideSlotBehindSettings(Slot slot, double x, double y, CallbackInfoReturnable<Boolean> cir) {
        if (BackpackSettings.covers((AbstractContainerScreen<?>) (Object) this, x, y)) cir.setReturnValue(false);
    }

    @Redirect(method = "slotClicked", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;handleInventoryMouseClick(IIILnet/minecraft/world/inventory/ClickType;Lnet/minecraft/world/entity/player/Player;)V"))
    private void bigInventory$sendSelectedSlot(MultiPlayerGameMode gameMode, int menuId, int id, int button,
                                               ClickType type, Player player, Slot selected, int ignoredId,
                                               int ignoredButton, ClickType ignoredType) {
        if (selected != null && BackpackViewport.isBound(selected)) {
            id = BackpackViewport.menuIndex(menu, selected);
            if (id < 0) return;
        }
        gameMode.handleInventoryMouseClick(menuId, id, button, type, player);
    }

    @Redirect(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/AbstractContainerMenu;getCarried()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack bigInventory$renderCarried(AbstractContainerMenu menu) {
        return ClientStorage.renderedCarried(menu, true);
    }

    @Redirect(method = "renderTooltip", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/AbstractContainerMenu;getCarried()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack bigInventory$tooltipCarried(AbstractContainerMenu menu) {
        return ClientStorage.renderedCarried(menu, false);
    }

    @Redirect(method = "renderSlot", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/inventory/Slot;getItem()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack bigInventory$renderSlot(Slot slot) {
        return ClientStorage.renderedSlot(menu, slot, true);
    }

    @Redirect(method = "renderTooltip", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/inventory/Slot;getItem()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack bigInventory$tooltipSlot(Slot slot) {
        return ClientStorage.renderedSlot(menu, slot, false);
    }

    @Redirect(method = "renderTooltip", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/Slot;hasItem()Z"))
    private boolean bigInventory$slotHasDisplayedItem(Slot slot) {
        return !ClientStorage.renderedSlot(menu, slot, false).isEmpty();
    }

    @Redirect(method = {"renderSlot", "recalculateQuickCraftRemaining"}, at = @At(value = "INVOKE",
            target = "Ljava/lang/Math;min(II)I", ordinal = 0))
    private int bigInventory$distributeLimit(int itemLimit, int slotLimit) {
        return slotLimit;
    }
}
