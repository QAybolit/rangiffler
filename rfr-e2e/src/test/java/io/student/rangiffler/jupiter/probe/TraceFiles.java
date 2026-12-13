package io.student.rangiffler.jupiter.probe;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

/**
 * Finds the trace files that a sample test of a probe has just left, in the folder that {@code ContextTrace} names after the full name of the sample class.
 */
final class TraceFiles {

    private TraceFiles() {
    }

    /**
     * The folder of the sample class in {@code test-results}; a probe may block it with a file to make saving a trace fail.
     */
    static Path folder(Class<?> sample) {
        return Path.of("test-results", sample.getName());
    }

    /**
     * The files with the given name under the folder of the sample class that were written after {@code started}, so a file of an earlier run never counts.
     */
    static List<Path> written(Class<?> sample, String file, Instant started) {
        Path folder = folder(sample);
        if (Files.notExists(folder)) {
            return List.of();
        }
        try (Stream<Path> files = Files.walk(folder)) {
            return files
                    .filter(candidate -> candidate.getFileName().toString().equals(file))
                    .filter(candidate -> modified(candidate).isAfter(started))
                    .toList();
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot list the traces in " + folder, exception);
        }
    }

    private static Instant modified(Path file) {
        try {
            return Files.getLastModifiedTime(file).toInstant();
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read the modification time of " + file, exception);
        }
    }
}
