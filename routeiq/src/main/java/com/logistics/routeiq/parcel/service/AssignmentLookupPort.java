package com.logistics.routeiq.parcel.service;

import java.util.Optional;

/**
 * Cross-module read port implemented by Member 3 to supply vehicle plate for an assignment
 * without creating circular dependencies between parcel and dispatch modules.
 */
public interface AssignmentLookupPort {
	Optional<String> findVehiclePlateByAssignmentId(Long assignmentId);
}
