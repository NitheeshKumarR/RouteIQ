import React, { useEffect, useState } from 'react';
import type { Cluster, Assignment, Route, RouteOptimizationResult, CapacityCheckResponse } from '../types/dispatch.types';
import {
  autoAssignClusters,
  checkVehicleCapacity,
  confirmDispatch,
  createManualAssignment,
  fetchClusterDrivers,
  fetchClusterVehicles,
  generateClusters,
  optimizeRoute,
  optimizeRouteForAssignment,
  type EligibleDriver,
  type VehicleFit,
} from '../services/dispatchApi';
import { ZapIcon, ScaleIcon, CheckIcon, AlertTriangleIcon } from './Icons';

interface DispatchStudioProps {
  clusters: Cluster[];
  assignments: Assignment[];
  routes: Route[];
  onRouteOptimized?: (res: RouteOptimizationResult) => void;
  onRefresh?: () => void;
  isBackendLive?: boolean;
}

export const DispatchStudio: React.FC<DispatchStudioProps> = ({
  clusters,
  assignments,
  routes,
  onRouteOptimized,
  onRefresh,
  isBackendLive = false,
}) => {
  const [selectedRouteId, setSelectedRouteId] = useState<number>(routes[0]?.id || 0);
  const [selectedAssignmentId, setSelectedAssignmentId] = useState<number>(assignments[0]?.id || 0);
  const [selectedClusterId, setSelectedClusterId] = useState<number>(clusters[0]?.id || 0);
  const [clusterVehicles, setClusterVehicles] = useState<VehicleFit[]>([]);
  const [clusterDrivers, setClusterDrivers] = useState<EligibleDriver[]>([]);
  const [manualDriverId, setManualDriverId] = useState<number>(0);
  const [manualVehicleId, setManualVehicleId] = useState<number>(0);

  const [isBusy, setIsBusy] = useState(false);
  const [statusMsg, setStatusMsg] = useState('');
  const [errorMsg, setErrorMsg] = useState('');
  const [lastOptResult, setLastOptResult] = useState<RouteOptimizationResult | null>(null);

  const [selectedVehicleId, setSelectedVehicleId] = useState<number>(assignments[0]?.vehicleId || 0);
  const [addedWeight, setAddedWeight] = useState<number>(50);
  const [addedVolume, setAddedVolume] = useState<number>(0.5);
  const [capacityResult, setCapacityResult] = useState<CapacityCheckResponse | null>(null);

  useEffect(() => {
    if (routes.length > 0 && !selectedRouteId) setSelectedRouteId(routes[0].id);
    if (assignments.length > 0 && !selectedAssignmentId) setSelectedAssignmentId(assignments[0].id);
    if (clusters.length > 0 && !selectedClusterId) setSelectedClusterId(clusters[0].id);
  }, [routes, assignments, clusters, selectedRouteId, selectedAssignmentId, selectedClusterId]);

  useEffect(() => {
    if (!selectedClusterId) return;
    Promise.all([
      fetchClusterVehicles(selectedClusterId).catch(() => []),
      fetchClusterDrivers(selectedClusterId).catch(() => []),
    ]).then(([vehs, drvs]) => {
      setClusterVehicles(vehs);
      setClusterDrivers(drvs);
      const fitV = vehs.find((v) => v.fitsCluster);
      if (fitV) setManualVehicleId(fitV.vehicleId);
      const availD = drvs.find((d) => !d.busyWithActiveAssignment && d.availabilityStatus === 'AVAILABLE');
      if (availD) setManualDriverId(availD.driverId);
    });
  }, [selectedClusterId]);

  const runAction = async (fn: () => Promise<void>) => {
    setIsBusy(true);
    setErrorMsg('');
    setStatusMsg('');
    try {
      await fn();
      onRefresh?.();
    } catch (e) {
      setErrorMsg(e instanceof Error ? e.message : 'Operation failed.');
    } finally {
      setIsBusy(false);
    }
  };

  const handleGenerateClusters = () =>
    runAction(async () => {
      const res = await generateClusters();
      setStatusMsg(
        `DBSCAN Clustering: created ${res.clustersCreated} cluster(s) for ${res.parcelsClustered} parcels.`
        + (res.needsGeocodingCount > 0 ? ` (${res.needsGeocodingCount} parcel(s) skipped: missing coordinates)` : '')
      );
    });

  const handleAutoAssign = () =>
    runAction(async () => {
      const created = await autoAssignClusters();
      setStatusMsg(`Auto-assigned ${created.length} cluster(s) to available drivers & vehicles.`);
    });

  const handleManualAssign = () =>
    runAction(async () => {
      if (!selectedClusterId || !manualDriverId || !manualVehicleId) {
        throw new Error('Select a cluster, eligible driver, and suitable vehicle.');
      }
      const asg = await createManualAssignment({
        clusterId: selectedClusterId,
        driverId: manualDriverId,
        vehicleId: manualVehicleId,
      });
      setStatusMsg(`Assigned ${asg.clusterName} to ${asg.driverName} (${asg.vehiclePlate}).`);
    });

  const handleOptimize = () =>
    runAction(async () => {
      if (selectedRouteId) {
        const result = await optimizeRoute(selectedRouteId);
        setLastOptResult(result);
        onRouteOptimized?.(result);
        setStatusMsg(`Optimized route ${result.routeCode} via Nearest Neighbor + 2-Opt.`);
      } else if (selectedAssignmentId) {
        const result = await optimizeRouteForAssignment(selectedAssignmentId);
        setLastOptResult(result);
        onRouteOptimized?.(result);
        setStatusMsg(`Generated optimized route ${result.routeCode}.`);
      } else {
        throw new Error('Create an assignment first to optimize its route.');
      }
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
      setErrorMsg('Select a vehicle ID or active assignment vehicle.');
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

  return (
    <div className="dispatch-studio-card">
      <div className="dispatch-studio-header">
        <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
          <span className="dispatch-studio-badge">Dispatch Optimization Console</span>
          <h2 style={{ margin: 0, fontSize: '1.05rem', fontWeight: 700, color: '#0F172A' }}>
            Clustering, Assignment, 2-Opt Routing &amp; Dispatch
          </h2>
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
              borderRadius: 20,
              backgroundColor: isBackendLive ? '#ECFDF5' : '#FEF3C7',
              color: isBackendLive ? '#065F46' : '#92400E',
            }}
          >
            <span style={{ width: 7, height: 7, borderRadius: '50%', backgroundColor: isBackendLive ? '#10B981' : '#F59E0B' }} />
            {isBackendLive ? 'Backend API: Live' : 'Backend: Offline / No Data'}
          </span>
        </div>
      </div>

      {errorMsg && <div style={{ padding: 10, marginBottom: 10, borderRadius: 8, background: '#FEF2F2', color: '#B91C1C', fontSize: 13 }}>{errorMsg}</div>}
      {statusMsg && <div style={{ padding: 10, marginBottom: 10, borderRadius: 8, background: '#ECFDF5', color: '#065F46', fontSize: 13 }}>{statusMsg}</div>}

      <div className="dispatch-studio-grid">
        {/* Panel 1: Clustering & Route Optimization */}
        <div className="dispatch-panel-box">
          <h3>
            <ZapIcon size={18} color="#2F65F6" />
            <span>1. DBSCAN Clustering &amp; 2-Opt Route Engine</span>
          </h3>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 12 }}>
            <button type="button" className="dispatch-btn dispatch-btn-primary" disabled={isBusy} onClick={handleGenerateClusters}>
              Generate Clusters (DBSCAN)
            </button>
            <button type="button" className="dispatch-btn dispatch-btn-secondary" disabled={isBusy || clusters.length === 0} onClick={handleAutoAssign}>
              Auto-Assign Ready Clusters
            </button>
          </div>

          {/* Manual Assignment */}
          {clusters.length > 0 && (
            <div style={{ padding: 10, background: '#F8FAFC', borderRadius: 8, marginBottom: 12, display: 'flex', flexDirection: 'column', gap: 8 }}>
              <strong style={{ fontSize: 12 }}>Manual Cluster Assignment</strong>
              <select className="dispatch-region-select" value={selectedClusterId} onChange={(e) => setSelectedClusterId(Number(e.target.value))}>
                {clusters.map((c) => (
                  <option key={c.id} value={c.id}>{c.clusterCode} - {c.name} ({c.parcelCount} parcels, {c.status})</option>
                ))}
              </select>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                <select className="dispatch-region-select" value={manualDriverId} onChange={(e) => setManualDriverId(Number(e.target.value))}>
                  <option value={0}>Select Eligible Driver</option>
                  {clusterDrivers.map((d) => (
                    <option key={d.driverId} value={d.driverId} disabled={d.busyWithActiveAssignment || d.availabilityStatus !== 'AVAILABLE'}>
                      {d.displayName} ({d.availabilityStatus}{d.busyWithActiveAssignment ? ', Busy' : ''})
                    </option>
                  ))}
                </select>
                <select className="dispatch-region-select" value={manualVehicleId} onChange={(e) => setManualVehicleId(Number(e.target.value))}>
                  <option value={0}>Select Suitable Vehicle</option>
                  {clusterVehicles.map((v) => (
                    <option key={v.vehicleId} value={v.vehicleId} disabled={!v.fitsCluster}>
                      {v.registrationNumber} ({v.maxLoadCapacityKg}kg - {v.utilizationPercentage}%{!v.fitsCluster ? ' TOO SMALL' : ''})
                    </option>
                  ))}
                </select>
                <button type="button" className="dispatch-btn dispatch-btn-primary" disabled={isBusy} onClick={handleManualAssign}>
                  Assign
                </button>
              </div>
            </div>
          )}

          {/* Route Optimization & Dispatch Confirmation */}
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'center' }}>
            <select className="dispatch-region-select" value={selectedAssignmentId} onChange={(e) => setSelectedAssignmentId(Number(e.target.value))}>
              <option value={0}>Select Assignment</option>
              {assignments.map((a) => (
                <option key={a.id} value={a.id}>{a.assignmentCode} - {a.driverName} ({a.status})</option>
              ))}
            </select>
            <button type="button" className="dispatch-btn dispatch-btn-primary" disabled={isBusy || (!selectedRouteId && !selectedAssignmentId)} onClick={handleOptimize}>
              Optimize Route (2-Opt)
            </button>
            <button type="button" className="dispatch-btn dispatch-btn-secondary" disabled={isBusy || !selectedAssignmentId} onClick={handleConfirmDispatch}>
              Confirm Dispatch
            </button>
          </div>

          {lastOptResult && (
            <div style={{ marginTop: 10, backgroundColor: '#ECFDF5', border: '1px solid #A7F3D0', borderRadius: 8, padding: '10px 14px', fontSize: '0.8rem', color: '#065F46' }}>
              <div style={{ fontWeight: 700, display: 'flex', alignItems: 'center', gap: 6 }}>
                <CheckIcon size={16} color="#047857" />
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
            <ScaleIcon size={18} color="#2F65F6" />
            <span>2. Vehicle Capacity Validation</span>
          </h3>
          <form onSubmit={handleCapacityCheck} style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            <select className="dispatch-region-select" value={selectedVehicleId} onChange={(e) => setSelectedVehicleId(Number(e.target.value))}>
              <option value={0}>Select Active Assignment Vehicle</option>
              {assignments.map((a) => (
                <option key={a.id} value={a.vehicleId}>{a.vehiclePlate} ({a.vehicleType}) — {a.currentWeightKg}/{a.maxWeightKg} kg</option>
              ))}
            </select>
            <div style={{ display: 'flex', gap: 10 }}>
              <input className="input" type="number" step="0.1" value={addedWeight} onChange={(e) => setAddedWeight(Number(e.target.value))} placeholder="Added Weight (kg)" />
              <input className="input" type="number" step="0.1" value={addedVolume} onChange={(e) => setAddedVolume(Number(e.target.value))} placeholder="Added Volume (m3)" />
            </div>
            <button type="submit" className="dispatch-btn dispatch-btn-primary">Check Vehicle Capacity</button>
          </form>

          {capacityResult && (
            <div style={{
              marginTop: 12, padding: 10, borderRadius: 8, fontSize: 12,
              background: capacityResult.valid ? '#ECFDF5' : '#FEF2F2',
              color: capacityResult.valid ? '#065F46' : '#991B1B',
              border: `1px solid ${capacityResult.valid ? '#A7F3D0' : '#FECACA'}`,
            }}>
              <div style={{ fontWeight: 700, display: 'flex', alignItems: 'center', gap: 6 }}>
                {capacityResult.valid ? <CheckIcon size={15} /> : <AlertTriangleIcon size={15} />}
                <span>{capacityResult.message}</span>
              </div>
              <div>Projected: {capacityResult.projectedWeightKg} / {capacityResult.maxWeightKg} kg ({capacityResult.weightUtilizationPercentage}%)</div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
