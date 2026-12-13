package ua.autoservice;

import com.google.inject.AbstractModule;
import com.google.inject.Provides;
import com.google.inject.Singleton;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class AutoServiceModule extends AbstractModule {
    @Override
    protected void configure() {
        bind(IWorkOrderRepository.class).to(SqliteWorkOrderRepository.class).in(Singleton.class);
    }

    @Provides
    Connection provideConnection() throws SQLException {
        Connection connection = DriverManager.getConnection("jdbc:sqlite:target/autoservice.db");
        connection.createStatement().execute("PRAGMA foreign_keys = ON");
        return connection;
    }
}
