package io.student.rangiffler.network;

/**
 * The classification of a GraphQL error of the backend, which the frontend reads from {@code extensions.classification} to decide what to show.
 */
public enum GqlErrorType {

    BAD_REQUEST,
    NOT_FOUND,
    UNAUTHORIZED,
    FORBIDDEN,
    INTERNAL_ERROR
}
