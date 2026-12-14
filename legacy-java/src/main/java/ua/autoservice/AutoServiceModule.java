package ua.autoservice;

import com.google.inject.AbstractModule;
import com.google.inject.Provides;
import com.google.inject.Singleton;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class AutoServiceModule extends AbstractModule {
    private final Path databasePath;

    public AutoServiceModule() {
        this(Path.of("data", "autoservice.db"));
    }

    public AutoServiceModule(Path databasePath) {
        this.databasePath = databasePath.toAbsolutePath().normalize();
    }

    @Override
    protected void configure() {
        bind(IWorkOrderRepository.class).to(SqliteWorkOrderRepository.class).in(Singleton.class);
        bind(WebServer.class).to(JavalinWebServer.class).in(Singleton.class);
    }

    @Provides
    Connection provideConnection() throws SQLException {
        try {
            Files.createDirectories(databasePath.getParent());
        } catch (IOException exception) {
            throw new SQLException("Не вдалося створити каталог бази даних", exception);
        }
        return DriverManager.getConnection("jdbc:sqlite:" + databasePath);
    }
}
