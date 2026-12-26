<img src="assets/banner.png" alt="TabTPS Enhanced">

<p align="center">
  <a href="https://modrinth.com/plugin/tabtps-folia"><img src="https://img.shields.io/modrinth/dt/tabtps-folia?logo=modrinth&label=Downloads&color=0B3D2E" alt="Modrinth downloads"></a>
  <a href="https://github.com/MCbabel/TabTPS-Enhanced/releases/latest"><img src="https://img.shields.io/github/v/release/MCbabel/TabTPS-Enhanced?logo=github&label=Release&color=0B3D2E" alt="Latest release"></a>
  <a href="https://deepwiki.com/MCbabel/TabTPS-Enhanced"><img src="https://img.shields.io/badge/Ask-DeepWiki-0B3D2E?logo=data:image%2Fpng;base64,iVBORw0KGgoAAAANSUhEUgAAACAAAAAgCAYAAABzenr0AAAACXBIWXMAAAPoAAAD6AG1e1JrAAACIUlEQVRYw%2B2XP2gUQRTGv7d3JhYWQawkIBaCVWzETos0gmAnVoKNTSoLK0E7EQQrC20sBVFBtLPQRgTBtBaKjYgIQUSxiJq7fT%2BLvCGPJZdNLt4dQj5Y3u7sznzfzLw%2Fs9IO%2FicANiniCujEfWdsQgBLxAbsbraPZcmBfcAt4DNwKQsZNfEUsAB8YRV12LfA6ZHuedg7AO7ed%2Fc%2BUBcbQhbiu%2B6wXIM6EnZWkszMJe2Ke0n6I2la0v51hFeSMLN6OwIK6jJwEBdUYb2MAxRSz6sY4geiahFgLe1Hwq6YWe3us8AN4FQQU4QM64SPY69Xyr43fADgNjAPXHb3peSsD4FDQ0VLEjAHvIhBPS6AHvA1bBO9JPAXcHFbIRtJ5yzwIQZ9CZwAusDJENIkLqsG8DpNyIZJwSUk9wLHgakcesC1JCCjiHm1kYDNOEjptCxpSVK%2F8f73OFLxPLAYM3oCzEX7MXf%2FlJbc%2F8kWpA4HgQdpYI9IWAbeh83whi84cHXL%2B58EPBoQhnmm94EzwE3gZ2p%2FDhzdbhg%2BTaRr01x7ftb4%2FjBwFzjXrCvDpmLW9crVLNeR9CaapoGemb2TdCERW1tNaBNQ8jktwmozqwtpqRNtdWAjARYk39IS12ZWRX7vmJmA71nQZgi36gN7gCvAj5xc3P0jcH7kx7Ik5IC73wsh14GZsZySow5002l4Jr0b6%2Bm4eSyvpAn8lEzsx2QHo8RfUrlN%2BuPq4ksAAAAASUVORK5CYII%3D" alt="Ask DeepWiki"></a>
  <a href="license.txt"><img src="https://img.shields.io/github/license/MCbabel/TabTPS-Enhanced?label=License&color=0B3D2E" alt="MIT license"></a>
</p>

![TabTPS showing TPS and MSPT in the boss bar, action bar and tab list while a server lags and recovers](assets/media/showcase.gif)

Shows TPS, MSPT and other server stats in the tab list, action bar and boss bar. On Folia every player sees the values of the region they are in, not a server-wide average.

TabTPS Enhanced (formerly TabTPS Folia) started as a Folia fork of [TabTPS by jpenilla](https://github.com/jpenilla/TabTPS). Since 1.2.0 it also runs on Canvas, Paper, Purpur, Leaf and Spigot, since 1.3.0 as a Forge mod and since 1.5.0 as a Fabric mod. Version 1.6.0 adds NeoForge and SpongeVanilla.

Download: [Modrinth](https://modrinth.com/plugin/tabtps-folia) or [GitHub releases](https://github.com/MCbabel/TabTPS-Enhanced/releases)

Website and documentation: [tabtps.mcbabel.de](https://tabtps.mcbabel.de/) ([docs](https://tabtps.mcbabel.de/docs))

## Platforms

### Plugin

Use `tabtps-enhanced-*.jar` in `plugins/`. The main range is Minecraft **1.20 – 26.4.1**. Older Paper builds are listed individually below. Use the Java version required by your server. The old Paper tests used Java 8 through 1.16.5 and Java 17 on 1.18.2 and 1.19.4.

| Server | Tick data | Tested on |
|---|---|---|
| [Folia](https://papermc.io/software/folia) | per region | 1.20.1, 1.20.2, 1.20.4, 1.20.6, 1.21.4, 1.21.5, 1.21.6, 1.21.8, 1.21.11, 26.1.2, 26.2, 26.3 |
| [Canvas](https://canvasmc.io) (Folia fork) | per region | 26.3, 26.4, 26.4.1 (alpha) |
| [Paper](https://papermc.io/software/paper) | global | 1.8.8, 1.12.2, 1.16.5, 1.18.2, 1.19.4, 1.20.1, 1.21.11, 26.1.2, 26.2, 26.3, 26.4, 26.4.1 |
| [Purpur](https://purpurmc.org) | global | 1.20.1, 1.21.4, 1.21.10, 26.1.2, 26.2, 26.3, 26.4, 26.4.1 |
| [Leaf](https://www.leafmc.one) | global | 1.21.4, 26.1.2, 26.2, 26.3 |
| [Spigot](https://www.spigotmc.org) | global | 1.20.1, 1.21.1, 1.21.4, 26.1.2, 26.2, 26.3, 26.4, 26.4.1 |

The plugin detects at startup whether the server ticks regions and picks its tick data source accordingly. Spigot has no Paper API, so there the global TPS/MSPT are read directly from the server.

### Forge mod

Use the `mc26.1-26.3` Forge jar for Minecraft 26.1 through 26.3, including 26.1.1 and 26.1.2. Use `mc26.4-26.4.1` for 26.4 and 26.4.1. Forge 1.20.1 has its own jar.

| Minecraft | Forge builds tested | Java | Tested on |
|---|---|---|---|
| 26.4.1 | 68.0.1, 68.0.2 | 25 | dedicated server, singleplayer on 68.0.1 |
| 26.4 | 67.0.6, 67.0.8 | 25 | dedicated server |
| 26.3 | 66.1.12, 66.1.13 | 25 | dedicated server, singleplayer on 66.1.12 |
| 26.2 | 65.1.9, 65.1.10 | 25 | dedicated server |
| 26.1, 26.1.1, 26.1.2 (one jar) | 62.0.9, 63.0.2, 64.1.7, 64.1.8 | 25 | dedicated server |
| 1.20.1 | 47.4.29 | 17 | dedicated server, singleplayer |

For 26.2 use Forge 65.1.8 or later. Forge 65.1.7 crashes during dedicated server startup even without mods.

Put the jar into the `mods/` folder. It only runs on the server side: players do not need it to join a server, and in singleplayer it runs on the built-in server. The config lives in `config/tabtps/`. Permissions go through Forge's permission API, so permission mods that hook into it (for example LuckPerms) can grant them; without one, the display and command permissions default to operators. In singleplayer the world owner always has every permission, so the displays work without cheats.

### NeoForge mod

Install the matching `tabtps-neoforge-*.jar` in `mods/`. NeoForge uses its own permission API. The world owner in singleplayer and operators on a dedicated server have access by default.

| Minecraft | File label | Java |
|---|---|---|
| 1.21.1 or 1.21.11 | `mc1.21.1` or `mc1.21.11` | 21 |
| 26.1, 26.1.1, 26.1.2, 26.2, 26.3 | `mc26.1-26.3` | 25 |
| 26.4, 26.4.1 | `mc26.4-26.4.1` | 25 |

**[NeoForge issue #3879](https://github.com/neoforged/NeoForge/issues/3879)** can disconnect players during login on the 26.4 series. Non-NeoForge clients may see “Network Protocol Error” while the server logs `neoforge:vanilla_filter`. We reproduced it with vanilla clients on 26.4.1.4-beta and 26.4.1.5-beta, including an empty server on the latter. A matching NeoForge client connected in our tests without TabTPS on the client. Check first joins and reconnects before updating a live server.

### SpongeVanilla

Use `tabtps-sponge-mc26.4.1-*.jar` in `mods/` on SpongeVanilla 26.4.1 (API 22, Java 25). It uses Sponge permissions and keeps its settings in `config/tabtps/`. Support is experimental and limited to this Minecraft version.

### Fabric mod

For **TabTPS 1.6.0 and earlier**, download the Fabric jar marked with your Minecraft version or version range.

**Builds after 1.6.0** use a single `tabtps-fabric-<version>.jar` for all Minecraft versions listed below. Remove the old TabTPS jar from `mods/` when updating. Keep your settings in `config/tabtps/`.

Both formats require [Fabric API](https://modrinth.com/mod/fabric-api) for your Minecraft version. These tests used Fabric Loader 0.20.1.

| Minecraft | Fabric API tested | Java | Tested on |
|---|---|---|---|
| 26.4.1 | 0.170.0, 0.170.1 | 25 | dedicated server, singleplayer |
| 26.4 | 0.169.4+26.4 | 25 | dedicated server |
| 26.3 | 0.169.4+26.3 | 25 | dedicated server |
| 26.2 | 0.161.2+26.2 | 25 | dedicated server |
| 26.1, 26.1.1, 26.1.2 (one jar) | 0.155.5+26.1.2 | 25 | dedicated server |
| 1.21.11 | 0.141.7 | 21 | dedicated server |
| 1.21.10 | 0.138.4 | 21 | dedicated server |
| 1.21.8 | 0.136.1 | 21 | dedicated server |
| 1.21.4 | 0.119.4 | 21 | dedicated server |
| 1.21.1 | 0.116.19 | 21 | dedicated server |
| 1.20.1 | 0.92.13 | 17 | dedicated server |

Like the Forge mod it only runs on the server side and keeps its config in `config/tabtps/`. Permissions go through the [fabric-permissions-api](https://github.com/lucko/fabric-permissions-api) when a mod like LuckPerms provides it; without one, the display and command permissions default to operators, and in singleplayer the world owner has every permission.

### Velocity

An optional Velocity plugin shows the TPS, MSPT and player counts of all backend servers on the proxy with `/networktps` (alias `/ntps`, permission `tabtps.network`). It targets Velocity 3.4 and newer. Tested on 3.5.1, 4.3.1, 4.4.1 and 4.4.2-SNAPSHOT. Both 4.4 builds were tested with a 26.4.1 player and a Canvas 26.4.1 backend.

1. Put `tabtps-velocity-*.jar` into the proxy's `plugins/` folder.
2. On every backend server that runs the TabTPS plugin, set `send-stats-to-proxy=true` in `main.conf` and run `/tabtps reload`.

The backends send their values every 5 seconds through a player connection, so a server without players shows its last known values with their age, or `no data`. Only the Bukkit plugin sends data to Velocity. Messages on that channel that come from a client instead of a backend server are dropped.

![/networktps on the proxy](assets/media/network.png)

## Features

### Regional TPS/MSPT

On Folia, each player sees the TPS and MSPT of **their current region**, not a global average. When a player moves between regions, the displayed values update automatically.

On servers without regions (Paper, Purpur, Leaf, Spigot) there is a single global tick loop, so `tps` and `mspt` show the server-wide values. Modules that cannot work on a server, like the region modules without regions, are left out of the displays and are not offered in the settings menu.

### Modules

These modules can be used in display configs:

| Module | Description | Without regions |
|---|---|---|
| `tps` | TPS of the player's current region | global TPS |
| `mspt` | MSPT of the player's current region | global MSPT |
| `lowest_region_tps` | Lowest TPS across all active regions | left out |
| `median_region_tps` | Median TPS across all active regions | left out |
| `highest_region_tps` | Highest TPS across all active regions | left out |
| `ping` | Player ping | same |
| `cpu` | CPU usage | same |
| `memory` | Memory usage | same |
| `players` | Online player count | same |
| `uptime` | Time since the server started, e.g. `14:15:16` or `4d 14:15:16` | same |
| `time` | Real time of the server, format set by `time-format` in `main.conf` (default `HH:mm`) | same |
| `date` | Date of the server, format set by `date-format` in `main.conf` (default `yyyy-MM-dd`) | same |
| `world_time` | Time of day in the player's world, e.g. `06:00` at sunrise | same |
| `mob_caps` | Mob cap usage of the player's world for every category | left out on Folia and Canvas |
| `mob_cap_<category>` | One category, e.g. `mob_cap_monster`, `mob_cap_creature` | left out on Folia and Canvas |

Mob cap categories: `monster`, `creature`, `ambient`, `axolotls`, `underground_water_creature`, `water_creature`, `water_ambient`. On Forge, NeoForge, Fabric and Sponge the values come straight from Minecraft's spawner, on Paper, Purpur, Leaf and Spigot they are counted once a second from the server's entities and the chunks around players. Folia ticks mob caps per region and does not allow counting a whole world, so there the mob cap modules are left out.

### Live Information Displays

#### Tab menu
* Command: ``/tabtps toggle tab``
* ![tab menu](assets/media/tab-list.png)

#### Action bar
* Command: ``/tabtps toggle actionbar``
* ![action bar](assets/media/action-bar.png)

#### Boss bar
* Command: ``/tabtps toggle bossbar``
* ![boss bar](assets/media/boss-bar.png)
* Under load it changes color and fills up: ![boss bar under load](assets/media/boss-bar-lag.png)

Configure display modules and themes in `plugins/TabTPS/display-configs/` and `plugins/TabTPS/themes/` (`config/tabtps/` on Forge, NeoForge, Fabric and Sponge).

### Optional settings

Everything below is off by default; without changing a config TabTPS behaves exactly like before.

#### Custom text
Each display has a `format` (tab list: `header-format` and `footer-format`) that replaces its module list with your own [MiniMessage](https://docs.advntr.dev/minimessage/format.html) text. Module names work as tags for their value, `<name_label>` gives the translated label:
```hocon
format="<gray>The server runs at <tps> TPS, your ping is <ping>, up for <uptime>"
footer-format="<tps_label>: <tps> <dark_gray>| <gray><mob_caps_label>: <mob_cap_monster>"
```

#### More color levels
Themes take optional `tps-levels` and `mspt-levels`, the boss bar takes optional `levels` by fill percent:
```hocon
tps-levels=[{threshold=19.5, color=green, secondary-color=dark_green}, {threshold=17, color=yellow, secondary-color=gold}, {threshold=0, color=dark_red, secondary-color=red}]
levels=[{percent=0, color=BLUE}, {percent=30, color=GREEN}, {percent=60, color=YELLOW}, {percent=90, color=RED}]
```
The boss bar also follows `/tick rate` on servers that support it, so a full bar always means the target tick time.

#### Boss bar delay
`login-delay-seconds` in the boss bar settings waits that many seconds after a player joins before the boss bar appears, e.g. so boss bars of other plugins come first.

#### Plain console output
`console-colors=false` in `main.conf` turns off colors and gradients for command output in the server console. In the console `/memory` also prints the used, allocated and maximum memory behind each bar.

#### Lag alerts
Set `enabled=true` in the `lag-alerts` section of `main.conf` to get a warning when the server lags for a while. Players with `tabtps.lagalert` (operators by default) get a chat message, the console gets a log line, and a Discord webhook can get a message too:
```hocon
lag-alerts {
    enabled=true
    tps-below=15.0
    mspt-above=0
    seconds=30
    cooldown-seconds=300
    notify-recovery=true
    discord-webhook=""
}
```
`tps-below` and `mspt-above` set the limits, 0 turns that check off. The server has to stay past a limit for `seconds` before an alert goes out, and after an alert the next one waits at least `cooldown-seconds`. On Folia and Canvas the slowest region counts for the TPS check and the busiest region for the MSPT check. The alert names the busiest region, because regions share their tick threads: when one region is overloaded, the TPS of the others drop too, so the region with the lowest TPS is often not the cause.

`commands` runs console commands when an alert goes out, for example to start a [spark](https://spark.lucko.me) profile of the lag. `<tps>` and `<mspt>` are replaced with the values that set off the alert:
```hocon
lag-alerts {
    commands=["spark profiler start --timeout 60"]
}
```

![lag alert in chat](assets/media/lag-alert.png)

#### Own messages and prefix
You can override the messages listed in `messages/messages.properties`. On the first start TabTPS writes `messages/messages.properties` (in `plugins/TabTPS/`, `config/tabtps/` on Forge, NeoForge, Fabric and Sponge) with all messages commented out. Remove the `#` in front of a line and change its text; for other languages copy the file to e.g. `messages_de_DE.properties`. `/tabtps reload` loads the changes. The prefix in front of chat messages is `prefix` in `main.conf`, in MiniMessage format.

New installations use green (`#4ADE80`) and teal (`#14B8A6`) for the prefix and command accents. Updates keep your saved colors. To use the new defaults, remove `prefix` and the two entries `primary` and `alternate-highlight` inside `help-colors` from `main.conf`, then run `/tabtps reload`. Performance colors are set separately in `themes/`.

#### Decimal places
`decimal-places` in `main.conf` (0 to 4, default 2) sets how many decimal places TPS, MSPT and the other values show.

#### Turning off commands
`disabled-commands` in `main.conf` turns off single commands, e.g. `disabled-commands=["ping", "pingall"]` when another plugin provides `/ping`. Disabling an alias like `mspt` keeps `/tickinfo` available. Disabling the main command also disables its aliases. With `gui` disabled, `/tabtps` opens help. Restart the server after changing the command list.

### Settings menu

`/tabtps gui`, or just `/tabtps`, opens a menu that changes the settings right in the game: the displays with their modules, theme and custom text, the lag alerts, the general options and your own displays. Everything is written to the config files and reloaded right away. Permission `tabtps.gui` (operators by default).

On Minecraft 1.21.6 and newer it uses Minecraft's dialog screens, on older versions a chest menu. The same goes for the mods: dialogs on 26.x, a chest menu on Forge 1.20.1. `gui-style` in `main.conf` can force one of them (`auto`, `dialog` or `chest`); where dialogs work, "Menu style" under General in the menu changes it too. The chest menu shows your current TPS and MSPT live on its main page, and `menu-sounds=true` (or "Sounds in the chest menu" under General) plays a sound when you switch pages or save. Text values like the Discord webhook are typed in a text field in the dialog, or in chat when using the chest menu. A Discord webhook that is already set shows as `(hidden)`, so its token is not visible in the game; leaving it like that keeps the saved URL.

![Changing modules and lag alerts in the settings menu](assets/media/gui.gif)

| Dialog (1.21.6+) | Chest menu |
|---|---|
| ![settings dialog](assets/media/gui-dialog.png) | ![settings chest menu](assets/media/gui-chest.png) |

### PlaceholderAPI

If [PlaceholderAPI](https://modrinth.com/plugin/placeholderapi) is installed, TabTPS registers these placeholders by itself (plugin only):

| Placeholder | Value |
|---|---|
| `%tabtps_tps%`, `%tabtps_tps_5s%`, `_1m`, `_5m`, `_15m` | TPS (of the player's region on Folia) |
| `%tabtps_mspt%` | MSPT (of the player's region on Folia) |
| `%tabtps_ping%` | Player ping |
| `%tabtps_players%`, `%tabtps_max_players%` | Player count |
| `%tabtps_uptime%` | Server uptime |
| `%tabtps_time%`, `%tabtps_date%` | Real time and date, formatted like the modules |
| `%tabtps_world_time%` | Time of day in the player's world |
| `%tabtps_lowest_region_tps%`, `%tabtps_median_region_tps%`, `%tabtps_highest_region_tps%` | Region TPS on Folia, `N/A` elsewhere |
| `%tabtps_cpu_system%`, `%tabtps_cpu_process%` | CPU usage in percent |
| `%tabtps_memory_used%`, `%tabtps_memory_allocated%`, `%tabtps_memory_max%` | Memory in MB |

Add `_colored` to `tps`, `mspt`, `ping` and the region placeholders to get TabTPS' colors, e.g. `%tabtps_tps_colored%`.

### MiniPlaceholders

If [MiniPlaceholders](https://modrinth.com/plugin/miniplaceholders) 2.x or 3.x is installed, the same values are available as MiniMessage tags (plugin only): `<tabtps_tps>`, `<tabtps_mspt>`, `<tabtps_ping>`, `<tabtps_uptime>` and so on, with the same names as the PlaceholderAPI list above. `_colored` works here too, e.g. `<tabtps_tps_colored>`.

### Text Placeholder API (Fabric)

If [Text Placeholder API](https://modrinth.com/mod/placeholder-api) is installed next to the Fabric mod, the same values are available as `%tabtps:tps%`, `%tabtps:mspt%`, `%tabtps:world_time%` and so on, with the same names as the PlaceholderAPI list above, including the `_colored` variants.

### Commands

![Running /tickinfo, /tabtps regions and /memory in chat](assets/media/commands.gif)

#### Tick Info command
* Command: ``/tickinfo`` or ``/mspt`` (on Paper-based servers ``/mspt`` is Paper's own command)
* On Folia and Canvas: region TPS overview (Lowest/Median/Highest). Without regions: the standard tick time breakdown
* Permission required: ``tabtps.tps``
* `/tickinfo spikes` shows how many recent ticks took longer than the current tick budget, plus P95, P99 and the longest tick in milliseconds. At 20 TPS the budget is 50 ms. P95 means 95% of the recorded ticks finished within that time. The command uses the latest 100 tick durations where the server exposes them. It is hidden on Folia and Canvas because their regional averages cannot tell you how long individual ticks took.
* ![tps command](assets/media/tickinfo.png)

#### Memory command
* Command: ``/memory``, `/mem`, or ``/ram``
* Permission required: ``tabtps.tps``
* ![memory command](assets/media/memory.png)

#### Ping command
* Commands: ``/ping``, `/ping [username]`, or ``/pingall [page]``
* `/pingall` lists ten players per page in alphabetical order by username, ignoring case. Ping changes do not move players between pages.
* Permissions: ``tabtps.ping`` to view your own ping, ``tabtps.ping.others`` to view other users ping.
* On the plugin, players that are hidden from you (for example by a vanish plugin) are left out of ``/ping`` and ``/pingall``.

#### Toggle commands
* Commands: ``/tabtps toggle tab``, ``/tabtps toggle actionbar``, ``/tabtps toggle bossbar``, each optionally with a player name, e.g. ``/tabtps toggle bossbar Steve``
* Permission ``tabtps.toggle.others`` is needed to toggle displays of other players
* Works with ``/execute as <player> run tabtps toggle ...`` from command blocks, the console or data packs; the permissions of whoever runs the command count

#### Mob caps command
* Command: ``/tabtps mobcaps``
* Lists the mob caps of every world and category
* Permission required: ``tabtps.mobcaps``

#### Regions command
* Command: ``/tabtps regions [count]``, only on Folia and Canvas
* Lists the regions with the highest load (10 by default), with world, center, TPS, MSPT, utilisation and their chunk, player and entity counts
* Click a line to teleport to the center of that region, which needs ``tabtps.regions.teleport``
* Permission required: ``tabtps.regions``
* ![regions command](assets/media/regions.png)

#### Settings menu command
* Command: ``/tabtps gui`` or just ``/tabtps`` (shows the help without ``tabtps.gui``)
* Opens the settings menu, see [Settings menu](#settings-menu)
* Permission required: ``tabtps.gui``, reloading from the menu also needs ``tabtps.reload``

#### Reload command
* Command: ``/tabtps reload``
* Permission required: ``tabtps.reload``

### Metrics

The plugin sends anonymous usage statistics to [bStats](https://bstats.org). Server owners can turn this off in `plugins/bStats/config.yml`.

### Update checker

On startup TabTPS asks Modrinth once whether a newer version exists for your platform and Minecraft version. If there is one, it prints a hint in the console, and players with the `tabtps.updatenotify` permission (operators by default) get a short chat message with a download link when they join. `update-notify-on-join=false` in `main.conf` turns off the chat message, `update-checker=false` turns off the whole check.

## Building

```bash
./gradlew :tabtps-folia:shadowJar
```

The built JAR will be at `folia/build/libs/tabtps-enhanced-*.jar`.

Build the Forge mods with `./gradlew :tabtps-forge-26-1-26-3:build :tabtps-forge-26-4:build :tabtps-forge-1-20-1:build`. The output is in `forge/<range>/build/libs/tabtps-forge-mc<range>-*.jar`. The 1.20.1 jar uses Forge's runtime (SRG) names. The `-mojmap` jar next to it is only for Forge's development client.

Run `./gradlew build --no-parallel --max-workers=2` with JDK 25 for all targets. The ready-to-install jars are collected in `build/libs/`. Build just the universal Fabric jar with `./gradlew :tabtps-fabric:build`. For one NeoForge or Sponge target, use e.g. `./gradlew :tabtps-neoforge-26-4:build` or `./gradlew :tabtps-sponge-26-4-1:build`.

Minecraft 26.4 and 26.4.1 require serializable arguments, suggestions and permissions. The 26.4 adapters in `mod/src/26.4/` use Minecraft's argument factories and `SuggestionProviders.serverOnly`. Fabric also supplies a permission predicate. Forge cannot express a per-player Forge permission in the command tree. TabTPS checks the original permission with the actual sender before execution and when providing suggestions. Earlier versions register the original cloud command nodes.

The Minecraft adapters share their code in `mod/`. Each Fabric adapter is compiled for its own Minecraft target, remapped for 1.x and packaged in a separate Java package. The Fabric entrypoint loads only the matching adapter. The supported versions in `fabric.mod.json`, Modrinth and CurseForge come from the same [target definitions](gradle/build-logic/src/main/kotlin/ext.kt). Only the combined Fabric jar is published.

The Velocity plugin builds with `./gradlew :tabtps-velocity:build` into `velocity/build/libs/tabtps-velocity-*.jar`. It does not depend on the other modules; the backend plugin and the proxy only share the `tabtps:stats` plugin message format: a protocol byte (1), TPS and MSPT as doubles, online and maximum players as ints, the number of regions as int and the lowest region TPS as double (both -1 without regions), the uptime in seconds as long and the server software as a UTF string.

The settings menu is built once in `common` and handed to the platform either as dialog JSON or as an abstract chest menu. Folia does not register the vanilla `/dialog` command, so on Paper and Folia the plugin parses the dialog with Minecraft's own codec and sends the show-dialog packet through reflection; on Spigot it falls back to `/dialog show`. Saving goes through `/tabtps gui apply`, filled in by the dialog's `dynamic/run_command` action, because a registered command passes the client's check for commands sent from dialogs without a confirmation screen.

MiniPlaceholders works with the server's own Adventure classes, while the plugin ships a relocated copy of Adventure. The hook therefore goes through reflection and a proxy for MiniPlaceholders' resolver interface, and hands the values over as MiniMessage text.

### Notes on the build

The plugin compiles against `folia-api` 1.20.1 and targets Java 8 for older Paper servers. Newer Folia internals are only reached through
reflection, and the reflection goes through names that are the same on every version: Bukkit worlds,
`CraftWorld#getHandle` and Folia's own `io.papermc.paper.threadedregions` classes. That matters
because Folia up to 1.20.4 runs with obfuscated Spigot names, and the CraftBukkit package carries a
version suffix there. `com.mojang:brigadier` is a separate compile-only dependency because the
1.20.1 API does not ship it yet.

The plugin shades and relocates its own Adventure 4, because neither `adventure-platform-bukkit`
(4.4.1 is the newest) nor `cloud-minecraft-extras` (2.0.1) has an Adventure 5 release yet, while
Folia moved to Adventure 5 in 26.2. That is why `net.kyori` and `org.slf4j` are excluded from the
`folia-api` dependency: every library that `shadowJar` relocates has to be compiled against the
exact version that gets bundled. Compiling against a 26.2+ API does not work for the same reason,
because `Player` there extends Adventure 5 types such as `ObjectContentsLike`. Revisit this once
`adventure-platform-bukkit` and `cloud-minecraft-extras` ship Adventure 5 builds.

### Testing

`testservers/test.sh` starts real servers with the built jar, runs the TabTPS console commands and prints one result line per server. It downloads each server from `testservers/servers.txt` (Spigot through BuildTools), keeps only the log in `testservers/logs/` and deletes the server afterwards.

```bash
PLAYER_TEST=1 testservers/test.sh paper-26.4.1 forge-26.4.1 fabric-26.4.1 neoforge-26.4.1 sponge-26.4.1
testservers/test.sh all
```

For a default test run, `check-output.sh` checks the console responses for tick stats before and after reload, memory and ping. This includes a missing player and the console calling `ping` without a name. Velocity must respond to both `networktps` and `ntps`. A missing reply fails the test even if the server exits normally. Custom `PRESEED` configurations and `NO_JAR=1` skip those default message checks.

`PLAYER_TEST=1` adds a local Python 3 player to clean Minecraft 26.4 and 26.4.1 tests. It checks access before and after the test console grants operator status, a missing player, the settings dialog and the tab list. The probe only connects to loopback. Custom preseeded servers and runs without TabTPS skip this check.

To test AFK expiry on Fabric 26.4 or 26.4.1, set `EXTRA_PLUGINS` to a direct download URL for a matching Unplugged AFK jar and run `PLAYER_TEST=afk testservers/test.sh fabric-26.4.1`. The test player enables the tab display, runs `/unplug 1` and reconnects after the timer expires. The test checks the restored display, the settings menu and the server log.

`fabric-*` entries use the official Fabric launcher and verify the Fabric API download with SHA-512. `forge-*` and `neoforge-*` entries use their respective installers and put the mod into `mods/`. `testservers/forge-client` starts Forge's development client straight into a singleplayer world, for example `./gradlew -p testservers/forge-client runClient`, or with `-PforgeVersion=1.20.1-47.4.29 -PjavaVersion=17 -Pmappings=1.20.1` for 1.20.1. It loads whatever jar is in `testservers/forge-client/run/<forge version>/mods/` and expects a world called `tabtps-test` in `saves/`.

Releases are made entirely on GitHub. Raise `version` in `gradle.properties`, add the notes as `release-notes/<version>.md`, push, then run the **Release** workflow (Actions → Release → Run workflow). It builds the Bukkit, Sponge and Velocity plugins and the Forge, NeoForge and Fabric mods, creates the tag and the GitHub release with those jars, and uploads the same jars with the same notes to Modrinth, to Hangar (plugin and Velocity plugin) and to CurseForge (Forge, NeoForge and Fabric mods). The repository secrets `MODRINTH_TOKEN`, `HANGAR_TOKEN` and `CURSEFORGE_TOKEN` hold the API keys, and `curseforgeProjectId` in `gradle.properties` the CurseForge project; Hangar and CurseForge are skipped while their key is missing. To bring an already released version to Hangar or CurseForge later, run the workflow with one of the "existing release" modes. Locally every upload only runs as a dry run.

## Credits

- Original [TabTPS](https://github.com/jpenilla/TabTPS) by [jpenilla](https://github.com/jpenilla) (MIT License)
- Folia support by [MCbabel](https://github.com/MCbabel)

## License

[MIT License](license.txt) — Copyright (c) 2020-2024 Jason Penilla, Copyright (c) 2026 MCbabel
