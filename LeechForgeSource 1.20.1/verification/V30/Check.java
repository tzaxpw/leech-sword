package testv30;
import com.yuheng.leech.item.LeechSwordItem;
import com.yuheng.leech.storage.LeechStorageState;
import net.minecraft.nbt.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.world.*;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.core.registries.Registries;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import java.nio.file.Path;

@Mod("leechprobe")
public class Check {
    public Check() { MinecraftForge.EVENT_BUS.addListener(this::tick); }
    private int ticks, state, frame, oldId;
    // Test only. Feed a position to the game without moving the OS cursor.
    private static void move(Minecraft c, double x, double y) throws Exception {
        var m = net.minecraft.client.MouseHandler.class.getDeclaredMethod("m_91561_",long.class,double.class,double.class);
        m.setAccessible(true);
        m.invoke(c.mouseHandler,c.getWindow().getWindow(),x,y);
    }

    private static void ipn(Minecraft c) throws Exception {
        var m = net.minecraft.client.MouseHandler.class.getDeclaredMethod("m_91530_",long.class,int.class,int.class,int.class);
        m.setAccessible(true);
        for (int action : new int[]{1,0}) m.invoke(c.mouseHandler,c.getWindow().getWindow(),0,action,0);
    }

    private Object guiRef, menuRef;
    private final java.util.UUID imported = java.util.UUID.randomUUID();
    private final ItemStack[] prior = new ItemStack[216];
    private final double[] px = new double[1], py = new double[1];
    private double savedX, savedY;
    private static final int KEY = 67;
    private static void raw(Minecraft c, int key, int action) {
        c.keyboardHandler.keyPress(c.getWindow().getWindow(), key, 0, action, 0);
    }
    private static void press(Minecraft c) {
        raw(c, KEY, 1);
        raw(c, KEY, 0);
    }
    private volatile Throwable error;
    private static void check(boolean b, String text) {
        if (!b) throw new AssertionError(text);
    }
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var c = Minecraft.getInstance();
        try {
            if (!Boolean.getBoolean("leech.isolatedV30")) return;
            if (++ticks % 100 == 0) System.out.println("PROBE tick="+ticks+" state="+state+" screen="+c.screen);
            if (ticks > 2500) throw new AssertionError("timeout");
            if (state == 0 && c.getOverlay()==null && c.screen instanceof TitleScreen) {
                state = 1;
                c.options.pauseOnLostFocus = false;
                String name = "TestV30" + System.currentTimeMillis();
                var settings = new LevelSettings(name,GameType.SURVIVAL,false,Difficulty.PEACEFUL,true,new GameRules(),WorldDataConfiguration.DEFAULT);
                c.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(17L,false,false),
                    r -> r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions());
                return;
            }
            var p = c.player;
            if (state == 0 || p == null) return;
            if (error != null) throw new AssertionError(error);
            var server = c.getSingleplayerServer();
            if (server == null || ++frame < 10) return;
            frame = 0;
            var id = p.getUUID();
            var menu = p.containerMenu;
            var gui = c.screen;
            int x = gui == null ? 0 : (gui.width - 176) / 2;
            int y = gui == null ? 0 : (gui.height - 222) / 2;
            System.out.println("V30 Step " + state + " " + (gui == null ? "-" : gui.getTitle().getString()));
            long window = c.getWindow().getWindow();
            if (state >= 4 && state <= 14) {
                check(gui == guiRef && menu == menuRef && menu.containerId == oldId, "screen or menu replaced");
                if (com.yuheng.leech.client.StoragePaging.waiting(oldId)) return;
                org.lwjgl.glfw.GLFW.glfwGetCursorPos(window, px, py);
                System.out.println("V30 cursor " + px[0] + "," + py[0]);
                check(px[0]==savedX && py[0]==savedY, "cursor moved");
                check(c.mouseHandler.xpos()==318 && c.mouseHandler.ypos()==132, "in-game cursor moved");
                System.out.println("V30 virtual cursor " + c.mouseHandler.xpos() + "," + c.mouseHandler.ypos());
                int page = state==13 ? 4 : state==4 || state>=12 ? 1 : state<=9 ? 2 : state==10 ? 3 : 4;
                check(gui.getTitle().getString().endsWith(page+"/4"), "wrong title " + page);
            }
            switch (state) {
                case 1 -> {
                    if (gui != null || !p.onGround()) return;
                    server.execute(() -> {
                        try {
                            var sp = server.getPlayerList().getPlayer(id);
                            var inv = sp.getInventory();
                            inv.clearContent();
                            inv.setItem(0, LeechSwordItem.createDefaultStack());
                            var test = new ItemStack(net.minecraft.world.item.Items.DIAMOND, 24);
                            test.getOrCreateTag().putString("V30", "drag");
                            inv.setItem(1, test);
                            var data = LeechStorageState.get(server);
                            var stacks = data.getInventory(id);
                            check(stacks.size() == 216, "size");
                            for (int i = 0; i < 216; i++) {
                                var item = new ItemStack(net.minecraft.world.item.Items.STONE, 64);
                                item.getOrCreateTag().putInt("probe", i);
                                stacks.set(i, item);
                            }
                            var other = java.util.UUID.randomUUID();
                            data.setReviveCooldownTicks(other, 121);
                            var saved = data.save(new CompoundTag());
                            var loaded = LeechStorageState.fromNbt(saved);
                            check(loaded.getReviveCooldownTicks(other) == 121 && loaded.getInventory(other).get(0).isEmpty(), "isolation");
                            for (int i=0; i<216; i++) check(ItemStack.matches(loaded.getInventory(id).get(i), stacks.get(i)), "NBT " + i);
                            System.out.println("V30 PASS all 216 NBT slots + cooldown + UUID");
                            var legacy = NbtIo.readCompressed(new java.io.File("legacy.dat")).getCompound("data");
                            var oldData = LeechStorageState.fromNbt(legacy.copy());
                            var players = legacy.getCompound("Players");
                            int count = 0;
                            for (String key : players.getAllKeys()) {
                                var old = oldData.getInventory(java.util.UUID.fromString(key));
                                var list = players.getCompound(key).getList("Items", 10);
                                for (int i = 0; i < list.size(); i++) {
                                    var tag = list.getCompound(i);
                                    int slot = tag.getByte("Slot") & 255;
                                    var item = old.get(slot);
                                    check(slot < 54 && !item.isEmpty() && ItemStack.matches(item, ItemStack.of(tag)), "legacy " + slot);
                                    check(!tag.contains("tag") || tag.getCompound("tag").equals(item.getTag()), "legacy tag " + slot);
                                    count++;
                                }
                                for (int i=54; i<216; i++) check(old.get(i).isEmpty(), "legacy extra");
                            }
                            check(count > 0, "no legacy stacks");
                            System.out.println("V30 PASS legacy " + count + " stacks");
                            var v29 = NbtIo.readCompressed(new java.io.File("v29.dat")).getCompound("data");
                            var tag = v29.getCompound("Players");
                            var previous = LeechStorageState.fromNbt(v29.copy());
                            int extra = 0;
                            java.util.Arrays.fill(prior, ItemStack.EMPTY);
                            for (var name : tag.getAllKeys()) {
                                var list = tag.getCompound(name).getList("Items", 10);
                                var prev = previous.getInventory(java.util.UUID.fromString(name));
                                for (int j=0; j<list.size(); j++) {
                                    var n = list.getCompound(j);
                                    int k = n.getByte("Slot") & 255;
                                    prior[k] = ItemStack.of(n);
                                    check(!prior[k].isEmpty() && ItemStack.matches(prior[k],prev.get(k)), "V29 read " + k);
                                    data.getInventory(imported).set(k,prev.get(k).copy());
                                    if (k>=54) extra++;
                                }
                            }
                            check(extra==161, "V29 extra slots " + extra);
                            System.out.println("V30 PASS V29 fixture 161 occupied extra slots");
                            stacks.set(54, ItemStack.EMPTY);
                            stacks.set(55, ItemStack.EMPTY);
                            data.setDirty();
                        } catch (Throwable t) { error=t; }
                    });
                }
                case 2, 16 -> {
                    if (gui != null) return;
                    press(c);
                }
                case 3 -> {
                    move(c,317,131);
                    move(c,318,132);
                    guiRef = gui;
                    menuRef = menu;
                    org.lwjgl.glfw.GLFW.glfwGetCursorPos(window, px, py);
                    savedX = px[0]; savedY = py[0];
                    System.out.println("V30 start cursor " + savedX + "," + savedY);
                    for (int j=0; j<6; j++) raw(c,KEY,2);
                    raw(c,KEY,0);
                    raw(c,KEY==67 ? 75 : 67,1);
                    raw(c,KEY==67 ? 75 : 67,0);
                    check(menu.slots.size() == 90 && menu.getSlot(53).getItem().getTag().getInt("probe") == 53, "first page");
                    check(menu.getSlot(82).getItem().getCount()==24, "hotbar");
                    oldId = menu.containerId;
                    c.gameMode.handleInventoryMouseClick(menu.containerId, 82, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, p);
                    c.gameMode.handleInventoryButtonClick(menu.containerId, 3);
                    c.gameMode.handleInventoryButtonClick(menu.containerId, 4);
                }
                case 4 -> {
                    check(menu.containerId == oldId && menu.getSlot(82).getItem().getCount()==24, "full / invalid");
                    System.out.println("V30 PASS full page + invalid navigation");
                    raw(c,KEY,1);
                    for (int j=0; j<12; j++) raw(c,KEY,2);
                    raw(c,KEY,0);
                    c.gameMode.handleInventoryMouseClick(menu.containerId, 0, 0, net.minecraft.world.inventory.ClickType.PICKUP, p);
                    c.gameMode.handleInventoryButtonClick(menu.containerId, 64);
                }
                case 5 -> {
                    check(menu.containerId == oldId && menu.getSlot(2).getItem().getTag().getInt("probe")==56, "rapid page");
                    c.gameMode.handleInventoryButtonClick(oldId + 1, 65);
                    oldId = menu.containerId;
                    click(gui, x+34, y+206);
                    check(menu.getCarried().getCount()==24, "pickup");
                    press(c);
                    c.gameMode.handleInventoryButtonClick(menu.containerId, 65);
                }
                case 6 -> {
                    check(menu.containerId == oldId && menu.getCarried().getCount()==24, "cursor guard");
                    gui.mouseClicked(x+16, y+26, 0);
                    gui.mouseDragged(x+16, y+26, 0, 1, 0);
                    gui.mouseDragged(x+34, y+26, 0, 18, 0);
                    press(c);
                    gui.mouseReleased(x+34, y+26, 0);
                }
                case 7 -> {
                    check(menu.getCarried().isEmpty(), "cursor after drag");
                    for (int i=0;i<2;i++) {
                        var item = menu.getSlot(i).getItem();
                        check(item.getCount()==12 && "drag".equals(item.getTag().getString("V30")), "drag " + i);
                    }
                    System.out.println("V30 PASS rapid / stale / cursor / drag");
                    c.gameMode.handleInventoryMouseClick(menu.containerId, 0, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, p);
                }
                case 8 -> {
                    check(menu.getSlot(0).getItem().isEmpty() && menu.getSlot(89).getItem().getCount()==12, "shift out");
                    c.gameMode.handleInventoryMouseClick(menu.containerId, 89, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, p);
                }
                case 9 -> {
                    check(menu.getSlot(1).getItem().getCount()==24 && menu.getSlot(89).getItem().isEmpty(), "shift in");
                    System.out.println("V30 PASS quick move both ways");
                    press(c);
                }
                case 10 -> {
                    check(menu.getSlot(20).getItem().getTag().getInt("probe")==128, "page 3");
                    press(c);
                }
                case 11 -> {
                    check(menu.getSlot(53).getItem().getTag().getInt("probe")==215, "last slot");
                    try (var image = Screenshot.takeScreenshot(c.getMainRenderTarget())) {
                        image.writeToFile(Path.of("page4.png"));
                    }
                    press(c);
                }
                case 12 -> {
                    System.out.println("V30 PASS repeat / release / wrap / same screen+menu");
                    for (int n=0;n<7;n++) press(c);
                }
                case 13 -> {
                    check(!com.yuheng.leech.client.StoragePaging.waiting(oldId), "rapid");
                    press(c);
                }
                case 14 -> {
                    System.out.println("V30 PASS 7 rapid presses to page 4, wrap back to 1 with stable off-centre pointer");
                    check(menu.getSlot(0).getItem().getTag().getInt("probe")==0, "first slot");
                    gui.onClose();
                }
                case 15 -> server.execute(() -> {
                    try {
                        var sp = server.getPlayerList().getPlayer(id);
                        var data = LeechStorageState.get(server);
                        var items = data.getInventory(id);
                        for (int i=0; i<216; i++) {
                            var item = items.get(i);
                            if (i==54) check(item.isEmpty(), "empty");
                            else if (i==55) check(item.getCount()==24 && "drag".equals(item.getTag().getString("V30")), "drag persisted");
                            else check(item.getCount()==64 && item.getTag().getInt("probe")==i, "changed " + i);
                        }
                        server.saveEverything(false,true,true);
                        var file = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("data/leech_storage.dat");
                        var disk = LeechStorageState.fromNbt(NbtIo.readCompressed(file.toFile()).getCompound("data"));
                        for (int i=0; i<216; i++) check(ItemStack.matches(items.get(i),disk.getInventory(id).get(i)), "disk "+i);
                        for (int j=0;j<216;j++) check(ItemStack.matches(prior[j],disk.getInventory(imported).get(j)), "V29 reload " + j);
                        System.out.println("V30 PASS imported V29 disk reload 216");
                        System.out.println("V30 PASS disk save + reload all 216");
                        sp.teleportTo(server.getLevel(Level.NETHER), 0.5, 140, 0.5, 0, 0);
                    } catch (Throwable t) { error=t; }
                });
                case 17 -> {
                    check(c.level.dimension() == Level.NETHER && menu.slots.size()==90, "dimension");
                    press(c);
                }
                case 18 -> {
                    check(menu.getSlot(1).getItem().getCount()==24, "dimension inventory");
                    System.out.println("V30 PASS cross dimension");
                    move(c,567,340);
                }
                case 19 -> {
                    try (var image = Screenshot.takeScreenshot(c.getMainRenderTarget())) {
                        image.writeToFile(Path.of("ipn.png"));
                    }
                    ipn(c);
                }
                case 20,21 -> {}
                case 22 -> {
                    var seen = new java.util.HashSet<Integer>();
                    int moved=0, diamonds=0;
                    for(int k=0;k<90;k++){
                        var stack=menu.getSlot(k).getItem();
                        if (stack.isEmpty() || stack.getItem() instanceof LeechSwordItem) continue;
                        if (k>=54) moved++;
                        if (stack.getItem()==net.minecraft.world.item.Items.DIAMOND) diamonds+=stack.getCount();
                        else {
                            int number=stack.getTag().getInt("probe");
                            check(number>=56 && number<=107 && stack.getCount()==64 && seen.add(number),"IPN changed stack");
                        }
                    }
                    System.out.println("V30 IPN moved="+moved+" tagged="+seen.size()+" diamonds="+diamonds);
                    check(moved>0 && seen.size()==52 && diamonds==24, "IPN inventory");
                    press(c);
                }
                case 23 -> {
                    check(menu.getSlot(0).getItem().getTag().getInt("probe")==108, "IPN page 3");
                    System.out.println("V30 PASS IPN bulk transfer page isolation");
                    gui.onClose();
                    System.out.println("V30 COMPLETE");
                    c.stop();
                }
            }
            state++;
        } catch (Throwable t) {
            t.printStackTrace();
            System.out.println("V30 FAIL");
            c.stop();
        }
    }

    private static void click(net.minecraft.client.gui.screens.Screen gui, int x, int y) {
        gui.mouseClicked(x, y, 0);
        gui.mouseReleased(x, y, 0);
    }
}
