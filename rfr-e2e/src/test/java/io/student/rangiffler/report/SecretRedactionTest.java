package io.student.rangiffler.report;

import io.qameta.allure.Allure;
import io.qameta.allure.AllureExternalKey;
import io.qameta.allure.AllureLifecycle;
import io.qameta.allure.AllureResultsWriter;
import io.qameta.allure.FileSystemResultsWriter;
import io.qameta.allure.Param;
import io.qameta.allure.Step;
import io.qameta.allure.model.FixtureResult;
import io.qameta.allure.model.Parameter;
import io.qameta.allure.model.StatusDetails;
import io.qameta.allure.model.StepResult;
import io.qameta.allure.model.TestResult;
import io.qameta.allure.model.TestResultContainer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Checks that {@link SecretRedaction} hides protected arguments before Allure writes them.
 */
@DisplayName("SecretRedaction hides passwords in Allure results")
class SecretRedactionTest {

    private static final String ANNOTATED_STEP = "Record annotated arguments";

    @Test
    @DisplayName("Hides the value of a password parameter of a step")
    void shouldHideValueOfPasswordParameter() {
        TestResult result = new TestResult().setSteps(List.of(login("Zq7-otter-α")));
        new SecretRedaction().beforeTestWrite(result);
        assertEquals(
                "******",
                result.getSteps().getFirst().getParameters().getLast().getValue(),
                "The password parameter was not hidden"
        );
    }

    @Test
    @DisplayName("Lets Allure display the replacement for a masked parameter")
    void shouldKeepReplacementVisible() {
        StepResult step = login("Qv6-mink-ö");
        new SecretRedaction().beforeTestWrite(new TestResult().setSteps(List.of(step)));
        assertEquals(Parameter.Mode.DEFAULT, step.getParameters().getLast().getMode(),
                "Allure did not receive the mode that displays the replacement verbatim");
    }

    @Test
    @DisplayName("Omits a hidden parameter from a nested step")
    void shouldOmitHiddenParameter() {
        StepResult nested = new StepResult().setParameters(List.of(
                new Parameter().setName("token").setValue("Jn5-vole-ü").setMode(Parameter.Mode.HIDDEN)
        ));
        TestResult result = new TestResult().setSteps(List.of(new StepResult().setSteps(List.of(nested))));
        new SecretRedaction().beforeTestWrite(result);
        assertEquals(List.of(), nested.getParameters(), "The hidden parameter was not omitted");
    }

    @Test
    @DisplayName("Redacts a copy of a hidden parameter in the step name")
    void shouldRedactHiddenValueInStepName() {
        StepResult step = new StepResult().setName("Use token Yf4-tern-ø").setParameters(List.of(
                new Parameter().setName("token").setValue("Yf4-tern-ø").setMode(Parameter.Mode.HIDDEN)
        ));
        TestResult result = new TestResult().setSteps(List.of(step));
        new SecretRedaction().beforeTestWrite(result);
        assertEquals("Use token ******", step.getName(), "The hidden value was not redacted in the step name");
    }

    @Test
    @DisplayName("Keeps a password parameter with the default mode")
    void shouldKeepDefaultModeParameter() {
        Parameter parameter = new Parameter().setName("password").setValue("Rd8-moth-ï")
                .setMode(Parameter.Mode.DEFAULT);
        TestResult result = new TestResult().setSteps(List.of(new StepResult().setParameters(List.of(parameter))));
        new SecretRedaction().beforeTestWrite(result);
        assertEquals("Rd8-moth-ï", parameter.getValue(), "The default mode parameter was not kept");
    }

    @Test
    @DisplayName("Keeps the value of another parameter")
    void shouldKeepValueOfOtherParameter() {
        TestResult result = new TestResult().setSteps(List.of(login("Vx2-lynx-ß")));
        new SecretRedaction().beforeTestWrite(result);
        assertEquals(
                "walrus-31",
                result.getSteps().getFirst().getParameters().getFirst().getValue(),
                "The username was not kept"
        );
    }

    @Test
    @DisplayName("Hides the password in the name of a nested step")
    void shouldHidePasswordInNameOfNestedStep() {
        TestResult result = new TestResult().setSteps(List.of(
                login("Kd9-ibex-ø").setSteps(List.of(new StepResult().setName("Fill Kd9-ibex-ø with <redacted>")))
        ));
        new SecretRedaction().beforeTestWrite(result);
        assertEquals(
                "Fill ****** with <redacted>",
                result.getSteps().getFirst().getSteps().getFirst().getName(),
                "The password was not hidden in the step name"
        );
    }

    @Test
    @DisplayName("Hides the password in the message of the failure of the test")
    void shouldHidePasswordInFailureMessage() {
        TestResult result = new TestResult()
                .setSteps(List.of(login("Mw4-newt-é")))
                .setStatusDetails(new StatusDetails().setMessage("Timeout in fill(\"Mw4-newt-é\")"));
        new SecretRedaction().beforeTestWrite(result);
        assertEquals(
                "Timeout in fill(\"******\")",
                result.getStatusDetails().getMessage(),
                "The password was not hidden in the message"
        );
    }

    @Test
    @DisplayName("Hides the password in the trace of the failure of a step")
    void shouldHidePasswordInTraceOfStep() {
        TestResult result = new TestResult().setSteps(List.of(
                login("Ht6-seal-ü").setStatusDetails(new StatusDetails().setTrace("call log: Ht6-seal-ü"))
        ));
        new SecretRedaction().beforeTestWrite(result);
        assertEquals(
                "call log: ******",
                result.getSteps().getFirst().getStatusDetails().getTrace(),
                "The password was not hidden in the trace"
        );
    }

    @Test
    @DisplayName("Hides the password in an after fixture known from a before fixture")
    void shouldHidePasswordAcrossFixtures() {
        TestResultContainer container = new TestResultContainer()
                .setBefores(List.of(new FixtureResult().setSteps(List.of(login("Pn3-hare-å")))))
                .setAfters(List.of(new FixtureResult().setSteps(List.of(new StepResult().setName("Forget Pn3-hare-å")))));
        new SecretRedaction().beforeContainerWrite(container);
        assertEquals(
                "Forget ******",
                container.getAfters().getFirst().getSteps().getFirst().getName(),
                "The password was not hidden in the after fixture"
        );
    }

    @Test
    @DisplayName("Is registered in an Allure lifecycle as a listener")
    void shouldBeRegisteredInLifecycle() {
        List<TestResult> results = new ArrayList<>();
        AllureLifecycle lifecycle = new AllureLifecycle(writer(results));
        AllureExternalKey key = AllureExternalKey.random(SecretRedactionTest.class);
        lifecycle.scheduleTest(key, new TestResult().setUuid(UUID.randomUUID().toString()).setName("probe"));
        lifecycle.startTest(key);
        lifecycle.logStep(login("Bc8-mole-ñ"));
        lifecycle.stopTest(key);
        lifecycle.writeTest(key);
        assertEquals(
                "******",
                results.getFirst().getSteps().getFirst().getParameters().getLast().getValue(),
                "The listener was not applied to a written result"
        );
    }

    @Test
    @DisplayName("Writes a masked value and omits a hidden value from an annotated step in JSON")
    void shouldWriteProtectedAnnotatedParameters(@TempDir Path directory) throws IOException {
        String uuid = UUID.randomUUID().toString();
        TestResult probe = new TestResult().setUuid(uuid).setName("Annotated arguments probe");
        Allure.step("Capture the annotated step", () -> {
            annotatedStep("Xh8-shark-ß", "Gm3-crane-ï");
            Allure.getLifecycle().updateStep(parent -> {
                StepResult step = parent.getSteps().stream()
                        .filter(child -> ANNOTATED_STEP.equals(child.getName()))
                        .findFirst()
                        .orElseThrow(() -> new AssertionError("Allure did not record the annotated step"));
                parent.getSteps().remove(step);
                probe.getSteps().add(step);
            });
        });
        AllureLifecycle lifecycle = new AllureLifecycle(new FileSystemResultsWriter(directory));
        AllureExternalKey key = AllureExternalKey.random(SecretRedactionTest.class);
        lifecycle.scheduleTest(key, probe);
        lifecycle.startTest(key);
        lifecycle.stopTest(key);
        lifecycle.writeTest(key);
        assertEquals(
                List.of(Map.entry("passcode", "******")),
                new JsonMapper().readTree(Files.readString(directory.resolve(uuid + "-result.json")))
                        .path("steps").path(0).path("parameters").valueStream()
                        .map(parameter -> Map.entry(parameter.path("name").asString(), parameter.path("value").asString()))
                        .toList(),
                "The annotated arguments were not protected in the written result"
        );
    }

    @Test
    @DisplayName("Masks a fixture step parameter when Allure writes its container")
    void shouldMaskParameterInWrittenContainer(@TempDir Path directory) throws IOException {
        AllureLifecycle lifecycle = new AllureLifecycle(new FileSystemResultsWriter(directory));
        AllureExternalKey scope = AllureExternalKey.random(SecretRedactionTest.class);
        AllureExternalKey fixture = AllureExternalKey.random(SecretRedactionTest.class);
        lifecycle.registerScope(scope);
        lifecycle.startBeforeFixture(scope, fixture, new FixtureResult().setName("Prepare login"));
        lifecycle.logStep(login("Vr7-grouse-å"));
        lifecycle.stopFixture(fixture);
        lifecycle.writeScope(scope);
        try (Stream<Path> files = Files.list(directory)) {
            Path container = files.filter(path -> path.getFileName().toString().endsWith("-container.json"))
                    .findFirst().orElseThrow();
            assertEquals(
                    "******",
                    new JsonMapper().readTree(Files.readString(container))
                            .path("befores").path(0).path("steps").path(0).path("parameters").path(1)
                            .path("value").asString(),
                    "The fixture parameter was not masked in the written container"
            );
        }
    }

    @Step(ANNOTATED_STEP)
    private static void annotatedStep(
            @Param(mode = Parameter.Mode.MASKED) String passcode,
            @Param(mode = Parameter.Mode.HIDDEN) String token
    ) {
    }

    private static StepResult login(String password) {
        return new StepResult()
                .setName("Login as 'walrus-31'")
                .setParameters(List.of(
                        new Parameter().setName("username").setValue("walrus-31"),
                        new Parameter().setName("passcode").setValue(password).setMode(Parameter.Mode.MASKED)
                ));
    }

    private static AllureResultsWriter writer(List<TestResult> results) {
        return new AllureResultsWriter() {
            @Override
            public void write(TestResult result) {
                results.add(result);
            }

            @Override
            public void write(TestResultContainer container) {
            }

            @Override
            public void write(String source, InputStream attachment) {
            }
        };
    }
}
