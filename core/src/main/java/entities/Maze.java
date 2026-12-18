package entities;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapTile;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.maps.tiled.TiledMapTileSet;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.maps.tiled.tiles.StaticTiledMapTile;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.XmlReader;

import java.io.IOException;
import java.io.StringReader;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;

/**
 * One level, loaded from a .properties file (converted from a Tiled .tmx map).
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

    /** Player spawn point in world pixels (feet position). */
    public final Vector2 playerSpawn = new Vector2();
    /** Enemy spawn centers in world pixels. */
    public final Array<Vector2> enemySpawns = new Array<>();
    final Array<Trap> traps = new Array<>();
    final Array<Saw> saws = new Array<>();
    /** Key spawn center in world pixels, or {@code null} if the map has no key. */
    public Vector2 keySpawn;             // null if the map has no key
    /** Health potion spawn center in world pixels, or {@code null} if absent. */
    public Vector2 potionSpawn;          // null if the map has no potion
    /** Speed-boost spawn center in world pixels, or {@code null} if absent. */
    public Vector2 speedBoostSpawn;      // null if the map has no speed power-up
    /** Exit trigger rectangle in world pixels, or {@code null} if absent. */
    public Rectangle exitArea;           // null if the map has no exit

    /**
     * Loads the map from a .properties file made by {@link TmxToProperties}.
     * If loading fails, the error is printed and {@link #isLoaded()} returns false.
     *
     * @param levelFile name of the level in the assets folder. "level1.tmx" and
     *                  "level1.properties" both load level1.properties.
     */
    public Maze(String levelFile) {
        String file = levelFile.endsWith(".tmx") ? levelFile.replace(".tmx", ".properties") : levelFile;
        map = new TiledMap();
        Array<Texture> textures = new Array<>();
        map.setOwnedResources(textures);

        try {
            Properties p = loadProperties(Gdx.files.internal(file).readString("UTF-8"));

            int width = intOf(p, "map.width");
            int height = intOf(p, "map.height");
            int tileW = intOf(p, "map.tilewidth");
            int tileH = intOf(p, "map.tileheight");
            if (width <= 0 || height <= 0 || tileW <= 0 || tileH <= 0) {
                throw new IllegalArgumentException("Invalid map size");
            }

            int tilesetCount = intOf(p, "tileset.count");
            if (tilesetCount <= 0) throw new IllegalArgumentException("Missing tilesets");
            for (int i = 0; i < tilesetCount; i++) {
                String k = "tileset." + i + ".";
                String source = p.getProperty(k + "source");
                if (source == null || source.isBlank()) {
                    throw new IllegalArgumentException("Missing key: " + k + "source");
                }
                loadTileset(source, intOf(p, k + "firstgid"), textures);
            }

            String layerNames = p.getProperty("layer.names");
            if (layerNames == null || layerNames.isBlank()) {
                throw new IllegalArgumentException("Missing key: layer.names");
            }
            for (String layerName : layerNames.split(",")) {
                map.getLayers().add(loadLayer(p, layerName, width, height, tileW, tileH));
            }

            renderer = new OrthogonalTiledMapRenderer(map);
            walls = (TiledMapTileLayer) map.getLayers().get("walls");
            decor = (TiledMapTileLayer) map.getLayers().get("decor");
            groundLayers = new int[]{map.getLayers().getIndex("ground")};

            if (walls == null || decor == null || groundLayers[0] < 0) {
                throw new IllegalArgumentException("Missing ground, walls or decor layer");
            }

            loadObjects(p, height * tileH);
            loaded = true;
            Gdx.app.log("Maze", "VALID map: " + file);
        } catch (IOException | RuntimeException e) {
            // Missing or broken level file: print the error, GameScreen will show a black screen.
            loaded = false;
            Gdx.app.error("Maze", "INVALID map: " + file + " (" + e.getMessage() + ")");
        }
    }

    /**
     * Parses a {@code .properties} map text while rejecting empty files,
     * malformed lines, and duplicate keys before loading into {@link Properties}.
     *
     * @param text full UTF-8 contents of the {@code .properties} file
     * @return parsed properties table
     * @throws IOException              if {@link Properties#load(java.io.Reader)} fails
     * @throws IllegalArgumentException if the file is empty, has a line without {@code =}, or repeats a key
     */
    static Properties loadProperties(String text) throws IOException {
        Set<String> seen = new HashSet<>();
        for (String raw : text.split("\\r?\\n")) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("!")) continue;
            int eq = line.indexOf('=');
            if (eq <= 0) throw new IllegalArgumentException("Bad line: " + line);
            String key = line.substring(0, eq).trim();
            if (!seen.add(key)) throw new IllegalArgumentException("Duplicate key: " + key);
        }
        if (seen.isEmpty()) throw new IllegalArgumentException("Empty map file");

        Properties p = new Properties();
        p.load(new StringReader(text));
        return p;
    }

    /**
     * Reads a required integer property.
     *
     * @param p   loaded properties table
     * @param key property key to read
     * @return parsed integer value
     * @throws IllegalArgumentException if {@code key} is missing
     * @throws NumberFormatException    if the value is not a valid integer
     */
    private static int intOf(Properties p, String key) {
        String value = p.getProperty(key);
        if (value == null) throw new IllegalArgumentException("Missing key: " + key);
        return Integer.parseInt(value.trim());
    }

    /**
     * Reads an optional float property, defaulting to {@code 0} when absent.
     *
     * @param p   loaded properties table
     * @param key property key to read
     * @return parsed float value
     * @throws NumberFormatException if the value is present but not a valid float
     */
    private static float floatOf(Properties p, String key) {
        return Float.parseFloat(p.getProperty(key, "0"));
    }

    /**
     * Reads a {@code .tsx} tileset definition, loads its sprite sheet texture,
     * registers all sliced tiles into {@code map}, and tracks the texture for disposal.
     *
     * @param source   relative path to the {@code .tsx} file in {@code assets/}
     * @param firstGid first global tile ID assigned to this tileset
     * @param textures list of owned textures disposed when the map is disposed
     */
    private void loadTileset(String source, int firstGid, Array<Texture> textures) {
        FileHandle file = Gdx.files.internal(source);
        XmlReader.Element root = new XmlReader().parse(file);
        XmlReader.Element sheet = root.getChildByName("image");
        if (sheet == null) return;

        // One big picture cut into a grid of tiles.
        Texture texture = new Texture(file.sibling(sheet.getAttribute("source")));
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        textures.add(texture);

        int tw = root.getIntAttribute("tilewidth", 0);
        int th = root.getIntAttribute("tileheight", 0);
        int margin = root.getIntAttribute("margin", 0);
        int spacing = root.getIntAttribute("spacing", 0);

        TiledMapTileSet set = new TiledMapTileSet();
        set.setName(root.getAttribute("name", ""));

        int id = firstGid;
        for (int y = margin; y + th <= texture.getHeight(); y += th + spacing) {
            for (int x = margin; x + tw <= texture.getWidth(); x += tw + spacing) {
                StaticTiledMapTile tile = new StaticTiledMapTile(new TextureRegion(texture, x, y, tw, th));
                tile.setId(id);
                set.putTile(id++, tile);
            }
        }
        map.getTileSets().addTileSet(set);
    }

    /**
     * Builds one {@link TiledMapTileLayer} from its comma-separated tile GIDs
     * and optional flip bitmasks, validating tile count and GID references.
     *
     * @param p      loaded map properties
     * @param name   layer name (for example {@code "ground"}, {@code "walls"}, {@code "decor"})
     * @param width  map width in tiles
     * @param height map height in tiles
     * @param tileW  tile width in pixels
     * @param tileH  tile height in pixels
     * @return populated tile layer
     * @throws IllegalArgumentException if data is missing, counts mismatch, or a GID is invalid
     */
    private TiledMapTileLayer loadLayer(Properties p, String name, int width, int height, int tileW, int tileH) {
        TiledMapTileLayer layer = new TiledMapTileLayer(width, height, tileW, tileH);
        layer.setName(name);

        String data = p.getProperty("layer." + name + ".data");
        if (data == null) throw new IllegalArgumentException("Missing data for layer " + name);
        String[] gids = data.split(",");
        if (gids.length != width * height) {
            throw new IllegalArgumentException("Wrong tile count in layer " + name);
        }
        String flipData = p.getProperty("layer." + name + ".flips");
        String[] flips = flipData == null ? null : flipData.split(",");
        if (flips != null && flips.length != gids.length) {
            throw new IllegalArgumentException("Wrong flip count in layer " + name);
        }

        for (int i = 0; i < gids.length; i++) {
            int gid = Integer.parseInt(gids[i]);
            if (gid < 0) throw new IllegalArgumentException("Negative gid in layer " + name);
            if (gid == 0) continue;

            TiledMapTile tile = map.getTileSets().getTile(gid);
            if (tile == null) throw new IllegalArgumentException("No tile with gid " + gid + " in layer " + name);

            TiledMapTileLayer.Cell cell = new TiledMapTileLayer.Cell();
            cell.setTile(tile);
            if (flips != null) applyFlip(cell, Integer.parseInt(flips[i]));
            // Tiled counts rows from the top, libGDX counts them from the bottom.
            layer.setCell(i % width, height - 1 - i / width, cell);
        }
        return layer;
    }

    /**
     * Applies a compact 3-bit Tiled flip/diagonal bitmask to a libGDX tile cell.
     *
     * @param cell target tile cell to configure
     * @param flip bitmask where bit 0 = horizontal, bit 1 = vertical, bit 2 = diagonal
     */
    private static void applyFlip(TiledMapTileLayer.Cell cell, int flip) {
        boolean h = (flip & 1) != 0, v = (flip & 2) != 0, d = (flip & 4) != 0;
        if (!d) {
            cell.setFlipHorizontally(h);
            cell.setFlipVertically(v);
        } else if (h && v) {
            cell.setFlipHorizontally(true);
            cell.setRotation(TiledMapTileLayer.Cell.ROTATE_270);
        } else if (h) {
            cell.setRotation(TiledMapTileLayer.Cell.ROTATE_270);
        } else if (v) {
            cell.setRotation(TiledMapTileLayer.Cell.ROTATE_90);
        } else {
            cell.setFlipVertically(true);
            cell.setRotation(TiledMapTileLayer.Cell.ROTATE_270);
        }
    }

    /**
     * Reads spawn points, pickups, hazards, and exit area from the map's object
     * entries, converting top-down Tiled coordinates to libGDX bottom-left coordinates.
     *
     * @param p              loaded map properties
     * @param mapPixelHeight total map height in pixels used to flip y-coordinates
     * @throws IllegalArgumentException if {@code object.count} is negative or {@code player_spawn}/{@code exit} is missing
     */
    private void loadObjects(Properties p, float mapPixelHeight) {
        int count = intOf(p, "object.count");
        if (count < 0) throw new IllegalArgumentException("Invalid object.count");
        boolean hasSpawn = false;
        for (int i = 0; i < count; i++) {
            String k = "object." + i + ".";
            String name = p.getProperty(k + "name", "");
            String type = p.getProperty(k + "type", "");

            float w = floatOf(p, k + "width");
            float h = floatOf(p, k + "height");
            float x = floatOf(p, k + "x");
            // In Tiled a rectangle's y is its top edge, so subtract height for libGDX's bottom-left y.
            float y = mapPixelHeight - floatOf(p, k + "y") - h;

            if ("player_spawn".equals(name)) {
                playerSpawn.set(x, y);
                hasSpawn = true;
            } else if ("enemy".equals(type)) enemySpawns.add(new Vector2(x, y));
            else if ("key".equals(type)) keySpawn = new Vector2(x, y);
            else if ("potion".equals(type)) potionSpawn = new Vector2(x, y);
            else if ("speedboost".equals(type)) speedBoostSpawn = new Vector2(x, y);
            else if ("trap".equals(type)) traps.add(new Trap(x, y, w, h));
            else if ("saw".equals(type)) saws.add(new Saw(x, y, 32));
            else if ("exit".equals(name)) exitArea = new Rectangle(x, y, w, h);
        }
        if (!hasSpawn) throw new IllegalArgumentException("Missing player_spawn");
        if (exitArea == null) throw new IllegalArgumentException("Missing exit");
    }

    /**
     * Returns whether the map file passed validation and loaded successfully.
     *
     * @return {@code true} if the map is ready to play, {@code false} if loading failed
     */
    public boolean isLoaded() {
        return loaded;
    }

    // ---------- size ----------

    /**
     * Returns the map width in tiles.
     *
     * @return number of tile columns
     */
    public int cols()          { return walls.getWidth(); }

    /**
     * Returns the map height in tiles.
     *
     * @return number of tile rows
     */
    public int rows()          { return walls.getHeight(); }

    /**
     * Returns the width of a single tile.
     *
     * @return tile width in pixels
     */
    public float tileWidth()   { return walls.getTileWidth(); }

    /**
     * Returns the height of a single tile.
     *
     * @return tile height in pixels
     */
    public float tileHeight()  { return walls.getTileHeight(); }

    /**
     * Returns the total width of the map in world pixels.
     *
     * @return map width in pixels
     */
    public float pixelWidth()  { return cols() * tileWidth(); }

    /**
     * Returns the total height of the map in world pixels.
     *
     * @return map height in pixels
     */
    public float pixelHeight() { return rows() * tileHeight(); }

    // ---------- collision ----------

    /**
     * Returns {@code true} if the rectangle stays inside the map bounds and
     * touches no wall tile. Only tiles overlapping the rectangle are inspected.
     *
     * @param x      rectangle bottom-left x-coordinate in world pixels
     * @param y      rectangle bottom-left y-coordinate in world pixels
     * @param width  rectangle width in pixels
     * @param height rectangle height in pixels
     * @return {@code true} if the area is passable, {@code false} if blocked or out of bounds
     */
    public boolean isAreaFree(float x, float y, float width, float height) {
        // Outside the map counts as a wall.
        if (x < 0 || y < 0 || x + width > pixelWidth() || y + height > pixelHeight()) {
            return false;
        }

        float tw = tileWidth();
        float th = tileHeight();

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

    /**
     * Draws the ground layer using the map's tile renderer. Must be called
     * outside {@code batch.begin()}/{@code batch.end()}.
     *
     * @param camera active world camera defining the visible region
     */
    public void renderGround(OrthographicCamera camera) {
        renderer.setView(camera);
        renderer.render(groundLayers);
    }

    /**
     * Draws one horizontal row of walls and decorations so characters can be
     * depth-sorted in front of or behind walls.
     *
     * @param batch active sprite batch
     * @param row   0-based tile row index from the bottom of the map
     */
    public void drawRow(SpriteBatch batch, int row) {
        drawLayerRow(batch, walls, row);
        drawLayerRow(batch, decor, row);
    }

    /**
     * Draws every non-empty tile in one row of a layer, preserving Tiled flips
     * and 90/180/270-degree rotations.
     *
     * @param batch active sprite batch
     * @param layer tile layer to draw from
     * @param row   0-based tile row index
     */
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

    /** Frees the map and its renderer. */
    public void dispose() {
        if (map != null) map.dispose();
        if (renderer != null) renderer.dispose();
    }
}
