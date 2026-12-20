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
package xyz.jpenilla.tabtps.common.display.task;

import net.kyori.adventure.bossbar.BossBar;
import org.checkerframework.checker.nullness.qual.NonNull;
import xyz.jpenilla.tabtps.common.TabTPS;
import xyz.jpenilla.tabtps.common.User;
import xyz.jpenilla.tabtps.common.config.DisplayConfig;
import xyz.jpenilla.tabtps.common.config.Theme;
import xyz.jpenilla.tabtps.common.display.Display;
import xyz.jpenilla.tabtps.common.module.ModuleRenderer;
import xyz.jpenilla.tabtps.common.service.TickTimeService;

public final class BossBarDisplayTask implements Display {
  private final TabTPS tabTPS;
  private final User<?> user;
  private final DisplayConfig.BossBarSettings settings;
  private final ModuleRenderer renderer;
  private final BossBar bar;

  public BossBarDisplayTask(
    final @NonNull TabTPS tabTPS,
    final @NonNull User<?> user,
    final DisplayConfig.@NonNull BossBarSettings settings
  ) {
    this.tabTPS = tabTPS;
    this.user = user;
    this.settings = settings;
    final Theme theme = tabTPS.configManager().theme(settings.theme());
    this.renderer = ModuleRenderer.builder()
      .modules(tabTPS, theme, user, settings.modules())
      .format(tabTPS, theme, user, settings.format())
      .separator(settings.separator())
      .moduleRenderFunction(ModuleRenderer.standardRenderFunction(theme))
      .build();
    final double ratio = this.ratio();
    final float progress = this.progress(ratio);
    this.bar = BossBar.bossBar(this.renderer.render(), progress, this.color(ratio, progress), settings.overlay());
    user.showBossBar(this.bar);
  }

  private double ratio() {
    final TickTimeService ticks = this.tabTPS.platform().tickTimeService();
    final double target = ticks.targetTps();
    final double rate = target > 0 ? target : TickTimeService.DEFAULT_TARGET_TPS;
    switch (this.settings.fillMode()) {
      case MSPT:
      case REVERSE_MSPT:
        return ticks.averageMspt(this.user) / (1000.0D / rate);
      case TPS:
      case REVERSE_TPS:
        return ticks.displayTps(this.user) / rate;
      default:
        throw new IllegalStateException("Unknown or invalid fill mode: " + this.settings.fillMode());
    }
  }

  private float progress(final double ratio) {
    final float fill = (float) Math.max(0.0D, Math.min(1.0D, ratio));
    switch (this.settings.fillMode()) {
      case REVERSE_MSPT:
      case REVERSE_TPS:
        return 1.0F - fill;
      default:
        return fill;
    }
  }

  private BossBar.@NonNull Color color(final double ratio, final float progress) {
    final DisplayConfig.BossBarSettings.Colors colors = this.settings.colors();
    final BossBar.Color levelColor = colors.levelColor(progress);
    if (levelColor != null) {
      return levelColor;
    }
    switch (this.settings.fillMode()) {
      case MSPT:
      case REVERSE_MSPT:
        return ratio < 0.5D ? colors.goodPerformance() : ratio < 0.8D ? colors.mediumPerformance() : colors.lowPerformance();
      case TPS:
      case REVERSE_TPS:
        return ratio > 0.925D ? colors.goodPerformance() : ratio > 0.75D ? colors.mediumPerformance() : colors.lowPerformance();
      default:
        throw new IllegalStateException("Unknown or invalid fill mode: " + this.settings.fillMode());
    }
  }

  private void updateBar() {
    final double ratio = this.ratio();
    final float progress = this.progress(ratio);
    this.bar.progress(progress);
    this.bar.color(this.color(ratio, progress));
    this.bar.name(this.renderer.render());
  }

  @Override
  public void disable() {
    this.user.hideBossBar(this.bar);
  }

  @Override
  public void run() {
    if (!this.user.online()) {
      this.user.bossBar().stopDisplay();
      return;
    }
    this.updateBar();
  }
}
