package io.student.rangiffler.visual;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that {@link BaselineStore} keeps the screenshots as PNG files of its directory, using a temporary directory.
 */
@DisplayName("BaselineStore reads and writes the screenshots of its directory")
class BaselineStoreTest {

    @Test
    @DisplayName("Reads the bytes that were written under a name")
    void shouldReadWrittenScreenshot(@TempDir Path dir) {
        BaselineStore store = new BaselineStore(dir.resolve("mac/webkit"));
        store.write("карточка-7", new byte[]{9, 4, 61});
        assertArrayEquals(new byte[]{9, 4, 61}, store.read("карточка-7").orElseThrow(), "The store did not read what it had written");
    }

    @Test
    @DisplayName("Writes a screenshot to a PNG file named after it")
    void shouldWritePngFile(@TempDir Path dir) {
        new BaselineStore(dir.resolve("linux/firefox")).write("feed.dark", new byte[]{3});
        assertTrue(Files.isRegularFile(dir.resolve("linux/firefox/feed.dark.png")), "The screenshot was not written to its PNG file");
    }

    @Test
    @DisplayName("Replaces a screenshot written before")
    void shouldReplaceScreenshot(@TempDir Path dir) {
        BaselineStore store = new BaselineStore(dir);
        store.write("map", new byte[]{1, 2, 3, 4});
        store.write("map", new byte[]{8});
        assertArrayEquals(new byte[]{8}, store.read("map").orElseThrow(), "The old screenshot was not replaced");
    }

    @Test
    @DisplayName("Finds nothing under a name that was never written")
    void shouldFindNothingWhenAbsent(@TempDir Path dir) {
        assertEquals(Optional.empty(), new BaselineStore(dir).read("missing-31"), "An absent screenshot was not reported as empty");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "..", "../outside", "a/b", "a\\b", ".hidden"})
    @DisplayName("Rejects a name that is not a plain file name")
    void shouldRejectUnsafeName(String name, @TempDir Path dir) {
        assertThrows(IllegalArgumentException.class, () -> new BaselineStore(dir).write(name, new byte[]{5}), "An unsafe name was not rejected");
    }

    @Test
    @DisplayName("Names the file when a screenshot cannot be read")
    void shouldNameFileWhenReadFails(@TempDir Path dir) throws IOException {
        Path file = Files.createDirectory(dir.resolve("broken.png"));
        assertTrue(
                assertThrows(UncheckedIOException.class, () -> new BaselineStore(dir).read("broken")).getMessage().contains(file.toString()),
                "The failure did not name the file"
        );
    }

    @ParameterizedTest
    @CsvSource({"Mac OS X, mac", "Linux, linux", "Windows 11, windows"})
    @DisplayName("Names the directory of an operating system")
    void shouldNamePlatform(String os, String platform) {
        assertEquals(platform, BaselineStore.platform(os), "The operating system got a wrong directory name");
    }

    @Test
    @DisplayName("Keeps the baselines of each operating system, browser and window size in a directory of its own")
    void shouldGiveEachEnvironmentItsDirectory(@TempDir Path dir) {
        assertEquals(
                dir.resolve("linux").resolve("firefox").resolve("1366x768"),
                BaselineStore.directory(dir, "Linux", "firefox", 1366, 768),
                "The directory did not name the operating system, the browser and the window size"
        );
    }

    @Test
    @DisplayName("Fails on an unknown operating system")
    void shouldFailOnUnknownPlatform() {
        assertThrows(IllegalStateException.class, () -> BaselineStore.platform("Plan 9"), "An unknown operating system was not rejected");
    }
}
