package fr.traqueur.morebees.api.models;

import fr.traqueur.structura.annotations.defaults.DefaultDouble;
import fr.traqueur.structura.api.Loadable;

/**
 * How the item of an upgrade is shown on the front of its hive. The offsets are in blocks, from the centre of the front
 * and as seen by a player who looks at it, so they do not depend on where the hive faces.
 *
 * @param scale   the size: with 1, a model of 16 pixels is as large as the hive
 * @param offsetX how far to the right, or to the left if it is negative
 * @param offsetY how far up, or down if it is negative
 */
public record UpgradeDisplay(@DefaultDouble(0.3) double scale,
                             @DefaultDouble(0.15) double offsetX,
                             @DefaultDouble(0.15) double offsetY) implements Loadable {

    /** A small icon in the top right corner. */
    public static final UpgradeDisplay DEFAULT = new UpgradeDisplay(0.3, 0.15, 0.15);

    /**
     * Checks the values.
     *
     * @throws IllegalArgumentException if the scale is not above 0, or if a value is not a finite number
     */
    public UpgradeDisplay {
        if (!Double.isFinite(scale) || scale <= 0) {
            throw new IllegalArgumentException("Scale must be above 0.");
        }
        if (!Double.isFinite(offsetX) || !Double.isFinite(offsetY)) {
            throw new IllegalArgumentException("Offsets must be numbers.");
        }
    }
}
