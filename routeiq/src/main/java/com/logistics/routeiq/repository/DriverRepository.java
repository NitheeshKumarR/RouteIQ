package com.logistics.routeiq.repository;

import com.logistics.routeiq.model.Driver;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DriverRepository extends JpaRepository<Driver, Long> {
}
