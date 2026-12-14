package ua.autoservice;

import com.google.inject.Inject;
import io.javalin.Javalin;
import java.util.Map;

public class JavalinWebServer implements WebServer {
    private final Javalin app;
    private final AutoServiceController controller;
    private final AutoServiceWebView view;

    @Inject
    public JavalinWebServer(AutoServiceController controller, AutoServiceWebView view) {
        this.controller = controller;
        this.view = view;
        this.app = Javalin.create(config ->
                config.staticFiles.add("/public"));

        app.get("/api/autoservice", ctx -> {
            AutoServiceWebView.HttpResponse response = view.forList(controller.list());
            ctx.status(response.getStatus()).json(response.getBody());
        });
        app.post("/api/autoservice", ctx -> {
            try {
                Map<String, Object> body = parseBody(ctx.body());
                AutoServiceWebView.HttpResponse response = view.forCreate(controller.create(body));
                ctx.status(response.getStatus()).json(response.getBody());
            } catch (IllegalArgumentException exception) {
                AutoServiceWebView.HttpResponse response = view.forCreate(invalidResult(exception));
                ctx.status(response.getStatus()).json(response.getBody());
            }
        });
        app.put("/api/autoservice/{id}", ctx -> {
            try {
                Map<String, Object> body = parseBody(ctx.body());
                AutoServiceWebView.HttpResponse response =
                        view.forUpdate(controller.update(ctx.pathParam("id"), body));
                ctx.status(response.getStatus()).json(response.getBody());
            } catch (IllegalArgumentException exception) {
                AutoServiceWebView.HttpResponse response = view.forUpdate(invalidResult(exception));
                ctx.status(response.getStatus()).json(response.getBody());
            }
        });
        app.delete("/api/autoservice/{id}", ctx -> {
            AutoServiceWebView.HttpResponse response =
                    view.forDelete(controller.delete(ctx.pathParam("id")));
            ctx.status(response.getStatus()).json(response.getBody());
        });
    }

    private static WorkOrder.OperationResult invalidResult(Exception exception) {
        return new WorkOrder.OperationResult(false, exception.getMessage(), null, null,
                WorkOrder.StatusKind.INVALID);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> parseBody(String json) {
        if (json == null || json.trim().isEmpty()) return Map.of();
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper =
                    new com.fasterxml.jackson.databind.ObjectMapper();
            return mapper.readValue(json, Map.class);
        } catch (Exception exception) {
            throw new IllegalArgumentException("Некоректне JSON-тело запиту");
        }
    }

    public Javalin getApp() {
        return app;
    }

    @Override
    public void start(int port) {
        app.start(port);
    }

    @Override
    public void stop() {
        app.stop();
    }
}
