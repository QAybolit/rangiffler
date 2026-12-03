package io.student.rangiffler.visual;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Checks that {@link ScreenshotAssertions} passes, fails or aborts depending on the baseline, using small generated images.
 */
@DisplayName("ScreenshotAssertions compares a screenshot with its baseline")
class ScreenshotAssertionsTest {

    @Test
    @DisplayName("Passes a screenshot equal to its baseline")
    void shouldPassEqualScreenshot(@TempDir Path dir) {
        BaselineStore store = new BaselineStore(dir);
        store.write("same", image(23, 17, 0x336699));
        assertDoesNotThrow(() -> new ScreenshotAssertions(store).assertMatches("same", image(23, 17, 0x336699)), "An equal screenshot was not accepted");
    }

    @Test
    @DisplayName("Aborts when there is no baseline and names it with its directory")
    void shouldAbortWithoutBaseline(@TempDir Path dir) {
        assertEquals(
                "There is no baseline 'absent' in " + dir.toAbsolutePath(),
                assertThrows(
                        MissingBaselineException.class,
                        () -> new ScreenshotAssertions(new BaselineStore(dir)).assertMatches("absent", image(5, 7, 0x101010))
                ).getMessage(),
                "The abort did not name the baseline and its directory"
        );
    }

    @Test
    @DisplayName("Does not create a missing baseline")
    void shouldNotCreateBaseline(@TempDir Path dir) {
        BaselineStore store = new BaselineStore(dir);
        assertThrows(MissingBaselineException.class, () -> new ScreenshotAssertions(store).assertMatches("new", image(4, 4, 0)));
        assertEquals(Optional.empty(), store.read("new"), "A baseline was created without being asked");
    }

    @Test
    @DisplayName("Fails a screenshot that differs in one pixel by one shade")
    void shouldFailOnSmallestDifference(@TempDir Path dir) {
        BaselineStore store = new BaselineStore(dir);
        store.write("pixel", image(31, 19, 0x404040));
        assertThrows(
                ScreenshotMismatchError.class,
                () -> new ScreenshotAssertions(store).assertMatches("pixel", image(31, 19, 0x404040, 0x404041)),
                "A difference of one pixel was accepted"
        );
    }

    @Test
    @DisplayName("Passes a difference within the tolerance")
    void shouldPassDifferenceWithinTolerance(@TempDir Path dir) {
        BaselineStore store = new BaselineStore(dir);
        store.write("shade", image(20, 10, 0x404040));
        assertDoesNotThrow(
                () -> new ScreenshotAssertions(store, 0.7).assertMatches("shade", image(20, 10, 0x404040, 0xE0E0E0)),
                "A difference within the tolerance was not accepted"
        );
    }

    @Test
    @DisplayName("Fails a difference beyond the tolerance")
    void shouldFailDifferenceBeyondTolerance(@TempDir Path dir) {
        BaselineStore store = new BaselineStore(dir);
        store.write("glare", image(20, 10, 0x202020));
        assertThrows(
                ScreenshotMismatchError.class,
                () -> new ScreenshotAssertions(store, 0.3).assertMatches("glare", image(20, 10, 0x202020, 0xE0E0E0)),
                "A difference beyond the tolerance was accepted"
        );
    }

    @ParameterizedTest
    @ValueSource(doubles = {-0.01, 100.5, Double.NaN})
    @DisplayName("Rejects a tolerance outside of its range")
    void shouldRejectToleranceOutsideRange(double tolerance, @TempDir Path dir) {
        assertThrows(IllegalArgumentException.class, () -> new ScreenshotAssertions(new BaselineStore(dir), tolerance), "A wrong tolerance was accepted");
    }

    @Test
    @DisplayName("Names both sizes when the sizes differ")
    void shouldNameSizesWhenTheyDiffer(@TempDir Path dir) {
        BaselineStore store = new BaselineStore(dir);
        store.write("size", image(13, 11, 0x777777));
        assertEquals(
                "The screenshot 'size' is 14x9 pixels, but its baseline is 13x11",
                assertThrows(ScreenshotMismatchError.class, () -> new ScreenshotAssertions(store).assertMatches("size", image(14, 9, 0x777777))).getMessage(),
                "The failure did not name both sizes"
        );
    }

    @Test
    @DisplayName("Names the baseline when the screenshot is not an image")
    void shouldNameBaselineWhenScreenshotIsNotImage(@TempDir Path dir) {
        BaselineStore store = new BaselineStore(dir);
        store.write("garbage", image(3, 3, 0));
        assertEquals(
                "Cannot read the screenshot 'garbage' as an image",
                assertThrows(IllegalStateException.class, () -> new ScreenshotAssertions(store).assertMatches("garbage", new byte[]{1, 2, 3})).getMessage(),
                "Bytes that are not an image were not reported"
        );
    }

    private static byte[] image(int width, int height, int color) {
        return image(width, height, color, color);
    }

    private static byte[] image(int width, int height, int color, int center) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                image.setRGB(x, y, color);
            }
        }
        image.setRGB(width / 2, height / 2, center);
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", bytes);
            return bytes.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot make a test image", e);
        }
    }
}
