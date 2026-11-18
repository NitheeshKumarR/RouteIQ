import React, { useState } from 'react';
import type { Cluster, Assignment, Route, RouteOptimizationResult, CapacityCheckResponse } from '../types/dispatch.types';
import { optimizeRoute, checkVehicleCapacity } from '../services/dispatchApi';
import { ZapIcon, ScaleIcon, CheckIcon, AlertTriangleIcon } from './Icons';

interface DispatchStudioProps {
  clusters: Cluster[];
  assignments: Assignment[];
  routes: Route[];
  onRouteOptimized?: (res: RouteOptimizationResult) => void;
  isBackendLive?: boolean;
}

export const DispatchStudio: React.FC<DispatchStudioProps> = ({
  clusters,
  assignments,
  routes,
  onRouteOptimized,
  isBackendLive = false,
}) => {
  const [selectedRouteId, setSelectedRouteId] = useState<number>(routes[0]?.id || 1);
  const [isOptimizing, setIsOptimizing] = useState<boolean>(false);
  const [lastOptResult, setLastOptResult] = useState<RouteOptimizationResult | null>(null);

  // Capacity Check form state
  const [selectedVehicleId, setSelectedVehicleId] = useState<number>(assignments[0]?.vehicleId || 201);
  const [addedWeight, setAddedWeight] = useState<number>(150);
  const [addedVolume, setAddedVolume] = useState<number>(1.5);
  const [capacityResult, setCapacityResult] = useState<CapacityCheckResponse | null>(null);

  const handleOptimize = async () => {
    setIsOptimizing(true);
    try {
      const result = await optimizeRoute(selectedRouteId);
      setLastOptResult(result);
      if (onRouteOptimized) {
        onRouteOptimized(result);
      }
    } finally {
      setIsOptimizing(false);
    }
  };

  const handleCapacityCheck = async (e: React.FormEvent) => {
    e.preventDefault();
    const res = await checkVehicleCapacity({
      vehicleId: selectedVehicleId,
      addedWeightKg: Number(addedWeight),
      addedVolumeM3: Number(addedVolume),
      addedParcelsCount: 4,
    });
    setCapacityResult(res);
  };

  return (
    <div className="dispatch-studio-card">
      <div className="dispatch-studio-header">
        <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
          <span className="dispatch-studio-badge">Dispatch Optimization Console</span>
          <h2 style={{ margin: 0, fontSize: '1.05rem', fontWeight: 700, color: '#0F172A' }}>
            Dispatch & Route Optimization Controls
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
            <span
              style={{
                width: 7,
                height: 7,
                borderRadius: '50%',
                backgroundColor: isBackendLive ? '#10B981' : '#F59E0B',
              }}
            />
            {isBackendLive ? 'Backend API: localhost:8080 (Live)' : 'Backend: Standby / Local Mock Mode'}
          </span>
        </div>
      </div>

      <div className="dispatch-studio-grid">
        {/* Tool 1: Route Optimization Engine */}
        <div className="dispatch-panel-box">
          <h3>
            <ZapIcon size={18} color="#2F65F6" />
            <span>Route Optimization Engine (2-Opt / Clustering)</span>
          </h3>
          <p style={{ margin: '0 0 12px 0', fontSize: '0.8rem', color: '#64748B' }}>
            Automated Dispatch: optimize stop delivery order, reduce total transit mileage, and calculate realistic ETAs.
          </p>

          <div style={{ display: 'flex', gap: 10, alignItems: 'center', marginBottom: 12 }}>
            <select
              className="dispatch-region-select"
              value={selectedRouteId}
              onChange={(e) => setSelectedRouteId(Number(e.target.value))}
            >
              {routes.map((r) => (
                <option key={r.id} value={r.id}>
                  {r.routeCode} ({r.zone}) - {r.totalStops} stops
                </option>
              ))}
            </select>

            <button
              type="button"
              className="dispatch-btn dispatch-btn-primary"
              onClick={handleOptimize}
              disabled={isOptimizing}
            >
              {isOptimizing ? 'Calculating 2-Opt...' : 'Run Route Optimization'}
            </button>
          </div>

          {lastOptResult && (
            <div
              style={{
                backgroundColor: '#ECFDF5',
                border: '1px solid #A7F3D0',
                borderRadius: 8,
                padding: '10px 14px',
                fontSize: '0.8rem',
                color: '#065F46',
              }}
            >
              <div style={{ fontWeight: 700, marginBottom: 4, display: 'flex', alignItems: 'center', gap: 6 }}>
                <CheckIcon size={16} color="#047857" />
                <span>{lastOptResult.routeCode} Successfully Optimized!</span>
              </div>
              <div>
                Distance: {lastOptResult.originalDistanceKm} km → <strong>{lastOptResult.optimizedDistanceKm} km</strong>{' '}
                <span style={{ color: '#047857', fontWeight: 600 }}>
                  (Saved {lastOptResult.distanceSavedKm} km / {lastOptResult.optimizationPercentage}%)
                </span>
              </div>
              <div>
                Estimated transit: {lastOptResult.originalDurationMinutes} mins →{' '}
                <strong>{lastOptResult.optimizedDurationMinutes} mins</strong> (Saved {lastOptResult.timeSavedMinutes} mins)
              </div>
              <div style={{ fontSize: '0.72rem', color: '#047857', marginTop: 4 }}>
                Algorithm: {lastOptResult.algorithmUsed}
              </div>
            </div>
          )}
        </div>

        {/* Tool 2: Vehicle Capacity Checker */}
        <div className="dispatch-panel-box">
          <h3>
            <ScaleIcon size={18} color="#2F65F6" />
            <span>Vehicle Capacity Validation (Payload Checks)</span>
          </h3>
          <p style={{ margin: '0 0 12px 0', fontSize: '0.8rem', color: '#64748B' }}>
            Payload Safety: check weight & volume thresholds before assigning parcels to vehicles.
          </p>

          <form onSubmit={handleCapacityCheck}>
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10, marginBottom: 10 }}>
              <div>
                <label style={{ display: 'block', fontSize: '0.74rem', color: '#64748B', fontWeight: 600, marginBottom: 3 }}>
                  Select Vehicle
                </label>
                <select
                  className="dispatch-region-select"
                  style={{ width: '100%' }}
                  value={selectedVehicleId}
                  onChange={(e) => setSelectedVehicleId(Number(e.target.value))}
                >
                  {assignments.map((a) => (
                    <option key={a.id} value={a.vehicleId}>
                      {a.vehiclePlate} ({a.driverName})
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label style={{ display: 'block', fontSize: '0.74rem', color: '#64748B', fontWeight: 600, marginBottom: 3 }}>
                  Added Payload (kg & m³)
                </label>
                <div style={{ display: 'flex', gap: 6 }}>
                  <input
                    type="number"
                    style={{ width: '50%', padding: '5px 8px', border: '1px solid #CBD5E1', borderRadius: 6, fontSize: '0.8rem' }}
                    value={addedWeight}
                    onChange={(e) => setAddedWeight(Number(e.target.value))}
                    placeholder="kg"
                  />
                  <input
                    type="number"
                    step="0.1"
                    style={{ width: '50%', padding: '5px 8px', border: '1px solid #CBD5E1', borderRadius: 6, fontSize: '0.8rem' }}
                    value={addedVolume}
                    onChange={(e) => setAddedVolume(Number(e.target.value))}
                    placeholder="m³"
                  />
                </div>
              </div>
            </div>

            <button type="submit" className="dispatch-btn dispatch-btn-secondary" style={{ width: '100%', justifyContent: 'center' }}>
              Verify Vehicle Capacity
            </button>
          </form>

          {capacityResult && (
            <div
              style={{
                marginTop: 10,
                backgroundColor: capacityResult.valid ? '#F0FDF4' : '#FEF2F2',
                border: `1px solid ${capacityResult.valid ? '#BBF7D0' : '#FECACA'}`,
                borderRadius: 8,
                padding: '8px 12px',
                fontSize: '0.78rem',
                color: capacityResult.valid ? '#166534' : '#991B1B',
              }}
            >
              <div style={{ fontWeight: 700, display: 'flex', alignItems: 'center', gap: 6 }}>
                {capacityResult.valid ? (
                  <>
                    <CheckIcon size={15} color="#166534" />
                    <span>Payload Approved</span>
                  </>
                ) : (
                  <>
                    <AlertTriangleIcon size={15} color="#991B1B" />
                    <span>Payload Exceeds Capacity!</span>
                  </>
                )}
              </div>
              <div style={{ margin: '4px 0' }}>
                Weight: {capacityResult.projectedWeightKg} / {capacityResult.maxWeightKg} kg ({capacityResult.weightUtilizationPercentage}%)
                <div className="dispatch-progress-bar">
                  <div
                    className="dispatch-progress-fill"
                    style={{
                      width: `${Math.min(capacityResult.weightUtilizationPercentage, 100)}%`,
                      backgroundColor: capacityResult.weightUtilizationPercentage > 95 ? '#EF4444' : '#10B981',
                    }}
                  />
                </div>
              </div>
              <div>
                Volume: {capacityResult.projectedVolumeM3} / {capacityResult.maxVolumeM3} m³ ({capacityResult.volumeUtilizationPercentage}%)
              </div>
            </div>
          )}
        </div>
      </div>

      {/* Geographic Clusters */}
      <div style={{ marginTop: 18 }}>
        <h4 style={{ margin: '0 0 8px 0', fontSize: '0.84rem', fontWeight: 700, color: '#334155' }}>
          Geographic Parcel Clusters (/api/clusters)
        </h4>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', gap: 10 }}>
          {clusters.map((c) => (
            <div
              key={c.id}
              style={{
                backgroundColor: '#FFFFFF',
                border: '1px solid #E2E8F0',
                borderLeft: `4px solid ${c.color}`,
                borderRadius: 8,
                padding: '8px 12px',
                fontSize: '0.78rem',
              }}
            >
              <div style={{ fontWeight: 700, color: '#0F172A' }}>{c.clusterCode}</div>
              <div style={{ color: '#475569', fontSize: '0.74rem' }}>{c.name}</div>
              <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: 6, alignItems: 'center' }}>
                <span style={{ fontWeight: 600, color: '#2F65F6' }}>{c.parcelCount} parcels</span>
                <span
                  style={{
                    backgroundColor: '#F1F5F9',
                    padding: '2px 6px',
                    borderRadius: 4,
                    fontSize: '0.7rem',
                    fontWeight: 600,
                  }}
                >
                  {c.status}
                </span>
              </div>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
};
