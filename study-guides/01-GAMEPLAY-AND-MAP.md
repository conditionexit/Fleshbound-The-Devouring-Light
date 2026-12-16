# Study Guide: Gameplay Loop, Map, Main & Display

Covers: `GameScreen.java`, `Maze.java`, `Main.java`, `DisplaySettings.java`, `Lwjgl3Launcher.java`.

---

## 1. `Main.java`
**30-second pitch:** Extends libGDX's `Game`. It creates the shared `AudioManager` and `SaveData` once, remembers `currentLevel`, and switches between menus and `GameScreen` safely at the start of the next frame.

### Tricky lines to know
- **`private Screen pending;` + `queue(Screen next)`**:
  - When you click a button in `MenuScreen.render()`, calling `setScreen()` and `old.dispose()` immediately would destroy the `SpriteBatch`/`BitmapFont` of the screen that is still finishing its frame.
  - Instead, `queue()` stores the next screen in `pending`. At the top of `Main.render()` on the next frame, we call `setScreen(pending)` and dispose `old`.
  - If `queue()` is called twice in the same frame, `if (pending != null) pending.dispose();` prevents leaking the discarded screen.
- **`currentLevel = -1` in `showMenu()` / `showLevelSelect()`**:
  - `-1` means "not currently in a level". `startLevel(index)` validates the index with `LevelRegistry.isValid(index)`, saves it for "CONTINUE", and queues `new GameScreen(this, file)`.
- **`nextLevel()`**:
  - Checks if `currentLevel + 1` exists in `LevelRegistry`. If yes, loads it; if we just beat the last level, goes to `LevelSelectScreen`.

---

## 2. `GameScreen.java`
**30-second pitch:** Runs one playable level. `show()` loads the map and spawns everything; `render()` updates the game and draws it every frame; `dispose()` cleans up GPU memory.

### Tricky lines to know
- **`FitViewport(640, 500, camera)`**:
  - The game always thinks in a virtual 640 x 500 view. `FitViewport` scales it to any window size while keeping the aspect ratio (adding black bars if needed instead of stretching).
- **`show()` early return (`if (!maze.isLoaded()) return;`)**:
  - If a `.tmx` file is missing or broken, `show()` stops early instead of crashing. That's why `render()` checks `if (!maze.isLoaded()) return;` and `dispose()` checks `if (field != null)` before disposing.
- **`renderWorld()` loop (`for (int row = maze.rows() - 1; row >= 0; row--)`)**:
  - libGDX Y=0 is at the bottom, so `rows - 1` is the top of the map.
  - Drawing top-to-bottom means lower rows draw *over* higher rows.
  - Within each row: draw key/potion -> enemies in that row -> player (if `row == feetRow`) -> walls/decor of that row.
- **`drawGateArrow()`**:
  - Computes vector from player center to exit center.
  - `Math.atan2(dy, dx)` returns the angle in radians where `0°` = right and `90°` = up.
  - `Math.toDegrees(...) - 90f` converts to degrees and subtracts 90 because `arrow.png` is drawn pointing straight UP by default.
  - `batch.draw(arrowRegion, x, y, originX, originY, width, height, scaleX, scaleY, rotation)` rotates the arrow around `(size/2, 0)` (bottom middle).
- **`updateCamera()` with `MathUtils.clamp(...)`**:
  - Centers camera on the player, but clamps X between `halfW` and `pixelWidth - halfW` (same for Y) so the camera never shows empty black space outside the map edges.
- **`isNearPlayer(x, y)`**:
  - Uses `dx * dx + dy * dy < 24f * 24f` (squared distance) to check if the item is within 24 pixels without calling `Math.sqrt`.
- **`checkExit()`**:
  - Only triggers if the player has collected the key AND `maze.exitArea.overlaps(playerBounds)` (where `playerBounds` is the player's feet hitbox). Calls `completeLevel` and `nextLevel`.
- **`pause()` / `resume()` / `hide()`**:
  - Stops looping footstep sound when the window is minimized or when leaving the screen so footsteps don't keep playing in the menu.

---

## 3. `Maze.java`
**30-second pitch:** Loads a `.tmx` file made in Tiled, reads object spawn points (player, enemies, key, potion, traps, exit), provides tile-based wall collision (`isAreaFree`), draws the ground and wall/decor rows, and extracts walking animations from `.tsx` tilesets.

### Tricky lines to know
- **`TextureFilter.Nearest`**:
  - Pixel art looks blurry with default linear filtering. `Nearest` keeps sharp pixel edges when scaled up.
- **Object parsing loop in constructor**:
  - Reads `x`, `y`, `type`, and `name` from the Tiled `"objects"` layer.
  - Traps and exit are drawn as rectangles in Tiled, so libGDX loads them as `RectangleMapObject` and we call `((RectangleMapObject) o).getRectangle()`.
- **`isAreaFree(x, y, width, height)`**:
  - First rejects anything outside `[0, pixelWidth]` / `[0, pixelHeight]`.
  - Converts the 4 edges of the hitbox into tile indices (`minCol..maxCol`, `minRow..maxRow`) by dividing by tile width/height (`tw`, `th`).
  - **Why `- 0.001f`?** Suppose tiles are 32 px wide and the hitbox spans `x = 0` to `x + width = 32`. Without `- 0.001f`, `(int)(32 / 32) = 1`, which would falsely check tile column 1 even though the hitbox only touches its left edge. Subtracting `0.001f` gives `31.999 / 32 = 0`, checking only column 0.
  - Any non-null cell in the `walls` layer counts as a solid wall.
- **`drawLayerRow()`**:
  - Reuses one `Sprite tileSprite` field instead of creating a new `Sprite` for every tile every frame (avoids garbage collection).
  - Copies horizontal/vertical flips and 90/180/270° rotations that were placed in Tiled.
- **`animation(tilesetName, localId)`**:
  - In Tiled `.tmx` files, every tile across all tilesets gets a unique global ID (GID). Each tileset stores `"firstgid"` (where its numbering starts).
  - Adding `firstGid + localId` finds the right `AnimatedTiledMapTile` (for example local IDs 3, 7, 11, 15 are the 4 walk directions).
  - Divides `getAnimationIntervals()[0]` by `1000f` because Tiled stores frame time in milliseconds, while libGDX `Animation` uses seconds.

---

## 4. `DisplaySettings.java`
**30-second pitch:** Static utility class that manages resolution (`MODES` array) and fullscreen state, applies them to the libGDX window, and persists them in `Preferences("display")`.

### Tricky lines to know
- **Why `static`?** There is only one desktop window, so we don't need instances.
- **`load()`**: Only calls `apply()` if the user has previously saved settings (`p.contains(...)`); otherwise it keeps the default window size from `Lwjgl3Launcher`.
- **`nextMode()`**: Uses `(modeIndex + 1) % MODES.length` so clicking past the last resolution wraps back around to index 0.
- **`prefs.flush()`**: Without `flush()`, libGDX keeps changes in memory and never writes them to the `.prefs` file on disk.

---

## 5. Likely Professor Questions
- **Q: Why did you use `OrthogonalTiledMapRenderer` for ground, but a custom `drawRow()` for walls?**
  > `OrthogonalTiledMapRenderer` draws a whole layer at once. That's fine for the floor (always behind everything), but walls need characters interleaved row-by-row for top-down depth sorting.
- **Q: What happens if a level has no potion or no exit?**
  > `potionSpawn` / `exitArea` stay `null`, and `GameScreen` checks `!= null` before creating, drawing, or checking them, so the game doesn't crash.
- **Q: Why is `DisplaySettings` in `package display` instead of `entities`?**
  > It controls the desktop window, not an in-game entity. Its folder (`core/src/main/java/display/`) matches its package name.
