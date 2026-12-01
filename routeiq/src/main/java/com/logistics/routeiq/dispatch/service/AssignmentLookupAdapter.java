package com.logistics.routeiq.dispatch.service;

import com.logistics.routeiq.dispatch.repository.AssignmentRepository;
import com.logistics.routeiq.parcel.service.AssignmentLookupPort;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class AssignmentLookupAdapter implements AssignmentLookupPort {

	private final AssignmentRepository assignmentRepository;

	public AssignmentLookupAdapter(AssignmentRepository assignmentRepository) {
		this.assignmentRepository = assignmentRepository;
	}

	@Override
	public Optional<String> findVehiclePlateByAssignmentId(Long assignmentId) {
		if (assignmentId == null) return Optional.empty();
		return assignmentRepository.findById(assignmentId)
				.map(a -> a.getVehicle().getRegistrationNumber());
	}
}
