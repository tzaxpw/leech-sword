# Leech Sword V29

Press **V** to summon a Leech Sword if you have none. If you already carry one, V moves it to **hotbar slot 1**. Anything in that slot goes back to the sword’s old slot with its count and NBT intact. Your selected slot stays the same.

The hotbar is searched before the backpack. A sword already in slot 1 stays there. A sword held only in the off hand stays in that hand and prevents another summon. Existing custom bindings still work. If V is bound to another action, search for Leech Sword in Controls.

With the sword in your main hand, press **G** or your existing storage key. Use **<** and **>** beside the page number to switch between four vanilla 9 × 6 menus. Put down the cursor stack first. Shift-click only moves items between your inventory and the visible page. Reopening starts on page 1.

**Before upgrading**, stop the game and server and back up the whole world, including `data/leech_storage.dat`. The original 54 slots stay on page 1. Pages 2–4 start empty, for 216 total slots. Keep the same item mods and player identity.

**Before rolling back to V28**, have every player empty pages 2–4 into ordinary chests while running V29. Save, stop and back up again. V28 may discard the extra pages on save. If you cannot empty them, restore the complete pre-upgrade world with V28. Progress made after that backup will be lost.

Choose one Java 17 JAR for your Minecraft version and loader. Remove the previous Leech Sword JAR before installing the new one. Use matching copies on the client and server.

| Minecraft | Loader | Install | Source and build instructions |
| --- | --- | --- | --- |
| 1.20.1 | Fabric + Fabric API | [JAR](releases/V29/Leech-Sword-V29-Fabric-1.20.1.jar?raw=1) | [Source](LeechFabricSource%201.20.1/) |
| 1.20.4 | Fabric + Fabric API | [JAR](releases/V29/Leech-Sword-V29-Fabric-1.20.4.jar?raw=1) | [Source](LeechFabricSource%201.20.4/) |
| 1.20.1 | Forge 47.4.10 or compatible 47.x | [JAR](releases/V29/Leech-Sword-V29-Forge-1.20.1.jar?raw=1) | [Source](LeechForgeSource%201.20.1/) |

Each project includes its V29 test results and SHA-256 in `verification/V29/README.md`. Test fixtures stay outside the production JAR.

[Previous V28 downloads](releases/V28/) · Forge users with Hold My Items 1.0.6 should be aware that Leech HMI Compat 1.1.2 only enables the first-person exclusion for V26–V28.

This mod does not collect data, connect to external servers, or require any account information.
