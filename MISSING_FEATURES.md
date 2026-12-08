
 What Is Missing in Our Project (Beginner-Friendly Guide)

This document compares our current code against **every mandatory requirement** in `final-project.pdf` and `final-project-deliverable.pdf`.

It is written in plain language so every teammate can see:
1. **What the slides require**
2. **What our game currently does**
3. **What we need to add or fix**

---

## Quick Status Overview

- ✅ = Done
- 🟡 = Partly done (needs fixes or additions)
- ❌ = Missing
- 🚨 = **Critical** (the grader will test this directly and it will fail right now)

### Core Gameplay (`35%` of project grade)
| Feature | Status | Short Summary |
|---|---|---|
| Walk in 4 directions + **Sprint (`Shift + arrow keys`)** | 🟡 | WASD works, but arrow keys and `Shift` sprinting are missing |
| **3 different obstacle types** (trap + enemy + our own idea) | ❌ | We have traps and enemies, but no 3rd obstacle yet |
| Lives & damage cooldown (don't lose 2 lives in 1 hit) | ✅ | Works (`Player.java` gives 2s cooldown after a hit) |
| Visual + sound effect when taking damage | ✅ | Player blinks; Chirurgeon hits and trap damage play separate effects |
| Collect key before using the exit | ✅ | Works |
| **Locked exit behaves like a wall** until you have the key | 🟡 | You can't finish the level without the key (good!), **but** you can still physically stand on the exit tile instead of being blocked like a wall |
| Entry & exit look different + support **multiple exits** | 🟡 | Code only remembers 1 exit; arrow should point to the **nearest** exit |
| HUD stays readable when resizing window or zooming | 🟡 | HUD stretches on different window shapes |
| **`Esc` pauses the game** & `Continue` puts you right back | ✅ | `PauseScreen` freezes gameplay in memory, plays pause music, and `Continue` or `Esc` resumes in place |
| **Score** system | ❌ | No score anywhere yet |
| Extra lives **and power-ups** | 🟡 | We have a health potion, but no power-up (like speed boost or shield) |
| **Victory screen** & **Game Over screen** (with Return to Menu) | ✅ | Both screens have Return to Menu; Game Over plays `DeathSound.wav` |

### Technical & Audio (`25%` of project grade)
| Feature | Status | Short Summary |
|---|---|---|
| **Load `.properties` maps** (`0–5` grid) & reject broken ones | 🚨 | We only load `.tmx` maps right now; grader will drop `.properties` maps in our folder |
| **Map menu auto-lists** all valid maps in the maps folder | 🚨 | Right now 3 maps are hardcoded in `LevelRegistry.java` |
| Multiple window sizes & resizing (`800x600` up to fullscreen) | 🟡 | Resizing works; add `800x600` to `DisplaySettings` and test HUD |
| **Camera zoom** (with min and max limits) + small-map safety | ❌ | No zoom yet; camera crashes if a map is smaller than `640x500` |
| **3 music tracks** (menu, gameplay, pause) | ✅ | `Empty Orpheum.wav` (menu), `solitarieña.wav` (gameplay), and `Lingering Hallways.wav` (pause) switch cleanly in `AudioManager` |
| Sound effects (damage, key, potion, trap, game over, footsteps) | ✅ | Effects are wired to gameplay events; footsteps use a quieter loop. A separate victory effect is still missing |
| **Custom key bindings** loaded from a config file | ❌ | Keys are hardcoded in `Player.java` |

### Code Structure / OOP (`15%` of project grade)
| Feature | Status | Short Summary |
|---|---|---|
| Shared **`GameObject` parent class** for all map/game objects | ❌ | `Player`, `Enemy`, `Trap`, `Key`, `Potion` don't share a parent class |
| Separate game logic from screen drawing (for unit tests) | 🟡 | `GameScreen` mixes logic, input, and drawing together |

### Mandatory Advanced Systems (Required for 100%)
| Theme | Requirement | Status |
|---|---|---|
| **Theme A (Mandatory)** | **Save & load full game state** to disk (position, lives, score, key, map, enemies) | ❌ |
| **Theme B (Mandatory)** | **Event system** (gameplay sends events; UI/audio listen) | ❌ |
| **Theme B (Pick 1)** | **Achievements** (from file) **OR** **Developer Console** (`HashMap<String, Command>`) | ❌ |
| **Theme C (Pick 1)** | **Leaderboard / High Scores** (saved on disk) **OR** **XP + Skill Tree** | ❌ |
| **Theme D (Mandatory)** | **Enemy AI with 4 states:** `Patrol`, `Attack`, `Evade`, `Retreat` | 🟡 | Patrol and attack/chase behavior exist; explicit evade and retreat states/transitions are still missing |

### Docs, Tests & Submission (`10%` of project grade)
| Deliverable | Status | Short Summary |
|---|---|---|
| Complete **`README.md`** | ❌ | Only 2 lines right now |
| **UML class diagram** matching our real code | ❌ | Not created yet |
| **JavaDoc** comments on every class and public method | 🟡 | Many methods still need `@param` and `@return` |
| **Unit tests** (map loader, config, collision, score, AI) | 🟡 | Only `TrapTest` and `MovementTest` exist |
| **`submission` branch**, **`v1.0-final` tag**, **screencast**, **peer review** | ❌ | Needed before the final deadline |

---

## 1. Core Gameplay: What Needs Fixing

### 1.1 Arrow Keys + Running (`Shift`)
- **What the slides say:** The player must move in 4 directions and run when holding `Shift + arrow key` (`final-project.pdf` slides 8, 34).
- **Right now:** `Player.java` only checks `W, A, S, D` and always moves at the same speed (`250f`).
- **What to do:** Allow arrow keys (and custom keys from config), and multiply the player's speed (e.g. `1.5x`) while `Shift` is held.

### 1.2 A 3rd Obstacle Type (Our Own Invention)
- **What the slides say:** We need **3 clearly different obstacle types**:
  1. Static trap (we have spike traps in `Trap.java`)
  2. Dynamic enemy (we have Chirurgeons in `Enemy.java`)
  3. **Our own invention** that behaves differently from both (`final-project.pdf` slides 9, 34).
- **Easy ideas for the 3rd obstacle:**
  - A **shooter/turret** on a wall that fires slow projectiles every few seconds.
  - A **poison/acid puddle** or **fire vent** that turns on/off on a timer and slows + hurts the player.
  - A **falling ceiling tile / rolling boulder** that moves down a corridor and resets.
- **Remember:** It must take 1 life per hit (no instant death from touching it for 1 frame) and reset cleanly on a new game.

### 1.3 Locked Exit Must Behave Like a Solid Wall
- **What the slides say:** *"Player must collect at least one key before the exit can be used. Until then, the exit behaves **like a wall**."* (`final-project.pdf` slides 10, 34).
- **Right now:** `GameScreen.java` already prevents you from passing to the next level without the key (`if (key == null || !key.isCollected()) return;`). **However**, `Maze.isAreaFree()` only checks the `walls` layer, so the player can still physically walk on top of the locked exit area instead of colliding with it like a wall.
- **What to do:** In collision checking (`isAreaFree`), treat locked exit tiles as solid walls so the player cannot step onto them while `hasKey == false`. Once you pick up the key, unlock the exit so the player can step into it and trigger Victory. (This will matter especially on `.properties` maps where `3` is an exit tile on the outer border.)

### 1.4 Entry & Exit Visuals + Nearest Exit Arrow
- **What the slides say:** Entry and exit must look different on the map, a map can have more than one exit, and the HUD arrow must point to the **nearest** exit (`final-project.pdf` slides 7, 10).
- **Right now:** `Maze.java` only stores one `exitArea` and draws the arrow floating over the player's head.
- **What to do:** Store a `List` of exits, draw distinct sprites/colors for entry vs. exit (and locked vs. unlocked exit), and make the arrow calculate which exit is closest to the player.

### 1.5 True Pause (`Esc` Menu) ✅
- **What the slides say:** Pressing `Esc` pauses the game and switches to pause music. The menu has **Continue**, **Load a new map**, and **Exit**. Clicking **Continue** puts you back in the exact same spot with nothing moved while paused (`final-project.pdf` slides 11, 35).
- **Done:** Pressing `Esc` opens `PauseScreen` while keeping `GameScreen` alive in `Main.pausedGame` (freezing enemies, traps, and player state) and switches to the pause music track (`Lingering Hallways.wav`). Clicking `CONTINUE` (on either `PauseScreen` or `MenuScreen`) or pressing `Esc` again resumes from the exact same spot and switches back to gameplay music.

### 1.6 Victory & Game-Over Screens ✅
- **What the slides say:** There must be clear **Victory** and **Game Over** screens, and both must have a **Return to Menu** button (`final-project.pdf` slides 12, 34).
- **Done:** `GameWinScreen` and `GameOverScreen` are implemented (extending `UiScreen`) with `RETRY` / `PLAY AGAIN`, `LEVEL SELECT`, and `RETURN TO MENU` buttons.
- **Later polish:** Once the Score system (1.7) and Victory/Game-Over SFX (2.3) are added, display the final score and play the corresponding sound effect on these screens.

### 1.7 Score & Power-Ups
- **What the slides say:** Add a **score** (for example based on time left, lives left, and items collected) and **power-ups** in addition to extra lives (`final-project.pdf` slide 12).
- **Right now:** We have a health potion (`Potion.java`), but no score and no power-ups.
- **What to do:**
  - Track a `score` number (e.g. `+100` for key, `+50` for potion/power-up, time bonus on victory, `-25` on damage) and show it on the HUD.
  - Add at least one power-up (e.g. a **Speed Boots** item that makes you faster for 5 seconds, or a **Shield** that blocks the next hit).
  - Make sure score, lives, and active power-ups reset cleanly when starting a new game or loading a new map.

---

## 2. Technical & Audio: What Needs Fixing

### 2.1 `.properties` Map Files + Validation + Auto-Menu 🚨 (Most Important!)
- **What the slides say (`final-project.pdf` slides 13, 35, 37):**
  - Maps must be `.properties` text files where each line is `x,y = number`:
    ```properties
    0,0 = 1   # wall
    1,0 = 0   # free path
    2,3 = 2   # entry
    7,7 = 3   # exit
    3,4 = 4   # trap
    5,5 = 5   # enemy
    ```
  - **At grading time**, the lecturer will drop **4 of their own `.properties` maps** and **3 broken `.properties` maps** into our maps folder.
  - Our game must automatically show all valid maps in the in-game map menu, let you play them to victory, and **reject the broken ones without crashing**.
- **Right now:** `Maze.java` only loads `.tmx` files and `LevelRegistry.java` hardcodes 3 filenames. If the lecturer drops `.properties` files into our folder, our game won't even see them!
- **What to do:**
  1. Create a `maps/` folder (e.g. `assets/maps/`).
  2. Write a `MapLoader` + `MapValidator` class that reads `.properties` files, checks for errors (empty file, bad coordinates, non-numeric values, out-of-range types, missing entry, missing exit, or exit not reachable from entry via BFS), and rejects invalid files cleanly.
  3. Update the map selection screen to scan the `maps/` folder automatically and list every valid map it finds. *(You can still keep your `.tmx` art/tilesets to draw the tiles nicely!)*

### 2.2 Camera Zoom + Safe Clamping + Readable HUD
- **What the slides say (`final-project.pdf` slides 10, 14, 35, 37):**
  - Support camera zoom with a **minimum and maximum** limit (e.g. `+`/`-` keys or mouse scroll wheel, clamped between `0.5f` and `1.5f`).
  - Keep the player inside the **central 80%** of the screen on large maps.
  - Keep the HUD readable at `800x600`, `1280x720`, `1920x1080`, maximised, and at both zoom limits.
- **Right now:**
  - There is no zoom at all.
  - `GameScreen.updateCamera()` calls `MathUtils.clamp(val, halfW, maze.pixelWidth() - halfW)`. If a lecturer's stock map is smaller than `640x500`, `min > max` and libGDX will **crash with `IllegalArgumentException`**.
  - `Hud.java` doesn't update on `resize()`, so hearts stretch on different window sizes.
- **What to do:**
  - Add zoom controls with `MathUtils.clamp(camera.zoom, MIN_ZOOM, MAX_ZOOM)`.
  - If the map is smaller than the camera view, just center the camera on the middle of the map instead of clamping.
  - Give `Hud` its own `ScreenViewport` (or `FitViewport`) and call `hud.resize(w, h)` inside `GameScreen.resize(w, h)`.

### 2.3 Three Music Tracks + Sound Effects
- **What the slides say (`final-project.pdf` slides 14, 35; deliverable slide 25):**
  - **3 different background music tracks:** one for the **menu**, one for **gameplay**, and one for **pause**. They must switch cleanly without playing on top of each other.
  - Sound effects for damage, key pickup, victory, and game over.
- **Right now:**
  - **3 music tracks are done:** `AudioManager.java` switches cleanly between `Empty Orpheum.wav` (menu), `solitarieña.wav` (gameplay), and `Lingering Hallways.wav` (pause) via `Main.render()` (still consider renaming `solitarieña.wav` without the `ñ` character so Linux/macOS/Windows never have filename issues).
  - **Sound effects are wired:** Chirurgeon hit, trap damage, key pickup, health potion, game over, and footsteps play from their gameplay/screen events. A separate victory sound is not present yet.

### 2.4 Custom Key Bindings Config File
- **What the slides say (`final-project.pdf` slide 16, 39; deliverable slide 25):**
  - Key bindings must be read from a configuration file (for example `config/controls.properties`).
  - Document the format and default keys in `README.md`.
  - If a key in the file is misspelled or missing, fall back to the default key instead of crashing.
- **Example `controls.properties`:**
  ```properties
  move_up=UP
  move_down=DOWN
  move_left=LEFT
  move_right=RIGHT
  sprint=SHIFT_LEFT
  pause=ESCAPE
  zoom_in=EQUALS
  zoom_out=MINUS
  ```

---

## 3. Code Structure (OOP) Requirements (`15%` of project grade)

### 3.1 `GameObject` Parent Class
- **What the slides say (`final-project.pdf` slide 15):**
  > *"Every object type is its own class, inheriting from a shared `GameObject`. Shared attributes and behaviour live in superclasses or interfaces: no copy-paste."*
- **Right now:** `Player`, `Enemy`, `Trap`, `Key`, and `Potion` are completely separate classes with no shared parent class.
- **How to organize it simply:**
  ```text
  GameObject (abstract: x, y, width, height, getBounds(), update(dt))
  ├── Wall
  ├── EntryPoint
  ├── ExitDoor (locked / unlocked)
  ├── Obstacle (abstract: damage, cooldown)
  │   ├── Trap (static)
  │   ├── Enemy (dynamic, has AI state machine)
  │   └── [Your 3rd Obstacle]
  ├── Collectable (abstract: collected, onCollect(player))
  │   ├── Key
  │   ├── Potion (extra life)
  │   └── PowerUp (speed boost or shield)
  └── Player
  ```
- **Tip:** Keep drawing (sprites/textures) separate from logic where possible so unit tests can run without opening a game window (`final-project.pdf` slide 39).

---

## 4. Mandatory Advanced Systems (Required for 100%)

The slides (`final-project.pdf` slides 21–25) mark **3 systems as MANDATORY** and **2 pairs as CHOOSE-ONE**. Missing any of these loses points from the 100% baseline.

### 4.1 Theme A (MANDATORY): Save & Load Full Game State
- **What it means:** Save the *exact* mid-game state to a file on disk (JSON or `.properties`) so you can quit the game, reopen it, and continue right where you left off.
- **What must be saved:** current map name, player `(x, y)`, lives, score, whether you have the key / power-ups, and each enemy's `(x, y)` and AI state.
- **Right now:** `SaveData.java` only saves `lastLevel` and `highestUnlocked`.

### 4.2 Theme B (MANDATORY): Event System (Publish / Subscribe)
- **What it means in plain English:** Instead of `Player` or `GameScreen` directly telling `Hud`, `AudioManager`, and `Achievements` what to do, gameplay code shouts out an **event** (like `"KeyCollected"` or `"PlayerHit"`), and any system that cares **subscribes** (listens) to that event.
- **Simple way to build it:**
  - Create a small `EventBus` class with `subscribe(Class<T> type, Consumer<T> listener)` and `publish(Object event)`.
  - Create simple event classes: `PlayerDamagedEvent`, `KeyCollectedEvent`, `ScoreChangedEvent`, `VictoryEvent`, `GameOverEvent`.
  - `Hud`, `AudioManager`, and `Achievements` subscribe to these events.

### 4.3 Theme B (CHOOSE-ONE): Pick ONE of these two
- **Option 1 — Achievements:** Load a list of achievements from a file (e.g. `achievements.properties` or JSON) and unlock them when the `EventBus` fires matching events (e.g. `"Win a level without taking damage"`, `"Collect your first key"`). Show a small popup or achievements screen.
- **Option 2 — Developer Console:** Press a key (like `` ` `` or `F1`) to open a text box where you can type commands like `heal`, `key`, `speed 400`, `god`. Store commands in a `HashMap<String, Command>` where `Command` is an interface with `execute(String[] args)`.
- **Recommendation for beginners:** **Achievements** fits naturally with the Event System you already have to build!

### 4.4 Theme C (CHOOSE-ONE): Pick ONE of these two
- **Option 1 — Leaderboard + High-Score Screen:** Save the top 5–10 scores (player name / map / score / date) to a file on disk and add a `HIGH SCORES` button to the main menu that displays them sorted from highest to lowest.
- **Option 2 — Character Progression + Skill Tree:** Earn XP during runs and spend it on upgrades (more max lives, faster sprint, shorter cooldown).
- **Recommendation for beginners:** **Leaderboard + High-Score Screen** is much simpler, faster to build, and easy to test. *(Doing both well counts as Bonus points.)*

### 4.5 Theme D (MANDATORY): Enemy AI State Machine (4 States)
- **Right now:** `Enemy.java` patrols left and right near its spawn and chases the player when close. Explicit `EVADE` and `RETREAT` behaviors and a four-state state machine still need to be implemented.
- **What it means:** Instead of one `if/else` in `Enemy.java`, give each enemy an `enum AiState { PATROL, ATTACK, EVADE, RETREAT }` with clear rules for switching between them:
  - **`PATROL`**: Enemy walks back and forth between waypoints (or around its area) when the player is far away.
  - **`ATTACK`**: Player comes within detection range -> enemy chases and attacks the player.
  - **`EVADE`**: Player has an active power-up (like Shield/Invincibility) OR enemy is dodging a hazard -> enemy moves *away* from the player.
  - **`RETREAT`**: Player gets too far away, or enemy hits a low-stamina/post-attack cooldown -> enemy returns back to its home/patrol area, then switches back to `PATROL`.
- **Bonus tip:** Because `AiState` is pure Java logic, it is very easy to write JUnit tests for every transition!

---

## 5. Documentation, Tests & Final Deliverables (`10%` + Presentation)

### 5.1 `README.md` (Currently only 2 lines!)
Must include all of these sections (`final-project.pdf` slides 16, 27, 36; deliverable slides 22, 28):
- Project structure (what each folder/package does)
- How to build and run (`./gradlew clean build`, `./gradlew lwjgl3:run`, `./gradlew lwjgl3:dist`) and required JDK version
- Controls & default key bindings
- Gameplay rules (obstacles, lives, cooldown, score, power-ups, reset rules)
- `.properties` map format, object types `0–5`, validation rules, and maps folder path
- Configuration file format (key bindings, save file)
- Complete list of dependencies (must match `build.gradle` — no undeclared jars)
- **Asset credits:** every external sprite, sound, music track, or tutorial adapted, with source + licence
- Known limitations
- Team member responsibilities (who built what)
- Bonus features (if any, clearly labelled)

### 5.2 UML Class Diagram & JavaDoc
- **UML diagram:** Add an image or `.puml`/`.svg`/`.png` UML class diagram in the repo showing our **actual finished classes**, inheritance (`GameObject`), interfaces, and relationships.
- **JavaDoc:** Add `/** ... */` comments on every class and every `public` method explaining what it does, its `@param` inputs, `@return` value, and any exceptions/side effects.

### 5.3 Unit Tests (`core/src/test/`)
We already have `TrapTest` and `MovementTest`. We should add JUnit tests for:
- `.properties` map parser & validator (valid map, missing entry, missing exit, out-of-range value, duplicate coordinates, empty file, non-numeric value)
- Key-bindings config loader (bad values fall back to defaults)
- Collision rules (wall, locked vs. unlocked exit, obstacles, key)
- Score calculation & reset rules
- Enemy AI state machine (`PATROL` / `ATTACK` / `EVADE` / `RETREAT` transitions)

### 5.4 Submission & Presentation Checklist (`final-project-deliverable.pdf`)
- **Clean build check:** Test a fresh clone (`git clone` -> `./gradlew --no-daemon clean build` -> `./gradlew lwjgl3:run`) on **both Ubuntu and macOS**.
- **Stack check:** Our `build.gradle` uses Java 21 / Gradle 9.8.0 / libGDX 1.14.2, whereas the slides list JDK 26 / Gradle 8.5 / libGDX 1.12.1 — ask your advisor/tutor if our versions are fine.
- **Git hygiene:** Merge all branches into `submission` and tag `v1.0-final`. Remove unnecessary non-project files if not needed (`study-guides/`, `study-guides.zip`, `main.py`, the two PDFs).
- **Screencast:** 5–7 minutes, 1080p MP4, named `<TeamName>-Maze Runner-FoP.mp4`, recorded from the `v1.0-final` tag (Intro 30s -> Gameplay victory + game-over 2–3m -> Technical/UML 1.5–2m -> Challenges 30–60s).
- **Live presentation (20 min):** 5 min setup + 10 min talk/demo (1 stock map + 1 custom map) + 5 min individual Q&A. Remember: **70% of the presentation grade is individual**, so every member must be able to explain the code they wrote!
- **Peer review:** Every team member must fill in the peer-review form before the presentation.

---

## 6. Suggested Way to Split the Work (5-Person Team)

If you want to divide the remaining work cleanly among 5 teammates:

1. **Person 1 — Maps & Config:** `.properties` map loader + validator, dynamic map folder menu, custom key-bindings config file + JUnit tests for both.
2. **Person 2 — OOP & Core Gameplay:** `GameObject` hierarchy refactor, arrow keys + `Shift` sprint, locked exit wall collision, 3rd obstacle type, power-up collectable.
3. **Person 3 — Enemy AI & Event System:** Enemy 4-state AI machine (`Patrol`/`Attack`/`Evade`/`Retreat`), `EventBus` publish/subscribe system + Achievements (Theme B) + JUnit tests.
4. **Person 4 — Screens, Camera, Audio & HUD:** True Pause (`Esc` + `Continue`), Victory & Game-Over screens, camera zoom + small-map fix, HUD viewport fix + nearest-exit arrow, 3 music tracks + 4 SFX.
5. **Person 5 — Save/Load, Score, Leaderboard & Docs:** Full game state save/load to disk (Theme A), Score system + Leaderboard screen (Theme C), `README.md`, UML diagram, JavaDoc pass, and clean-clone testing.
