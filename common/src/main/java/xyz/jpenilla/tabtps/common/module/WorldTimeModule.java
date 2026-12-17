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
package xyz.jpenilla.tabtps.common.module;

import net.kyori.adventure.text.Component;
import org.checkerframework.checker.nullness.qual.NonNull;
import xyz.jpenilla.tabtps.common.Messages;
import xyz.jpenilla.tabtps.common.TabTPS;
import xyz.jpenilla.tabtps.common.User;
import xyz.jpenilla.tabtps.common.config.Theme;
import xyz.jpenilla.tabtps.common.util.Components;

public final class WorldTimeModule extends AbstractModule {
  private final User<?> user;

  public WorldTimeModule(
    final @NonNull TabTPS tabTPS,
    final @NonNull Theme theme,
    final @NonNull User<?> user
  ) {
    super(tabTPS, theme);
    this.user = user;
  }

  public static @NonNull String format(final long dayTime) {
    final long ticks = Math.floorMod(dayTime, 24000L);
    return String.format("%02d:%02d", (ticks / 1000 + 6) % 24, ticks % 1000 * 60 / 1000);
  }

  @Override
  public @NonNull Component label() {
    return Messages.LABEL_WORLD_TIME.styled(this.theme.colorScheme().text());
  }

  @Override
  public @NonNull Component display() {
    final long dayTime = this.tabTPS.platform().worldTime(this.user);
    return Components.gradient(dayTime < 0 ? "-" : format(dayTime), this.theme.colorScheme().goodPerformance(), this.theme.colorScheme().goodPerformanceSecondary());
  }
}
