package com.galad.smoothanimations;

import com.galad.smoothanimations.command.AnimCommand;
import com.galad.smoothanimations.network.NetworkHandler;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(SmoothAnimations.MOD_ID)
public class SmoothAnimations {

    public static final String MOD_ID = "smoothanimations";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    public SmoothAnimations(IEventBus modEventBus) {
        NetworkHandler.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);

        LOGGER.info("Smooth Animations initialised.");
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        AnimCommand.register(event.getDispatcher());
    }
}
