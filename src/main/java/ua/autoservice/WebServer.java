package ua.autoservice;

public interface WebServer {
    void start(AutoServiceController controller, int port);
    void stop();
}
