package com.logistics.routeiq;

import com.logistics.routeiq.entity.ParcelStatus;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for ParcelStatus transition rules.
 * These run without Spring context – just the enum.
 *
 * Run in STS Eclipse: right-click → Run As → JUnit Test.
 * Run in PowerShell:  cd routeiq && mvnw test -pl .
 */
class ParcelStatusTransitionTest {

    @Test
    void created_can_be_assigned() {
        assertThat(ParcelStatus.CREATED.canTransitionTo(ParcelStatus.ASSIGNED)).isTrue();
    }

    @Test
    void created_can_be_cancelled() {
        assertThat(ParcelStatus.CREATED.canTransitionTo(ParcelStatus.CANCELLED)).isTrue();
    }

    @Test
    void created_cannot_be_delivered_directly() {
        assertThat(ParcelStatus.CREATED.canTransitionTo(ParcelStatus.DELIVERED)).isFalse();
    }

    @Test
    void in_transit_can_be_delayed_or_delivered() {
        assertThat(ParcelStatus.IN_TRANSIT.canTransitionTo(ParcelStatus.DELAYED)).isTrue();
        assertThat(ParcelStatus.IN_TRANSIT.canTransitionTo(ParcelStatus.DELIVERED)).isTrue();
    }

    @Test
    void delivered_is_terminal() {
        assertThat(ParcelStatus.DELIVERED.isTerminal()).isTrue();
        for (ParcelStatus next : ParcelStatus.values()) {
            assertThat(ParcelStatus.DELIVERED.canTransitionTo(next)).isFalse();
        }
    }

    @Test
    void cancelled_is_terminal() {
        assertThat(ParcelStatus.CANCELLED.isTerminal()).isTrue();
    }

    @Test
    void in_transit_can_be_reassigned_via_assigned() {
        // After reassignment parcel goes back to ASSIGNED
        assertThat(ParcelStatus.IN_TRANSIT.canTransitionTo(ParcelStatus.ASSIGNED)).isTrue();
    }

    @Test
    void all_statuses_have_labels() {
        for (ParcelStatus s : ParcelStatus.values()) {
            assertThat(s.label()).isNotBlank();
        }
    }
}
