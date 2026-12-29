package io.student.rangiffler.ui.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public final class Snackbar {

    private final Page page;
    private final Locator alerts;

    public Snackbar(Page page) {
        this.page = page;
        this.alerts = page.getByRole(AriaRole.ALERT);
    }

    @Step("Check that the notification with the text '{text}' is shown")
    public Snackbar checkThatShown(String text) {
        assertThat(alerts.filter(new Locator.FilterOptions().setHas(page.getByText(text, new Page.GetByTextOptions().setExact(true))))).isVisible();
        return this;
    }
}
