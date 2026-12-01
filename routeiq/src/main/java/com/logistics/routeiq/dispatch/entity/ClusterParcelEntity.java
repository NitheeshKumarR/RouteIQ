package com.logistics.routeiq.dispatch.entity;

import com.logistics.routeiq.parcel.model.Parcel;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "cluster_parcels",
		uniqueConstraints = @UniqueConstraint(name = "uk_cluster_parcel", columnNames = {"cluster_id", "parcel_id"}))
public class ClusterParcelEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "cluster_id", nullable = false)
	private ClusterEntity cluster;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "parcel_id", nullable = false)
	private Parcel parcel;

	@Column(nullable = false, updatable = false)
	private LocalDateTime addedAt = LocalDateTime.now();

	protected ClusterParcelEntity() {}

	public ClusterParcelEntity(ClusterEntity cluster, Parcel parcel) {
		this.cluster = cluster;
		this.parcel = parcel;
	}

	public Long getId() { return id; }
	public ClusterEntity getCluster() { return cluster; }
	public Parcel getParcel() { return parcel; }
	public LocalDateTime getAddedAt() { return addedAt; }
}
