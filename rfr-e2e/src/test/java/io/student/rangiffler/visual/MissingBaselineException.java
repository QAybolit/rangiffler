package io.student.rangiffler.visual;

import org.opentest4j.TestAbortedException;

/**
 * The abort of a screenshot test that has no baseline to compare with.
 */
public final class MissingBaselineException extends TestAbortedException {

    /**
     * Aborts the test with the message that tells which baseline is missing and where.
     */
    public MissingBaselineException(String message) {
        super(message);
    }
}
