package controller;

public class TimedResult<T> {
    private final T value;
    private final double elapsedMilliseconds;

    public TimedResult(T value, double elapsedMilliseconds) {
        this.value = value;
        this.elapsedMilliseconds = elapsedMilliseconds;
    }

    public T getValue() { return value; }
    public double getElapsedMilliseconds() { return elapsedMilliseconds; }
}
