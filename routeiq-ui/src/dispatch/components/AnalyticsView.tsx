import React, { useEffect, useState } from 'react';
import type { DeliveryAnalyticsData } from '../types/dispatch.types';
import { fetchDispatchAnalytics, type DispatchAnalytics } from '../services/dispatchApi';
import { fetchParcelStatistics, type ParcelStatistics } from '../../services/parcelApi';
import { apiFetch } from '../../services/apiClient';

interface AnalyticsViewProps {
  analytics?: DeliveryAnalyticsData;
}

type ExceptionInsights = {
  totalIncidents: number;
  openIncidents: number;
  criticalOrHighIncidents: number;
  countByType: Record<string, number>;
  countByLocation: Record<string, number>;
};

export const AnalyticsView: React.FC<AnalyticsViewProps> = ({ analytics }) => {
  const [dispatchStats, setDispatchStats] = useState<DispatchAnalytics | null>(null);
  const [parcelStats, setParcelStats] = useState<ParcelStatistics | null>(null);
  const [incidentInsights, setIncidentInsights] = useState<ExceptionInsights | null>(null);

  useEffect(() => {
    fetchDispatchAnalytics().then(setDispatchStats).catch(() => {});
    fetchParcelStatistics().then(setParcelStats).catch(() => {});
    apiFetch<ExceptionInsights>('/api/incidents/insights').then(setIncidentInsights).catch(() => {});
  }, []);

  const labels = analytics?.labels || ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];
  const deliveries = analytics?.deliveriesCompleted || [0, 0, 0, 0, 0, 0, 0];
  const maxVal = Math.max(...deliveries, 1);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="dispatch-card" style={{ padding: '18px 22px' }}>
        <h2 style={{ margin: 0, fontSize: '1.25rem', fontWeight: 700, color: '#0F172A' }}>
          Operations, Dispatch &amp; Disruption Analytics
        </h2>
        <p style={{ margin: '4px 0 0 0', fontSize: '0.85rem', color: '#64748B' }}>
          Live metrics computed from persisted Neon PostgreSQL parcel, dispatch, route, and incident records.
        </p>
      </div>

      {dispatchStats && (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 12 }}>
          {[
            ['Total Clusters', dispatchStats.totalClusters],
            ['Assigned Clusters', dispatchStats.assignedClusters],
            ['Active Dispatches', dispatchStats.activeDispatches],
            ['Completed Dispatches', dispatchStats.completedDispatches],
            ['Routes Generated', dispatchStats.totalRoutesGenerated],
            ['Avg Route (Haversine km)', `${dispatchStats.averageRouteDistanceKm} km`],
            ['Avg Vehicle Utilization', `${dispatchStats.averageVehicleUtilizationPercentage}%`],
          ].map(([label, value]) => (
            <div key={String(label)} className="dispatch-card" style={{ padding: 14 }}>
              <div style={{ fontSize: 12, color: '#64748B', fontWeight: 600 }}>{label}</div>
              <div style={{ fontSize: 22, fontWeight: 800, color: '#0F172A', marginTop: 4 }}>{value}</div>
            </div>
          ))}
        </div>
      )}

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(300px, 1fr))', gap: 18 }}>
        <div className="dispatch-card" style={{ padding: 18 }}>
          <h3 style={{ margin: '0 0 12px 0' }}>7-Day Completed Deliveries</h3>
          <div style={{ display: 'flex', gap: 10, alignItems: 'flex-end', height: 150 }}>
            {labels.map((lbl, idx) => {
              const val = deliveries[idx] || 0;
              const h = Math.max(8, Math.round((val / maxVal) * 120));
              return (
                <div key={lbl} style={{ flex: 1, display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 4 }}>
                  <span style={{ fontSize: 11, fontWeight: 700 }}>{val}</span>
                  <div style={{ width: '100%', maxWidth: 32, height: h, background: '#2F65F6', borderRadius: '4px 4px 0 0' }} />
                  <span style={{ fontSize: 11, color: '#64748B' }}>{lbl}</span>
                </div>
              );
            })}
          </div>
          <div style={{ marginTop: 10, fontSize: 12, color: '#475569' }}>
            On-Time Completion Rate: <strong>{analytics?.overallEfficiency ?? 100}%</strong>
          </div>
        </div>

        {parcelStats && (
          <div className="dispatch-card" style={{ padding: 18 }}>
            <h3 style={{ margin: '0 0 12px 0' }}>Parcel Lifecycle Breakdown</h3>
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8, fontSize: 13 }}>
              <div>Total Parcels: <strong>{parcelStats.totalParcels}</strong></div>
              <div>Created (Ready): <strong>{parcelStats.pendingParcels}</strong></div>
              <div>Assigned: <strong>{parcelStats.assignedParcels}</strong></div>
              <div>In Transit: <strong>{parcelStats.inTransitParcels}</strong></div>
              <div>Out for Delivery: <strong>{parcelStats.outForDeliveryParcels}</strong></div>
              <div>Delivered: <strong>{parcelStats.deliveredParcels}</strong></div>
              <div>Delayed / Reassign: <strong>{parcelStats.delayedParcels + parcelStats.exceptionOrReassigningParcels}</strong></div>
              <div>Cancelled: <strong>{parcelStats.cancelledParcels}</strong></div>
            </div>
          </div>
        )}

        {incidentInsights && (
          <div className="dispatch-card" style={{ padding: 18 }}>
            <h3 style={{ margin: '0 0 12px 0' }}>Disruption &amp; Exception Insights</h3>
            <div style={{ fontSize: 13, marginBottom: 8 }}>
              Total Incidents: <strong>{incidentInsights.totalIncidents}</strong> · Open: <strong>{incidentInsights.openIncidents}</strong> · High/Critical: <strong>{incidentInsights.criticalOrHighIncidents}</strong>
            </div>
            {Object.keys(incidentInsights.countByType).length === 0 ? (
              <p style={{ fontSize: 12, color: '#64748B' }}>No incidents recorded yet.</p>
            ) : (
              <div style={{ display: 'flex', flexDirection: 'column', gap: 4, fontSize: 12 }}>
                {Object.entries(incidentInsights.countByType).map(([type, count]) => (
                  <div key={type} style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span>{type}</span><strong>{count}</strong>
                  </div>
                ))}
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  );
};
