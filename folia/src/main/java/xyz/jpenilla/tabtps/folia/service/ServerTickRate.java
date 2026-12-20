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
package xyz.jpenilla.tabtps.folia.service;

import java.lang.reflect.Method;
import org.bukkit.Bukkit;
import org.checkerframework.checker.nullness.qual.Nullable;
import xyz.jpenilla.tabtps.common.service.TickTimeService;

final class ServerTickRate {
  private final @Nullable Object tickManager;
  private final @Nullable Method getTickRate;

  ServerTickRate() {
    Object manager = null;
    Method tickRate = null;
    try {
      final Method getter = Bukkit.class.getMethod("getServerTickManager");
      manager = getter.invoke(null);
      tickRate = getter.getReturnType().getMethod("getTickRate");
    } catch (final Throwable ignored) {
      manager = null;
    }
    this.tickManager = manager;
    this.getTickRate = tickRate;
  }

  double targetTps() {
    if (this.tickManager == null || this.getTickRate == null) {
      return TickTimeService.DEFAULT_TARGET_TPS;
    }
    try {
      return ((Number) this.getTickRate.invoke(this.tickManager)).doubleValue();
    } catch (final Throwable ignored) {
      return TickTimeService.DEFAULT_TARGET_TPS;
    }
  }
}
