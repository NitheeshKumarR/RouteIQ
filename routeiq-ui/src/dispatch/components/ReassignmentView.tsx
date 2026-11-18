import React, { useState } from 'react';
import type { Assignment, Route } from '../types/dispatch.types';
import { AlertTriangleIcon, CheckIcon } from './Icons';

interface ReassignmentViewProps {
  assignments: Assignment[];
  routes?: Route[];
}

export const ReassignmentView: React.FC<ReassignmentViewProps> = ({ assignments }) => {
  const [selectedIncident, setSelectedIncident] = useState<string>('INC-2026-042');
  const [selectedDriverId, setSelectedDriverId] = useState<number>(104); // Elena Rostova
  const [isRecalculating, setIsRecalculating] = useState<boolean>(false);
  const [reassignedSuccess, setReassignedSuccess] = useState<boolean>(false);

  const incidents = [
    {
      id: 'INC-2026-042',
      routeCode: 'RT-CHN-101',
      affectedDriver: 'David Miller (TN-07-CD-1120)',
      issue: 'Coolant overheating near Stop #4 (Guindy SIDCO Industrial Complex)',
      parcelsPending: 18,
      remainingWeightKg: 420,
      severity: 'HIGH',
      reportedAt: '12 mins ago',
    },
    {
      id: 'INC-2026-043',
      routeCode: 'RT-CHN-102',
      affectedDriver: 'Sarah Connor (TN-09-EV-4011)',
      issue: 'EV battery low alert (11% remaining) near Porur Junction',
      parcelsPending: 8,
      remainingWeightKg: 180,
      severity: 'MEDIUM',
      reportedAt: '25 mins ago',
    },
  ];

  const currentIncident = incidents.find((i) => i.id === selectedIncident) || incidents[0];
  const activeAssignment = assignments.find((a) => a.driverId === selectedDriverId) || assignments[0];

  const handleRecalculateAndAssign = () => {
    setIsRecalculating(true);
    setTimeout(() => {
      setIsRecalculating(false);
      setReassignedSuccess(true);
    }, 800);
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
      {/* Header Banner */}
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
                backgroundColor: '#EFF6FF',
                color: '#2F65F6',
                padding: '4px 10px',
                borderRadius: 20,
                fontSize: '11px',
                fontWeight: 700,
              }}
            >
              Dynamic Rerouting Engine
            </span>
            <h2 style={{ margin: 0, fontSize: '1.3rem', fontWeight: 700, color: '#0F172A' }}>
              Reassignment & Route Recalculation
            </h2>
          </div>
          <p style={{ margin: '6px 0 0 0', fontSize: '0.86rem', color: '#64748B' }}>
            Calculate replacement vehicle capacities, optimize dynamic rerouting, and resolve field disruptions.
          </p>
        </div>

        <div style={{ display: 'flex', gap: 12 }}>
          <span
            style={{
              padding: '6px 14px',
              borderRadius: 8,
              fontSize: '12px',
              fontWeight: 700,
              backgroundColor: '#FEF2F2',
              color: '#B91C1C',
              border: '1px solid #FECACA',
              display: 'inline-flex',
              alignItems: 'center',
              gap: 6,
            }}
          >
            <AlertTriangleIcon size={14} color="#B91C1C" />
            <span>{incidents.length} Disruption Tickets Requiring Reassignment</span>
          </span>
        </div>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: '1.2fr 1.8fr', gap: 20 }}>
        {/* Left: Active Disruption Tickets */}
        <div className="dispatch-card" style={{ padding: 20 }}>
          <h3 style={{ margin: '0 0 14px 0', fontSize: '1rem', fontWeight: 700, color: '#0F172A' }}>
            Active Disruption Queue
          </h3>

          <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
            {incidents.map((inc) => {
              const isSelected = inc.id === selectedIncident;
              return (
                <div
                  key={inc.id}
                  onClick={() => {
                    setSelectedIncident(inc.id);
                    setReassignedSuccess(false);
                  }}
                  style={{
                    padding: '14px 16px',
                    borderRadius: 10,
                    border: isSelected ? '2px solid #2F65F6' : '1px solid #E2E8F0',
                    backgroundColor: isSelected ? '#F0F6FF' : '#FFFFFF',
                    cursor: 'pointer',
                    transition: 'all 0.15s ease',
                  }}
                >
                  <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 6 }}>
                    <span style={{ fontWeight: 700, color: '#0F172A', fontSize: '13px' }}>{inc.id}</span>
                    <span
                      style={{
                        fontSize: '10px',
                        fontWeight: 700,
                        padding: '2px 8px',
                        borderRadius: 4,
                        backgroundColor: inc.severity === 'HIGH' ? '#FEE2E2' : '#FEF3C7',
                        color: inc.severity === 'HIGH' ? '#991B1B' : '#92400E',
                      }}
                    >
                      {inc.severity}
                    </span>
                  </div>

                  <div style={{ fontSize: '12px', fontWeight: 600, color: '#1E293B', marginBottom: 4 }}>
                    {inc.affectedDriver} • {inc.routeCode}
                  </div>
                  <div style={{ fontSize: '11px', color: '#64748B', lineHeight: 1.4 }}>{inc.issue}</div>

                  <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: 10, fontSize: '11px', color: '#475569' }}>
                    <span>Parcels: {inc.parcelsPending} pending ({inc.remainingWeightKg} kg)</span>
                    <span style={{ color: '#94A3B8' }}>{inc.reportedAt}</span>
                  </div>
                </div>
              );
            })}
          </div>
        </div>

        {/* Right: Replacement Recommendation Engine */}
        <div className="dispatch-card" style={{ padding: 20 }}>
          <h3 style={{ margin: '0 0 14px 0', fontSize: '1rem', fontWeight: 700, color: '#0F172A' }}>
            Replacement Recommendation & Rerouting
          </h3>

          <div
            style={{
              backgroundColor: '#F8FAFC',
              border: '1px solid #E2E8F0',
              borderRadius: 10,
              padding: 16,
              marginBottom: 18,
            }}
          >
            <div style={{ fontWeight: 700, color: '#0F172A', fontSize: '13px', marginBottom: 6 }}>
              Target: Resolve {currentIncident.id} ({currentIncident.routeCode})
            </div>
            <div style={{ fontSize: '12px', color: '#475569' }}>
              Pending Payload: <strong>{currentIncident.remainingWeightKg} kg</strong> across{' '}
              <strong>{currentIncident.parcelsPending} undelivered parcels</strong>.
            </div>
          </div>

          <div style={{ marginBottom: 16 }}>
            <label style={{ display: 'block', fontSize: '12px', fontWeight: 700, color: '#334155', marginBottom: 6 }}>
              Select Replacement Vehicle & Driver:
            </label>
            <select
              className="dispatch-region-select"
              style={{ width: '100%', padding: '10px 12px' }}
              value={selectedDriverId}
              onChange={(e) => {
                setSelectedDriverId(Number(e.target.value));
                setReassignedSuccess(false);
              }}
            >
              {assignments.map((a) => {
                const spareWeight = a.maxWeightKg - a.currentWeightKg;
                const canFit = spareWeight >= currentIncident.remainingWeightKg;
                return (
                  <option key={a.id} value={a.driverId}>
                    {a.driverName} — {a.vehiclePlate} ({a.vehicleType}) | Spare Capacity: {spareWeight} kg{' '}
                    {canFit ? '(Optimal Fit)' : '(High Payload)'}
                  </option>
                );
              })}
            </select>
          </div>

          {/* Capacity Analysis for Selected Driver */}
          {activeAssignment && (
            <div
              style={{
                backgroundColor: '#FFFFFF',
                border: '1px solid #CBD5E1',
                borderRadius: 8,
                padding: '12px 14px',
                marginBottom: 18,
                fontSize: '12px',
              }}
            >
              <div style={{ fontWeight: 700, color: '#1E293B', marginBottom: 4 }}>
                Capacity Projection for {activeAssignment.driverName}:
              </div>
              <div style={{ color: '#475569', marginBottom: 4 }}>
                Current Load: {activeAssignment.currentWeightKg} kg / {activeAssignment.maxWeightKg} kg (
                {activeAssignment.capacityUtilizationPercentage}%)
              </div>
              <div style={{ color: '#047857', fontWeight: 600 }}>
                Projected with Transfer: {activeAssignment.currentWeightKg + currentIncident.remainingWeightKg} kg (
                {Math.round(((activeAssignment.currentWeightKg + currentIncident.remainingWeightKg) / activeAssignment.maxWeightKg) * 100)}
                %)
              </div>
              <div className="dispatch-progress-bar" style={{ marginTop: 8 }}>
                <div
                  className="dispatch-progress-fill"
                  style={{
                    width: `${Math.min(
                      Math.round(
                        ((activeAssignment.currentWeightKg + currentIncident.remainingWeightKg) / activeAssignment.maxWeightKg) * 100
                      ),
                      100
                    )}%`,
                    backgroundColor: '#10B981',
                  }}
                />
              </div>
            </div>
          )}

          {reassignedSuccess ? (
            <div
              style={{
                padding: 14,
                backgroundColor: '#ECFDF5',
                border: '1px solid #6EE7B7',
                borderRadius: 8,
                color: '#065F46',
                fontSize: '12px',
                lineHeight: 1.5,
              }}
            >
              <div style={{ fontWeight: 700, fontSize: '13px', marginBottom: 2, display: 'flex', alignItems: 'center', gap: 6 }}>
                <CheckIcon size={16} color="#065F46" />
                <span>Reassignment & Rerouting Executed Successfully!</span>
              </div>
              Route for <strong>{activeAssignment?.driverName}</strong> has been recalculated with{' '}
              {currentIncident.parcelsPending} transferred stops. Distance updated (+6.2 km), new ETAs sent to mobile terminal.
            </div>
          ) : (
            <button
              type="button"
              className="dispatch-btn dispatch-btn-primary"
              style={{ width: '100%', justifyContent: 'center', padding: '12px 20px' }}
              onClick={handleRecalculateAndAssign}
              disabled={isRecalculating}
            >
              {isRecalculating ? 'Recalculating 2-Opt Route for Replacement Driver...' : 'Recalculate Route & Dispatch Replacement'}
            </button>
          )}
        </div>
      </div>
    </div>
  );
};
