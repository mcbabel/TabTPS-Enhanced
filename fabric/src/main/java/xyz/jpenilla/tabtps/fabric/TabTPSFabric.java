/*
 * This file is part of TabTPS, licensed under the MIT License.
 *
 * Copyright (c) 2020-2024 Jason Penilla
 * Copyright (c) 2026 MCbabel (Forge and Fabric support)
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package xyz.jpenilla.tabtps.fabric;

import java.lang.reflect.Method;
import java.util.function.Predicate;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.permission.v1.PermissionContext;
import net.fabricmc.fabric.api.permission.v1.PermissionPredicates;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;
import xyz.jpenilla.tabtps.mod.TabTPSMod;

public final class TabTPSFabric extends TabTPSMod implements ModInitializer {
  private final @Nullable Method permissionCheck = permissionCheck();
  private final @Nullable Method customRequirement = customRequirement();

  public TabTPSFabric() {
    super(
      FabricLoader.getInstance().getConfigDir().resolve("tabtps"),
      FabricLoader.getInstance().getModContainer("tabtps").orElseThrow().getOrigin().getPaths().get(0)
    );
  }

  @Override
  public void onInitialize() {
    CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> this.registerCommands(dispatcher));
    ServerLifecycleEvents.SERVER_STARTED.register(this::serverStarted);
    ServerLifecycleEvents.SERVER_STOPPED.register(this::serverStopped);
    ServerTickEvents.START_SERVER_TICK.register(server -> this.tickStart());
    ServerTickEvents.END_SERVER_TICK.register(this::tickEnd);
    ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
      final ServerPlayer player = handler.getPlayer();
      server.schedule(server.wrapRunnable(() -> {
        if (server.getPlayerList().getPlayer(player.getUUID()) == player) {
          this.playerJoined(player);
        }
      }));
    });
    ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> this.playerLeft(handler.getPlayer()));
    ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> this.playerRespawned(newPlayer));
    ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, params) -> !this.chat(sender, message.signedContent()));

    if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
      this.shutdownWithClient();
    }
    if (FabricLoader.getInstance().isModLoaded("placeholder-api")) {
      TextPlaceholdersHook.register(this);
    }
  }

  @Override
  protected @NonNull String loaderName() {
    return "fabric";
  }

  @Override
  public boolean hasPermission(final @NonNull ServerPlayer player, final @NonNull String permission) {
    if (permission.isEmpty()) {
      return true;
    }
    final boolean fallback = this.defaultPermission(player);
    if (this.permissionCheck != null) {
      try {
        return (boolean) this.permissionCheck.invoke(null, player, permission, fallback);
      } catch (final ReflectiveOperationException | RuntimeException ignored) {
      }
    }
    return fallback;
  }

  @Override
  @SuppressWarnings("unchecked")
  protected @NonNull Predicate<CommandSourceStack> commandRequirement(final @NonNull Predicate<CommandSourceStack> requirement) {
    if (this.customRequirement == null) {
      return requirement;
    }
    final Predicate<PermissionContext> check = context -> {
      CommandSourceStack source = context.orElse(PermissionContext.COMMAND_SOURCE_STACK, null);
      if (source == null && context.orElse(PermissionContext.ENTITY, null) instanceof ServerPlayer player) {
        source = player.createCommandSourceStack();
      }
      return source != null && requirement.test(source);
    };
    try {
      return (Predicate<CommandSourceStack>) this.customRequirement.invoke(null, check, false);
    } catch (final ReflectiveOperationException e) {
      throw new IllegalStateException("Could not wrap a TabTPS command permission check", e);
    }
  }

  private static @Nullable Method customRequirement() {
    try {
      return PermissionPredicates.class.getMethod("custom", Predicate.class, boolean.class);
    } catch (final NoSuchMethodException e) {
      return null;
    }
  }

  private static @Nullable Method permissionCheck() {
    try {
      return Class.forName("me.lucko.fabric.api.permissions.v0.Permissions").getMethod("check", Entity.class, String.class, boolean.class);
    } catch (final ReflectiveOperationException | LinkageError e) {
      return null;
    }
  }
}
