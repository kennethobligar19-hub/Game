package game.world;

import game.entity.Drawable;
import game.entity.Remnant;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.function.Predicate;
import javax.imageio.ImageIO;

/**
 * ABSTRACTION: Room defines what every room can do; subclasses fill in the details.
 * ENCAPSULATION: the lists are private; outside code asks questions (isBlocked, doorTouching).
 * COMPOSITION: a Room HAS walls (Rectangles) and HAS Doors.
 * DSA: ArrayList of solids (linear scan) and ArrayList of doors (the room's graph edges).
 */
public abstract class Room implements Drawable {
    private final String id;
    private final String name;
    private final BufferedImage art;
    private final List<Rectangle> solids = new ArrayList<>();
    private final List<Door> doors = new ArrayList<>();
    // PUZZLES: spots on objects already drawn in the art that the player can press E on (see Hotspot)
    private final List<Hotspot> hotspots = new ArrayList<>();
    // DEPTH SORTING: standing objects cut out of the art (x, y, w, h, baseY). Drawn again over the player when the player is behind them.
    // PROPS: small sprites (res/items/) drawn on top of furniture, always there (the vessels on the kitchen table)
    private final List<Object[]> props = new ArrayList<>();
    private BufferedImage over;
    private final List<int[]> occluders = new ArrayList<>();
    // TEMPORARY SOLIDS: things that land in the room during play (the furniture that falls in the chase). Cleared with clearTempSolids.
    private final List<Rectangle> tempSolids = new ArrayList<>();
    // REMNANTS: faint memories of the parents standing / sitting / sleeping in the room (decoration; not solid). Kept sorted by their sort line.
    private final List<Remnant> remnants = new ArrayList<>();

    protected Room(String id, String name, String imageFile) {
        this.id = id;
        this.name = name;
        try {
            this.art = ImageIO.read(new File("res/" + imageFile));
        } catch (IOException e) {
            throw new RuntimeException("Missing room art: res/" + imageFile, e);
        }
        loadOccluders(imageFile.replace(".png", ""));
    }

    private void loadOccluders(String stem) {
        try {
            File png = new File("res/" + stem + "_over.png"), txt = new File("res/" + stem + "_over.txt");
            if (!png.exists() || !txt.exists()) return;
            over = ImageIO.read(png);
            for (String line : Files.readAllLines(txt.toPath())) {
                if (line.isBlank()) continue;
                String[] p = line.trim().split(" ");
                int x = Integer.parseInt(p[0]), y = Integer.parseInt(p[1]), w = Integer.parseInt(p[2]), h = Integer.parseInt(p[3]), base = Integer.parseInt(p[4]);
                // "always on top" objects (base 9999: the sink window, the shower curtain) used to be harmless because the player was a small
                // box. The player sprite is 32 px tall, so its head reaches up into them and they covered it even when the player stood in
                // front. They now count as standing at their own bottom edge, like every other object.
                if (base >= 9999) base = y + h;
                occluders.add(new int[]{x, y, w, h, base});
            }
            occluders.sort(Comparator.comparingInt(o -> o[4]));   // back to front
        } catch (IOException e) { over = null; occluders.clear(); }
    }

    /** Each room adds its own walls, furniture collision and doors. */
    public abstract void setup();

    /** POLYMORPHISM: every room describes itself differently. */
    public abstract String describe();

    protected void addSolid(int x, int y, int w, int h) { solids.add(new Rectangle(x, y, w, h)); }
    /** Many solids at once: each row is {x, y, w, h}. */
    protected void addSolids(int[][] rects) { for (int[] r : rects) addSolid(r[0], r[1], r[2], r[3]); }
    protected void addDoor(Door d) { doors.add(d); }

    /** A door that appears during play (the door that was never there, the door to the last room). */
    public void addDoorNow(Door d) { if (!doors.contains(d)) doors.add(d); }
    public void removeDoor(Door d) { doors.remove(d); }

    /** Something that landed in the room is now in the way. */
    public void addTempSolid(Rectangle r) { tempSolids.add(new Rectangle(r)); }
    public void clearTempSolids() { tempSolids.clear(); }

    /** Every standing object of the depth layer (res/..._over.txt) gets a solid at its foot, `depth` px deep (the boss room's furniture). */
    protected void addSolidsFromOccluders(int depth) {
        for (int[] o : occluders) {
            int d = Math.min(depth, o[3]);
            addSolid(o[0] + 2, o[4] - d, o[2] - 4, d);
        }
    }
    protected void addHotspot(Hotspot h) { hotspots.add(h); }
    /** A faint memory of a parent (see Remnant). Back to front by sort line, so furniture in front of one hides it correctly. */
    protected void addRemnant(Remnant r) {
        remnants.add(r);
        Collections.sort(remnants);                       // Remnant is Comparable: back to front by sort line
    }
    /** The MC walks around in this room: any remnant he comes near begins to vanish, and the gone ones are dropped for good. */
    public void updateRemnants(Rectangle player) {
        for (Remnant r : remnants) r.approach(player);
        dropGoneRemnants();
    }
    /** Every remnant in this room starts to vanish (the 3rd fragment). */
    public int remnantCount() { return remnants.size(); }
    public void dismissRemnants() { for (Remnant r : remnants) r.vanish(); }
    private void dropGoneRemnants() { remnants.removeIf(Remnant::isGone); }
        protected void addProp(String sprite, int x, int y) { props.add(new Object[]{sprite, x, y}); }
    /** The props as {sprite key, x, y}. */
    public List<Object[]> getProps() { return new ArrayList<>(props); }

    public String getId() { return id; }
    public String getName() { return name; }
    public int getWidth() { return art.getWidth(); }
    public int getHeight() { return art.getHeight(); }
    public List<Door> getDoors() { return new ArrayList<>(doors); }
    public List<Hotspot> getHotspots() { return new ArrayList<>(hotspots); }

    /** The hotspot the player is close enough to use (the nearest one if several), or null. */
    public Hotspot hotspotNear(Rectangle player) { return hotspotNear(player, h -> true); }

    /** Same, but only among the hotspots `usable` accepts (a pickup that has not appeared yet, or was taken, is skipped). */
    public Hotspot hotspotNear(Rectangle player, Predicate<Hotspot> usable) {
        Hotspot best = null;
        for (Hotspot h : hotspots) if (usable.test(h) && h.near(player) && (best == null || h.distanceTo(player) < best.distanceTo(player))) best = h;
        return best;
    }

    /** A LOCKED door the player is standing next to, or null (a locked door is a solid wall until it is unlocked). */
    public Door lockedDoorNear(Rectangle player) {
        Rectangle wide = new Rectangle(player.x - 6, player.y - 6, player.width + 12, player.height + 12);
        for (Door d : doors) if (d.isLocked() && d.getBounds().intersects(wide)) return d;
        return null;
    }

    public boolean isBlocked(Rectangle r) {
        if (r.x < 0 || r.y < 0 || r.x + r.width > getWidth() || r.y + r.height > getHeight()) return true;
        for (Rectangle s : solids) if (s.intersects(r)) return true;
        for (Rectangle s : tempSolids) if (s.intersects(r)) return true;
        for (Door d : doors) if (d.isLocked() && d.getBounds().intersects(r)) return true;
        return false;
    }

    public Door doorTouching(Rectangle r) {
        for (Door d : doors) if (d.getBounds().intersects(r)) return d;
        return null;
    }

    public Door doorTo(String roomId) {
        for (Door d : doors) if (d.getTargetRoomId().equals(roomId)) return d;
        return null;
    }

    /**
     * DSA: breadth-first search over the floor, in 2 px steps (one player step), for a 10x10 box.
     * Returns the positions to walk through from (fromX, fromY) to (toX, toY), or an empty list if there is no way.
     * Used by the prologue so the MC can walk to the place he collapses from anywhere in the room, around the furniture.
     */
    public List<int[]> findPath(int fromX, int fromY, int toX, int toY) {
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        HashMap<Integer, int[]> cameFrom = new HashMap<>();   // position key -> the position before it
        queue.add(new int[]{fromX, fromY});
        cameFrom.put(fromX * 1000 + fromY, null);
        int[] end = null;
        while (!queue.isEmpty()) {
            int[] p = queue.poll();
            if (Math.abs(p[0] - toX) <= 1 && Math.abs(p[1] - toY) <= 1) { end = p; break; }
            int[][] steps = {{2, 0}, {-2, 0}, {0, 2}, {0, -2}};
            for (int[] s : steps) {
                int nx = p[0] + s[0], ny = p[1] + s[1];
                if (cameFrom.containsKey(nx * 1000 + ny)) continue;
                if (isBlocked(new Rectangle(nx, ny, 10, 10))) continue;
                cameFrom.put(nx * 1000 + ny, p);
                queue.add(new int[]{nx, ny});
            }
        }
        LinkedList<int[]> path = new LinkedList<>();
        for (int[] at = end; at != null; at = cameFrom.get(at[0] * 1000 + at[1])) path.addFirst(at);
        if (!path.isEmpty()) path.removeFirst();    // the first one is where the player already stands
        return path;
    }

    @Override
    public void draw(Graphics2D g) {
        g.drawImage(art, 0, 0, null);
        for (Door d : doors) d.draw(g);                  // POLYMORPHISM: most doors draw nothing; a ShadowDoor paints its shadow over the doorway
    }

    /**
     * Draw the remnants of the parents, painter's algorithm against the player: a remnant whose sort line is above the player's feet is
     * BEHIND him (inFront = false: call right after draw(), before the player); one whose sort line is below his feet is IN FRONT of him
     * (inFront = true: call after the player AND after drawFront(feetY)). Doing the second kind last matters: drawFront(feetY) repaints
     * the furniture standing in front of the player, and that furniture (the bed, the father's chair) must not cover a parent who lies or
     * sits on it. Each remnant is followed by the furniture in front of its own sort line (the table over the father's lap, the sofa over
     * the couple), which is how they end up sitting AT the table and ON the sofa.
     */
    public void drawRemnants(Graphics2D g, int feetY, boolean inFront) {
        dropGoneRemnants();
        for (Remnant r : remnants) {
            if ((r.getSortBase() > feetY) != inFront) continue;
            r.draw(g);
            drawFront(g, r.getSortBase());
        }
    }

    /** Draw the objects that stand IN FRONT of the player (their base line is below the player's feet). Call after the player. */
    public void drawFront(Graphics2D g, int feetY) {
        if (over == null) return;
        for (int[] o : occluders) {
            if (o[4] > feetY) g.drawImage(over, o[0], o[1], o[0] + o[2], o[1] + o[3], o[0], o[1], o[0] + o[2], o[1] + o[3], null);
        }
    }
}
