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
package xyz.jpenilla.tabtps.mod.command;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.DoubleArgument;
import net.minecraft.commands.arguments.FloatArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.LongArgument;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.server.level.ServerPlayer;

final class CommandNodes {
  private CommandNodes() {
  }

  static Predicate<CommandSourceStack> defaultRequirement(final Predicate<CommandSourceStack> original) {
    return Commands.hasPermission(PermissionCheck.AlwaysPass.INSTANCE);
  }

  static CommandNode<CommandSourceStack> prepare(
    final CommandNode<CommandSourceStack> node,
    final UnaryOperator<Predicate<CommandSourceStack>> requirement
  ) {
    final ArgumentBuilder<CommandSourceStack, ?> builder;
    if (node instanceof ArgumentCommandNode<CommandSourceStack, ?> argument) {
      final RequiredArgumentBuilder<CommandSourceStack, ?> value = RequiredArgumentBuilder.argument(argument.getName(), convert(argument.getType()));
      if (argument.getCustomSuggestions() != null) {
        value.suggests(suggestions(argument));
      }
      builder = value.forward(node.getRedirect(), node.getRedirectModifier(), node.isFork());
    } else {
      builder = node.createBuilder();
    }
    builder.requires(requirement.apply(node.getRequirement()));
    if (node.getCommand() != null) {
      builder.executes(context -> {
        if (!node.canUse(context.getSource())) {
          throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand().create();
        }
        return node.getCommand().run(context);
      });
    }
    for (final CommandNode<CommandSourceStack> child : node.getChildren()) {
      builder.then(prepare(child, requirement));
    }
    return builder.build();
  }

  @SuppressWarnings("unchecked")
  private static SuggestionProvider<CommandSourceStack> suggestions(final ArgumentCommandNode<CommandSourceStack, ?> node) {
    return SuggestionProviders.serverOnly((server, context, builder) -> {
      final CommandSourceStack source;
      if (context.getSource() instanceof CommandSourceStack stack) {
        source = stack;
      } else if (context.getSource().entity() instanceof ServerPlayer player) {
        source = player.createCommandSourceStack();
      } else {
        return Suggestions.empty();
      }
      if (!node.canUse(source)) {
        return Suggestions.empty();
      }
      final CommandContext<CommandSourceStack> original = (CommandContext<CommandSourceStack>) (CommandContext<?>) context;
      return node.getCustomSuggestions().getSuggestions(original.copyFor(source), builder);
    });
  }

  private static ArgumentType<?> convert(final ArgumentType<?> type) {
    return switch (type) {
      case SerializableArgument.BrigadierWrapper<?> wrapper -> wrapper;
      case IntegerArgumentType integer -> IntegerArgument.integer(integer.getMinimum(), integer.getMaximum());
      case LongArgumentType number -> LongArgument.longArg(number.getMinimum(), number.getMaximum());
      case DoubleArgumentType number -> DoubleArgument.doubleArg(number.getMinimum(), number.getMaximum());
      case FloatArgumentType number -> FloatArgument.floatArg(number.getMinimum(), number.getMaximum());
      case BoolArgumentType bool -> BooleanArgument.bool();
      case StringArgumentType string -> switch (string.getType()) {
        case SINGLE_WORD -> StringArgument.word();
        case QUOTABLE_PHRASE -> StringArgument.string();
        case GREEDY_PHRASE -> StringArgument.greedyString();
      };
      default -> throw new IllegalArgumentException("Unsupported TabTPS argument " + type);
    };
  }
}
