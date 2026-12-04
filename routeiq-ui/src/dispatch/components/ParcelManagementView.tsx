import React, { useCallback, useEffect, useState } from 'react';
import type { Cluster, Route } from '../types/dispatch.types';
import {
  fetchAdminParcels,
  fetchParcelStatistics,
  type ParcelStatistics,
  type ParcelSummary,
} from '../../services/parcelApi';
import { CreateParcelModal } from '../../components/parcel/CreateParcelModal';
import { ParcelDetailsModal } from '../../components/parcel/ParcelDetailsModal';

interface ParcelManagementViewProps {
  clusters: Cluster[];
  routes: Route[];
  onRefresh?: () => void;
}

export const ParcelManagementView: React.FC<ParcelManagementViewProps> = ({ clusters, onRefresh }) => {
  const [parcels, setParcels] = useState<ParcelSummary[]>([]);
  const [stats, setStats] = useState<ParcelStatistics | null>(null);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [sortBy, setSortBy] = useState('createdAt');
  const [sortDir, setSortDir] = useState('desc');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [showCreate, setShowCreate] = useState(false);
  const [selectedParcelId, setSelectedParcelId] = useState<number | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [listRes, statsRes] = await Promise.all([
        fetchAdminParcels({ status: statusFilter, search, page, size: 12, sortBy, sortDir }),
        fetchParcelStatistics(),
      ]);
      setParcels(listRes.content || []);
      setTotalPages(Math.max(1, listRes.totalPages || 1));
      setStats(statsRes);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Unable to load parcels.');
    } finally {
      setLoading(false);
    }
  }, [statusFilter, search, page, sortBy, sortDir]);

  useEffect(() => { void load(); }, [load]);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      {stats && (
        <div className="kpi-grid" style={{ marginBottom: 0 }}>
          {[
            ['Total', stats.totalParcels, '#1769E8'],
            ['Ready (Created)', stats.pendingParcels, '#7354E8'],
            ['Assigned', stats.assignedParcels, '#0F5BD7'],
            ['In Transit / Out', stats.inTransitParcels + stats.outForDeliveryParcels, '#F59A18'],
            ['Delivered', stats.deliveredParcels, '#16B979'],
            ['Delayed / Reassign', stats.delayedParcels + stats.exceptionOrReassigningParcels, '#E84654'],
            ['Missing Coords', stats.missingCoordinatesParcels, '#A96100'],
          ].map(([label, val, color]) => (
            <div key={String(label)} className="content-card kpi-card">
              <div className="kpi-label">{label}</div>
              <div className="kpi-value" style={{ color: String(color) }}>{val}</div>
            </div>
          ))}
        </div>
      )}

      {error && <div className="dispatch-card" style={{ padding: 12, color: '#B72B3D', background: 'var(--color-danger-soft)' }}>{error}</div>}

      <div className="dispatch-card" style={{ padding: 14, display: 'flex', gap: 10, flexWrap: 'wrap', alignItems: 'center', justifyContent: 'space-between' }}>
        <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', alignItems: 'center' }}>
          <input className="input" style={{ maxWidth: 260 }} placeholder="Search tracking #, recipient, city..." value={search} onChange={(e) => { setSearch(e.target.value); setPage(0); }} />
          <select className="dispatch-region-select" value={statusFilter} onChange={(e) => { setStatusFilter(e.target.value); setPage(0); }}>
            <option value="ALL">All Statuses</option>
            <option value="CREATED">Created</option>
            <option value="ASSIGNED">Assigned</option>
            <option value="IN_TRANSIT">In Transit</option>
            <option value="OUT_FOR_DELIVERY">Out for Delivery</option>
            <option value="REASSIGNMENT_PENDING">Reassignment Pending</option>
            <option value="REASSIGNED">Reassigned</option>
            <option value="DELIVERED">Delivered</option>
            <option value="DELAYED">Delayed</option>
            <option value="CANCELLED">Cancelled</option>
          </select>
          <select className="dispatch-region-select" value={`${sortBy}:${sortDir}`} onChange={(e) => { const [sb, sd] = e.target.value.split(':'); setSortBy(sb); setSortDir(sd); }}>
            <option value="createdAt:desc">Newest First</option>
            <option value="deliveryDeadline:asc">Deadline Soonest</option>
            <option value="weightKg:desc">Heaviest First</option>
            <option value="trackingNumber:asc">Tracking #</option>
          </select>
        </div>
        <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
          <span className="muted" style={{ fontSize: 13 }}>{clusters.length} clusters</span>
          <button type="button" className="button button-primary" onClick={() => setShowCreate(true)}>
            + Create Parcel
          </button>
        </div>
      </div>

      <div className="dispatch-card" style={{ padding: 0, overflowX: 'auto' }}>
        <table className="dispatch-activity-table">
          <thead>
            <tr>
              <th>Tracking #</th>
              <th>Customer</th>
              <th>Recipient</th>
              <th>Destination</th>
              <th>Weight</th>
              <th>Driver</th>
              <th>Status</th>
              <th>Action</th>
            </tr>
          </thead>
          <tbody>
            {loading ? (
              <tr><td colSpan={8} style={{ textAlign: 'center', padding: 24 }}>Loading parcels...</td></tr>
            ) : parcels.length === 0 ? (
              <tr><td colSpan={8} style={{ textAlign: 'center', padding: 24, color: 'var(--color-text-muted)' }}>No parcels found.</td></tr>
            ) : parcels.map((p) => (
              <tr key={p.id}>
                <td style={{ fontWeight: 700, color: 'var(--color-brand-600)' }}>
                  {p.trackingNumber}
                  {p.missingCoordinates && (
                    <span className="status-pill status-pill-warning" style={{ marginLeft: 6, minHeight: 20, padding: '0 8px', fontSize: 10 }}>
                      No Coords
                    </span>
                  )}
                </td>
                <td>{p.customerName}</td>
                <td>{p.recipientName}</td>
                <td>{p.destinationCity}{p.destinationState ? `, ${p.destinationState}` : ''}</td>
                <td>{p.weightKg} kg</td>
                <td>{p.currentDriverName || '—'}</td>
                <td><span className="status-pill status-pill-info">{p.status}</span></td>
                <td>
                  <button type="button" className="dispatch-btn dispatch-btn-secondary" style={{ padding: '4px 10px', fontSize: 12 }} onClick={() => setSelectedParcelId(p.id)}>
                    View / Edit
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <span style={{ fontSize: 12, color: 'var(--color-text-muted)' }}>Page {page + 1} of {totalPages}</span>
        <div style={{ display: 'flex', gap: 8 }}>
          <button className="button button-secondary" type="button" disabled={page <= 0} onClick={() => setPage((p) => p - 1)}>Previous</button>
          <button className="button button-secondary" type="button" disabled={page + 1 >= totalPages} onClick={() => setPage((p) => p + 1)}>Next</button>
        </div>
      </div>

      <CreateParcelModal
        isOpen={showCreate}
        isAdmin
        onClose={() => setShowCreate(false)}
        onCreated={() => { void load(); onRefresh?.(); }}
      />
      <ParcelDetailsModal
        parcelId={selectedParcelId}
        isAdmin
        onClose={() => setSelectedParcelId(null)}
        onUpdated={() => { void load(); onRefresh?.(); }}
      />
    </div>
  );
};
