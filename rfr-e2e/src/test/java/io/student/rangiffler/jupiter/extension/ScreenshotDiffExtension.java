package io.student.rangiffler.jupiter.extension;

import io.qameta.allure.Allure;
import io.qameta.allure.AttachmentOptions;
import io.student.rangiffler.visual.ScreenshotMismatchError;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.opentest4j.MultipleFailuresError;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * Attaches an Allure image diff for every {@link ScreenshotMismatchError} of a failed test, those collected by {@code assertAll} included, and leaves the failure itself as it is.
 */
public final class ScreenshotDiffExtension implements AfterTestExecutionCallback {

    /**
     * Looks through the failure of the test, if there is one, and attaches the image diffs it holds.
     */
    @Override
    public void afterTestExecution(ExtensionContext context) {
        context.getExecutionException().ifPresent(failure -> {
            List<ScreenshotMismatchError> mismatches = new ArrayList<>();
            collect(failure, Collections.newSetFromMap(new IdentityHashMap<>()), mismatches);
            mismatches.forEach(ScreenshotDiffExtension::attach);
        });
    }

    /**
     * Walks the failures, causes and suppressed failures once each, as they may refer to one another.
     */
    private static void collect(Throwable failure, Set<Throwable> seen, List<ScreenshotMismatchError> mismatches) {
        if (failure == null || !seen.add(failure)) {
            return;
        }
        if (failure instanceof ScreenshotMismatchError mismatch) {
            mismatches.add(mismatch);
        }
        if (failure instanceof MultipleFailuresError multiple) {
            multiple.getFailures().forEach(nested -> collect(nested, seen, mismatches));
        }
        collect(failure.getCause(), seen, mismatches);
        for (Throwable suppressed : failure.getSuppressed()) {
            collect(suppressed, seen, mismatches);
        }
    }

    private static void attach(ScreenshotMismatchError mismatch) {
        Allure.attachment(
                mismatch.difference().name(),
                "application/vnd.allure.image.diff",
                new ByteArrayInputStream(mismatch.difference().json().getBytes(StandardCharsets.UTF_8)),
                AttachmentOptions.withFileExtension(".imagediff")
        );
    }
}
