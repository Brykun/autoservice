package ua.autoservice;

import com.google.inject.Guice;
import com.google.inject.Injector;

public class Main {
    public static void main(String[] args) {
        Injector injector = Guice.createInjector(new AutoServiceModule());
        WorkOrder workOrder = injector.getInstance(WorkOrder.class);
        workOrder.initialize();
        AutoServiceWebView view = new AutoServiceWebView();
        AutoServiceController controller = new AutoServiceController(workOrder, view);
        WebServer server = injector.getInstance(WebServer.class);
        server.start(controller, 8080);
    }
}
