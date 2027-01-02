package io.student.rangiffler.report;

import io.qameta.allure.listener.ContainerLifecycleListener;
import io.qameta.allure.listener.TestLifecycleListener;
import io.qameta.allure.model.ExecutableItem;
import io.qameta.allure.model.FixtureResult;
import io.qameta.allure.model.Parameter;
import io.qameta.allure.model.StatusDetails;
import io.qameta.allure.model.StepResult;
import io.qameta.allure.model.TestResult;
import io.qameta.allure.model.TestResultContainer;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Redacts protected step arguments before Allure writes a test result or fixture container.
 */
public final class SecretRedaction implements TestLifecycleListener, ContainerLifecycleListener {

    private static final String MASK = "******";

    /**
     * Redacts protected step values from the test result.
     */
    @Override
    public void beforeTestWrite(TestResult result) {
        List<String> secrets = secrets(List.of(result));
        replace(result::getName, result::setName, secrets);
        hide(result, secrets);
    }

    /**
     * Redacts protected step values across the fixtures of the container.
     */
    @Override
    public void beforeContainerWrite(TestResultContainer container) {
        List<FixtureResult> fixtures = Stream.concat(container.getBefores().stream(), container.getAfters().stream()).toList();
        List<String> secrets = secrets(fixtures);
        fixtures.forEach(fixture -> {
            replace(fixture::getName, fixture::setName, secrets);
            hide(fixture, secrets);
        });
    }

    /**
     * Returns the values of password parameters, the longest first, so that no part of a longer one survives.
     */
    private List<String> secrets(List<? extends ExecutableItem> roots) {
        return roots.stream()
                .flatMap(this::steps)
                .flatMap(item -> item.getParameters().stream())
                .filter(parameter -> parameter.getMode() == Parameter.Mode.HIDDEN
                        || parameter.getMode() == Parameter.Mode.MASKED)
                .map(Parameter::getValue)
                .filter(Objects::nonNull)
                .filter(value -> !value.isBlank())
                .distinct()
                .sorted(Comparator.comparingInt(String::length).reversed())
                .toList();
    }

    /**
     * Traverses nested steps so protected values can be found at any depth.
     */
    private Stream<StepResult> steps(ExecutableItem item) {
        return item.getSteps().stream().flatMap(step -> Stream.concat(Stream.of(step), steps(step)));
    }

    /**
     * Applies each step parameter's mode and redacts protected values from the surrounding result.
     * Masked values are saved in default mode so the report displays the replacement text verbatim.
     */
    private void hide(ExecutableItem root, List<String> secrets) {
        Stream.concat(Stream.of(root), steps(root)).forEach(item -> {
            item.getParameters().forEach(parameter -> replace(parameter::getValue, parameter::setValue, secrets));
            Optional.ofNullable(item.getStatusDetails()).ifPresent(details -> hide(details, secrets));
        });
        steps(root).forEach(step -> {
            replace(step::getName, step::setName, secrets);
            step.setParameters(step.getParameters().stream()
                    .filter(parameter -> parameter.getMode() != Parameter.Mode.HIDDEN)
                    .toList());
            step.getParameters().stream()
                    .filter(parameter -> parameter.getMode() == Parameter.Mode.MASKED)
                    .forEach(parameter -> parameter.setValue(MASK).setMode(Parameter.Mode.DEFAULT));
        });
    }

    /**
     * Redacts values from diagnostic text that may repeat step arguments.
     */
    private void hide(StatusDetails details, List<String> secrets) {
        replace(details::getMessage, details::setMessage, secrets);
        replace(details::getTrace, details::setTrace, secrets);
        replace(details::getActual, details::setActual, secrets);
        replace(details::getExpected, details::setExpected, secrets);
    }

    /**
     * Rewrites a text of the Allure model without the secrets, leaving an absent text absent.
     */
    private void replace(Supplier<String> source, Consumer<String> target, List<String> secrets) {
        Optional.ofNullable(source.get()).ifPresent(text -> target.accept(
                secrets.stream().reduce(text, (hidden, secret) -> hidden.replace(secret, MASK))
        ));
    }
}
