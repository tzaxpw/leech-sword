package testv28;
import com.yuheng.leech.item.LeechSwordItem;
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
    private int scenario, frame;
    private volatile int verified = -1;
    private volatile Throwable testError;
    private static final String[] cases = {"old N", "summon", "bag empty", "bag swap", "hotbar empty",
            "hotbar swap", "first slot", "offhand only", "multiple", "first plus others", "full bag"};
    private ItemStack[] expected, original;
    private static ItemStack tagged(int slot) {
        var sword = LeechSwordItem.createDefaultStack();
        sword.getOrCreateTag().putString("V28Probe", "original-" + slot);
        return sword;
    }
    private void setup(net.minecraft.world.entity.player.Player p, int n) {
        var inv = p.getInventory();
        inv.clearContent();
        if (n == 10) {
            for (int j = 0; j < 36; j++) inv.setItem(j, new ItemStack(net.minecraft.world.item.Items.STONE, 64));
        } else if (n == 1 || n == 3 || n == 5 || n == 8) {
            var stack = new ItemStack(net.minecraft.world.item.Items.DIAMOND, 23);
            stack.getOrCreateTag().putLong("Original", 123456789L);
            inv.setItem(0, stack);
        }
        int from = switch (n) {
            case 2 -> 35;
            case 3 -> 9;
            case 4 -> 8;
            case 5 -> 1;
            case 6, 9 -> 0;
            case 8 -> 4;
            default -> -1;
        };
        if (from >= 0) inv.setItem(from, tagged(from));
        if (n == 7 || n == 8 || n == 9) inv.setItem(40, tagged(40));
        if (n == 8 || n == 9) {
            inv.setItem(7, tagged(7));
            inv.setItem(13, tagged(13));
        }
        original = new ItemStack[41];
        for (int j = 0; j < 41; j++) original[j] = inv.getItem(j);
        if (from > 0) java.util.Collections.swap(java.util.Arrays.asList(original), 0, from);
        expected = java.util.Arrays.stream(original).map(ItemStack::copy).toArray(ItemStack[]::new);
        if (n == 1) expected[1] = LeechSwordItem.createDefaultStack();
        inv.setChanged();
    }
    private void validate(net.minecraft.world.entity.player.Player p, int n, boolean serverSide) {
        var inv = p.getInventory();
        for (int j = 0; j < 41; j++) {
            var current = inv.getItem(j);
            check(ItemStack.matches(current, expected[j]), cases[n]+" slot "+j+" server="+serverSide+" got "+current+" expected "+expected[j]);
            if (serverSide && n != 1 && !current.isEmpty()) check(original[j] == current, "stack replaced "+j);
        }
        if (serverSide) {
            var drops = p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    p.getBoundingBox().inflate(6), e -> e.getItem().getItem() instanceof LeechSwordItem);
            check(drops.size() == (n == 10 ? 1 : 0), "unexpected drop count "+drops.size());
            drops.forEach(e -> e.discard());
        }
    }

    private int ticks, state, mode, step;
    private double startY;
    private volatile double serverStart, serverY;
    private volatile boolean serverBlocking;
    private static void check(boolean b, String text) {
        if (!b) throw new AssertionError(text);
    }
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var c = Minecraft.getInstance();
        try {
            if (!Boolean.getBoolean("leech.isolatedV28")) return;
            if (++ticks % 100 == 0) System.out.println("PROBE tick="+ticks+" state="+state+" step="+step+" screen="+c.screen);
            if (ticks > 2500) throw new AssertionError("timeout");
            if (state == 0 && c.getOverlay()==null && c.screen instanceof TitleScreen) {
                state = 1;
                c.options.pauseOnLostFocus = false;
                String name = "TestV28" + System.currentTimeMillis();
                var settings = new LevelSettings(name,GameType.SURVIVAL,false,Difficulty.PEACEFUL,true,new GameRules(),WorldDataConfiguration.DEFAULT);
                c.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(17L,false,false),
                    r -> r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions());
                return;
            }
            var p = c.player;
            if (p == null || c.screen != null || state==0) return;
            var server = c.getSingleplayerServer();
            boolean left = mode==2 || mode==3;
            boolean off = mode==1 || mode==3;
            boolean dual = mode==4;
            boolean none = mode==5;
            var arm = left ? HumanoidArm.LEFT : HumanoidArm.RIGHT;
            var hand = off ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            var id = p.getUUID();
            if (scenario < cases.length) {
                if (testError != null) throw new AssertionError(testError);
                if (!p.onGround()) return;
                int n = scenario;
                if (++frame == 1) {
                    p.getInventory().selected = 2;
                    server.execute(() -> {
                        try { setup(server.getPlayerList().getPlayer(id), n); }
                        catch (Throwable t) { testError=t; }
                    });
                }
                if (frame == 10 || (frame == 14 && n >= 2 && n <= 9)) {
                    KeyMapping.click(com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM.getOrCreate(n == 0 ? 78 : 86));
                }
                if (frame == 20) server.execute(() -> {
                    try {
                        var sp = server.getPlayerList().getPlayer(id);
                        validate(sp, n, true);
                        verified = n;
                    } catch (Throwable t) { testError=t; }
                });
                if (frame >= 24 && verified == n) {
                    validate(p, n, false);
                    check(p.getInventory().selected == 2, "selected slot changed");
                    System.out.println("V28 PASS "+cases[n]+" server + client");
                    frame = 0;
                    if (++scenario == cases.length) {
                        p.getInventory().selected = 0;
                        server.execute(() -> server.getPlayerList().getPlayer(id).getInventory().clearContent());
                    }
                }
                return;
            }

            if (state==1 && p.onGround()) {
                state=2; step=0;
                c.options.mainHand().set(arm);
                p.setMainArm(arm);
                c.options.setCameraType(CameraType.FIRST_PERSON);
                server.execute(() -> {
                    var sp=server.getPlayerList().getPlayer(id);
                    sp.setItemInHand(InteractionHand.MAIN_HAND,off || none ? ItemStack.EMPTY : LeechSwordItem.createDefaultStack());
                    sp.setItemInHand(InteractionHand.OFF_HAND,off || dual ? LeechSwordItem.createDefaultStack() : ItemStack.EMPTY);
                    serverStart=sp.getY(); serverY=serverStart; serverBlocking=false;
                });
                return;
            }
            if (state!=2) return;
            step++;
            if (step==16) {
                check(p.getMainArm()==arm,"arm");
                check(LeechSwordItem.isLeechSwordInEitherHand(p)==!none,"held");
                check(LeechSwordItem.isLeechSwordMainHand(p)==(!off && !none),"main");
                check((p.getOffhandItem().getItem() instanceof LeechSwordItem)==(off || dual),"off");
                c.options.keyUse.setDown(!none);
            }
            if (step==30 || step==42) {
                if (!none) {
                    check(p.isUsingItem() && p.getUsedItemHand()==hand,"blocking");
                    check(p.getUseItem()==p.getItemInHand(hand),"model stack");
                    try (var image = Screenshot.takeScreenshot(c.getMainRenderTarget())) {
                        image.writeToFile(Path.of("case"+mode+"-"+step+".png"));
                    }
                }
                c.options.setCameraType(step==30 ? CameraType.THIRD_PERSON_FRONT : CameraType.FIRST_PERSON);
            }
            if (step==44) {
                startY=p.getY();
                c.options.keyJump.setDown(true);
            }
            if (step>=48 && step<=63) server.execute(() -> {
                var sp=server.getPlayerList().getPlayer(id);
                serverY=Math.max(serverY,sp.getY());
                if (sp.isUsingItem() && sp.getUsedItemHand()==hand) serverBlocking=true;
            });
            if (step==64) {
                double dy=p.getY()-startY;
                double sy=serverY-serverStart;
                System.out.println("PROBE mode="+mode+" arm="+arm+" use="+hand+" dy="+dy+" server="+sy+" block="+serverBlocking+" vy="+p.getDeltaMovement().y);
                check(none ? dy<2 && sy<2 : dy>4 && sy>3 && dy<8 && serverBlocking,"jump/block");
                c.options.keyJump.setDown(false);
                c.options.keyUse.setDown(false);
                state=1;
                if (++mode==6) {
                    System.out.println("PROBE PASS V28");
                    c.stop();
                }
            }
        } catch(Throwable t) {
            System.err.println("PROBE FAIL mode="+mode+" step="+step);
            t.printStackTrace();
            c.stop();
        }
    }
}
