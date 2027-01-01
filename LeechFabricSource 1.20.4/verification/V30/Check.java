package testv30;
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
    private Object guiRef, menuRef;
    private final java.util.UUID imported = java.util.UUID.randomUUID();
    private final ItemStack[] prior = new ItemStack[216];
    private final double[] px = new double[1], py = new double[1];
    private double savedX, savedY;
    private static final int KEY = 75;
    private static void raw(MinecraftClient c, int key, int action) {
        c.keyboard.onKey(c.getWindow().getHandle(), key, 0, action, 0);
    }
    private static void press(MinecraftClient c) {
        raw(c, KEY, 1);
        raw(c, KEY, 0);
    }
    private volatile Throwable error;
    private static void check(boolean b, String text) {
        if (!b) throw new AssertionError(text);
    }
    public void tick(MinecraftClient c) {
        try {
            if (!Boolean.getBoolean("leech.isolatedV30")) return;
            if (++ticks % 100 == 0) System.out.println("PROBE tick="+ticks+" state="+state+" screen="+c.currentScreen);
            if (ticks > 2500) throw new AssertionError("timeout");
            if (state == 0 && c.getOverlay()==null && c.currentScreen instanceof TitleScreen) {
                state = 1;
                c.options.pauseOnLostFocus = false;
                String name = "TestV30" + System.currentTimeMillis();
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
            System.out.println("V30 Step " + state + " " + (gui == null ? "-" : gui.getTitle().getString()));
            long window = c.getWindow().getHandle();
            if (state >= 4 && state <= 14) {
                check(gui == guiRef && menu == menuRef && menu.syncId == oldId, "screen or menu replaced");
                if (com.yuheng.leech.client.StoragePaging.waiting(oldId)) return;
                org.lwjgl.glfw.GLFW.glfwGetCursorPos(window, px, py);
                System.out.println("V30 cursor " + px[0] + "," + py[0]);
                check(px[0]==savedX && py[0]==savedY, "cursor moved");
                int page = state==4 || state>=12 ? 1 : state<=9 ? 2 : state==10 ? 3 : 4;
                check(gui.getTitle().getString().endsWith(page+"/4"), "wrong title " + page);
            }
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
                            test.getOrCreateNbt().putString("V30", "drag");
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
                            System.out.println("V30 PASS all 216 NBT slots + cooldown + UUID");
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
                            System.out.println("V30 PASS legacy " + count + " stacks");
                            var v29 = NbtIo.readCompressed(Path.of("v29.dat"), NbtSizeTracker.ofUnlimitedBytes()).getCompound("data");
                            var tag = v29.getCompound("Players");
                            var previous = LeechStorageState.fromNbt(v29.copy());
                            int extra = 0;
                            java.util.Arrays.fill(prior, ItemStack.EMPTY);
                            for (var name : tag.getKeys()) {
                                var list = tag.getCompound(name).getList("Items", 10);
                                var prev = previous.getInventory(java.util.UUID.fromString(name));
                                for (int j=0; j<list.size(); j++) {
                                    var n = list.getCompound(j);
                                    int k = n.getByte("Slot") & 255;
                                    prior[k] = ItemStack.fromNbt(n);
                                    check(!prior[k].isEmpty() && ItemStack.areEqual(prior[k],prev.get(k)), "V29 read " + k);
                                    data.getInventory(imported).set(k,prev.get(k).copy());
                                    if (k>=54) extra++;
                                }
                            }
                            check(extra==161, "V29 extra slots " + extra);
                            System.out.println("V30 PASS V29 fixture 161 occupied extra slots");
                            stacks.set(54, ItemStack.EMPTY);
                            stacks.set(55, ItemStack.EMPTY);
                            data.markDirty();
                        } catch (Throwable t) { error=t; }
                    });
                }
                case 2, 16 -> {
                    if (gui != null) return;
                    press(c);
                }
                case 3 -> {
                    guiRef = gui;
                    menuRef = menu;
                    org.lwjgl.glfw.GLFW.glfwGetCursorPos(window, px, py);
                    savedX = px[0]; savedY = py[0];
                    System.out.println("V30 start cursor " + savedX + "," + savedY);
                    for (int j=0; j<6; j++) raw(c,KEY,2);
                    raw(c,KEY,0);
                    raw(c,KEY==67 ? 75 : 67,1);
                    raw(c,KEY==67 ? 75 : 67,0);
                    check(menu.slots.size() == 90 && menu.getSlot(53).getStack().getNbt().getInt("probe") == 53, "first page");
                    check(menu.getSlot(82).getStack().getCount()==24, "hotbar");
                    oldId = menu.syncId;
                    c.interactionManager.clickSlot(menu.syncId, 82, 0, net.minecraft.screen.slot.SlotActionType.QUICK_MOVE, p);
                    c.interactionManager.clickButton(menu.syncId, 3);
                    c.interactionManager.clickButton(menu.syncId, 4);
                }
                case 4 -> {
                    check(menu.syncId == oldId && menu.getSlot(82).getStack().getCount()==24, "full / invalid");
                    System.out.println("V30 PASS full page + invalid navigation");
                    raw(c,KEY,1);
                    for (int j=0; j<12; j++) raw(c,KEY,2);
                    raw(c,KEY,0);
                    c.interactionManager.clickSlot(menu.syncId, 0, 0, net.minecraft.screen.slot.SlotActionType.PICKUP, p);
                    c.interactionManager.clickButton(menu.syncId, 64);
                }
                case 5 -> {
                    check(menu.syncId == oldId && menu.getSlot(2).getStack().getNbt().getInt("probe")==56, "rapid page");
                    c.interactionManager.clickButton(oldId + 1, 65);
                    oldId = menu.syncId;
                    click(gui, x+34, y+206);
                    check(menu.getCursorStack().getCount()==24, "pickup");
                    press(c);
                    c.interactionManager.clickButton(menu.syncId, 65);
                }
                case 6 -> {
                    check(menu.syncId == oldId && menu.getCursorStack().getCount()==24, "cursor guard");
                    gui.mouseClicked(x+16, y+26, 0);
                    gui.mouseDragged(x+16, y+26, 0, 1, 0);
                    gui.mouseDragged(x+34, y+26, 0, 18, 0);
                    press(c);
                    gui.mouseReleased(x+34, y+26, 0);
                }
                case 7 -> {
                    check(menu.getCursorStack().isEmpty(), "cursor after drag");
                    for (int i=0;i<2;i++) {
                        var item = menu.getSlot(i).getStack();
                        check(item.getCount()==12 && "drag".equals(item.getNbt().getString("V30")), "drag " + i);
                    }
                    System.out.println("V30 PASS rapid / stale / cursor / drag");
                    c.interactionManager.clickSlot(menu.syncId, 0, 0, net.minecraft.screen.slot.SlotActionType.QUICK_MOVE, p);
                }
                case 8 -> {
                    check(menu.getSlot(0).getStack().isEmpty() && menu.getSlot(89).getStack().getCount()==12, "shift out");
                    c.interactionManager.clickSlot(menu.syncId, 89, 0, net.minecraft.screen.slot.SlotActionType.QUICK_MOVE, p);
                }
                case 9 -> {
                    check(menu.getSlot(1).getStack().getCount()==24 && menu.getSlot(89).getStack().isEmpty(), "shift in");
                    System.out.println("V30 PASS quick move both ways");
                    press(c);
                }
                case 10 -> {
                    check(menu.getSlot(20).getStack().getNbt().getInt("probe")==128, "page 3");
                    press(c);
                }
                case 11 -> {
                    check(menu.getSlot(53).getStack().getNbt().getInt("probe")==215, "last slot");
                    try (var image = ScreenshotRecorder.takeScreenshot(c.getFramebuffer())) {
                        image.writeTo(Path.of("page4.png"));
                    }
                    press(c);
                }
                case 12 -> {
                    System.out.println("V30 PASS repeat / release / wrap / same screen+menu");
                    for (int n=0;n<8;n++) press(c);
                }
                case 13 -> {
                    check(!com.yuheng.leech.client.StoragePaging.waiting(oldId), "rapid");
                    System.out.println("V30 PASS rapid 8 presses");
                }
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
                            else if (i==55) check(item.getCount()==24 && "drag".equals(item.getNbt().getString("V30")), "drag persisted");
                            else check(item.getCount()==64 && item.getNbt().getInt("probe")==i, "changed " + i);
                        }
                        server.saveAll(false,true,true);
                        var file = server.getSavePath(net.minecraft.util.WorldSavePath.ROOT).resolve("data/leech_storage.dat");
                        var disk = LeechStorageState.fromNbt(NbtIo.readCompressed(file, NbtSizeTracker.ofUnlimitedBytes()).getCompound("data"));
                        for (int i=0; i<216; i++) check(ItemStack.areEqual(items.get(i),disk.getInventory(id).get(i)), "disk "+i);
                        for (int j=0;j<216;j++) check(ItemStack.areEqual(prior[j],disk.getInventory(imported).get(j)), "V29 reload " + j);
                        System.out.println("V30 PASS imported V29 disk reload 216");
                        System.out.println("V30 PASS disk save + reload all 216");
                        sp.teleport(server.getWorld(World.NETHER), 0.5, 140, 0.5, 0, 0);
                    } catch (Throwable t) { error=t; }
                });
                case 17 -> {
                    check(c.world.getRegistryKey() == World.NETHER && menu.slots.size()==90, "dimension");
                    press(c);
                }
                case 18 -> {
                    check(menu.getSlot(1).getStack().getCount()==24, "dimension inventory");
                    System.out.println("V30 PASS cross dimension");
                    gui.close();
                    System.out.println("V30 COMPLETE");
                    c.scheduleStop();
                }
            }
            state++;
        } catch (Throwable t) {
            t.printStackTrace();
            System.out.println("V30 FAIL");
            c.scheduleStop();
        }
    }

    private static void click(net.minecraft.client.gui.screen.Screen gui, int x, int y) {
        gui.mouseClicked(x, y, 0);
        gui.mouseReleased(x, y, 0);
    }
}
