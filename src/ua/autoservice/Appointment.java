package ua.autoservice;

public class Appointment {
    private final CarOwner owner;
    private final Car car;
    private final String reason;
    private final String desiredTime;

    public Appointment(CarOwner owner, Car car, String reason, String desiredTime) {
        this.owner = owner;
        this.car = car;
        this.reason = reason == null ? "" : reason.trim();
        this.desiredTime = desiredTime == null ? "" : desiredTime.trim();
    }

    public boolean isComplete() {
        return owner != null && car != null
                && reason != null && !reason.trim().isEmpty()
                && desiredTime != null && !desiredTime.trim().isEmpty();
    }

    public CarOwner getOwner() { return owner; }
    public Car getCar() { return car; }
    public String getReason() { return reason; }
    public String getDesiredTime() { return desiredTime; }
}
