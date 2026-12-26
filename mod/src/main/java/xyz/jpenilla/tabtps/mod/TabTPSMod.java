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
package xyz.jpenilla.tabtps.mod;

import com.mojang.brigadier.CommandDispatcher;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import net.minecraft.SharedConstants;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.incendo.cloud.SenderMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import xyz.jpenilla.tabtps.common.TabTPS;
import xyz.jpenilla.tabtps.common.TabTPSPlatform;
import xyz.jpenilla.tabtps.common.User;
import xyz.jpenilla.tabtps.common.command.Commander;
import xyz.jpenilla.tabtps.common.command.DelegateUser;
import xyz.jpenilla.tabtps.common.command.commands.TickInfoCommand;
import xyz.jpenilla.tabtps.common.gui.Menu;
import xyz.jpenilla.tabtps.common.service.MobCapService;
import xyz.jpenilla.tabtps.common.service.TickTimeService;
import xyz.jpenilla.tabtps.common.service.UserService;
import xyz.jpenilla.tabtps.common.util.ConsoleAudience;
import xyz.jpenilla.tabtps.common.util.Constants;
import xyz.jpenilla.tabtps.common.util.TranslatableProvider;
import xyz.jpenilla.tabtps.mod.adventure.ModAudiences;
import xyz.jpenilla.tabtps.mod.command.ModCommandManager;
import xyz.jpenilla.tabtps.mod.command.ModConsoleCommander;
import xyz.jpenilla.tabtps.mod.command.ModPingCommand;
import xyz.jpenilla.tabtps.mod.command.ModTickInfoCommandFormatter;
import xyz.jpenilla.tabtps.mod.gui.ModDialogs;
import xyz.jpenilla.tabtps.mod.gui.ModGui;
import xyz.jpenilla.tabtps.mod.service.ModMobCapService;
import xyz.jpenilla.tabtps.mod.service.ModTickTimeService;
import xyz.jpenilla.tabtps.mod.service.ModUserService;

public abstract class TabTPSMod implements TabTPSPlatform<ServerPlayer, ModUser> {
  private final Logger logger = LoggerFactory.getLogger("TabTPS");
  private final Path dataDirectory;
  private final ModAudiences audiences = new ModAudiences(this::server);
  private final ModMobCapService mobCapService = new ModMobCapService();
  private final ModDialogs dialogs = new ModDialogs(this);
  private final ModGui gui = new ModGui(this);
  private final ModUserService userService;
  private final ModCommandManager commandManager;
  private final TabTPS tabTPS;
  private volatile @Nullable MinecraftServer server;
  private volatile ModTickTimeService tickTimeService = new ModTickTimeService(null);
  private int ticks;

  protected TabTPSMod(final @NonNull Path dataDirectory, final @Nullable Path modJar) {
    TranslatableProvider.MOD_JAR_OVERRIDE = modJar;
    this.dataDirectory = dataDirectory;
    this.userService = new ModUserService(this);
    this.commandManager = new ModCommandManager(SenderMapper.create(this::commander, this::source));
    this.tabTPS = new TabTPS(this);

    TickInfoCommand.withFormatter(this.tabTPS, this.tabTPS.commands(), new ModTickInfoCommandFormatter(this)).register();
    new ModPingCommand(this, this.tabTPS.commands()).register();
  }

  protected abstract @NonNull String loaderName();

  public abstract boolean hasPermission(@NonNull ServerPlayer player, @NonNull String permission);

  public boolean defaultPermission(final @NonNull ServerPlayer player) {
    final MinecraftServer current = this.server;
    if (current == null) {
      return false;
    }
    if (!current.isDedicatedServer() && current.isSingleplayerOwner(player.nameAndId())) {
      return true;
    }
    return player.permissions().hasPermission(new Permission.HasCommandLevel(current.operatorUserPermissions().level()));
  }

  protected @NonNull Predicate<CommandSourceStack> commandRequirement(final @NonNull Predicate<CommandSourceStack> requirement) {
    return ModCommandManager.defaultRequirement(requirement);
  }

  protected void registerCommands(final @NonNull CommandDispatcher<CommandSourceStack> dispatcher) {
    this.commandManager.registerCommands(dispatcher, this::commandRequirement);
  }

  protected void serverStarted(final @NonNull MinecraftServer server) {
    this.server = server;
    this.tickTimeService = new ModTickTimeService(server);
    this.tabTPS.resetUptime();
    if (this.tabTPS.configManager().pluginSettings().updateChecker()) {
      CompletableFuture.runAsync(() -> this.tabTPS.checkForUpdates(Constants.TABTPS_VERSION, this.loaderName(), SharedConstants.getCurrentVersion().name()));
    }
  }

  protected void tickStart() {
    this.tickTimeService.tickStart();
  }

  protected void tickEnd(final @NonNull MinecraftServer server) {
    this.tickTimeService.tickEnd();
    this.updateMobCaps(server);
  }

  protected void updateMobCaps(final @NonNull MinecraftServer server) {
    if (++this.ticks % 20 == 0) {
      this.mobCapService.update(server);
    }
  }

  protected void serverStopped(final @NonNull MinecraftServer server) {
    if (server.isDedicatedServer()) {
      this.tabTPS.shutdown();
    } else {
      this.userService.flush();
    }
    this.audiences.clearBossBars();
    this.mobCapService.clear();
    this.server = null;
    this.tickTimeService = new ModTickTimeService(null);
  }

  protected void playerJoined(final @NonNull ServerPlayer player) {
    this.userService.handleJoin(player);
    this.dialogs.watchClicks(player);
  }

  protected void playerLeft(final @NonNull ServerPlayer player) {
    this.userService.handleQuit(player);
  }

  protected void playerRespawned(final @NonNull ServerPlayer player) {
    this.userService.replacePlayer(player);
  }

  protected boolean chat(final @NonNull ServerPlayer player, final @NonNull String message) {
    return this.gui.handleChat(player, message);
  }

  protected void shutdownWithClient() {
    Runtime.getRuntime().addShutdownHook(new Thread(this.tabTPS::shutdown, "TabTPS-Client-Shutdown"));
  }

  private Commander commander(final CommandSourceStack source) {
    if (source.getEntity() instanceof ServerPlayer player) {
      final boolean elevated = this.elevatedSource(source, player);
      return new DelegateUser<>(this.userService.user(player), source, permission -> elevated);
    }
    return new ModConsoleCommander(source, ConsoleAudience.wrap(this.tabTPS, this.audiences.source(source)));
  }

  private boolean elevatedSource(final CommandSourceStack source, final ServerPlayer player) {
    final MinecraftServer current = source.getServer();
    if (current == null) {
      return false;
    }
    final Permission.HasCommandLevel operator = new Permission.HasCommandLevel(current.operatorUserPermissions().level());
    return source.permissions().hasPermission(operator) && !player.permissions().hasPermission(operator);
  }

  private CommandSourceStack source(final Commander commander) {
    if (commander instanceof ModConsoleCommander console) {
      return console.source();
    } else if (commander instanceof DelegateUser<?, ?> user) {
      return (CommandSourceStack) user.c();
    } else if (commander instanceof ModUser user) {
      return user.base().createCommandSourceStack();
    }
    throw new IllegalArgumentException("Unknown commander " + commander);
  }

  public @NonNull MinecraftServer server() {
    return Objects.requireNonNull(this.server, "server is not running");
  }

  public @Nullable MinecraftServer serverOrNull() {
    return this.server;
  }

  public @NonNull ModAudiences audiences() {
    return this.audiences;
  }

  public @NonNull ModTickTimeService modTickTimeService() {
    return this.tickTimeService;
  }

  @Override
  public @NonNull MobCapService mobCapService() {
    return this.mobCapService;
  }

  @Override
  public @NonNull UserService<ServerPlayer, ModUser> userService() {
    return this.userService;
  }

  @Override
  public @NonNull Path dataDirectory() {
    return this.dataDirectory;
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
  public boolean dialogsSupported() {
    return ModDialogs.SUPPORTED;
  }

  @Override
  public boolean customClicksSupported() {
    return ModDialogs.SUPPORTED;
  }

  @Override
  public void closeDialog(final @NonNull User<?> user) {
    this.dialogs.closeDialog(user);
  }

  @Override
  public void showDialog(final @NonNull User<?> user, final @NonNull String dialog) {
    this.dialogs.showDialog(user, dialog);
  }

  @Override
  public boolean menusSupported() {
    return true;
  }

  public void refreshPreview(final ServerPlayer viewer, final SimpleContainer inventory, final int slot, final ItemStack icon) {
    inventory.setItem(slot, icon);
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
    return user.base() instanceof ServerPlayer ? ModGui.locale((ServerPlayer) user.base()) : Locale.US;
  }

  @Override
  public void runConsoleCommand(final @NonNull String command) {
    final MinecraftServer current = this.server;
    if (current != null) {
      current.execute(() -> current.getCommands().performPrefixedCommand(current.createCommandSourceStack(), command));
    }
  }

  @Override
  public long worldTime(final @NonNull User<?> user) {
    return user.base() instanceof ServerPlayer player ? player.level().getDefaultClockTime() : -1;
  }

  @Override
  public int maxPlayers() {
    final MinecraftServer current = this.server;
    return current == null ? 0 : current.getPlayerList().getMaxPlayers();
  }

  @Override
  public void shutdown() {
  }

  @Override
  public void onReload() {
    this.audiences.clearHud();
    final MinecraftServer current = this.server;
    if (current == null) {
      return;
    }
    current.execute(() -> current.getPlayerList().getPlayers().forEach(player -> current.getCommands().sendCommands(player)));
  }

  @Override
  public @NonNull Logger logger() {
    return this.logger;
  }

  @Override
  public @NonNull ModCommandManager commandManager() {
    return this.commandManager;
  }
}
