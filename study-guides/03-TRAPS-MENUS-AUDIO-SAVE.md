# Study Guide: Traps, Menus, Levels, Save Data & Audio

Covers: `Trap.java`, `TrapRenderer.java`, `TrapTest.java`, `UiScreen.java`, `MenuScreen.java`, `LevelSelectScreen.java`, `SettingsScreen.java`, `LevelRegistry.java`, `SaveData.java`, `AudioManager.java`.

---

## 1. `Trap.java` & `TrapRenderer.java`
**30-second pitch:** `Trap` is a 4-state finite state machine (`HIDDEN -> RISE -> OUT -> FALL`) for proximity spike traps. `TrapRenderer` loads `trap_spikes.png` (4 frames of 32 x 32) and draws whichever frame `trap.frameIndex()` returns.

### How the state machine works
1. **`HIDDEN`**:
   - Counts down `waitLeft` (`1.2s` cooldown after finishing a cycle).
   - When `waitLeft == 0` and player's feet enter the expanded trigger box (`TRIGGER_DISTANCE = 25` px around the trap), switches to `RISE` and clears `hitThisCycle = false`.
2. **`RISE`**:
   - Plays 2 rising frames (`frameIndex()` returns 1 then 2), each lasting `0.08s` (`2 * 0.08 = 0.16s` total). Then switches to `OUT`.
3. **`OUT`**:
   - Shows frame 3 (spikes fully up) for `0.8s`.
   - If `playerAlive && !hitThisCycle && overlaps(...)`, sets `hitThisCycle = true` and returns `true` (so `GameScreen` calls `player.takeTrapHit()`). That guarantees **at most one hit per activation**.
   - After `0.8s`, switches to `FALL`.
4. **`FALL`**:
   - Plays 3 retracting frames (`frameIndex()` returns 2, 1, 0), each lasting `0.2s` (`3 * 0.2 = 0.6s` total).
   - Then switches back to `HIDDEN` with `waitLeft = 1.2s`.

### Tricky lines to know
- **AABB overlap check (`overlaps`)**:
  - Two rectangles overlap if neither is completely left, right, above, or below the other:
    `px < x + width + extra && px + pw > x - extra && py < y + height + extra && py + ph > y - extra`
  - Passing `extra = 25` enlarges the box for proximity detection; `extra = 0` checks direct spike contact.
- **Why separate `Trap` and `TrapRenderer`?**
  - `Trap` has zero libGDX graphics imports, so `TrapTest` can unit-test it directly with JUnit without an OpenGL window.
  - Also, all traps share *one* `trap_spikes.png` texture inside `TrapRenderer` instead of loading a copy per trap.
- **`TextureRegion.split(sheet, 32, 32)[0]`**:
  - Cuts the sprite strip into a 2D array `[row][col]` of 32 x 32 tiles. Since the image is 1 row of 4 frames, `[0]` gives the `TextureRegion[]` array of 4 frames.

---

## 2. `UiScreen.java`, `MenuScreen.java`, `LevelSelectScreen.java`, `SettingsScreen.java`
**30-second pitch:** `UiScreen` is a reusable base class for menus. It draws a title and a vertical list of rows (either clickable buttons or draggable sliders). Subclasses (`MenuScreen`, `LevelSelectScreen`, `SettingsScreen`) just call `addButton` / `addSlider` in their constructors.

### Tricky lines to know
- **`viewport.unproject(mouse.set(Gdx.input.getX(), Gdx.input.getY()))`**:
  - Mouse coordinates from the OS are in raw window pixels with `(0, 0)` at the **top-left**.
  - Our menu draws in a 640 x 500 virtual screen with `(0, 0)` at the **bottom-left**.
  - `unproject()` converts window mouse coordinates into menu coordinates automatically (even when the window is resized).
- **Slider math (`Math.max(0, Math.min(1, (mouse.x - 320) / 200))`)**:
  - The slider bar starts at `x = 320` and is `200` pixels wide.
  - Subtracting `320` and dividing by `200` turns mouse X into `0.0` at the left end and `1.0` at the right end. `max/min` clamps it to `[0, 1]`.
- **How `UiScreen` talks to `SettingsScreen` for sliders (Template Method pattern)**:
  - `UiScreen` defines `protected float getSliderValue(int sliderId)` and `protected void setSliderValue(int sliderId, float value)`.
  - `SettingsScreen` overrides those two methods and uses `MASTER=0, MUSIC=1, SFX=2` to read/write `AudioManager`.
- **Why `clicked` is run *after* `batch.end()`**:
  - A button's `action.run()` may queue a screen change or exit the app. Running it after `batch.end()` guarantees drawing finishes cleanly first.
- **Why `SettingsScreen` calls `game.showSettings()` after toggling Mute / Resolution / Fullscreen**:
  - Button labels are plain `String`s created in the constructor. Reopening `SettingsScreen` refreshes the labels (e.g. `"MUTE: OFF"` -> `"MUTE: ON"`) without needing dynamic label lambdas.
- **`if (!(this instanceof MenuScreen) && ESCAPE)`**:
  - Pressing Escape on Level Select or Settings returns to Main Menu, but pressing Escape on Main Menu does nothing (avoids recreating the menu unnecessarily).

---

## 3. `LevelRegistry.java` & `SaveData.java`
**30-second pitch:** `LevelRegistry` is the single source of truth listing all levels (`LEVEL 1..3` and their `.tmx` files). `SaveData` uses libGDX `Preferences` to remember `lastLevel` (for CONTINUE) and `highestUnlocked` (for locking levels in Level Select).

### Tricky lines to know
- **`hasSave()`**: Checks `LevelRegistry.isValid(prefs.getInteger("lastLevel", -1))`. On a fresh install, the default `-1` is invalid, so the "CONTINUE" button is hidden until the player starts a level.
- **`completeLevel(index)`**: Computes `next = clamp(index + 1)`, updates `highestUnlocked` with `Math.max(...)` (so replaying Level 1 doesn't re-lock Level 3!), sets `lastLevel = next`, and calls `prefs.flush()`.
- **`clamp(index)`**: Keeps saved numbers inside `0 .. count - 1` so even if a level is removed or a prefs file is edited, it never throws `ArrayIndexOutOfBoundsException`.

---

## 4. `AudioManager.java`
**30-second pitch:** Plays the looping background music (`solitarieña.wav`), computes effective volumes (`master * music`, `master * sfx`, or `0` when muted), and saves them to `Preferences("no-vacancy-settings")`.

### Tricky lines to know
- **Why `Music` instead of `Sound`?**
  - In libGDX, `Sound` loads the entire audio file into RAM (good for short SFX like footsteps), while `Music` streams from disk (better for long background tracks).
- **Why does `AudioManager` NOT own footsteps?**
  - `Player` owns `stepSound` and reads `game.audio().sfxVolume()` when the level starts. `AudioManager` only holds the *volume settings* and the global background music.
- **`try/catch (RuntimeException e)` in `playMusic()`**:
  - If the audio file is missing or audio hardware fails, the error is logged and the game still runs silently instead of crashing on startup.

---

## 5. Likely Professor Questions
- **Q: Why use an `enum State` in `Trap` instead of booleans like `isRising`, `isOut`, `isFalling`?**
  > With booleans, two could accidentally be true at once (invalid state). An `enum` guarantees the trap is always in exactly one state.
- **Q: Where are libGDX `Preferences` actually stored on disk?**
  > On desktop, in XML files inside the user's home folder under `~/.prefs/` (e.g., `~/.prefs/no-vacancy-save`).
- **Q: How would you add a 4th level?**
  > Drop `level4.tmx` in `assets/` and add one `new Level("LEVEL 4", "level4.tmx")` line in `LevelRegistry.LEVELS`. Level Select, Save Data, and `Main.nextLevel()` all pick it up automatically.
