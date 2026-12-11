package dev.artur.ui;

/**
 * Flexible or fixed-size empty space used inside layout containers.
 */
public class Spacer extends UiNode {

    /**
     * Creates a flexible spacer that grows to fill available space.
     */
    public Spacer() {
        setConstraints(UiConstraints.create().sizeGrow());
    }

    /**
     * Creates a fixed-size spacer.
     */
    public Spacer(float width, float height) {
        setConstraints(UiConstraints.create().size(width, height));
    }

    @Override
    protected boolean isInteractive() {
        return false;
    }
}
