package com.example.seeinvisible;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

@Mod(value = SeeInvisible.MOD_ID, dist = Dist.CLIENT)
public class SeeInvisible {
    public static final String MOD_ID = "seeinvisible";

    private final KeyMapping toggleKey = new KeyMapping(
            "key.seeinvisible.toggle",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_I,
            "key.categories.seeinvisible");

    private boolean enabled = false;
    /** Entities that we made glow ourselves (so we can undo it later). */
    private final Set<Entity> marked = new HashSet<>();

    public SeeInvisible(IEventBus modBus) {
        modBus.addListener(this::registerKeys);
        NeoForge.EVENT_BUS.addListener(this::onClientTick);
    }

    private void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(toggleKey);
    }

    private void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();

        while (toggleKey.consumeClick()) {
            enabled = !enabled;
            if (mc.player != null) {
                mc.player.displayClientMessage(
                        Component.translatable(enabled ? "msg.seeinvisible.on" : "msg.seeinvisible.off"), true);
            }
        }

        if (mc.level == null || mc.player == null) {
            marked.clear();
            return;
        }

        // Undo the outline for entities that are no longer invisible, removed, or when the mod is off.
        Iterator<Entity> it = marked.iterator();
        while (it.hasNext()) {
            Entity e = it.next();
            if (!enabled || e.isRemoved() || !e.isInvisible()) {
                if (!e.isRemoved()) e.setGlowingTag(false);
                it.remove();
            }
        }

        if (!enabled) return;

        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == mc.player || !e.isInvisible()) continue;
            // The server can overwrite the flag when it syncs entity data, so we re-apply it every tick.
            if (!e.hasGlowingTag()) {
                e.setGlowingTag(true);
                marked.add(e);
            }
        }
    }
}
