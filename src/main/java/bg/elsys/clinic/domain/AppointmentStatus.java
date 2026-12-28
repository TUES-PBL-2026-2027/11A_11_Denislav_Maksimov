package bg.elsys.clinic.domain;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * Where an appointment is in its life. The allowed moves are listed in {@link #nextStates()}.
 * The appointment itself checks them, so no code can set a status that skips a step.
 */
public enum AppointmentStatus {
    BOOKED,
    CONFIRMED,
    COMPLETED,
    CANCELLED,
    NO_SHOW;

    /** The bookings that still take up the doctor's time. */
    public static final Set<AppointmentStatus> ACTIVE = Collections.unmodifiableSet(EnumSet.of(BOOKED, CONFIRMED));

    /** The states this one may move to. The final states allow no move at all. */
    public Set<AppointmentStatus> nextStates() {
        return switch (this) {
            case BOOKED -> EnumSet.of(CONFIRMED, CANCELLED, NO_SHOW);
            case CONFIRMED -> EnumSet.of(COMPLETED, CANCELLED, NO_SHOW);
            case COMPLETED, CANCELLED, NO_SHOW -> EnumSet.noneOf(AppointmentStatus.class);
        };
    }

    public boolean canMoveTo(AppointmentStatus target) {
        return nextStates().contains(target);
    }

    /** The Bulgarian name shown to the user. */
    public String label() {
        return switch (this) {
            case BOOKED -> "записан";
            case CONFIRMED -> "потвърден";
            case COMPLETED -> "приключен";
            case CANCELLED -> "отменен";
            case NO_SHOW -> "неявил се";
        };
    }

    /** A booking that still takes up the doctor's time. */
    public boolean isActive() {
        return ACTIVE.contains(this);
    }
}
