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
 * One level, loaded from a Tiled (.tmx) file.
 *
 * <p>The map has four layers: "ground", "walls", "decor" and "objects".
 * The objects layer tells us where the player, enemies, key, potion, traps
 * and exit are. This class also answers "is there a wall here?" and draws
 * the map.</p>
 *
 * @author Fuad Jafarli (with Mahammad and Yusif)
 */
public class Maze {
    private TiledMap map;
    private OrthogonalTiledMapRenderer renderer;
    private TiledMapTileLayer walls, decor;
    private int[] groundLayers;          // the renderer wants an array of layer numbers
    private final Sprite tileSprite = new Sprite();

    /** False if the map file could not be loaded. */
    private boolean loaded;

    public final Vector2 playerSpawn = new Vector2();
    public final Array<Vector2> enemySpawns = new Array<>();
    final Array<Trap> traps = new Array<>();
    final Array<Saw> saws = new Array<>();
    public Vector2 keySpawn;             // null if the map has no key
    public Vector2 potionSpawn;// null if the map has no potion
    public Vector2 speedBoostSpawn;// null if the map has no speed power-up
    public Rectangle exitArea;           // null if the map has no exit

    /**
     * Loads the map and reads the spawn points from its objects layer.
     * If loading fails, the error is printed and {@link #isLoaded()} returns false.
     *
     * @param tmxFile name of the map file in the assets folder, for example "level1.tmx"
     */
    public Maze(String tmxFile) {
        // "Nearest" keeps the pixel art sharp instead of blurry.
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
                String name = o.getName();

                if ("player_spawn".equals(name)) {
                    playerSpawn.set(ox, oy);
                }
                if ("enemy".equals(type)) {
                    enemySpawns.add(new Vector2(ox, oy));
                }
                if ("key".equals(type)) {
                    keySpawn = new Vector2(ox, oy);
                }
                if ("potion".equals(type)) {
                    potionSpawn = new Vector2(ox, oy);
                }
                if ("speedboost".equals(type)) {
                    speedBoostSpawn = new Vector2(ox, oy);
                }
                // Traps and the exit are rectangles drawn in Tiled.
                if ("trap".equals(type)) {
                    Rectangle r = ((RectangleMapObject) o).getRectangle();
                    traps.add(new Trap(r.x, r.y, r.width, r.height));
                }
                if ("saw".equals(type)){
                    Rectangle r = ((RectangleMapObject) o).getRectangle();
                    saws.add(new Saw(r.x,r.y,32));
                }
                if ("exit".equals(name)) {
                    exitArea = new Rectangle(((RectangleMapObject) o).getRectangle());
                }
            }

            loaded = true;
        } catch (RuntimeException e) {
            // Missing or broken map file: print the error, GameScreen will show a black screen.
            loaded = false;
            Gdx.app.error("Maze", "Could not load map: " + tmxFile, e);
        }
    }

    public boolean isLoaded() {
        return loaded;
    }

    // ---------- size ----------

    public float pixelWidth()  { return walls.getWidth()  * walls.getTileWidth(); }
    public float pixelHeight() { return walls.getHeight() * walls.getTileHeight(); }
    public int rows()          { return walls.getHeight(); }
    public float tileHeight()  { return walls.getTileHeight(); }

    // ---------- collision ----------

    /**
     * Returns true if the rectangle is inside the map and touches no wall tile.
     * We only look at the tiles under the rectangle, not every pixel.
     */
    public boolean isAreaFree(float x, float y, float width, float height) {
        // Outside the map counts as a wall.
        if (x < 0 || y < 0 || x + width > pixelWidth() || y + height > pixelHeight()) {
            return false;
        }

        float tw = walls.getTileWidth();
        float th = walls.getTileHeight();

        // Find which tile columns and rows the rectangle covers.
        // The "- 0.001f" stops a rectangle that ends exactly on a tile edge
        // from counting the next tile too.
        int minCol = (int) (x / tw);
        int maxCol = (int) ((x + width - 0.001f) / tw);
        int minRow = (int) (y / th);
        int maxRow = (int) ((y + height - 0.001f) / th);

        for (int row = minRow; row <= maxRow; row++) {
            for (int col = minCol; col <= maxCol; col++) {
                if (walls.getCell(col, row) != null) {
                    return false; // there is a wall tile here
                }
            }
        }
        return true;
    }

    // ---------- drawing ----------

    /** Draws the floor. Call this before batch.begin(), because it uses its own renderer. */
    public void renderGround(OrthographicCamera camera) {
        renderer.setView(camera);
        renderer.render(groundLayers);
    }

    /**
     * Draws one row of walls and decorations.
     * GameScreen draws the map row by row so characters can stand behind walls.
     */
    public void drawRow(SpriteBatch batch, int row) {
        drawLayerRow(batch, walls, row);
        drawLayerRow(batch, decor, row);
    }

    /** Draws every tile in one row of a layer, including flipped and rotated tiles. */
    private void drawLayerRow(SpriteBatch batch, TiledMapTileLayer layer, int row) {
        tileSprite.setPackedColor(batch.getPackedColor());
        for (int col = 0; col < layer.getWidth(); col++) {
            TiledMapTileLayer.Cell cell = layer.getCell(col, row);
            if (cell == null) continue; // empty tile

            TextureRegion region = cell.getTile().getTextureRegion();
            tileSprite.setRegion(region);
            tileSprite.setBounds(col * layer.getTileWidth(), row * layer.getTileHeight(),
                region.getRegionWidth(), region.getRegionHeight());

            // In Tiled you can flip or rotate a tile, so we copy that here.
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

    // ---------- animations ----------

    /**
     * Builds a walking animation from an animated tile in a tileset (made in Tiled).
     *
     * @param tilesetName for example "rekindled" or "chirurgeons"
     * @param localId     number of the animated tile inside that tileset
     */
    public Animation<TextureRegion> animation(String tilesetName, int localId) {
        TiledMapTileSet tileset = map.getTileSets().getTileSet(tilesetName);
        // All tilesets share one numbering, and "firstgid" is where this tileset starts.
        int firstGid = tileset.getProperties().get("firstgid", Integer.class);
        AnimatedTiledMapTile tile = (AnimatedTiledMapTile) tileset.getTile(firstGid + localId);

        Array<TextureRegion> frames = new Array<>();
        for (StaticTiledMapTile frame : tile.getFrameTiles()) {
            frames.add(frame.getTextureRegion());
        }

        float frameTime = tile.getAnimationIntervals()[0] / 1000f; // milliseconds to seconds
        return new Animation<>(frameTime, frames, Animation.PlayMode.LOOP);
    }

    /** Frees the map and its renderer. The map also owns the character pictures. */
    public void dispose() {
        if (map != null) map.dispose();
        if (renderer != null) renderer.dispose();
    }
}
