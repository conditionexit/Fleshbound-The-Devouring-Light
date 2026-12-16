# What Is Missing in Fleshbound (`MISSING_FEATURES.md`)

This guide compares our **actual current codebase** against every requirement in `final-project.pdf` and `final-project-deliverable.pdf`.

It is split into three practical parts:
1. **What Is Already Done ✅** (so we don't redo finished work)
2. **Absolutely Necessary for 100% 🚨** (the smallest, safest path to full baseline marks — **do these first**)
3. **Small, High-Impact Bonus Features ⭐** (bite-sized additions worth up to **+10% extra** once the 100% baseline is green)

---

## Quick Status Dashboard

- ✅ = Done and working
- 🟡 = Partly done (needs a small fix or completion)
- ❌ = Not implemented yet
- 🚨 = **Grader Blocker** (will immediately fail the lecturer's automated/manual grading checks if left as-is)

### 1. Core Gameplay (`35%` of project grade)
| Requirement | Status | Current State in Code |
|---|---|---|

### 2. Technical, Camera & Audio (`25%` of project grade)
| Requirement | Status | Current State in Code |
|---|---|---|
| **Load `.properties` maps (`0–5`) + reject broken maps** | 🚨 | `Maze.java` only loads `.tmx`; grader will drop **4 valid** and **3 broken** `.properties` maps into our maps folder |

### 3. OOP & Code Structure (`15%` of project grade)
| Requirement | Status | Current State in Code |
|---|---|---|

### 4. Mandatory Advanced Systems (Required for 100% Baseline)
| Theme | Requirement | Status | Minimum Needed for 100% |
|---|---|---|---|

### 5. Docs, Unit Tests, Git & Deliverables (`25%` of project grade + `20%` course presentation)
| Deliverable | Status | Current State |
|---|---|---|
| **Complete `README.md`** | 🟡 | 36-line draft exists; missing story (`FleshBound_Story.txt`), updated controls, `.properties` & config formats, dependency list, asset licences, reset rules, team roles |
| **Final UML diagram + JavaDoc** | 🟡 | No UML file yet; JavaDoc exists on several classes (`Main`, `Enemy`, `Trap`) but needs full pass on all classes & `public` methods |
| **Git hygiene, `submission` branch, `v1.0-final` tag** | 🟡 | Active commits from team; untrack `.serena/`, `*.tiled-session`, `*.tiled-project`, PDFs, `study-guides*`, `main.py` before final tag; confirm JDK 21 / libGDX 1.14.2 stack with advisor |

---

## PART 1: Absolutely Necessary for 100% (Do These First)

> **Golden Rule from the Slides (`final-project-deliverable.pdf` slide 31):**
> *"A working, documented, submitted game beats a brilliant unfinished one... Two well-finished advanced systems beat four half-built ones. A broken feature costs more than a missing one."*

Below is the **minimum, cleanest work** required to hit 100% on the rubric.

---

### A. Grader Drop-In Blockers 🚨 (Top Priority)

#### A1. `.properties` Map Loader, Validator & Dynamic Map Folder (`final-project.pdf` slides 7, 13, 35, 37, 39)
At grading time, the lecturer will copy **4 stock `.properties` maps** and **3 deliberately broken `.properties` maps** into our maps folder.
- **Format (`x,y = type`):**
  - `0` = free path, `1` = wall, `2` = entry, `3` = exit, `4` = static trap, `5` = dynamic enemy.
- **Parser & Validator rules (keep in a pure-Java class `MapValidator` / `PropertiesMapLoader` for JUnit testing!):**
  - **Do NOT use `java.util.Properties.load()` directly without line scanning** — `Properties` silently overwrites duplicate `x,y` keys, and the grader explicitly tests **duplicate coordinates** (`deliverable` slide 25)! Read line-by-line with `BufferedReader`, ignoring blank lines and `#` comments.
  - **Reject invalid files cleanly without crashing** when:
    1. File is empty or unreadable
    2. Key is not valid non-negative integers `x,y` or coordinate appears twice
    3. Value is non-numeric or outside `0..5`
    4. Missing entry (`2`) or more than one entry
    5. Missing exit (`3`) (note: **1 or more** exits are allowed!)
    6. Entry or any exit is **not on the outer border** (`x == 0`, `y == 0`, `x == width - 1`, or `y == height - 1`)
    7. No exit is reachable from entry via BFS over non-wall tiles
  - **Missing interior coordinates:** Coerce omitted cells inside `(0..maxX, 0..maxY)` to `0` (free path) — or `1` on unmentioned border cells if needed, as long as documented clearly in `README.md` (slide 13: *"reject, or coerce to free, as specified"*).
- **⚠️ CRITICAL CATCH — Spawning the Key & 3rd Obstacle on `.properties` Maps:**
  - Notice that types `0–5` only define `free, wall, entry, exit, trap, enemy` — **there is no number for Key, Saw, Potion, or Power-Up**, yet any value `> 5` must be rejected as out-of-range, AND every stock map must require collecting a key to open the exit and have all 3 obstacle kinds (slide 34 & 37)!
  - **Solution:** After loading a valid `.properties` grid, run BFS from the Entry (`2`) treating Walls (`1`) and locked Exits (`3`) as blocked, and deterministically place **1 `Key`** (e.g. on the farthest reachable `0` tile from Entry), **1 `Saw`** (on a reachable corridor `0` tile), **1 `Potion`**, and **1 `SpeedBoost`**! That guarantees every lecturer stock map has all required items and is 100% winnable.
- **Rendering & Auto-Menu:**
  - Draw `.properties` grids using simple 32×32 floor, wall, entry, and locked/unlocked exit `TextureRegion`s from `tileset.png` / `mainlevbuild.png` (and extract player/enemy walk animations directly from `rekindled_walk.png` and `chirurgeons_walk.png` so `.properties` maps do not depend on a `.tmx` file!).
  - Have `LevelSelectScreen` ("LOAD MAP") scan `assets/maps/` (or `./maps/`) at runtime, run the validator on every `.properties` file, list **every valid map** (unlocked immediately so the grader doesn't have to beat Level 1 first!), and silently skip/log invalid files.

#### A2. Victory on Every Map + Non-Looping Victory SFX (`final-project.pdf` slides 12, 14, 34, 37)
- **Fix `Main.nextLevel()` / `GameScreen.checkExit()`:** Reaching an unlocked exit on **any** map must open `GameWinScreen` (displaying final score, plus `NEXT MAP` if another campaign map exists, `PLAY AGAIN`, `LOAD MAP`, and `RETURN TO MENU`) and call `save.clearProgress()`.
- **Fix `GameWin.wav` looping:** Right now `Main.render()` passes `AudioManager.WIN_MUSIC` (`Sounds/GameWin.wav`) into `playMusic()`, which sets `track.setLooping(true)` so the win sound repeats forever. Play `GameWin.wav` once as a `Sound` in `GameWinScreen.show()` (just like `DeathSound.wav` in `GameOverScreen.show()`), and stop or switch music cleanly.

#### A3. Locked Exit = Solid Wall + Distinct Entry/Exit + Nearest-Exit HUD Arrow (`final-project.pdf` slides 7, 10, 34)
- **Solid locked exit:** Store a `List<Rectangle> exitAreas` in `Maze`. In `Maze.isAreaFree(...)`, if the key is not yet collected, check whether the test rectangle overlaps any `exitArea` and return `false` so a locked exit physically blocks movement like a wall.
- **Visual distinction:** Render Entry tiles and Exit tiles distinctly (and change Exit appearance once the key is collected, e.g. closed red/dark gate vs. glowing open gate).
- **HUD nearest-exit arrow:** Find the closest exit in `exitAreas` to the player and draw the rotating `arrowRegion` inside `Hud.draw(...)` (using `Hud`'s fixed viewport rather than `camera.combined`) so it never shrinks or grows when zooming!

#### A4. Camera Zoom + Small-Map Crash Fix (`final-project.pdf` slides 10, 14, 35, 37; `deliverable` slide 25)
- **Fix small-map crash in `GameScreen.updateCamera()`:**
  ```java
  float halfW = (camera.viewportWidth * camera.zoom) / 2f;
  float halfH = (camera.viewportHeight * camera.zoom) / 2f;
  float camX = (maze.pixelWidth() <= halfW * 2f)
      ? maze.pixelWidth() / 2f
      : MathUtils.clamp(player.getX() + Player.W / 2f, halfW, maze.pixelWidth() - halfW);
  float camY = (maze.pixelHeight() <= halfH * 2f)
      ? maze.pixelHeight() / 2f
      : MathUtils.clamp(player.getY() + Player.H / 2f, halfH, maze.pixelHeight() - halfH);
  ```
- **Add camera zoom:** Support zoom in/out via configurable keys (default `=`/`+` and `-`) and mouse scroll wheel, clamped to `MIN_ZOOM = 0.5f` and `MAX_ZOOM = 1.5f`.
- **Done ✅:** Added `800x600` to `DisplaySettings.MODES`, fixed `Hud.dispose()` double-disposing `keyTex`, and enforced `viewport.apply()` in `GameScreen.render()`.

---

### B. Core Gameplay & OOP Fixes (Fast & Essential)

#### B1. Finish `SpeedBoost` Power-Up (`Player.java`, `SpeedBoost.java`)
1. **Done ✅:** `Player.update(float dt)` now multiplies `BOOST_MULTIPLIER` when boosted, and `SpeedBoost` extends `GameObject`.
2. **Play pickup SFX** when `SpeedBoost` is consumed in `GameScreen.collectItems()` (can reuse `healthPotionSound` at slightly higher pitch `play(vol, 1.25f, 0f)` so no extra audio file is needed!).
3. **Add to all maps:** Place a `speedboost` object in `level2.tmx` and `level3.tmx` (and auto-spawn on `.properties` maps).

#### B2. Finish 3rd Invented Obstacle (`Saw.java`)
1. **Done ✅:** `Saw` now extends `GameObject` and uses `overlaps(...)`.
2. **Distinct behaviour (~15 lines):** Make `Saw` oscillate back and forth horizontally (or vertically) along a corridor (`x += dir * SAW_SPEED * dt`), reversing direction when hitting a wall (`!maze.isAreaFree(...)`) or reaching `MAX_TRAVEL` from `startX`, plus a `reset()` method restoring `x = startX`. Draw it spinning (`rotation += 360f * dt`) via `TextureRegion`. Now it is unmistakably distinct from stationary proximity `Trap`s and player-chasing `Enemy`s!
3. **Play damage SFX:** In `GameScreen.updateGame()`, check `int livesBefore = player.getLives(); player.takeDamage(); if (player.getLives() < livesBefore) trapDamageSound.play(...);`.
4. **Add to all maps:** Add saws to `level2.tmx`, `level3.tmx`, and `.properties` maps (slide 34 requires all 3 obstacle types on every accepted map).

#### B3. Score System & Documented Reset Rules (`final-project.pdf` slide 12; `deliverable` slide 24)
- Keep a pure-Java `ScoreTracker` (easy to JUnit test!):
  - Track `elapsedSeconds`, add `+100` for key pickup, `+50` for potion/power-up, `-25` per life lost (clamped `>= 0`), and on victory add a time + remaining-lives bonus (e.g. `Math.max(0, 300 - (int) elapsedSeconds * 2) + lives * 50`).
- Display `SCORE: <n>` on `Hud`, `GameWinScreen`, and `GameOverScreen`.
- Ensure starting a new game or loading any map resets `score = 0`, `elapsedSeconds = 0`, `lives = MAX_LIVES`, `boostTimeLeft = 0`, `hitCooldown = 0`, and all collectables/obstacles. Document these exact reset rules in `README.md`.

#### B4. Custom Key Bindings Config File (`final-project.pdf` slides 16, 39; `deliverable` slide 25)
- Create `assets/config/controls.properties` (or `./config/controls.properties`):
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
  *(You can still allow secondary WASD defaults or let each action bind primary key via `Input.Keys.valueOf(...)`.)*
- Write a pure-Java `ControlsConfig` parser:
  - Missing or unrecognized key names -> log a warning and fall back to documented default key.
  - Corrupted / unreadable stream -> log a clear error message and fall back to defaults without crashing (`deliverable` slide 25).

---

### C. Mandatory Advanced Systems (Leanest 100% Implementation)

#### C1. Theme A (MANDATORY): Full Game-State Save / Load (`final-project.pdf` slide 22)
Extend `SaveData` so mid-run saving persists **all** required state to disk:
- `mapFile` (works for both `.properties` and `.tmx` maps!), `playerX`, `playerY`, `lives`, `score`, `elapsedTime`, `hasKey`, `usedPotion`, `usedSpeedBoost`, `boostTimeLeft`, and serialized enemy entries (`x,y,state` per enemy, plus saw positions/directions).
- Clicking `CONTINUE` from launch (when no `pausedGame` is in RAM) restores the exact mid-run state.

#### C2. Theme B (MANDATORY): Event System (`EventBus`) (`final-project.pdf` slide 23)
Create a ~35-line pure-Java `EventBus`:
- `subscribe(Class<T> eventType, Consumer<T> listener)` and `publish(Object event)`.
- Events: `PlayerDamagedEvent`, `KeyCollectedEvent`, `PowerUpCollectedEvent`, `ScoreChangedEvent`, `LevelWonEvent`, `GameOverEvent`.
- Have gameplay code publish events, and have `Hud` / `ScoreTracker` / audio / Theme B's chosen feature subscribe to them so gameplay code never calls UI code directly.

#### C3. Theme B (CHOOSE-ONE): Pick **Achievements** (Recommended for 100%)
- Load 4–5 achievements from `assets/config/achievements.properties` (e.g. `first_key`, `untouched_win`, `speed_runner`, `survivor_1hp`).
- `AchievementManager` subscribes to `EventBus`, unlocks matching achievements, persists unlocked IDs, draws a 3-second banner on `Hud`, and lists unlocked/locked achievements on an `ACHIEVEMENTS` menu screen (`UiScreen` makes adding a menu screen ~25 lines!).

#### C4. Theme C (CHOOSE-ONE): Pick **Leaderboard + High-Score Screen** (Recommended for 100%)
- Persist top 10 scores (`mapName`, `score`, `timeSeconds`, `date`) to disk when a level is won.
- Add a `HIGH SCORES` button to `MenuScreen` and `GameWinScreen` using `UiScreen` to display the sorted top scores.

#### C5. Theme D (MANDATORY): 4-State Enemy AI State Machine ✅ (`final-project.pdf` slide 25)
- **Done:** `Enemy.java` now uses `public enum AiState { PATROL, ATTACK, EVADE, RETREAT }` with pure-Java `Enemy.nextState(playerDistance, playerBoosted, offPatrolLine)`:
  - `PATROL`: outside `CHASE_RANGE` and on patrol line.
  - `ATTACK`: inside `CHASE_RANGE` and player is not speed-boosted.
  - `EVADE`: inside `CHASE_RANGE` while `player.isSpeedBoosted()` -> moves away from player via `moveAway(...)`.
  - `RETREAT`: outside `CHASE_RANGE` and off patrol line -> returns to `(homeX, homeY)`, then transitions back to `PATROL`.

---

### D. Required Unit Tests, Docs & Submission Hygiene

1. **JUnit 5 Unit Tests (`core/src/test/java/`)** — Currently empty! Add tests for:
   - `PropertiesMapLoaderTest`: valid map, empty file, missing entry, missing exit, inner (non-border) entry/exit, out-of-range value (`6`, `-1`), non-numeric value, **duplicate coordinates**, unreachable exit, and auto-key placement.
   - `ControlsConfigTest`: valid bindings, invalid key fallback to default, corrupted input error handling.
   - `EnemyAiStateTest`: `PATROL -> ATTACK -> EVADE -> RETREAT -> PATROL` state transitions without opening a libGDX window.
   - `GameplayLogicTest`: `GameObject.overlaps`, `Trap` state cycle & hit debouncing, `Movement.moveWithSlide`, `ScoreTracker` math & reset rules, `EventBus` pub/sub + achievement unlock.
2. **`README.md`, Final UML & JavaDoc:**
   - Expand `README.md` with: Story summary (from `FleshBound_Story.txt`), project layout, exact JDK & Gradle build/run commands, controls & `controls.properties` format, gameplay/obstacle/score/reset rules, `.properties` map spec & validation rules, **complete dependency list matching `build.gradle`**, **external asset sources & licences**, known limitations, team member responsibilities, and clearly labeled **Bonus Features**.
   - Commit a final **UML Class Diagram** (`docs/uml.png` or `uml.svg` + `.puml`) matching the finished classes.
   - Add JavaDoc (`/** ... */` with `@param`, `@return`, side effects) on every class and `public` method.
3. **Repo & Build Hygiene before Tagging `v1.0-final`:**
   - **Check stack versions with advisor:** Our repo uses **JDK 21 / Gradle 9.8 / libGDX 1.14.2** (and `io.github.fourlastor:construo` in `lwjgl3/build.gradle`), whereas slide 17 lists template **JDK 26 (or JDK 17 IDE note) / Gradle 8.5 / libGDX 1.12.1** and slide 16 says *"Only approved libGDX extensions"*. Confirm with your advisor/tutor that our versions are accepted (and remove `construo` if unused, since `./gradlew lwjgl3:dist` only needs the standard `jar` task!).
   - Rename `assets/Audio/Music/solitarieña.ogg` -> `solitariena.ogg` so non-ASCII filenames never break across Linux/macOS/Windows zips or filesystems.
   - Untrack non-submission clutter (`git rm --cached`): `.serena/`, `lwjgl3/mygame.tiled-session`, `lwjgl3/mygame.tiled-project`, `assets/untitled.tiled-project`, `final-project*.pdf`, `study-guides/`, `study-guides.zip`, `main.py` (move story notes into `README.md` or `docs/`).
   - Merge into `submission` branch, tag `v1.0-final`, test fresh clone in `/tmp/verify` (`./gradlew --no-daemon clean build && ./gradlew lwjgl3:run`) on Ubuntu + macOS, record the 5–7 min 1080p screencast (`<TeamName>-Maze Runner-FoP.mp4`), and submit peer reviews.

---

## PART 2: Small, High-Value Bonus Features ⭐ (Up to +10% Extra)

> **Bonus Policy (`final-project-deliverable.pdf` slide 23):**
> - Adds up to **~10%** on top of the project implementation grade.
> - **Must be stable, documented, and integrated** — never ship a half-broken bonus feature.
> - **Must be clearly labeled under a `## Bonus Features` heading in `README.md`** so the grader spots and credits every single one.

Here are the **smallest, highest-ROI bonus features** explicitly named in the slides, ranked from **easiest/safest** to **medium**:

### ⭐ Bonus 1: "The Devouring Light" Lamp Radius / Fog of War (~45 lines — Explicitly listed on Slide 33!)
- **Why graders will love it:** Slide 33 explicitly names **`fog of war`** as a Bonus feature, AND it directly embodies `FleshBound_Story.txt` (*"humanoid beings whose heads are living lamps"*).
- **How to build it with zero shaders or extra libraries:**
  - Just like `Shadow.java` generates a 64×64 radial gradient `Pixmap` in 15 lines, generate a 512×512 black `Pixmap` with a soft transparent circle in the center (warm amber tint at the rim).
  - Draw it centered over the player at the end of `renderWorld()` (before `Hud.draw()`), and optionally keep a `boolean[][] visited` grid so explored corridors stay dimly visible while unexplored rooms stay pitch black!
  - *Tiny extra hook:* Picking up a `Potion` or `SpeedBoost` temporarily flares your lamp radius wider for 5 seconds.

### ⭐ Bonus 2: Enemy Line-of-Sight Check (~25 lines — Explicitly listed on Slide 25!)
- **Why graders will love it:** Slide 25 explicitly names **`line-of-sight checks`** as a Theme D Bonus, and it stops enemies from awkwardly chasing the player into solid walls from another room.
- **How to build it:**
  - Add a 20-line method `maze.hasLineOfSight(x1, y1, x2, y2)` that steps every `16px` along the segment from enemy center to player center and returns `false` if any point hits a wall tile.
  - Enemy only transitions `PATROL -> ATTACK` when `distance < CHASE_RANGE && maze.hasLineOfSight(...)`. Pure math, zero assets, super easy to add 3 JUnit tests for!

### ⭐ Bonus 3: Developer Console (`HashMap<String, Command>`) Alongside Achievements (~70 lines — Slide 23!)
- **Why graders will love it:** Completing **both** Theme B options turns the second one into grade-lifting credit — **and** gives you an instant debug tool for your screencast & live presentation!
- **How to build it:**
  - Press `F1` (or `` ` ``) in `GameScreen` to toggle a single-line command bar rendered on `Hud` using `Gdx.input` `InputAdapter.keyTyped()`.
  - Dispatch commands via `Map<String, Command> commands = new HashMap<>()`:
    - `heal` (full lives), `key` (collects key), `god` (toggles invincibility), `speed` (triggers speed boost), `fog` (toggles fog of war), `tp_exit` (teleports near exit).

### ⭐ Bonus 4: Second Enemy Archetype — "The Extinguished" Stalker (~45 lines — Explicitly listed on Slide 25!)
- **Why graders will love it:** Slide 25 explicitly names **`multiple enemy archetypes with distinct behaviour trees`** as a Theme D Bonus, and *"The Extinguished"* are already in `FleshBound_Story.txt`!
- **How to build it with zero new art files:**
  - Subclass `Enemy` (or pass an `Archetype` strategy) and draw it with a dark ash-blue tint (`batch.setColor(0.45f, 0.55f, 0.75f, 0.9f)`).
  - Distinct behaviour: stands completely motionless in the dark (`PATROL` = dormant ambush) until the player comes within a tight `110px` radius, then lunges at `1.6x` normal enemy speed (`ATTACK`), but immediately flees (`EVADE`) if the player sprints or has high flame/speed boost!

### ⭐ Bonus 5: "Flame Burst" Defensive Stun Pulse (Simple Combat, ~50 lines — Explicitly listed on Slide 33!)
- **Why graders will love it:** Slide 33 explicitly names **`combat`** as a Bonus feature, and an AoE light pulse avoids complex weapon hitboxes or directional sword sprites.
- **How to build it:**
  - Press `SPACE` (8-second cooldown shown as a small icon/timer on `Hud`) to emit an expanding golden ring around the player (`90px` radius) + SFX.
  - Any enemy inside the radius is stunned for `2.0s` and forced into `EVADE` / `RETREAT`!

### ⭐ Bonus 6: Grid A* Pathfinding for Enemies (~70 lines — Slide 25 Optional/Grade-Lifter)
- **Why graders will love it:** Slide 25 highlights **`A* pathfinding on the maze grid, with a documented heuristic`** (Manhattan distance `|col1 - col2| + |row1 - row2|`), and it makes a fantastic **2-minute Technical Deep Dive** topic for the live presentation (`deliverable` slide 16)!
- **How to build it:** Pure-Java `AStarPathfinder.findNextStep(boolean[][] passable, int startCol, int startRow, int goalCol, int goalRow)` used by `Enemy` during `ATTACK` and `RETREAT` so enemies route around corners instead of sliding into dead-end walls.

### ⭐ Bonus 7: Doing Both Theme C Options — Lightweight 3-Upgrade XP Screen (~85 lines — Explicitly listed as BONUS on Slide 24!)
- **Why graders will love it:** Slide 24 explicitly states: **`Doing both well is BONUS on top of the project component.`**
- **How to build it simply:**
  - Winning or finishing a run awards `XP = score / 10`, saved in `SaveData`.
  - Add an `UPGRADES` screen extending `UiScreen` (just 3 `addButton` rows + `RESET` + `BACK` — zero custom UI widgets!):
    1. *Vitality* (`+1` starting Max Life, max +2)
    2. *Swift Flame* (`+10%` base walk speed, max +2)
    3. *Lingering Oil* (`+2s` `SpeedBoost` duration, max +2)

---

## Suggested 5-Person Team Split (Must-Haves First, Bonus Second)

1. **Person 1 — `.properties` Maps & Controls Config:**
   - *Must-have:* `PropertiesMapLoader` + `MapValidator` (line-by-line duplicate check, outer-border entry/exit, BFS reachability, auto-spawn Key/Saw/Potion/SpeedBoost on `.properties` maps), dynamic `maps/` folder scan in `LevelSelectScreen`, `ControlsConfig` loader + JUnit tests.
   - *Small bonus if done early:* **Bonus 3 (Developer Console `HashMap<String, Command>`)**.
2. **Person 2 — Obstacles, Locked Exit & Power-Up Fixes:**
   - *Must-have:* `SpeedBoost` pickup SFX + placement on all maps, give `Saw` oscillating movement + hit SFX + placement on all maps, make locked `exitAreas` block movement in `Maze.isAreaFree()`, distinct entry/exit rendering.
   - *Small bonus if done early:* **Bonus 1 ("The Devouring Light" Fog of War radius)** or **Bonus 5 ("Flame Burst" stun pulse)**.
3. **Person 3 — Event System & Achievements:**
   - *Must-have:* Build `EventBus` (pub/sub), implement `AchievementManager` loaded from `achievements.properties` + JUnit tests for AI (`Enemy.nextState`) & events.
   - *Small bonus if done early:* **Bonus 2 (Enemy Line-of-Sight)** + **Bonus 4 ("The Extinguished" 2nd enemy archetype)** (or **Bonus 6 A* pathfinding**).
4. **Person 4 — Victory Flow, Camera Zoom & HUD:**
   - *Must-have:* Show `GameWinScreen` on **every** map + non-looping `GameWin.wav` SFX, camera zoom (`MIN_ZOOM`/`MAX_ZOOM`) + small-map `updateCamera()` crash fix, move nearest-exit arrow + score display onto `Hud`.
5. **Person 5 — Full Save/Load, Score, Leaderboard, Docs & Clean-Clone QA:**
   - *Must-have:* `ScoreTracker` + reset rules, `Leaderboard` persistence + `HighScoreScreen` (Theme C), expand `SaveData` for full Theme A state (map file, score, power-ups, enemy states), complete `README.md` (with story, dependencies, asset credits, team roles), final UML diagram, JavaDoc pass, rename `solitarieña.ogg`, Git cleanup, and clean-clone build verification.
   - *Small bonus if done early:* **Bonus 7 (3-button XP Upgrades screen using `UiScreen`)**.
