package io.student.rangiffler.visual;

/**
 * The failure of a screenshot test whose screenshot differs from its baseline; it keeps the difference, so the report can show it.
 */
public final class ScreenshotMismatchError extends AssertionError {

    private final ScreenshotDiff difference;

    /**
     * Fails the test with the message that tells how the screenshot differs and with the images that did not match.
     */
    public ScreenshotMismatchError(String message, ScreenshotDiff difference) {
        super(message);
        this.difference = difference;
    }

    public ScreenshotDiff difference() {
        return difference;
    }
}
