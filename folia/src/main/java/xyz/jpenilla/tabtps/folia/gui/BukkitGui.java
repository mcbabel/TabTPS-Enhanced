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
package xyz.jpenilla.tabtps.folia.gui;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.translation.GlobalTranslator;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;
import xyz.jpenilla.tabtps.common.User;
import xyz.jpenilla.tabtps.common.gui.GuiService;
import xyz.jpenilla.tabtps.common.gui.Menu;
import xyz.jpenilla.tabtps.common.gui.MenuItem;
import xyz.jpenilla.tabtps.folia.TabTPSFolia;

public final class BukkitGui implements Listener {
  private static final LegacyComponentSerializer RGB = LegacyComponentSerializer.builder()
    .character(LegacyComponentSerializer.SECTION_CHAR)
    .hexColors()
    .useUnusualXRepeatedCharacterHexFormat()
    .build();

  private final TabTPSFolia plugin;
  private final PlayerTasks tasks;
  private final LegacyComponentSerializer serializer;
  private final boolean legacyItems;
  private final boolean legacySounds;
  private final boolean dialogs;
  private @Nullable DialogPackets packets;
  private boolean packetsResolved;
  private boolean customClicks;

  public BukkitGui(final @NonNull TabTPSFolia plugin, final boolean regionized, final @NonNull String minecraftVersion) {
    this.plugin = plugin;
    this.tasks = new PlayerTasks(plugin, regionized);
    this.serializer = atLeast(minecraftVersion, 1, 16) ? RGB : LegacyComponentSerializer.legacySection();
    this.legacyItems = !atLeast(minecraftVersion, 1, 13);
    this.legacySounds = !atLeast(minecraftVersion, 1, 9);
    this.dialogs = atLeast(minecraftVersion, 1, 21, 6);
  }

  public boolean dialogsSupported() {
    return this.dialogs;
  }

  public boolean customClicksSupported() {
    return this.customClicks;
  }

  public void registerCustomClicks() {
    if (!this.dialogs) {
      return;
    }
    try {
      final Class<? extends Event> type = Class.forName("io.papermc.paper.event.player.PlayerCustomClickEvent").asSubclass(Event.class);
      final Class<?> gameConnection = Class.forName("io.papermc.paper.connection.PlayerGameConnection");
      final Method identifier = type.getMethod("getIdentifier");
      final Method tag = type.getMethod("getTag");
      final Method connection = type.getMethod("getCommonConnection");
      final Method player = gameConnection.getMethod("getPlayer");
      final Method key = Class.forName(String.join(".", "net", "kyori", "adventure", "key", "Key")).getMethod("asString");
      final Method snbt = Class.forName(String.join(".", "net", "kyori", "adventure", "nbt", "api", "BinaryTagHolder")).getMethod("string");
      Bukkit.getPluginManager().registerEvent(type, this, EventPriority.NORMAL, (listener, event) -> {
        if (!type.isInstance(event)) {
          return;
        }
        try {
          if (!GuiService.CLICK_ID.equals(key.invoke(identifier.invoke(event)))) {
            return;
          }
          final Object source = connection.invoke(event);
          if (!gameConnection.isInstance(source)) {
            return;
          }
          final Player target = (Player) player.invoke(source);
          final Object holder = tag.invoke(event);
          final String payload = holder == null ? "" : (String) snbt.invoke(holder);
          final User<?> user = this.plugin.userService().user(target);
          this.run(target, () -> this.plugin.tabTPS().gui().click(user, payload));
        } catch (final ReflectiveOperationException | RuntimeException e) {
          this.plugin.logger().warn("Failed to handle a settings menu click", e);
        }
      }, this.plugin);
      this.customClicks = true;
    } catch (final ReflectiveOperationException | RuntimeException ignored) {
    }
  }

  public void showDialog(final @NonNull User<?> user, final @NonNull String dialog) {
    final Player player = player(user);
    if (player == null) {
      return;
    }
    final DialogPackets packets = this.packets();
    if (packets != null) {
      this.run(player, () -> {
        try {
          if (player.getOpenInventory().getTopInventory().getHolder() instanceof Holder) {
            player.closeInventory();
          }
          packets.send(player, dialog);
        } catch (final ReflectiveOperationException | RuntimeException e) {
          this.plugin.logger().warn("Failed to show the settings dialog", e);
        }
      });
      return;
    }
    final String command = "dialog show " + player.getName() + " " + dialog;
    this.global(() -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command));
  }

  public void closeDialog(final @NonNull User<?> user) {
    final Player player = player(user);
    if (player == null) {
      return;
    }
    this.run(player, () -> {
      try {
        Class.forName(String.join(".", "net", "kyori", "adventure", "audience", "Audience")).getMethod("closeDialog").invoke(player);
      } catch (final ReflectiveOperationException | RuntimeException e) {
        this.plugin.logger().warn("Failed to close the settings dialog", e);
      }
    });
  }

  private synchronized @Nullable DialogPackets packets() {
    if (!this.packetsResolved) {
      this.packetsResolved = true;
      this.packets = DialogPackets.create();
    }
    return this.packets;
  }

  public void open(final @NonNull User<?> user, final @NonNull Menu menu) {
    final Player player = player(user);
    if (player == null) {
      return;
    }
    final Locale locale = locale(player);
    this.run(player, () -> {
      final InventoryHolder current = player.getOpenInventory().getTopInventory().getHolder();
      if (current instanceof Holder && ((Holder) current).show(menu, item -> this.stack(item, locale))) {
        return;
      }
      final Holder holder = new Holder(menu);
      final Component title = GlobalTranslator.render(menu.title(), locale);
      String name = this.serializer.serialize(title);
      if (this.legacyItems && name.length() > 32) {
        name = org.bukkit.ChatColor.stripColor(name);
        name = name.substring(0, Math.min(32, name.length()));
      }
      final Inventory inventory = Bukkit.createInventory(holder, menu.rows() * 9, name);
      holder.inventory = inventory;
      for (final Map.Entry<Integer, MenuItem> entry : menu.items().entrySet()) {
        if (entry.getKey() < inventory.getSize()) {
          inventory.setItem(entry.getKey(), this.stack(entry.getValue(), locale));
        }
      }
      player.openInventory(inventory);
      if (menu.live()) {
        this.refresh(player, holder, locale);
      }
    });
  }

  private void refresh(final Player player, final Holder holder, final Locale locale) {
    final Inventory inventory = holder.getInventory();
    final Consumer<Runnable> update = cancel -> {
      if (player.getOpenInventory().getTopInventory() != inventory) {
        cancel.run();
        return;
      }
      for (final Map.Entry<Integer, MenuItem> entry : holder.menu.refresh().entrySet()) {
        if (entry.getKey() < inventory.getSize()) {
          inventory.setItem(entry.getKey(), this.stack(entry.getValue(), locale));
        }
      }
    };
    this.tasks.repeat(player, update);
  }

  public void playSound(final @NonNull User<?> user, final @NonNull String sound) {
    final Player player = player(user);
    if (player != null) {
      final String key = this.legacySounds
        ? (sound.endsWith("pickup") ? "random.orb" : "random.click") : sound;
      this.run(player, () -> player.playSound(player.getLocation(), key, 0.5F, 1.0F));
    }
  }

  public void close(final @NonNull User<?> user) {
    final Player player = player(user);
    if (player != null) {
      this.run(player, player::closeInventory);
    }
  }

  public static @NonNull Locale locale(final @NonNull Player player) {
    try {
      final String tag = player.getLocale();
      if (tag != null && !tag.isEmpty()) {
        return Locale.forLanguageTag(tag.replace('_', '-'));
      }
    } catch (final RuntimeException | LinkageError ignored) {
    }
    return Locale.US;
  }

  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onChat(final AsyncPlayerChatEvent event) {
    final Consumer<String> input = this.plugin.tabTPS().gui().takePrompt(event.getPlayer().getUniqueId());
    if (input == null) {
      return;
    }
    event.setCancelled(true);
    final String message = event.getMessage();
    this.run(event.getPlayer(), () -> input.accept(message));
  }

  @EventHandler(priority = EventPriority.LOWEST)
  public void onClick(final InventoryClickEvent event) {
    if (!(event.getView().getTopInventory().getHolder() instanceof Holder)) {
      return;
    }
    event.setCancelled(true);
    if (!(event.getWhoClicked() instanceof Player) || event.getRawSlot() < 0 || event.getRawSlot() >= event.getView().getTopInventory().getSize()) {
      return;
    }
    final Holder holder = (Holder) event.getView().getTopInventory().getHolder();
    final MenuItem item = holder.menu.item(event.getRawSlot());
    if (item == null || item.action() == null) {
      return;
    }
    final User<?> user = this.plugin.userService().user((Player) event.getWhoClicked());
    item.action().click(user, click(event.getClick()));
  }

  @EventHandler(priority = EventPriority.LOWEST)
  public void onDrag(final InventoryDragEvent event) {
    if (event.getView().getTopInventory().getHolder() instanceof Holder) {
      event.setCancelled(true);
    }
  }

  private ItemStack icon(final MenuItem item) {
    if (this.legacyItems) {
      switch (item.material()) {
        case "black_stained_glass_pane":
        case "gray_stained_glass_pane":
          return new ItemStack(Material.valueOf("STAINED_GLASS_PANE"), 1, (short) (item.material().startsWith("black") ? 15 : 7));
        case "lime_dye":
        case "gray_dye":
          return new ItemStack(Material.valueOf("INK_SACK"), 1, (short) (item.material().startsWith("lime") ? 10 : 8));
        case "clock":
          return new ItemStack(Material.valueOf("WATCH"));
        case "comparator":
          return new ItemStack(Material.valueOf("REDSTONE_COMPARATOR"));
        case "bell":
          return new ItemStack(Material.NOTE_BLOCK);
        case "spyglass":
          return new ItemStack(Material.COMPASS);
        case "oak_sign":
          return new ItemStack(Material.valueOf("SIGN"));
      }
    }
    Material material = null;
    for (final String name : item.material().split("\\|")) {
      material = Material.matchMaterial(name);
      if (material != null) {
        break;
      }
    }
    if (material == null) {
      material = Material.PAPER;
    }
    return new ItemStack(material);
  }

  private ItemStack stack(final MenuItem item, final Locale locale) {
    final ItemStack stack = this.icon(item);
    final ItemMeta meta = stack.getItemMeta();
    if (meta == null) {
      return stack;
    }
    meta.setDisplayName(this.serializer.serialize(GlobalTranslator.render(item.name(), locale)));
    final List<String> lore = new ArrayList<>();
    for (final Component line : item.lore()) {
      lore.add(this.serializer.serialize(GlobalTranslator.render(line, locale)));
    }
    meta.setLore(lore);
    meta.addItemFlags(ItemFlag.values());
    if (item.glow()) {
      glow(meta);
    }
    stack.setItemMeta(meta);
    return stack;
  }

  private static void glow(final ItemMeta meta) {
    try {
      final Method override = ItemMeta.class.getMethod("setEnchantmentGlintOverride", Boolean.class);
      override.invoke(meta, Boolean.TRUE);
      return;
    } catch (final ReflectiveOperationException | RuntimeException ignored) {
    }
    final Enchantment enchantment;
    try {
      enchantment = Enchantment.getByKey(NamespacedKey.minecraft("unbreaking"));
    } catch (final NoSuchMethodError | NoClassDefFoundError legacy) {
      final Enchantment durability = Enchantment.getByName("DURABILITY");
      if (durability != null) {
        meta.addEnchant(durability, 1, true);
      }
      return;
    }
    if (enchantment != null) {
      meta.addEnchant(enchantment, 1, true);
    }
  }

  private static MenuItem.Click click(final ClickType type) {
    switch (type) {
      case LEFT:
        return MenuItem.Click.LEFT;
      case RIGHT:
        return MenuItem.Click.RIGHT;
      case SHIFT_LEFT:
        return MenuItem.Click.SHIFT_LEFT;
      case SHIFT_RIGHT:
        return MenuItem.Click.SHIFT_RIGHT;
      default:
        return MenuItem.Click.OTHER;
    }
  }

  private void run(final Player player, final Runnable task) {
    this.tasks.run(player, task);
  }

  private void global(final Runnable task) {
    this.tasks.global(task);
  }

  private static @Nullable Player player(final User<?> user) {
    final Object base = user.base();
    return base instanceof Player ? (Player) base : null;
  }

  public static boolean atLeast(final String version, final int... minimum) {
    final String[] parts = version.split("[^0-9]+");
    for (int i = 0; i < minimum.length; i++) {
      final int value = i < parts.length && !parts[i].isEmpty() ? Integer.parseInt(parts[i]) : 0;
      if (value != minimum[i]) {
        return value > minimum[i];
      }
    }
    return true;
  }

  private static final class Holder implements InventoryHolder {
    private Menu menu;
    private Inventory inventory;

    Holder(final Menu menu) {
      this.menu = menu;
    }

    boolean show(final Menu next, final Function<MenuItem, ItemStack> stacks) {
      if (next.rows() * 9 != this.inventory.getSize() || !next.title().equals(this.menu.title())) {
        return false;
      }
      this.menu = next;
      for (int slot = 0; slot < this.inventory.getSize(); slot++) {
        final MenuItem item = next.item(slot);
        this.inventory.setItem(slot, item == null ? null : stacks.apply(item));
      }
      return true;
    }

    @Override
    public @NonNull Inventory getInventory() {
      return this.inventory;
    }
  }
}
