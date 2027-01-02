package io.student.rangiffler.data.db;

import com.p6spy.engine.common.ConnectionInformation;
import com.p6spy.engine.common.PreparedStatementInformation;
import io.qameta.allure.AllureExternalKey;
import io.qameta.allure.AllureLifecycle;
import io.qameta.allure.AllureResultsWriter;
import io.qameta.allure.model.Status;
import io.qameta.allure.model.StepResult;
import io.qameta.allure.model.TestResult;
import io.qameta.allure.model.TestResultContainer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Checks on an Allure lifecycle of its own that {@link AllureSql} attaches an executed statement to the running step.
 */
@DisplayName("AllureSql attaches a statement to the running Allure step")
class AllureSqlTest {

    @Test
    @DisplayName("Attaches the SQL with its values to the running step")
    void shouldAttachSqlWithValuesToRunningStep() throws SQLException {
        PreparedStatementInformation statement = statement("select id from grebe where name = ?");
        statement.setParameterValue(1, "quokka-73");
        Map<String, String> contents = new HashMap<>();
        StepResult step = logged(statement, null, contents);
        assertEquals(
                "select id from grebe where name = 'quokka-73'",
                contents.get(step.getAttachments().getFirst().getSource()),
                "The SQL with its values was not attached to the running step"
        );
    }

    @Test
    @DisplayName("Does not add a step of its own")
    void shouldNotAddStepOfItsOwn() {
        assertEquals(
                0,
                logged(statement("delete from ocelot"), null, new HashMap<>()).getSteps().size(),
                "A step of its own was not expected for a statement"
        );
    }

    @Test
    @DisplayName("Names the attachment of a failed query as an error")
    void shouldNameAttachmentOfFailedQueryAsError() {
        assertEquals(
                "SQL error",
                logged(statement("select from narwhal"), new SQLException("Syntax error near narwhal"), new HashMap<>())
                        .getAttachments()
                        .getFirst()
                        .getName(),
                "The attachment of a failed query was not named as an error"
        );
    }

    @Test
    @DisplayName("Keeps the failure next to the SQL")
    void shouldKeepFailureNextToSql() {
        Map<String, String> contents = new HashMap<>();
        StepResult step = logged(statement("insert into lynx values (19)"), new SQLException("Duplicate entry 'lynx-19'"), contents);
        assertEquals(
                "insert into lynx values (19)\n\njava.sql.SQLException: Duplicate entry 'lynx-19'",
                contents.get(step.getAttachments().getFirst().getSource()),
                "The failure was not kept next to the SQL"
        );
    }

    @Test
    @DisplayName("Marks the running step failed for a failed query")
    void shouldMarkRunningStepFailedForFailedQuery() {
        assertEquals(
                Status.FAILED,
                logged(statement("update tapir set id = 8"), new SQLException("Lock wait timeout on tapir"), new HashMap<>())
                        .getStatus(),
                "The step of a failed query was not failed"
        );
    }

    @Test
    @DisplayName("Marks the running step passed for a successful query")
    void shouldMarkRunningStepPassedForSuccessfulQuery() {
        assertEquals(
                Status.PASSED,
                logged(statement("select id from okapi"), null, new HashMap<>()).getStatus(),
                "The step of a successful query was not passed"
        );
    }

    @Test
    @DisplayName("Keeps the step failed after a later successful query")
    void shouldKeepStepFailedAfterLaterSuccessfulQuery() {
        assertEquals(
                Status.FAILED,
                logged(listener -> {
                    listener.onAfterAnyExecute(statement("delete from dingo"), 3_118_000L, new SQLException("Table dingo is locked"));
                    listener.onAfterAnyExecute(statement("select id from civet"), 1_904_000L, null);
                }, new HashMap<>()).getStatus(),
                "A later successful query hid the failure of the step"
        );
    }

    private static PreparedStatementInformation statement(String sql) {
        return new PreparedStatementInformation(ConnectionInformation.fromDataSource(new DriverManagerDataSource()), sql);
    }

    private static StepResult logged(PreparedStatementInformation statement, SQLException error, Map<String, String> contents) {
        return logged(listener -> listener.onAfterAnyExecute(statement, 4_217_000L, error), contents);
    }

    private static StepResult logged(Consumer<AllureSql> queries, Map<String, String> contents) {
        Map<String, TestResult> results = new HashMap<>();
        AllureLifecycle lifecycle = new AllureLifecycle(new AllureResultsWriter() {
            @Override
            public void write(TestResult result) {
                results.put(result.getName(), result);
            }

            @Override
            public void write(TestResultContainer container) {
            }

            @Override
            public void write(String source, InputStream attachment) {
                try {
                    contents.put(source, new String(attachment.readAllBytes(), StandardCharsets.UTF_8));
                } catch (IOException exception) {
                    throw new UncheckedIOException("Cannot read the attachment " + source, exception);
                }
            }
        });
        AllureExternalKey key = AllureExternalKey.random(AllureSqlTest.class);
        lifecycle.scheduleTest(key, new TestResult().setUuid(UUID.randomUUID().toString()).setName("probe"));
        lifecycle.startTest(key);
        lifecycle.startStep(new StepResult().setName("running"));
        queries.accept(new AllureSql(lifecycle));
        lifecycle.stopStep();
        lifecycle.stopTest(key);
        lifecycle.writeTest(key);
        return results.get("probe").getSteps().getFirst();
    }
}
