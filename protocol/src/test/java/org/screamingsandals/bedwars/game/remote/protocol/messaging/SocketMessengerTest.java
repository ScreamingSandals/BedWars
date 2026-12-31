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

import org.junit.jupiter.api.Test;

import java.io.DataInputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SocketMessengerTest {

    @Test
    void stopClosesTheConnectionAndEndsTheReaderThread() throws Exception {
        try (var server = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            var readerThread = new AtomicReference<Thread>();
            var readerStarted = new CountDownLatch(1);
            var messenger = new SocketMessenger(
                    "127.0.0.1",
                    server.getLocalPort(),
                    "test-server",
                    bytes -> { },
                    task -> {
                        var thread = new Thread(() -> {
                            readerStarted.countDown();
                            task.run();
                        }, "socket-messenger-test-reader");
                        thread.setDaemon(true);
                        readerThread.set(thread);
                        thread.start();
                    }
            );

            messenger.startConnection();
            assertTrue(readerStarted.await(5, TimeUnit.SECONDS), "reader task should start");
            var thread = readerThread.get();
            assertNotNull(thread);

            try (Socket peer = server.accept()) {
                peer.setSoTimeout(5000);
                var peerIn = new DataInputStream(peer.getInputStream());
                var handshakeLength = peerIn.readUnsignedShort();
                var handshake = peerIn.readNBytes(handshakeLength);
                assertEquals("test-server", new String(handshake, StandardCharsets.UTF_8));

                assertTrue(thread.isAlive(), "reader thread should be waiting for packets");

                messenger.stop();

                assertEquals(-1, peerIn.read(), "stopping the messenger should close the socket");
                thread.join(5000);
                assertFalse(thread.isAlive(), "reader thread should stop after the socket closes");
            }
        }
    }

    @Test
    void stopIsIdempotentAndSafeBeforeConnecting() throws Exception {
        var messenger = new SocketMessenger(
                "127.0.0.1",
                1,
                "test-server",
                bytes -> { },
                Runnable::run
        );

        messenger.stop();
        messenger.stop();
    }
}
