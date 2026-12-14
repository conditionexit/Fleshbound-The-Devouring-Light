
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
| **3 different obstacle types** (trap + enemy + our own idea) | 🟡 | `Saw.java` added in `level1.tmx`, but it is still static (no distinct movement/mechanic vs. traps), plays no hit SFX, and is missing from `level2.tmx` & `level3.tmx` |
| Entry & exit look different + support **multiple exits** | 🟡 | Code only remembers 1 exit; arrow should point to the **nearest** exit and stay readable at all zoom levels |
| HUD stays readable when resizing window or zooming | 🟡 | HUD stretches on different window shapes (and `Hud.dispose()` double-disposes `keyTex`) |
| **Score** system | ❌ | No score anywhere yet |
| Extra lives **and power-ups** | 🟡 | We have a health potion, but no power-up (like speed boost or shield) |
| **Victory screen** on every stock map (+ Game Over) | 🟡 | Both screens exist with Return to Menu (Game Over plays `DeathSound.wav`), **but** `Main.nextLevel()` skips Victory on earlier levels instead of showing Victory on every map |

### Technical & Audio (`25%` of project grade)
| Feature | Status | Short Summary |
|---|---|---|
| **Load `.properties` maps** (`0–5` grid) & reject broken ones | 🚨 | We only load `.tmx` maps right now; grader will drop `.properties` maps in our folder |
| **Map menu auto-lists** all valid maps in the maps folder | 🚨 | Right now 3 maps are hardcoded in `LevelRegistry.java` |
| Multiple window sizes & resizing (`800x600` up to fullscreen) | 🟡 | Resizing works; add `800x600` to `DisplaySettings` and test HUD |
| **Camera zoom** (with min and max limits) + small-map safety | ❌ | No zoom yet; camera crashes if a map is smaller than `640x500` |
| **Sound effects** (life lost, key, victory, game over) | 🟡 | Chirurgeon hit, trap, key, potion, game over, and footsteps work, but **Victory SFX** and **Saw hit SFX** are still missing |
| **Custom key bindings** loaded from a config file | ❌ | Keys are hardcoded in `Player.java`; also needs a clear error message on corrupted config |
| **Build hygiene & approved libraries** | 🟡 | Fix/justify any build warnings, verify all dependencies are approved & listed in `README.md`, and fix missing 32/64px window icons |

### Code Structure / OOP (`15%` of project grade)
| Feature | Status | Short Summary |
|---|---|---|
| Shared **`GameObject` parent class** for all map/game objects | ✅ | `Player`, `Enemy`, `Trap`, `Key`, and `Potion` now extend `abstract class GameObject` (any future 3rd obstacle or power-up should extend it too) |
| Separate concerns & **headless core-logic interface** | 🟡 | Skipped for now (`SaveData`, `AudioManager`, `Hud`/menus, `Movement`, `TrapRenderer` are already separate; `GameScreen` still mixes updates & drawing) |

### Mandatory Advanced Systems (Required for 100%)
| Theme | Requirement | Status | Short Summary |
|---|---|---|---|
| **Theme A (Mandatory)** | **Save & load full game state** to disk (position, lives, score, key, map, enemies) | 🟡 | `SaveData` saves level, player `(x, y)`, lives, key, and potion, but still lacks score, power-ups, map name/path, and enemy positions/AI state |
| **Theme B (Mandatory)** | **Event system** (gameplay sends events; UI/audio listen) | ❌ | Not started yet |
| **Theme B (Pick 1)** | **Achievements** (from file) **OR** **Developer Console** (`HashMap<String, Command>`) | ❌ | Not started yet |
| **Theme C (Pick 1)** | **Leaderboard / High Scores** (saved on disk) **OR** **XP + Skill Tree** | ❌ | Not started yet |
| **Theme D (Mandatory)** | **Enemy AI with 4 states:** `Patrol`, `Attack`, `Evade`, `Retreat` | 🟡 | Patrol and chase/return exist; explicit 4-state machine with `Evade` and `Retreat` transitions is still missing |

### Docs, Tests & Submission (`10%` of project grade)
| Deliverable | Status | Short Summary |
|---|---|---|
| Complete **`README.md`** | 🟡 | 36 lines drafted, but still missing updated controls, `.properties` map & config formats, dependencies, asset credits/licences, gameplay/reset rules, and team roles |
| **UML class diagram** matching our real code | ❌ | Not created yet |
| **JavaDoc** comments on every class and public method | 🟡 | Many methods still need `@param`, `@return`, exceptions, and side effects |
| **Unit tests** (map loader, config, collision, score, AI, headless tick) | ❌ | No unit tests currently in `core/src/test/` |
| **`submission` branch**, **`v1.0-final` tag**, **screencast**, **peer review** | ❌ | Needed before the final deadline |

### Teamwork, Git & Creativity (`15%` of project grade)
| Area | Status | Short Summary |
|---|---|---|
| **Teamwork & Git process (`10%`)** | 🟡 | Regular commits exist, but we need a current responsibilities doc, peer-review forms, and to untrack IDE/session/non-project files (`.serena/`, `mygame.tiled-session`, PDFs) |
| **Creativity & coherence (`5%`)** | 🟡 | Cohesive dark aesthetic and custom audio/art; document the story/concept in `README.md` and give our 3rd obstacle (`Saw`) a distinct mechanic |

---

## 1. Core Gameplay: What Needs Fixing

### 1.1 Arrow Keys + Running (`Shift`) ✅
- **What the slides say:** The player must move in 4 directions and run when holding `Shift + arrow key` (`final-project.pdf` slides 8, 34).
- **Done:** `Player.java` handles 4-directional movement with both `W, A, S, D` and the arrow keys (`UP, DOWN, LEFT, RIGHT`), and multiplies movement speed and walk animation speed by `1.5x` (`SPRINT_MULTIPLIER`) while `SHIFT_LEFT` or `SHIFT_RIGHT` is held.
- **Note:** Loading custom key bindings from a config file is tracked separately in [2.4 Custom Key Bindings Config File](#24-custom-key-bindings-config-file).

### 1.2 A 3rd Obstacle Type (Our Own Invention)
- **What the slides say:** We need **3 clearly different obstacle types** (`final-project.pdf` slides 8, 9, 34):
  1. Static trap (we have spike traps in `Trap.java`)
  2. Dynamic enemy (we have Chirurgeons in `Enemy.java`)
  3. **Our own invention** that behaves *clearly differently* from both, removes 1 life per hit with **VFX + SFX**, and is present on **every accepted map**.
- **Right now:** `Saw.java` has been added and wired into `Maze.java` and `GameScreen.java` (damages the player with the 2s cooldown and blinking VFX), **but** it does not yet satisfy all slide requirements:
  1. **Distinct behaviour:** `Saw` is currently a completely stationary 32×32 hitbox (no movement, spinning/animation, or timer), which makes it too close to a second static trap rather than a clearly distinct obstacle.
  2. **Missing hit SFX:** `GameScreen.java` calls `player.takeDamage()` on saw contact without playing a sound effect (slides 8 & 34 require VFX + SFX on each hit).
  3. **Not on all maps:** `saw_1` and `saw_2` only exist in `level1.tmx`; `level2.tmx` and `level3.tmx` have no saws (slide 34 requires all three obstacle kinds on every accepted map).
- **What to do:**
  - Give `Saw` a clearly distinct behaviour (e.g. moving back and forth along a track/corridor, bouncing between walls, or spinning/toggling on a cycle) and reset it cleanly on level restart.
  - Play a damage SFX in `GameScreen.java` when `player.getLives() < livesBefore` after a `Saw` hit.
  - Add saws to `level2.tmx`, `level3.tmx`, and any `.properties` maps.

### 1.3 Locked Exit Must Behave Like a Solid Wall
- **What the slides say:** *"Player must collect at least one key before the exit can be used. Until then, the exit behaves **like a wall**."* (`final-project.pdf` slides 10, 34).
- **Right now:** `GameScreen.java` already prevents you from passing to the next level without the key (`if (key == null || !key.isCollected()) return;`). **However**, `Maze.isAreaFree()` only checks the `walls` layer, so the player can still physically walk on top of the locked exit area instead of colliding with it like a wall.
- **What to do:** In collision checking (`isAreaFree`), treat locked exit tiles as solid walls so the player cannot step onto them while `hasKey == false`. Once you pick up the key, unlock the exit so the player can step into it and trigger Victory. (This will matter especially on `.properties` maps where `3` is an exit tile on the outer border.)

### 1.4 Entry & Exit Visuals + Nearest Exit Arrow
- **What the slides say:** Entry and exit must be on the **outer border** and look different on the map, a map can have more than one exit, and the HUD arrow must point to the **nearest** exit and stay readable at every supported window size and zoom level (`final-project.pdf` slides 7, 10).
- **Right now:** `Maze.java` only stores one `exitArea`, and `GameScreen.drawGateArrow()` draws the arrow in world space over the player's head (so once zoom is added, it will scale with zoom instead of staying a consistent HUD size).
- **What to do:** Store a `List` of exits, draw distinct sprites/colors for entry vs. exit (and locked vs. unlocked exit), calculate which exit is closest to the player, and render the arrow in the HUD (or keep its screen size stable across zoom levels).

### 1.5 True Pause (`Esc` Menu) ✅
- **What the slides say:** Pressing `Esc` pauses the game and switches to pause music. The menu has **Continue**, **Load a new map**, and **Exit**. Clicking **Continue** puts you back in the exact same spot with nothing moved while paused (`final-project.pdf` slides 11, 35).
- **Done:** Pressing `Esc` opens `PauseScreen` while keeping `GameScreen` alive in `Main.pausedGame` (freezing enemies, traps, and player state) and switches to the pause music track (`Lingering Hallways.ogg`). Clicking `CONTINUE` (on either `PauseScreen` or `MenuScreen`) or pressing `Esc` again resumes from the exact same spot and switches back to gameplay music.

### 1.6 Victory & Game-Over Screens
- **What the slides say:** There must be clear **Victory** and **Game Over** screens, both with a **Return to Menu** button, and **every accepted/stock map must be playable to Victory** (`final-project.pdf` slides 12, 34, 37, 38; deliverable slide 24).
- **Right now:** `GameWinScreen` and `GameOverScreen` exist with `RETRY` / `PLAY AGAIN`, `LEVEL SELECT`, and `RETURN TO MENU` buttons (and Game Over plays `DeathSound.wav`). **However**, `Main.nextLevel()` immediately jumps to the next level on levels 1 and 2 instead of showing Victory — so when the grader tests 4 stock maps, maps 1–3 will skip the Victory screen.
- **What to do:**
  - Show `GameWinScreen` whenever the player reaches an open exit on **any** map (with a `NEXT LEVEL` button if another level exists, plus `PLAY AGAIN`, `LEVEL SELECT`, and `RETURN TO MENU`).
  - Clear mid-level saved progress when a level is completed (right now `GameScreen.checkExit()` skips `clearProgress()` on the final level).
  - Once Score (1.7) and Victory SFX (2.3) are added, display the final score and play the victory sound effect on `GameWinScreen`.

### 1.7 Score, Power-Ups & Reset Rules
- **What the slides say:** Add a **score** (for example based on time left, lives left, and items collected), **power-ups** in addition to extra lives, and clearly define & test how score, lives, power-ups, and temporary effects **reset** on a new map or new game (`final-project.pdf` slide 12; deliverable slide 24).
- **Right now:** We have a health potion (`Potion.java`), but no score and no power-ups.
- **What to do:**
  - Track a `score` number (e.g. `+100` for key, `+50` for potion/power-up, time bonus on victory, `-25` on damage) and show it on the HUD.
  - Add at least one power-up (e.g. a **Speed Boots** item that makes you faster for 5 seconds, or a **Shield** that blocks the next hit).
  - Document and verify in tests that score, lives, power-ups, and temporary timers reset cleanly to defaults whenever starting a new game or loading a new map.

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
  2. Write a `MapLoader` + `MapValidator` class that reads `.properties` files, checks for errors (empty file, bad coordinates, **duplicate coordinates**, non-numeric values, out-of-range types, missing entry, missing exit, **entry/exit not on the outer border**, or exit not reachable from entry via BFS), and rejects invalid files cleanly (and document in `README.md` whether missing interior cells are coerced to `0 = free` or rejected, per `final-project.pdf` slides 7, 13, 39 and deliverable slide 25).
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
  - **3 different background music tracks:** one for the **menu**, one for **gameplay**, and one for **pause**. They must switch cleanly without playing on top of each other or going silent.
  - Sound effects for **life lost (every obstacle)**, **key collected**, **victory**, and **game over**.
- **Right now:**
  - **3 music tracks are done:** `AudioManager.java` switches cleanly between `Empty Orpheum.ogg` (menu), `solitarieña.ogg` (gameplay), and `Lingering Hallways.ogg` (pause) via `Main.render()` (consider renaming `solitarieña.ogg` without the `ñ` character so Linux/macOS/Windows never have filename issues).
  - **Sound effects are partly done (🟡):** Chirurgeon hit, trap damage, key pickup, health potion, game over (`DeathSound.wav`), and footsteps work. **Still missing:** a **Victory SFX** on `GameWinScreen` and a **damage SFX on `Saw` hits** in `GameScreen.java`.

### 2.4 Custom Key Bindings Config File
- **What the slides say (`final-project.pdf` slides 16, 39; deliverable slide 25):**
  - Key bindings must be read from a configuration file (for example `config/controls.properties`).
  - Document the format and default keys in `README.md`.
  - If a key in the file is misspelled or missing, fall back to the default key instead of crashing; if the config file is **corrupted**, show/log a **clear error message** (`final-project-deliverable.pdf` slide 25).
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

### 3.1 `GameObject` Parent Class ✅
- **What the slides say (`final-project.pdf` slide 15):**
  > *"Every object type is its own class, inheriting from a shared `GameObject`. Shared attributes and behaviour live in superclasses or interfaces: no copy-paste."*
- **Done:** `GameObject.java` (abstract: `x`, `y`, `width`, `height`, getters, and `overlaps(...)`) is the shared parent of `Player`, `Enemy`, `Trap`, `Key`, and `Potion`. Make sure any new 3rd obstacle or power-up also extends `GameObject`.

### 3.2 Separation of Concerns & Headless Core Logic (Skipped for now)
- **What the slides say (`final-project.pdf` slides 15, 39):**
  - Separate concerns cleanly: **game state, rendering, input, collision, persistence, UI**.
  - Keep pure-logic classes (collision resolver, scoring, enemy AI state machine) **unit-testable without libGDX**.
  - **Headless run of core logic:** extract game state updates behind an interface (e.g. `GameWorld` / `Updatable`) so a JUnit test can tick the world without opening a window.
- **Right now:** `GameScreen.java` directly handles input, movement, collision, audio, and rendering together, and `Player`/`Enemy` load textures/sounds inside their constructors (preventing headless unit tests).

---

## 4. Mandatory Advanced Systems (Required for 100%)

The slides (`final-project.pdf` slides 21–25) mark **3 systems as MANDATORY** and **2 pairs as CHOOSE-ONE**. Missing any of these loses points from the 100% baseline.

### 4.1 Theme A (MANDATORY): Save & Load Full Game State
- **What it means:** Save the *exact* mid-game state to a file on disk (JSON or `.properties`) so you can quit the game, reopen it, and continue right where you left off.
- **What must be saved:** current map name/path, player `(x, y)`, lives, score, whether you have the key / power-ups, and each enemy's `(x, y)` and AI state.
- **Right now (🟡):** `SaveData.java` already persists `lastLevel`, `highestUnlocked`, and mid-level `level`, player `(x, y)`, `lives`, `hasKey`, and `usedPotion`. **Still missing:** `score`, active/collected `power-ups`, map filename/path (needed for `.properties` maps), and each enemy's `(x, y)` and AI state (plus clearing mid-level progress when completing the final level in `GameScreen.checkExit()`).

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

## 5. Documentation, Tests & Final Deliverables (`10%` + `15%` Teamwork/Creativity + Presentation)

### 5.1 `README.md` (Currently 36 lines — still missing required sections)
Currently drafted with a short overview and run command, but still says movement is WASD-only and notes that asset credits/licences have not been collected yet. Must include all of these sections (`final-project.pdf` slides 16, 27, 36; deliverable slides 22, 28):
- Game story / concept (supports the `5%` Creativity & coherence slice)
- Project structure (what each folder/package does)
- How to build and run (`./gradlew clean build`, `./gradlew lwjgl3:run`, `./gradlew lwjgl3:dist`) and required JDK version
- Controls & default key bindings (WASD + arrow keys, `Shift` sprint, `Esc`, zoom)
- Gameplay rules (all 3 obstacles, lives, cooldown, score, power-ups, and **reset rules** on new map/new game)
- `.properties` map format, object types `0–5`, **validation rules** (reject vs. coerce to free, outer-border entry/exit), and maps folder path
- Configuration file format (key bindings + defaults + invalid/corrupted-file behaviour, save file)
- Complete list of dependencies (must match `build.gradle` / `core/build.gradle` / `lwjgl3/build.gradle` — **only approved libGDX extensions**, no undeclared jars)
- **Asset credits:** every external sprite, sound, music track, or tutorial adapted, with source + licence
- Known limitations
- Team member responsibilities (who built what — kept current when work shifts)
- Bonus features (if any, clearly labelled)

### 5.2 UML Class Diagram & JavaDoc
- **UML diagram:** Add an image or `.puml`/`.svg`/`.png` UML class diagram in the repo showing our **actual finished classes**, inheritance (`GameObject`), interfaces, and relationships.
- **JavaDoc:** Add `/** ... */` comments on every class and every `public` method explaining what it does, its `@param` inputs, `@return` value, and any exceptions/side effects.

### 5.3 Unit Tests (`core/src/test/`)
We already have `TrapTest` and `MovementTest`. We should add JUnit tests for:
- `.properties` map parser & validator (valid map, missing entry, missing exit, entry/exit not on outer border, out-of-range value, duplicate coordinates, empty file, non-numeric value)
- Key-bindings config loader (bad/missing values fall back to defaults; corrupted file produces clear error message)
- Collision rules (wall, locked vs. unlocked exit, all 3 obstacles, key)
- Score calculation & reset rules (new map / new game resets score, lives, power-ups, timers)
- Enemy AI state machine (`PATROL` / `ATTACK` / `EVADE` / `RETREAT` transitions)
- Headless core-logic world tick (without opening a libGDX window)

### 5.4 Submission, Teamwork & Presentation Checklist (`final-project-deliverable.pdf`)
- **Clean build & build hygiene:** Test a fresh clone (`git clone` -> `./gradlew --no-daemon clean build` -> `./gradlew lwjgl3:run`) on **both Ubuntu and macOS**. Fix or justify every compiler/build warning (`final-project.pdf` slide 39), avoid hard-coded absolute paths or Windows backslashes (`Paths.get(...)`), and verify only approved libGDX extensions are used.
- **Stack check:** Our `build.gradle` uses Java 21 / Gradle 9.8.0 / libGDX 1.14.2, whereas the slides list JDK 26 / Gradle 8.5 / libGDX 1.12.1 — ask your advisor/tutor if our versions are fine.
- **Git hygiene & Teamwork (`10%`):** Merge all feature branches into `submission` and tag `v1.0-final`. Ensure commits from all 5 members and a regular integration cadence (no single giant merge). Keep the contribution/responsibilities document current. **Do not commit** IDE caches, session files, build output, or non-project files — untrack `.serena/`, `lwjgl3/mygame.tiled-session`, `final-project*.pdf` (and remove `study-guides/`, `study-guides.zip`, `main.py` if unused).
- **Pre-submission checks (`final-project.pdf` slide 40; deliverable slides 26, 28):** Run a **10-minute cold playtest** with a non-teammate and fix the top 3 confusions; walk the rubric self-score and close all reds/ambers before pushing the final tag.
- **Screencast:** 5–7 minutes, 1080p MP4 (full-screen or 1080p windowed), named `<TeamName>-Maze Runner-FoP.mp4`, recorded from the `v1.0-final` tag (Intro 30s -> Gameplay victory + game-over 2–3m -> Technical/UML 1.5–2m -> Challenges 30–60s). **Verify the exported video plays on a second machine before uploading.**
- **Live presentation (20 min):** 5 min setup + 10 min talk/demo (1m context, 2–3m architecture/UML, 3–4m live demo on 1 stock map + 1 custom map, 2m deep dive, 30s close) + 5 min individual Q&A. Remember: **70% of the presentation grade is individual**, and every member must be able to defend *any* code they wrote (even parts they did not present).
- **Peer review:** Every team member must fill in the peer-review form before the presentation.

### 5.5 Small Bugs Found in Current Code
- **Double-dispose of `keyTexture`:** `Hud.dispose()` calls `keyTex.dispose()` even though `Hud.java` says it is owned by `GameScreen` and `GameScreen.dispose()` also disposes `keyTexture`. Remove `keyTex.dispose()` from `Hud.dispose()`.
- **Missing window icon sizes:** `Lwjgl3Launcher.java` loads `fleshbound-icon-64.png` and `fleshbound-icon-32.png`, which do not exist in `lwjgl3/src/main/resources/` (only `128` and `16` exist). Either add those two files or remove the missing entries.

---

## 6. Suggested Way to Split the Work (5-Person Team)

If you want to divide the remaining work cleanly among 5 teammates:

1. **Person 1 — Maps & Config:** `.properties` map loader + validator (including outer-border & duplicate checks), dynamic map folder menu, custom key-bindings config file (with corrupted-file error message) + JUnit tests for both.
2. **Person 2 — OOP & Core Gameplay:** `GameObject` hierarchy refactor + headless core-logic interface, locked exit wall collision, finish 3rd obstacle (`Saw`: distinct movement/behaviour, hit SFX, all maps), power-up collectable.
3. **Person 3 — Enemy AI & Event System:** Enemy 4-state AI machine (`Patrol`/`Attack`/`Evade`/`Retreat`), `EventBus` publish/subscribe system + Achievements (Theme B) + JUnit tests.
4. **Person 4 — Screens, Camera, Audio & HUD:** Trigger Victory on every map + Victory SFX + `Saw` hit SFX, camera zoom + small-map fix, HUD viewport/double-dispose fix + nearest-exit arrow, `800x600` window mode, fix missing 32/64px launcher icons.
5. **Person 5 — Save/Load, Score, Leaderboard & Docs:** Finish Theme A full state save/load (score, power-ups, map name, enemy state), Score system + reset rules + Leaderboard screen (Theme C), complete `README.md` (with story, asset credits & team roles), UML diagram, JavaDoc pass, Git cleanup, and clean-clone testing.
