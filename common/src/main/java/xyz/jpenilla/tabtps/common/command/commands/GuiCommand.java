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
package xyz.jpenilla.tabtps.common.command.commands;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.incendo.cloud.Command;
import org.incendo.cloud.permission.PredicatePermission;
import xyz.jpenilla.tabtps.common.Messages;
import xyz.jpenilla.tabtps.common.TabTPS;
import xyz.jpenilla.tabtps.common.User;
import xyz.jpenilla.tabtps.common.command.Commander;
import xyz.jpenilla.tabtps.common.command.Commands;
import xyz.jpenilla.tabtps.common.command.TabTPSCommand;
import xyz.jpenilla.tabtps.common.gui.GuiService;
import xyz.jpenilla.tabtps.common.util.Constants;

import static org.incendo.cloud.minecraft.extras.RichDescription.richDescription;
import static org.incendo.cloud.parser.standard.StringParser.greedyStringParser;
import static org.incendo.cloud.parser.standard.StringParser.stringParser;

public final class GuiCommand extends TabTPSCommand {
  private final GuiService gui;

  public GuiCommand(final @NonNull TabTPS tabTPS, final @NonNull Commands commands) {
    super(tabTPS, commands);
    this.gui = tabTPS.gui();
  }

  @Override
  public void register() {
    final boolean guiEnabled = this.commands.enabled("gui");
    final boolean helpEnabled = this.commands.enabled("help");
    if (!guiEnabled && !helpEnabled) {
      return;
    }
    this.commands.register(this.commands.rootBuilder()
      .commandDescription(richDescription(guiEnabled ? Messages.COMMAND_GUI_DESCRIPTION.plain() : Messages.COMMAND_HELP_DESCRIPTION.plain()))
      .handler(ctx -> {
        if (guiEnabled && ctx.sender() instanceof User && ctx.sender().hasPermission(Constants.PERMISSION_COMMAND_GUI)) {
          this.gui.open((User<?>) ctx.sender(), "main");
        } else if (helpEnabled) {
          this.commands.commandManager().commandExecutor().executeCommand(ctx.sender(), "tabtps help");
        }
      }));

    final Command.Builder<Commander> root = this.commands.rootBuilder().literal("gui")
      .permission(Constants.PERMISSION_COMMAND_GUI);

    this.commands.register(root
      .senderType(User.TYPE)
      .commandDescription(richDescription(Messages.COMMAND_GUI_DESCRIPTION.plain()))
      .handler(ctx -> this.gui.open(ctx.sender(), "main")));

    this.commands.register(root.literal("open")
      .required("page", stringParser())
      .senderType(User.TYPE)
      .commandDescription(richDescription(Messages.COMMAND_GUI_DESCRIPTION.plain()))
      .handler(ctx -> this.gui.open(ctx.sender(), ctx.<String>get("page"))));

    this.commands.register(root.literal("apply")
      .required("page", stringParser())
      .required("values", greedyStringParser())
      .senderType(User.TYPE)
      .commandDescription(richDescription(Messages.COMMAND_GUI_DESCRIPTION.plain()))
      .handler(ctx -> this.gui.apply(ctx.sender(), ctx.<String>get("page"), ctx.<String>get("values"))));

    this.commands.register(root.literal("reload")
      .permission(PredicatePermission.<Commander>of(sender -> sender.hasPermission(Constants.PERMISSION_COMMAND_GUI) && sender.hasPermission(Constants.PERMISSION_COMMAND_RELOAD)))
      .senderType(User.TYPE)
      .commandDescription(richDescription(Messages.COMMAND_GUI_DESCRIPTION.plain()))
      .handler(ctx -> this.gui.reload(ctx.sender())));

    this.commands.register(root.literal("self")
      .required("display", stringParser())
      .senderType(User.TYPE)
      .commandDescription(richDescription(Messages.COMMAND_GUI_DESCRIPTION.plain()))
      .handler(ctx -> this.gui.toggleOwn(ctx.sender(), ctx.<String>get("display"))));
  }
}
