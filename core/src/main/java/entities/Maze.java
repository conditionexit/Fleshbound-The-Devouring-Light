package entities;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.maps.tiled.TiledMapTileSet;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.maps.tiled.tiles.AnimatedTiledMapTile;
import com.badlogic.gdx.maps.tiled.tiles.StaticTiledMapTile;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;

/**
 * Loads, owns, renders, and queries one TMX maze level.
 *
 * <p>The map supplies named {@code ground}, {@code walls}, {@code decor}, and
 * {@code objects} layers. Ground is rendered by the tiled-map renderer before
 * sprites, while walls and decor are drawn one row at a time by
 * {@link #drawRow(SpriteBatch, int)}. This ordering lets {@link GameScreen} place
 * players and enemies between rows, which gives tall wall tiles a natural
 * foreground effect. The objects layer contributes player and enemy spawn
 * locations and key positions in the TMX file's world-pixel coordinate
 * system.</p>
 *
 * <p>This class owns the loaded {@link TiledMap} and its renderer. Call
 * {@link #dispose()} once the level is no longer needed.</p>
 *
 * @author Fuad Jafarli
 * @implNote Tweaked by Mahammad
 * @implNote Key spawn loading added by Yusif.
 * @implNote Potion spawn loading added by Mahammad.
 * @see Player
 * @see Enemy
 */
public class Maze {
    /**
     * True only when the TMX map and its required layers loaded successfully.
     *
     * <p>Callers must check this before asking the maze to render, collide,
     * or provide map dimensions.</p>
     */

    private TiledMap map;
    private OrthogonalTiledMapRenderer renderer;
    private TiledMapTileLayer walls, decor;
    public Rectangle exitArea;
    private int[] groundLayers;
    private final Sprite tileSprite = new Sprite();

    // removed the final keyword from variables because they stay null when TMX map fails to load
    private boolean loaded;

    /** Raw player-spawn object position, before a sprite-specific offset. */
    public final Vector2 playerSpawn = new Vector2();
    public final Array<Vector2> enemySpawns = new Array<>();
    public final Array<Vector2> keySpawns = new Array<>();
    final Array<Trap> traps = new Array<>();
    /** World-pixel spawn positions for collectible health potions. */
    public final Array<Vector2> potionSpawns = new Array<>();

    /**
     * Loads a TMX level and extracts its rendering layers and spawn objects.
     *
     * <p>Nearest-neighbour texture filtering preserves crisp pixel-art edges.
     * Objects whose type is {@code enemy} become enemy spawns; the object
     * named {@code player_spawn} determines {@link #playerSpawn}. The map is
     * expected to contain the layers named {@code ground}, {@code walls},
     * {@code decor}, and {@code objects}, plus any tilesets requested through
     * {@link #animation(String, int)}.</p>
     *
     * <p>If the map cannot be loaded—for example, because the file is missing
     * or malformed—the error is written to the libGDX log and
     * {@link #isLoaded()} returns {@code false}. The game can then remain open
     * without trying to use an invalid map.</p>
     *
     * @param tmxFile internal asset path to the TMX map
     */
    public Maze(String tmxFile) {
        TmxMapLoader.Parameters p = new TmxMapLoader.Parameters();
        p.textureMinFilter = Texture.TextureFilter.Nearest;
        p.textureMagFilter = Texture.TextureFilter.Nearest;

        try {
            map = new TmxMapLoader().load(tmxFile, p);

            renderer = new OrthogonalTiledMapRenderer(map);
            walls = (TiledMapTileLayer) map.getLayers().get("walls");
            decor = (TiledMapTileLayer) map.getLayers().get("decor");
            groundLayers = new int[]{map.getLayers().getIndex("ground")};

            if (walls == null || decor == null || groundLayers[0] < 0) {
                throw new IllegalArgumentException("Missing ground, walls or decor layer");
            }

            for (MapObject o : map.getLayers().get("objects").getObjects()) {
                float ox = o.getProperties().get("x", Float.class);
                float oy = o.getProperties().get("y", Float.class);
                String type = o.getProperties().get("type", String.class);

                if ("trap".equals(type)) {
                    if (!(o instanceof RectangleMapObject trapObject)) {
                        throw new IllegalArgumentException("Trap objects must be rectangles: " + o.getName());
                    }
                    Rectangle bounds = trapObject.getRectangle();
                    traps.add(new Trap(bounds.x, bounds.y, bounds.width, bounds.height,
                        Trap.DEFAULT_COOLDOWN));
                }

                if ("exit".equals(o.getName())
                    && o instanceof RectangleMapObject exitObject) {
                    exitArea = new Rectangle(exitObject.getRectangle());
                }

                if ("enemy".equals(type)) {
                    enemySpawns.add(new Vector2(ox, oy));
                }

                if ("key".equals(type)) {
                    keySpawns.add(new Vector2(ox, oy));
                }
                if ("player_spawn".equals(o.getName())) {
                    playerSpawn.set(ox, oy);
                }

                if("potion".equals(type)){
                    potionSpawns.add(new Vector2(ox, oy));
                }
            }

            loaded = true;

        }catch(RuntimeException e) {
            // Mark the maze unusable; GameScreen.render(float) will leave the window black.
            loaded = false;

            // Print the actual missing-file or malformed-map error to the console.
            Gdx.app.error("Maze", "Could not load map: " + tmxFile, e);
        }


    }

    /**
     * Reports whether this maze loaded successfully.
     *
     * @return {@code true} when the TMX map and its required data are ready
     *         to use; otherwise {@code false}
     */
    public boolean isLoaded() {
        return loaded;
    }

    // ---------- size ----------

    /** @return total map width in world pixels. */
    public float pixelWidth()  { return walls.getWidth()  * walls.getTileWidth(); }
    /** @return total map height in world pixels. */
    public float pixelHeight() { return walls.getHeight() * walls.getTileHeight(); }
    /** @return number of tile rows in the wall layer. */
    public int rows()          { return walls.getHeight(); }
    /** @return height of one wall-layer tile in world pixels. */
    public float tileHeight()  { return walls.getTileHeight(); }

    // ---------- collision ----------

    /**
     * Tests whether an axis-aligned rectangular hitbox is completely within
     * the maze and intersects no wall tiles.
     *
     * <p>Rather than sampling every pixel, this method examines only the
     * inclusive range of tiles overlapped by the rectangle. The tiny offset on
     * the right and top edges avoids treating a rectangle ending exactly on a
     * tile boundary as overlapping the adjacent tile. This is both sufficient
     * for tile collision and cheaper than per-pixel testing.</p>
     *
     * @param x hitbox left x-coordinate in world pixels
     * @param y hitbox bottom y-coordinate in world pixels
     * @param width hitbox width; must be positive
     * @param height hitbox height; must be positive
     * @return {@code true} only if the complete hitbox is in map bounds and
     *         covers no wall cell
     */
    public boolean isAreaFree(float x, float y, float width, float height) {
        if (width <= 0 || height <= 0) return false;

        float tw = walls.getTileWidth();
        float th = walls.getTileHeight();

        // Reject rectangles outside map boundaries.
        if (x < 0 || y < 0 ||
            x + width > pixelWidth() ||
            y + height > pixelHeight()) {
            return false;
        }

        int minCol = (int) Math.floor(x / tw);
        int maxCol = (int) Math.floor((x + width - 0.001f) / tw);
        int minRow = (int) Math.floor(y / th);
        int maxRow = (int) Math.floor((y + height - 0.001f) / th);

        for (int row = minRow; row <= maxRow; row++) {
            for (int col = minCol; col <= maxCol; col++) {
                if (walls.getCell(col, row) != null) {
                    return false;
                }
            }
        }

        return true;
    }

    // ---------- drawing ----------

    /**
     * Renders the ground tile layers behind sprites.
     *
     * <p>This uses the map renderer rather than the application's active
     * {@link SpriteBatch}, so it must be called before the sprite batch begins.</p>
     *
     * @param camera camera defining the visible map region
     */
    public void renderGround(OrthographicCamera camera) {
        renderer.setView(camera);
        renderer.render(groundLayers);
    }

    /**
     * Draws one wall row followed by the matching decor row.
     *
     * <p>{@link GameScreen} calls this while iterating rows from top to bottom and
     * inserts sprites at their corresponding rows. Drawing these opaque or
     * foreground tiles after a sprite in the same row allows them to occlude
     * the sprite where appropriate.</p>
     *
     * @param batch active sprite batch
     * @param row zero-based tile row to draw
     */
    public void drawRow(SpriteBatch batch, int row) {
        drawLayerRow(batch, walls, row);
        drawLayerRow(batch, decor, row);
    }

    /**
     * Draws every occupied cell in one row of a tile layer.
     *
     * @param batch active sprite batch
     * @param layer tile layer to inspect
     * @param row zero-based row in {@code layer}
     */

    private void drawLayerRow(SpriteBatch batch, TiledMapTileLayer layer, int row) {
        tileSprite.setPackedColor(batch.getPackedColor());
        for (int col = 0; col < layer.getWidth(); col++) {
            TiledMapTileLayer.Cell cell = layer.getCell(col, row);
            if (cell == null) continue;

            TextureRegion region = cell.getTile().getTextureRegion();
            tileSprite.setRegion(region);
            tileSprite.setBounds(col * layer.getTileWidth(), row * layer.getTileHeight(),
                region.getRegionWidth(), region.getRegionHeight());
            tileSprite.flip(cell.getFlipHorizontally(), cell.getFlipVertically());

            int rotation = cell.getRotation();
            if (rotation == TiledMapTileLayer.Cell.ROTATE_90) {
                tileSprite.rotate90(false);
            } else if (rotation == TiledMapTileLayer.Cell.ROTATE_180) {
                tileSprite.flip(true, true);
            } else if (rotation == TiledMapTileLayer.Cell.ROTATE_270) {
                tileSprite.rotate90(true);
            }
            tileSprite.draw(batch);
        }
    }

    // ---------- animated tiles ----------

    /** The walking frames share one duration and use textures owned by the map. */
    public Animation<TextureRegion> animation(String tilesetName, int localId) {
        TiledMapTileSet tileset = map.getTileSets().getTileSet(tilesetName);
        int firstGid = tileset.getProperties().get("firstgid", Integer.class);
        AnimatedTiledMapTile tile = (AnimatedTiledMapTile) tileset.getTile(firstGid + localId);

        Array<TextureRegion> regions = new Array<>();
        for (StaticTiledMapTile frame : tile.getFrameTiles()) {
            regions.add(frame.getTextureRegion());
        }

        float frameTime = tile.getAnimationIntervals()[0] / 1000f;
        return new Animation<>(frameTime, regions, Animation.PlayMode.LOOP);
    }

    /**
     * Releases the TMX map and the map renderer owned by this maze.
     * Releases map resources when they were successfully created.
     */
    public void dispose() {
        if(map != null) map.dispose();
        if(renderer != null) renderer.dispose();
    }
}
