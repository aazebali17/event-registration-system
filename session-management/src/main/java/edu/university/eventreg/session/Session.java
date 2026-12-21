package edu.university.eventreg.session;

/**
 * A conference session with a limited number of seats.
 * GREEN phase: the simplest code that makes the tests pass.
 */
public class Session {

    private String id;
    private String title;
    private int capacity;
    private int reserved;

    public Session(String id, String title, int capacity) {
        this.id = id;
        this.title = title;
        this.capacity = capacity;
    }

    public boolean tryReserveSeat() {
        if (reserved < capacity) {
            reserved++;
            return true;
        }
        return false;
    }

    public void releaseSeat() {
        if (reserved > 0) {
            reserved--;
        }
    }

    public int getCapacity() {
        return capacity;
    }

    public int getAvailableSeats() {
        return capacity - reserved;
    }
}
