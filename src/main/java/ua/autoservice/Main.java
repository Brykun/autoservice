package ua.autoservice;

import com.google.inject.Guice;
import com.google.inject.Injector;

public class Main {
    public static void main(String[] args) {
        Injector injector = Guice.createInjector(new AutoServiceModule());
        WebServer server = injector.getInstance(WebServer.class);
        server.start(8080);
    }
}
