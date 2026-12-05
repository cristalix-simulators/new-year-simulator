package dev.jhonnik.newyear.event.race;

/**
 * The shape of the loop of rings. One of them is chosen for every race, so the track is not the same each time.
 *
 * <p>Every shape is a closed curve given by the angle: it answers with the sideways and the forward offset from the
 * middle of the loop and the height, all in the range -1..1, and the track scales them to the arena. Every one of
 * them is smooth and has no turn sharper than a sleigh can make.
 */
public enum RaceShape {

    /**
     * A plain ellipse whose edge wobbles a little.
     */
    ELLIPSE(false) {
        @Override
        double[] at(double angle, double[] phases) {
            double wobble = 0.8 + 0.12 * Math.sin(2 * angle + phases[0]) + 0.08 * Math.sin(3 * angle + phases[1]);
            return new double[]{Math.cos(angle) * wobble, Math.sin(angle) * wobble, Math.sin(2 * angle + phases[2])};
        }
    },
    /**
     * A square with round corners: long straights and four turns.
     */
    ROUNDED_SQUARE(false) {
        @Override
        double[] at(double angle, double[] phases) {
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            return new double[]{Math.signum(cos) * Math.sqrt(Math.abs(cos)) * 0.85,
                    Math.signum(sin) * Math.sqrt(Math.abs(sin)) * 0.85, Math.sin(2 * angle + phases[2])};
        }
    },
    /**
     * A figure eight: the way crosses itself in the middle, one pass above the other.
     */
    FIGURE_EIGHT(true) {
        @Override
        double[] at(double angle, double[] phases) {
            return new double[]{Math.cos(angle) * 0.9, Math.sin(2 * angle) * 0.9, Math.sin(angle)};
        }
    },
    /**
     * A clover with three lobes: three wide turns one after the other.
     */
    TREFOIL(false) {
        @Override
        double[] at(double angle, double[] phases) {
            double radius = 0.72 + 0.25 * Math.cos(3 * angle + phases[0]);
            return new double[]{Math.cos(angle) * radius, Math.sin(angle) * radius, Math.sin(3 * angle + phases[1])};
        }
    },
    /**
     * A circle with big hills: the way goes up and down three times.
     */
    ROLLER_COASTER(true) {
        @Override
        double[] at(double angle, double[] phases) {
            return new double[]{Math.cos(angle) * 0.9, Math.sin(angle) * 0.9, Math.sin(3 * angle + phases[2])};
        }
    };

    private final boolean fullWave;

    RaceShape(boolean fullWave) {
        this.fullWave = fullWave;
    }

    /**
     * Whether the shape uses all the height of the flight area, because it needs it: the figure eight must cross over
     * itself, the roller coaster is made of the hills.
     */
    boolean isFullWave() {
        return fullWave;
    }

    /**
     * @param angle  where on the curve, in radians, a whole turn is 2 pi
     * @param phases three random shifts, they make the same shape different every time
     * @return sideways, forward and up, each from -1 to 1
     */
    abstract double[] at(double angle, double[] phases);

}
