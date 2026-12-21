package edu.university.eventreg.session;

import java.util.Objects;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * A conference session with a limited number of seats.
 *
 * <p>Thread-safe: seats are guarded by a {@link Semaphore} holding one permit per seat,
 * so no matter how many threads call {@link #tryReserveSeat()} at once, at most
 * {@code capacity} reservations can succeed.</p>
 */
public final class Session {

    private final String id;
    private final String title;
    private final int capacity;
    private final Semaphore seats;
    private final AtomicInteger reservedSeats = new AtomicInteger();

    public Session(String id, String title, int capacity) {
        this.id = requireText(id, "id");
        this.title = requireText(title, "title");
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive, was " + capacity);
        }
        this.capacity = capacity;
        this.seats = new Semaphore(capacity, true);
    }

    /**
     * Atomically takes one seat if any are left. Never blocks.
     *
     * @return true if a seat was reserved, false if the session is full
     */
    public boolean tryReserveSeat() {
        if (seats.tryAcquire()) {
            reservedSeats.incrementAndGet();
            return true;
        }
        return false;
    }

    /** Gives back a previously reserved seat. Ignored if no seat is reserved. */
    public void releaseSeat() {
        int before = reservedSeats.getAndUpdate(n -> n > 0 ? n - 1 : 0);
        if (before > 0) {
            seats.release();
        }
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public int getCapacity() {
        return capacity;
    }

    public int getAvailableSeats() {
        return seats.availablePermits();
    }

    public boolean isFull() {
        return getAvailableSeats() == 0;
    }

    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name + " must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value;
    }

    @Override
    public String toString() {
        return "Session[" + id + " '" + title + "' " + getAvailableSeats() + "/" + capacity + " free]";
    }
}
