# Fleshbound — 2-Minute Overview & Top Professor Questions

Read this first. Every team member should know this page.

---

## 1. How the game runs (from launch to playing)

1. **`Lwjgl3Launcher.main()`** opens the desktop window (1200 x 1080) and starts libGDX with **`new entities.Main()`**.
2. **`Main.create()`** runs once at startup:
   - Loads saved window settings (`DisplaySettings.load()`)
   - Creates one shared `AudioManager` (music + volumes) and one shared `SaveData` (unlocked levels + last played level)
   - Starts background music and opens `MenuScreen`
3. **`Main.render()`** runs ~60 times per second (every frame):
   - If another screen was requested (`pending != null`), it switches to it and disposes the old one.
   - Then it calls the active screen's `render(delta)`.
4. **Screens** all extend libGDX's `ScreenAdapter`:
   - `MenuScreen`, `LevelSelectScreen`, `SettingsScreen` (all inherit from `UiScreen`)
   - `GameScreen` (the actual playable level)
5. Inside **`GameScreen`**:
   - `show()` runs once when the level opens: loads `Maze`, creates `Player`, `Enemy` list, `Key`, `Potion`, `TrapRenderer`, `Hud`, and arrow texture.
   - `render(delta)` runs every frame:
     1. Clears screen to black
     2. If ESC pressed -> go back to menu
     3. Updates simulation (`player`, `enemies`, `traps`, `collectItems`, death check, exit check)
     4. Moves camera to follow player
     5. Draws ground -> draws traps, items, enemies, player, walls row-by-row -> draws exit arrow -> draws HUD
   - `dispose()` frees GPU textures, maps, and sounds when leaving the level.

---

## 2. Class Map (one line per class)

| Class | Role |
|---|---|
| `Main` | Entry point (`Game`); owns `AudioManager`, `SaveData`, and switches screens safely |
| `GameScreen` | Runs one playable level: updates entities, checks collisions/exit, draws everything |
| `Maze` | Loads a `.tmx` Tiled map, checks wall collisions, draws floor/walls, loads sprite animations |
| `Player` | WASD movement, walking animation, footsteps, lives, damage cooldown/blinking |
| `Enemy` | Chases player within 200 px, walks back home when far, 4-direction animation |
| `Movement` | Shared wall-sliding movement + diagonal speed normalization used by `Player` and `Enemy` |
| `Trap` / `TrapRenderer` | Proximity spike trap state machine (`HIDDEN -> RISE -> OUT -> FALL`) and its drawing |
| `Key` / `Potion` | Collectible item position + `collected`/`consumed` boolean |
| `Hud` | Fixed-camera overlay drawing hearts and key icon in the top-left |
| `Shadow` | Generates a soft dark circle `Texture` in code using `Pixmap` for under the player |
| `UiScreen` | Base class for menus: draws title, clickable buttons, and draggable volume sliders |
| `MenuScreen` / `LevelSelectScreen` / `SettingsScreen` | The three menu screens built on `UiScreen` |
| `LevelRegistry` | Array mapping level index (0, 1, 2) to name and `.tmx` filename |
| `SaveData` | Saves `lastLevel` and `highestUnlocked` using libGDX `Preferences` |
| `AudioManager` | Loops background music and stores master/music/sfx/mute volumes in `Preferences` |
| `DisplaySettings` | Stores and applies resolution & fullscreen mode in `Preferences` |

---

## 3. Top 10 Questions Any Professor Will Ask

**Q1: What is `delta` / `dt` and why do you multiply speed by it?**
> `dt` is the time in seconds since the previous frame (around `0.016` at 60 FPS). Multiplying `SPEED * dt` makes movement frame-rate independent, so the player moves at the same real-world speed on a 60 Hz monitor and a 144 Hz monitor.

**Q2: Why do you have `dispose()` everywhere?**
> In libGDX, `Texture`, `SpriteBatch`, `BitmapFont`, `TiledMap`, `Sound`, and `Music` hold native/GPU memory outside Java's garbage collector. If we don't call `dispose()`, memory leaks every time we switch screens.

**Q3: Why does `Main` queue screen changes instead of calling `setScreen()` right away?**
> Because screen changes are triggered by button clicks inside a screen's `render()` method. Disposing the old screen while its `render()` is still running can crash. Storing it in `pending` lets the current frame finish, and `Main.render()` swaps and disposes it safely at the start of the next frame.

**Q4: How does depth sorting work (player going behind/in front of walls)?**
> In `GameScreen.renderWorld()`, we loop through tile rows from top (`rows - 1`) to bottom (`0`)—painter's order. For each row, we draw items, enemies, and the player whose feet are in that row, *then* draw that row's wall tiles. Lower rows are drawn later, so walls below the player draw on top of them, while walls above are drawn behind them.

**Q5: Why is the player hitbox smaller than the sprite?**
> Because it's a top-down game with tall sprites (32 x 66). Only the feet (20 x 14 at the bottom) should collide with walls so the player's head can naturally overlap the wall behind them.

**Q6: Why do you normalize movement direction?**
> Pressing W and D gives vector `(1, 1)`, whose length is `sqrt(2) ≈ 1.414`. Without dividing by its length, diagonal movement would be 41% faster than moving straight.

**Q7: Why does `Movement.moveWithSlide` split movement into steps of `MAX_STEP = 8`?**
> Two reasons: (1) if a lag spike causes a large `dt`, one big jump could skip completely through a thin wall; splitting into ≤8 px steps prevents tunneling. (2) Checking X and Y separately in each step lets the character slide smoothly along a wall instead of sticking dead when pressing diagonally against it.

**Q8: What is `() -> game.showMenu()`?**
> A Java lambda implementing `Runnable` (an interface with one `run()` method). It lets us pass "what to do when clicked" into `addButton(...)` without writing a separate anonymous class for every button.

**Q9: Why does `Hud` have its own `OrthographicCamera`?**
> The world camera follows the player around the maze. The HUD needs to stay pinned to the top-left of the screen, so it uses a separate camera fixed at `(0, 0)` to `(640, 500)`.

**Q10: How do you test the game without opening a window?**
> Pure logic classes (`Movement` and `Trap`) don't depend on libGDX graphics or `Gdx.input`, so JUnit 5 tests (`MovementTest`, `TrapTest`) can run them directly with `./gradlew test`.
