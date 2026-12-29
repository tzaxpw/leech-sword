package testv28;
import com.yuheng.leech.item.LeechSwordItem;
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
    private int scenario, frame;
    private volatile int verified = -1;
    private volatile Throwable testError;
    private static final String[] cases = {"old N", "summon", "bag empty", "bag swap", "hotbar empty",
            "hotbar swap", "first slot", "offhand only", "multiple", "first plus others", "full bag"};
    private ItemStack[] expected, original;
    private static ItemStack tagged(int slot) {
        var sword = LeechSwordItem.createDefaultStack();
        sword.getOrCreateNbt().putString("V28Probe", "original-" + slot);
        return sword;
    }
    private void setup(net.minecraft.entity.player.PlayerEntity p, int n) {
        var inv = p.getInventory();
        inv.clear();
        if (n == 10) {
            for (int j = 0; j < 36; j++) inv.setStack(j, new ItemStack(net.minecraft.item.Items.STONE, 64));
        } else if (n == 1 || n == 3 || n == 5 || n == 8) {
            var stack = new ItemStack(net.minecraft.item.Items.DIAMOND, 23);
            stack.getOrCreateNbt().putLong("Original", 123456789L);
            inv.setStack(0, stack);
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
        if (from >= 0) inv.setStack(from, tagged(from));
        if (n == 7 || n == 8 || n == 9) inv.setStack(40, tagged(40));
        if (n == 8 || n == 9) {
            inv.setStack(7, tagged(7));
            inv.setStack(13, tagged(13));
        }
        original = new ItemStack[41];
        for (int j = 0; j < 41; j++) original[j] = inv.getStack(j);
        if (from > 0) java.util.Collections.swap(java.util.Arrays.asList(original), 0, from);
        expected = java.util.Arrays.stream(original).map(ItemStack::copy).toArray(ItemStack[]::new);
        if (n == 1) expected[1] = LeechSwordItem.createDefaultStack();
        inv.markDirty();
    }
    private void validate(net.minecraft.entity.player.PlayerEntity p, int n, boolean serverSide) {
        var inv = p.getInventory();
        for (int j = 0; j < 41; j++) {
            var current = inv.getStack(j);
            check(ItemStack.areEqual(current, expected[j]), cases[n]+" slot "+j+" server="+serverSide+" got "+current+" expected "+expected[j]);
            if (serverSide && n != 1 && !current.isEmpty()) check(original[j] == current, "stack replaced "+j);
        }
        if (serverSide) {
            var drops = p.getWorld().getEntitiesByClass(net.minecraft.entity.ItemEntity.class,
                    p.getBoundingBox().expand(6), e -> e.getStack().getItem() instanceof LeechSwordItem);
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
    public void tick(MinecraftClient c) {
        try {
            if (!Boolean.getBoolean("leech.isolatedV28")) return;
            if (++ticks % 100 == 0) System.out.println("PROBE tick="+ticks+" state="+state+" step="+step+" screen="+c.currentScreen);
            if (ticks > 2500) throw new AssertionError("timeout");
            if (state == 0 && c.getOverlay()==null && c.currentScreen instanceof TitleScreen) {
                state = 1;
                c.options.pauseOnLostFocus = false;
                String name = "TestV28" + System.currentTimeMillis();
                var settings = new LevelInfo(name,GameMode.SURVIVAL,false,Difficulty.PEACEFUL,true,new GameRules(),DataConfiguration.SAFE_MODE);
                c.createIntegratedServerLoader().createAndStart(name, settings, new GeneratorOptions(17L,false,false),
                    r -> r.get(RegistryKeys.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createDimensionsRegistryHolder(), c.currentScreen);
                return;
            }
            var p = c.player;
            if (p == null || c.currentScreen != null || state==0) return;
            var server = c.getServer();
            boolean left = mode==2 || mode==3;
            boolean off = mode==1 || mode==3;
            boolean dual = mode==4;
            boolean none = mode==5;
            var arm = left ? Arm.LEFT : Arm.RIGHT;
            var hand = off ? Hand.OFF_HAND : Hand.MAIN_HAND;
            var id = p.getUuid();
            if (scenario < cases.length) {
                if (testError != null) throw new AssertionError(testError);
                if (!p.isOnGround()) return;
                int n = scenario;
                if (++frame == 1) {
                    p.getInventory().selectedSlot = 2;
                    server.execute(() -> {
                        try { setup(server.getPlayerManager().getPlayer(id), n); }
                        catch (Throwable t) { testError=t; }
                    });
                }
                if (frame == 10 || (frame == 14 && n >= 2 && n <= 9)) {
                    net.minecraft.client.option.KeyBinding.onKeyPressed(net.minecraft.client.util.InputUtil.fromKeyCode(n == 0 ? 78 : 86, 0));
                }
                if (frame == 20) server.execute(() -> {
                    try {
                        var sp = server.getPlayerManager().getPlayer(id);
                        validate(sp, n, true);
                        verified = n;
                    } catch (Throwable t) { testError=t; }
                });
                if (frame >= 24 && verified == n) {
                    validate(p, n, false);
                    check(p.getInventory().selectedSlot == 2, "selected slot changed");
                    System.out.println("V28 PASS "+cases[n]+" server + client");
                    frame = 0;
                    if (++scenario == cases.length) {
                        p.getInventory().selectedSlot = 0;
                        server.execute(() -> server.getPlayerManager().getPlayer(id).getInventory().clear());
                    }
                }
                return;
            }

            if (state==1 && p.isOnGround()) {
                state=2; step=0;
                c.options.getMainArm().setValue(arm);
                p.setMainArm(arm);
                c.options.setPerspective(Perspective.FIRST_PERSON);
                server.execute(() -> {
                    var sp=server.getPlayerManager().getPlayer(id);
                    sp.setStackInHand(Hand.MAIN_HAND,off || none ? ItemStack.EMPTY : LeechSwordItem.createDefaultStack());
                    sp.setStackInHand(Hand.OFF_HAND,off || dual ? LeechSwordItem.createDefaultStack() : ItemStack.EMPTY);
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
                check((p.getOffHandStack().getItem() instanceof LeechSwordItem)==(off || dual),"off");
                c.options.useKey.setPressed(!none);
            }
            if (step==30 || step==42) {
                if (!none) {
                    check(p.isUsingItem() && p.getActiveHand()==hand,"blocking");
                    check(p.getActiveItem()==p.getStackInHand(hand),"model stack");
                    try (var image = ScreenshotRecorder.takeScreenshot(c.getFramebuffer())) {
                        image.writeTo(Path.of("case"+mode+"-"+step+".png"));
                    }
                }
                c.options.setPerspective(step==30 ? Perspective.THIRD_PERSON_FRONT : Perspective.FIRST_PERSON);
            }
            if (step==44) {
                startY=p.getY();
                c.options.jumpKey.setPressed(true);
            }
            if (step>=48 && step<=63) server.execute(() -> {
                var sp=server.getPlayerManager().getPlayer(id);
                serverY=Math.max(serverY,sp.getY());
                if (sp.isUsingItem() && sp.getActiveHand()==hand) serverBlocking=true;
            });
            if (step==64) {
                double dy=p.getY()-startY;
                double sy=serverY-serverStart;
                System.out.println("PROBE mode="+mode+" arm="+arm+" use="+hand+" dy="+dy+" server="+sy+" block="+serverBlocking+" vy="+p.getVelocity().y);
                check(none ? dy<2 && sy<2 : dy>4 && sy>3 && dy<8 && serverBlocking,"jump/block");
                c.options.jumpKey.setPressed(false);
                c.options.useKey.setPressed(false);
                state=1;
                if (++mode==6) {
                    System.out.println("PROBE PASS V28");
                    c.scheduleStop();
                }
            }
        } catch(Throwable t) {
            System.err.println("PROBE FAIL mode="+mode+" step="+step);
            t.printStackTrace();
            c.scheduleStop();
        }
    }
}
