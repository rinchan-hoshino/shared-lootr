package dev.rinchan.sharedlootr.client;

import net.minecraft.client.Minecraft;

public final class ClientChunkRefresher {
    private ClientChunkRefresher() {
    }

    public static void refresh() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null) {
            mc.execute(() -> {
                if (mc.levelRenderer != null) {
                    mc.levelRenderer.allChanged();
                }
            });
        }
    }
}
