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
package xyz.jpenilla.tabtps.neoforge;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import xyz.jpenilla.tabtps.mod.TabTPSMod;

@Mod("tabtps")
public final class TabTPSNeoForge extends TabTPSMod {
  private final NeoForgePermissions permissions = new NeoForgePermissions(this);
  private boolean clientShutdownRegistered;

  public TabTPSNeoForge(final ModContainer container) {
    super(FMLPaths.CONFIGDIR.get().resolve("tabtps"), container.getModInfo().getOwningFile().getFile().getFilePath());
    final var events = NeoForge.EVENT_BUS;
    events.addListener((RegisterCommandsEvent e) -> this.registerCommands(e.getDispatcher()));
    events.addListener(this.permissions::gather);
    events.addListener((ServerStartedEvent e) -> {
      this.serverStarted(e.getServer());
      if (!e.getServer().isDedicatedServer() && !this.clientShutdownRegistered) {
        this.shutdownWithClient();
        this.clientShutdownRegistered = true;
      }
    });
    events.addListener((ServerStoppedEvent e) -> this.serverStopped(e.getServer()));
    events.addListener((ServerTickEvent.Pre e) -> this.tickStart());
    events.addListener((ServerTickEvent.Post e) -> this.tickEnd(e.getServer()));
    events.addListener((ServerChatEvent e) -> {
      if (this.chat(e.getPlayer(), e.getRawText())) {
        e.setCanceled(true);
      }
    });
    events.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
      if (e.getEntity() instanceof ServerPlayer player) this.playerJoined(player);
    });
    events.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
      if (e.getEntity() instanceof ServerPlayer player) this.playerLeft(player);
    });
    events.addListener((PlayerEvent.PlayerRespawnEvent e) -> {
      if (e.getEntity() instanceof ServerPlayer player) this.playerRespawned(player);
    });
  }

  @Override
  protected String loaderName() {
    return "neoforge";
  }

  @Override
  public boolean hasPermission(final ServerPlayer player, final String permission) {
    return this.permissions.hasPermission(player, permission);
  }
}
