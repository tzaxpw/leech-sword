package testv27;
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
            if (!Boolean.getBoolean("leech.isolatedTest")) return;
            if (++ticks % 100 == 0) System.out.println("PROBE tick="+ticks+" state="+state+" step="+step+" screen="+c.screen);
            if (ticks > 2500) throw new AssertionError("timeout");
            if (state == 0 && c.getOverlay()==null && c.screen instanceof TitleScreen) {
                state = 1;
                c.options.pauseOnLostFocus = false;
                String name = "TestV27" + System.currentTimeMillis();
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
                    System.out.println("PROBE PASS V27");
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
