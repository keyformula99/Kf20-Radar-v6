package com.kf20.radar;

import com.kf20.radar.command.CommandBwConfig;
import com.kf20.radar.command.CommandStats;
import com.kf20.radar.config.ModConfig;
import com.kf20.radar.core.RadarManager;
import com.kf20.radar.gui.GuiRadarConfig;
import com.kf20.radar.hud.HudRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.common.gameevent.InputEvent.KeyInputEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.input.Keyboard;

/**
 * KF20 Radar - client-side BedWars threat radar for PikaNetwork.
 * Mod is fully client-side; nothing is registered on the server side.
 */
@Mod(modid = KF20Radar.MODID, name = KF20Radar.NAME, version = KF20Radar.VERSION,
        acceptedMinecraftVersions = "[1.8.9]", clientSideOnly = true)
public class KF20Radar {

    public static final String MODID = "kf20radar";
    public static final String NAME = "KF20 Radar";
    public static final String VERSION = "1.0.0";

    public static ModConfig config;
    public static RadarManager radar;
    public static KeyBinding settingsKey;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        config = new ModConfig(event.getSuggestedConfigurationFile());
        config.load();
        radar = new RadarManager(config);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        settingsKey = new KeyBinding("key.kf20radar.settings", Keyboard.KEY_RSHIFT, "key.categories.kf20radar");
        ClientRegistry.registerKeyBinding(settingsKey);

        MinecraftForge.EVENT_BUS.register(radar);
        FMLCommonHandler.instance().bus().register(radar);    
        MinecraftForge.EVENT_BUS.register(new HudRenderer(config, radar));
        FMLCommonHandler.instance().bus().register(this); // key input

        ClientCommandHandler.instance.registerCommand(new CommandBwConfig());
        ClientCommandHandler.instance.registerCommand(new CommandStats());
    }

    @SubscribeEvent
    public void onKeyInput(KeyInputEvent event) {
        if (settingsKey != null && settingsKey.isPressed()) {
            Minecraft.getMinecraft().displayGuiScreen(new GuiRadarConfig());
        }
    }
}
