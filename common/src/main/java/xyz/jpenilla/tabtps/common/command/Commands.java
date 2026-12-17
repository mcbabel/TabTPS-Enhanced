/*
 * This file is part of TabTPS, licensed under the MIT License.
 *
 * Copyright (c) 2020-2024 Jason Penilla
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
package xyz.jpenilla.tabtps.common.command;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.incendo.cloud.Command;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.component.CommandComponent;
import xyz.jpenilla.tabtps.common.TabTPS;

public final class Commands {
  private final Set<String> disabled = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
  private final CommandManager<Commander> commandManager;

  public Commands(final @NonNull TabTPS tabTPS, final @NonNull CommandManager<Commander> commandManager) {
    for (final String entry : tabTPS.configManager().pluginSettings().disabledCommands()) {
      this.disabled.add(entry.trim());
    }
    this.commandManager = commandManager;
    new ExceptionHandler(tabTPS).apply(commandManager);
  }

  public @NonNull CommandManager<Commander> commandManager() {
    return this.commandManager;
  }

  public void registerSubcommand(final @NonNull Function<Command.Builder<Commander>, Command.Builder<? extends Commander>> modifier) {
    this.register(modifier.apply(this.rootBuilder()));
  }

  public Command.@NonNull Builder<Commander> rootBuilder() {
    return this.commandManager.commandBuilder("tabtps");
  }

  public boolean enabled(final @NonNull String name) {
    return !this.disabled.contains(name);
  }

  public Command.@NonNull Builder<Commander> withAliases(final @NonNull String name, final String... aliases) {
    return this.commandManager.commandBuilder(name, Arrays.stream(aliases).filter(this::enabled).toArray(String[]::new));
  }

  public void register(final Command.@NonNull Builder<? extends Commander> builder) {
    final Command<? extends Commander> command = builder.build();
    final List<? extends CommandComponent<?>> components = command.components();
    final String name = components.get(0).name();
    if (this.enabled(name) && (!name.equals("tabtps") || components.size() == 1 || this.enabled(components.get(1).name()))) {
      this.commandManager.command(command);
    }
  }
}
