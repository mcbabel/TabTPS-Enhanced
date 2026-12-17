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

import eu.pb4.placeholders.api.PlaceholderResult;
import eu.pb4.placeholders.api.Placeholders;
import java.util.Locale;
import net.kyori.adventure.text.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import xyz.jpenilla.tabtps.common.User;
import xyz.jpenilla.tabtps.common.util.PlaceholderValues;

final class TextPlaceholdersHook {
  private TextPlaceholdersHook() {
  }

  static void register(final TabTPSFabric mod) {
    final PlaceholderValues values = new PlaceholderValues(mod.tabTPS());
    for (final String key : PlaceholderValues.PLAYER_KEYS) {
      register(mod, values, key);
    }
    for (final String key : PlaceholderValues.GLOBAL_KEYS) {
      register(mod, values, key);
    }
    for (final String key : PlaceholderValues.COLORED_KEYS) {
      register(mod, values, key + PlaceholderValues.COLORED);
    }
  }

  private static void register(final TabTPSFabric mod, final PlaceholderValues values, final String key) {
    Placeholders.registerServer(Identifier.fromNamespaceAndPath("tabtps", key), (context, argument) -> {
      final User<?> user = context.player() instanceof ServerPlayer player ? mod.userService().user(player) : null;
      final Component value = values.resolve(user, key);
      if (value == null) {
        return PlaceholderResult.invalid("Unknown TabTPS placeholder");
      }
      return PlaceholderResult.value(mod.audiences().toNative(value, user == null ? Locale.US : mod.locale(user)));
    });
  }
}
