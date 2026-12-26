/*
 * This file is part of TabTPS, licensed under the MIT License.
 *
 * Copyright (c) 2020-2024 Jason Penilla
 * Copyright (c) 2026 MCbabel (Folia support)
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
package xyz.jpenilla.tabtps.folia.command;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.incendo.cloud.bukkit.data.MultiplePlayerSelector;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.suggestion.SuggestionProvider;
import xyz.jpenilla.tabtps.common.User;
import xyz.jpenilla.tabtps.common.command.Commander;
import xyz.jpenilla.tabtps.common.command.Commands;
import xyz.jpenilla.tabtps.common.command.commands.PingCommand;
import xyz.jpenilla.tabtps.folia.TabTPSFolia;

import static org.incendo.cloud.bukkit.parser.selector.MultiplePlayerSelectorParser.multiplePlayerSelectorParser;
import static org.incendo.cloud.parser.standard.StringParser.stringParser;

public final class FoliaPingCommand extends PingCommand {
  private final TabTPSFolia plugin;

  public FoliaPingCommand(final @NonNull TabTPSFolia plugin, final @NonNull Commands commands) {
    super(plugin.tabTPS(), commands);
    this.plugin = plugin;
  }

  @Override
  public void register() {
    final SuggestionProvider<Commander> suggestions = SuggestionProvider.blockingStrings((ctx, input) -> {
      final List<String> names = new ArrayList<>();
      for (final User<?> user : this.plugin.userService().onlineUsers()) {
        if (this.plugin.canSee(ctx.sender(), user)) {
          names.add(user.name());
        }
      }
      if (this.canUseSelectors(this.plugin.commandSender(ctx.sender()))) {
        names.addAll(java.util.Arrays.asList("@a", "@p", "@r", "@s"));
      }
      return names;
    });
    if (this.plugin.nativeCommands()) {
      this.registerPingTargetsCommand(multiplePlayerSelectorParser(), suggestions, this::onPingTargets);
    } else {
      this.registerPingTargetsCommand(stringParser(), suggestions, this::onBukkitTarget);
    }
  }

  private boolean canUseSelectors(final CommandSender sender) {
    return sender.isOp() || sender.hasPermission("minecraft.command.selector");
  }

  private void onBukkitTarget(final CommandContext<Commander> context) {
    final String name = context.get("target");
    final List<User<?>> players = new ArrayList<>();
    if (name.startsWith("@")) {
      final CommandSender sender = this.plugin.commandSender(context.sender());
      if (this.canUseSelectors(sender)) {
        try {
          for (final Entity entity : this.selectPlayers(sender, name)) {
            if (entity instanceof Player) {
              players.add(this.plugin.userService().user((Player) entity));
            }
          }
        } catch (final IllegalArgumentException ignored) {
        }
      }
    } else {
      final Player player = Bukkit.getPlayerExact(name);
      if (player != null) {
        players.add(this.plugin.userService().user(player));
      }
    }
    this.pingTargets(context.sender(), players, name, context.get("page"));
  }

  private List<? extends Entity> selectPlayers(final CommandSender sender, final String input) {
    try {
      return Bukkit.selectEntities(sender, input);
    } catch (final NoSuchMethodError unavailable) {
      return input.equals("@a") ? new ArrayList<>(Bukkit.getOnlinePlayers()) : java.util.Collections.emptyList();
    } catch (final NoSuchElementException missingParseContext) {
      try {
        final StringReader reader = new StringReader(input);
        final Object parser = Class.forName("net.minecraft.commands.arguments.selector.EntitySelectorParser")
          .getConstructor(StringReader.class, boolean.class).newInstance(reader, true);
        final Object selector = parser.getClass().getMethod("parse").invoke(parser);
        if (reader.canRead()) {
          return java.util.Collections.emptyList();
        }
        final Object source = Class.forName("org.bukkit.craftbukkit.command.VanillaCommandWrapper")
          .getMethod("getListener", CommandSender.class).invoke(null, sender);
        final List<?> players = (List<?>) selector.getClass()
          .getMethod("findPlayers", Class.forName("net.minecraft.commands.CommandSourceStack")).invoke(selector, source);
        final List<Player> selected = new ArrayList<>();
        for (final Object player : players) {
          selected.add((Player) player.getClass().getMethod("getBukkitEntity").invoke(player));
        }
        return selected;
      } catch (final ReflectiveOperationException e) {
        if (!(e instanceof InvocationTargetException && e.getCause() instanceof CommandSyntaxException)) {
          this.plugin.logger().warn("Failed to resolve player selector on Spigot", e);
        }
        return java.util.Collections.emptyList();
      }
    }
  }

  private void onPingTargets(final @NonNull CommandContext<Commander> context) {
    final MultiplePlayerSelector target = context.get("target");
    this.pingTargets(
      context.sender(),
      target.values().stream()
        .map(this.plugin.userService()::user)
        .collect(Collectors.toList()),
      target.inputString(),
      context.get("page")
    );
  }
}
