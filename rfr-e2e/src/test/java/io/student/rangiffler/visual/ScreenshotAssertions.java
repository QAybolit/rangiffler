package io.student.rangiffler.visual;

import com.github.romankh3.image.comparison.ImageComparison;
import com.github.romankh3.image.comparison.model.ImageComparisonResult;
import io.qameta.allure.Allure;
import io.qameta.allure.AttachmentOptions;
import io.qameta.allure.Step;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Optional;

/**
 * Compares screenshots with the baselines of a {@link BaselineStore} pixel by pixel, allowing the given percent of the pixels to differ.
 */
public final class ScreenshotAssertions {

    private final BaselineStore store;
    private final double tolerance;

    /**
     * Takes the baselines from the given store and compares without any tolerance.
     */
    public ScreenshotAssertions(BaselineStore store) {
        this(store, 0.0);
    }

    /**
     * Takes the baselines from the given store and accepts a screenshot of the same size in which no more than {@code tolerance} percent of the pixels differ, from 0 to 100.
     */
    public ScreenshotAssertions(BaselineStore store, double tolerance) {
        if (!(tolerance >= 0.0 && tolerance <= 100.0)) {
            throw new IllegalArgumentException("The screenshot tolerance must be from 0 to 100 percent, got " + tolerance);
        }
        this.store = store;
        this.tolerance = tolerance;
    }

    /**
     * Passes when the PNG screenshot matches its baseline within the tolerance, aborts the test when there is no baseline and fails it when they differ, attaching the images to the report.
     */
    @Step("Check that the screenshot matches the baseline {name}")
    public void assertMatches(String name, byte[] screenshot) {
        Optional<byte[]> baseline = store.read(name);
        if (baseline.isEmpty()) {
            attach("actual", screenshot);
            throw new MissingBaselineException("There is no baseline '" + name + "' in " + store);
        }
        BufferedImage expected = image(name, baseline.get());
        BufferedImage actual = image(name, screenshot);
        ImageComparisonResult result = new ImageComparison(expected, actual)
                .setPixelToleranceLevel(0.0)
                .setAllowingPercentOfDifferentPixels(tolerance)
                .compareImages();
        switch (result.getImageComparisonState()) {
            case MATCH -> {
            }
            case SIZE_MISMATCH -> {
                attach("expected", baseline.get());
                attach("actual", screenshot);
                throw new ScreenshotMismatchError(
                        "The screenshot '" + name + "' is " + actual.getWidth() + "x" + actual.getHeight()
                                + " pixels, but its baseline is " + expected.getWidth() + "x" + expected.getHeight()
                );
            }
            case MISMATCH -> {
                attach("expected", baseline.get());
                attach("actual", screenshot);
                attach("diff", png(name, result.getResult()));
                throw new ScreenshotMismatchError(
                        "The screenshot '" + name + "' differs from its baseline, difference " + result.getDifferencePercent() + "%"
                );
            }
        }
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
