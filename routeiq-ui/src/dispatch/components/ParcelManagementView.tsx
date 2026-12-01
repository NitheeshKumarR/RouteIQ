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
      <div className="dispatch-card" style={{ padding: '18px 22px', display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
        <div>
          <h2 style={{ margin: 0, fontSize: '1.25rem', fontWeight: 700, color: '#0F172A' }}>Parcel Management &amp; Manifest</h2>
          <p style={{ margin: '4px 0 0 0', fontSize: '0.85rem', color: '#64748B' }}>
            Manage all shipments, verify geocoding coordinates, inspect timelines, and track active clusters ({clusters.length} clusters).
          </p>
        </div>
        <button type="button" className="dispatch-btn dispatch-btn-primary" onClick={() => setShowCreate(true)}>
          + Create Parcel
        </button>
      </div>

      {stats && (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(135px, 1fr))', gap: 10 }}>
          {[
            ['Total', stats.totalParcels, '#1769E8'],
            ['Ready (Created)', stats.pendingParcels, '#7354E8'],
            ['Assigned', stats.assignedParcels, '#2563EB'],
            ['In Transit / Out', stats.inTransitParcels + stats.outForDeliveryParcels, '#F59A18'],
            ['Delivered', stats.deliveredParcels, '#16B979'],
            ['Delayed / Reassign', stats.delayedParcels + stats.exceptionOrReassigningParcels, '#E84654'],
            ['Missing Coords', stats.missingCoordinatesParcels, '#B45309'],
          ].map(([label, val, color]) => (
            <div key={String(label)} className="dispatch-card" style={{ padding: 12 }}>
              <div style={{ fontSize: 11, color: '#64748B', fontWeight: 600 }}>{label}</div>
              <div style={{ fontSize: 22, fontWeight: 800, color: String(color) }}>{val}</div>
            </div>
          ))}
        </div>
      )}

      {error && <div className="dispatch-card" style={{ padding: 12, color: '#B91C1C', background: '#FEF2F2' }}>{error}</div>}

      <div className="dispatch-card" style={{ padding: 14, display: 'flex', gap: 10, flexWrap: 'wrap' }}>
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
              <tr><td colSpan={8} style={{ textAlign: 'center', padding: 24, color: '#64748B' }}>No parcels found.</td></tr>
            ) : parcels.map((p) => (
              <tr key={p.id}>
                <td style={{ fontWeight: 700, color: '#2F65F6' }}>
                  {p.trackingNumber}
                  {p.missingCoordinates && (
                    <span style={{ display: 'inline-block', marginLeft: 6, padding: '2px 6px', borderRadius: 4, background: '#FEF3C7', color: '#92400E', fontSize: 10 }}>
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
        <span style={{ fontSize: 12, color: '#64748B' }}>Page {page + 1} of {totalPages}</span>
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
