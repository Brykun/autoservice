package ua.autoservice;

import com.google.inject.Inject;
import io.javalin.Javalin;
import java.util.Map;

public class JavalinWebServer implements WebServer {
    private final Javalin app;

    @Inject
    public JavalinWebServer() {
        this.app = Javalin.create(config ->
                config.staticFiles.add("/public"));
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
    public void start(AutoServiceController controller, int port) {
        app.get("/api/autoservice", ctx -> writeResponse(ctx, controller.list()));
        app.post("/api/autoservice", ctx -> {
            try {
                writeResponse(ctx, controller.create(parseBody(ctx.body())));
            } catch (IllegalArgumentException exception) {
                writeResponse(ctx, controller.invalidRequest(exception.getMessage()));
            }
        });
        app.put("/api/autoservice/{id}", ctx -> {
            try {
                writeResponse(ctx, controller.update(ctx.pathParam("id"), parseBody(ctx.body())));
            } catch (IllegalArgumentException exception) {
                writeResponse(ctx, controller.invalidRequest(exception.getMessage()));
            }
        });
        app.delete("/api/autoservice/{id}", ctx ->
                writeResponse(ctx, controller.delete(ctx.pathParam("id"))));
        app.start(port);
    }

    private static void writeResponse(io.javalin.http.Context context,
                                      AutoServiceWebView.HttpResponse response) {
        context.status(response.getStatus()).json(response.getBody());
    }

    @Override
    public void stop() {
        app.stop();
    }
}
