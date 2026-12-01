package com.logistics.routeiq.parcel.repository;

import com.logistics.routeiq.parcel.model.DeliveryAddress;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryAddressRepository extends JpaRepository<DeliveryAddress, Long> {
	List<DeliveryAddress> findByCustomerIdAndSavedAddressTrueAndActiveTrueOrderByUpdatedAtDesc(Long customerId);
	Optional<DeliveryAddress> findByIdAndCustomerIdAndSavedAddressTrueAndActiveTrue(Long id, Long customerId);
}
