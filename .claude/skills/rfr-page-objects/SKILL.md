---
name: rfr-page-objects
description: Create or update a Playwright Java Page Object (and reusable components) for the rfr-e2e module following the project's PO rules. Use when the user asks to add a page object, a PO for a page/screen, or a UI component class for UI tests.
---

# Create Page Object

Generate Page Objects for `rfr-e2e` (Playwright Java + Allure + JUnit 6). Place them under
`rfr-e2e/src/test/java/io/student/rangiffler/ui/page/` (reusable parts under `ui/component/`).
Before writing, inspect the page in the running app (Playwright MCP snapshot, if available) to pick real locators.

## Rules

1. **Final classes.** Every Page Object and component is declared `public final class`.
2. **Composition over inheritance.** Do not extend a base page class. Reusable functionality (header, nav drawer,
   table, form, toast, etc.) lives in separate component classes that a page holds as fields and delegates to.
   The only thing a PO receives is `Page` (or a component's root `Locator`) through its constructor.
3. **Check methods contain only assertions.** Methods named `should...` / `check...` never click, fill,
   navigate or otherwise change state. They return the PO (`this`) for chaining.
4. **One business action = one PO method.** Steps that make up a single business action (e.g. filling a form)
   are merged into one method such as `fillForm(username, password, confirmPassword)`, not exposed as separate
   `setUsername()` / `setPassword()` methods. Submitting is a separate action method unless the user asks otherwise.
5. **Always `@Step`.** Every public PO method (actions and checks) has `io.qameta.allure.Step`. The only exception
   is accessor methods that merely return a field and do nothing else, such as `public Header header() { return header; }`:
   they do not need `@Step`.
6. **Log parameters.** Put method parameters into the step name with placeholders, e.g.
   `@Step("Fill registration form for user '{username}'")`. Placeholders use the Java parameter names.
   Never print secrets: omit passwords/tokens from the step text (or use a masked value).
7. **Page URL is `public static final String URL`.** Each page that has its own URL declares it, built from
   `TestConfig` (e.g. `public static final String URL = TestConfig.frontUrl() + "/profile";`). Do not hardcode hosts.
8. **Checks use only Playwright web-first assertions.** Every check in a PO is a
   `PlaywrightAssertions.assertThat(...)` call on a `Locator`, `Page` or `APIResponse` (`isVisible()`, `hasText()`,
   `hasValue()`, `hasURL()`, ...), which auto-retries. Any other assertion is forbidden in a PO or a component:
   no JUnit `Assertions.*`, AssertJ, Hamcrest, and no Java `assert`. The one exception is JUnit
   `org.junit.jupiter.api.Assertions.assertAll`, which only groups web-first assertions (rule 14). Do not read a
   value (`textContent()`, `innerText()`, `inputValue()`, `getAttribute()`, `isVisible()`, `count()`, ...) to compare it
   by hand or to feed such an assertion, because it reads once and does not retry. Do not use `Thread.sleep` or manual
   waits for a check either, and do not wait for the network (rule 13).
   The prohibition applies unless the user explicitly asks for something else. Screenshot checks are the exception
   of rule 15.

9. **Constructor does only assignment.** The constructor takes `Page` (or a component's root `Locator`) and does
   nothing except assign it to `private final Page page` and initialise the PO's `private final` fields
   (locators, composed components). No navigation, clicks, assertions, waits or other logic in the constructor.

10. **No page-loaded checks.** Do not add `checkPageLoaded()`, `shouldBeOpened()`, `shouldBeLoaded()` or any similar
    "page is opened/loaded" method to a PO. Web-first assertions auto-wait and retry, so a separate load check is
    redundant (a URL + heading check is still just a load check). Do not call a PO method just to wait for navigation.
    Add only checks that verify a business result (e.g. `shouldHaveUsername(...)`, `shouldHaveSuccessMessage()`)
    as regular `should...` methods, and call them from the test where that result matters.

11. **Save actions wait for a visible result.** A PO method that submits data to the backend (e.g. `clickSave()` on
    the profile page) finishes only when the UI shows that the action is done, otherwise a following `reload()` or
    navigation outruns it and loses the changes. Wait for that visible result with a web-first assertion inside the
    action: a success message, a button that is enabled again, a field that shows the new value. If the page shows
    no such result, do not fall back to the network (rule 13); ask for a visible result or a `data-test-id` in the
    frontend:

    ```java
    @Step("Click 'Save'")
    public ProfilePage clickSave() {
      saveButton.click();
      assertThat(successMessage).isVisible();
      return this;
    }
    ```

12. **Component locators: role and unique text, actions inside the component, no `nth()`/`first()`.** A component
    (a card, a row, a list item) is found by its role and its unique text, for example
    `getByRole(AriaRole.ARTICLE).filter(new Locator.FilterOptions().setHasText(description))`, and its root `Locator` is
    the only thing the component class receives. Every action and check of the component goes through locators built
    inside that root (`root.getByRole(...)`), never through `page.getByRole(...)`, because a page-level locator matches
    the same button of every card and breaks with a strict mode violation. Never pick an element by position:
    `nth()`, `first()`, `last()` and an index in a loop are forbidden, because the order of the elements is not a
    property of the business object and changes with the data and the layout. If the text is not unique, make it
    unique in the locator (an exact match or a second filter) or ask for an accessible name or a `data-test-id` in the
    frontend; do not fall back to a position. The prohibition applies unless the user explicitly asks for something else.

13. **A PO knows nothing about the transport.** A Page Object and a component work only with what the user sees and
    must not depend on whether the frontend talks to the backend through REST, GraphQL or anything else. Forbidden
    in `ui/`: `waitForResponse`, `waitForRequest`, `Response`, `Request`, `page.route`, `response.url()`,
    `postData()`, a URL or a path of the API (`/graphql`, `/api/...`), an operation name (`GetFeed`, `UpdateUser`),
    an HTTP status or a header. Synchronise with the UI instead: a web-first assertion on a visible result (rule 11)
    or on the state after the action. `TestConfig.frontUrl()` for a page URL (rule 7) is not a transport detail.
    Report an existing PO that violates this and do not rewrite it silently. The prohibition applies unless the user
    explicitly asks for something else.

14. **More than one assertion in a method goes into `assertAll`.** A PO or component method that makes more than one
    web-first assertion wraps all of them in one `org.junit.jupiter.api.Assertions.assertAll(...)`, so a failure
    reports every broken check of the step and not only the first one. This is the only JUnit assertion allowed in
    `ui/` (the exception to rule 8), and it holds nothing but `assertThat(...)` calls. It also applies to assertions in
    a loop over an argument or a collection, which are several assertions: build the executables with a stream, for
    example `assertAll(Arrays.stream(usernames).<Executable>map(username -> () -> assertThat(rowOf(username)).hasCount(0)))`.
    Every `assertAll` has a heading, `assertAll("message", ...)`, and the heading names the business entity that the
    check is about and says what is wrong with it, phrased negatively, for example `"The row of the person does not
    have the status " + status`, never `"check failed"` or a name of a locator or a method. A heading that depends on
    the arguments of the method shows them (the usernames, the status). A nested `assertAll` has its own heading, so
    that the report tells which group of the step failed.
    A method with a single assertion, and an action that waits for one visible result (rule 11), does not use it.
    Report in `ui/` a method with two or more `assertThat(...)` calls, or a loop of them, outside `assertAll`, an
    `assertAll` without a heading or with a heading that does not name the business entity, and any other use of
    `Assertions.*`. The failure scenario is a check of a row that has two wrong buttons: without
    `assertAll` the report shows the first button and the second one appears only after the first is fixed.

15. **Screenshot checks are the exception to rule 8.** The method `checkThatScreenshot(name)` (for a part of a page,
    `checkThat<Part>Screenshot(name)`) takes `locator.screenshot` of the element with `ScreenshotAnimations.DISABLED`
    and `ScreenshotCaret.HIDE` and compares it through
    `new ScreenshotAssertions(BaselineStore.current()).assertMatches(name, png)` of the package `visual`. The test
    passes the name of the baseline. Before the screenshot the method waits with web-first assertions until the
    element is ready: images have `hasJSProperty("complete", true)` and the container is not `aria-busy`. An element
    without a role gets a `data-test-id` in the frontend for the screenshot. A test with screenshots lives in the
    package of its feature and has `Visual` in the name of its class (`MyTravelsVisualTest`).

## Conventions

- Locators are `private final Locator` fields initialised in the constructor / field initialiser; prefer
  `getByRole`, `getByPlaceholder`, `getByText`, `getByLabel` over CSS/XPath.
- Navigation methods return the next PO (`new MyTravelsPage(page)`), other actions return `this`.
- Tests using POs live in feature packages under `io.student.rangiffler.test` (e.g. `auth`, `profile`) and extend `io.student.rangiffler.test.BaseWebTest`. Test data comes from `utils/RandomDataUtils`,
  URLs from `config/TestConfig`.

## Example

```java
package io.student.rangiffler.ui.page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import io.qameta.allure.Step;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.ui.component.Header;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public final class PeoplePage {

  public static final String URL = TestConfig.frontUrl() + "/people";

  private final Page page;
  private final Header header;
  private final Locator searchInput;

  public PeoplePage(Page page) {
    this.page = page;
    this.header = new Header(page);
    this.searchInput = page.getByPlaceholder("Search people");
  }

  public Header header() {
    return header;
  }

  @Step("Search people by '{query}'")
  public PeoplePage search(String query) {
    searchInput.fill(query);
    searchInput.press("Enter");
    return this;
  }

  @Step("Check that people list contains '{username}'")
  public PeoplePage shouldContainPerson(String username) {
    assertThat(page.getByText(username)).isVisible();
    return this;
  }
}
```

## Workflow

1. Identify the page/component, its URL and the business actions the tests need.
2. Look at the live page for accurate locators.
3. Write the final class following the rules above; extract shared UI into a component and compose it.
4. Compile and, if a test uses the PO, run it:
   `PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD=1 ./gradlew :rfr-e2e:test --tests '<TestClass>'`
5. Report which rules, if any, an existing PO violates; do not silently rewrite unrelated POs.
6. Walking through a scenario in the browser through MCP does not count as running a test. The report separates what
   was confirmed in the browser through MCP from what was taken from the sources.
