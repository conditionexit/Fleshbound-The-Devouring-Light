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

    public final Vector2 playerSpawn = new Vector2();
    public final Array<Vector2> enemySpawns = new Array<>();
    final Array<Trap> traps = new Array<>();
    final Array<Saw> saws = new Array<>();
    public Vector2 keySpawn;             // null if the map has no key
    public Vector2 potionSpawn;          // null if the map has no potion
    public Vector2 speedBoostSpawn;      // null if the map has no speed power-up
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

    private static int intOf(Properties p, String key) {
        String value = p.getProperty(key);
        if (value == null) throw new IllegalArgumentException("Missing key: " + key);
        return Integer.parseInt(value.trim());
    }

    private static float floatOf(Properties p, String key) {
        return Float.parseFloat(p.getProperty(key, "0"));
    }

    /** Reads one .tsx tileset: its picture and its grid of tiles. */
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

    /** Reads the player, enemies, items, traps, saws and exit. */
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

    public boolean isLoaded() {
        return loaded;
    }

    // ---------- size ----------

    public int cols()          { return walls.getWidth(); }
    public int rows()          { return walls.getHeight(); }
    public float tileWidth()   { return walls.getTileWidth(); }
    public float tileHeight()  { return walls.getTileHeight(); }
    public float pixelWidth()  { return cols() * tileWidth(); }
    public float pixelHeight() { return rows() * tileHeight(); }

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

    /** Frees the map and its renderer. */
    public void dispose() {
        if (map != null) map.dispose();
        if (renderer != null) renderer.dispose();
    }
}
