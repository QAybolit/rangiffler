package io.student.rangiffler.visual;

import com.github.romankh3.image.comparison.ImageComparison;
import com.github.romankh3.image.comparison.model.ImageComparisonResult;
import io.qameta.allure.Allure;
import io.qameta.allure.AttachmentOptions;
import io.qameta.allure.Step;
import io.student.rangiffler.config.TestConfig;
import org.opentest4j.TestAbortedException;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Optional;

/**
 * Compares screenshots with the baselines of a {@link BaselineStore} pixel by pixel, allowing the given percent of the pixels to differ, and in the update mode writes the baselines instead of failing.
 */
public final class ScreenshotAssertions {

    private final BaselineStore store;
    private final double tolerance;
    private final boolean update;

    /**
     * Takes the baselines from the given store and compares without any tolerance.
     */
    public ScreenshotAssertions(BaselineStore store) {
        this(store, 0.0);
    }

    /**
     * Takes the baselines from the given store and accepts a screenshot of the same size in which no more than {@code tolerance} percent of the pixels differ, from 0 to 100; it updates the baselines when {@code rfr.updateScreenshots} is true.
     */
    public ScreenshotAssertions(BaselineStore store, double tolerance) {
        this(store, tolerance, TestConfig.updateScreenshots());
    }

    /**
     * Takes the baselines from the given store like the constructor of two arguments and, when {@code update} is true, writes a missing or differing baseline and skips the test.
     */
    public ScreenshotAssertions(BaselineStore store, double tolerance, boolean update) {
        if (!(tolerance >= 0.0 && tolerance <= 100.0)) {
            throw new IllegalArgumentException("The screenshot tolerance must be from 0 to 100 percent, got " + tolerance);
        }
        this.store = store;
        this.tolerance = tolerance;
        this.update = update;
    }

    /**
     * Passes when the PNG screenshot matches its baseline within the tolerance; otherwise, outside the update mode, aborts the test when there is no baseline and fails it with the images when they differ, while in the update mode it writes the screenshot as the baseline and skips the test.
     */
    @Step("Check that the screenshot matches the baseline {name}")
    public void assertMatches(String name, byte[] screenshot) {
        Optional<byte[]> baseline = store.read(name);
        if (baseline.isEmpty()) {
            if (update) {
                store.write(name, screenshot);
                throw new TestAbortedException("The baseline '" + name + "' did not exist and was written to " + store + ", review it and run the test again");
            }
            attach("actual", screenshot);
            throw new MissingBaselineException("There is no baseline '" + name + "' in " + store);
        }
        difference(name, baseline.get(), screenshot).ifPresent(error -> {
            if (update) {
                store.write(name, screenshot);
                throw new TestAbortedException("The baseline '" + name + "' differed from the screenshot (" + error.getMessage() + ") and was updated in " + store + ", review it and run the test again");
            }
            throw error;
        });
    }

    private Optional<ScreenshotMismatchError> difference(String name, byte[] baseline, byte[] screenshot) {
        BufferedImage expected = image(name, baseline);
        BufferedImage actual = image(name, screenshot);
        ImageComparisonResult result = new ImageComparison(expected, actual)
                .setPixelToleranceLevel(0.0)
                .setAllowingPercentOfDifferentPixels(tolerance)
                .compareImages();
        return switch (result.getImageComparisonState()) {
            case MATCH -> Optional.empty();
            case SIZE_MISMATCH -> Optional.of(new ScreenshotMismatchError(
                    "The screenshot '" + name + "' is " + actual.getWidth() + "x" + actual.getHeight()
                            + " pixels, but its baseline is " + expected.getWidth() + "x" + expected.getHeight(),
                    new ScreenshotDiff(name, baseline, screenshot, new byte[0])
            ));
            case MISMATCH -> Optional.of(new ScreenshotMismatchError(
                    "The screenshot '" + name + "' differs from its baseline, difference " + result.getDifferencePercent() + "%",
                    new ScreenshotDiff(name, baseline, screenshot, png(name, result.getResult()))
            ));
        };
    }

    private static void attach(String title, byte[] png) {
        Allure.attachment(title, "image/png", new ByteArrayInputStream(png), AttachmentOptions.withFileExtension(".png"));
    }

    /**
     * Decodes the bytes, failing as an infrastructure error and not as a difference when they are not an image.
     */
    private static BufferedImage image(String name, byte[] bytes) {
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image == null) {
                throw new IllegalStateException("Cannot read the screenshot '" + name + "' as an image");
            }
            return image;
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read the screenshot '" + name + "' as an image", e);
        }
    }

    private static byte[] png(String name, BufferedImage image) {
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", bytes);
            return bytes.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot encode the difference of the screenshot '" + name + "'", e);
        }
    }
}
