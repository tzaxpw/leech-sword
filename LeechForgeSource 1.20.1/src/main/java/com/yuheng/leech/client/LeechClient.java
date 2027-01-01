package com.yuheng.leech.client;

import com.yuheng.leech.LeechMod;
import com.yuheng.leech.handler.LeechPlayer;
import com.yuheng.leech.item.LeechSwordItem;
import com.yuheng.leech.net.LeechPackets;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = LeechMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class LeechClient {
    private static final KeyMapping SUMMON = new KeyMapping("key.leech.summon_sword", GLFW.GLFW_KEY_V, "category.leech");
    private static final KeyMapping STORAGE = new KeyMapping("key.leech.open_storage", GLFW.GLFW_KEY_G, "category.leech");

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent event) {
        event.register(SUMMON);
        event.register(STORAGE);
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemProperties.register(LeechMod.LEECH_SWORD.get(), LeechMod.id("blocking"),
                    (stack, world, entity, seed) -> entity != null && entity.isUsingItem()
                            && entity.getUseItem() == stack ? 1.0F : 0.0F);
            LeechPackets.onJumpConfirmed(() -> {
                var client = Minecraft.getInstance();
                if (canAirJump(client)) LeechPlayer.applyAirJump(client.player);
            });
            MinecraftForge.EVENT_BUS.addListener(LeechClient::tick);
            MinecraftForge.EVENT_BUS.addListener(StorageButtons::init);
        });
    }

    private static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var client = Minecraft.getInstance();
        if (client.player == null || client.level == null || client.screen != null) return;
        while (SUMMON.consumeClick()) LeechPackets.send(LeechPackets.Request.SUMMON_SWORD);
        while (STORAGE.consumeClick()) LeechPackets.send(LeechPackets.Request.OPEN_STORAGE);
        if (canAirJump(client)) {
            LeechPlayer.applyAirJump(client.player);
            LeechPackets.send(LeechPackets.Request.AIR_JUMP);
        }
    }

    private static boolean canAirJump(Minecraft client) {
        return client.player != null && client.level != null && client.screen == null
                && client.options.keyJump.isDown() && !client.player.onGround()
                && LeechSwordItem.isLeechSwordInEitherHand(client.player);
    }
}
