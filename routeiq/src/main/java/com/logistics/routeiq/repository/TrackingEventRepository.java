package com.logistics.routeiq.repository;

import com.logistics.routeiq.entity.TrackingEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TrackingEventRepository extends JpaRepository<TrackingEvent, Long> {

    /** All events for one parcel, oldest first. */
    List<TrackingEvent> findByParcelIdOrderByOccurredAtAsc(Long parcelId);
}
