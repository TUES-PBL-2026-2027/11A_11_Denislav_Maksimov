package bg.elsys.clinic.domain;

import org.junit.jupiter.api.Test;

import static bg.elsys.clinic.domain.AppointmentStatus.*;
import static org.assertj.core.api.Assertions.assertThat;

class AppointmentStatusTest {

    @Test
    void bookedCanBeConfirmedCancelledOrMarkedNoShow() {
        assertThat(BOOKED.nextStates()).containsExactlyInAnyOrder(CONFIRMED, CANCELLED, NO_SHOW);
    }

    @Test
    void confirmedCanBeCompletedCancelledOrMarkedNoShow() {
        assertThat(CONFIRMED.nextStates()).containsExactlyInAnyOrder(COMPLETED, CANCELLED, NO_SHOW);
    }

    @Test
    void finalStatesAllowNoMove() {
        for (AppointmentStatus status : new AppointmentStatus[]{COMPLETED, CANCELLED, NO_SHOW}) {
            assertThat(status.nextStates()).isEmpty();
            assertThat(status.isActive()).isFalse();
        }
    }

    @Test
    void onlyBookedAndConfirmedOccupyTheDoctor() {
        assertThat(BOOKED.isActive()).isTrue();
        assertThat(CONFIRMED.isActive()).isTrue();
    }

    @Test
    void cannotSkipConfirmationToCompletion() {
        assertThat(BOOKED.canMoveTo(COMPLETED)).isFalse();
    }
}
