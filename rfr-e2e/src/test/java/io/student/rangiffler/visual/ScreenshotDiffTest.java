package io.student.rangiffler.visual;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Checks the content {@link ScreenshotDiff} gives to an Allure image diff.
 */
@DisplayName("ScreenshotDiff describes an image diff of Allure")
class ScreenshotDiffTest {

    @Test
    @DisplayName("Holds the three images as data URIs")
    void shouldHoldThreeImages() {
        assertEquals(
                "{\"expected\":\"data:image/png;base64,AQI=\",\"actual\":\"data:image/png;base64,Aw==\",\"diff\":\"data:image/png;base64,BAUG\"}",
                new ScreenshotDiff("map", new byte[]{1, 2}, new byte[]{3}, new byte[]{4, 5, 6}).json(),
                "The images were not described as data URIs"
        );
    }

    @Test
    @DisplayName("Leaves the difference out when there is no picture of it")
    void shouldLeaveOutMissingDifference() {
        assertEquals(
                "{\"expected\":\"data:image/png;base64,Bw==\",\"actual\":\"data:image/png;base64,CAk=\"}",
                new ScreenshotDiff("feed", new byte[]{7}, new byte[]{8, 9}, new byte[0]).json(),
                "A missing difference was not left out"
        );
    }

    @Test
    @DisplayName("Does not change when the given array changes later")
    void shouldKeepCopyOfImages() {
        byte[] actual = {3};
        ScreenshotDiff diff = new ScreenshotDiff("card", new byte[]{1, 2}, actual, new byte[0]);
        actual[0] = 99;
        assertEquals(
                "{\"expected\":\"data:image/png;base64,AQI=\",\"actual\":\"data:image/png;base64,Aw==\"}",
                diff.json(),
                "A later change of the array changed the diff"
        );
    }
}
