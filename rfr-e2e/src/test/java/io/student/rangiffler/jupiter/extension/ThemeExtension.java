package io.student.rangiffler.jupiter.extension;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.impl.junit.BrowserContextExtension;
import com.microsoft.playwright.junit.UsePlaywright;
import io.qameta.allure.Allure;
import io.student.rangiffler.jupiter.annotation.Theme;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionConfigurationException;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.platform.commons.support.AnnotationSupport;

import java.util.Optional;

/**
 * Sets the theme of {@link Theme} in the browser context of a test before the application is loaded there.
 */
public final class ThemeExtension implements BeforeEachCallback {

    /**
     * Applies the theme to the context of the test; a test without a theme stays as the context options leave it, light, and a theme on a class without {@code @UsePlaywright} fails with a message that says so.
     */
    @Override
    public void beforeEach(ExtensionContext context) {
        mode(context).ifPresent(mode -> {
            Class<?> outer = context.getEnclosingTestClasses().stream().findFirst().orElseGet(context::getRequiredTestClass);
            if (!AnnotationSupport.isAnnotated(outer, UsePlaywright.class)) {
                throw new ExtensionConfigurationException("@Theme needs @UiTest or @UsePlaywright on " + outer.getName());
            }
            apply(BrowserContextExtension.getOrCreateBrowserContext(context), mode);
        });
    }

    /**
     * The theme of the test method, otherwise the theme of its class or of a class that encloses it.
     */
    static Optional<Theme.Mode> mode(ExtensionContext context) {
        return AnnotationSupport.findAnnotation(context.getTestMethod(), Theme.class)
                .or(() -> AnnotationSupport.findAnnotation(context.getRequiredTestClass(), Theme.class, context.getEnclosingTestClasses()))
                .map(Theme::value);
    }

    /**
     * Stores the theme before the code of any page runs and makes the pages, open and future ones, report the same colour scheme.
     */
    static void apply(BrowserContext browser, Theme.Mode mode) {
        Allure.step("Включить тему " + mode + " до первой загрузки страницы", () -> {
            Page.EmulateMediaOptions media = new Page.EmulateMediaOptions().setColorScheme(mode.scheme());
            browser.addInitScript(mode.script());
            browser.pages().forEach(page -> page.emulateMedia(media));
            browser.onPage(page -> page.emulateMedia(media));
        });
    }
}
