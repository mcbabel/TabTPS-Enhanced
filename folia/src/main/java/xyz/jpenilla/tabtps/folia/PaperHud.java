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
package xyz.jpenilla.tabtps.folia;

import com.google.gson.JsonElement;
import java.lang.reflect.Method;
import java.util.Locale;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.kyori.adventure.translation.GlobalTranslator;
import org.bukkit.entity.Player;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.slf4j.Logger;
import xyz.jpenilla.tabtps.common.util.HudComponentCache;
import xyz.jpenilla.tabtps.folia.gui.BukkitGui;

final class PaperHud {
  private final HudComponentCache<Object> cache = new HudComponentCache<>(this::convert);
  private final Logger logger;
  private final Object serializer;
  private final Method deserialize;
  final Method actionBar;
  final Method header;
  final Method footer;
  final Method headerAndFooter;
  private volatile boolean disabled;

  static @Nullable PaperHud create(final Logger logger) {
    try {
      return new PaperHud(logger);
    } catch (final ReflectiveOperationException | LinkageError unavailable) {
      return null;
    }
  }

  private PaperHud(final Logger logger) throws ReflectiveOperationException {
    this.logger = logger;
    final String text = String.join(".", "net", "kyori", "adventure", "text");
    final Class<?> component = Class.forName(text + ".Component");
    final Class<?> gson = Class.forName(text + ".serializer.gson.GsonComponentSerializer");
    this.serializer = gson.getMethod("gson").invoke(null);
    this.deserialize = gson.getMethod("deserializeFromTree", JsonElement.class);
    this.actionBar = Player.class.getMethod("sendActionBar", component);
    this.header = Player.class.getMethod("sendPlayerListHeader", component);
    this.footer = Player.class.getMethod("sendPlayerListFooter", component);
    this.headerAndFooter = Player.class.getMethod("sendPlayerListHeaderAndFooter", component, component);
  }

  private Object convert(final Component message, final Locale locale) {
    final JsonElement json = GsonComponentSerializer.gson().serializeToTree(GlobalTranslator.render(message, locale));
    try {
      return this.deserialize.invoke(this.serializer, json);
    } catch (final ReflectiveOperationException e) {
      throw new IllegalStateException(e);
    }
  }

  boolean send(final Player player, final Method method, final Component first, final @Nullable Component second) {
    if (this.disabled) {
      return false;
    }
    try {
      final Locale locale = BukkitGui.locale(player);
      final Object message = this.cache.get(first, locale);
      if (second == null) {
        method.invoke(player, message);
      } else {
        method.invoke(player, message, this.cache.get(second, locale));
      }
      return true;
    } catch (final ReflectiveOperationException | RuntimeException | LinkageError error) {
      this.disabled = true;
      this.logger.warn("Using the Bukkit display adapter because native Paper text delivery failed", error);
      return false;
    }
  }

  void clear() {
    this.cache.clear();
  }
}
