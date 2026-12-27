package com.talent.svc;

import de.maxhenkel.voicechat.gui.VoiceChatScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Talent`s Simple Voice Chat: an add-on for Simple Voice Chat. */
public class TalentVoice implements ClientModInitializer {
    private static Screen allowed;   // an original menu the player asked for

    static void openOriginal() {
        allowed = new VoiceChatScreen();
        Minecraft.getInstance().setScreen(allowed);
    }

    @Override
    public void onInitializeClient() {
        Settings.load();

        // press V as usual: swap in the new menu unless the Normal look is picked
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.screen instanceof VoiceChatScreen && mc.screen != allowed && Theme.current() != Theme.NORMAL) {
                mc.setScreen(new HubScreen());
            }
        });

        // the mouse trail, only in your inventory (survival and creative)
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen) {
                Trail.reset();
                ScreenEvents.afterRender(screen)
                        .register((shown, graphics, mouseX, mouseY, delta) -> Trail.draw(graphics, mouseX, mouseY));
            }
        });

        // on the original menu, add a button that leads to the new one
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (screen instanceof VoiceChatScreen) {
                Screens.getButtons(screen).add(Button.builder(Component.literal("Talent`s Menu"), b -> {
                    allowed = null;
                    mc.setScreen(new HubScreen());
                }).bounds(width / 2 - 50, height / 2 + 44, 100, 20).build());
            }
        });

        // sky extras and your block outline, redrawn every frame
        WorldRenderEvents.END_EXTRACTION.register(context -> {
            SkyFx.draw();
            BlockLook.draw();
        });
        // hide the normal black outline while yours is on
        WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register((context, outline) -> !BlockLook.on());

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("talentsvc", "talking"),
                (graphics, delta) -> Overlay.draw(graphics));
    }
}
