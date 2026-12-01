package com.logistics.routeiq.operations.repository;

import com.logistics.routeiq.operations.model.ProofOfDelivery;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProofOfDeliveryRepository extends JpaRepository<ProofOfDelivery, Long> {
	Optional<ProofOfDelivery> findByParcelId(Long parcelId);
	boolean existsByParcelId(Long parcelId);
}
