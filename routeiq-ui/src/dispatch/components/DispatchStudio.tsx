import React, { useCallback, useEffect, useMemo, useState } from 'react';
import type { Cluster, Assignment, Route, RouteOptimizationResult, CapacityCheckResponse } from '../types/dispatch.types';
import {
  autoAssignClusters,
  checkVehicleCapacity,
  confirmDispatch,
  createManualAssignment,
  fetchClusterDrivers,
  fetchClusterVehicles,
  fetchFleetVehicles,
  generateClusters,
  optimizeRouteForAssignment,
  type EligibleDriver,
  type FleetVehicle,
  type VehicleFit,
} from '../services/dispatchApi';
import { ZapIcon, ScaleIcon, CheckIcon, AlertTriangleIcon } from './Icons';

interface DispatchStudioProps {
  clusters: Cluster[];
  assignments: Assignment[];
  routes?: Route[];
  onRouteOptimized?: (res: RouteOptimizationResult) => void;
  onRefresh?: () => void;
  onNavigate?: (nav: string) => void;
  isBackendLive?: boolean;
}

export const DispatchStudio: React.FC<DispatchStudioProps> = ({
  clusters,
  assignments,
  onRouteOptimized,
  onRefresh,
  onNavigate,
  isBackendLive = false,
}) => {
  const readyClusters = useMemo(
    () => clusters.filter((c) => c.status === 'ACTIVE' || c.status === 'PENDING'),
    [clusters]
  );

  const [epsKm, setEpsKm] = useState<string>('4.5');
  const [selectedClusterId, setSelectedClusterId] = useState<number>(() => readyClusters[0]?.id || clusters[0]?.id || 0);
  const [selectedAssignmentId, setSelectedAssignmentId] = useState<number>(() => assignments[0]?.id || 0);
  const [fleetVehicles, setFleetVehicles] = useState<FleetVehicle[]>([]);
  const [clusterVehicles, setClusterVehicles] = useState<VehicleFit[]>([]);
  const [clusterDrivers, setClusterDrivers] = useState<EligibleDriver[]>([]);
  const [manualDriverId, setManualDriverId] = useState<number>(0);
  const [manualVehicleId, setManualVehicleId] = useState<number>(0);

  const [isBusy, setIsBusy] = useState(false);
  const [statusMsg, setStatusMsg] = useState('');
  const [errorMsg, setErrorMsg] = useState('');
  const [missingGeoTracking, setMissingGeoTracking] = useState<string[]>([]);
  const [lastOptResult, setLastOptResult] = useState<RouteOptimizationResult | null>(null);

  const [selectedVehicleId, setSelectedVehicleId] = useState<number>(() => assignments[0]?.vehicleId || 0);
  const [addedWeight, setAddedWeight] = useState<number>(50);
  const [addedVolume, setAddedVolume] = useState<number>(0.5);
  const [capacityResult, setCapacityResult] = useState<CapacityCheckResponse | null>(null);

  const loadFleet = useCallback(async () => {
    const vehicles = await fetchFleetVehicles();
    setFleetVehicles(vehicles);
    setSelectedVehicleId((prev) => {
      if (prev && vehicles.some((v) => v.id === prev)) return prev;
      return assignments[0]?.vehicleId || vehicles[0]?.id || 0;
    });
  }, [assignments]);

  const loadClusterOptions = useCallback(async (clusterId: number) => {
    if (!clusterId) {
      setClusterVehicles([]);
      setClusterDrivers([]);
      setManualVehicleId(0);
      setManualDriverId(0);
      return;
    }
    const [vehs, drvs] = await Promise.all([
      fetchClusterVehicles(clusterId).catch(() => []),
      fetchClusterDrivers(clusterId).catch(() => []),
    ]);
    setClusterVehicles(vehs);
    setClusterDrivers(drvs);

    const fitV = vehs.find((v) => v.fitsCluster && !v.hasExpiredDocuments) || vehs.find((v) => v.fitsCluster);
    setManualVehicleId((prev) => (prev && vehs.some((v) => v.vehicleId === prev) ? prev : fitV?.vehicleId || 0));

    const availD = drvs.find((d) => !d.busyWithActiveAssignment && d.availabilityStatus === 'AVAILABLE');
    setManualDriverId((prev) =>
      prev && drvs.some((d) => d.driverId === prev && !d.busyWithActiveAssignment) ? prev : availD?.driverId || 0
    );
  }, []);

  useEffect(() => {
    void loadFleet();
  }, [loadFleet]);

  useEffect(() => {
    if (readyClusters.length > 0 && !readyClusters.some((c) => c.id === selectedClusterId)) {
      setSelectedClusterId(readyClusters[0].id);
    } else if (readyClusters.length === 0 && clusters.length > 0 && !clusters.some((c) => c.id === selectedClusterId)) {
      setSelectedClusterId(clusters[0].id);
    }
  }, [clusters, readyClusters, selectedClusterId]);

  useEffect(() => {
    if (assignments.length > 0 && !assignments.some((a) => a.id === selectedAssignmentId)) {
      setSelectedAssignmentId(assignments[0].id);
    }
  }, [assignments, selectedAssignmentId]);

  useEffect(() => {
    void loadClusterOptions(selectedClusterId);
  }, [selectedClusterId, clusters, assignments, loadClusterOptions]);

  const activeCluster = clusters.find((c) => c.id === selectedClusterId) || null;
  const activeClusterIsAssignable = activeCluster
    ? activeCluster.status === 'ACTIVE' || activeCluster.status === 'PENDING'
    : false;

  const selectedManualVehicle = clusterVehicles.find((v) => v.vehicleId === manualVehicleId) || null;
  const selectedFleetVehicle = fleetVehicles.find((v) => v.id === selectedVehicleId) || null;
  const activeAssignmentForSelectedVehicle = assignments.find(
    (a) => a.vehicleId === selectedVehicleId && !['COMPLETED', 'CANCELLED', 'REASSIGNED'].includes(a.status)
  ) || null;

  const runAction = async (fn: () => Promise<void>) => {
    setIsBusy(true);
    setErrorMsg('');
    setStatusMsg('');
    setMissingGeoTracking([]);
    try {
      await fn();
      onRefresh?.();
      await loadFleet();
      if (selectedClusterId) {
        await loadClusterOptions(selectedClusterId);
      }
    } catch (e) {
      setErrorMsg(e instanceof Error ? e.message : 'Operation failed.');
    } finally {
      setIsBusy(false);
    }
  };

  const handleGenerateClusters = () =>
    runAction(async () => {
      const parsedEps = Number(epsKm);
      const res = await generateClusters(Number.isFinite(parsedEps) && parsedEps > 0 ? parsedEps : undefined);
      if (res.clustersCreated > 0) {
        setSelectedClusterId(res.clusters[0].id);
        setStatusMsg(
          `Created ${res.clustersCreated} cluster(s) covering ${res.parcelsClustered} parcel(s).`
          + (res.needsGeocodingCount > 0 ? ` (${res.needsGeocodingCount} parcel(s) still need coordinates.)` : '')
        );
      } else if (res.needsGeocodingCount > 0) {
        setMissingGeoTracking(res.needsGeocodingTrackingNumbers || []);
        setErrorMsg(
          `0 clusters created: ${res.needsGeocodingCount} unassigned parcel(s) are missing latitude/longitude coordinates.`
        );
      } else {
        setStatusMsg('All eligible CREATED parcels are already clustered or assigned.');
      }
      if (res.needsGeocodingCount > 0) {
        setMissingGeoTracking(res.needsGeocodingTrackingNumbers || []);
      }
    });

  const handleAutoAssign = () =>
    runAction(async () => {
      const created = await autoAssignClusters();
      if (created.length > 0) {
        setSelectedAssignmentId(created[0].id);
        setSelectedVehicleId(created[0].vehicleId);
        setStatusMsg(`Auto-assigned ${created.length} cluster(s) to available drivers & vehicles.`);
        return;
      }

      if (readyClusters.length === 0) {
        setErrorMsg('No unassigned ACTIVE/PENDING clusters are ready. Click "Generate Clusters (DBSCAN)" first.');
        return;
      }
      const availVehicles = fleetVehicles.filter((v) => v.status === 'AVAILABLE');
      const availDrivers = clusterDrivers.filter(
        (d) => !d.busyWithActiveAssignment && d.availabilityStatus === 'AVAILABLE'
      );
      if (availDrivers.length === 0) {
        setErrorMsg('Auto-assign skipped: no approved driver currently has AVAILABLE status.');
      } else if (availVehicles.length === 0) {
        setErrorMsg('Auto-assign skipped: no fleet vehicle currently has AVAILABLE status.');
      } else {
        setErrorMsg('Auto-assign skipped: no AVAILABLE vehicle has sufficient payload capacity for the ready cluster.');
      }
    });

  const handleManualAssign = () =>
    runAction(async () => {
      if (!selectedClusterId || !manualDriverId || !manualVehicleId) {
        throw new Error('Select a ready cluster, eligible driver, and suitable vehicle.');
      }
      const asg = await createManualAssignment({
        clusterId: selectedClusterId,
        driverId: manualDriverId,
        vehicleId: manualVehicleId,
      });
      setSelectedAssignmentId(asg.id);
      setSelectedVehicleId(asg.vehicleId);
      setStatusMsg(`Assigned ${asg.clusterName} to ${asg.driverName} (${asg.vehiclePlate}).`);
    });

  const handleOptimize = () =>
    runAction(async () => {
      if (!selectedAssignmentId) {
        throw new Error('Select an assignment first to optimize its route.');
      }
      const result = await optimizeRouteForAssignment(selectedAssignmentId);
      setLastOptResult(result);
      onRouteOptimized?.(result);
      setStatusMsg(`Generated optimized route ${result.routeCode} via Nearest Neighbor + 2-Opt.`);
    });

  const handleConfirmDispatch = () =>
    runAction(async () => {
      if (!selectedAssignmentId) throw new Error('Select an assignment to confirm dispatch.');
      const res = await confirmDispatch(selectedAssignmentId);
      setStatusMsg(`Dispatch confirmed for ${res.assignmentCode} (${res.status}).`);
    });

  const handleCapacityCheck = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg('');
    if (!selectedVehicleId) {
      setErrorMsg('Select a registered vehicle to validate capacity.');
      return;
    }
    try {
      const res = await checkVehicleCapacity({
        vehicleId: selectedVehicleId,
        addedWeightKg: Number(addedWeight),
        addedVolumeM3: Number(addedVolume),
        addedParcelsCount: 1,
      });
      setCapacityResult(res);
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : 'Capacity check failed.');
    }
  };

  const formatVehicleSpec = (v: {
    registrationNumber: string;
    vehicleType: string;
    brand?: string;
    model?: string;
    manufacturingYear?: number;
  }) => {
    const make = [v.brand, v.model].filter(Boolean).join(' ');
    const year = v.manufacturingYear ? `, ${v.manufacturingYear}` : '';
    return `${v.registrationNumber} · ${v.vehicleType}${make ? ` (${make}${year})` : ''}`;
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="dispatch-studio-card" style={{ marginTop: 0 }}>
        <div className="dispatch-studio-header">
          <div style={{ display: 'flex', alignItems: 'center', gap: 12, flexWrap: 'wrap' }}>
            <span className="dispatch-studio-badge">Dispatch Optimization Console</span>
            <span className="status-pill status-pill-info">
              {readyClusters.length} Ready Cluster(s) · {fleetVehicles.filter((v) => v.status === 'AVAILABLE').length} Available Vehicle(s)
            </span>
          </div>

          <div className="dispatch-studio-actions">
            <span
              style={{
                display: 'inline-flex',
                alignItems: 'center',
                gap: 6,
                fontSize: '0.78rem',
                fontWeight: 600,
                padding: '4px 10px',
                borderRadius: 999,
                backgroundColor: isBackendLive ? 'var(--color-success-soft)' : 'var(--color-warning-soft)',
                color: isBackendLive ? '#087A51' : '#A96100',
              }}
            >
              <span style={{ width: 7, height: 7, borderRadius: '50%', backgroundColor: isBackendLive ? '#16B979' : '#F59A18' }} />
              {isBackendLive ? 'Backend API: Live' : 'Backend: Offline / No Data'}
            </span>
          </div>
        </div>

        {errorMsg && (
          <div style={{ padding: 12, marginBottom: 14, borderRadius: 10, background: 'var(--color-danger-soft)', color: '#B72B3D', fontSize: 13 }}>
            <div>{errorMsg}</div>
            {missingGeoTracking.length > 0 && (
              <div style={{ marginTop: 6, display: 'flex', alignItems: 'center', gap: 10, flexWrap: 'wrap' }}>
                <span>Parcels missing coordinates: <strong>{missingGeoTracking.join(', ')}</strong></span>
                {onNavigate && (
                  <button
                    type="button"
                    className="text-button"
                    onClick={() => onNavigate('Parcel Management')}
                  >
                    Open Parcel Management →
                  </button>
                )}
              </div>
            )}
          </div>
        )}

        {statusMsg && (
          <div style={{ padding: 12, marginBottom: 14, borderRadius: 10, background: 'var(--color-success-soft)', color: '#087A51', fontSize: 13 }}>
            {statusMsg}
          </div>
        )}

        <div className="dispatch-studio-grid">
          {/* Panel 1: Clustering & Route Optimization */}
          <div className="dispatch-panel-box">
            <h3>
              <ZapIcon size={18} color="#1769E8" />
              <span>1. DBSCAN Clustering &amp; 2-Opt Route Engine</span>
            </h3>

            <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', alignItems: 'flex-end', marginBottom: 14 }}>
              <div className="form-field" style={{ width: 120 }}>
                <label htmlFor="eps-km">Radius (km)</label>
                <input
                  id="eps-km"
                  className="input"
                  type="number"
                  step="0.5"
                  min="0.5"
                  value={epsKm}
                  onChange={(e) => setEpsKm(e.target.value)}
                />
              </div>
              <button type="button" className="dispatch-btn dispatch-btn-primary" disabled={isBusy} onClick={handleGenerateClusters}>
                Generate Clusters (DBSCAN)
              </button>
              <button
                type="button"
                className="dispatch-btn dispatch-btn-secondary"
                disabled={isBusy || readyClusters.length === 0}
                onClick={handleAutoAssign}
              >
                Auto-Assign Ready ({readyClusters.length})
              </button>
            </div>

            {/* Manual Assignment */}
            {clusters.length > 0 && (
              <div style={{ padding: 14, background: 'var(--color-surface-card)', border: '1px solid var(--color-border)', borderRadius: 10, marginBottom: 14, display: 'flex', flexDirection: 'column', gap: 10 }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
                  <strong style={{ fontSize: 13, color: 'var(--color-text-primary)' }}>Manual Cluster Assignment</strong>
                  {activeCluster && (
                    <span className={`status-pill ${activeClusterIsAssignable ? 'status-pill-success' : 'status-pill-info'}`}>
                      {activeCluster.status}
                    </span>
                  )}
                </div>

                <div className="form-field">
                  <label htmlFor="cluster-select">Cluster</label>
                  <select
                    id="cluster-select"
                    className="dispatch-region-select"
                    style={{ width: '100%' }}
                    value={selectedClusterId}
                    onChange={(e) => setSelectedClusterId(Number(e.target.value))}
                  >
                    {clusters.map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.clusterCode} — {c.name} ({c.parcelCount} parcels, {c.status})
                      </option>
                    ))}
                  </select>
                </div>

                <div className="form-grid">
                  <div className="form-field">
                    <label htmlFor="manual-driver">Eligible Driver</label>
                    <select
                      id="manual-driver"
                      className="dispatch-region-select"
                      style={{ width: '100%' }}
                      value={manualDriverId}
                      disabled={!activeClusterIsAssignable}
                      onChange={(e) => setManualDriverId(Number(e.target.value))}
                    >
                      <option value={0}>Select Eligible Driver</option>
                      {clusterDrivers.map((d) => (
                        <option key={d.driverId} value={d.driverId} disabled={d.busyWithActiveAssignment || d.availabilityStatus !== 'AVAILABLE'}>
                          {d.displayName} ({d.availabilityStatus}{d.busyWithActiveAssignment ? ', Busy' : ''})
                        </option>
                      ))}
                    </select>
                  </div>

                  <div className="form-field">
                    <label htmlFor="manual-vehicle">Specific Suitable Vehicle</label>
                    <select
                      id="manual-vehicle"
                      className="dispatch-region-select"
                      style={{ width: '100%' }}
                      value={manualVehicleId}
                      disabled={!activeClusterIsAssignable}
                      onChange={(e) => setManualVehicleId(Number(e.target.value))}
                    >
                      <option value={0}>Select Suitable Vehicle</option>
                      {clusterVehicles.map((v) => (
                        <option key={v.vehicleId} value={v.vehicleId} disabled={!v.fitsCluster}>
                          {formatVehicleSpec(v)} — {v.maxLoadCapacityKg} kg ({v.utilizationPercentage}%{!v.fitsCluster ? ' TOO SMALL' : ''}{v.hasExpiredDocuments ? ' · EXPIRED DOC' : ''})
                        </option>
                      ))}
                    </select>
                  </div>
                </div>

                {selectedManualVehicle && (
                  <div style={{ padding: 10, borderRadius: 8, background: 'var(--color-surface-subtle)', fontSize: 12, color: 'var(--color-text-secondary)', display: 'flex', flexWrap: 'wrap', gap: '6px 16px' }}>
                    <span><strong>Plate:</strong> {selectedManualVehicle.registrationNumber}</span>
                    <span><strong>Type:</strong> {selectedManualVehicle.vehicleType}</span>
                    {(selectedManualVehicle.brand || selectedManualVehicle.model) && (
                      <span><strong>Model:</strong> {[selectedManualVehicle.brand, selectedManualVehicle.model, selectedManualVehicle.manufacturingYear].filter(Boolean).join(' ')}</span>
                    )}
                    {selectedManualVehicle.fuelType && <span><strong>Fuel:</strong> {selectedManualVehicle.fuelType}</span>}
                    <span><strong>Max Payload:</strong> {selectedManualVehicle.maxLoadCapacityKg} kg</span>
                    <span><strong>Remaining:</strong> {selectedManualVehicle.remainingCapacityKg} kg</span>
                    <span style={{ color: selectedManualVehicle.hasExpiredDocuments ? '#B72B3D' : '#087A51', fontWeight: 600 }}>
                      <strong>Docs:</strong> {selectedManualVehicle.hasExpiredDocuments ? 'Expired' : 'Valid'}
                    </span>
                  </div>
                )}

                <div style={{ display: 'flex', alignItems: 'center', gap: 10, flexWrap: 'wrap' }}>
                  <button
                    type="button"
                    className="dispatch-btn dispatch-btn-primary"
                    disabled={isBusy || !activeClusterIsAssignable || !manualDriverId || !manualVehicleId}
                    onClick={handleManualAssign}
                  >
                    Assign Cluster
                  </button>
                  {!activeClusterIsAssignable && activeCluster && (
                    <span className="muted" style={{ fontSize: 12 }}>
                      This cluster is already {activeCluster.status}. Generate new clusters or select an ACTIVE cluster to assign.
                    </span>
                  )}
                </div>
              </div>
            )}

            {/* Route Optimization & Dispatch Confirmation */}
            <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              <div className="form-field">
                <label htmlFor="asg-select">Assignment for Route Optimization &amp; Dispatch</label>
                <select
                  id="asg-select"
                  className="dispatch-region-select"
                  style={{ width: '100%' }}
                  value={selectedAssignmentId}
                  onChange={(e) => setSelectedAssignmentId(Number(e.target.value))}
                >
                  <option value={0}>Select Assignment</option>
                  {assignments.map((a) => (
                    <option key={a.id} value={a.id}>
                      {a.assignmentCode} — {a.driverName} · {a.vehiclePlate} ({a.assignedParcelsCount} parcels, {a.status})
                    </option>
                  ))}
                </select>
              </div>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                <button type="button" className="dispatch-btn dispatch-btn-primary" disabled={isBusy || !selectedAssignmentId} onClick={handleOptimize}>
                  Optimize Route (2-Opt)
                </button>
                <button type="button" className="dispatch-btn dispatch-btn-secondary" disabled={isBusy || !selectedAssignmentId} onClick={handleConfirmDispatch}>
                  Confirm Dispatch
                </button>
              </div>
            </div>

            {lastOptResult && (
              <div style={{ marginTop: 12, backgroundColor: 'var(--color-success-soft)', border: '1px solid #A7F3D0', borderRadius: 10, padding: '10px 14px', fontSize: '0.82rem', color: '#087A51' }}>
                <div style={{ fontWeight: 700, display: 'flex', alignItems: 'center', gap: 6 }}>
                  <CheckIcon size={16} color="#087A51" />
                  <span>{lastOptResult.routeCode} Optimized (Haversine Straight-Line Estimate)</span>
                </div>
                <div>
                  Distance: {lastOptResult.originalDistanceKm} km → <strong>{lastOptResult.optimizedDistanceKm} km</strong> (Saved {lastOptResult.distanceSavedKm} km / {lastOptResult.optimizationPercentage}%)
                </div>
                <div>Estimated transit: <strong>{lastOptResult.optimizedDurationMinutes} mins</strong></div>
              </div>
            )}
          </div>

          {/* Panel 2: Vehicle Capacity Validation */}
          <div className="dispatch-panel-box">
            <h3>
              <ScaleIcon size={18} color="#1769E8" />
              <span>2. Vehicle Capacity Validation</span>
            </h3>
            <form onSubmit={handleCapacityCheck} style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
              <div className="form-field">
                <label htmlFor="cap-vehicle">Select Specific Fleet Vehicle</label>
                <select
                  id="cap-vehicle"
                  className="dispatch-region-select"
                  style={{ width: '100%' }}
                  value={selectedVehicleId}
                  onChange={(e) => {
                    setSelectedVehicleId(Number(e.target.value));
                    setCapacityResult(null);
                  }}
                >
                  <option value={0}>Select Fleet Vehicle</option>
                  {fleetVehicles.map((v) => {
                    const activeAsg = assignments.find(
                      (a) => a.vehicleId === v.id && !['COMPLETED', 'CANCELLED', 'REASSIGNED'].includes(a.status)
                    );
                    const curKg = activeAsg ? activeAsg.currentWeightKg : 0;
                    return (
                      <option key={v.id} value={v.id}>
                        {formatVehicleSpec(v)} · {v.status} ({curKg}/{v.maxLoadCapacityKg} kg)
                      </option>
                    );
                  })}
                </select>
              </div>

              {selectedFleetVehicle && (
                <div style={{ padding: 12, borderRadius: 10, background: 'var(--color-surface-card)', border: '1px solid var(--color-border)', fontSize: 12, display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
                  <div>
                    <span className="muted">Registration</span>
                    <div style={{ fontWeight: 700, color: 'var(--color-text-primary)' }}>{selectedFleetVehicle.registrationNumber}</div>
                  </div>
                  <div>
                    <span className="muted">Type &amp; Model</span>
                    <div style={{ fontWeight: 700, color: 'var(--color-text-primary)' }}>
                      {selectedFleetVehicle.vehicleType}
                      {selectedFleetVehicle.brand || selectedFleetVehicle.model
                        ? ` · ${[selectedFleetVehicle.brand, selectedFleetVehicle.model].filter(Boolean).join(' ')}`
                        : ''}
                    </div>
                  </div>
                  <div>
                    <span className="muted">Current / Max Payload</span>
                    <div style={{ fontWeight: 700, color: 'var(--color-text-primary)' }}>
                      {activeAssignmentForSelectedVehicle ? activeAssignmentForSelectedVehicle.currentWeightKg : 0} / {selectedFleetVehicle.maxLoadCapacityKg} kg
                    </div>
                  </div>
                  <div>
                    <span className="muted">Status &amp; Documents</span>
                    <div style={{ fontWeight: 700, color: selectedFleetVehicle.hasExpiredDocuments ? '#B72B3D' : '#087A51' }}>
                      {selectedFleetVehicle.status} · {selectedFleetVehicle.hasExpiredDocuments ? 'Expired Doc' : selectedFleetVehicle.hasExpiringDocuments ? 'Expiring Soon' : 'Docs Valid'}
                    </div>
                  </div>
                  {(selectedFleetVehicle.manufacturingYear || selectedFleetVehicle.fuelType || selectedFleetVehicle.colour) && (
                    <div style={{ gridColumn: '1 / -1', color: 'var(--color-text-muted)' }}>
                      Specs: {[selectedFleetVehicle.manufacturingYear, selectedFleetVehicle.fuelType, selectedFleetVehicle.colour].filter(Boolean).join(' · ')}
                      {activeAssignmentForSelectedVehicle && ` · Assignment ${activeAssignmentForSelectedVehicle.assignmentCode} (${activeAssignmentForSelectedVehicle.driverName})`}
                    </div>
                  )}
                </div>
              )}

              <div className="form-grid">
                <div className="form-field">
                  <label htmlFor="cap-weight">Added Weight (kg)</label>
                  <input
                    id="cap-weight"
                    className="input"
                    type="number"
                    step="0.1"
                    min="0"
                    value={addedWeight}
                    onChange={(e) => setAddedWeight(Number(e.target.value))}
                  />
                </div>
                <div className="form-field">
                  <label htmlFor="cap-volume">Added Volume (m³)</label>
                  <input
                    id="cap-volume"
                    className="input"
                    type="number"
                    step="0.1"
                    min="0"
                    value={addedVolume}
                    onChange={(e) => setAddedVolume(Number(e.target.value))}
                  />
                </div>
              </div>

              <button type="submit" className="dispatch-btn dispatch-btn-primary">Check Vehicle Capacity</button>
            </form>

            {capacityResult && (
              <div style={{
                marginTop: 12, padding: 12, borderRadius: 10, fontSize: 13,
                background: capacityResult.valid ? 'var(--color-success-soft)' : 'var(--color-danger-soft)',
                color: capacityResult.valid ? '#087A51' : '#B72B3D',
                border: `1px solid ${capacityResult.valid ? '#A7F3D0' : '#FCA5A5'}`,
              }}>
                <div style={{ fontWeight: 700, display: 'flex', alignItems: 'center', gap: 6 }}>
                  {capacityResult.valid ? <CheckIcon size={15} color="#087A51" /> : <AlertTriangleIcon size={15} color="#B72B3D" />}
                  <span>{capacityResult.message}</span>
                </div>
                <div style={{ marginTop: 4 }}>
                  Payload: {capacityResult.projectedWeightKg} / {capacityResult.maxWeightKg} kg ({capacityResult.weightUtilizationPercentage}%) · Volume: {capacityResult.projectedVolumeM3} / {capacityResult.maxVolumeM3} m³ ({capacityResult.volumeUtilizationPercentage}%)
                </div>
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
};
