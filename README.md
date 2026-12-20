# Spiral-SMP-Essentials

Make your Minecraft SMPs fun and easier while still keeping the vanilla feel.

## Requirements

- **Minecraft / Server Version:** Paper / Purpur / Folia 1.20.6 – 26.4.1+
- **Java:** Java 21+ (Java 25 for Minecraft 26.x)
- _Note: Compatible with Geyser and Floodgate._

---

## Features

- **Combat Logging:** Prevents players from running escape commands (like `/spawn` or `/tpa`) while in combat.
- **Command Warmups & Cooldowns:** Configurable delays and cooldowns for teleport commands.
- **Automated Backups:** Zip your server's data at configurable intervals with a maximum retention limit.
- **World Management:** Restrict access to the Nether and The End with simple toggles.
- **AFK Management:** Automatically kicks players who are inactive for too long.
- **Administration Tools:** `/warn`, `/warncount`, `/clearwarns`, `/mute`, `/unmute`, `/ban`, `/tempban`, `/unban`, `/kick`, `/vanish`, `/fly`, `/inventory`, `/sethub`.
- **Social & Info:** `/msg`, `/reply`, `/ignore` (`/block`), `/rules`, `/discord`.
- **Teleportation:** `/tpa`, `/home`, `/sethome`, `/delhome`, `/hub`, `/rtp`.

---

## Commands & Permissions

### Player Commands

| Command                    | Aliases                   | Description                                                      |
| :------------------------- | :------------------------ | :--------------------------------------------------------------- |
| `/spiralsmp help [page]`   | —                         | View all available commands.                                     |
| `/spiralsmp info`          | —                         | View plugin version and details.                                 |
| `/ping`                    | —                         | Check your current latency.                                      |
| `/playertime`              | `/playtime`, `/pt`        | Check your total playtime.                                       |
| `/rules`                   | —                         | View the server rules (auto-disabled if `rules` is empty).       |
| `/discord`                 | —                         | View the Discord link (auto-disabled if `discord-link` is empty).|
| `/msg <player> <message>`  | `/tell`, `/w`, `/whisper` | Send a private message to an online player.                      |
| `/reply <message>`         | `/r`                      | Reply to your last private message partner.                      |
| `/ignore <player\|list>`   | `/block`                  | Ignore or unignore a player's chat, `/msg`, and `/tpa` requests. |
| `/tpa <player>`            | —                         | Send a teleport request.                                         |
| `/tpaccept [player]`       | —                         | Accept a teleport request.                                       |
| `/tpdeny [player]`         | —                         | Deny a teleport request.                                         |
| `/tpcancel [player]`       | —                         | Cancel an outgoing teleport request.                             |
| `/home`                    | `/base`                   | Teleport to your saved home or respawn point.                    |
| `/sethome`                 | —                         | Save your current location as your personal home.                |
| `/delhome`                 | —                         | Delete your saved personal home.                                 |
| `/hub`                     | `/spawn`, `/lobby`        | Teleport to the server hub or world spawn.                       |
| `/rtp`                     | `/randomtp`               | Randomly teleport to a safe Overworld location.                  |

### Admin Commands

| Command                                        | Aliases             | Description                                     | Permission                  |
| :--------------------------------------------- | :------------------ | :---------------------------------------------- | :-------------------------- |
| `/spiralsmp reload`                            | —                   | Reload `config.yml` into memory.                | `spiralsmp.admin`           |
| `/spiralsmp config list`                       | —                   | View the status of all modules.                 | `spiralsmp.admin`           |
| `/spiralsmp config module <name> <true/false>` | —                   | Enable or disable modules in-game.              | `spiralsmp.admin`           |
| `/warn <player> <reason>`                      | —                   | Issue a warning to a player and notify them.    | `spiralsmp.warn.admin`      |
| `/warncount <player>`                          | `/warnings`         | Check warnings and recent history for a player. | `spiralsmp.warn.admin`      |
| `/clearwarns <player>`                         | `/unwarn`           | Clear all warnings for a player.                | `spiralsmp.warn.admin`      |
| `/mute <player> [minutes]`                     | —                   | Mute a player permanently or temporarily.       | `spiralsmp.mute.admin`      |
| `/unmute <player>`                             | —                   | Remove a player's mute.                         | `spiralsmp.unmute.admin`    |
| `/ban <player> [reason]`                       | —                   | Permanently ban a player.                       | `spiralsmp.ban.admin`       |
| `/tempban <player> <minutes> [reason]`         | —                   | Temporarily ban a player.                       | `spiralsmp.ban.admin`       |
| `/unban <player>`                              | `/pardon`           | Unban a player.                                 | `spiralsmp.ban.admin`       |
| `/kick <player> [reason]`                      | —                   | Kick a player from the server.                  | `spiralsmp.kick.admin`      |
| `/vanish`                                      | `/v`                | Hide from players, tablist, `/msg`, and `/tpa`. | `spiralsmp.vanish.admin`    |
| `/fly [player]`                                | —                   | Toggle flight mode for yourself or a target.    | `spiralsmp.fly.admin`       |
| `/inventory <player>`                          | `/invsee`, `/inv`   | View and edit a player's inventory live.        | `spiralsmp.inventory.admin` |
| `/sethub`                                      | —                   | Set the server hub teleport location.           | `spiralsmp.hub.admin`       |
| `/backup`                                      | —                   | Force a manual server backup.                   | `spiralsmp.backup.admin`    |
| `/autobackup <start\|stop>`                    | —                   | Start or stop scheduled auto-backups.           | `spiralsmp.backup.admin`    |

### Additional Permissions

- `spiralsmp.vanish.see` — See vanished staff in-world, in tablist, in tab-completion, and via `/msg` or `/tpa`.
- `spiralsmp.ignore.bypass` — Prevent other players from blocking your chat, `/msg`, or `/tpa` requests.
- `spiralsmp.punish.exempt` — Protect a player from non-OP moderation actions (`/ban`, `/tempban`, `/kick`, `/mute`, `/warn`).
- `spiralsmp.afk.bypass` — Exempt a player from automatic AFK kicks.

---

## Configuration (`config.yml`) & Data Files

The plugin generates a default `config.yml` on the first run. Persistent player state is stored automatically in `plugins/Spiral-SMP-Essentials/`:
- `data.yml` — Player warning counts and history
- `mutes.yml` — Active temporary and permanent mutes
- `ignores.yml` — Player ignore/block lists
- `locations.yml` — Saved `/sethub` and `/sethome` coordinates

```yaml
# Modules (Enable / Disable commands or systems)
modules:
  backups: true
  rtp: true
  tpa: true
  home: true
  hub: true
  combat-log: true
  afk-kicker: true
  tablist: true
  end-blocker: false
  nether-blocker: false
  rules: true
  discord: true
  ignore: true

# General Settings
server-name: "Server Name"

# Command Settings
command-cooldowns:
  rtp: 120
  home: 5
  hub: 5

command-warmups:
  rtp: 5
  home: 5
  hub: 5

combat-cooldown-seconds: 10

# AFK Settings
afk:
  kick-minutes: 15

# RTP Settings
rtp:
  min-radius: 500
  max-radius: 5000

# TPA Settings
tpa-expiration-seconds: 120

# Tablist Settings
tablist-update-interval-seconds: 5
tablist-server-name: "Server Name"

# Backup Settings
backup:
  interval-minutes: 240
  max-limit: 4
  exclude:
    - "libraries"
    - "versions"
    - "cache"
    - "bundler"
    - "logs"

# Rules Settings (leave empty [] to disable /rules)
rules: []

# Discord Settings (leave empty "" to disable /discord)
discord-link: ""
```
