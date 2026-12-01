package com.logistics.routeiq.parcel.service;

import com.logistics.routeiq.parcel.dto.Member2Dtos.PodSummaryDto;
import java.util.Optional;

/**
 * Cross-module read port implemented by Member 4 to expose approved Proof of Delivery details
 * to Member 2's ParcelDetails view without creating circular package dependencies.
 */
public interface PodLookupPort {
	Optional<PodSummaryDto> findByParcelId(Long parcelId);
}
