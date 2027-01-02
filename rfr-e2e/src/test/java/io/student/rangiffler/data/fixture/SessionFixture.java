package io.student.rangiffler.data.fixture;

/**
 * Opens and closes an additional session for a test.
 */
public interface SessionFixture<T> extends AutoCloseable {

    /**
     * Returns the opened session.
     */
    T session();

    /**
     * Opens the session.
     */
    void create();

    /**
     * Closes the session.
     */
    @Override
    void close();
}
