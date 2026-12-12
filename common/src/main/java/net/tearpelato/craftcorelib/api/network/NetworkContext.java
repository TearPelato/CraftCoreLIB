package net.tearpelato.craftcorelib.api.network;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

public interface NetworkContext {

    void enqueue(Runnable task);

    boolean isServer();

    Player player();

   @Nullable ServerPlayer serverPlayer();

    void reply(CustomPacketPayload payload);
}

