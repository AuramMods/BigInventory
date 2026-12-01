package dev.auram.biginventory.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;

/** The inventory pane shared by the standard and Curios player screens. */
public final class PlayerBackpackPanel {
    public static final int WIDTH = 188;
    private static final int LEFT = (WIDTH - StorageGrid.WIDTH) / 2;
    private static final int STORAGE_TOP = 86 + StorageGrid.SEARCH_HEIGHT + 4;
    private static final int FOOTER = 25;
    private static final int PREVIEW_LEFT = 25;
    private static final int PREVIEW_TOP = 7;
    private static final int PREVIEW_WIDTH = 50;
    private static final int PREVIEW_HEIGHT = 72;

    private final AbstractContainerMenu menu;
    private final Player player;
    private ClientViewport.View view;
    private PlayerSlots slots;
    private RealStorageGrid grid;
    private int rows;

    public PlayerBackpackPanel(AbstractContainerMenu menu, Player player) {
        this.menu = menu;
        this.player = player;
    }

    public int fit(int availableHeight) {
        rows = Mth.clamp((availableHeight - STORAGE_TOP - FOOTER) / StorageGrid.CELL, 1, StorageGrid.MAX_ROWS + 1);
        return STORAGE_TOP + rows * StorageGrid.CELL + FOOTER;
    }

    public BackpackGrid open(Font font) {
        if (view == null) view = ClientViewport.open(menu, player.getInventory());
        if (view == null) return null;
        if (slots == null) slots = new PlayerSlots(menu, player.getInventory());
        slots.hideBackpack();
        String query = grid == null ? "" : grid.search().getValue();
        grid = new RealStorageGrid(view, font, query);
        return grid;
    }

    public void layoutHotbar(int height) {
        if (slots != null) slots.alignHotbar(LEFT + 1, height - 22);
    }

    public void layout(int left, int top, int height, boolean visible) {
        layoutHotbar(height);
        if (grid != null) grid.bounds(left + LEFT, top + STORAGE_TOP, left, top, rows, visible);
    }

    public void render(GuiGraphics graphics, int left, int top, int height, int mouseX, int mouseY, boolean visible) {
        InventorySkin.panel(graphics, left, top, WIDTH, height);
        InventorySkin.well(graphics, left + PREVIEW_LEFT, top + PREVIEW_TOP,
                PREVIEW_WIDTH, PREVIEW_HEIGHT, InventorySkin.Tone.PREVIEW);
        Slot result = menu.getSlot(InventoryMenu.RESULT_SLOT);
        Slot lastInputInRow = menu.getSlot(InventoryMenu.CRAFT_SLOT_START + 1);
        // JEI's inventory hotspot lines up with the tip of the arrow.
        InventorySkin.craftingArrow(graphics, left + lastInputInRow.x + 21,
                left + result.x - 12, top + result.y + 8);
        InventorySkin.well(graphics, left + result.x - 4, top + result.y - 4, 24, 24, InventorySkin.Tone.SLOT);
        for (int index = 1; index < menu.slots.size(); index++) {
            Slot slot = menu.getSlot(index);
            if (slot.x >= 0 && slot.isActive()) InventorySkin.slot(graphics, left, top, slot);
        }
        int previewX = left + PREVIEW_LEFT + PREVIEW_WIDTH / 2;
        int previewY = top + PREVIEW_TOP + PREVIEW_HEIGHT - 3;
        InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, previewX, previewY, 30,
                previewX - mouseX, previewY - 50 - mouseY, player);
        if (visible && grid != null) grid.render(graphics, mouseX, mouseY);
    }

    public void close() {
        ClientViewport.close(view);
        view = null;
        if (slots != null) slots.restore();
        slots = null;
    }
}
