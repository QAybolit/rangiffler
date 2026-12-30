package io.student.rangiffler.data.db;

import com.p6spy.engine.event.CompoundJdbcEventListener;
import com.p6spy.engine.event.DefaultEventListener;
import com.p6spy.engine.spy.P6DataSource;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.student.rangiffler.config.TestConfig;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;
import java.util.List;

/**
 * Test databases with their data sources and transaction managers.
 */
public enum Databases {

    AUTH(TestConfig.dbUrl() + "/rangiffler-auth"),
    API(TestConfig.dbUrl() + "/rangiffler-api");

    private final DataSource dataSource;
    private final PlatformTransactionManager transactionManager;

    /**
     * Creates a pooled data source whose statements p6spy reports to {@link AllureSql}, and a transaction manager for the JDBC URL.
     */
    Databases(String jdbcUrl) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(jdbcUrl);
        config.setUsername(TestConfig.dbUser());
        config.setPassword(TestConfig.dbPassword());
        config.setMaximumPoolSize(3);
        P6DataSource source = new P6DataSource(new HikariDataSource(config));
        source.setJdbcEventListenerFactory(
                () -> new CompoundJdbcEventListener(List.of(DefaultEventListener.INSTANCE, new AllureSql()))
        );
        this.dataSource = source;
        this.transactionManager = new DataSourceTransactionManager(dataSource);
    }

    public DataSource dataSource() {
        return dataSource;
    }

    public PlatformTransactionManager transactionManager() {
        return transactionManager;
    }
}
