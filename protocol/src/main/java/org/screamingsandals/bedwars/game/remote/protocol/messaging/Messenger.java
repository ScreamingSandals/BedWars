/*
 * Copyright (C) 2025 ScreamingSandals
 *
 * This file is part of Screaming BedWars.
 *
 * Screaming BedWars is free software: you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Screaming BedWars is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Screaming BedWars. If not, see <https://www.gnu.org/licenses/>.
 */

package org.screamingsandals.bedwars.game.remote.protocol.messaging;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;

public interface Messenger {
    void sendPacket(@NotNull String server, byte @NotNull [] payload) throws IOException;

    /**
     * Ends the lifecycle of this messenger. Implementations that hold sockets or
     * threads must release them here; default implementation does nothing.
     */
    default void stopConnection() throws IOException {
    }

    void broadcastPacket(byte @NotNull [] payload) throws IOException;

    default byte @Nullable [] incomingPacketTransformer(byte @NotNull [] payload) throws IOException {
        return payload;
    }
}
