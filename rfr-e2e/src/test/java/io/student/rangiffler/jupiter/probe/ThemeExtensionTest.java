package io.student.rangiffler.jupiter.probe;

import com.microsoft.playwright.Page;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.ui.page.WelcomePage;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.reporting.ReportEntry;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

/**
 * Checks through EngineTestKit what a guest page of the application looks like at its first render in samples with and without a theme.
 */
@Tag("ui")
class ThemeExtensionTest {

    @Test
    void darkThemeOnMethodRendersDarkPage() {
        assertEquals(dark(), seen(DarkMethodSample.class), "A dark theme on a method does not render a dark page");
    }

    @Test
    void methodThemeOverridesClassTheme() {
        assertEquals(light(), seen(LightMethodInDarkClassSample.class), "The theme of a method does not override the theme of its class");
    }

    @Test
    void pageWithoutThemeIsLight() {
        assertEquals(light(), seen(UnthemedSample.class), "A page without a theme is not light");
    }

    @Test
    void outerClassThemeReachesNestedClass() {
        assertEquals(dark(), seen(DarkOuterClassSample.class), "The theme of an outer class does not reach a nested class");
    }

    @Test
    void themeReachesSessionContext() {
        assertEquals(dark(), seen(DarkSessionSample.class), "The theme of a test does not reach the context of its session");
    }

    @Test
    void themeReachesPageOpenedByTheTest() {
        assertEquals(dark(), seen(DarkNewPageSample.class), "The theme of a test does not reach a page that the test opens");
    }

    @Test
    void themeWithoutPlaywrightFailsWithClearMessage() {
        assertEquals(
                List.of("@Theme needs @UiTest or @UsePlaywright on " + ThemeWithoutPlaywrightSample.class.getName()),
                run(ThemeWithoutPlaywrightSample.class).allEvents().failed().stream()
                        .map(event -> event.getRequiredPayload(TestExecutionResult.class).getThrowable().orElseThrow().getMessage())
                        .toList(),
                "A theme on a class without Playwright does not fail with a message that says what is missing"
        );
    }

    /**
     * Opens the welcome page for a guest and publishes what the page showed when the application rendered for the first time, and every theme its {@code <html>} has had since the document was created.
     */
    static void publish(Page page, TestReporter reporter) {
        page.addInitScript("""
                (() => {
                    const themes = new Set();
                    const collect = (classes) => (classes || '').split(' ')
                        .filter(name => name === 'light' || name === 'dark')
                        .forEach(name => themes.add(name));
                    const record = (mutations) => {
                        mutations.filter(mutation => mutation.target === document.documentElement)
                            .forEach(mutation => collect(mutation.oldValue));
                        collect(document.documentElement?.className);
                        if (!window.firstRender && document.getElementById('root')?.firstElementChild) {
                            window.firstRender = {
                                html: document.documentElement.className,
                                body: getComputedStyle(document.body).backgroundColor,
                                scheme: matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light',
                                themes: () => [...themes].sort().join(' ')
                            };
                        }
                    };
                    new MutationObserver(record).observe(document, {
                        subtree: true,
                        childList: true,
                        attributes: true,
                        attributeFilter: ['class'],
                        attributeOldValue: true
                    });
                })();
                """);
        new WelcomePage(page).open().shouldHaveLogin();
        page.waitForFunction("window.firstRender");
        reporter.publishEntry("html", (String) page.evaluate("window.firstRender.html"));
        reporter.publishEntry("body", (String) page.evaluate("window.firstRender.body"));
        reporter.publishEntry("scheme", (String) page.evaluate("window.firstRender.scheme"));
        reporter.publishEntry("themes", (String) page.evaluate("window.firstRender.themes()"));
    }

    private static Map<String, String> light() {
        return Map.of("html", "light", "body", "rgb(244, 246, 245)", "scheme", "light", "themes", "light");
    }

    private static Map<String, String> dark() {
        return Map.of("html", "dark", "body", "rgb(15, 21, 19)", "scheme", "dark", "themes", "dark");
    }

    /**
     * What the sample published, or its failures when it has any.
     */
    private static Object seen(Class<?> sample) {
        EngineExecutionResults results = run(sample);
        Map<String, String> entries = results.allEvents().reportingEntryPublished().stream()
                .flatMap(event -> event.getRequiredPayload(ReportEntry.class).getKeyValuePairs().entrySet().stream())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        List<String> failures = results.allEvents().failed().stream().map(Object::toString).toList();
        return failures.isEmpty() ? entries : failures;
    }

    /**
     * Runs the sample in a thread of its own, because Playwright keeps its instance per thread.
     */
    private static EngineExecutionResults run(Class<?> sample) {
        ExecutorService thread = Executors.newSingleThreadExecutor();
        try {
            return thread.submit(() -> EngineTestKit.engine("junit-jupiter")
                    .selectors(selectClass(sample))
                    .configurationParameter("rfr.testkit", "true")
                    .execute()
            ).get(TestConfig.standTimeout().plus(Duration.ofMinutes(2)).toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while running the sample " + sample.getSimpleName(), exception);
        } catch (ExecutionException | TimeoutException exception) {
            throw new IllegalStateException("Cannot run the sample " + sample.getSimpleName(), exception);
        } finally {
            thread.shutdownNow();
        }
    }
}
