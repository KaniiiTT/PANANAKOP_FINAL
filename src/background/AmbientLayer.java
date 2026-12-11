package background;

import java.awt.Composite;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Random;

/**
 * A background layer made of {@link AmbientCreature}s.
 *
 * It owns a pool: an {@code ArrayList} filled once with every creature the
 * layer will ever use. Each update only the active ones move, and
 * {@link #spawn()} may wake inactive ones, so nothing is allocated or removed
 * while playing. Creatures are drawn in list order, so the order they are
 * added in is their front-to-back order.
 */
public abstract class AmbientLayer implements BackgroundLayer {
    private final ArrayList<AmbientCreature> creatures = new ArrayList<>();
    private final double secondsPerUpdate;
    private final double verticalFactor;
    private int cameraX;
    protected final Random random = new Random();

    // Initializes this object.
    protected AmbientLayer(double updatesPerSecond) {
        this(updatesPerSecond, 0.0);
    }

    /** @param verticalFactor how much the layer follows vertical movement (0 = never) */
    protected AmbientLayer(double updatesPerSecond, double verticalFactor) {
        this.secondsPerUpdate = 1.0 / updatesPerSecond;
        this.verticalFactor = Math.max(0.0, verticalFactor);
    }

    @Override
    // Returns or checks getVerticalFactor.
    public double getVerticalFactor() {
        return verticalFactor;
    }

    // Handles the add operation.
    protected final void add(AmbientCreature creature) {
        creatures.add(creature);
    }

    /** Called once per update, after the creatures moved: wake creatures up here. */
    protected abstract void spawn();

    @Override
    // Handles the update operation.
    public final void update() {
        for (AmbientCreature creature : creatures)
            if (creature.isActive())
                creature.update();
        spawn();
    }

    @Override
    // Handles the draw operation.
    public final void draw(Graphics2D g, int cameraX) {
        this.cameraX = cameraX;
        double opacity = opacity();
        if (AlphaSteps.shared().index(opacity) == 0)
            return;
        Composite original = g.getComposite();
        try {
            if (opacity < 0.99)
                g.setComposite(AlphaSteps.shared().get(opacity));
            for (AmbientCreature creature : creatures)
                creature.draw(g, cameraX);
        } finally {
            g.setComposite(original);
        }
    }

    /** How visible the whole layer is, 0..1. Layers that fade (for example at night) override this. */
    protected double opacity() {
        return 1.0;
    }

    /** Camera offset seen by the most recent draw. */
    protected final int getCameraX() {
        return cameraX;
    }

    // Performs the dt operation.
    protected final double dt() {
        return secondsPerUpdate;
    }

    /** First inactive creature of the given type in the pool, or null if all are busy. */
    protected final <T extends AmbientCreature> T findInactive(Class<T> type) {
        for (AmbientCreature creature : creatures)
            if (!creature.isActive() && type.isInstance(creature))
                return type.cast(creature);
        return null;
    }
}
