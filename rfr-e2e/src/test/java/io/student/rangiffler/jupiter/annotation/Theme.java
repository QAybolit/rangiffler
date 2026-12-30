package io.student.rangiffler.jupiter.annotation;

import com.microsoft.playwright.options.ColorScheme;
import io.student.rangiffler.jupiter.extension.ThemeExtension;
import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Makes the colour theme of the application a condition of a test or of the tests of a class, applied by {@link ThemeExtension}.
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@ExtendWith(ThemeExtension.class)
public @interface Theme {

    Mode value();

    /**
     * A colour theme as both the application and the browser know it.
     */
    enum Mode {
        LIGHT("light", ColorScheme.LIGHT),
        DARK("dark", ColorScheme.DARK);

        private final String key;
        private final ColorScheme scheme;

        Mode(String key, ColorScheme scheme) {
            this.key = key;
            this.scheme = scheme;
        }

        public ColorScheme scheme() {
            return scheme;
        }

        /**
         * The script that stores the theme where MUI reads it from.
         */
        public String script() {
            return "window.localStorage.setItem('mui-mode', '" + key + "');";
        }

        @Override
        public String toString() {
            return key;
        }
    }
}
