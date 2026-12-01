# BigInventory

BigInventory replaces the player backpack with weight-limited storage on Minecraft Forge 1.20.1. The nine hotbar slots, armor, offhand, and crafting grid have their own space.

## Play

With Patchouli installed, craft the **Big Inventory Book** from a book, gray dye, and a chest. Right-click it to open the guide to storage controls, weight, accessories, and server settings. The book is also in the creative Tools & Utilities tab. Its gray interface is adapted from the Extra Utilities Rebirth field guide.

Each backpack slot can hold up to 10,000 matching items, subject to the weight limit. Discs and tools can stack when their item data matches, including damage, tags, and Forge capabilities. Use normal clicks to pick up or place stacks, right-click to split stacks or place one item, and drag to distribute items. The hotbar, crafting grid, and ordinary containers use their usual limits. A number key over a large backpack stack fills an empty or matching hotbar slot up to its usual limit. Scroll to reach more slots, or search by item name, registry ID, or mod using a query such as `@Biomes Black`.

Shift-click a backpack slot to move up to one regular stack to the hotbar or the open container. Control-click an oversized stack to keep transferring from it until the destination fills or the stack runs out. Incoming chest transfers fill matching stacks first, then use the first empty hotbar slot or the first empty backpack slot.

With Quark's chest controls enabled, the backpack buttons sit beside the player grid. Insert compacts and sorts the remaining backpack items so the next pass starts at the top. Extract can fill rows beyond the visible grid within your weight limit.

The backpack exposes another row as soon as the last row holds an item. Scroll down to reach it. Middle-click a backpack slot with an empty cursor to combine matching stacks and sort the whole backpack. The gear beside Search opens Backpack Settings. Check Auto Sort to sort when opening or closing storage. It starts unchecked.

At GUI scales with room, the survival inventory shows up to six backpack rows and vanilla chests show up to five.

The Creative inventory tab also uses real backpack slots. Some modded menus with custom player slots show grouped entries instead.

The white ring beside the hotbar fills as you use storage. Sneak to see how much capacity is free. The count on the other side follows your selected non-tool item across storage and the hotbar. Using up a stack or breaking a tool can refill its empty hotbar slot from storage. Prioritize Hotbar is checked by default. Uncheck it in Backpack Settings to send new ground pickups to storage while still topping up matching stacks in your hotbar or offhand.

Server-side capacity defaults to 500. With the default footprint factor of 32, a cobblestone takes one unit, an empty bucket takes two, and a normally unstackable tool takes 32. If equipment changes put you over capacity, you keep your items and can withdraw them. Deposits resume when there is room. Movement slows by half and Mining Fatigue I applies while overloaded.

### Curios accessories

| Item | Slot | Effect |
| --- | --- | --- |
| Pouch | Hip | +98 capacity. The recipe takes its color from the wool, and any pouch can be recolored with dye. |
| Bag | Hip | +352 capacity and +15% movement exhaustion per equipped bag. Applies to sprinting, jumping, and swimming. Three bags give +45%. |
| Echo Ring | Ring | +50% of capacity after flat bonuses. Two rings give +100%. Craft with an echo shard above three gold ingots in a U shape. |
| Endant | Necklace | Items beyond the first stack of each stored variant weigh half as much. Only one Endant can be equipped. |

Curios gives players three Hip slots, two Ring slots, and one Necklace slot by default. Natural regeneration uses normal exhaustion. With an Endant, 128 stored cobblestone weigh 96. Fractional weight from all stored items is added together before the total is rounded down.

Village, dungeon, and other structure chests can contain a random-color Pouch or a rarer Bag. Bags are more common in Nether and End chests. End City treasure can contain an Endant, and Wardens have a 25% chance to drop an Echo Ring.

## Run the development client

Use a Java 17 JDK and the included Gradle wrapper. The project targets Minecraft 1.20.1, Forge 47.4.10 and official 1.20.1 mappings.

```sh
./dev-mods/import.sh
./gradlew runClient
```

The importer copies the dev mods from the default macOS PrismLauncher instance for Auram. The [shared dev mods](dev-mods/auram.txt) are JEI, Jade, Curios, and Patchouli. The [client-only test mods](dev-mods/client.txt) are Inventory Particles, its dependency MossyLib, and Smooth Swapping. To use another location, pass its mods directory as the argument to the importer. On Windows, you can place the original jars directly in `dev-mods` and run `gradlew.bat runClient`.

ForgeGradle remaps the local copies for the development runtime. `runClient` adds a reference map to a generated copy of Smooth Swapping so its mixins work with development mappings. The third-party jars stay local. The client uses `run/` for its worlds, config and logs.

## Run the dedicated server

From the repository root, initialize the development server's EULA file and launch it. Type `stop` in its console to save and exit.

```sh
mkdir -p run-server
echo eula=true > run-server/eula.txt
./gradlew runServer
```

The default world generates `run-server/world/serverconfig/biginventory-server.toml`. Its `[storage]` section contains `baseCapacity`, `footprintFactor`, `refillHotbar`, and `curioCapacity`. The footprint factor accepts integers from 1 through 8192. You can disable BigInventory's refill when testing another refill mod.

With Curios installed, add one rule per item such as `"pack:rucksack=150"` or `"pack:cursed_ring@ring=-50"` to `curioCapacity`. A slot-specific amount takes precedence over the general rule for that item. Configured changes are added to the built-in flat bonuses before Echo Rings are applied. Curios data controls slot counts and which items can be equipped.

## Build

Run all BigInventory builds and release checks locally using the development machine's Gradle cache. Do not add GitHub Actions workflows for this mod. Attach the locally built, reobfuscated jar to the GitHub release.

```sh
./gradlew build
```

The reobfuscated mod jar is written to `build/libs/`. For a checkout without the Auram jars, use `./gradlew -PauramTestMods=false build`. The same property works with `runClient` or `runServer` for a Forge-only baseline.

See [the implementation and QA plan](docs/PLAN.md) for pack integration coverage and later test cases.
