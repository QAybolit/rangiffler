package io.student.rangiffler.visual;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.opentest4j.TestAbortedException;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
        assertDoesNotThrow(() -> new ScreenshotAssertions(store, 0.0, false).assertMatches("same", image(23, 17, 0x336699)), "An equal screenshot was not accepted");
    }

    @Test
    @DisplayName("Aborts when there is no baseline and names it with its directory")
    void shouldAbortWithoutBaseline(@TempDir Path dir) {
        assertEquals(
                "There is no baseline 'absent' in " + dir.toAbsolutePath(),
                assertThrows(
                        MissingBaselineException.class,
                        () -> new ScreenshotAssertions(new BaselineStore(dir), 0.0, false).assertMatches("absent", image(5, 7, 0x101010))
                ).getMessage(),
                "The abort did not name the baseline and its directory"
        );
    }

    @Test
    @DisplayName("Does not create a missing baseline")
    void shouldNotCreateBaseline(@TempDir Path dir) {
        BaselineStore store = new BaselineStore(dir);
        assertThrows(MissingBaselineException.class, () -> new ScreenshotAssertions(store, 0.0, false).assertMatches("new", image(4, 4, 0)));
        assertEquals(Optional.empty(), store.read("new"), "A baseline was created without being asked");
    }

    @Test
    @DisplayName("Fails a screenshot that differs in one pixel by one shade")
    void shouldFailOnSmallestDifference(@TempDir Path dir) {
        BaselineStore store = new BaselineStore(dir);
        store.write("pixel", image(31, 19, 0x404040));
        assertThrows(
                ScreenshotMismatchError.class,
                () -> new ScreenshotAssertions(store, 0.0, false).assertMatches("pixel", image(31, 19, 0x404040, 0x404041)),
                "A difference of one pixel was accepted"
        );
    }

    @Test
    @DisplayName("Passes a difference within the tolerance")
    void shouldPassDifferenceWithinTolerance(@TempDir Path dir) {
        BaselineStore store = new BaselineStore(dir);
        store.write("shade", image(20, 10, 0x404040));
        assertDoesNotThrow(
                () -> new ScreenshotAssertions(store, 0.7, false).assertMatches("shade", image(20, 10, 0x404040, 0xE0E0E0)),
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
                () -> new ScreenshotAssertions(store, 0.3, false).assertMatches("glare", image(20, 10, 0x202020, 0xE0E0E0)),
                "A difference beyond the tolerance was accepted"
        );
    }

    @ParameterizedTest
    @ValueSource(doubles = {-0.01, 100.5, Double.NaN})
    @DisplayName("Rejects a tolerance outside of its range")
    void shouldRejectToleranceOutsideRange(double tolerance, @TempDir Path dir) {
        assertThrows(IllegalArgumentException.class, () -> new ScreenshotAssertions(new BaselineStore(dir), tolerance, false), "A wrong tolerance was accepted");
    }

    @Test
    @DisplayName("Names both sizes when the sizes differ")
    void shouldNameSizesWhenTheyDiffer(@TempDir Path dir) {
        BaselineStore store = new BaselineStore(dir);
        store.write("size", image(13, 11, 0x777777));
        assertEquals(
                "The screenshot 'size' is 14x9 pixels, but its baseline is 13x11",
                assertThrows(ScreenshotMismatchError.class, () -> new ScreenshotAssertions(store, 0.0, false).assertMatches("size", image(14, 9, 0x777777))).getMessage(),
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
                assertThrows(IllegalStateException.class, () -> new ScreenshotAssertions(store, 0.0, false).assertMatches("garbage", new byte[]{1, 2, 3})).getMessage(),
                "Bytes that are not an image were not reported"
        );
    }

    @Test
    @DisplayName("In the update mode skips the test and says that a missing baseline was written")
    void shouldSkipWithMessageWhenMissingBaselineIsWritten(@TempDir Path dir) {
        assertEquals(
                "The baseline 'fresh' did not exist and was written to " + dir.toAbsolutePath() + ", review it and run the test again",
                assertThrows(
                        TestAbortedException.class,
                        () -> new ScreenshotAssertions(new BaselineStore(dir), 0.0, true).assertMatches("fresh", image(9, 6, 0x123456))
                ).getMessage(),
                "The skip did not tell that the baseline was written"
        );
    }

    @Test
    @DisplayName("In the update mode writes the screenshot as the missing baseline")
    void shouldWriteScreenshotAsMissingBaseline(@TempDir Path dir) {
        BaselineStore store = new BaselineStore(dir);
        byte[] screenshot = image(9, 6, 0x123456);
        assertThrows(TestAbortedException.class, () -> new ScreenshotAssertions(store, 0.0, true).assertMatches("fresh", screenshot));
        assertArrayEquals(screenshot, store.read("fresh").orElseThrow(), "The screenshot was not written as the baseline");
    }

    @Test
    @DisplayName("In the update mode leaves a matching baseline untouched and the test passed")
    void shouldLeaveMatchingBaselineUntouched(@TempDir Path dir) throws IOException {
        BaselineStore store = new BaselineStore(dir);
        store.write("steady", image(12, 8, 0x445566));
        FileTime past = FileTime.from(Instant.parse("2001-02-03T04:05:06Z"));
        Files.setLastModifiedTime(dir.resolve("steady.png"), past);
        new ScreenshotAssertions(store, 0.0, true).assertMatches("steady", image(12, 8, 0x445566));
        assertEquals(past, Files.getLastModifiedTime(dir.resolve("steady.png")), "A matching baseline was written again");
    }

    @Test
    @DisplayName("In the update mode skips the test and says that a differing baseline was updated")
    void shouldSkipWithMessageWhenDifferingBaselineIsUpdated(@TempDir Path dir) {
        BaselineStore store = new BaselineStore(dir);
        store.write("shifted", image(20, 10, 0x202020));
        String message = assertThrows(
                TestAbortedException.class,
                () -> new ScreenshotAssertions(store, 0.0, true).assertMatches("shifted", image(20, 10, 0x202020, 0xE0E0E0))
        ).getMessage();
        assertTrue(
                message.startsWith("The baseline 'shifted' differed from the screenshot (")
                        && message.endsWith(" and was updated in " + dir.toAbsolutePath() + ", review it and run the test again"),
                "The skip did not tell that the baseline was updated: " + message
        );
    }

    @Test
    @DisplayName("In the update mode replaces a differing baseline with the screenshot")
    void shouldReplaceDifferingBaseline(@TempDir Path dir) {
        BaselineStore store = new BaselineStore(dir);
        store.write("swapped", image(20, 10, 0x202020));
        byte[] screenshot = image(20, 10, 0x202020, 0xE0E0E0);
        assertThrows(TestAbortedException.class, () -> new ScreenshotAssertions(store, 0.0, true).assertMatches("swapped", screenshot));
        assertArrayEquals(screenshot, store.read("swapped").orElseThrow(), "The differing baseline was not replaced");
    }

    @Test
    @DisplayName("In the update mode replaces a baseline of another size")
    void shouldReplaceBaselineOfOtherSize(@TempDir Path dir) {
        BaselineStore store = new BaselineStore(dir);
        store.write("resized", image(13, 11, 0x777777));
        byte[] screenshot = image(14, 9, 0x777777);
        assertThrows(TestAbortedException.class, () -> new ScreenshotAssertions(store, 0.0, true).assertMatches("resized", screenshot));
        assertArrayEquals(screenshot, store.read("resized").orElseThrow(), "The baseline of another size was not replaced");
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
