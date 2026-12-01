package com.logistics.routeiq.dispatch.entity;

import com.logistics.routeiq.parcel.model.Parcel;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "route_stops",
		uniqueConstraints = @UniqueConstraint(name = "uk_route_parcel", columnNames = {"route_id", "parcel_id"}))
public class RouteStopEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "route_id", nullable = false)
	private RouteEntity route;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "parcel_id", nullable = false)
	private Parcel parcel;

	@Column(nullable = false)
	private int stopOrder;

	@Column(nullable = false)
	private double latitude;

	@Column(nullable = false)
	private double longitude;

	@Column(length = 40)
	private String estimatedArrival;

	@Column
	private LocalDateTime actualArrivalAt;

	@Column
	private LocalDateTime completedAt;

	/** PENDING, ARRIVED, COMPLETED, FAILED, SKIPPED */
	@Column(nullable = false, length = 20)
	private String status = "PENDING";

	public Long getId() { return id; }
	public RouteEntity getRoute() { return route; }
	public void setRoute(RouteEntity route) { this.route = route; }
	public Parcel getParcel() { return parcel; }
	public void setParcel(Parcel parcel) { this.parcel = parcel; }
	public int getStopOrder() { return stopOrder; }
	public void setStopOrder(int stopOrder) { this.stopOrder = stopOrder; }
	public double getLatitude() { return latitude; }
	public void setLatitude(double latitude) { this.latitude = latitude; }
	public double getLongitude() { return longitude; }
	public void setLongitude(double longitude) { this.longitude = longitude; }
	public String getEstimatedArrival() { return estimatedArrival; }
	public void setEstimatedArrival(String estimatedArrival) { this.estimatedArrival = estimatedArrival; }
	public LocalDateTime getActualArrivalAt() { return actualArrivalAt; }
	public void setActualArrivalAt(LocalDateTime actualArrivalAt) { this.actualArrivalAt = actualArrivalAt; }
	public LocalDateTime getCompletedAt() { return completedAt; }
	public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
	public String getStatus() { return status; }
	public void setStatus(String status) { this.status = status; }
}
