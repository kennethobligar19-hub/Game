package game.world;

/** Which wall a door is on. Enums keep the options fixed and safe. */
public enum Direction {
    NORTH, SOUTH, EAST, WEST;

    /** Which row of a walk sheet shows this facing: down, left, right, up. */
    public int row() { return this == SOUTH ? 0 : this == WEST ? 1 : this == EAST ? 2 : 3; }

    public Direction opposite() {
        switch (this) {
            case NORTH: return SOUTH;
            case SOUTH: return NORTH;
            case EAST:  return WEST;
            default:    return EAST;
        }
    }
}
