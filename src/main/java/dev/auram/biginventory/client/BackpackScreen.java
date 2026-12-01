package dev.auram.biginventory.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.glfw.GLFW;

final class BackpackScreen extends InventoryScreen {
    private final PlayerBackpackPanel panel;
    private BackpackGrid grid;
    // JEI recognizes focused EditBox fields on a screen when routing keyboard input.
    private StorageSearchBox search;
    private ImageButton recipeButton;

    BackpackScreen(Player player) {
        super(player);
        panel = new PlayerBackpackPanel(menu, player);
    }

    @Override
    protected void init() {
        imageWidth = PlayerBackpackPanel.WIDTH;
        imageHeight = panel.fit(height - 12);
        recipeButton = null;
        super.init();
        if (minecraft.gameMode.hasInfiniteItems()) return;

        for (var child : children()) {
            if (child instanceof ImageButton button) {
                recipeButton = button;
                break;
            }
        }
        grid = panel.open(font);
        if (grid == null) return;
        titleLabelX = menu.getSlot(InventoryMenu.CRAFT_SLOT_START).x - 1;
        search = grid.search();
        for (var widget : grid.widgets()) addRenderableWidget(widget);
        layoutControls();
    }

    private boolean showGrid() {
        return grid != null && !(getRecipeBookComponent().isVisible() && width < 379);
    }

    private void layoutControls() {
        if (grid == null) return;
        panel.layout(leftPos, topPos, imageHeight, showGrid());
        if (recipeButton != null) {
            Slot offhand = menu.getSlot(InventoryMenu.SHIELD_SLOT);
            recipeButton.setPosition(leftPos + offhand.x + 19, topPos + offhand.y - 1);
        }
        if (!search.visible && grid.ownsFocus(getFocused())) setFocused(null);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float time) {
        layoutControls();
        super.render(graphics, mouseX, mouseY, time);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float time, int mouseX, int mouseY) {
        panel.render(graphics, leftPos, topPos, imageHeight, mouseX, mouseY, showGrid());
    }

    @Override
    public void containerTick() {
        super.containerTick();
        if (search != null) search.tick();
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        panel.layoutHotbar(imageHeight);
        if (showGrid() && grid.click(x, y, button)) {
            setFocused(null);
            return true;
        }
        boolean handled = super.mouseClicked(x, y, button);
        layoutControls();
        return handled;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        return showGrid() && grid.scroll(x, y, delta) || super.mouseScrolled(x, y, delta);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        panel.layoutHotbar(imageHeight);
        return showGrid() && grid.drag(y) || super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        panel.layoutHotbar(imageHeight);
        return showGrid() && grid.release() || super.mouseReleased(x, y, button);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (showGrid() && getFocused() == search && key != GLFW.GLFW_KEY_ESCAPE && key != GLFW.GLFW_KEY_TAB) {
            search.keyPressed(key, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public void removed() {
        panel.close();
        super.removed();
    }
}
