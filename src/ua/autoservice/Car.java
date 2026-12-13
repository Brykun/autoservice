package ua.autoservice;

public class Car {
    private final String make;
    private final String model;
    private final String registrationNumber;

    public Car(String make, String model, String registrationNumber) {
        if (make == null || make.trim().isEmpty()
                || model == null || model.trim().isEmpty()
                || registrationNumber == null || !registrationNumber.matches("DEMO-[0-9]{3}")) {
            throw new IllegalArgumentException("Некоректні дані автомобіля");
        }
        this.make = make.trim();
        this.model = model.trim();
        this.registrationNumber = registrationNumber;
    }

    public String getMake() { return make; }
    public String getModel() { return model; }
    public String getRegistrationNumber() { return registrationNumber; }
}
