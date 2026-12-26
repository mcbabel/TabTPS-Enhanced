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

import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.kyori.adventure.platform.bukkit.BukkitAudiences;
import org.bstats.bukkit.Metrics;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ProxiedCommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.SenderMapper;
import org.incendo.cloud.brigadier.argument.BrigadierMappings;
import org.incendo.cloud.bukkit.CloudBukkitCapabilities;
import org.incendo.cloud.bukkit.parser.selector.MultiplePlayerSelectorParser;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.incendo.cloud.paper.LegacyPaperCommandManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import xyz.jpenilla.tabtps.common.TabTPS;
import xyz.jpenilla.tabtps.common.TabTPSPlatform;
import xyz.jpenilla.tabtps.common.User;
import xyz.jpenilla.tabtps.common.gui.Menu;
import xyz.jpenilla.tabtps.common.command.Commander;
import xyz.jpenilla.tabtps.common.command.DelegateUser;
import xyz.jpenilla.tabtps.common.command.commands.TickInfoCommand;
import xyz.jpenilla.tabtps.common.service.MobCapService;
import xyz.jpenilla.tabtps.common.service.RegionStatsService;
import xyz.jpenilla.tabtps.common.service.TickTimeService;
import xyz.jpenilla.tabtps.common.service.UserService;
import xyz.jpenilla.tabtps.folia.command.FoliaConsoleCommander;
import xyz.jpenilla.tabtps.folia.gui.BukkitGui;
import xyz.jpenilla.tabtps.folia.command.FoliaPingCommand;
import xyz.jpenilla.tabtps.folia.command.FoliaTickInfoCommandFormatter;
import xyz.jpenilla.tabtps.folia.placeholder.MiniPlaceholdersHook;
import xyz.jpenilla.tabtps.folia.placeholder.PlaceholderHook;
import xyz.jpenilla.tabtps.folia.service.BukkitMobCapService;
import xyz.jpenilla.tabtps.folia.service.FoliaRegionStatsService;
import xyz.jpenilla.tabtps.folia.service.FoliaTickTimeService;
import xyz.jpenilla.tabtps.folia.service.FoliaUserService;
import xyz.jpenilla.tabtps.folia.service.PaperTickTimeService;
import xyz.jpenilla.tabtps.folia.service.SpigotTickTimeService;

public final class TabTPSFolia extends JavaPlugin implements TabTPSPlatform<Player, FoliaUser> {
  private static final int BSTATS_PLUGIN_ID = 34983;

  private TabTPS tabTPS;
  private @Nullable Metrics metrics;
  private LegacyPaperCommandManager<Commander> commandManager;
  private boolean nativeCommands;
  private boolean modern;
  private UserService<Player, FoliaUser> userService;
  private TickTimeService tickTimeService;
  private @Nullable FoliaRegionStatsService regionStatsService;
  private @Nullable BukkitMobCapService mobCapService;
  private Logger logger;
  private BukkitAudiences audiences;
  private @Nullable PaperHud hud;
  private @Nullable MiniPlaceholdersHook miniPlaceholders;
  private BukkitGui gui;

  @Override
  public void onEnable() {
    this.logger = LoggerFactory.getLogger(this.getLogger().getName());
    this.audiences = BukkitAudiences.create(this);
    this.hud = PaperHud.create(this.logger);
    this.modern = BukkitGui.atLeast(minecraftVersion(), 1, 13);
    this.setupTickServices();
    this.gui = new BukkitGui(this, regionizedServer(), minecraftVersion());

    this.setupCommandManager();
    this.userService = new FoliaUserService(this);

    this.tabTPS = new TabTPS(this);
    this.registerCommands();

    this.getServer().getPluginManager().registerEvents(new FoliaJoinQuitListener(this), this);
    this.getServer().getPluginManager().registerEvents(this.gui, this);
    this.gui.registerCustomClicks();
    this.getServer().getOnlinePlayers().forEach(this.userService::handleJoin);

    this.metrics = new Metrics(this, BSTATS_PLUGIN_ID);
    PlaceholderHook.register(this);
    this.miniPlaceholders = MiniPlaceholdersHook.register(this);
    if (this.mobCapService != null) {
      this.mobCapService.start(this);
    }
    new ProxyStatsSender(this, regionizedServer(), this.getServer().getName() + " " + minecraftVersion()).start();

    if (this.tabTPS.configManager().pluginSettings().updateChecker()) {
      this.tabTPS.executor().execute(() ->
        this.tabTPS.checkForUpdates(this.getDescription().getVersion(), updateLoader(), minecraftVersion())
      );
    }
  }

  @Override
  public void onDisable() {
    if (this.miniPlaceholders != null) {
      this.miniPlaceholders.unregister();
      this.miniPlaceholders = null;
    }
    if (this.metrics != null) {
      this.metrics.shutdown();
      this.metrics = null;
    }
    if (this.tabTPS != null) {
      this.tabTPS.shutdown();
    }
    if (this.audiences != null) {
      this.audiences.close();
      this.audiences = null;
    }
  }

  @Override
  public void shutdown() {
    this.getServer().getPluginManager().disablePlugin(this);
  }

  @Override
  public void onReload() {
    if (this.hud != null) {
      this.hud.clear();
    }
    if (this.modern) {
      this.getServer().getOnlinePlayers().forEach(Player::updateCommands);
    }
  }

  @Nullable PaperHud hud() {
    return this.hud;
  }

  public BukkitAudiences audiences() {
    return Objects.requireNonNull(this.audiences, "BukkitAudiences");
  }

  private static boolean regionizedServer() {
    try {
      Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
      return true;
    } catch (final ClassNotFoundException e) {
      return false;
    }
  }

  private static String minecraftVersion() {
    try {
      return (String) Server.class.getMethod("getMinecraftVersion").invoke(Bukkit.getServer());
    } catch (final ReflectiveOperationException | RuntimeException ignored) {
    }
    final Matcher matcher = Pattern.compile("\\(MC: ([^)]+)\\)").matcher(Bukkit.getVersion());
    return matcher.find() ? matcher.group(1) : Bukkit.getBukkitVersion().split("-")[0];
  }

  private static String updateLoader() {
    if (regionizedServer()) {
      return "folia";
    }
    return paperServer() ? "paper" : "spigot";
  }

  private static boolean paperServer() {
    try {
      Server.class.getMethod("getTPS");
      return true;
    } catch (final NoSuchMethodException e) {
      return false;
    }
  }

  private void setupTickServices() {
    if (!regionizedServer()) {
      this.logger.info("{} is not a regionized server, using global TPS/MSPT.", this.getServer().getName());
      this.tickTimeService = paperServer() && BukkitGui.atLeast(minecraftVersion(), 1, 16) ? new PaperTickTimeService() : new SpigotTickTimeService();
      if (BukkitGui.atLeast(minecraftVersion(), 1, 19)) {
        this.mobCapService = new BukkitMobCapService();
      }
      return;
    }

    final FoliaTickTimeService foliaTickTimeService = new FoliaTickTimeService();
    this.tickTimeService = foliaTickTimeService;
    if (foliaTickTimeService.regionDataAvailable()) {
      this.regionStatsService = new FoliaRegionStatsService(this, foliaTickTimeService);
    }
  }

  private void setupCommandManager() {
    this.commandManager = new LegacyPaperCommandManager<>(
      this,
      ExecutionCoordinator.simpleCoordinator(),
      SenderMapper.create(
        commandSender -> {
          if (commandSender instanceof Player) {
            return this.userService().user((Player) commandSender);
          }
          if (this.modern && commandSender instanceof ProxiedCommandSender && ((ProxiedCommandSender) commandSender).getCallee() instanceof Player) {
            final ProxiedCommandSender proxied = (ProxiedCommandSender) commandSender;
            return new DelegateUser<>(this.userService().user((Player) proxied.getCallee()), proxied, proxied.getCaller()::hasPermission);
          }
          return FoliaConsoleCommander.from(this.tabTPS, this.audiences, commandSender);
        },
        commander -> {
          if (commander instanceof FoliaConsoleCommander) {
            return ((FoliaConsoleCommander) commander).commandSender();
          } else if (commander instanceof FoliaUser) {
            return ((FoliaUser) commander).base();
          } else if (commander instanceof DelegateUser) {
            return (CommandSender) ((DelegateUser<?, ?>) commander).c();
          }
          throw new IllegalArgumentException();
        }
      )
    );

    if (this.modern && this.commandManager.hasCapability(CloudBukkitCapabilities.NATIVE_BRIGADIER)) {
      try {
        this.commandManager.registerBrigadier();
        usePlayerSuggestions(this.commandManager.brigadierManager().mappings());
        this.nativeCommands = true;
        return;
      } catch (final RuntimeException | LinkageError e) {
        this.logger.warn("Brigadier is not available on this server version, commands work without argument hints: {}", e.toString());
      }
    }
    if (this.commandManager.hasCapability(CloudBukkitCapabilities.ASYNCHRONOUS_COMPLETION)) {
      this.commandManager.registerAsynchronousCompletions();
    }
  }

  @SuppressWarnings("unchecked")
  private static <S> void usePlayerSuggestions(final BrigadierMappings<Commander, S> mappings) {
    final Class<MultiplePlayerSelectorParser<Commander>> selector = (Class<MultiplePlayerSelectorParser<Commander>>) (Class<?>) MultiplePlayerSelectorParser.class;
    final org.incendo.cloud.brigadier.argument.BrigadierMapping<Commander, MultiplePlayerSelectorParser<Commander>, S> mapping = mappings.mapping(selector);
    if (mapping != null) {
      mappings.registerMapping(selector, mapping.withNativeSuggestions(false));
    }
  }

  public boolean nativeCommands() {
    return this.nativeCommands;
  }

  public @NonNull CommandSender commandSender(final @NonNull Commander commander) {
    return this.commandManager.senderMapper().reverse(commander);
  }

  private void registerCommands() {
    if (this.regionStatsService != null) {
      TickInfoCommand.withFormatter(this.tabTPS, this.tabTPS.commands(), new FoliaTickInfoCommandFormatter(this.regionStatsService)).register();
    } else {
      TickInfoCommand.defaultFormatter(this.tabTPS, this.tabTPS.commands()).register();
    }
    new FoliaPingCommand(this, this.tabTPS.commands()).register();
  }

  @Override
  public @NonNull CommandManager<Commander> commandManager() {
    return this.commandManager;
  }

  @Override
  public @NonNull UserService<Player, FoliaUser> userService() {
    return this.userService;
  }

  @Override
  public @NonNull Path dataDirectory() {
    return this.getDataFolder().toPath();
  }

  @Override
  public @NonNull TabTPS tabTPS() {
    return this.tabTPS;
  }

  @Override
  public @NonNull TickTimeService tickTimeService() {
    return this.tickTimeService;
  }

  @Override
  public @Nullable RegionStatsService regionStatsService() {
    return this.regionStatsService;
  }

  @Override
  public @Nullable MobCapService mobCapService() {
    return this.mobCapService;
  }

  @Override
  public boolean dialogsSupported() {
    return this.gui.dialogsSupported();
  }

  @Override
  public boolean proxyStatsSupported() {
    return true;
  }

  @Override
  public void showDialog(final @NonNull User<?> user, final @NonNull String dialog) {
    this.gui.showDialog(user, dialog);
  }

  @Override
  public void runConsoleCommand(final @NonNull String command) {
    final Runnable task = () -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
    if (regionizedServer()) {
      Bukkit.getGlobalRegionScheduler().execute(this, task);
    } else {
      Bukkit.getScheduler().runTask(this, task);
    }
  }

  @Override
  public boolean canSee(final @NonNull Commander viewer, final @NonNull User<?> target) {
    if (viewer instanceof User && ((User<?>) viewer).base() instanceof Player && target.base() instanceof Player) {
      return ((Player) ((User<?>) viewer).base()).canSee((Player) target.base());
    }
    return true;
  }

  @Override
  public long worldTime(final @NonNull User<?> user) {
    return user.base() instanceof Player ? ((Player) user.base()).getWorld().getTime() : -1;
  }

  @Override
  public boolean customClicksSupported() {
    return this.gui.customClicksSupported();
  }

  @Override
  public void closeDialog(final @NonNull User<?> user) {
    this.gui.closeDialog(user);
  }

  @Override
  public boolean menusSupported() {
    return true;
  }

  @Override
  public void openMenu(final @NonNull User<?> user, final @NonNull Menu menu) {
    this.gui.open(user, menu);
  }

  @Override
  public void closeMenu(final @NonNull User<?> user) {
    this.gui.close(user);
  }

  @Override
  public void playMenuSound(final @NonNull User<?> user, final @NonNull String sound) {
    this.gui.playSound(user, sound);
  }

  @Override
  public @NonNull Locale locale(final @NonNull User<?> user) {
    return user.base() instanceof Player ? BukkitGui.locale((Player) user.base()) : Locale.US;
  }

  @Override
  public int maxPlayers() {
    return this.getServer().getMaxPlayers();
  }

  @Override
  public @NonNull Logger logger() {
    return this.logger;
  }
}
