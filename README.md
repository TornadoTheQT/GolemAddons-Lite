# GolemAddons

A client-side Fabric mod for **Minecraft 26.1.2**. Press **K** to open the GolemAddons menu. It has six cards. Selling, QoL, Combat, Visuals and Dungeons open a section: its pages are listed down the left, so you can switch between them in one click, and the page on the right scrolls smoothly when it is taller than your window. Every page in a section edits the same settings, saved when you leave the section (or with **Save**); **Undo changes** puts them back.

- **Selling**
  - **Mining Sell Rules**: highlights items matching your own regex rules, e.g. Enchanted Obsidian, on the sell screen.
  - **Dragon Seller**: highlights dragon armor, fragments and other dragon drops. You pick which dragons.
  - **Pet Seller**: highlights pets by rarity (the colour of the pet's name: white common, green uncommon, blue rare, purple epic, gold legendary, pink mythic), up to a level you set. No regex needed; nothing is picked by default.
  - **Sell Settings**: the sell screen title and hotbar protection, which all three use, plus the **Quick sell** key that runs your shop command.
- **QoL**
  - **Auto Clicker**: left-clicks at a random speed between two CPS values while you hold a key.
  - **Camera**: skip the front F5 view, set the third-person distance, and let the camera pass through blocks.
  - **Terminals**: Floor 7 terminal solvers with a compact, recolourable GUI that shows the answer.
  - **AFK Helper**: a dragon tracker HUD for /afk sessions, and an alert when a session is interrupted by a warp or disconnect.
  - **Keybinds**: keys or key combos that run one or more commands.
- **Combat**
  - **Riftborn Seraph**: anchor outlines and an attunement hint during the fight.
  - **Bonemerang HUD**: how many Bonemerangs in your hotbar are ready.
  - **Chat Cleaner**: hides the slayer messages that repeat every fight (hitshields, mechanics, splits, anchors, Soulcry), group by group, plus your own filters.
  - **Glacial Scythe**: hides the ice bolt's particles and draws one customizable line instead.
- **Visuals**
  - **Scoreboard**: your own version of the server's sidebar. Pick and drag the lines into any order, add your own text (colour codes and placeholders), and choose an animated theme.
  - **Cosmetics**: a custom name and cape that every other GolemAddons player sees, on any server, with a live preview of your player.
  - **Animations**: move, rotate, scale and re-time your first-person held item, with a live preview and shareable presets.
  - **World**: hide debuff screen effects, clear the Rift's purple haze, and dragon hit-part outlines.
  - **Meme Mode**: memes, a splash and your own sounds when your Special Zealot or Goop spawns and when you kill it, by what it dropped.
- **Dungeons**: the live map, a room tracker, room glow and outlines, solvers for every puzzle, key and blood room alerts, and Chest Roll and Chest Profit for reward chests.
- **Party Finder**: list and join GDrag and NDrag parties with other GolemAddons players on the same server, live. Also `/gapf`.

The bottom-left of the menu picks the **theme** for the whole mod. The bottom-right shows the version and a refresh button. Click the refresh button to check for updates (or to install one that is ready); click the version to open the update settings and changelog. A short note next to them says what happened.

The menu is drawn on a fixed 640×360 layout scaled to your window, so it fills the screen the same way at any GUI scale.

When you're on your NPC's sell screen, every stack the three sellers select is outlined in green, and a line beside the GUI counts them. Shift-click them to sell.

## Requirements

To play:
- Minecraft 26.1.2, Fabric Loader 0.20.1+, Fabric API
- Mod Menu is optional. If it's installed, you can also open the settings from it.

To build:
- [Git](https://git-scm.com/downloads)
- Any JDK 17 or newer on your `PATH` (or `JAVA_HOME`), e.g. [Temurin 21](https://adoptium.net/). This only launches Gradle. The mod itself compiles with Java 25, which Gradle downloads automatically into `~/.gradle/jdks` the first time (via the foojay toolchain resolver and `gradle/gradle-daemon-jvm.properties`).
- An internet connection for the first build: Gradle 9.8.2, Java 25, Minecraft 26.1.2 and the Fabric/Mod Menu dependencies are all downloaded and cached. The first build takes several minutes; later builds are fast.

Nothing else needs installing. The Gradle wrapper (`gradlew` / `gradlew.bat`) is in the repo.

## Build

Clone and build:

```bash
git clone https://github.com/TornadoTheQT/GolemAddons-Lite.git
cd GolemAddons-Lite
./gradlew build          # Windows PowerShell/cmd: .\gradlew.bat build
```

The mod jar is `build/libs/golemaddons-<version>.jar` (the `-sources.jar` next to it is not needed). Copy it into your `.minecraft/mods` folder, next to Fabric API. `build` also runs the unit tests; use `./gradlew build -x test` to skip them.

Other useful tasks:

| Command | What it does |
|---|---|
| `./gradlew runClient` | Starts a dev Minecraft client with the mod loaded (game files go in `run/`). |
| `./gradlew test` | Unit tests only. |
| `./gradlew runClientGameTest` | In-game smoke test: opens every menu and saves screenshots to `build/run/clientGameTest/screenshots`. |

**Version and cosmetics server:** the mod version (`version=`) and the cosmetics/party-finder server URL (`cosmetics_api_url=`) live in `gradle.properties`. The URL is baked into the jar at build time, so a jar built from this repo talks to the same server as everyone else. Set it blank to build a jar with cosmetics and the party finder off. You only need the [worker](worker/README.md) (Node.js + a Cloudflare account) if you want to change or redeploy the server, not to build the mod.

**IDE:** open the folder in IntelliJ IDEA as a Gradle project; it imports the run configurations automatically.

**Troubleshooting:**
- `Unsupported class file major version` or Gradle refusing to start: your launch JDK is older than 17. Check `java -version`.
- Toolchain download fails (offline or behind a proxy): install a Java 25 JDK yourself; Gradle will find it.
- On macOS/Linux, if `./gradlew` says permission denied: `chmod +x gradlew`.

## Using it

1. Press **K** (rebindable under Controls → GolemAddons) to open the menu.
2. Open **Selling → Sell Settings** and set the **sell screen title** to a regex that matches your NPC GUI's title exactly, e.g. `Sell Items`. Nothing is highlighted until this is set.
3. Set up what to sell:
   - **Mining Sell Rules**: add or enable rules. Three example rules for Enchanted Obsidian, End Stone and Crying Obsidian are included, all disabled.
   - **Dragon Seller**: tick the dragons, pieces and drops to sell. Each row is the colored name with a checkbox on the right; click anywhere on the row.
4. Click **Save** on each screen.
5. Open the NPC's GUI. Every matching stack is outlined in green and a line beside the GUI says how many there are. Shift-click them to sell.

### Quick sell

The quick-sell key (**I** by default) runs one command, default `/shop`, so your sell screen opens. It never clicks anything: you sell the highlighted stacks yourself.

1. In **Sell Settings → Quick sell**, set the command (without or with the `/`).
2. To change the key, click **Key** and press another key. Escape clears the binding. The key is saved immediately; you can also change it under Controls → GolemAddons.
3. Press the key while no GUI is open.

The command must be a single command word plus optional simple arguments (no newlines or `;`), at most 64 characters.

Sell Settings:

| Setting | Default | Meaning |
|---|---|---|
| Sell screen title | `Upgrades Shop` | Regex the whole GUI title must match. Blank means no highlights. |
| Protect hotbar | On | Hotbar slots are never highlighted. |
| Quick sell command | `shop` | Run by the quick-sell key. Blank turns the key off. |

The config file is `config/golemaddons.json`. A version 1 file from an older build is upgraded automatically, and the original is kept as `golemaddons.json.v1-backup`.

## Dragon Seller

The Dragon Seller covers 11 dragons: Young, Wise, Strong, Unstable, Old, Protector, Superior, Arcane, Chaotic, Berserk and Golden. For each selected dragon it sells the pieces you pick: **Helmet, Chestplate, Leggings, Boots, Fragment**. It also sells these drops, each with its own toggle: **Summoning Eye, Crystal Fragment, Dragon Scale, Dragon Claw, Aspect of the Dragons, Travel Scroll to Dragon's Nest**.

**Defaults:**
- Sells every piece and every drop.
- Sells the Young, Strong, Unstable, Old and Protector dragons.
- Keeps **Chaotic, Berserk, Arcane, Superior, Wise and Golden**.

The **Defaults** button restores these settings.

When an update adds a new item (like the travel scroll), it starts **unchecked** for existing configs. An update never starts selling something you didn't pick. Fresh installs get the defaults above.

Item names are matched **exactly**, e.g. `Young Dragon Helmet` or `Aspect of the Dragons`. A reforged or starred item (`Strong Wise Dragon Helmet`, `Young Dragon Boots ✪`) has a different name, so it is never highlighted. If your server names these items differently, use Mining Sell Rules instead.

### Dragon hitboxes

Turn it on under **Visuals → World**, or bind **Toggle dragon hitboxes** under Controls → GolemAddons (unbound by default; the key saves the setting straight away). Off by default.

- Only ender dragons get outlines, one box per hit part (head, neck, body, wings, tail). The check is the entity type, not its name, so no other mob or player is ever outlined.
- The part under your crosshair is red and the rest of that dragon is gold. Other dragons are teal.
- Boxes are interpolated every frame, so they stay on the dragon while it flies.
- Nothing is drawn while F1 hides the HUD, or while vanilla F3+B hitboxes are on (those already show dragon parts).
- Render-only: it sends no packets and doesn't change aiming or attacking.

If your server's "dragons" are not real ender dragon entities (for example a custom model on another mob), they won't get outlines.

## Writing a safe rule

A rule's regex must match the item's **entire** display name (with colours removed), not just part of it.

- `Enchanted Obsidian` matches only `Enchanted Obsidian`. It doesn't match `Enchanted Obsidian Pickaxe`.
- `Enchanted (Crying )?Obsidian` matches both obsidian variants.
- `Enchanted End ?[Ss]tone` matches `Enchanted End Stone`, `Enchanted Endstone` and `Enchanted EndStone`.
- **Item ID** is optional. Setting it (e.g. `minecraft:obsidian`) also requires the underlying item to be that exact item.
- **Ignore case** makes the match case-insensitive. Inline flags such as `(?i)` aren't allowed.

The edit screen shows every stack in your inventory that the rule would match right now. Check it before you save.

## Safety guarantees

Selling can't be undone, so the highlights err on the side of showing too little:

- **It rejects broad or risky regexes:**
  - blank patterns or patterns over 128 characters
  - patterns that match an empty name
  - patterns with no literal text (`.*`, `\w+`, `[A-Za-z ]+`)
  - inline flags
  - patterns that would match a built-in list of valuable or generic names (Diamond Sword, Elytra, Totem of Undying, Enchanted Book, Shulker Box…), plus some random names. This also catches catch-alls like `Enchanted .*`.
- **Slow patterns can't freeze the game.** Every match runs with a step budget. A pattern that runs out during validation is rejected. A rule that runs out on a real item name is skipped for the rest of the session, and you get a warning in chat.
- **It only runs on the sell screen.** That means a container GUI whose title fully matches your pattern, and never your own inventory. The title pattern also can't match vanilla container names like Chest, Ender Chest or Barrel.
- **It only looks at your own inventory.** It only highlights your 36 main and hotbar slots, never armor, offhand or the NPC's slots. The item in your hand is never highlighted, and the hotbar is protected by default.
- **You confirm every sale.** Each stack is sold by your own shift-click, so you see exactly what goes.
- **Your config is protected.** An unreadable config file is renamed to `golemaddons.json.bad-<timestamp>` instead of being overwritten.

## Cosmetics: custom names and capes

Everyone running GolemAddons with the same cosmetics server sees each other's custom name and cape, on any server. Players are identified by their Minecraft account UUID.

Set them in **GolemAddons → Visuals → Cosmetics**: type a name or a cape link and press **Apply** (or **Reset** to remove it). A preview on the left shows your player walking and turning, with the nametag (the name you're typing, if it's valid) and your cape, custom if you have one, otherwise your normal cape. Hover over a field for the rules. The same can be done with commands:

```
/ga custom name &6&lZach          set your name (&0-9 &a-f colors, &k-o formats, &r reset, && for &)
/ga custom cape https://…/cape.png set your cape (PNG, 64×32 / 128×64 / 256×128 / 512×256)
/ga custom name reset             remove your name (same for cape)
/ga custom status                 what you have set, and whether the server is reachable
```

- **Where it shows:**
  - The name replaces your username in **chat**, the **scoreboard sidebar**, the **tab list** and **nametags**, including names the server formats itself. Nametags include the ones servers draw with separate entities (text displays, named armor stands) above players, which is what you and others see above your head.
  - A rank in brackets right before the username is removed with it: `[DRAGON] qtTornado: hi` becomes `YourName: hi`. Without a rank only the username is replaced. Only the bracket directly before the name goes (`[120] [DRAGON] qtTornado` becomes `[120] YourName`).
  - Usernames match exactly and as whole words (`qtTornado` never matches inside `qtTornado2`), only for players currently in the tab list. Colors and click/hover actions around the name are kept.
  - In the **tab list**, the name is followed by your real username in gray, so nobody can impersonate someone.
  - Chat lines that arrived before someone's custom name was loaded stay as they were.
  - The cape also applies to your **elytra**.
  - Without a custom cape, or while one loads, your normal Minecraft cape shows.
- **Signing in:** changing your cosmetics needs a Microsoft-authenticated account. The mod proves who you are by signing with the chat key Mojang issues to your account. Your login token and private key never leave the game.
- **Privacy:**
  - Other players can't see your IP address; the mod never connects players to each other.
  - The mod sends the UUIDs of players in your tab list to the cosmetics server to look up their cosmetics. Only the server owner can see those requests, and their IPs, in Cloudflare's logs.
  - Cape images are downloaded from the cosmetics server, never from the link someone typed.
  - Names containing links, IP addresses, emails or phone numbers are hidden.
  - Turn it all off in **GolemAddons → Visuals → Cosmetics**. Details are in [worker/README.md](worker/README.md#who-can-see-what).
- **Performance:**
  - Lookups are batched (up to 100 players per request), cached for 10 minutes, and never run on the game thread.
  - Each cape image is loaded once and shared by every player using it.
  - Capes are cached on disk in `config/golemaddons/cape-cache` (20 MB max).
- **If the server is down,** everyone simply looks vanilla. After repeated errors the mod pauses for 5 minutes.
- `/ga` is a client command. If a server has its own `/ga`, this one takes over while the mod is installed.

**Server setup:** the cosmetics server is a free Cloudflare Worker that you deploy once. See [worker/README.md](worker/README.md). Put its URL in `gradle.properties` (`cosmetics_api_url=`) before building the jar you share. With no URL, cosmetics stay off.

**How often names and capes refresh.** Each player's cosmetics are fetched from the server (Cloudflare KV), cached, and fetched again every 10 minutes. On top of that, once a minute while you're on a server, the mod reads a small feed of the last 10 minutes' changes, cached at Cloudflare's edge, and applies the ones for players in your tab list. So when someone near you changes their name or cape, you see it within about a minute, without everyone re-requesting everyone.

## Auto Clicker

Open **GolemAddons → QoL → Auto Clicker**, click **Hold to click** and press the key or mouse button you want (Escape clears it; side mouse buttons work well). Set **Min** and **Max** CPS (1 to 20), then Save. In game, with no menu open, hold that key: it left-clicks at a random rate between the two values, picking a new random gap before every click.

Each click is handed to Minecraft exactly like a real mouse click, so it attacks, breaks blocks and swings the normal way, including the attack cooldown. Releasing the key stops it immediately. Clicks are timed per game tick (20 per second), so 20 CPS is the maximum.

## Camera

**GolemAddons → QoL → Camera**. Turn on **Camera tweaks**, then any of:

- **Skip front view**: F5 goes first person → behind you → first person, never the view facing you.
- **Custom distance**: the third-person camera sits this far away (1 to 12 blocks) instead of the game's own distance (4).
- **Clip through blocks**: in third person the camera goes through walls instead of being pulled in towards you.

Only your own view changes. Your position, rotation and everything sent to the server stay exactly as in vanilla.

## Terminals

**GolemAddons → QoL → Terminals**. Solves all six Floor 7 terminals, recognised by their chest title:
Click in Order, Correct All the Panes, What Starts With, Select All the Colour, Change All to Same Colour and Melody.

- **Compact GUI**: the chest is replaced by a clean grid of just the puzzle, with the answer lit up. In Click in Order the
  next three numbers are coloured, and Same Colour shows how many clicks each pane needs and with which button (L/R).
  Turn it off to keep the normal chest with the answer highlighted on it.
- **Dim others**: in Starts With and Select All the items that aren't an answer are darkened and washed out; **Darken** and **Saturation** set how much.
- **Melody** only says *click now* while the click can still reach the server before the pane moves on: it times how long
  the pane stays in each column and measures your ping from earlier terminal clicks.
- **Look**: tile size, gap, and every colour (background, tile, the three highlight colours, text) with
  hue / saturation / brightness / opacity sliders or a hex code. The preview on the left is clickable.

A click on a tile is sent as an ordinary click on that slot, with the mouse button you used. It is sent without
vanilla's local guess at the result, so panes never flicker or end up on your cursor, and a click the server never
answers comes back as a hint after a moment.

**Practice:** `/gatestterms` (or the Practice button) runs every terminal in a random order, entirely on your own
game, with the same GUI. `/gatestterms <order|panes|starts_with|colors|rubix|melody>` runs
just one. Each click is answered after the **Test ping**, and chat shows your time and wrong clicks. Nothing is sent to
the server.

## AFK Helper

**GolemAddons → QoL → AFK Helper**. Running `/afk` starts a session:

- **Dragon tracker HUD**: which dragons the session has rewarded, read from the AFK Rewards menu (the dragon marked
  "Your latest reward", counted again each time the reward timer starts over). Move and resize it with **Move / resize
  HUD** (drag; scroll or +/- to resize; R resets).
- **Interruption alert**: if the AFK menu closes without you closing it (a warp, a lobby restart) or the connection
  drops, the session ends with a chat message and a sound (**Alert sound**), and the disconnect screen says so.
- The session ends quietly when you close the AFK menu yourself (Escape, the inventory key, or clicking something in it)
  or run `/gaafk stop`.

**Test tools** (Session & testing tab, on by default; turn them off once you trust it): **Drop connection** cuts the
connection like a Wi-Fi drop, **Switch lobby** closes the menu like a warp would, **Fake reward** adds a dragon to
the HUD. Also `/gaafk test disconnect | lobby | reward [dragon]`, `/gaafk status` and `/gaafk reset`.

## Combat

**Riftborn Seraph** (only while the sidebar shows "Riftborn Seraph" and "Slay the boss!"):

- **Anchor outlines**: "It hangs itself on N anchors. Shoot every one with a bow." outlines every sea lantern within the
  search range until it breaks. Colour, fill, line width, range and through-walls are adjustable.
- **Attunement hint** (on by default): while you aim at something marked VOID, FLESH, ICHOR or AETHER, a line under the
  crosshair says which dagger it needs (Fleshrend for FLESH/ICHOR, Voidfang for VOID/AETHER), which hotbar slot it's in,
  and whether to right-click it to switch attunement. **Use action bar** shows the action bar's instruction when you
  aren't aiming at a mark. `/gaseraph item`, `/gaseraph target` and
  `/gaseraph status` show what it reads from your dagger, the target and the sidebar.

New boss helpers go in `com.golemaddons.boss`: add the boss to `BossType`, implement `BossFeature`, list it in `Bosses`.

**Chat Cleaner** (**Combat → Chat Cleaner**, on by default): hides these from chat, each group separately:
hitshield ("The Riftborn Seraph has spawned!", "Malevolent Hitshield!", "The hitshield shatters!"), mechanics ("BROKEN HEART
RADIATION!", "NUKEKUBI FIXATION!", "It pulls itself back together."), the split and its "- ✦ AETHER • Voidfang Dagger"
lines, the anchor messages, and Soulcry. **Extra filters** hides any line containing one of your `|`-separated texts.
Only chat is cleaned, and the boss helpers still see hidden messages.

**Bonemerang HUD** (**Combat → Bonemerang HUD**): shows *Bonemerangs ready: N/M*, counting hotbar items whose name
contains the text you set and how many aren't on cooldown. Move and resize it like the AFK HUD.

## Command keybinds

**GolemAddons menu → QoL → Keybinds.** Click **+ Add keybind**, press the key (hold Ctrl, Shift or Alt first for a combo; middle and side mouse buttons work too), then type the command, e.g. `/warp hub`. The `/` is optional, and `;` runs several in a row (`/warp hub; /pets`, up to 5, sent a few ticks apart).

- Keybinds only fire in game, never while chat or a menu is open, and once per press.
- G and Ctrl+G are different keybinds. A key that Minecraft also uses (with no modifier) is shown in yellow: both will happen.
- Each row has its own On/Off, and **Keybinds** turns them all off. Client commands like `/gaafk` work too.

## Dungeons

**GolemAddons menu → Dungeons.** Four pages, each feature with its own switch and settings, and **All dungeon helpers** turns them all off at once. Adapted from Lazarus by lauchydev, with permission (see `THIRD_PARTY_NOTICES.md`).

- **Map & Rooms:** the live dungeon map on screen without holding it (you and your teammates as smooth markers, hidden in the boss room); a room tracker; room glow (only the mobs in your room glow); teammate outlines; wither and blood door boxes; trails to special rooms; and the Dungeonbreaker path to the blood room.
- **Puzzles:** Quiz (learns answers as you get them right), Three Weirdos, Tic Tac Toe, Higher or Lower, Ice Fill, Ice Path, Boulder, Creeper Beams, Teleport Maze, Simon Says, and the gates' Arrow Align and Lights devices. Solvers only highlight; they never click for you or block a click.
- **Alerts:** Wither and Blood Key drops (toast, sound, outline and a trail to the door), the blood room countdown (learned from your runs), the 300 score alert, and Floor VII terminal boxes and progress.
- **Chests:** **Chest Roll** — a case-opening strip spins when you open a Bedrock Chest and lands on its best item (click, Space or Esc skips; nothing is sent to the server) — and **Chest Profit**, a panel beside each reward chest with its value, cost and profit, and the best chest this run. Prices come from dragsim.co's public market (bazaar bid, else recent auction sales), fetched at most every 30 minutes and cached in `config/golemaddons/cache`.

Readouts with a HUD (map, room tracker, blood room, terminal status) have **Move & resize**. Everything that reads the sidebar (where you are, the score, your teammates) still works while the custom scoreboard hides the server's sidebar, and the custom scoreboard shows the dungeon's lines under Activity. Terminal *solving* stays in QoL → Terminals; the dungeon pages don't duplicate it.

## Themes

The **Theme** button at the bottom left of the main menu picks the colours for the whole mod: menus, HUDs (AFK, dungeon readouts), in-world highlights (dragon hitboxes) and Meme Mode. Click for the next theme, right-click for the previous, or scroll over it: Default, Aurora, Matrix, Fire, Ocean, Mono and Sakura. The custom scoreboard has **Follow mod theme** (Background tab) to use the matching background; scoreboards set up before this keep the theme they chose until you turn it on. Colours you picked yourself (terminal colours, anchor colours) are kept.

## Meme Mode

**Visuals → Meme Mode** (off by default). When you kill a **Special Zealot** (the End) or a **Goop** (the Rift), it shows what the mob dropped and plays its meme or sound. With **Spawn alerts** on, it also reacts when yours spawns.

- **Spawns:** the server's personal title ("A Special Zealot has spawned nearby!"), or with `/debug` on, your spawn roll that hit. Rolls other players post in chat never count.
- **Kills, whatever you hit it with:** the server's damage events name you as the cause, so a Glacial Scythe bolt, a sword ability or an arrow counts as much as a melee hit. A scythe cast also credits deaths along its bolt's path for 1.5 s, and is withdrawn if the server says the ability was on cooldown. A Special Zealot is known by its name; in the Rift (where every mob is renamed) a Goop is the slime you kill, or the next mob you kill after your Goop spawned.
- **Drops:** the server's `DROP!` lines (a Golden Eye's is just `EPIC DROP! Golden Eye`, one line per eye, with no Magic Find), its kill result line (`▍ Special Zealot … → Golden Eye · ✔ Warden Catalyst`, where only ✔ extras hit), and what lands in your inventory just after (Goop isn't announced). The same drop seen several ways counts once. A Golden Eye, Lustrous Orb, Glob and the like also make a kill on their own if the death wasn't seen.
- Special Zealot: Golden Eye (1-3), Rift Pass, Warden Catalyst, Lustrous Orb, Divine Golden Eye. Goop: Goop (1-2), Gelatinous Glob.
- **Splash** (the banner with the mob and its drops, or "has spawned!") and **Meme GIFs** switch on and off separately, so you can keep just the meme and its sound.
- **Preview** buttons show each splash without a kill.

**Adding sounds.** Each kill sets off triggers, most specific first: `drop.<item>.<count>`, `drop.<item>`, `kill.<mob>.empty` (nothing dropped), `kill.<mob>`; a spawn sets off `spawn.<mob>` (`spawn.special_zealot`, `spawn.goop`). The first one with a sound plays, as `golemaddons:meme.<trigger>`, e.g. `golemaddons:meme.drop.golden_eye.3` or `golemaddons:meme.kill.goop`. Define them in `assets/golemaddons/sounds.json` (in the mod or a resource pack), with the `.ogg` files under `assets/golemaddons/sounds/`:

```json
{
  "meme.drop.golden_eye.3": { "sounds": ["golemaddons:meme/triple_eye"] },
  "meme.kill.goop": { "sounds": ["golemaddons:meme/goop"] }
}
```

Undefined triggers are skipped silently. In code, `MemeHooks.onKill(kill -> ...)`, `MemeHooks.onDrop((drop, count) -> ...)` and `MemeHooks.onSpawn(mob -> ...)` hear every kill and spawn, and `MemeEffects.visual(trigger, visual)` replaces the splash for a trigger.

### Meme pack

Meme Mode can also play memes from the **meme pack**: a sound with a GIF that fits it, on screen for as long as the sound lasts. The pack lives in its own repository, [GolemAddons-Assets](https://github.com/TornadoTheQT/GolemAddons-Assets), and is downloaded in the background each time the game starts (only new or changed files; about 17 MB the first time) into `config/golemaddons/memes`.

- Four categories: **terrible**, **bad**, **good**, **great**. A meme is a random sound from its category, with one of the GIFs that fit that sound.
- **Visuals → Meme Mode → Which memes play** sets the category for each outcome (your Zealot or Goop spawning, Zealot with no drop, 1/2/3 Golden Eyes, Rift Pass, Warden Catalyst, Lustrous Orb, Divine Golden Eye; Goop with no drop, 1/2 Goop, Gelatinous Glob), or Off. **Test** buttons play one of each category.
- `/gameme <category>` plays one (from anywhere, e.g. a keybind), `/gameme stop`, `/gameme sync` downloads changes now, `/gameme status`. In code: `MemePlayer.play(category, volume, showGif)`.
- Safety: the mod only downloads from that repository over HTTPS, only files the manifest names, each within its size limit and checked against its SHA-256; files no longer in the manifest are deleted. GIFs are decoded off the render thread and only the one on screen is kept in video memory.
- Adding memes needs no mod update: add the files and pairings to the assets repository (see its README) and everyone gets them at their next start.

## Glacial Scythe

**Combat → Glacial Scythe** (on by default). The Glacial/Frozen Scythe's ice bolt leaves a cloud of particles; this hides them and draws one clean line where the bolt flew.

- Your own bolt is drawn from your aim the moment you cast; other players' bolts are traced from the particles that were hidden (only when they lie along a line).
- The line's colour (or **Use theme colour**), width, how long it shows, fade and through-walls are all settings.
- Which particles count is a list (default `snowflake, item_snowball`). If the server uses others, press **Find particle ids** (or `/gascythe listen`) and cast within 5 seconds: every particle near you is listed in chat with a **[Hide]** button.

## Custom scoreboard

**Visuals → Scoreboard** redraws the server's sidebar your way (off until you turn it on):

- **Lines**: every line the server shows (Name, Purse, Gems, Carrot Buff, Pet, Booster, Location, Activity for quests,
  slayer and events, and the website line) is a row you can drag into any order (or Shift + ↑/↓) and tick on or off.
  **+ Text** adds your own line with `&` colour codes (`&d`, `&l`, `&#FF55FF`) and `{time}` `{date}` `{fps}` `{ping}`
  `{x}` `{y}` `{z}` `{players}`; **+ Blank** adds a gap. Lines the server isn't showing are skipped, and gaps never pile up.
- **Background**: Solid, Gradient, Aurora lights, Matrix, Fire or Ocean, each animated with its own particles. Every
  theme's colours, the opacity, animation speed, particle amount, corner radius and border are adjustable. **Text
  contrast** darkens the background behind the text so it stays readable.
- **Text**: an editable header and footer (colour codes too), line alignment, shadow, padding, spacing and size.
  **Move & resize** places it anywhere.

**Hide server's** hides the server's sidebar from every renderer, including a client's own scoreboard module (such
as Lunar's), while yours is showing. If anything goes wrong drawing it, the server's own sidebar comes back. It reads the sidebar once a tick and only paints
each frame.

## Disable debuffs

**Visuals → World → Disable debuffs** hides debuff screen effects on your screen only: blindness and darkness fog (and
darkness's pulsing), the nausea wobble and swirl, the carved-pumpkin mask, the freezing frame and (optional) the flames
while burning. Each can be kept. The effects themselves still apply: blindness still stops sprinting, and fire still burns.

## Rift haze

**Visuals → World → Clear Rift haze** removes the thick purple fog in the Rift (the boss bar's world fog and the End's
fog colour), so you see out to your render distance. **Normal sky** also swaps the End sky for a blue overworld sky.
It only applies in the Rift (found from the boss bar, the sidebar or the dimension name) unless you turn on **Clear haze
everywhere**. Visual only.

## Held item animations

**GolemAddons → Visuals → Animations** changes how the item in your hand looks in first person. It uses the same model as the Animations module of [OdinLegacy](https://github.com/odtheking/OdinLegacy) (see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)). The preview on the left shows your held item (a diamond sword if your hand is empty) exactly as the game will draw it; **Swing** plays a swing, **Loop** keeps swinging.

**Adjust:**
- **X / Y / Z** move the item relative to where it normally sits (0 = vanilla, 1 = twice as far right / down / forward).
- **Pitch / Yaw / Roll** rotate it. The swing happens after the rotation, so a tilted item swings along its tilt.
- **Size** scales it. **Speed** makes the swing faster or slower; it changes only your own swing animation, not attacks or the attack cooldown.
- **Swing: Full / Pivot**: Full is the normal swing. Pivot keeps the swing's rotation but not its forward movement (Odin's "No Swing").
- Drag a slider or use the arrow keys (Shift for bigger steps); double-click or right-click it to reset that value. **Reset all** sets everything back.

**Options:** **Scale swing** (the swing's movement follows the item's size), **Ignore haste** (Haste and Mining Fatigue don't change the swing speed), **No equip animation** (switching items doesn't lower and raise your hand).

**Presets:** type a name and press **Save new**. Click a preset to load it; **Overwrite**, **Rename** and **Delete** (click twice) act on the selected one. Up to 50 presets. **Copy to clipboard** turns the current values into a short text (`GA-ANIM1:…`) you can send to someone; **Paste from clipboard** loads one. Pasted text is checked and rejected if it isn't a valid preset.

Press **Save** to apply. With every value at its default the item looks exactly like vanilla. The animations only change rendering on your screen.

## Updates

Click the refresh button next to the version in the bottom-right of the menu to check now, and again to install a new version; click the version number for the settings below and the changelog. GolemAddons also checks [this repository's GitHub releases](https://github.com/TornadoTheQT/GolemAddons-Lite/releases) when the game starts (turn off **Check on start** to stop that) and shows a toast when a newer version is out.

- **Install** downloads the new jar, checks it, and puts it in your mods folder. It's used from the **next start**. The running game is never changed.
- **Auto-update** (off by default) does the same by itself after each check.
- **Skip version** stops reminders and auto-update for that version. **Pre-releases** also offers test versions.

How an install is checked:
- It only downloads from `github.com/TornadoTheQT/GolemAddons-Lite` releases over HTTPS (redirects only to GitHub's own file servers). This is built into the mod and can't be changed by config, servers or chat.
- The file must match the size and **SHA-256 checksum** GitHub publishes for it, and the jar's own metadata must say it's GolemAddons at that version. If GitHub publishes no checksum, nothing is installed and you get the release page instead.
- The new jar waits as `golemaddons-<version>.jar.part` (which the game ignores) until the game closes. Then the old GolemAddons jar is removed and the new one takes its name, so there are never two copies. On Windows, where the running jar is locked, a small helper process finishes the swap right after the game exits.
- It only ever deletes the jar the running mod was loaded from, and only after checking that it really is GolemAddons. Installing is disabled if the mod isn't a jar directly in the game's `mods` folder (e.g. a development build).

## Dragon Party Finder

Open it with `/gapf` or **GolemAddons → Party Finder**. It shows the parties listed by GolemAddons players on the server you're on, and updates live.

**Browsing:**
- **All / GDrag / NDrag** tabs, a search box (party name, description, leader or member), **Open only**, and a sort order (newest, oldest, most or fewest players, most space).
- Each row shows the leader's head, the name and type, Open / Full / In progress, the size, and how many places are free. Click a row to show its members.
- The list scrolls smoothly and is paged (20 per page). It refreshes whenever you open the screen and when you press **Refresh**.

**Joining:** press **Join**. The leader gets a pop-up and a chat line with **[Accept] [Deny]** buttons, and their game makes a sound. Once they accept, their game runs `/p <your name>` for them and you get a pop-up telling you to accept the invite. Unanswered requests expire after a minute.

**Your party** (**Create party** / **My party**):
- Set the dragon type, name, description, size (1–6, including you), how many Stun / Melee / Term / Mage / Support places to reserve, and **Auto-accept**.
- When you lead a party, the right panel lists members (with **Kick**) and requests (✔ / ✖). **Status** marks it In progress, which hides Join for everyone. **Disband** asks you to click twice.
- Members of someone else's party see it there, with **Leave**.
- Your last party settings, filters and notification options (pop-ups, chat, sound, invite command) are saved in `config/golemaddons.json`.

**Commands:** `/gapf`, `/gapf accept <id>`, `/gapf deny <id>`, `/gapf leave`, `/gapf disband`, `/gapf refresh`.

**How it stays honest:**
- You sign in with the same Mojang chat-key proof as cosmetics, so nobody can list or join a party as you.
- A join request only ever asks for *you*. The leader's game looks you up by UUID in its own tab list and invites the name it finds there. Nobody can get a leader to invite someone else, or run anything but the invite command.
- Member counts, open slots and statuses are worked out by the server, not by clients.
- Limits: one party per leader, one pending request per player, a cooldown after a denial, a cap on waiting requests per party, and message rate limits.
- The leader's game sends at most one invite every 2.5 seconds, so a burst of accepts can't get them kicked for spam.
- A party disappears a minute after its leader disconnects, unless they come back. Members who leave the Minecraft server come off the listing after 90 seconds.

**Privacy:**
- Parties are grouped by a hash of the server address, so the GolemAddons server never learns which Minecraft server you play on.
- Other players see your username, UUID (for your head) and the party details you type. Names and descriptions can't contain links, IPs, emails or phone numbers.
- The connection is only open while a finder screen is open (plus 30 seconds), or while you're in, leading or asking to join a party.

**Server setup:** the party finder runs on the same Cloudflare Worker as cosmetics; after updating it, run `npx wrangler deploy` once (see [worker/README.md](worker/README.md#party-finder)). Until then the finder says the server doesn't have it yet. The invite command defaults to `p {name}`; change it under **My party → Options** if your server uses something else, e.g. `party invite {name}`.

## Project layout

```
com.golemaddons
  GolemAddonsClient        entrypoint: config, keybinds, feature registration
  config/                  GolemConfig (data), ConfigManager (JSON load/save), ConfigMigration
  autosell/
    RuleValidator, ItemMatcher, NameNormalizer, BoundedCharSequence   plain Java, unit tested
    InventoryScan          Minecraft stacks/slots -> matcher inputs, slot protection
    AutoSellFeature        sell-screen highlights, quick-sell (shop command) key
  dragon/DragonCatalog     dragon types, pieces, extra drops -> exact-name rules (unit tested)
  autosell/QuickSellCommand  validates the quick-sell command (unit tested)
  ui/                      GolemHubScreen + HubCard + HubCanvas (animated menu, GUI-scale independent),
                           EditorScreen base (header, centered panels, auto-sized footer),
                           SellSettingsScreen, MiningAutoSellScreen, RuleEditScreen, DragonSellerScreen
  render/DragonHitboxRenderer  dragon-only hitbox outlines (vanilla gizmos)
  cosmetics/
    CosmeticName, CapeUrlRules, CapePng, Hashes, ProfileCache, ApiUrl   plain Java, unit tested
    CosmeticsApi           bounded HTTP client for the Worker
    CosmeticsFeature       discovery, batching, cache, sign-in, updates; render hooks
    CapeTextures           per-hash cape textures: disk cache, checks, off-thread decode, release
    CosmeticText, CosmeticsCommands   name Components and /ga custom
  mixin/                   container GUI accessor; DebugRenderer (dragon hitboxes);
                           AvatarRenderer (nametag + cape); PlayerTabOverlay (tab name)
  autoclick/                ClickScheduler (random CPS timing, unit tested), AutoClickerFeature (hold key -> clicks)
  partyfinder/
    PartyModels, PartyJson, PartyText, PartyQuery, InviteThrottle   plain Java, unit tested
    PartySocket            the WebSocket (size caps, one send in flight, heartbeats)
    PartyFinderFeature     connection lifecycle, live listings, invites via the tab list, notifications
    PartyFinderCommands    /gapf
  ui/PartyFinderScreen, MyPartyScreen, PartyUi   browse list, your party, chips and heads
  theme/                   ModTheme (the palettes), Palette (colour roles), Themes (the active one, listeners)
  dungeon/                 dungeon features adapted from Lazarus (with permission); pure solvers unit tested
    lib/                   the adapter: config-backed settings, sidebar (hide-safe), chat, gizmos, HUD, toast
    DungeonFeatures        the features and the Dungeons pages they're on; DungeonMarket (dragsim.co prices)
  rift/                    Meme Mode: DropLine, RiftKillTracker (unit tested), MemeHooks, MemeTrigger, MemeEffects
  src/gametest/            in-game smoke test: `./gradlew runClientGameTest` opens every screen and saves screenshots
worker/                    Cloudflare Worker: cosmetics (KV) and the party finder (Durable Objects); own README and tests
```

**Adding a feature:**
1. Add a section to `GolemConfig`. If it renames or moves existing fields, bump `CURRENT_VERSION` and add a step to `ConfigMigration`.
2. Add a page for it to its section in `GolemHubScreen` (`SectionScreen.Tile`), with a screen that extends `EditorScreen`. Pages are laid out inside the section's pane automatically (shared working copy, scrolling, pinned footer).
3. If it picks items to sell, return its rules from `AutoSellRules.from` so the existing sell highlights and safety checks cover it. Otherwise, create a sibling class to `AutoSellFeature` that registers its own events, and construct it in `GolemAddonsClient`.

Run `./gradlew test` for the validator, matcher, dragon catalog, migration, quick-sell command, exact-name fast-path and cosmetics validation/cache tests. Run `npm test` in `worker/` for the server's tests.

Exact-name rules (every Dragon Seller rule, or any `\Q...\E` rule without an item ID or case-insensitivity) are matched with a hash lookup instead of a regex. A full match of a quoted literal is string equality, so they match exactly the same names; a test checks this against the regex result.
