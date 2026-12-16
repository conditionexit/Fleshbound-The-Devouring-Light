# Fleshbound — Line-by-Line Code Simplification Report

> **Goal:** Make every line of this second-year university project (**31 Java files + 6 Gradle files = 3,639 lines**) read like clean, simple, human-written student Java that any teammate can confidently explain in an oral defense—while losing **zero** (or almost zero) functionality.
>
> **Status:** **Tier 1** (code simplifications, preserving all comments) and **Tier 2** (Option B `.properties` cleanup + direct sprite-sheet animations) are **✅ DONE** and verified with `./gradlew --no-daemon clean test build lwjgl3:jar`. **Tier 3** has not been applied yet.

---

## 1. Executive Summary

| Metric | Current Codebase | After Tier 1 (Zero Loss) | After Tier 1 + Tier 2 (Using `TmxMapLoader` & Direct Sprite Sheets) | After Tier 1 + 2 + Optional Tier 3 |
|---|---:|---:|---:|---:|
| **Java (`core/`)** | 3,023 lines (29 files) | ~2,680 lines | ~2,320 lines | ~2,200 lines |
| **Java (`lwjgl3/`)** | 289 lines (2 files) | ~252 lines | ~252 lines | ~25 lines (if `StartupHelper` removed) |
| **Gradle / Build config** | 327 lines (6 files) | ~180 lines | ~180 lines | ~160 lines |
| **Total** | **3,639 lines (37 files)** | **~3,112 lines (-14%)** | **~2,752 lines (-24%)** | **~2,385 lines (-34%)** |

### Why Some Parts Feel "Hard to Explain" Today
After inspecting every line in the project, the complexity does **not** come from gameplay features—most gameplay classes (`Movement`, `Trap`, `Hud`, `AudioManager`, `MenuScreen`, `PauseScreen`, `RunTimer`, `Saw`, `GameObject`) are already compact and readable. Almost all the unnecessary complexity comes from **five specific clusters**:

1. **Custom Tiled-XML / `.properties` / bitwise flip parser (`TmxToProperties.java` + `Maze.java`, ~350 lines)** that re-implements libGDX's 4-line `TmxMapLoader` from scratch (plus a hardcoded personal file path `/home/admin_test/Downloads/...`).
2. **~195 lines of pasted study-guide Q&A essays inside `Main.java` and `Lwjgl3Launcher.java`** (`"What is a frame?"`, `"Subtle line! Why do we copy pausedGame..."`) that belong in `study-guides/`, not inside `.java` files.
3. **Floating-point `HashMap<Vector2, Vector2>` BFS in `Enemy.java`** (stepping 8px in float coordinates up to 6,000 nodes) + dot-product patrol math instead of a textbook 2D integer grid BFS and simple counter.
4. **Copy-pasted boilerplate across items & screens:** 3 identical 20-line classes (`Key`, `Potion`, `SpeedBoost`), 3x duplicated load/draw/pickup/dispose blocks in `GameScreen`, `livesBefore` damage checks, `SettingsScreen` recreating its whole `SpriteBatch`/`BitmapFont` on every toggle click, and `Shadow.java` hex bit-packing.
5. **Unused `gdx-liftoff` build bloat (`lwjgl3/nativeimage.gradle`, `enableGraalNative`, `construo` JDK bundler)** totaling ~145 lines of Gradle scripts nobody uses.

---

## 2. How Findings Are Grouped

- **Tier 1 — Zero Functionality Loss (Safe, High-Impact Simplifications):** Exact same gameplay and behavior, dramatically cleaner and easier to defend orally.
- **Tier 2 — Architecture-Level Simplification (Team Decision Needed on `.tmx` vs `.properties`):** Huge simplification (~350+ lines saved) depending on whether `TmxMapLoader` is permitted for your campaign maps.
- **Tier 3 — Tiny Optional Functionality Tradeoffs ("Lose Very Little"):** Optional cuts that trade away a minor detail for much simpler code.
- **Section 6 — Complete 37-File Ledger:** Every single Java and Gradle file in the project accounted for (including files that are already clean and should be left alone).

---

## 3. Tier 1 — Zero Functionality Loss — ✅ DONE (Comments Preserved)

### 1.1 Strip Study-Guide Tutorial Essays from `Main.java` and `Lwjgl3Launcher.java` — ⏭️ Skipped (Comments Preserved)
- **Files:**
  - `core/src/main/java/entities/Main.java` (Lines 18–30, 70–77, 116–118, 129–144, 149–151, 222–227, 238–260, 269–272, 304–320)
  - `lwjgl3/src/main/java/io/github/conditionexit/novacancy/lwjgl3/Lwjgl3Launcher.java` (Lines 17–58)
  - `core/src/main/java/entities/menu/LevelRegistry.java` (Lines 10–15, 47)
- **What's wrong:** `Main.java` is 321 lines long, yet only **~125 lines are actual Java code**. The other ~195 lines are pasted Q&A essays (`"What is a frame?"`, `"What does queue() / pending / old actually do?"`, `"Why do we need dispose(), and why is SpriteBatch so important?"`), stale line-number references (`Lines 98–150`), and typos (`every scree`, `complated`, `immediatly`, `From this moment on,Aw`). `Lwjgl3Launcher.java` also has `////` `gdx-liftoff` template walls of text and a commented-out ANGLE block.
- **Why simplify:** In a university review, multi-paragraph Q&A blocks inside `.java` files look like pasted AI study notes rather than human code. Keep long explanations in `study-guides/` and leave crisp 1-line "why" comments in `.java` files.
- **Lines saved:** **~230 lines** across 3 files. **Functionality lost:** None.

---

### 1.2 Remove Duplicate Guard & Fix Looping Victory SFX in `Main.java` — ✅ Done
- **File:** `core/src/main/java/entities/Main.java` (Lines 192–205, 280–283), `core/src/main/java/entities/GameWinScreen.java`, `core/src/main/java/entities/menu/AudioManager.java` (Line 19)
- **Current code (`Main.java` lines 192–205):**
  ```java
  public void startLevel(int index) {
      if (!LevelRegistry.isValid(index)) return; // checked here...
      discardPausedGame();                        // called here...
      save.clearProgress();
      openLevel(index);
  }

  private void openLevel(int index) {
      if (!LevelRegistry.isValid(index)) return; // ...and checked again!
      discardPausedGame();                        // ...and called again!
      currentLevel = index;
      save.recordStarted(index);
      queue(new GameScreen(this, LevelRegistry.get(index).file, index));
  }
  ```
- **Simpler version:**
  ```java
  public void startLevel(int index) {
      if (!LevelRegistry.isValid(index)) return;
      save.clearProgress();
      openLevel(index);
  }
  ```
- **Also on `Main.java` line 282:** `else if (pending instanceof GameWinScreen) audio.playMusic(AudioManager.WIN_MUSIC);` loops `"Sounds/GameWin.ogg"` forever as background music! Playing `Sounds/GameWin.ogg` once as a `Sound` inside `GameWinScreen.show()` (identical to `GameOverScreen.show()` for `DeathSound.ogg`) removes `WIN_MUSIC` from `AudioManager` and fixes a real audio bug.
- **Functionality lost:** None (fixes looping win sound bug).

---

### 1.3 Replace Float `HashMap<Vector2, Vector2>` BFS with Clean 2D Tile-Grid BFS in `Enemy.java` — ✅ Done
- **File:** `core/src/main/java/entities/Enemy.java` (Lines 190–222)
- **Current code:**
  ```java
  private Vector2 bfs(float tx, float ty) {
      Map<Vector2, Vector2> firstStep = new HashMap<>();
      Queue<Vector2> queue = new ArrayDeque<>();
      Vector2 start = new Vector2(x, y), best = start;
      firstStep.put(start, start);
      queue.add(start);
      while (!queue.isEmpty() && firstStep.size() < 6000) {
          Vector2 cell = queue.poll();
          if (cell.dst(tx, ty) < best.dst(tx, ty)) best = cell;
          if (cell.dst(tx, ty) < 8) break;
          for (int[] d : DIRS) {
              Vector2 next = new Vector2(cell.x + d[0] * 8, cell.y + d[1] * 8);
              if (firstStep.containsKey(next) || !free(next.x, next.y)) continue;
              firstStep.put(next, cell == start ? next : firstStep.get(cell));
              queue.add(next);
          }
      }
      return firstStep.get(best);
  }
  ```
- **Why this is hard to explain & fragile:**
  1. Using `Vector2` (two `float`s) as a `HashMap` key depends on exact IEEE-754 bit equality after repeated `+ 8f` / `- 8f` float arithmetic.
  2. When a path is blocked, it can allocate up to **6,000 `Vector2` objects + `HashMap` entries in a single frame**.
  3. `clearLine` (lines 197–201) always tests 51 samples (`t += 0.02f`) whether the player is 10px away or 200px away.
- **Simpler human version (textbook 2nd-year CS grid BFS on 32x32 tiles):**
  - Convert `(x, y)` and `(tx, ty)` to tile `(col, row)` integers (`int col = (int) (px / 32)`).
  - Run BFS with a simple `boolean[][] visited = new boolean[rows][cols]` and `int[]` queue (at most `60 * 40 = 2,400` tiles, zero float hashing, easy to draw on a whiteboard!).
  - Return the center pixel of the first tile step toward `(goalCol, goalRow)`.
  - In `clearLine(tx, ty)`: step every `16f` pixels along the line (`int steps = (int) (dist / 16f)`).
- **Functionality lost:** None (actually faster and eliminates float-hashing edge cases).

---

### 1.4 Simplify `Enemy.java` Movement, Patrol & Animation Duplication — ✅ Done
- **File:** `core/src/main/java/entities/Enemy.java` (Lines 134, 138, 233–277)
- **What's overly clever/duplicated:**
  1. **Lines 233–255 (`moveToward` and `moveAway`):** Both manually compute unit vectors `(targetX - x) / distance * travel` even though `Movement.scaleDirection(dx, dy, travel)` **already exists** in `Movement.java`!
     ```java
     private void moveBy(float dirX, float dirY, float travel) {
         Vector2 step = Movement.scaleDirection(dirX, dirY, travel);
         Vector2 next = Movement.moveWithSlide(x, y, step.x, step.y, (px, py) -> free(px, py));
         x = next.x;
         y = next.y;
     }
     ```
     Now `moveToward` is `moveBy(targetX - x, targetY - y, Math.min(SPEED * dt, distance));` and `moveAway` is `moveBy(x - targetX, y - targetY, SPEED * dt);` (handling `distance == 0` with `dirX = 1, dirY = 0`).
  2. **Lines 134 & 138:** Replace chained assignment `atHome = goingBack = false;` with two clear lines.
  3. **Lines 263–277 (`patrol`):** Line 271 uses a vector dot product `float out = (x - homeX) * DIRS[patrolDir][0] + (y - homeY) * DIRS[patrolDir][1];`. Replacing that with `float distFromHome = distanceTo(homeX, homeY);` (or checking `if (!goingBack && (hitWall || distFromHome >= PATROL_RANGE))`) is immediately understandable without linear algebra!
- **Lines saved:** ~20 lines. **Functionality lost:** None.

---

### 1.5 Simplify `Player.java`: Drop `stepPlaying`, Return `boolean` from `takeDamage()`, Add Feet Hitbox Helper — ✅ Done
- **File:** `core/src/main/java/entities/Player.java` (Lines 29–31, 48–49, 124–132, 172–188) & `core/src/main/java/entities/GameScreen.java` (Lines 48, 246–288, 353–360)
- **Three tiny wins that clean up BOTH `Player` and `GameScreen`:**
  1. **Remove redundant `boolean stepPlaying`:** `stepId == -1` already means "not playing"!
     ```java
     private void updateStepSound() {
         if (moving && stepId == -1) {
             stepId = stepSound.loop(0.14f * sfxVolume);
         } else if (!moving && stepId != -1) {
             stepSound.stop(stepId);
             stepId = -1;
         }
     }
     ```
  2. **Make `takeDamage()` return `boolean` (`true` if actually damaged, `false` if on cooldown):**
     - Before (repeated in `GameScreen.updateEnemies` and `updateTraps`, and forgotten in `Saw`!):
       ```java
       int livesBefore = player.getLives();
       player.takeDamage();
       if (player.getLives() < livesBefore) {
           trapDamageSound.play(game.audio().sfxVolume() * 0.8f);
       }
       ```
     - After (1 line everywhere!):
       ```java
       if (player.takeDamage()) {
           trapDamageSound.play(game.audio().sfxVolume() * 0.8f);
       }
       ```
  3. **Add `feetX()`, `feetY()`, or `hitsFeet(GameObject obj)` / `hitsFeet(Rectangle r)` on `Player`:**
     - Removes 3 repeated `player.x + Player.HITBOX_OFFSET_X, player.y + Player.HITBOX_OFFSET_Y, Player.HITBOX_WIDTH, Player.HITBOX_HEIGHT` blocks and removes the single-use `private final Rectangle playerBounds` field from `GameScreen.java`!
  4. **Fix minor style issues:** Add spaces around `=` on lines 29–31 (`BOOST_MULTIPLIER = 1.8f`) and make `BOOST_DURATION` `private` (unused outside `Player`).
- **Lines saved:** ~25 lines. **Functionality lost:** None.

---

### 1.6 Deduplicate `Key`, `Potion`, `SpeedBoost` and Repeated Item Code in `GameScreen.java` — ✅ Done
- **Files:**
  - `core/src/main/java/entities/Key.java` (22 lines)
  - `core/src/main/java/entities/Potion.java` (22 lines)
  - `core/src/main/java/entities/SpeedBoost.java` (19 lines)
  - `core/src/main/java/entities/GameScreen.java` (Lines 39–44, 107–122, 176, 197–238, 323–339, 376–382)
- **What's duplicated:**
  1. `Key`, `Potion`, and `SpeedBoost` are **100% identical** (`extends GameObject`, `super(x, y, 24f, 24f)`, one `boolean` flag, getter, setter).
  2. Even worse, they pass `(x, y)` as the **center** to `GameObject` (`GameScreen` draws them at `x - 12, y - 12, 24, 24`), whereas `GameObject.overlaps(...)` assumes `(x, y)` is the **bottom-left corner**—so `GameScreen` never even calls `overlaps()` on them!
  3. `GameScreen` repeats the exact same texture-loading (`Nearest` filter), row-check draw, pickup check, and `dispose()` code 3 times.
  4. `drawGateArrow()` (lines 217–238) opens a brand-new `batch.setProjectionMatrix(camera.combined); batch.begin(); ... batch.end();` immediately after `renderWorld()` just closed the exact same `camera.combined` batch!
- **Simplification options:**
  - **Option 1 (Smallest class count):** Replace `Key`, `Potion`, and `SpeedBoost` with one 25-line `Item extends GameObject` class (or keep `Key`/`Potion`/`SpeedBoost` as 4-line subclasses of a shared `Collectible extends GameObject` if your professor's UML rubric likes separate item subclasses!).
  - **In `GameScreen`:**
    - Add a 4-line `loadPixelTexture(String path)` helper (replaces 8 lines of `new Texture(...)` + `setFilter(Nearest, Nearest)`).
    - Add a 4-line `drawItem(GameObject item, boolean taken, Texture tex, int row)` helper.
    - Call `drawGateArrow()` inside `renderWorld()` before `batch.end()` (eliminates duplicate `batch.begin()`/`batch.end()`).
- **Lines saved:** ~40–65 lines (and 2 fewer duplicate files if merged). **Functionality lost:** None.

---

### 1.7 Replace Hex Bit-Packing in `Shadow.java` with Readable Color Calls — ✅ Done
- **File:** `core/src/main/java/entities/Shadow.java` (Line 32)
- **Current code:**
  ```java
  // The color is a number 0xRRGGBBAA: red, green, blue = 0 (black), only alpha is set.
  pm.drawPixel(px, py, (int) (alpha * 255));
  ```
- **Why simplify:** Passing `(int)(alpha * 255)` as a packed 32-bit RGBA integer only happens to draw black because `R=0, G=0, B=0`. That's an easy oral-exam trap!
- **Simpler version:**
  ```java
  pm.setColor(0f, 0f, 0f, alpha);
  pm.drawPixel(px, py);
  ```
- **Functionality lost:** None. *(See Tier 3.3 if you want to delete `Shadow.java` entirely by using a `shadow.png` image instead.)*

---

### 1.8 Small, Clean Polish in `Hud.java`, `GameWinScreen.java`, `UiScreen.java`, `LeaderboardScreen.java`, `SettingsScreen.java`, `SaveData.java`, `DisplaySettings.java` — ✅ Done
Every one of these is a tiny, zero-loss cleanup that removes awkward patterns:

1. **`GameWinScreen.java` (Line 19):** Replace nested ternary inside `super(...)`:
   ```java
   // Before:
   super(game, rank == 1 ? "YOU WIN! NEW BEST!" : rank > 1 ? "YOU WIN! RANK #" + rank : "YOU WIN!");
   // After:
   super(game, buildTitle(rank)); // plain 4-line if / else if / else helper
   ```
2. **`Hud.java` (Lines 21, 45–57):** Extract a 4-line `drawRight(SpriteBatch batch, String text, float y)` helper (or use libGDX's `font.draw(batch, text, 0, y, cam.viewportWidth - PAD, Align.right, false)` and delete the `GlyphLayout` field!).
3. **`UiScreen.java` (Lines 51–62, 102) & `LeaderboardScreen.java` (Lines 19–26):**
   - Add `protected void addLabel(String text)` in `UiScreen` (`addButton(text, false, null)` or `item.enabled = false`) so `LeaderboardScreen` stops writing dummy `false, () -> { }` lambdas just to print text rows.
   - Replace `Math.max(0, Math.min(1, ...))` on line 102 with `MathUtils.clamp((mouse.x - 320f) / 200f, 0f, 1f)`.
4. **`SettingsScreen.java` (Lines 13–42):**
   - Currently, clicking `MUTE`, `RESOLUTION`, or `FULLSCREEN` calls `game.showSettings()`, which **allocates a brand-new `SettingsScreen` (new `SpriteBatch`, `BitmapFont`, `FitViewport`) and disposes the old one** just to refresh button labels.
   - Adding a `protected void clearItems()` in `UiScreen` and a `rebuild()` method in `SettingsScreen` refreshes the labels in-place with zero GPU reallocation!
5. **`SaveData.java` (Lines 90, 129):**
   - Replace `Math.max(0, Math.min(index, LevelRegistry.count() - 1))` with `MathUtils.clamp(index, 0, LevelRegistry.count() - 1)`.
   - Replace `list.indexOf(entry, true) + 1` (libGDX-specific identity flag) with a clear 1-line comment or simple loop.
   - Note consistent naming: `DisplaySettings` uses `"display"`, `AudioManager` uses `"no-vacancy-settings"`, `SaveData` uses `"no-vacancy-save"`, `build.gradle` uses `appName = 'No-Vacancy'`, while the window title is `"Fleshbound"`.
6. **`Lwjgl3Launcher.java` (Line 38) vs `DisplaySettings.java` (Line 37):**
   - `Lwjgl3Launcher` starts windowed at `1200 x 1080` (not even in `DisplaySettings.MODES`), while `SettingsScreen` defaults to showing `1920 x 1080` (`DEFAULT_MODE = 3`). Set both to the same default (e.g., `1280 x 720`, `DEFAULT_MODE = 1`) so first launch matches the Settings menu!

---

### 1.9 Delete Unused Gradle Build Bloat (`nativeimage.gradle`, GraalVM hooks, `construo`) — ✅ Done
- **Files:**
  - `lwjgl3/nativeimage.gradle` (54 lines — **delete entire file**)
  - `core/build.gradle` (Lines 9–11: `if (enableGraalNative == 'true')`)
  - `lwjgl3/build.gradle` (Lines 2–20, 37–40, 109–151, 187–189: GraalVM + `construo` JDK packager)
  - `gradle.properties` (Lines 16, 18: `enableGraalNative`, `graalHelperVersion`)
- **Why simplify:**
  - `enableGraalNative` is `false` and unused (`nativeimage.gradle` generates GraalVM reflection JSON nobody uses).
  - `io.github.fourlastor:construo` downloads 4 full Temurin JDK archives from GitHub to bundle native OS installers—unused for `./gradlew lwjgl3:run`, `./gradlew test`, or `./gradlew lwjgl3:dist`/`jar`. Even better, `MISSING_FEATURES.md` (line 184) flags `construo` as a potential rubric issue because the course specifies *"Only approved libGDX extensions"*.
- **Lines saved:** **~145 lines** of Gradle boilerplate. **Functionality lost:** None for running, testing, or building the runnable JAR (`./gradlew lwjgl3:run`, `./gradlew test`, `./gradlew lwjgl3:jar`).

---

## 4. Tier 2 — Architecture Simplification — ✅ DONE (Option B + Direct Sprite Sheets)

> **Key Question for Your Team:** Why was commit `cf44caa` (`TmxToProperties.java` + custom `.properties`/`.tsx` parser in `Maze.java`) written?
> - Notice `Maze.java` **still parses `.tsx` XML files** with `XmlReader` and builds a `TiledMap`, AND its `.properties` format (`layer.walls.data=...`, `tileset.0.source=...`) is **NOT** the grader's `x,y = 0..5` `.properties` format described in `MISSING_FEATURES.md`!
> - If `.tmx` files ARE allowed for your 3 campaign levels (and you only need a separate small 40-line `x,y = 0..5` grid loader for lecturer maps), **Option A below is the single biggest simplification in the entire repository.**

### 2.1 Map Loading: `TmxToProperties.java` + `Maze.java` — ✅ Done (Option B: `.properties` kept)

| Approach | What Changes | Lines Removed | Functionality Impact |
|---|---|---:|---|
| **Option A (Recommended if `TmxMapLoader` is allowed)** | Delete `TmxToProperties.java`; replace `Maze.java` lines 66–284 with libGDX's built-in 4-line `TmxMapLoader` + simple `MapObject` loop (just like before commit `cf44caa`). | **~315 lines** | **Zero gameplay loss** (`.tmx` files are already in `assets/`). |
| **Option B (If `.tmx` cannot be loaded at runtime)** | Fix hardcoded path `"/home/admin_test/Downloads/2dgame/No-Vacancy/assets/"` -> `"assets/"`; replace anonymous `Properties.entrySet()` override (lines 111–119) with a plain `PrintWriter` loop; replace `Maze.java` line 67 regex `replaceAll("\\.tmx$", ...)` with `replace(".tmx", ...)`; replace 11-line `ArrayDeque` `imageFile()` (lines 121–131) with 1-line `tsx.sibling(relative)`. | **~35 lines** | **Zero gameplay loss** (fixes crash on teammates' machines). |

### 2.2 Character Sprite Animations: Stop Routing `Player` & `Enemy` Through `Maze.animation()` & `.tsx` Files — ✅ Done
- **Files:** `Maze.java` (Lines 381–394), `Player.java` (Lines 41–42, 56–60), `Enemy.java` (Lines 46–47, 65–69)
- **What's unnecessarily complicated right now:**
  - `Player` calls `maze.animation("rekindled", 3 / 7 / 11 / 15)` and `Enemy` calls `maze.animation("chirurgeons", 3 / 7 / 11 / 15)`.
  - `Maze` looks up a Tiled tileset by name, reads `firstgid`, casts to `AnimatedTiledMapTile`, extracts `StaticTiledMapTile[]` frames, and converts ms to seconds—all just to cut a 4×4 sprite sheet (`rekindled_walk.png` and `chirurgeons_walk.png`)!
  - Plus BOTH `Player` and `Enemy` need `@SuppressWarnings("unchecked") private final Animation<TextureRegion>[] walk = new Animation[4];`.
- **Simpler version (same exact technique `TrapRenderer.java` line 16 already uses!):**
  - Load `rekindled_walk.png` (`111 x 222` cells, 4 rows × 4 cols) and `chirurgeons_walk.png` (`104 x 217` cells with 5px margin, 4 rows × 4 cols) with a tiny 12-line helper using `TextureRegion.split(...)` (or `new TextureRegion(tex, margin + col * tw, margin + row * th, tw, th)`).
  - Return a `List<Animation<TextureRegion>>` (no `@SuppressWarnings("unchecked")` needed!) or 4 simple `Animation<TextureRegion>` fields (`down, left, right, up`).
  - **Bonus benefit:** Your characters no longer depend on `.tmx`/`.tsx` tilesets at all—so when you add lecturer `.properties` maps (`0..5`), `Player` and `Enemy` work out of the box!
- **Lines saved:** ~25 lines + removes Tiled coupling (`rekindled.tsx` / `chirurgeons.tsx` no longer needed in maps). **Functionality lost:** None.

---

## 5. Tier 3 — Optional Minimal-Tradeoff Simplifications

These are **strictly optional**. Each removes extra complexity at the cost of a very small, clearly noted tradeoff:

### 3.1 `Enemy.java` (Lines 190–222): Drop Pathfinding BFS Completely (~40 lines saved)
- **What changes:** Remove `goal`, `navigate`, `clearLine`, and `bfs`. During `ATTACK` and `RETREAT`, call `moveToward(...)` directly (which already uses `Movement.moveWithSlide` to slide around corners).
- **Tradeoff:** Enemies still patrol, chase, evade when boosted, retreat home, and slide around simple corners—they only get stuck if a full wall or U-shaped corridor sits directly between them and the player.
- **Note:** If you want smart corner-routing **and** readable code, prefer **Tier 1.3** (2D integer tile-grid BFS) instead of dropping BFS.

### 3.2 `Enemy.java` (Lines 163–188): Remove 20% Direction Hysteresis Deadzone (~12 lines saved)
- **What changes:** Replace the `horizontal` + `* 1.2f` deadzone logic in `updateAnimation` with the same direct axis check `Player` uses:
  ```java
  if (Math.abs(dx) >= Math.abs(dy)) dir = (dx < 0) ? 1 : 2;
  else dir = (dy < 0) ? 0 : 3;
  ```
- **Tradeoff:** If an enemy walks at an exact 45° diagonal angle, its facing direction could flip more readily between sideways and up/down. Almost invisible in practice.

### 3.3 `Shadow.java` (55 lines): Replace Procedural `Pixmap` Generator with a `shadow.png` Image (-55 lines)
- **What changes:** Save a tiny 64×64 soft dark oval as `assets/shadow.png`, draw it with a regular `Texture` in `Player`, and delete `Shadow.java` + `Shadow.dispose()` in `Main.java`.
- **Tradeoff:** Adds one 1 KB PNG file to `assets/`, removes all `Pixmap` pixel-loop code and static texture lifecycle management.

### 3.4 `TrapRenderer.java` (30 lines): Fold 8 Active Lines into `GameScreen.java` (-1 file)
- **What changes:** Load `trap_spikes.png` and split frames right next to `sawTexture` in `GameScreen`, deleting `TrapRenderer.java`. (Keep `Trap.java` pure Java with no `Texture` so unit tests still run headless!)
- **Tradeoff:** One fewer file in the project; `GameScreen` grows by ~8 lines.

### 3.5 `StartupHelper.java` (227 lines): Keep as Credited Template vs. Remove
- **What it is:** Standard third-party Apache-2.0 `gdx-liftoff` helper by `damios` (uses LWJGL JNI calls into macOS Objective-C `NSThread`, Linux `/proc/driver` NVIDIA checks, and child JVM respawning).
- **Option A (Recommended):** Keep `StartupHelper.java` untouched and explicitly note in `README.md` that it is auto-generated libGDX launcher boilerplate (so no professor asks you to explain Objective-C JNI calls).
- **Option B (Delete -227 lines):** `lwjgl3/build.gradle` already sets `-XstartOnFirstThread` on macOS (line 62) and `__GL_THREADED_OPTIMIZATIONS=0` on Linux (line 184) for `./gradlew lwjgl3:run`. Deleting `StartupHelper.java` and line 10 of `Lwjgl3Launcher.java` removes 227 intimidating lines—**tradeoff:** running a standalone fat JAR directly on macOS via `java -jar` would require manually adding `-XstartOnFirstThread`.

### 3.6 `lwjgl3/build.gradle` (Lines 90–107): Drop `jarMac` / `jarLinux` / `jarWin` Platform Tasks (-18 lines)
- **What changes:** Keep the standard cross-platform `jar` and `dist` tasks; remove the extra per-OS native-filtering tasks.
- **Tradeoff:** Your runnable JAR (`./gradlew lwjgl3:jar`) works on all OSes (just ~3 MB larger because it includes Windows, Linux, and macOS natives together).

---

## 6. Complete 37-File Ledger (Every File in the Project Accounted For)

### `core/src/main/java/entities/` (19 files)

| File | Lines | Verdict | Summary of Findings |
|---|---:|---|---|
| `Maze.java` | 401 | **Major simplify (Tier 2)** | ~218 lines re-implement `TmxMapLoader` + `.tsx` XML + bitwise flip matrix; `animation()` couples characters to Tiled `firstgid`; `imageFile()` uses 11-line `ArrayDeque`; regex `replaceAll` on line 67. |
| `GameScreen.java` | 388 | **Moderate simplify (Tier 1)** | 3x duplicated item load/draw/pickup/dispose; separate `batch.begin/end` in `drawGateArrow()`; repeated `livesBefore` & `HITBOX_OFFSET` math; single-use `playerBounds` field. |
| `Main.java` | 321 | **Major simplify (Tier 1)** | ~195 lines of pasted study-guide Q&A essays; duplicated `isValid` + `discardPausedGame` in `startLevel`/`openLevel`; loops `WIN_MUSIC` SFX infinitely on line 282. |
| `Enemy.java` | 298 | **Major simplify (Tier 1/3)** | Float `HashMap<Vector2, Vector2>` BFS (up to 6,000 nodes); 51-step fixed `clearLine`; duplicates `Movement.scaleDirection` in `moveToward`/`moveAway`; dot-product patrol math; optional hysteresis simplification. |
| `Player.java` | 214 | **Moderate simplify (Tier 1/2)** | Redundant `stepPlaying` boolean alongside `stepId == -1`; `takeDamage()` should return `boolean`; add feet-hitbox helper for `GameScreen`; `@SuppressWarnings("unchecked")` generic array; spacing typos on lines 29–31 & 82. |
| `TmxToProperties.java` | 134 | **Delete or simplify (Tier 2)** | Hardcoded `/home/admin_test/Downloads/...` path; bitwise GID masks; anonymous `Properties.entrySet()` subclass override; developer CLI mixed into runtime `entities` package. |
| `Trap.java` | 100 | **Keep (Clean)** | Pure-Java 4-state trap machine, JUnit-friendly, clear and readable. Minor optional: add 1-line comment or clamp on `frameIndex()` (lines 46–47). |
| `Movement.java` | 74 | **Keep (Clean)** | One of the cleanest files in the repo; pure Java and JUnit-friendly. Reuse `scaleDirection()` in `Enemy.java`. |
| `Hud.java` | 68 | **Minor simplify (Tier 1)** | Very clean; replace repeated `GlyphLayout` right-alignment (lines 46–56) with a 3-line helper or `Align.right`. |
| `Shadow.java` | 55 | **Minor simplify (Tier 1) or Delete (Tier 3)** | Replace implicit hex bit-packing `(int)(alpha * 255)` (line 32) with `pm.setColor(0f, 0f, 0f, alpha); pm.drawPixel(px, py);` — or replace whole class with `shadow.png`. |
| `GameOverScreen.java` | 45 | **Keep (Clean)** | Short, readable, proper sound disposal. Good model for how `GameWinScreen` should play `GameWin.ogg`. |
| `GameObject.java` | 30 | **Keep (Clean)** | Minimal abstract base class (`x, y, width, height, overlaps`). Fix `Key`/`Potion`/`SpeedBoost` coordinate consistency so `overlaps()` actually works on them too. |
| `TrapRenderer.java` | 30 | **Keep or fold (Tier 3)** | Already minimal (30 lines); good separation keeping `Trap` headless-testable. Optionally fold its 8 lines into `GameScreen` to have 1 fewer class. |
| `GameWinScreen.java` | 30 | **Minor simplify (Tier 1)** | Replace nested ternary in `super(...)` (line 19) with a 4-line `buildTitle(int rank)` helper; play `GameWin.ogg` once in `show()` instead of looping it in `Main`. |
| `RunTimer.java` | 25 | **Keep (Clean)** | Tiny, clean pure-Java timer + `MM:SS.cc` formatter. |
| `Key.java` | 22 | **Deduplicate (Tier 1)** | Identical to `Potion.java` and `SpeedBoost.java`; unify into `Item`/`Collectible` (or keep as tiny subclass of `Collectible` if needed for UML). |
| `Potion.java` | 22 | **Deduplicate (Tier 1)** | Identical to `Key.java` and `SpeedBoost.java`. |
| `SpeedBoost.java` | 19 | **Deduplicate (Tier 1)** | Identical to `Key.java` and `Potion.java` (minor spacing cleanup on lines 16–18). |
| `Saw.java` | 10 | **Keep (Clean)** | Already 10 lines. |

### `core/src/main/java/entities/menu/` & `display/` (10 files)

| File | Lines | Verdict | Summary of Findings |
|---|---:|---|---|
| `UiScreen.java` | 160 | **Minor simplify (Tier 1)** | Clean base screen. Add `addLabel(String)` (removes dummy lambdas in `LeaderboardScreen`), add `clearItems()` (stops `SettingsScreen` from recreating `SpriteBatch` on toggle), use `MathUtils.clamp` on line 102. |
| `SaveData.java` | 143 | **Minor simplify (Tier 1)** | Readable overall. Use `MathUtils.clamp` on line 90; clarify/simplify `list.indexOf(entry, true)` on line 129; align preference key/app naming (`no-vacancy-*` vs `display` vs `Fleshbound`). |
| `AudioManager.java` | 118 | **Keep (Clean)** | Clean and well-structured. Remove `WIN_MUSIC` once `GameWin.ogg` is played as a one-shot `Sound`. |
| `DisplaySettings.java` | 94 | **Keep (Clean)** | Clean and readable. Align `Lwjgl3Launcher`'s initial `1200x1080` size with `MODES[DEFAULT_MODE]`. |
| `SettingsScreen.java` | 63 | **Minor simplify (Tier 1)** | Refresh labels in-place (`rebuild()`) instead of calling `game.showSettings()` to allocate/dispose a whole new screen on every click. |
| `LevelRegistry.java` | 48 | **Minor cleanup (Tier 1)** | Clean; remove 6-line study-guide comment block (lines 10–15), stray `//` on line 47, and keep `.tmx`/`.properties` doc accurate. |
| `PauseScreen.java` | 42 | **Keep (Clean)** | Short, clear, well-documented. |
| `LeaderboardScreen.java` | 29 | **Minor simplify (Tier 1)** | Replace `addButton(..., false, () -> { })` with `addLabel(...)` once added to `UiScreen`. |
| `LevelSelectScreen.java` | 21 | **Keep (Clean)** | Minimal and crystal clear. |
| `MenuScreen.java` | 19 | **Keep (Clean)** | Minimal and crystal clear. |

### `lwjgl3/` & Gradle Build Files (8 files)

| File | Lines | Verdict | Summary of Findings |
|---|---:|---|---|
| `StartupHelper.java` | 227 | **Keep w/ credit OR Delete (Tier 3)** | Third-party `damios` JNI boilerplate. Either credit it in `README.md` as untouched libGDX template code, or delete it if you only launch via `./gradlew lwjgl3:run`. |
| `lwjgl3/build.gradle` | 189 | **Major simplify (Tier 1/3)** | Remove unused `construo` plugin & 42-line JDK-download block (~60 lines) and unused `enableGraalNative` hooks (~10 lines); optionally remove `jarMac`/`jarLinux`/`jarWin` (-18 lines). |
| `Lwjgl3Launcher.java` | 62 | **Moderate simplify (Tier 1)** | Strip `////` template comments, study-note comment with typos, and commented-out ANGLE block (62 -> ~25 lines); align initial window size with `DisplaySettings`. |
| `lwjgl3/nativeimage.gradle` | 54 | **Delete (Tier 1)** | 100% unused GraalVM native image script (`enableGraalNative=false`). |
| `build.gradle` | 36 | **Keep (Clean)** | Standard root Gradle file (note `ext.appName = 'No-Vacancy'` vs window title `"Fleshbound"`). |
| `core/build.gradle` | 20 | **Minor simplify (Tier 1)** | Remove unused `if (enableGraalNative == 'true')` block (lines 9–11). |
| `gradle.properties` | 20 | **Minor simplify (Tier 1)** | Remove unused `enableGraalNative` and `graalHelperVersion` properties (lines 16, 18). |
| `settings.gradle` | 8 | **Keep (Clean)** | Minimal and standard. |

---

## 7. Progress Checklist

- [x] **Tier 1 (1.2–1.9 — Zero functionality loss, all comments kept intact):** Applied across `Main`, `AudioManager`, `GameWinScreen`, `GameScreen`, `Enemy`, `Player`, `Item` (replacing `Key`/`Potion`/`SpeedBoost`), `Shadow`, `Hud`, `UiScreen`, `SettingsScreen`, `LeaderboardScreen`, `SaveData`, `DisplaySettings`, `Lwjgl3Launcher`, and Gradle build files (`lwjgl3/nativeimage.gradle` deleted, `construo`/GraalVM hooks removed). *(1.1 comment stripping intentionally skipped to preserve all comments.)*
- [x] **Tier 2.1 — Option B (`.properties` kept):** Fixed hardcoded path in `TmxToProperties` -> `"assets/"`, replaced anonymous `Properties.entrySet()` override with plain `BufferedWriter`, updated `LevelRegistry` to `.properties`, and simplified `Maze` (`file.sibling(...)`, removed unused `tileoffset`/per-tile-image/animation/gid-object branches).
- [x] **Tier 2.2 — Direct sprite-sheet animations:** `Player` and `Enemy` now slice `rekindled_walk.png` and `chirurgeons_walk.png` directly via `Player.loadWalkAnimations(...)` (`List<Animation<TextureRegion>>`, no `@SuppressWarnings("unchecked")`, no `Maze.animation()` `.tsx` coupling).
- [ ] **Any Tier 3 optional items** (`3.1`–`3.6`) — intentionally left untouched for now.
