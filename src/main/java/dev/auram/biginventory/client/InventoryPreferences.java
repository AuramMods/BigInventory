package dev.auram.biginventory.client;

import dev.auram.biginventory.StorageNetwork.PickupPreference;
import net.minecraftforge.common.ForgeConfigSpec;

public final class InventoryPreferences {
    public static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.BooleanValue AUTO_SORT;
    private static final ForgeConfigSpec.BooleanValue PRIORITIZE_HOTBAR;

    static {
        var builder = new ForgeConfigSpec.Builder();
        AUTO_SORT = builder.comment("Combine and sort backpack stacks when opening or closing storage.")
                .define("autoSort", false);
        PRIORITIZE_HOTBAR = builder.comment("Allow loose items to fill empty hotbar slots when picked up.")
                .define("prioritizeHotbar", true);
        SPEC = builder.build();
    }

    static boolean autoSort() {
        return AUTO_SORT.get();
    }

    static boolean toggleAutoSort() {
        boolean enabled = !autoSort();
        AUTO_SORT.set(enabled);
        AUTO_SORT.save();
        return enabled;
    }

    static boolean prioritizeHotbar() {
        return PRIORITIZE_HOTBAR.get();
    }

    static void togglePrioritizeHotbar() {
        PRIORITIZE_HOTBAR.set(!prioritizeHotbar());
        PRIORITIZE_HOTBAR.save();
        syncPickupPreference();
    }

    static void syncPickupPreference() {
        new PickupPreference(prioritizeHotbar()).send();
    }

    private InventoryPreferences() {}
}
