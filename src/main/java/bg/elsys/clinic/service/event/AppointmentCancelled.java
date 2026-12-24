package bg.elsys.clinic.service.event;

import java.time.LocalDateTime;

/**
 * Published when an appointment is cancelled, so that the waiting list can offer the freed time.
 */
public record AppointmentCancelled(Long doctorId, LocalDateTime startsAt) {
}
