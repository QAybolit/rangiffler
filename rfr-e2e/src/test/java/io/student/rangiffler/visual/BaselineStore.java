package io.student.rangiffler.visual;

import io.student.rangiffler.config.TestConfig;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The baseline screenshots of one environment, kept as PNG files of one directory.
 */
public final class BaselineStore {

    private static final Pattern NAME = Pattern.compile("[\\p{L}\\p{N}][\\p{L}\\p{N}._-]*");

    private final Path base;

    /**
     * Keeps the screenshots in the given directory, which is created by the first write.
     */
    public BaselineStore(Path base) {
        this.base = base;
    }

    /**
     * Returns the store of the current operating system, browser and window size, in {@code <rfr.screenshotDir>/<os>/<browser>/<width>x<height>}, since each combination renders pixels its own way and the page lays out by the width of the window.
     */
    public static BaselineStore current() {
        return new BaselineStore(
                directory(
                        TestConfig.screenshotDir(),
                        System.getProperty("os.name"),
                        TestConfig.browser(),
                        TestConfig.viewportWidth(),
                        TestConfig.viewportHeight()
                )
        );
    }

    /**
     * Returns the screenshot of the name, or nothing when there is no baseline yet.
     */
    public Optional<byte[]> read(String name) {
        Path file = file(name);
        try {
            return Optional.of(Files.readAllBytes(file));
        } catch (NoSuchFileException e) {
            return Optional.empty();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read the baseline " + file.toAbsolutePath(), e);
        }
    }

    /**
     * Saves the screenshot under the name, replacing the one saved before.
     */
    public void write(String name, byte[] screenshot) {
        Path file = file(name);
        try {
            Files.createDirectories(base);
            Files.write(file, screenshot);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot write the baseline " + file.toAbsolutePath(), e);
        }
    }

    /**
     * Returns the absolute path of the directory, which tells where a missing baseline belongs.
     */
    @Override
    public String toString() {
        return base.toAbsolutePath().toString();
    }

    /**
     * Returns the directory of the baselines of an operating system called {@code os} by Java, a browser and a window size in pixels.
     */
    static Path directory(Path root, String os, String browser, int width, int height) {
        return root.resolve(platform(os)).resolve(browser).resolve(width + "x" + height);
    }

    /**
     * Returns the directory name of the operating system called {@code os} by Java, and fails on an unknown one.
     */
    static String platform(String os) {
        String lower = os.toLowerCase(Locale.ROOT);
        if (lower.startsWith("mac")) {
            return "mac";
        }
        if (lower.startsWith("linux")) {
            return "linux";
        }
        if (lower.startsWith("windows")) {
            return "windows";
        }
        throw new IllegalStateException("Cannot keep baselines for the unknown operating system " + os);
    }

    /**
     * Returns the file of the name, rejecting a name that could point outside the directory.
     */
    private Path file(String name) {
        if (!NAME.matcher(name).matches()) {
            throw new IllegalArgumentException("The baseline name '" + name + "' is not a plain file name");
        }
        return base.resolve(name + ".png");
    }
}
