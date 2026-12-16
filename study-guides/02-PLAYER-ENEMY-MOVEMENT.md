# Study Guide: Player, Enemy, Movement, Potion & Shadow

Covers: `Player.java`, `Enemy.java`, `Movement.java`, `Potion.java`, `Shadow.java`, `MovementTest.java`.

---

## 1. `Movement.java`
**30-second pitch:** A helper class with two static methods shared by `Player` and `Enemy`: `scaleDirection` (fixes diagonal speed) and `moveWithSlide` (moves in small steps and slides along walls).

### Tricky lines to know
- **`interface PositionCheck { boolean isFree(float x, float y); }`**:
  - `Player` and `Enemy` have different hitbox sizes!
  - Instead of duplicating wall-sliding code in both classes, `Movement` accepts a `PositionCheck` callback. `Player` passes `(px, py) -> free(px, py)` (using player's feet hitbox), and `Enemy` passes its own `(px, py) -> free(px, py)` (using enemy's taller hitbox).
- **`scaleDirection(dirX, dirY, distance)`**:
  - Calculates vector length `sqrt(dirX^2 + dirY^2)`.
  - If `length == 0` (no keys pressed), returns `(0, 0)` to avoid dividing by zero.
  - Otherwise divides by `length` (makes a unit vector of length 1) and multiplies by `distance`.
- **`moveWithSlide(x, y, dx, dy, check)`**:
  - `longestAxis = Math.max(Math.abs(dx), Math.abs(dy))`
  - `steps = Math.max(1, (int) Math.ceil(longestAxis / MAX_STEP))` — if we want to move 20 px and `MAX_STEP` is 8, `ceil(20/8) = 3` substeps of 6.67 px each.
  - Inside the loop:
    - First tries `check.isFree(x + stepX, y)`. If free, updates `x`.
    - Then tries `check.isFree(x, y + stepY)`. If free, updates `y`.
  - Because X and Y are tested separately, hitting a vertical wall only blocks X while Y keeps sliding.

---

## 2. `Player.java`
**30-second pitch:** Reads W/A/S/D input, moves with `Movement`, plays 4-direction walking animations and looping footstep audio, tracks lives (max 6), and handles post-hit invincibility blinking.

### Tricky lines to know
- **Feet-only hitbox (`HITBOX_OFFSET_X=6, HITBOX_WIDTH=20, HITBOX_OFFSET_Y=6, HITBOX_HEIGHT=14`)**:
  - Sprite is `32 x 66`, hitbox is `20 x 14` near the bottom.
  - `OFFSET_Y = 6` skips transparent pixels below the boots.
  - Small height lets the player's upper body overlap walls above them.
- **`@SuppressWarnings("unchecked") Animation<TextureRegion>[] walk = new Animation[4];`**:
  - Java doesn't allow `new Animation<TextureRegion>[4]` (generic array creation is illegal in Java because of type erasure). Creating a raw `new Animation[4]` works at runtime, and `@SuppressWarnings("unchecked")` silences the compiler warning.
  - Indices: `0 = down`, `1 = left`, `2 = right`, `3 = up`.
- **Tileset IDs `3, 7, 11, 15`**:
  - In `rekindled.tsx` (made in Tiled), the 4-frame animations for down/left/right/up are attached to tile IDs 3, 7, 11, and 15.
- **`stateTime`**:
  - Counts up by `dt` while moving so `walk[dir].getKeyFrame(stateTime)` cycles frames. Resets to `0` when stopped so the character stands still on frame 0.
- **`stepId = stepSound.loop(...)`**:
  - libGDX's `Sound.loop()` returns a `long` ID for that specific playing sound instance. We keep `stepId` so we can stop or change the volume of *that* loop later.
- **Damage blinking (`(int) (hitCooldown / 0.15f) % 2 == 0`)**:
  - Every `0.15` seconds the integer quotient flips between even and odd, toggling alpha between `0.35f` (translucent) and `1f` (normal).
  - Always resets `batch.setColor(1, 1, 1, 1)` afterward so we don't accidentally make walls or enemies see-through!
- **`takeDamage()` vs `takeTrapHit()`**:
  - Enemy hits set `hitCooldown = 2f` (2 seconds of invincibility).
  - Traps already have their own "hit once per cycle" rule, so `takeTrapHit()` just subtracts 1 life directly.
- **`dispose()`**:
  - Only disposes `stepSound`. The walking textures belong to `Maze`'s `TiledMap` and are disposed when `Maze.dispose()` runs.

---

## 3. `Enemy.java`
**30-second pitch:** Chases the player when closer than `CHASE_RANGE` (200 px) and farther than `STOP_DIST` (4 px); otherwise walks back to `(homeX, homeY)`. Uses `Movement.moveWithSlide` and 4-direction animations.

### Tricky lines to know
- **Why save `oldX, oldY` before moving?**
  - `updateAnimation(dt, x - oldX, y - oldY)` looks at how far the enemy *actually* moved after wall collision/sliding, not where it *wanted* to move. That way if it's sliding vertically along a wall, it plays the up/down walk animation instead of walking into the wall.
- **Why the `1.2f` factor in `updateAnimation`?**
  - Hysteresis! When moving near a 45° diagonal, `|dx|` and `|dy|` are almost equal. Requiring the other axis to be 20% larger (`* 1.2f`) before switching between horizontal and vertical prevents the sprite from rapidly flickering left/down/left/down.
- **`moveToward`**:
  - `travel = Math.min(SPEED * dt, distance)` stops the enemy from overshooting and vibrating back and forth around its home point.
  - `(targetX - x) / distance * travel` is unit-direction times travel distance.
- **No `dispose()` needed**:
  - All enemies share textures owned by `Maze`, so `Enemy` allocates no GPU resources of its own.

---

## 4. `Potion.java`
**30-second pitch:** Holds `(x, y)` world position and a `consumed` flag. `GameScreen` checks distance, heals the player if below `MAX_LIVES`, and calls `consume()`. On death, `drop()` resets `consumed = false` so it reappears.

---

## 5. `Shadow.java`
**30-second pitch:** Generates a soft black oval `Texture` once in memory using `Pixmap` so we don't need an external shadow PNG.

### Tricky lines to know
- **`distance = (dx*dx + dy*dy) / (c*c)`**:
  - Normalized squared distance from center of the 64 x 64 image (`0` at center, `1` at circle edge, `> 1` outside).
- **`alpha = Math.max(0f, 1f - distance) * 0.45f`**:
  - Smooth fade from 45% opacity in the center to 0% at the edge.
- **`pm.drawPixel(px, py, (int) (alpha * 255))`**:
  - `RGBA8888` packs 4 bytes as `0xRRGGBBAA`. Because R, G, and B are all `0` (black), putting `0..255` in the lowest byte sets pure black with that alpha transparency.
- **Lazy creation (`if (tex == null) create();`)**:
  - Created on the first `draw()` call (when OpenGL is ready), reused every frame, and freed once in `Main.dispose()`.

---

## 6. `MovementTest.java`
**30-second pitch:** JUnit 5 tests for `Movement` verifying wall sliding (vertical and horizontal), stopping when blocked on both sides, diagonal speed normalization, zero direction, anti-tunneling through a thin wall, and substep size ≤ `MAX_STEP`.

---

## 7. Likely Professor Questions
- **Q: Why does `Enemy` have a taller hitbox (`20 x 46`) than `Player` (`20 x 14`)?**
  > For the player, a feet-only hitbox feels much better when walking through narrow doorways in a top-down view. For enemies, a simpler body hitbox keeps them from clipping too far over walls.
- **Q: Why didn't you put `Movement` code inside `Player` and copy it to `Enemy`?**
  > Extracting it to `Movement` avoids code duplication (DRY) and lets us unit-test wall sliding and anti-tunneling cleanly with JUnit without needing libGDX graphics.
- **Q: What happens if you press both A and D at the same time?**
  > `dx` does `dx--` then `dx++`, resulting in `dx = 0`, so opposing keys cancel out cleanly.
