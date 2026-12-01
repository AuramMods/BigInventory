package dev.auram.biginventory.client;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.client.gui.CuriosScreenV2;
import top.theillusivec4.curios.common.CuriosConfig;
import top.theillusivec4.curios.common.network.NetworkHandler;
import top.theillusivec4.curios.common.network.client.CPacketOpenCurios;

/** Called only when the optional Curios mod is loaded. */
final class CuriosInventory {
    static boolean open(LocalPlayer player) {
        if (player.isCreative() || player.containerMenu != player.inventoryMenu
                || CuriosConfig.SERVER.enableLegacyMenu.get()
                || !NetworkHandler.INSTANCE.isRemotePresent(player.connection.getConnection())
                || !CuriosApi.getCuriosInventory(player).map(handler -> handler.getVisibleSlots() > 0).orElse(false)) {
            return false;
        }
        NetworkHandler.INSTANCE.sendToServer(new CPacketOpenCurios(player.inventoryMenu.getCarried()));
        return true;
    }

    static boolean hasOwnBackpack(Screen screen) {
        return screen instanceof CuriosScreenV2;
    }

    private CuriosInventory() {}
}
