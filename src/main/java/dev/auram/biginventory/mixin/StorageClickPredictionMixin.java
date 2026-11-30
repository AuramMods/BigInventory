package dev.auram.biginventory.mixin;

import dev.auram.biginventory.client.ClientStorage;
import dev.auram.biginventory.client.ClientViewport;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
abstract class StorageClickPredictionMixin {
    @Unique private ClientViewport.QuickMoveSource bigInventory$quickMoveSource;

    @Inject(method = "handleInventoryMouseClick", at = @At("HEAD"), cancellable = true)
    private void bigInventory$predictStorageClick(int menuId, int slot, int button, ClickType type, Player player, CallbackInfo ci) {
        bigInventory$quickMoveSource = null;
        if (ClientViewport.blocksNativeClick(player.containerMenu, menuId)
                || ClientStorage.interceptMenuClick((MultiPlayerGameMode) (Object) this, menuId, slot, button, type, player)) {
            ci.cancel();
        } else if (type == ClickType.QUICK_MOVE) {
            bigInventory$quickMoveSource = ClientViewport.quickMoveSource(player.containerMenu, menuId, slot);
        }
    }

    @Redirect(method = "handleInventoryMouseClick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;send(Lnet/minecraft/network/protocol/Packet;)V"))
    private void bigInventory$sendClick(ClientPacketListener connection, Packet<?> packet) {
        var source = bigInventory$quickMoveSource;
        bigInventory$quickMoveSource = null;
        if (source != null && packet instanceof ServerboundContainerClickPacket click) source.send(click);
        else connection.send(packet);
    }
}
