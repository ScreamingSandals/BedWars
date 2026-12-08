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

package org.screamingsandals.bedwars.utils;

import lombok.experimental.UtilityClass;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.screamingsandals.bedwars.VersionInfo;
import org.screamingsandals.bedwars.commands.BedWarsPermission;
import org.screamingsandals.bedwars.config.MainConfig;
import org.screamingsandals.bedwars.lang.LangKeys;
import org.screamingsandals.lib.Server;
import org.screamingsandals.lib.event.EventManager;
import org.screamingsandals.lib.lang.Message;
import org.screamingsandals.lib.player.Players;
import org.screamingsandals.lib.event.player.PlayerJoinEvent;
import org.screamingsandals.lib.player.Sender;
import org.screamingsandals.lib.utils.annotations.Service;
import org.screamingsandals.lib.utils.annotations.ServiceDependencies;
import org.screamingsandals.lib.utils.annotations.methods.OnPostEnable;
import org.spongepowered.configurate.BasicConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.gson.GsonConfigurationLoader;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

@Service
@ServiceDependencies(dependsOn = {
        MainConfig.class,
        Players.class
})
@UtilityClass
public class UpdateChecker {
    @OnPostEnable
    public void run(MainConfig mainConfig) {
        if (mainConfig.node("update-checker", "console").getBoolean(true) || mainConfig.node("update-checker", "admins").getBoolean(true)) {
            HttpClient.newHttpClient().sendAsync(HttpRequest.newBuilder()
                    .uri(URI.create("https://screamingsandals.org/bedwars-zero-update-checker.php?version=" + VersionInfo.VERSION))
                    .build(), HttpResponse.BodyHandlers.ofInputStream())
                    .thenAccept(inputStreamHttpResponse -> {
                        var loader = GsonConfigurationLoader.builder()
                                .source(() -> new BufferedReader(new InputStreamReader(inputStreamHttpResponse.body())))
                                .build();
                        try {
                            var result = loader.load();

                            if ("ok".equalsIgnoreCase(result.node("status").getString())) {
                                var updateAvailable = result.node("zero_update").getBoolean();
                                var hasAdvisory = result.node("advisory").getBoolean();
                                var isBranchSupported = result.node("branch_support").getBoolean();
                                var warningMessage = result.node("warning_message").getString();
                                if (updateAvailable || hasAdvisory || !isBranchSupported || (warningMessage != null && !warningMessage.isEmpty())) {
                                    if (mainConfig.node("update-checker", "console").getBoolean()) {
                                        var console = Server.getConsoleSender();

                                        sendUpdateInformation(result, updateAvailable, hasAdvisory, isBranchSupported, warningMessage, console);
                                    }
                                    if (mainConfig.node("update-checker", "admins").getBoolean()) {
                                        EventManager.getDefaultEventManager().register(PlayerJoinEvent.class, event -> {
                                            var player = event.player();
                                            if (player.hasPermission(BedWarsPermission.ADMIN_PERMISSION.asPermission())) {
                                                if (mainConfig.node("update-checker", "admins").getBoolean()) {
                                                    sendUpdateInformation(result, updateAvailable, hasAdvisory, isBranchSupported, warningMessage, player);
                                                }
                                            }
                                        });
                                    }
                                }
                            }
                        } catch (ConfigurateException e) {
                            e.printStackTrace();
                        }
                    });
        }
    }

    private static void sendUpdateInformation(@NotNull BasicConfigurationNode result, boolean updateAvailable, boolean hasAdvisory, boolean isBranchSupported, @Nullable String warningMessage, Sender sender) {
        if (!isBranchSupported) {
            Message
                .of(LangKeys.UPDATE_BRANCH_UNSUPPORTED)
                .defaultPrefix()
                .placeholder("branch", VersionInfo.VERSION.replaceFirst("^(\\d+\\.\\d+)\\..*$", "$1.x"))
                .send(sender);
        }

        if (updateAvailable) {
            Message
                    .of(LangKeys.UPDATE_NEW_RELEASE)
                    .defaultPrefix()
                    .placeholder("version", result.node("version").getString())
                    .placeholder("url", result.node("zero_download_url").getString())
                    .send(sender);
            if (hasAdvisory) {
                Message.of(LangKeys.UPDATE_ADVISORY).defaultPrefix().send(sender);
            }
        }

        if (warningMessage != null && !warningMessage.isEmpty()) {
            Message.of(LangKeys.UPDATE_NOTE).joinPlainText(warningMessage).send(sender);
        }
    }
}
