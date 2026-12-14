package ua.autoservice;

public abstract class Person {
    protected final String fullName;

    protected Person(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException("ПІБ не може бути порожнім");
        }
        this.fullName = fullName.trim();
    }

    public final String getFullName() {
        return fullName;
    }

    public abstract String getRole();
}
