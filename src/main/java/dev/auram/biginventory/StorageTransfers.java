package dev.auram.biginventory;

import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Map;

public final class StorageTransfers {
    private static final Logger LOGGER = LogUtils.getLogger();

    static int moveToContainer(Inventory inventory, AbstractContainerMenu menu, Backpack storage,
                               ItemStack pattern, int limit) {
        var player = inventory.player;
        for (int index = 0; index < menu.slots.size(); index++) {
            Slot slot = menu.getSlot(index);
            int inventorySlot = MenuPlayerSlots.index(slot, inventory);
            if (!Backpack.isStorageSlot(inventorySlot) || !slot.isActive() || !slot.mayPickup(player)) continue;

            ItemStack offered = storage.take(pattern, limit);
            if (offered.isEmpty()) return 0;
            int menuIndex = index;
            int offeredCount = offered.getCount();
            return ((MenuStorageAccess) menu).bigInventory$runStorageExport(inventory, () -> {
                // Keep the original Slot object and menu index for menus that classify their own slots.
                ItemStack original = inventory.getItem(inventorySlot);
                inventory.setItem(inventorySlot, offered);
                int unaccepted;
                try {
                    if (slot.mayPickup(player)) menu.quickMoveStack(player, menuIndex);
                } catch (RuntimeException failure) {
                    LOGGER.warn("Storage quick-move failed in {}", menu.getClass().getName(), failure);
                } finally {
                    // Some terminals return EMPTY even on success. The source holds the actual remainder.
                    ItemStack remainder = inventory.getItem(inventorySlot);
                    inventory.setItem(inventorySlot, original);
                    unaccepted = remainder.getCount();
                    storage.returnTransferRemainder(remainder);
                }
                return offeredCount - unaccepted;
            });
        }
        return 0;
    }

    public static int moveFromSlot(Inventory inventory, AbstractContainerMenu menu, Slot slot) {
        ItemStack stored = slot.getItem();
        if (stored.isEmpty()) return 0;
        int index = BackpackViewport.menuIndex(menu, slot);
        if (index < 0) return 0;
        int initial = stored.getCount();
        return ((MenuStorageAccess) menu).bigInventory$runStorageExport(inventory, () -> {
            int limit = Backpack.stackLimit(stored);
            if (stored.getCount() <= limit) {
                menu.quickMoveStack(inventory.player, index);
                return initial - slot.getItem().getCount();
            }
            // Let the menu handle its own destination, with just one regular stack in the source slot.
            slot.set(stored.split(limit));
            try {
                menu.quickMoveStack(inventory.player, index);
            } finally {
                ItemStack remainder = slot.getItem();
                if (remainder.isEmpty() || Backpack.matches(stored, remainder)) {
                    stored.grow(remainder.getCount());
                    slot.set(stored);
                } else {
                    Backpack.of(inventory).returnTransferRemainder(stored);
                }
            }
            return initial - stored.getCount();
        });
    }

    static boolean bulkFromSlot(Inventory inventory, AbstractContainerMenu menu, Slot slot) {
        ItemStack initial = slot.getItem().copy();
        if (initial.getCount() <= Backpack.stackLimit(initial)) return false;
        if (menu instanceof InventoryMenu) {
            return ((MenuStorageAccess) menu).bigInventory$moveToHotbar(slot, initial.getCount()) > 0;
        }

        while (slot.mayPickup(inventory.player)) {
            try {
                if (moveFromSlot(inventory, menu, slot) <= 0 || !Backpack.matches(initial, slot.getItem())) break;
            } catch (RuntimeException failure) {
                LOGGER.warn("Bulk storage quick-move failed in {}", menu.getClass().getName(), failure);
                break;
            }
        }
        ItemStack remainder = slot.getItem();
        return !Backpack.matches(initial, remainder) || remainder.getCount() < initial.getCount();
    }

    static boolean bulkFromEntry(Inventory inventory, AbstractContainerMenu menu, Backpack storage, ItemStack pattern) {
        int limit = Backpack.stackLimit(pattern);
        if (storage.countStored(pattern) <= limit) return false;
        if (menu instanceof InventoryMenu) {
            ItemStack offered = storage.takeMatching(pattern, storage.hotbarRoom(pattern));
            int count = offered.getCount();
            storage.putInHotbar(offered);
            boolean moved = offered.getCount() < count;
            storage.returnTransferRemainder(offered);
            return moved;
        }
        // A grouped entry can represent many physical stacks. Transfer at most one backpack slot's worth.
        int remaining = Backpack.MAX_STACK;
        while (remaining > 0) {
            int moved = moveToContainer(inventory, menu, storage, pattern, Math.min(remaining, limit));
            if (moved <= 0) break;
            remaining -= moved;
        }
        return remaining < Backpack.MAX_STACK;
    }

    static void playBulkTransferSound(ServerPlayer player) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.5F, 0.55F);
    }

    public static Map<Slot, ItemStack> previewToHotbar(Inventory inventory, AbstractContainerMenu menu, ItemStack proposal) {
        Map<Slot, ItemStack> preview = new HashMap<>();
        Slot[] hotbar = new Slot[Inventory.getSelectionSize()];
        for (Slot slot : menu.slots) {
            int index = MenuPlayerSlots.index(slot, inventory);
            if (Inventory.isHotbarSlot(index)) hotbar[index] = slot;
        }
        Slot selected = hotbar[inventory.selected];
        if (selected != null && Backpack.matches(selected.getItem(), proposal)) previewInsert(selected, proposal, preview);
        for (Slot slot : hotbar) {
            if (slot != null && slot != selected && Backpack.matches(slot.getItem(), proposal)) previewInsert(slot, proposal, preview);
        }
        for (Slot slot : hotbar) {
            if (proposal.isEmpty()) break;
            if (slot != null && !slot.hasItem()) previewInsert(slot, proposal, preview);
        }
        return Map.copyOf(preview);
    }

    private static void previewInsert(Slot slot, ItemStack proposal, Map<Slot, ItemStack> preview) {
        if (!slot.mayPlace(proposal)) return;
        ItemStack current = preview.getOrDefault(slot, slot.getItem());
        int moved;
        if (slot instanceof SlotItemHandler wrapped) {
            int offered = Math.min(proposal.getCount(), slot.getMaxStackSize() - current.getCount());
            if (offered <= 0) return;
            ItemStack remainder = wrapped.getItemHandler().insertItem(slot.getSlotIndex(), proposal.copyWithCount(offered), true);
            moved = offered - remainder.getCount();
        } else {
            moved = Math.min(proposal.getCount(), slot.getMaxStackSize(proposal) - current.getCount());
        }
        if (moved <= 0) return;
        preview.put(slot, (current.isEmpty() ? proposal : current).copyWithCount(current.getCount() + moved));
        proposal.shrink(moved);
    }

    private StorageTransfers() {}
}
