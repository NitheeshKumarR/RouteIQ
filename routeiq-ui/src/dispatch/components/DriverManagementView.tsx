import React, { useCallback, useEffect, useState } from 'react';
import type { Assignment } from '../types/dispatch.types';
import { apiFetch } from '../../services/apiClient';
import { MapPinIcon, BoxParcelIcon } from './Icons';

interface DriverManagementViewProps {
  assignments: Assignment[];
  onRefresh?: () => void;
}

type DriverDto = {
  id: number;
  username: string;
  email: string;
  displayName?: string;
  licenseNumber?: string;
  licenseExpiryDate?: string;
  licenseExpired: boolean;
  licenseVerificationStatus: string;
  hasLicenseDocument: boolean;
  phoneNumber?: string;
  availabilityStatus: string;
  approvalStatus: string;
  rejectionReason?: string;
};

type VehicleDto = {
  id: number;
  registrationNumber: string;
  vehicleType: string;
  brand?: string;
  model?: string;
  manufacturingYear?: number;
  maxLoadCapacityKg: number;
  status: string;
  insuranceExpiryDate?: string;
  fitnessCertificateExpiryDate?: string;
  pollutionCertificateExpiryDate?: string;
  hasExpiredDocuments: boolean;
  hasExpiringDocuments: boolean;
};

export const DriverManagementView: React.FC<DriverManagementViewProps> = ({ assignments, onRefresh }) => {
  const [subTab, setSubTab] = useState<'drivers' | 'vehicles' | 'assignments'>('drivers');
  const [drivers, setDrivers] = useState<DriverDto[]>([]);
  const [approvalFilter, setApprovalFilter] = useState('ALL');
  const [driverSearch, setDriverSearch] = useState('');
  const [vehicles, setVehicles] = useState<VehicleDto[]>([]);
  const [vehicleSearch, setVehicleSearch] = useState('');
  const [vehicleStatusFilter, setVehicleStatusFilter] = useState('ALL');
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  // New vehicle form
  const [showAddVehicle, setShowAddVehicle] = useState(false);
  const [vForm, setVForm] = useState({
    registrationNumber: '', vehicleType: 'VAN', brand: '', model: '',
    manufacturingYear: '2024', maxLoadCapacityKg: '1000',
    insuranceExpiryDate: '', fitnessCertificateExpiryDate: '', pollutionCertificateExpiryDate: '',
  });

  const loadDrivers = useCallback(async () => {
    try {
      const qs = new URLSearchParams({ size: '50' });
      if (approvalFilter !== 'ALL') qs.set('approvalStatus', approvalFilter);
      if (driverSearch.trim()) qs.set('search', driverSearch.trim());
      const res = await apiFetch<{ content: DriverDto[] }>(`/api/drivers?${qs.toString()}`);
      setDrivers(res.content || []);
    } catch (e) {
      setErr(e instanceof Error ? e.message : 'Unable to load drivers.');
    }
  }, [approvalFilter, driverSearch]);

  const loadVehicles = useCallback(async () => {
    try {
      const qs = new URLSearchParams({ size: '50' });
      if (vehicleStatusFilter !== 'ALL') qs.set('status', vehicleStatusFilter);
      if (vehicleSearch.trim()) qs.set('search', vehicleSearch.trim());
      const res = await apiFetch<{ content: VehicleDto[] }>(`/api/vehicles?${qs.toString()}`);
      setVehicles(res.content || []);
    } catch (e) {
      setErr(e instanceof Error ? e.message : 'Unable to load vehicles.');
    }
  }, [vehicleStatusFilter, vehicleSearch]);

  useEffect(() => {
    void loadDrivers();
    void loadVehicles();
  }, [loadDrivers, loadVehicles]);

  const handleApproveDriver = async (id: number) => {
    setErr(''); setMsg('');
    try {
      await apiFetch(`/api/drivers/${id}/approve`, { method: 'POST' });
      setMsg('Driver approved and activated.');
      await loadDrivers();
      onRefresh?.();
    } catch (e) {
      setErr(e instanceof Error ? e.message : 'Approval failed.');
    }
  };

  const handleRejectDriver = async (id: number) => {
    const reason = window.prompt('Enter mandatory rejection reason:', '');
    if (!reason || !reason.trim()) return;
    setErr(''); setMsg('');
    try {
      await apiFetch(`/api/drivers/${id}/reject`, {
        method: 'POST',
        body: JSON.stringify({ reason: reason.trim() }),
      });
      setMsg('Driver application rejected.');
      await loadDrivers();
    } catch (e) {
      setErr(e instanceof Error ? e.message : 'Rejection failed.');
    }
  };

  const handleDriverSuspendToggle = async (d: DriverDto) => {
    const next = d.approvalStatus === 'SUSPENDED' ? 'APPROVED' : 'SUSPENDED';
    const reason = window.prompt(`${next === 'SUSPENDED' ? 'Suspend' : 'Reactivate'} driver ${d.displayName || d.username}?`, '');
    if (reason === null) return;
    setErr(''); setMsg('');
    try {
      await apiFetch(`/api/drivers/${d.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ verificationStatus: next, reason }),
      });
      setMsg(`Driver updated to ${next}.`);
      await loadDrivers();
    } catch (e) {
      setErr(e instanceof Error ? e.message : 'Status update failed.');
    }
  };

  const handleAddVehicle = async (e: React.FormEvent) => {
    e.preventDefault();
    setErr(''); setMsg('');
    try {
      await apiFetch('/api/vehicles', {
        method: 'POST',
        body: JSON.stringify({
          ...vForm,
          manufacturingYear: vForm.manufacturingYear ? Number(vForm.manufacturingYear) : null,
          maxLoadCapacityKg: Number(vForm.maxLoadCapacityKg),
          insuranceExpiryDate: vForm.insuranceExpiryDate || null,
          fitnessCertificateExpiryDate: vForm.fitnessCertificateExpiryDate || null,
          pollutionCertificateExpiryDate: vForm.pollutionCertificateExpiryDate || null,
        }),
      });
      setShowAddVehicle(false);
      setVForm({
        registrationNumber: '', vehicleType: 'VAN', brand: '', model: '',
        manufacturingYear: '2024', maxLoadCapacityKg: '1000',
        insuranceExpiryDate: '', fitnessCertificateExpiryDate: '', pollutionCertificateExpiryDate: '',
      });
      setMsg('Vehicle registered.');
      await loadVehicles();
      onRefresh?.();
    } catch (e2) {
      setErr(e2 instanceof Error ? e2.message : 'Vehicle registration failed.');
    }
  };

  const handleVehicleStatus = async (id: number, status: string) => {
    setErr(''); setMsg('');
    try {
      await apiFetch(`/api/vehicles/${id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      });
      setMsg(`Vehicle status updated to ${status}.`);
      await loadVehicles();
      onRefresh?.();
    } catch (e) {
      setErr(e instanceof Error ? e.message : 'Vehicle status change failed.');
    }
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="dispatch-card" style={{ padding: '18px 22px', display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
        <div>
          <h2 style={{ margin: 0, fontSize: '1.25rem', fontWeight: 700, color: '#0F172A' }}>Driver, Vehicle &amp; Fleet Management</h2>
          <p style={{ margin: '4px 0 0 0', fontSize: '0.85rem', color: '#64748B' }}>
            Verify driver licences, manage vehicle fleet &amp; document expiry, and monitor active dispatch capacity.
          </p>
        </div>
        <div style={{ display: 'flex', gap: 8 }}>
          {(['drivers', 'vehicles', 'assignments'] as const).map((t) => (
            <button
              key={t}
              type="button"
              className={subTab === t ? 'dispatch-btn dispatch-btn-primary' : 'dispatch-btn dispatch-btn-secondary'}
              onClick={() => setSubTab(t)}
            >
              {t === 'drivers' ? `Drivers (${drivers.length})` : t === 'vehicles' ? `Vehicles (${vehicles.length})` : `Active Assignments (${assignments.length})`}
            </button>
          ))}
        </div>
      </div>

      {err && <div className="dispatch-card" style={{ padding: 12, color: '#B91C1C', background: '#FEF2F2' }}>{err}</div>}
      {msg && <div className="dispatch-card" style={{ padding: 12, color: '#065F46', background: '#ECFDF5' }}>{msg}</div>}

      {subTab === 'drivers' && (
        <>
          <div className="dispatch-card" style={{ padding: 14, display: 'flex', gap: 10, flexWrap: 'wrap' }}>
            <input className="input" style={{ maxWidth: 260 }} placeholder="Search name, email, licence..." value={driverSearch} onChange={(e) => setDriverSearch(e.target.value)} />
            <select className="dispatch-region-select" value={approvalFilter} onChange={(e) => setApprovalFilter(e.target.value)}>
              <option value="ALL">All Approval States</option>
              <option value="PENDING">Pending Approval</option>
              <option value="APPROVED">Approved</option>
              <option value="REJECTED">Rejected</option>
              <option value="SUSPENDED">Suspended</option>
            </select>
          </div>
          <div className="dispatch-card" style={{ padding: 0, overflowX: 'auto' }}>
            <table className="dispatch-activity-table">
              <thead>
                <tr><th>Driver</th><th>Licence</th><th>Availability</th><th>Approval</th><th>Actions</th></tr>
              </thead>
              <tbody>
                {drivers.length === 0 ? (
                  <tr><td colSpan={5} style={{ textAlign: 'center', padding: 24, color: '#64748B' }}>No drivers found.</td></tr>
                ) : drivers.map((d) => (
                  <tr key={d.id}>
                    <td>
                      <strong>{d.displayName || d.username}</strong>
                      <div style={{ fontSize: 12, color: '#64748B' }}>{d.email} {d.phoneNumber ? `· ${d.phoneNumber}` : ''}</div>
                    </td>
                    <td>
                      <div>{d.licenseNumber || 'Not provided'}</div>
                      <div style={{ fontSize: 11, color: d.licenseExpired ? '#B91C1C' : '#64748B' }}>
                        Exp: {d.licenseExpiryDate || '—'} {d.licenseExpired ? '(EXPIRED)' : ''}
                        {d.hasLicenseDocument && (
                          <> · <a href={`/api/drivers/${d.id}/document`} target="_blank" rel="noreferrer">View Doc</a></>
                        )}
                      </div>
                    </td>
                    <td>{d.availabilityStatus}</td>
                    <td>
                      <span className="status-pill status-pill-info">{d.approvalStatus}</span>
                      {d.rejectionReason && <div style={{ fontSize: 11, color: '#B91C1C' }}>{d.rejectionReason}</div>}
                    </td>
                    <td>
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        {d.approvalStatus === 'PENDING' && (
                          <>
                            <button type="button" className="dispatch-btn dispatch-btn-primary" style={{ padding: '4px 10px', fontSize: 12 }} onClick={() => handleApproveDriver(d.id)}>Approve</button>
                            <button type="button" className="dispatch-btn" style={{ padding: '4px 10px', fontSize: 12, background: '#FEF2F2', color: '#B91C1C', border: '1px solid #FCA5A5' }} onClick={() => handleRejectDriver(d.id)}>Reject</button>
                          </>
                        )}
                        {(d.approvalStatus === 'APPROVED' || d.approvalStatus === 'SUSPENDED') && (
                          <button type="button" className="dispatch-btn dispatch-btn-secondary" style={{ padding: '4px 10px', fontSize: 12 }} onClick={() => handleDriverSuspendToggle(d)}>
                            {d.approvalStatus === 'SUSPENDED' ? 'Reactivate' : 'Suspend'}
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </>
      )}

      {subTab === 'vehicles' && (
        <>
          <div className="dispatch-card" style={{ padding: 14, display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 10 }}>
            <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
              <input className="input" style={{ maxWidth: 240 }} placeholder="Search plate, brand, model..." value={vehicleSearch} onChange={(e) => setVehicleSearch(e.target.value)} />
              <select className="dispatch-region-select" value={vehicleStatusFilter} onChange={(e) => setVehicleStatusFilter(e.target.value)}>
                <option value="ALL">All Statuses</option>
                <option value="AVAILABLE">Available</option>
                <option value="IN_USE">In Use</option>
                <option value="MAINTENANCE">Maintenance</option>
                <option value="INACTIVE">Inactive</option>
              </select>
            </div>
            <button type="button" className="dispatch-btn dispatch-btn-primary" onClick={() => setShowAddVehicle(!showAddVehicle)}>
              {showAddVehicle ? 'Cancel' : '+ Register Vehicle'}
            </button>
          </div>

          {showAddVehicle && (
            <form className="dispatch-card" style={{ padding: 18, display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }} onSubmit={handleAddVehicle}>
              <input className="input" placeholder="Reg Number (e.g. TN-01-AB-1234) *" required value={vForm.registrationNumber} onChange={(e) => setVForm({ ...vForm, registrationNumber: e.target.value })} />
              <select className="input" value={vForm.vehicleType} onChange={(e) => setVForm({ ...vForm, vehicleType: e.target.value })}>
                <option value="BIKE">BIKE</option>
                <option value="THREE_WHEELER">THREE_WHEELER</option>
                <option value="VAN">VAN</option>
                <option value="TRUCK">TRUCK</option>
                <option value="OTHER">OTHER</option>
              </select>
              <input className="input" placeholder="Brand" value={vForm.brand} onChange={(e) => setVForm({ ...vForm, brand: e.target.value })} />
              <input className="input" placeholder="Model" value={vForm.model} onChange={(e) => setVForm({ ...vForm, model: e.target.value })} />
              <input className="input" type="number" placeholder="Year" value={vForm.manufacturingYear} onChange={(e) => setVForm({ ...vForm, manufacturingYear: e.target.value })} />
              <input className="input" type="number" step="1" min="1" required placeholder="Max Capacity (kg) *" value={vForm.maxLoadCapacityKg} onChange={(e) => setVForm({ ...vForm, maxLoadCapacityKg: e.target.value })} />
              <input className="input" type="date" title="Insurance Expiry" value={vForm.insuranceExpiryDate} onChange={(e) => setVForm({ ...vForm, insuranceExpiryDate: e.target.value })} />
              <input className="input" type="date" title="Fitness Expiry" value={vForm.fitnessCertificateExpiryDate} onChange={(e) => setVForm({ ...vForm, fitnessCertificateExpiryDate: e.target.value })} />
              <input className="input" type="date" title="Pollution Expiry" value={vForm.pollutionCertificateExpiryDate} onChange={(e) => setVForm({ ...vForm, pollutionCertificateExpiryDate: e.target.value })} />
              <button type="submit" className="dispatch-btn dispatch-btn-primary">Save Vehicle</button>
            </form>
          )}

          <div className="dispatch-card" style={{ padding: 0, overflowX: 'auto' }}>
            <table className="dispatch-activity-table">
              <thead>
                <tr><th>Registration</th><th>Type &amp; Model</th><th>Capacity</th><th>Documents</th><th>Status</th><th>Actions</th></tr>
              </thead>
              <tbody>
                {vehicles.length === 0 ? (
                  <tr><td colSpan={6} style={{ textAlign: 'center', padding: 24, color: '#64748B' }}>No vehicles registered.</td></tr>
                ) : vehicles.map((v) => (
                  <tr key={v.id}>
                    <td><strong>{v.registrationNumber}</strong></td>
                    <td>{v.vehicleType} {v.brand ? `· ${v.brand} ${v.model || ''}` : ''}</td>
                    <td>{v.maxLoadCapacityKg} kg</td>
                    <td>
                      {v.hasExpiredDocuments ? (
                        <span style={{ color: '#B91C1C', fontWeight: 700, fontSize: 12 }}>Expired Doc!</span>
                      ) : v.hasExpiringDocuments ? (
                        <span style={{ color: '#B45309', fontWeight: 700, fontSize: 12 }}>Expiring Soon</span>
                      ) : (
                        <span style={{ color: '#047857', fontSize: 12 }}>Valid</span>
                      )}
                    </td>
                    <td><span className="status-pill status-pill-info">{v.status}</span></td>
                    <td>
                      <div style={{ display: 'flex', gap: 6 }}>
                        {v.status !== 'AVAILABLE' && v.status !== 'IN_USE' && (
                          <button type="button" className="dispatch-btn dispatch-btn-secondary" style={{ padding: '4px 8px', fontSize: 11 }} onClick={() => handleVehicleStatus(v.id, 'AVAILABLE')}>Mark Available</button>
                        )}
                        {v.status === 'AVAILABLE' && (
                          <button type="button" className="dispatch-btn dispatch-btn-secondary" style={{ padding: '4px 8px', fontSize: 11 }} onClick={() => handleVehicleStatus(v.id, 'MAINTENANCE')}>Maintenance</button>
                        )}
                        {v.status !== 'INACTIVE' && v.status !== 'IN_USE' && (
                          <button type="button" className="dispatch-btn" style={{ padding: '4px 8px', fontSize: 11, background: '#FEF2F2', color: '#B91C1C', border: '1px solid #FCA5A5' }} onClick={() => handleVehicleStatus(v.id, 'INACTIVE')}>Deactivate</button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </>
      )}

      {subTab === 'assignments' && (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))', gap: 18 }}>
          {assignments.length === 0 ? (
            <div className="dispatch-card" style={{ padding: 24, color: '#64748B' }}>No active fleet assignments yet.</div>
          ) : assignments.map((a) => {
            const isHighLoad = a.capacityUtilizationPercentage >= 85;
            return (
              <div key={a.id} className="dispatch-card" style={{ padding: 20 }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 10 }}>
                  <div>
                    <h3 style={{ margin: 0, fontSize: '1.05rem', fontWeight: 700, color: '#0F172A' }}>{a.driverName}</h3>
                    <span style={{ fontSize: '12px', color: '#64748B' }}>{a.assignmentCode}</span>
                  </div>
                  <span style={{
                    padding: '3px 10px', borderRadius: 12, fontSize: '11px', fontWeight: 700,
                    backgroundColor: isHighLoad ? '#FEF2F2' : '#F0FDF4',
                    color: isHighLoad ? '#B91C1C' : '#166534',
                  }}>
                    {a.status}
                  </span>
                </div>
                <div style={{ fontSize: '12px', color: '#334155', marginBottom: 12 }}>
                  Vehicle: <strong>{a.vehiclePlate}</strong> ({a.vehicleType})
                </div>
                <div style={{ marginBottom: 10 }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '12px', marginBottom: 4 }}>
                    <span style={{ color: '#64748B' }}>Weight Capacity:</span>
                    <span style={{ fontWeight: 700, color: isHighLoad ? '#B91C1C' : '#0F172A' }}>
                      {a.currentWeightKg} / {a.maxWeightKg} kg ({a.capacityUtilizationPercentage}%)
                    </span>
                  </div>
                  <div className="dispatch-progress-bar">
                    <div className="dispatch-progress-fill" style={{ width: `${Math.min(100, a.capacityUtilizationPercentage)}%`, backgroundColor: isHighLoad ? '#EF4444' : '#10B981' }} />
                  </div>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '12px', color: '#64748B', borderTop: '1px solid #F1F5F9', paddingTop: 10 }}>
                  <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4 }}><MapPinIcon size={14} color="#64748B" /> {a.clusterName}</span>
                  <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4 }}><BoxParcelIcon size={14} color="#64748B" /> {a.assignedParcelsCount} parcels</span>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};
