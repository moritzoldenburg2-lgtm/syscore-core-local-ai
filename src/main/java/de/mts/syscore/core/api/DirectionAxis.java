package de.mts.syscore.core.api;

/**
 * The six axis aligned directions of the block grid.
 *
 * <p>Pure Java contract, free of any game or modding framework types.</p>
 */
public enum DirectionAxis {

    NORTH(0, 0, -1),
    SOUTH(0, 0, 1),
    WEST(-1, 0, 0),
    EAST(1, 0, 0),
    DOWN(0, -1, 0),
    UP(0, 1, 0);

    public final int dx;
    public final int dy;
    public final int dz;

    DirectionAxis(int dx, int dy, int dz) {
        this.dx = dx;
        this.dy = dy;
        this.dz = dz;
    }

    /** X offset applied when stepping one block into this direction. */
    public int dx() {
        return dx;
    }

    /** Y offset applied when stepping one block into this direction. */
    public int dy() {
        return dy;
    }

    /** Z offset applied when stepping one block into this direction. */
    public int dz() {
        return dz;
    }

    /** X offset applied when stepping one block into this direction. */
    public int getDx() {
        return dx;
    }

    /** Y offset applied when stepping one block into this direction. */
    public int getDy() {
        return dy;
    }

    /** Z offset applied when stepping one block into this direction. */
    public int getDz() {
        return dz;
    }

    /**
     * Returns the direction pointing back towards the origin block.
     *
     * @return the opposite direction, never {@code null}
     */
    public DirectionAxis opposite() {
        return switch (this) {
            case NORTH -> SOUTH;
            case SOUTH -> NORTH;
            case WEST -> EAST;
            case EAST -> WEST;
            case DOWN -> UP;
            case UP -> DOWN;
        };
    }
}
