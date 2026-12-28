package com.yuheng.leech;

import com.yuheng.leech.handler.LeechInventoryHealthHandler;
import com.yuheng.leech.handler.LeechReviveHandler;
import com.yuheng.leech.item.LeechSwordItem;
import com.yuheng.leech.net.LeechPackets;
import com.yuheng.leech.storage.LeechStorageState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(LeechMod.MOD_ID)
public final class LeechMod {
    public static final String MOD_ID = "leech";
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final RegistryObject<LeechSwordItem> LEECH_SWORD = ITEMS.register("leech",
            () -> new LeechSwordItem(new Item.Properties().fireResistant().stacksTo(1)));

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public LeechMod(FMLJavaModLoadingContext context) {
        var bus = context.getModEventBus();
        ITEMS.register(bus);
        bus.addListener(this::creativeTab);
        LeechPackets.register();
        MinecraftForge.EVENT_BUS.addListener(this::serverTick);
    }

    private void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) event.accept(LeechSwordItem.createDefaultStack());
    }

    private void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var server = event.getServer();
        var players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) return;
        var state = LeechStorageState.get(server);
        for (var player : players) {
            LeechInventoryHealthHandler.updatePlayer(player);
            LeechReviveHandler.tick(player, state);
        }
    }
}
