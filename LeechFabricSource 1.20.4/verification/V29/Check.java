package testv29;
import com.yuheng.leech.item.LeechSwordItem;
import com.yuheng.leech.storage.LeechStorageState;
import net.minecraft.nbt.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.world.*;
import net.minecraft.util.*;
import net.minecraft.item.ItemStack;
import net.minecraft.world.level.LevelInfo;
import net.minecraft.world.gen.*;
import net.minecraft.resource.DataConfiguration;
import net.minecraft.registry.RegistryKeys;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import java.nio.file.Path;

public class Check implements ClientModInitializer {
    public void onInitializeClient() { ClientTickEvents.END_CLIENT_TICK.register(this::tick); }
    private int ticks, state, frame, oldId;
    private volatile Throwable error;
    private static void check(boolean b, String text) {
        if (!b) throw new AssertionError(text);
    }
    public void tick(MinecraftClient c) {
        try {
            if (!Boolean.getBoolean("leech.isolatedV29")) return;
            if (++ticks % 100 == 0) System.out.println("PROBE tick="+ticks+" state="+state+" screen="+c.currentScreen);
            if (ticks > 2500) throw new AssertionError("timeout");
            if (state == 0 && c.getOverlay()==null && c.currentScreen instanceof TitleScreen) {
                state = 1;
                c.options.pauseOnLostFocus = false;
                String name = "TestV29" + System.currentTimeMillis();
                var settings = new LevelInfo(name,GameMode.SURVIVAL,false,Difficulty.PEACEFUL,true,new GameRules(),DataConfiguration.SAFE_MODE);
                c.createIntegratedServerLoader().createAndStart(name, settings, new GeneratorOptions(17L,false,false),
                    r -> r.get(RegistryKeys.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createDimensionsRegistryHolder(), c.currentScreen);
                return;
            }
            var p = c.player;
            if (state == 0 || p == null) return;
            if (error != null) throw new AssertionError(error);
            var server = c.getServer();
            if (server == null || ++frame < 10) return;
            frame = 0;
            var id = p.getUuid();
            var menu = p.currentScreenHandler;
            var gui = c.currentScreen;
            int x = gui == null ? 0 : (gui.width - 176) / 2;
            int y = gui == null ? 0 : (gui.height - 222) / 2;
            System.out.println("V29 Step " + state + " " + (gui == null ? "-" : gui.getTitle().getString()));
            switch (state) {
                case 1 -> {
                    if (gui != null || !p.isOnGround()) return;
                    server.execute(() -> {
                        try {
                            var sp = server.getPlayerManager().getPlayer(id);
                            var inv = sp.getInventory();
                            inv.clear();
                            inv.setStack(0, LeechSwordItem.createDefaultStack());
                            var test = new ItemStack(net.minecraft.item.Items.DIAMOND, 24);
                            test.getOrCreateNbt().putString("V29", "drag");
                            inv.setStack(1, test);
                            var data = LeechStorageState.get(server);
                            var stacks = data.getInventory(id);
                            check(stacks.size() == 216, "size");
                            for (int i = 0; i < 216; i++) {
                                var item = new ItemStack(net.minecraft.item.Items.STONE, 64);
                                item.getOrCreateNbt().putInt("probe", i);
                                stacks.set(i, item);
                            }
                            var other = java.util.UUID.randomUUID();
                            data.setReviveCooldownTicks(other, 121);
                            var saved = data.writeNbt(new NbtCompound());
                            var loaded = LeechStorageState.fromNbt(saved);
                            check(loaded.getReviveCooldownTicks(other) == 121 && loaded.getInventory(other).get(0).isEmpty(), "isolation");
                            for (int i=0; i<216; i++) check(ItemStack.areEqual(loaded.getInventory(id).get(i), stacks.get(i)), "NBT " + i);
                            System.out.println("V29 PASS all 216 NBT slots + cooldown + UUID");
                            var legacy = NbtIo.readCompressed(Path.of("legacy.dat"), NbtSizeTracker.ofUnlimitedBytes()).getCompound("data");
                            var oldData = LeechStorageState.fromNbt(legacy.copy());
                            var players = legacy.getCompound("Players");
                            int count = 0;
                            for (String key : players.getKeys()) {
                                var old = oldData.getInventory(java.util.UUID.fromString(key));
                                var list = players.getCompound(key).getList("Items", 10);
                                for (int i = 0; i < list.size(); i++) {
                                    var tag = list.getCompound(i);
                                    int slot = tag.getByte("Slot") & 255;
                                    var item = old.get(slot);
                                    check(slot < 54 && !item.isEmpty() && ItemStack.areEqual(item, ItemStack.fromNbt(tag)), "legacy " + slot);
                                    check(!tag.contains("tag") || tag.getCompound("tag").equals(item.getNbt()), "legacy tag " + slot);
                                    count++;
                                }
                                for (int i=54; i<216; i++) check(old.get(i).isEmpty(), "legacy extra");
                            }
                            check(count > 0, "no legacy stacks");
                            System.out.println("V29 PASS legacy " + count + " stacks");
                            stacks.set(54, ItemStack.EMPTY);
                            stacks.set(55, ItemStack.EMPTY);
                            data.markDirty();
                        } catch (Throwable t) { error=t; }
                    });
                }
                case 2, 16 -> {
                    if (gui != null) return;
                    net.minecraft.client.option.KeyBinding.onKeyPressed(net.minecraft.client.util.InputUtil.fromKeyCode(67, 0));
                }
                case 3 -> {
                    check(menu.slots.size() == 90 && menu.getSlot(53).getStack().getNbt().getInt("probe") == 53, "first page");
                    check(menu.getSlot(82).getStack().getCount()==24, "hotbar");
                    oldId = menu.syncId;
                    c.interactionManager.clickSlot(menu.syncId, 82, 0, net.minecraft.screen.slot.SlotActionType.QUICK_MOVE, p);
                    c.interactionManager.clickButton(menu.syncId, 3);
                    c.interactionManager.clickButton(menu.syncId, 4);
                }
                case 4 -> {
                    check(menu.syncId == oldId && menu.getSlot(82).getStack().getCount()==24, "full / invalid");
                    System.out.println("V29 PASS full page + invalid navigation");
                    for (int i=0; i<8; i++) click(gui, x+132, y+9);
                }
                case 5 -> {
                    check(menu.syncId != oldId && menu.getSlot(2).getStack().getNbt().getInt("probe")==56, "rapid page");
                    c.interactionManager.clickButton(oldId, 2);
                    oldId = menu.syncId;
                    click(gui, x+34, y+206);
                    check(menu.getCursorStack().getCount()==24, "pickup");
                    click(gui,x+132,y+9);
                    c.interactionManager.clickButton(menu.syncId, 2);
                }
                case 6 -> {
                    check(menu.syncId == oldId && menu.getCursorStack().getCount()==24, "cursor guard");
                    gui.mouseClicked(x+16, y+26, 0);
                    gui.mouseDragged(x+16, y+26, 0, 1, 0);
                    gui.mouseDragged(x+34, y+26, 0, 18, 0);
                    gui.mouseReleased(x+34, y+26, 0);
                }
                case 7 -> {
                    check(menu.getCursorStack().isEmpty(), "cursor after drag");
                    for (int i=0;i<2;i++) {
                        var item = menu.getSlot(i).getStack();
                        check(item.getCount()==12 && "drag".equals(item.getNbt().getString("V29")), "drag " + i);
                    }
                    System.out.println("V29 PASS rapid / stale / cursor / drag");
                    c.interactionManager.clickSlot(menu.syncId, 0, 0, net.minecraft.screen.slot.SlotActionType.QUICK_MOVE, p);
                }
                case 8 -> {
                    check(menu.getSlot(0).getStack().isEmpty() && menu.getSlot(89).getStack().getCount()==12, "shift out");
                    c.interactionManager.clickSlot(menu.syncId, 89, 0, net.minecraft.screen.slot.SlotActionType.QUICK_MOVE, p);
                }
                case 9 -> {
                    check(menu.getSlot(1).getStack().getCount()==24 && menu.getSlot(89).getStack().isEmpty(), "shift in");
                    System.out.println("V29 PASS quick move both ways");
                    click(gui,x+132,y+9);
                }
                case 10 -> {
                    check(menu.getSlot(20).getStack().getNbt().getInt("probe")==128, "page 3");
                    click(gui,x+132,y+9);
                }
                case 11 -> {
                    check(menu.getSlot(53).getStack().getNbt().getInt("probe")==215, "last slot");
                    try (var image = ScreenshotRecorder.takeScreenshot(c.getFramebuffer())) {
                        image.writeTo(Path.of("page4.png"));
                    }
                    click(gui,x+112,y+9);
                }
                case 12,13 -> click(gui,x+112,y+9);
                case 14 -> {
                    check(menu.getSlot(0).getStack().getNbt().getInt("probe")==0, "first slot");
                    gui.close();
                }
                case 15 -> server.execute(() -> {
                    try {
                        var sp = server.getPlayerManager().getPlayer(id);
                        var data = LeechStorageState.get(server);
                        var items = data.getInventory(id);
                        for (int i=0; i<216; i++) {
                            var item = items.get(i);
                            if (i==54) check(item.isEmpty(), "empty");
                            else if (i==55) check(item.getCount()==24 && "drag".equals(item.getNbt().getString("V29")), "drag persisted");
                            else check(item.getCount()==64 && item.getNbt().getInt("probe")==i, "changed " + i);
                        }
                        server.saveAll(false,true,true);
                        var file = server.getSavePath(net.minecraft.util.WorldSavePath.ROOT).resolve("data/leech_storage.dat");
                        var disk = LeechStorageState.fromNbt(NbtIo.readCompressed(file, NbtSizeTracker.ofUnlimitedBytes()).getCompound("data"));
                        for (int i=0; i<216; i++) check(ItemStack.areEqual(items.get(i),disk.getInventory(id).get(i)), "disk "+i);
                        System.out.println("V29 PASS disk save + reload all 216");
                        sp.teleport(server.getWorld(World.NETHER), 0.5, 140, 0.5, 0, 0);
                    } catch (Throwable t) { error=t; }
                });
                case 17 -> {
                    check(c.world.getRegistryKey() == World.NETHER && menu.slots.size()==90, "dimension");
                    click(gui,x+132,y+9);
                }
                case 18 -> {
                    check(menu.getSlot(1).getStack().getCount()==24, "dimension inventory");
                    System.out.println("V29 PASS cross dimension");
                    gui.close();
                    System.out.println("V29 COMPLETE");
                    c.scheduleStop();
                }
            }
            state++;
        } catch (Throwable t) {
            t.printStackTrace();
            System.out.println("V29 FAIL");
            c.scheduleStop();
        }
    }

    private static void click(net.minecraft.client.gui.screen.Screen gui, int x, int y) {
        gui.mouseClicked(x, y, 0);
        gui.mouseReleased(x, y, 0);
    }
}
