import React from 'react';
import type { Assignment } from '../types/dispatch.types';
import { MapPinIcon, BoxParcelIcon } from './Icons';

interface DriverManagementViewProps {
  assignments: Assignment[];
}

export const DriverManagementView: React.FC<DriverManagementViewProps> = ({ assignments }) => {
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
      <div
        style={{
          backgroundColor: '#FFFFFF',
          border: '1px solid #E2E8F0',
          borderRadius: 12,
          padding: '20px 24px',
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'center',
          boxShadow: '0 1px 3px rgba(15, 23, 42, 0.04)',
        }}
      >
        <div>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <span
              style={{
                backgroundColor: '#ECFDF5',
                color: '#065F46',
                padding: '4px 10px',
                borderRadius: 20,
                fontSize: '11px',
                fontWeight: 700,
              }}
            >
              Fleet Capacity
            </span>
            <h2 style={{ margin: 0, fontSize: '1.3rem', fontWeight: 700, color: '#0F172A' }}>
              Driver & Vehicle Capacity Assignments
            </h2>
          </div>
          <p style={{ margin: '6px 0 0 0', fontSize: '0.86rem', color: '#64748B' }}>
            Fleet Capacity Control: Driver & vehicle capacity assignments and utilization checks.
          </p>
        </div>

        <div>
          <span style={{ fontSize: '13px', fontWeight: 700, color: '#10B981', padding: '6px 14px', backgroundColor: '#EDFBF4', borderRadius: 8 }}>
            Active Fleet: {assignments.length} Drivers Deployed
          </span>
        </div>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(2, 1fr)', gap: 18 }}>
        {assignments.map((a) => {
          const isHighLoad = a.capacityUtilizationPercentage >= 85;
          return (
            <div key={a.id} className="dispatch-card" style={{ padding: 20 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 10 }}>
                <div>
                  <h3 style={{ margin: 0, fontSize: '1.05rem', fontWeight: 700, color: '#0F172A' }}>
                    {a.driverName}
                  </h3>
                  <span style={{ fontSize: '12px', color: '#64748B' }}>Driver ID: #{a.driverId}</span>
                </div>

                <span
                  style={{
                    padding: '3px 10px',
                    borderRadius: 12,
                    fontSize: '11px',
                    fontWeight: 700,
                    backgroundColor: isHighLoad ? '#FEF2F2' : '#F0FDF4',
                    color: isHighLoad ? '#B91C1C' : '#166534',
                  }}
                >
                  {a.status}
                </span>
              </div>

              <div style={{ fontSize: '12px', color: '#334155', marginBottom: 12 }}>
                Vehicle: <strong>{a.vehiclePlate}</strong> ({a.vehicleType})
              </div>

              {/* Weight capacity progress */}
              <div style={{ marginBottom: 10 }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '12px', marginBottom: 4 }}>
                  <span style={{ color: '#64748B' }}>Weight Capacity:</span>
                  <span style={{ fontWeight: 700, color: isHighLoad ? '#B91C1C' : '#0F172A' }}>
                    {a.currentWeightKg} / {a.maxWeightKg} kg ({a.capacityUtilizationPercentage}%)
                  </span>
                </div>
                <div className="dispatch-progress-bar">
                  <div
                    className="dispatch-progress-fill"
                    style={{
                      width: `${a.capacityUtilizationPercentage}%`,
                      backgroundColor: isHighLoad ? '#EF4444' : '#10B981',
                    }}
                  />
                </div>
              </div>

              {/* Volume capacity progress */}
              <div style={{ marginBottom: 12 }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '12px', marginBottom: 4 }}>
                  <span style={{ color: '#64748B' }}>Volume Capacity:</span>
                  <span style={{ fontWeight: 700, color: '#0F172A' }}>
                    {a.currentVolumeM3} / {a.maxVolumeM3} m³ ({Math.round((a.currentVolumeM3 / a.maxVolumeM3) * 100)}%)
                  </span>
                </div>
                <div className="dispatch-progress-bar">
                  <div
                    className="dispatch-progress-fill"
                    style={{
                      width: `${(a.currentVolumeM3 / a.maxVolumeM3) * 100}%`,
                      backgroundColor: '#3B82F6',
                    }}
                  />
                </div>
              </div>

              <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '12px', color: '#64748B', borderTop: '1px solid #F1F5F9', paddingTop: 10 }}>
                <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4 }}>
                  <MapPinIcon size={14} color="#64748B" /> Zone: {a.clusterName}
                </span>
                <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4 }}>
                  <BoxParcelIcon size={14} color="#64748B" /> {a.assignedParcelsCount} parcels loaded
                </span>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
};
