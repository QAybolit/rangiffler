package io.student.rangiffler.jupiter.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a {@code UserSession} or {@code GuestSession} test parameter that {@link io.student.rangiffler.jupiter.extension.SessionExtension} opens as an additional browser context, so the signature of a test shows that it needs one.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface Session {
}
