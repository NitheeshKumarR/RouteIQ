import React from 'react';
import type { Cluster, Route } from '../types/dispatch.types';

interface ParcelManagementViewProps {
  clusters: Cluster[];
  routes: Route[];
}

export const ParcelManagementView: React.FC<ParcelManagementViewProps> = ({ clusters, routes }) => {
  const allStops = routes.flatMap((r) => r.stops);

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
                backgroundColor: '#F3E8FF',
                color: '#7E22CE',
                padding: '4px 10px',
                borderRadius: 20,
                fontSize: '11px',
                fontWeight: 700,
              }}
            >
              Dispatch View
            </span>
            <h2 style={{ margin: 0, fontSize: '1.3rem', fontWeight: 700, color: '#0F172A' }}>
              Parcel Clustering & Manifest
            </h2>
          </div>
          <p style={{ margin: '6px 0 0 0', fontSize: '0.86rem', color: '#64748B' }}>
            Intelligent Cluster Dispatch: Grouping parcels into zones for optimized vehicle loading and routing.
          </p>
        </div>

        <div style={{ display: 'flex', gap: 10 }}>
          <span style={{ fontSize: '13px', fontWeight: 700, color: '#2F65F6', padding: '6px 14px', backgroundColor: '#EFF6FF', borderRadius: 8 }}>
            Total Clustered: {clusters.reduce((acc, c) => acc + c.parcelCount, 0)} Parcels
          </span>
        </div>
      </div>

      {/* Manifest Table */}
      <div className="dispatch-card" style={{ padding: 0 }}>
        <table className="dispatch-activity-table">
          <thead>
            <tr>
              <th>Tracking #</th>
              <th>Recipient</th>
              <th>Delivery Address</th>
              <th>Weight (kg)</th>
              <th>Assigned Route</th>
              <th>Time Window</th>
              <th>Status</th>
            </tr>
          </thead>
          <tbody>
            {allStops.map((stop) => (
              <tr key={stop.id}>
                <td style={{ fontWeight: 700, color: '#2F65F6' }}>{stop.parcelTrackingNumber}</td>
                <td style={{ fontWeight: 600, color: '#0F172A' }}>{stop.recipientName}</td>
                <td style={{ color: '#475569' }}>{stop.address}</td>
                <td style={{ fontWeight: 600, color: '#334155' }}>{stop.packageWeightKg} kg</td>
                <td style={{ color: '#64748B' }}>Route #{stop.routeId}</td>
                <td style={{ color: '#64748B' }}>{stop.timeWindow}</td>
                <td>
                  <span
                    style={{
                      padding: '3px 8px',
                      borderRadius: 4,
                      fontSize: '11px',
                      fontWeight: 700,
                      backgroundColor: stop.status === 'COMPLETED' ? '#D1FAE5' : '#E0E7FF',
                      color: stop.status === 'COMPLETED' ? '#065F46' : '#3730A3',
                    }}
                  >
                    {stop.status}
                  </span>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
};
