/*
 * This file is part of TabTPS, licensed under the MIT License.
 *
 * Copyright (c) 2020-2024 Jason Penilla
 * Copyright (c) 2026 MCbabel (Forge support)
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
package xyz.jpenilla.tabtps.forge;

import java.util.function.Predicate;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.server.permission.events.PermissionGatherEvent;
import org.checkerframework.checker.nullness.qual.NonNull;
import xyz.jpenilla.tabtps.forge.service.ForgePermissions;
import xyz.jpenilla.tabtps.mod.TabTPSMod;

@Mod("tabtps")
public final class TabTPSForge extends TabTPSMod {
  private final ForgePermissions permissions = new ForgePermissions(this);

  public TabTPSForge(final FMLJavaModLoadingContext context) {
    super(FMLPaths.CONFIGDIR.get().resolve("tabtps"), context.getContainer().getModInfo().getOwningFile().getFile().getFilePath());

    RegisterCommandsEvent.BUS.addListener(event -> this.registerCommands(event.getDispatcher()));
    PermissionGatherEvent.Nodes.BUS.addListener(this.permissions::gather);
    ServerStartedEvent.BUS.addListener(event -> this.serverStarted(event.getServer()));
    ServerStoppedEvent.BUS.addListener(event -> this.serverStopped(event.getServer()));
    TickEvent.ServerTickEvent.Pre.BUS.addListener(event -> this.tickStart());
    TickEvent.ServerTickEvent.Post.BUS.addListener(event -> this.tickEnd(event.server()));
    ServerChatEvent.BUS.addListener(this::onChat);
    PlayerEvent.PlayerLoggedInEvent.BUS.addListener(event -> {
      if (event.getEntity() instanceof ServerPlayer player) {
        this.playerJoined(player);
      }
    });
    PlayerEvent.PlayerLoggedOutEvent.BUS.addListener(event -> {
      if (event.getEntity() instanceof ServerPlayer player) {
        this.playerLeft(player);
      }
    });
    PlayerEvent.PlayerRespawnEvent.BUS.addListener(event -> {
      if (event.getEntity() instanceof ServerPlayer player) {
        this.playerRespawned(player);
      }
    });

    if (FMLEnvironment.dist == Dist.CLIENT) {
      this.shutdownWithClient();
    }
  }

  private boolean onChat(final ServerChatEvent event) {
    return this.chat(event.getPlayer(), event.getRawText());
  }

  @Override
  protected @NonNull String loaderName() {
    return "forge";
  }

  @Override
  protected @NonNull Predicate<CommandSourceStack> commandRequirement(final @NonNull Predicate<CommandSourceStack> requirement) {
    return Commands.hasPermission(PermissionCheck.AlwaysPass.INSTANCE);
  }

  @Override
  public boolean hasPermission(final @NonNull ServerPlayer player, final @NonNull String permission) {
    return this.permissions.hasPermission(player, permission);
  }
}
