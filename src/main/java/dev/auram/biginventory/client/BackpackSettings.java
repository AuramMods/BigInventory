package dev.auram.biginventory.client;

import dev.auram.biginventory.BigInventory;
import dev.auram.biginventory.mixin.FontColor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.util.function.Consumer;

@Mod.EventBusSubscriber(modid = BigInventory.MOD_ID, value = Dist.CLIENT)
public final class BackpackSettings extends AbstractButton {
    static final int WIDTH = 16;
    static final int GAP = 1;
    private static final int PADDING = 4;
    private static final int ROW_HEIGHT = 15;
    private static final int LABEL_X = 17;
    private static final int MENU_HEIGHT = 2 * ROW_HEIGHT + 2 * PADDING;
    private static final int INK = 0xff303030;
    private static final int[] GEAR = {0x038, 0x17d, 0x0fe, 0x1c7, 0x183, 0x1c7, 0x0fe, 0x17d, 0x038};
    private static final Component AUTO_SORT = Component.translatable("biginventory.settings.auto_sort");
    private static final Component PRIORITIZE_HOTBAR = Component.translatable("biginventory.settings.prioritize_hotbar");

    private final Font font;
    private final Consumer<Boolean> changeAutoSort;
    private boolean open;
    private int selected;

    BackpackSettings(Font font, Consumer<Boolean> changeAutoSort) {
        super(0, 0, WIDTH, StorageSearchBox.HEIGHT, Component.translatable("biginventory.settings"));
        this.font = font;
        this.changeAutoSort = changeAutoSort;
        setTooltip(Tooltip.create(getMessage()));
    }

    void bounds(int x, int y, boolean visible) {
        setPosition(x, y);
        this.visible = visible;
        if (!visible) open = false;
    }

    @Override
    public void onPress() {
        if (open) toggle(selected);
        else {
            open = true;
            selected = 0;
        }
    }

    @Override
    public void onClick(double x, double y) {
        open = !open;
        selected = 0;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (open && (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN)) {
            selected = 1 - selected;
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        if (!focused) open = false;
    }

    private void toggle(int row) {
        open = false;
        if (row == 0) changeAutoSort.accept(InventoryPreferences.toggleAutoSort());
        else InventoryPreferences.togglePrioritizeHotbar();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
        if (open) {
            boolean checked = selected == 0 ? InventoryPreferences.autoSort() : InventoryPreferences.prioritizeHotbar();
            output.add(NarratedElementType.USAGE,
                    Component.translatable("biginventory.settings." + (checked ? "checked" : "unchecked"),
                            selected == 0 ? AUTO_SORT : PRIORITIZE_HOTBAR));
        }
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float time) {
        int x = getX();
        int y = getY();
        isHovered &= ContainerWindows.allowsBackpackInput(Minecraft.getInstance().screen, mouseX, mouseY);
        boolean highlighted = open || isHovered || isFocused();
        InventorySkin.fill(graphics, x, y, WIDTH, getHeight(),
                highlighted ? InventorySkin.Tone.SEARCH_FOCUSED : InventorySkin.Tone.SEARCH_IDLE);
        InventorySkin.fill(graphics, x, y + getHeight() - 1, WIDTH, 1,
                highlighted ? InventorySkin.Tone.SEARCH_FOCUSED_EDGE : InventorySkin.Tone.SEARCH_IDLE_EDGE);
        int ink = FontColor.bigInventory$adjustColor(INK);
        for (int row = 0; row < GEAR.length; row++) {
            for (int col = 0; col < 9; col++) {
                if ((GEAR[row] & (1 << col)) != 0) pixel(graphics, x + 4 + col, y + 1 + row, ink);
            }
        }
    }

    private void renderMenu(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = menuLeft();
        int y = menuTop();
        int width = menuWidth();
        InventorySkin.panel(graphics, x, y, width, MENU_HEIGHT);
        int hovered = overMenu(mouseX, mouseY) ? rowAt(mouseY) : selected;
        drawRow(graphics, x, y + PADDING, width, AUTO_SORT, InventoryPreferences.autoSort(), hovered == 0);
        drawRow(graphics, x, y + PADDING + ROW_HEIGHT, width, PRIORITIZE_HOTBAR,
                InventoryPreferences.prioritizeHotbar(), hovered == 1);
    }

    private void drawRow(GuiGraphics graphics, int x, int y, int width, Component label, boolean checked, boolean highlighted) {
        if (highlighted) InventorySkin.fill(graphics, x + PADDING, y, width - 2 * PADDING, ROW_HEIGHT,
                InventorySkin.Tone.SEARCH_FOCUSED);
        int boxX = x + PADDING + 1;
        int boxY = y + 3;
        InventorySkin.well(graphics, boxX, boxY, 9, 9, InventorySkin.Tone.SLOT);
        int ink = FontColor.bigInventory$adjustColor(INK);
        if (checked) {
            pixel(graphics, boxX + 2, boxY + 4, ink);
            pixel(graphics, boxX + 3, boxY + 5, ink);
            pixel(graphics, boxX + 4, boxY + 4, ink);
            pixel(graphics, boxX + 5, boxY + 3, ink);
            pixel(graphics, boxX + 6, boxY + 2, ink);
        }
        graphics.drawString(font, label, x + LABEL_X, y + 4, ink, false);
    }

    private static void pixel(GuiGraphics graphics, int x, int y, int color) {
        graphics.fill(x, y, x + 1, y + 1, color);
    }

    private int menuWidth() {
        return LABEL_X + Math.max(font.width(AUTO_SORT), font.width(PRIORITIZE_HOTBAR)) + 2 * PADDING;
    }

    private int menuLeft() { return Math.max(0, getX() + WIDTH - menuWidth()); }
    private int menuTop() { return getY() + getHeight() + 1; }

    private boolean overMenu(double x, double y) {
        return open && x >= menuLeft() && x < menuLeft() + menuWidth()
                && y >= menuTop() && y < menuTop() + MENU_HEIGHT;
    }

    private int rowAt(double y) {
        return Math.floorDiv((int) y - menuTop() - PADDING, ROW_HEIGHT);
    }

    private static BackpackSettings find(Screen screen) {
        if (screen != null) {
            for (var child : screen.children()) {
                if (child instanceof BackpackSettings settings && settings.visible) return settings;
            }
        }
        return null;
    }

    public static boolean covers(Screen screen, double x, double y) {
        return screen != null && screen.getFocused() instanceof BackpackSettings settings && settings.visible
                && settings.overMenu(x, y) && ContainerWindows.allowsBackpackInput(screen, x, y);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void mousePressed(ScreenEvent.MouseButtonPressed.Pre event) {
        Screen screen = event.getScreen();
        BackpackSettings settings = find(screen);
        if (settings == null) return;
        double x = event.getMouseX();
        double y = event.getMouseY();
        if (!ContainerWindows.allowsBackpackInput(screen, x, y)) {
            settings.open = false;
        } else if (settings.overMenu(x, y)) {
            int row = settings.rowAt(y);
            if (event.getButton() == GLFW.GLFW_MOUSE_BUTTON_LEFT && row >= 0 && row < 2) {
                settings.playDownSound(Minecraft.getInstance().getSoundManager());
                settings.toggle(row);
            }
            if (screen instanceof ViewportScreen viewport) viewport.bigInventory$resetPageGesture();
            event.setCanceled(true);
        } else if (settings.mouseClicked(x, y, event.getButton())) {
            if (screen.getFocused() != settings) screen.setFocused(settings);
            if (screen instanceof ViewportScreen viewport) viewport.bigInventory$resetPageGesture();
            event.setCanceled(true);
        } else {
            settings.open = false;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void mouseScrolled(ScreenEvent.MouseScrolled.Pre event) {
        if (covers(event.getScreen(), event.getMouseX(), event.getMouseY())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void keyPressed(ScreenEvent.KeyPressed.Pre event) {
        if (event.getKeyCode() != GLFW.GLFW_KEY_ESCAPE) return;
        BackpackSettings settings = find(event.getScreen());
        if (settings != null && settings.open) {
            settings.open = false;
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void drawMenu(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen) || screen instanceof ContainerWindows) return;
        drawMenu(screen, event.getGuiGraphics(), event.getMouseX(), event.getMouseY(), 0, 0, 400);
    }

    static void drawMenuBehindWindows(AbstractContainerScreen<?> screen, GuiGraphics graphics, int mouseX, int mouseY) {
        drawMenu(screen, graphics, mouseX, mouseY, -screen.getGuiLeft(), -screen.getGuiTop(), 0);
    }

    private static void drawMenu(Screen screen, GuiGraphics graphics, int mouseX, int mouseY, int xOffset, int yOffset, int z) {
        BackpackSettings settings = find(screen);
        if (settings == null || !settings.open) return;
        // Finish queued item draws before the dropdown's immediate texture blits.
        graphics.flush();
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(xOffset, yOffset, z);
            settings.renderMenu(graphics, mouseX, mouseY);
            graphics.flush();
        } finally {
            graphics.pose().popPose();
        }
    }
}
