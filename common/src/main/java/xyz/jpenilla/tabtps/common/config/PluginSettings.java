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
package xyz.jpenilla.tabtps.common.config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.incendo.cloud.minecraft.extras.MinecraftHelp;
import org.slf4j.Logger;
import org.spongepowered.configurate.objectmapping.ConfigSerializable;
import org.spongepowered.configurate.objectmapping.meta.Comment;
import xyz.jpenilla.tabtps.common.util.Constants;

@ConfigSerializable
public final class PluginSettings {

  @Comment("Should the plugin check Modrinth for updates on startup?")
  private boolean updateChecker = true;

  @Comment("Should players with the tabtps.updatenotify permission (operators by default) get a short chat message about a new version when they join?\nOnly works while update-checker is enabled")
  private boolean updateNotifyOnJoin = true;

  public boolean updateNotifyOnJoin() {
    return this.updateNotifyOnJoin;
  }

  @Comment("How many milliseconds in between updates")
  private UpdateRates updateRates = new UpdateRates();

  @Comment("These memory pools will not be displayed in the '/memory' command")
  private Set<String> ignoredMemoryPools = new HashSet<>(Arrays.asList(
    "Metaspace",
    "Code Cache",
    "Compressed Class Space",
    "Non-Heap Memory Usage",
    "CodeHeap 'non-nmethods'",
    "CodeHeap 'non-profiled nmethods'",
    "CodeHeap 'profiled nmethods'"
  ));

  @Comment("A player may only have a single display config active at once, even if they have permissions for multiple\n"
    + "This list allows defining the order in which permissions will be checked")
  private Set<String> permissionPriorities = new LinkedHashSet<>();

  @Comment("Colors for command help. Primary and alternate-highlight also style command accents.")
  private HelpColors helpColors = new HelpColors();

  @Comment("Should command output in the server console keep its colors and gradients?\nSet to false for consoles that cannot show colors, the output is then plain text")
  private boolean consoleColors = true;

  public boolean consoleColors() {
    return this.consoleColors;
  }

  @Comment("Warns players with the tabtps.lagalert permission (operators by default) and the console when the server lags for a while\n"
    + "On Folia and Canvas the slowest region counts")
  private LagAlerts lagAlerts = new LagAlerts();

  public @NonNull LagAlerts lagAlerts() {
    return this.lagAlerts;
  }

  @Comment("Send TPS, MSPT and player counts to the TabTPS Velocity plugin every few seconds, so /networktps on the proxy can show them\n"
    + "Plugin only. Needs at least one player on this server, because the data travels through a player connection")
  private boolean sendStatsToProxy = false;

  public boolean sendStatsToProxy() {
    return this.sendStatsToProxy;
  }

  @Comment("Which settings menu /tabtps gui opens: auto, dialog or chest\n"
    + "auto uses the dialog screens of Minecraft 1.21.6 and newer where the server supports them, and a chest menu otherwise")
  private String guiStyle = "auto";

  public @NonNull String guiStyle() {
    return this.guiStyle == null ? "auto" : this.guiStyle.trim().toLowerCase(Locale.ROOT);
  }

  @Comment("Play a sound when switching pages or saving a setting in the chest menu")
  private boolean menuSounds = false;

  public boolean menuSounds() {
    return this.menuSounds;
  }

  @Comment("The prefix in front of TabTPS chat messages, in MiniMessage format")
  private String prefix = Constants.PREFIX_MINIMESSAGE;

  public @NonNull String prefix() {
    return this.prefix == null ? Constants.PREFIX_MINIMESSAGE : this.prefix;
  }

  @Comment("Number of decimal places for TPS, MSPT and other values")
  private int decimalPlaces = 2;

  public int decimalPlaces() {
    return Math.max(0, Math.min(4, this.decimalPlaces));
  }

  @Comment("Format of the time module, see https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/time/format/DateTimeFormatter.html")
  private String timeFormat = "HH:mm";

  public @NonNull String timeFormat() {
    return this.timeFormat == null ? "HH:mm" : this.timeFormat;
  }

  @Comment("Format of the date module, same patterns as time-format")
  private String dateFormat = "yyyy-MM-dd";

  public @NonNull String dateFormat() {
    return this.dateFormat == null ? "yyyy-MM-dd" : this.dateFormat;
  }

  @Comment("Commands of TabTPS to turn off, for example [\"ping\", \"pingall\", \"memory\"]\n"
    + "Possible values: tickinfo, mspt, tps, memory, mem, ram, ping, pingall, toggle, mobcaps, regions, gui, about, help, reload\n"
    + "/tabtps reload does not apply changes here, restart the server")
  private Set<String> disabledCommands = new LinkedHashSet<>();

  public @NonNull Set<String> disabledCommands() {
    return this.disabledCommands == null ? new LinkedHashSet<>() : this.disabledCommands;
  }

  public @NonNull HelpColors helpColors() {
    return this.helpColors;
  }

  public @NonNull Set<String> ignoredMemoryPools() {
    return this.ignoredMemoryPools;
  }

  public @NonNull UpdateRates updateRates() {
    return this.updateRates;
  }

  public @NonNull Set<String> permissionPriorities() {
    return this.permissionPriorities;
  }

  public boolean updateChecker() {
    return this.updateChecker;
  }

  @ConfigSerializable
  public static final class UpdateRates {
    private static final int DEFAULT_RATE = 250;
    private int tab = DEFAULT_RATE;
    private int actionBar = DEFAULT_RATE;
    private int bossBar = DEFAULT_RATE;

    void validate(final Logger logger) {
      this.tab = validated("tab", this.tab, logger);
      this.actionBar = validated("action-bar", this.actionBar, logger);
      this.bossBar = validated("boss-bar", this.bossBar, logger);
    }

    private static int validated(final String display, final int value, final Logger logger) {
      if (value > 0) {
        return value;
      }
      logger.warn("Invalid update-rates.{} value {} in main.conf, using {} ms.", display, value, DEFAULT_RATE);
      return DEFAULT_RATE;
    }

    public int tab() {
      return this.tab;
    }

    public int actionBar() {
      return this.actionBar;
    }

    public int bossBar() {
      return this.bossBar;
    }
  }

  @ConfigSerializable
  public static final class LagAlerts {
    @Comment("Set to true to turn lag alerts on")
    private boolean enabled = false;

    @Comment("Alert when the TPS stay below this value, 0 turns the TPS check off")
    private double tpsBelow = 15.0;

    @Comment("Alert when the MSPT stay above this value, 0 turns the MSPT check off")
    private double msptAbove = 0;

    @Comment("How many seconds the server has to lag before an alert is sent")
    private int seconds = 30;

    @Comment("Minimum number of seconds between two alerts")
    private int cooldownSeconds = 300;

    @Comment("Send a short message when the lag is over")
    private boolean notifyRecovery = true;

    @Comment("Discord webhook URL to also send alerts to Discord, leave empty to only alert in game and in the console")
    private String discordWebhook = "";

    @Comment("Console commands to run when an alert is sent, for example [\"spark profiler start --timeout 60\"]\n"
      + "<tps> and <mspt> are replaced with the current values")
    private List<String> commands = new ArrayList<>();

    public @NonNull List<String> commands() {
      return this.commands == null ? new ArrayList<>() : this.commands;
    }

    public boolean enabled() {
      return this.enabled;
    }

    public double tpsBelow() {
      return this.tpsBelow;
    }

    public double msptAbove() {
      return this.msptAbove;
    }

    public int seconds() {
      return Math.max(1, this.seconds);
    }

    public int cooldownSeconds() {
      return Math.max(0, this.cooldownSeconds);
    }

    public boolean notifyRecovery() {
      return this.notifyRecovery;
    }

    public @NonNull String discordWebhook() {
      return this.discordWebhook == null ? "" : this.discordWebhook.trim();
    }
  }

  @ConfigSerializable
  public static final class HelpColors {
    private TextColor primary = Constants.ACCENT;
    private TextColor highlight = NamedTextColor.WHITE;
    private TextColor alternateHighlight = Constants.ACCENT_DARK;
    private TextColor text = NamedTextColor.GRAY;
    private TextColor accent = NamedTextColor.DARK_GRAY;

    public @NonNull TextColor primary() {
      return this.primary;
    }

    public @NonNull TextColor alternateHighlight() {
      return this.alternateHighlight;
    }

    public MinecraftHelp.@NonNull HelpColors toCloud() {
      return MinecraftHelp.helpColors(this.primary, this.highlight, this.alternateHighlight, this.text, this.accent);
    }
  }
}
