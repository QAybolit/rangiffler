package io.student.rangiffler.visual;

/**
 * The failure of a screenshot test whose screenshot differs from its baseline.
 */
public final class ScreenshotMismatchError extends AssertionError {

    /**
     * Fails the test with the message that tells how the screenshot differs.
     */
    public ScreenshotMismatchError(String message) {
        super(message);
    }
}
