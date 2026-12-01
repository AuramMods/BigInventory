package dev.auram.biginventory.mixin;

import dev.auram.biginventory.client.BackpackGrid;
import dev.auram.biginventory.client.PlayerBackpackPanel;
import dev.auram.biginventory.client.ViewportScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.theillusivec4.curios.client.gui.CuriosButton;
import top.theillusivec4.curios.client.gui.CuriosScreenV2;
import top.theillusivec4.curios.common.inventory.container.CuriosContainerV2;

@Pseudo
@Mixin(CuriosScreenV2.class)
abstract class CuriosBackpackScreenMixin extends EffectRenderingInventoryScreen<CuriosContainerV2> {
    @Unique private static final int BIG_INVENTORY_TOP_MARGIN = 24;
    @Shadow(remap = false) public boolean widthTooNarrow;
    @Shadow(remap = false) private ImageButton recipeBookButton;
    @Shadow(remap = false) private CuriosButton buttonCurios;
    @Shadow(remap = false) public abstract void updateRenderButtons();
    @Shadow public abstract RecipeBookComponent getRecipeBookComponent();
    @Unique private PlayerBackpackPanel bigInventory$panel;
    @Unique private BackpackGrid bigInventory$grid;
    @Unique private int bigInventory$curiosWidth;

    CuriosBackpackScreenMixin(CuriosContainerV2 menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Inject(method = "init", at = @At("HEAD"))
    private void bigInventory$fitBackpack(CallbackInfo ci) {
        if (bigInventory$panel == null) bigInventory$panel = new PlayerBackpackPanel(menu, menu.player);
        imageWidth = PlayerBackpackPanel.WIDTH;
        imageHeight = bigInventory$panel.fit(height - BIG_INVENTORY_TOP_MARGIN - 6);
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void bigInventory$initBackpack(CallbackInfo ci) {
        // Reserve the width of the first (widest) Curios page even when later pages are smaller.
        bigInventory$curiosWidth = Math.max(bigInventory$curiosWidth, menu.panelWidth);
        int centered = (width - imageWidth + bigInventory$curiosWidth) / 2;
        leftPos = Math.min(width - imageWidth - 2, Math.max(centered, bigInventory$curiosWidth + 2));
        topPos = Math.max(BIG_INVENTORY_TOP_MARGIN, topPos);
        updateRenderButtons();
        if (buttonCurios != null && !menu.player.isCreative()) {
            buttonCurios.visible = false;
            buttonCurios.active = false;
        }
        bigInventory$grid = bigInventory$panel.open(font);
        if (bigInventory$grid != null) {
            for (var widget : bigInventory$grid.widgets()) addRenderableWidget(widget);
            bigInventory$layout();
        }
    }

    @Inject(method = "updateRenderButtons", at = @At("HEAD"), remap = false)
    private void bigInventory$resetCuriosGesture(CallbackInfo ci) {
        if (bigInventory$grid != null) ((ViewportScreen) this).bigInventory$resetPageGesture();
    }

    @Unique
    private boolean bigInventory$showGrid() {
        return bigInventory$grid != null && !(getRecipeBookComponent().isVisible() && widthTooNarrow);
    }

    @Unique
    private void bigInventory$layout() {
        if (bigInventory$grid == null) return;
        bigInventory$panel.layout(leftPos, topPos, imageHeight, bigInventory$showGrid());
        if (recipeBookButton != null) {
            var offhand = menu.getSlot(InventoryMenu.SHIELD_SLOT);
            recipeBookButton.setPosition(leftPos + offhand.x + 19, topPos + offhand.y - 1);
        }
        if (!bigInventory$showGrid() && bigInventory$grid.ownsFocus(getFocused())) setFocused(null);
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void bigInventory$layoutBeforeRender(GuiGraphics graphics, int x, int y, float time, CallbackInfo ci) {
        bigInventory$layout();
    }

    // Curios still draws its native left pane, including cosmetics, paging and render controls.
    @Redirect(method = "renderBg", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIII)V"))
    private void bigInventory$replaceVanillaFrame(GuiGraphics graphics, ResourceLocation texture, int x, int y,
                                                   int u, int v, int textureWidth, int textureHeight) {
        if (bigInventory$grid == null) graphics.blit(texture, x, y, u, v, textureWidth, textureHeight);
    }

    @Redirect(method = "renderBg", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/InventoryScreen;renderEntityInInventoryFollowsMouse(Lnet/minecraft/client/gui/GuiGraphics;IIIFFLnet/minecraft/world/entity/LivingEntity;)V"))
    private void bigInventory$replaceVanillaPreview(GuiGraphics graphics, int x, int y, int scale,
                                                     float mouseX, float mouseY, LivingEntity player) {
        if (bigInventory$grid == null) InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, x, y, scale, mouseX, mouseY, player);
    }

    @Inject(method = "renderBg", at = @At("RETURN"))
    private void bigInventory$drawBackpack(GuiGraphics graphics, float time, int x, int y, CallbackInfo ci) {
        if (bigInventory$grid != null) {
            bigInventory$panel.render(graphics, leftPos, topPos, imageHeight, x, y, bigInventory$showGrid());
        }
    }

    @Inject(method = "containerTick", at = @At("RETURN"))
    private void bigInventory$tickSearch(CallbackInfo ci) {
        if (bigInventory$grid != null) bigInventory$grid.search().tick();
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void bigInventory$clickBackpack(double x, double y, int button, CallbackInfoReturnable<Boolean> cir) {
        bigInventory$layout();
        if (bigInventory$showGrid() && bigInventory$grid.click(x, y, button)) {
            setFocused(null);
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void bigInventory$scrollBackpack(double x, double y, double delta, CallbackInfoReturnable<Boolean> cir) {
        if (bigInventory$showGrid() && bigInventory$grid.scroll(x, y, delta)) cir.setReturnValue(true);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return (bigInventory$showGrid() && bigInventory$grid.drag(y)) || super.mouseDragged(x, y, button, dx, dy);
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void bigInventory$releaseBackpack(double x, double y, int button, CallbackInfoReturnable<Boolean> cir) {
        if (bigInventory$grid != null && bigInventory$grid.release()) cir.setReturnValue(true);
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void bigInventory$typeInSearch(int key, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if (bigInventory$showGrid() && getFocused() == bigInventory$grid.search()
                && key != GLFW.GLFW_KEY_ESCAPE && key != GLFW.GLFW_KEY_TAB) {
            bigInventory$grid.search().keyPressed(key, scanCode, modifiers);
            cir.setReturnValue(true);
        }
    }

    @Override
    public void removed() {
        if (bigInventory$panel != null) bigInventory$panel.close();
        super.removed();
    }
}
