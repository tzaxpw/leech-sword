package portprobe;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.InputConstants;
import com.yuheng.leech.handler.*;
import com.yuheng.leech.core.LeechRules;
import com.yuheng.leech.item.LeechSwordItem;
import com.yuheng.leech.storage.LeechStorageState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.common.*;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.UUID;

// A standalone test mod, run only in a separate, disposable test instance.
@Mod("portprobe")
public final class Verify {
    private int step, frames, timer;
    private double initialY;
    private volatile boolean ok, fail;
    private TestPlayer tester;
    private int revived;
    public Verify(){
        MinecraftForge.EVENT_BUS.addListener(this::tick);
        MinecraftForge.EVENT_BUS.addListener(this::server);
    }
    static final class TestPlayer extends FakePlayer {
        TestPlayer(ServerLevel lvl,UUID id){super(lvl,new GameProfile(id,"TestDummy"));}
        @Override public boolean isInvulnerableTo(DamageSource s){return false;}
    }
    static void eq(double a,double b){ if(!(Math.abs(a-b)<.0001))throw new AssertionError(a+" expected "+b); }
    static void yes(boolean test){if(!test)throw new AssertionError("condition");}
    static void pass(String s){ System.out.println("V26-PROBE PASS "+s); }
    void failure(Throwable e){System.err.println("V26-PROBE FAILED step="+step);e.printStackTrace();fail=true;}

    public void tick(TickEvent.ClientTickEvent e) {
        if(e.phase!=TickEvent.Phase.END)return;
        var c=Minecraft.getInstance();
        if (fail) {c.stop(); return;}
        if (++timer%50==1)System.out.println("CHECK SCREEN="+c.screen+" overlay="+c.getOverlay()+" step="+step);
        try{
            if(step==0 && c.getOverlay()==null && (c.screen instanceof TitleScreen
                    || c.screen instanceof net.minecraft.client.gui.screens.AccessibilityOnboardingScreen)) {
                step=1;
                pass("client startup");
                var name="LeechCheck"+System.currentTimeMillis();
                var settings=new LevelSettings(name,GameType.SURVIVAL,false,Difficulty.NORMAL,true,
                        new GameRules(),WorldDataConfiguration.DEFAULT);
                c.createWorldOpenFlows().createFreshLevel(name,settings,new WorldOptions(1L,false,false),
                        r->r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions());
                return;
            }
            if(c.player==null || c.level==null)return;
            if(++frames>750)throw new AssertionError("client timeout "+step+" "+c.screen);
            if(step==1 && c.screen==null) {
                step=2;
                KeyMapping.click(InputConstants.Type.KEYSYM.getOrCreate(78));
            } else if(step==2 && LeechSwordItem.isLeechSwordMainHand(c.player) && c.player.getMaxHealth()==40){
                pass("N summon and health sync");
                step=3;
                KeyMapping.click(InputConstants.Type.KEYSYM.getOrCreate(71));
            } else if(step==3 && c.player.containerMenu instanceof ChestMenu menu) {
                eq(menu.getRowCount(),6);pass("G 54 slots");step=4;
                c.player.closeContainer();
            } else if(step==4 && c.screen==null && c.player.onGround()) {
                eq(c.player.getAttributeValue(ForgeMod.ENTITY_REACH.get()),4);
                eq(c.player.getAttributeValue(ForgeMod.BLOCK_REACH.get()),5.5);
                pass("actual client reach");
                initialY=c.player.getY();
                c.options.keyJump.setDown(true);
                c.options.keyUp.setDown(true);
                c.options.keyUse.setDown(true);
                step=5;
            } else if(step==5 && c.player.getY()>initialY+3.0) {
                yes(c.player.isUsingItem());
                yes(c.player.input.forwardImpulse>.9);
                c.options.keyJump.setDown(false);
                c.options.keyUp.setDown(false);
                c.options.keyUse.setDown(false);
                pass("client continuous ascent and no blocking slowdown");
                step=6;
            } else if(step==6 && ok) {
                step=7; pass("FINISHED");
                c.stop();
            }
        }catch(Throwable ex){failure(ex);}
    }

    public void server(TickEvent.ServerTickEvent e) {
        if(e.phase!=TickEvent.Phase.END||fail||ok)return;
        var s=e.getServer();
        if(s.getPlayerList().getPlayers().isEmpty())return;
        try {
            if (tester==null){
                tester=new TestPlayer(s.overworld(),UUID.randomUUID());
                check(tester,s.overworld());
                revived=s.getTickCount();
            } else {
                var delta=s.getTickCount()-revived;
                if(delta<100){yes(LeechReviveHandler.isProtected(tester));return;}
                eq(delta,100);yes(!LeechReviveHandler.isProtected(tester));
                var state=LeechStorageState.get(s);
                eq(state.getReviveCooldownTicks(tester.getUUID()),3600);
                eq(state.tickReviveCooldown(tester.getUUID()),3599);
                yes(!LeechReviveHandler.tryRevive(tester));
                state.getInventory(tester.getUUID()).set(53, new ItemStack(Items.DIAMOND,3));
                var copy=LeechStorageState.fromNbt(((net.minecraft.world.level.saveddata.SavedData)state).save(new CompoundTag()));
                eq(copy.getReviveCooldownTicks(tester.getUUID()),3599);
                eq(copy.getInventory(tester.getUUID()).get(53).getCount(),3);
                yes(copy.getInventory(UUID.randomUUID()).get(53).isEmpty());
                pass("100 tick immunity; shared cooldown, offline pause and storage NBT");
                ok=true;
            }
        }catch(Throwable ex){failure(ex);}
    }

    void check(TestPlayer p, ServerLevel w){
        eq(LeechRules.healing(25),1);
        eq(LeechRules.healing(120),3);
        eq(LeechRules.trueDamage(20,20),6);
        eq(LeechRules.trueDamage(120,20),18);
        eq(LeechRules.trueDamage(120,1000),25);
        pass("V26 heal and all three true-damage branches");
        var hp=p.getAttribute(Attributes.MAX_HEALTH);
        hp.setBaseValue(15); p.setHealth(9);
        var sword=LeechSwordItem.createDefaultStack();
        p.getInventory().setItem(20,sword.copy());
        LeechInventoryHealthHandler.updatePlayer(p);eq(p.getMaxHealth(),40);eq(p.getHealth(),9);
        p.setAbsorptionAmount(8);eq(p.getMaxHealth(),40);p.setAbsorptionAmount(0);
        p.setItemInHand(InteractionHand.MAIN_HAND,sword);
        LeechInventoryHealthHandler.updatePlayer(p);eq(p.getMaxHealth(),40);
        hp.setBaseValue(30);eq(p.getMaxHealth(),60);
        p.addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST,200,1));eq(p.getMaxHealth(),76);
        p.removeEffect(MobEffects.HEALTH_BOOST);eq(p.getMaxHealth(),60);
        p.setHealth(52);var n=new CompoundTag();p.addAdditionalSaveData(n);
        var loaded=new TestPlayer(w,p.getUUID());loaded.readAdditionalSaveData(n);
        eq(loaded.getMaxHealth(),60);eq(loaded.getHealth(),52);
        p.getInventory().clearContent();LeechInventoryHealthHandler.updatePlayer(p);eq(p.getMaxHealth(),30);eq(p.getHealth(),30);
        for(int i=0;i<20;i++){
            p.setItemInHand(InteractionHand.MAIN_HAND,sword); LeechInventoryHealthHandler.updatePlayer(p);
            eq(p.getHealth(),30);eq(p.getMaxHealth(),60);
            p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);LeechInventoryHealthHandler.updatePlayer(p);eq(p.getMaxHealth(),30);
        }
        pass("floor, double, effects, save/load, no switch healing");
        p.setItemInHand(InteractionHand.MAIN_HAND,sword);
        var mods=sword.getAttributeModifiers(EquipmentSlot.MAINHAND);
        var range=p.getAttribute(ForgeMod.ENTITY_REACH.get());
        range.addTransientModifier(new AttributeModifier("other",.75,AttributeModifier.Operation.ADDITION));
        p.getAttributes().addTransientAttributeModifiers(mods);
        eq(range.getValue(),4.75);eq(p.getAttributeValue(ForgeMod.BLOCK_REACH.get()),5.5);
        eq(p.getAttributeValue(Attributes.ATTACK_DAMAGE),11);eq(p.getAttributeValue(Attributes.ATTACK_SPEED),103);
        eq(p.getAttributeValue(Attributes.MOVEMENT_SPEED),.16);
        pass("reach stacking and combat/movement modifiers");
        p.fallDistance=10;
        for(var effect:new MobEffect[]{MobEffects.MOVEMENT_SLOWDOWN,MobEffects.CONFUSION,MobEffects.DARKNESS,MobEffects.BLINDNESS,
                MobEffects.SLOW_FALLING,MobEffects.DIG_SLOWDOWN,MobEffects.UNLUCK,MobEffects.WEAKNESS,MobEffects.LEVITATION})
            p.addEffect(new MobEffectInstance(effect,120));
        sword.use(w,p,InteractionHand.MAIN_HAND);eq(p.getHealth(),31.5);eq(p.getActiveEffects().size(),0);eq(p.fallDistance,0);
        yes(p.isUsingItem());yes(!sword.canPerformAction(ToolActions.SHIELD_BLOCK));yes(!p.isBlocking());
        eq(Blocks.COBWEB.defaultBlockState().getDestroyProgress(p,w,BlockPos.ZERO),.5);
        eq(sword.getDestroySpeed(Blocks.STONE.defaultBlockState()),8);
        yes(sword.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()));
        pass("right click, 9 cleanses, cobweb, mining, no shield");
        var mob=EntityType.ZOMBIE.create(w);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
        mob.setHealth(400);mob.invulnerableTime=20;
        sword.getItem().hurtEnemy(sword,mob,p);
        eq(mob.getHealth(),390);eq(mob.invulnerableTime,20);
        eq(mob.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getAmplifier(),1);
        eq(mob.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getDuration(),120);
        p.setDeltaMovement(.3,-.1,.25);
        LeechPlayer.applyAirJump(p);eq(p.getDeltaMovement().y,.3337786666666667);eq(p.getDeltaMovement().x,.3);eq(p.getDeltaMovement().z,.25);
        pass("true damage, i-frames, slowness II and air jump");
        p.hurt(p.damageSources().genericKill(),10);eq(p.getHealth(),28);
        p.kill();eq(p.getHealth(),60);yes(LeechReviveHandler.isProtected(p));
        p.kill();p.hurt(p.damageSources().fellOutOfWorld(),99);eq(p.getHealth(),60);
        yes(!sword.isEmpty());
        pass("65% block, lethal revival, kill and void protection");
    }
}

