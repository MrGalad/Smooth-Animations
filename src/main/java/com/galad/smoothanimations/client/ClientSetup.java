package com.galad.smoothanimations.client;

import com.galad.smoothanimations.SmoothAnimations;
import com.galad.smoothanimations.anim.AnimationRegistry;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.minecraft.client.Minecraft;

@EventBusSubscriber(
        modid = SmoothAnimations.MOD_ID,
        value = Dist.CLIENT
)
public final class ClientSetup {
    private ClientSetup() {
    }

    @SubscribeEvent
    public static void onAddClientReloadListeners(AddClientReloadListenersEvent event) {
        event.addListener(
                ResourceLocation.fromNamespaceAndPath(SmoothAnimations.MOD_ID, "animations"),
                AnimationRegistry.INSTANCE
        );
        SmoothAnimations.LOGGER.debug("[SmoothAnimations] Registered client animation reload listener.");
    }

    public static void reloadAnimations() {
        Minecraft.getInstance().reloadResourcePacks();
    }
}
