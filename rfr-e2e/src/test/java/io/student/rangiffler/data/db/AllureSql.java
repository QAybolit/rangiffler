package io.student.rangiffler.data.db;

import com.p6spy.engine.common.StatementInformation;
import com.p6spy.engine.event.SimpleJdbcEventListener;
import io.qameta.allure.Allure;
import io.qameta.allure.AllureLifecycle;
import io.qameta.allure.AttachmentOptions;
import io.qameta.allure.model.Status;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Attaches every SQL statement that p6spy sees to the running Allure step, fixture or test, together with the failure of the statement, and marks the running step failed or passed.
 */
public final class AllureSql extends SimpleJdbcEventListener {

    private final AllureLifecycle lifecycle;

    /**
     * Creates the listener on the Allure lifecycle of the run.
     */
    public AllureSql() {
        this(Allure.getLifecycle());
    }

    AllureSql(AllureLifecycle lifecycle) {
        this.lifecycle = lifecycle;
    }

    /**
     * Attaches the statement with its values and sets the status of the running step, where a failed step stays failed after later successful statements; p6spy passes a {@code null} error for a successful one.
     */
    @Override
    public void onAfterAnyExecute(StatementInformation statement, long nanos, SQLException error) {
        Optional<SQLException> failure = Optional.ofNullable(error);
        String sql = statement.getSqlWithValues().strip();
        attach(
                failure.isPresent() ? "SQL error" : "SQL",
                failure.map(thrown -> sql + "\n\n" + thrown).orElse(sql)
        );
        mark(failure.isPresent());
    }

    private void attach(String name, String text) {
        lifecycle.addAttachment(
                name,
                "text/plain",
                new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)),
                AttachmentOptions.withFileExtension(".sql")
        );
    }

    /**
     * Sets the status of the running step, keeping a step that is already failed as failed.
     */
    private void mark(boolean failed) {
        lifecycle.updateStep(step -> step.setStatus(
                failed || step.getStatus() == Status.FAILED ? Status.FAILED : Status.PASSED
        ));
    }
}
