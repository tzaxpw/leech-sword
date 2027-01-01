# Leech Sword V30

Press **V** to summon a Leech Sword if you have none. If you already carry one, V moves it to **hotbar slot 1**. Anything in that slot goes back to the sword’s old slot with its count and NBT intact. Your selected slot stays the same.

The hotbar is searched before the backpack. A sword already in slot 1 stays there. A sword held only in the off hand stays in that hand and prevents another summon. Existing custom bindings still work. If V is bound to another action, search for Leech Sword in Controls.

With the sword in your main hand, press the storage key (default **G**) to open page 1. Release and press the same key again to cycle **1 → 2 → 3 → 4 → 1**. Holding the key won't repeat. The page number changes in the same 9 × 6 menu, with no arrow buttons or cursor repositioning. Put down any carried stack before paging. Shift-click transfers items between your inventory and the visible page only.

**Before changing versions**, stop the game and server and back up the entire world including `data/leech_storage.dat`. V30 keeps the V29 format and all 216 slots, including items on pages 2–4. Upgrading from V28 keeps slots 0–53 on page 1. Keep your item mods and player identity. To return to V29, install matching V29 copies on both sides.

**Before rolling back to V28**, have every player empty pages 2–4 into ordinary chests while running V30. Save, stop and back up again. V28 may discard the extra pages on save. If you cannot empty them, restore the complete pre-upgrade world with V28. Progress made after that backup will be lost.

Choose one Java 17 JAR for your Minecraft version and loader. Remove the previous Leech Sword JAR before installing the new one. Use matching copies on the client and server.

| Minecraft | Loader | Install | Source and build instructions |
| --- | --- | --- | --- |
| 1.20.1 | Fabric + Fabric API | [JAR](releases/V30/Leech-Sword-V30-Fabric-1.20.1.jar?raw=1) | [Source](LeechFabricSource%201.20.1/) |
| 1.20.4 | Fabric + Fabric API | [JAR](releases/V30/Leech-Sword-V30-Fabric-1.20.4.jar?raw=1) | [Source](LeechFabricSource%201.20.4/) |
| 1.20.1 | Forge 47.4.10 or compatible 47.x | [JAR](releases/V30/Leech-Sword-V30-Forge-1.20.1.jar?raw=1) | [Source](LeechForgeSource%201.20.1/) |

Each project includes its V30 test results and SHA-256 in `verification/V30/README.md`. Test fixtures stay outside the production JAR.

[V29 downloads](releases/V29/) · [V28 downloads](releases/V28/)

For Hold My Items 1.0.6 on Forge, use Leech HMI Compat 1.1.4 for V30 first-person rendering. Remove older copies of the patch first.

This mod does not collect data, connect to external servers, or require any account information.
