package de.mts.syscore.core.api;

import java.util.Objects;

/**
 * Immutable integer position on the block grid.
 *
 * <p>Records provide value based {@code equals}/{@code hashCode}, which makes this type safe to use
 * as a key in hash based collections such as the topology graph.</p>
 *
 * @param x grid x coordinate
 * @param y grid y coordinate
 * @param z grid z coordinate
 */
public record NodePos(int x, int y, int z) {

    /**
     * Returns the position one block further into the given direction.
     *
     * @param dir direction to step into, must not be {@code null}
     * @return a new position, never {@code null}
     */
    public NodePos offset(DirectionAxis dir) {
        Objects.requireNonNull(dir, "dir");
        return new NodePos(x + dir.dx(), y + dir.dy(), z + dir.dz());
    }

    /**
     * Returns the Manhattan (taxi cab) distance to another position.
     *
     * @param other other position, must not be {@code null}
     * @return non-negative distance in blocks
     */
    public int manhattanDistance(NodePos other) {
        Objects.requireNonNull(other, "other");
        return Math.abs(x - other.x) + Math.abs(y - other.y) + Math.abs(z - other.z);
    }
}
