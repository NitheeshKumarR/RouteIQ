package com.logistics.routeiq.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Vehicle record — owned by Member 1.
 * Statuses: AVAILABLE, IN_USE, MAINTENANCE, INACTIVE
 */
@Entity
@Table(name = "vehicles")
public class Vehicle {

	public enum VehicleType { BIKE, THREE_WHEELER, VAN, TRUCK, OTHER }
	public enum VehicleStatus { AVAILABLE, IN_USE, MAINTENANCE, INACTIVE }

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 30)
	private String registrationNumber;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private VehicleType vehicleType = VehicleType.VAN;

	@Column(length = 100)
	private String brand;

	@Column(length = 100)
	private String model;

	@Column
	private Integer manufacturingYear;

	@Column(length = 50)
	private String colour;

	@Column(length = 30)
	private String fuelType;

	/** Maximum load capacity in kilograms */
	@Column(nullable = false)
	private double maxLoadCapacityKg;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private VehicleStatus status = VehicleStatus.AVAILABLE;

	@Column
	private LocalDate insuranceExpiryDate;

	@Column
	private LocalDate fitnessCertificateExpiryDate;

	@Column
	private LocalDate pollutionCertificateExpiryDate;

	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt = LocalDateTime.now();

	@Column
	private LocalDateTime updatedAt = LocalDateTime.now();

	public Vehicle() {}

	@PreUpdate
	public void preUpdate() {
		this.updatedAt = LocalDateTime.now();
	}

	// Getters and setters

	public Long getId() { return id; }

	public String getRegistrationNumber() { return registrationNumber; }
	public void setRegistrationNumber(String registrationNumber) { this.registrationNumber = registrationNumber; }

	public VehicleType getVehicleType() { return vehicleType; }
	public void setVehicleType(VehicleType vehicleType) { this.vehicleType = vehicleType; }

	public String getBrand() { return brand; }
	public void setBrand(String brand) { this.brand = brand; }

	public String getModel() { return model; }
	public void setModel(String model) { this.model = model; }

	public Integer getManufacturingYear() { return manufacturingYear; }
	public void setManufacturingYear(Integer manufacturingYear) { this.manufacturingYear = manufacturingYear; }

	public String getColour() { return colour; }
	public void setColour(String colour) { this.colour = colour; }

	public String getFuelType() { return fuelType; }
	public void setFuelType(String fuelType) { this.fuelType = fuelType; }

	public double getMaxLoadCapacityKg() { return maxLoadCapacityKg; }
	public void setMaxLoadCapacityKg(double maxLoadCapacityKg) { this.maxLoadCapacityKg = maxLoadCapacityKg; }

	public VehicleStatus getStatus() { return status; }
	public void setStatus(VehicleStatus status) { this.status = status; }

	public LocalDate getInsuranceExpiryDate() { return insuranceExpiryDate; }
	public void setInsuranceExpiryDate(LocalDate insuranceExpiryDate) { this.insuranceExpiryDate = insuranceExpiryDate; }

	public LocalDate getFitnessCertificateExpiryDate() { return fitnessCertificateExpiryDate; }
	public void setFitnessCertificateExpiryDate(LocalDate fitnessCertificateExpiryDate) { this.fitnessCertificateExpiryDate = fitnessCertificateExpiryDate; }

	public LocalDate getPollutionCertificateExpiryDate() { return pollutionCertificateExpiryDate; }
	public void setPollutionCertificateExpiryDate(LocalDate pollutionCertificateExpiryDate) { this.pollutionCertificateExpiryDate = pollutionCertificateExpiryDate; }

	public LocalDateTime getCreatedAt() { return createdAt; }
	public LocalDateTime getUpdatedAt() { return updatedAt; }
}
