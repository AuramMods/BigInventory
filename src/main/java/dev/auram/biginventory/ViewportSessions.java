package dev.auram.biginventory;

import dev.auram.biginventory.ViewportNetwork.Access;
import dev.auram.biginventory.ViewportNetwork.AutoSort;
import dev.auram.biginventory.ViewportNetwork.BulkMove;
import dev.auram.biginventory.ViewportNetwork.CreativeTrash;
import dev.auram.biginventory.ViewportNetwork.Index;
import dev.auram.biginventory.ViewportNetwork.Page;
import dev.auram.biginventory.ViewportNetwork.PageRequest;
import dev.auram.biginventory.ViewportNetwork.PageSeen;
import dev.auram.biginventory.ViewportNetwork.QuickMove;
import dev.auram.biginventory.ViewportNetwork.Rewind;
import dev.auram.biginventory.ViewportNetwork.Update;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Each connection can bind one active menu to its own backpack. */
public final class ViewportSessions {
    private static final Map<ServerPlayer, Session> SESSIONS = new HashMap<>();
    private static final int[] UNMAPPED = {};

    static void access(ServerPlayer player, Access request) {
        if (player == null) return;
        Session previous = SESSIONS.get(player);
        if (!request.open()) {
            if (previous != null && previous.token == request.token()) close(player, previous);
            return;
        }

        AbstractContainerMenu menu = player.containerMenu;
        ItemStack cursor = request.creativeCursor();
        boolean creative = cursor != null;
        if (menu.containerId != request.menu() || !valid(player, menu)
                || (creative && (!player.isCreative() || menu != player.inventoryMenu))) {
            StorageNetwork.send(player, Page.closed(request.token(), 0));
            return;
        }
        BackpackViewport slots = BackpackViewport.find(menu, player.getInventory());
        if (slots == null) {
            StorageNetwork.send(player, Page.closed(request.token(), 0));
            return;
        }
        if (previous != null) close(player, previous);
        Backpack storage = Backpack.of(player.getInventory());
        if (request.autoSort()) storage.sort();
        else if (menu instanceof InventoryMenu) storage.removeLeadingVacancies();
        if (creative && menu.getCarried().isEmpty() && !cursor.isEmpty()
                && cursor.getCount() <= Backpack.stackLimit(cursor) && cursor.isItemEnabled(player.level().enabledFeatures())) {
            menu.setCarried(cursor);
        }
        Session session = new Session(menu, slots, request.token(), creative, request.autoSort());
        SESSIONS.put(player, session);
        session.sendIndex(player, true);
    }

    static void autoSort(ServerPlayer player, AutoSort request) {
        if (player == null) return;
        Session session = SESSIONS.get(player);
        if (session != null && session.token == request.token() && session.menu.containerId == request.menu()
                && valid(player, session.menu)) session.autoSort = request.enabled();
    }

    static void trash(ServerPlayer player, CreativeTrash request) {
        if (player == null || !player.isCreative()) return;
        Session session = SESSIONS.get(player);
        if (session == null || !session.creative || session.token != request.token() || !valid(player, session.menu)) return;
        if (request.clear()) {
            player.getInventory().clearContent();
            for (Slot slot : session.menu.slots) {
                if (slot.container != player.getInventory()) slot.setByPlayer(ItemStack.EMPTY);
            }
        } else {
            session.menu.setCarried(ItemStack.EMPTY);
        }
        session.menu.broadcastChanges();
        session.sendIndex(player, false);
    }

    static void bulkMove(ServerPlayer player, BulkMove request) {
        if (player == null) return;
        Session session = SESSIONS.get(player);
        if (session == null || session.token != request.token() || request.sequence() != session.sequence
                || request.sequence() != session.presented
                || !valid(player, session.menu) || !session.menu.getCarried().isEmpty()
                || request.cell() < 0 || request.cell() >= session.mapping.length
                || session.mapping[request.cell()] == SlotBinding.INACTIVE) return;
        Slot slot = session.slots.cells().get(request.cell());
        if (!slot.mayPickup(player) || !StorageTransfers.bulkFromSlot(player.getInventory(), session.menu, slot)) return;
        session.menu.broadcastChanges();
        session.sendIndex(player, false);
        StorageTransfers.playBulkTransferSound(player);
    }

    static void quickMove(ServerPlayer player, QuickMove request) {
        if (player == null) return;
        Session session = SESSIONS.get(player);
        var click = request.click();
        if (session == null || session.token != request.token() || session.menu.containerId != click.getContainerId()
                || click.getClickType() != ClickType.QUICK_MOVE || !valid(player, session.menu)) return;

        int index = click.getSlotNum();
        if (session.sequence == request.sequence() && session.presented == request.sequence()
                && index >= 0 && index < session.menu.slots.size()) {
            Slot slot = session.menu.getSlot(index);
            int address = ((SlotBinding) slot).bigInventory$binding();
            ItemStack actual = slot.getItem();
            ItemStack expected = request.source();
            if (address >= 0 && address == request.address() && slot.container == player.getInventory()
                    && !actual.isEmpty() && actual.getItem() == expected.getItem()
                    && actual.getCount() == expected.getCount() && actual.areShareTagsEqual(expected)) {
                player.connection.handleContainerClick(click);
                return;
            }
        }
        // Reconcile the client's predicted source and destination before they can be clicked again.
        session.menu.broadcastFullState();
    }

    static void page(ServerPlayer player, PageRequest request) {
        if (player == null) return;
        Session session = SESSIONS.get(player);
        if (session == null || session.token != request.token() || request.menu() != session.menu.containerId
                || !valid(player, session.menu)) {
            StorageNetwork.send(player, Page.closed(request.token(), request.sequence()));
            return;
        }
        if (request.sequence() <= session.sequence) return;
        session.sequence = request.sequence();
        Backpack storage = Backpack.of(player.getInventory());
        if (request.sort() && session.mapping.length != 0 && session.menu.getCarried().isEmpty()) storage.sort();
        if (session.slots.validates(request.slots(), storage)) {
            ((MenuStorageAccess) session.menu).bigInventory$resetQuickCraft();
            session.slots.bind(request.slots());
            session.mapping = request.slots();
        }
        session.sendIndex(player, false);
        session.sendPage(player);
    }

    static void tick(ServerPlayer player) {
        Session session = SESSIONS.get(player);
        if (session == null) return;
        if (valid(player, session.menu)) session.sendIndex(player, false);
        else close(player, session);
    }

    static void pageSeen(ServerPlayer player, PageSeen message) {
        Session session = SESSIONS.get(player);
        if (session != null && session.token == message.token() && session.sequence == message.sequence()
                && valid(player, session.menu)) session.presented = message.sequence();
    }

    public static boolean blocksClick(ServerPlayer player, int menuId, int slot, ClickType type) {
        Session session = SESSIONS.get(player);
        if (session == null || session.sequence == session.presented || player.containerMenu != session.menu
                || session.menu.containerId != menuId) return false;
        return type == ClickType.QUICK_CRAFT || type == ClickType.PICKUP_ALL
                || slot >= 0 && slot < session.menu.slots.size() && BackpackViewport.isBound(session.menu.getSlot(slot));
    }

    static boolean hasView(ServerPlayer player) {
        Session session = SESSIONS.get(player);
        return session != null && valid(player, session.menu);
    }

    static int[] visibleSlots(ServerPlayer player) {
        Session session = SESSIONS.get(player);
        if (session == null || !valid(player, session.menu)) return null;
        int[] visible = new int[session.mapping.length];
        int count = 0;
        for (int i = 0; i < session.mapping.length; i++) {
            Slot slot = session.slots.cells().get(i);
            if (session.mapping[i] != SlotBinding.INACTIVE && slot.isActive() && slot.mayPickup(player)) {
                visible[count++] = session.mapping[i];
            }
        }
        return Arrays.copyOf(visible, count);
    }

    static void afterChestSort(ServerPlayer player) {
        Session session = SESSIONS.get(player);
        if (session == null || !valid(player, session.menu)) return;
        session.sendIndex(player, false);
        StorageNetwork.send(player, new Rewind(session.token, true));
    }

    static void remove(ServerPlayer player) {
        Session session = SESSIONS.remove(player);
        if (session != null) {
            session.slots.reset();
            if (session.autoSort && player.isAlive()) Backpack.of(player.getInventory()).sort();
        }
    }

    private static boolean valid(ServerPlayer player, AbstractContainerMenu menu) {
        return player.containerMenu == menu && player.isAlive() && !player.isSpectator() && menu.stillValid(player);
    }

    private static void close(ServerPlayer player, Session session) {
        SESSIONS.remove(player);
        if (session.creative && player.containerMenu == session.menu && player.isAlive()) session.menu.removed(player);
        if (session.autoSort && player.isAlive()) Backpack.of(player.getInventory()).sort();
        session.sendIndex(player, false);
        session.slots.reset();
        ((MenuStorageAccess) session.menu).bigInventory$resetQuickCraft();
        StorageNetwork.send(player, Page.closed(session.token, session.sequence));
        if (player.containerMenu == session.menu) session.menu.broadcastChanges();
    }

    private static final class Session {
        final AbstractContainerMenu menu;
        final BackpackViewport slots;
        final int token;
        final boolean creative;
        boolean autoSort;
        final Map<Integer, ItemStack> sent = new HashMap<>();
        int size;
        int sequence;
        int presented;
        int[] mapping = UNMAPPED;

        Session(AbstractContainerMenu menu, BackpackViewport slots, int token, boolean creative, boolean autoSort) {
            this.menu = menu;
            this.slots = slots;
            this.token = token;
            this.creative = creative;
            this.autoSort = autoSort;
        }

        void sendPage(ServerPlayer player) {
            Inventory inventory = player.getInventory();
            List<ItemStack> stacks = new ArrayList<>(mapping.length);
            for (int i = 0; i < mapping.length; i++) {
                int address = mapping[i];
                ItemStack stack = address == SlotBinding.INACTIVE ? ItemStack.EMPTY : inventory.getItem(address).copy();
                stacks.add(stack);
                // The dedicated snapshot establishes the new baseline for normal vanilla click reconciliation.
                menu.setRemoteSlot(BackpackViewport.menuIndex(menu, slots.cells().get(i)), stack);
            }
            ItemStack carried = menu.getCarried().copy();
            menu.setRemoteCarried(carried);
            StorageNetwork.send(player, new Page(token, sequence, false, mapping, stacks, carried));
            menu.broadcastChanges();
        }

        void sendIndex(ServerPlayer player, boolean initial) {
            Inventory inventory = player.getInventory();
            int currentSize = Backpack.of(inventory).size();
            List<Update> updates = new ArrayList<>();
            for (int position = 0; position < Math.max(size, currentSize); position++) {
                int slot = Backpack.slotAt(position);
                ItemStack stack = inventory.getItem(slot);
                ItemStack previous = sent.getOrDefault(slot, ItemStack.EMPTY);
                if (ItemStack.matches(stack, previous)) continue;
                ItemStack snapshot = stack.copy();
                if (snapshot.isEmpty()) sent.remove(slot);
                else sent.put(slot, snapshot);
                updates.add(new Update(slot, snapshot));
                if (updates.size() == ViewportNetwork.INDEX_BATCH_SIZE) {
                    StorageNetwork.send(player, new Index(token, false, List.copyOf(updates)));
                    updates.clear();
                }
            }
            size = currentSize;
            if (!updates.isEmpty() || initial) StorageNetwork.send(player, new Index(token, true, updates));
        }
    }

    private ViewportSessions() {}
}
