# Study Guide: Key & HUD

Covers: `Key.java`, `Hud.java`, and how they connect to `Maze.java` and `GameScreen.java`.

---

## 1. `Key.java`
**30-second pitch:** Represents the level's collectible key. It stores its `(x, y)` world position and a `collected` boolean.

### How it works across the game
1. **Loaded in `Maze`**: When `Maze` reads the Tiled `"objects"` layer, an object with `type = "key"` sets `maze.keySpawn`.
2. **Created in `GameScreen.show()`**: If `maze.keySpawn != null`, creates `new Key(x, y)` and loads `key.png`.
3. **Drawn in `GameScreen.renderWorld()`**: While `!key.isCollected()`, draws `key.png` (24 x 24) centered at `(key.getX() - 12, key.getY() - 12)` in its tile row so it sorts properly with walls.
4. **Picked up in `GameScreen.collectItems()`**: When the player center is within 24 px of the key (`isNearPlayer`), calls `key.collect()`.
5. **Unlocks the exit in `GameScreen.checkExit()`**: The exit only triggers if `key != null && key.isCollected()`.
6. **Reset on death in `GameScreen.restartLevel()`**: Calls `key.drop()` so `collected` goes back to `false` and the key reappears on the map.

---

## 2. `Hud.java`
**30-second pitch:** Draws the player's hearts and (once picked up) the key icon in the top-left corner of the screen.

### Tricky lines to know
- **Why does `Hud` create its own `OrthographicCamera cam`?**
  - `GameScreen`'s camera moves around the maze following the player.
  - If we drew hearts with the world camera, they would stay stuck in one corner of the maze and scroll off-screen.
  - `cam.setToOrtho(false, viewW, viewH)` sets up a fixed screen-space camera from `(0, 0)` at bottom-left to `(640, 500)` at top-right (`false` means Y goes up).
- **Heart drawing loop**:
  - `float y = cam.viewportHeight - SIZE - PAD;` puts the row near the top edge (since Y=500 is the top).
  - Loops `i = 0` to `maxLives - 1` (6 hearts):
    - `batch.setColor(1, 1, 1, i < lives ? 1f : 0.25f);` draws remaining lives at full brightness and lost lives faded at 25% opacity.
    - `PAD + i * (SIZE + GAP)` spaces each heart `24 + 4 = 28` pixels apart horizontally.
  - `batch.setColor(Color.WHITE)` resets alpha back to `1f` before drawing the key icon underneath (`y - SIZE - GAP`).
- **Why doesn't `Hud.dispose()` dispose `keyTex`?**
  - `keyTex` is created and owned by `GameScreen` (which also uses it to draw the key in the world), so `GameScreen.dispose()` disposes it. Disposing the same texture twice is bad practice. `Hud` only disposes `heartTex`, which it created itself.

---

## 3. Likely Professor Questions
- **Q: Why do you pass `SpriteBatch batch` into `Hud.draw(...)` instead of giving `Hud` its own `SpriteBatch`?**
  > `SpriteBatch` is a heavy OpenGL object. Reusing `GameScreen`'s single `SpriteBatch` (switching its projection matrix to `cam.combined`) saves memory and resources.
- **Q: What does `TextureFilter.Nearest` do on `heartTex`?**
  > Keeps pixel art crisp when scaled instead of blurring it.
- **Q: Why do you call `batch.setColor(Color.WHITE)` after drawing the hearts?**
  > Because the last heart might have set alpha to `0.25f` if the player lost a life. Without resetting to white (alpha `1.0`), the key icon would also draw faded.
