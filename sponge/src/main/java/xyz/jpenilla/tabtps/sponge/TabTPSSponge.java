/*
 * This file is part of TabTPS, licensed under the MIT License.
 *
 * Copyright (c) 2020-2024 Jason Penilla
 * Copyright (c) 2026 MCbabel (Sponge support)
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
package xyz.jpenilla.tabtps.sponge;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Path;
import java.util.function.Consumer;
import javax.inject.Inject;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.api.Server;
import org.spongepowered.api.command.manager.CommandFailedRegistrationException;
import org.spongepowered.api.config.ConfigDir;
import org.spongepowered.api.event.Listener;
import org.spongepowered.api.event.entity.living.player.RespawnPlayerEvent;
import org.spongepowered.api.event.lifecycle.RegisterCommandEvent;
import org.spongepowered.api.event.lifecycle.StartedEngineEvent;
import org.spongepowered.api.event.lifecycle.StoppingEngineEvent;
import org.spongepowered.api.event.message.PlayerChatEvent;
import org.spongepowered.api.event.network.ServerSideConnectionEvent;
import org.spongepowered.api.scheduler.ScheduledTask;
import org.spongepowered.api.scheduler.Task;
import org.spongepowered.api.service.permission.Subject;
import org.spongepowered.api.util.Ticks;
import org.spongepowered.api.util.Tristate;
import org.spongepowered.plugin.PluginContainer;
import org.spongepowered.plugin.builtin.jvm.Plugin;
import xyz.jpenilla.tabtps.mod.TabTPSMod;

@Plugin("tabtps")
public final class TabTPSSponge extends TabTPSMod {
  private final PluginContainer plugin;
  private ScheduledTask sampler;

  @Inject
  public TabTPSSponge(final PluginContainer plugin, final @ConfigDir(sharedRoot = false) Path config) {
    super(config, null);
    this.plugin = plugin;
  }

  @Override
  protected String loaderName() {
    return "sponge";
  }

  @Override
  public boolean hasPermission(final ServerPlayer player, final String permission) {
    final Tristate result = ((Subject) (Object) player).permissionValue(permission);
    return result == Tristate.UNDEFINED ? this.defaultPermission(player) : result.asBoolean();
  }

  @Override
  public void refreshPreview(final ServerPlayer viewer, final SimpleContainer inventory, final int slot, final ItemStack icon) {
    final var menu = viewer.containerMenu;
    viewer.connection.send(new ClientboundContainerSetSlotPacket(menu.containerId, menu.incrementStateId(), slot, icon));
  }

  @Listener
  public void register(final RegisterCommandEvent<LiteralArgumentBuilder> event) throws CommandFailedRegistrationException {
    final CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
    final var manager = this.commandManager();
    manager.registerCommands(dispatcher, this::commandRequirement, context -> {
      final String root = context.getRootNode().getName();
      final String arguments = context.getRange().get(context.getInput());
      final String input = root.startsWith("tabtps:") ? root + " " + arguments : arguments;
      final String command = input.startsWith("tabtps:") ? input.substring("tabtps:".length()) : input;
      manager.commandExecutor().executeCommand(manager.senderMapper().map(context.getSource()), command);
      return 1;
    });
    for (final var root : dispatcher.getRoot().getChildren()) {
      final var builder = LiteralArgumentBuilder.<CommandSourceStack>literal(root.getName())
        .requires(root.getRequirement()).executes(root.getCommand());
      root.getChildren().forEach(builder::then);
      event.register(this.plugin, builder, root.getName());
    }
  }

  @Listener
  public void start(final StartedEngineEvent<Server> event) {
    final MinecraftServer server = (MinecraftServer) (Object) event.engine();
    this.serverStarted(server);
    this.sampler = event.engine().scheduler().submit(Task.builder().plugin(this.plugin)
      .interval(Ticks.single()).execute(() -> {
        final long[] times = server.getTickTimesNanos();
        this.tickStart();
        this.modTickTimeService().recordTick(times[Math.floorMod(server.getTickCount() - 1, times.length)]);
        this.updateMobCaps(server);
      }).build());
  }

  @Listener
  public void stop(final StoppingEngineEvent<Server> event) {
    if (this.sampler != null) {
      this.sampler.cancel();
      this.serverStopped(this.server());
    }
  }

  @Listener
  public void join(final ServerSideConnectionEvent.Join event) {
    this.playerJoined((ServerPlayer) (Object) event.player());
  }

  @Listener
  public void leave(final ServerSideConnectionEvent.Leave event) {
    this.playerLeft((ServerPlayer) (Object) event.player());
  }

  @Listener
  public void respawn(final RespawnPlayerEvent.Post event) {
    this.playerRespawned((ServerPlayer) (Object) event.entity());
  }

  @Listener
  public void onChat(final PlayerChatEvent.Submit event) {
    if (event.player().isEmpty()) {
      return;
    }
    final ServerPlayer player = (ServerPlayer) (Object) event.player().get();
    final Consumer<String> prompt = this.tabTPS().gui().takePrompt(player.getUUID());
    if (prompt == null) {
      return;
    }
    event.setCancelled(true);
    try {
      final var message = PlayerChatEvent.class.getMethod("originalMessage");
      final Class<?> plain = Class.forName(String.join(".", "net", "kyori", "adventure", "text", "serializer", "plain", "PlainTextComponentSerializer"));
      final Object serializer = plain.getMethod("plainText").invoke(null);
      final String input = (String) plain.getMethod("serialize", message.getReturnType()).invoke(serializer, message.invoke(event));
      this.server().execute(() -> prompt.accept(input));
    } catch (final ReflectiveOperationException ex) {
      this.logger().warn("Could not read the Sponge chat input", ex);
    }
  }
}
