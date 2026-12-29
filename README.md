# Leech Sword V28

Press **V** to summon a Leech Sword if you have none. If you already carry one, V moves it to **hotbar slot 1**. Anything in that slot goes back to the sword’s old slot with its count and NBT intact. Your selected slot stays the same.

The hotbar is searched before the backpack. A sword already in slot 1 stays there. A sword held only in the off hand stays in that hand and prevents another summon. Existing custom bindings still work. If V is bound to another action, search for Leech Sword in Controls.

The user confirmed Forge V28 in DeceasedCraft DH Edition. That profile keeps N for summon or swap and C for storage because TaCZ melee uses V. Both Fabric builds passed isolated tests.

Choose one Java 17 JAR for your Minecraft version and loader. Remove the previous Leech Sword JAR before installing the new one. Use matching copies on the client and server.

| Minecraft | Loader | Install | Source and build instructions |
| --- | --- | --- | --- |
| 1.20.1 | Fabric + Fabric API | [JAR](releases/V28/Leech-Sword-V28-Fabric-1.20.1.jar?raw=1) | [Source](LeechFabricSource%201.20.1/) |
| 1.20.4 | Fabric + Fabric API | [JAR](releases/V28/Leech-Sword-V28-Fabric-1.20.4.jar?raw=1) | [Source](LeechFabricSource%201.20.4/) |
| 1.20.1 | Forge 47.4.10 or compatible 47.x | [JAR](releases/V28/Leech-Sword-V28-Forge-1.20.1.jar?raw=1) | [Source](LeechForgeSource%201.20.1/) |

Each project includes its V28 test results and SHA-256 in `verification/V28/README.md`. Test fixtures stay outside the production JAR.

[Previous V27 downloads](releases/V27/) · Both hands still support blocking and air jumps. Forge clients using Hold My Items 1.0.6 with Leech HMI Compat need patch 1.1.2 for V28.

This mod does not collect data, connect to external servers, or require any account information.
