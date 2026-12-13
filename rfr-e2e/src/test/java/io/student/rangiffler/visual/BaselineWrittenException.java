package io.student.rangiffler.visual;

import org.opentest4j.TestAbortedException;

/**
 * The abort of a screenshot test that wrote its baseline in the update mode, so there was nothing to check the screenshot against.
 */
public final class BaselineWrittenException extends TestAbortedException {

    /**
     * Aborts the test with the message that tells which baseline was written and where.
     */
    public BaselineWrittenException(String message) {
        super(message);
    }
}
