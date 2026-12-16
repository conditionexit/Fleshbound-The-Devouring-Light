package entities;

import java.io.*;
import java.util.*;

public class LevelData {
    public static class Obj { public String name, type; public float x, y, w, h; }

    public int width, height, tileW, tileH;
    public final Map<String, int[]> layers = new LinkedHashMap<>();
    public final Map<String, Boolean> solidLayer = new HashMap<>();
    public final List<Obj> objects = new ArrayList<>();

    public static LevelData load(InputStream in) throws IOException {
        Properties p = new Properties();
        try (Reader r = new InputStreamReader(in, "UTF-8")) { p.load(r); }

        LevelData d = new LevelData();
        d.width = Integer.parseInt(p.getProperty("map.width"));
        d.height = Integer.parseInt(p.getProperty("map.height"));
        d.tileW = Integer.parseInt(p.getProperty("map.tilewidth"));
        d.tileH = Integer.parseInt(p.getProperty("map.tileheight"));

        for (String name : p.getProperty("layer.names").split(",")) {
            int[] data = Arrays.stream(p.getProperty("layer." + name + ".data").split(","))
                .mapToInt(Integer::parseInt).toArray();
            d.layers.put(name, data);
            d.solidLayer.put(name, Boolean.parseBoolean(p.getProperty("layer." + name + ".solid", "false")));
        }

        int n = Integer.parseInt(p.getProperty("object.count"));
        for (int i = 0; i < n; i++) {
            String k = "object." + i + ".";
            Obj o = new Obj();
            o.name = p.getProperty(k + "name", "");
            o.type = p.getProperty(k + "type", "");
            o.x = Float.parseFloat(p.getProperty(k + "x", "0"));
            o.y = Float.parseFloat(p.getProperty(k + "y", "0"));
            o.w = Float.parseFloat(p.getProperty(k + "width", "0"));
            o.h = Float.parseFloat(p.getProperty(k + "height", "0"));
            d.objects.add(o);
        }
        return d;
    }

    /** GID at tile coords (0 = empty). Row 0 is the TOP row, like in Tiled. */
    public int tile(String layer, int tx, int ty) {
        if (tx < 0 || ty < 0 || tx >= width || ty >= height) return 0;
        return layers.get(layer)[ty * width + tx];
    }

    public boolean isSolid(int tx, int ty) {
        for (Map.Entry<String, Boolean> e : solidLayer.entrySet())
            if (e.getValue() && tile(e.getKey(), tx, ty) != 0) return true;
        return false;
    }

    // ---- temporary check, delete later ----
    public static void main(String[] args) throws Exception {
        LevelData d = load(new FileInputStream(
            "/home/admin_test/Downloads/2dgame/No-Vacancy/assets/level1.properties"));
        System.out.println(d.width + "x" + d.height + ", tile " + d.tileW + "px");
        d.layers.forEach((n, a) -> System.out.println(
            n + ": " + a.length + " cells, non-empty = " + Arrays.stream(a).filter(v -> v != 0).count()));

        Map<String, Integer> counts = new TreeMap<>();
        for (Obj o : d.objects) counts.merge(o.type.isEmpty() ? o.name : o.type, 1, Integer::sum);
        System.out.println(counts);

        for (int y = 0; y < d.height; y++) {          // ASCII map: # = solid
            StringBuilder sb = new StringBuilder();
            for (int x = 0; x < d.width; x++) sb.append(d.isSolid(x, y) ? '#' : '.');
            System.out.println(sb);
        }
    }
}
