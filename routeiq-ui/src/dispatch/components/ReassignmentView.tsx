import React, { useCallback, useEffect, useState } from 'react';
import type { Assignment, Route } from '../types/dispatch.types';
import { apiFetch } from '../../services/apiClient';
import { AlertTriangleIcon, CheckIcon } from './Icons';

interface ReassignmentViewProps {
  assignments: Assignment[];
  routes?: Route[];
  onRefresh?: () => void;
}

type IncidentItem = {
  id: number;
  incidentCode: string;
  driverId: number;
  driverName: string;
  assignmentId?: number;
  assignmentCode?: string;
  vehicleId?: number;
  vehiclePlate?: string;
  incidentType: string;
  severity: string;
  priorityScore: number;
  priorityReason: string;
  description: string;
  location?: string;
  blocksDelivery: boolean;
  status: string;
  adminRemarks?: string;
  createdAt: string;
};

type ReplacementCandidate = {
  candidateType: string;
  driverId: number;
  driverName: string;
  driverAvailability: string;
  vehicleId: number;
  vehiclePlate: string;
  vehicleType: string;
  vehicleMaxCapacityKg: number;
  remainingCapacityKg: number;
  projectedUtilizationPercentage: number;
  hostAssignmentId?: number | null;
  hostAssignmentCode?: string | null;
  estimatedDetourKm: number;
  score: number;
  fitsAllRemaining: boolean;
  fitParcelCount: number;
  explanation: string;
};

type RecommendationResponse = {
  originalAssignmentId: number;
  originalAssignmentCode: string;
  remainingParcelCount: number;
  remainingWeightKg: number;
  candidates: ReplacementCandidate[];
  unassignableParcelIds: number[];
  summary: string;
};

type ReassignmentRequestItem = {
  id: number;
  requestCode: string;
  incidentId: number;
  incidentCode: string;
  incidentSeverity: string;
  originalAssignmentId: number;
  originalAssignmentCode: string;
  originalDriverName: string;
  originalVehiclePlate: string;
  proposedDriverId?: number;
  proposedDriverName?: string;
  proposedVehicleId?: number;
  proposedVehiclePlate?: string;
  hostAssignmentId?: number;
  reason: string;
  status: string;
  adminRemarks?: string;
  resultingAssignmentId?: number;
  createdAt: string;
};

export const ReassignmentView: React.FC<ReassignmentViewProps> = ({ onRefresh }) => {
  const [incidents, setIncidents] = useState<IncidentItem[]>([]);
  const [requests, setRequests] = useState<ReassignmentRequestItem[]>([]);
  const [selectedIncidentId, setSelectedIncidentId] = useState<number | null>(null);
  const [recs, setRecs] = useState<RecommendationResponse | null>(null);
  const [selectedCandidateIdx, setSelectedCandidateIdx] = useState<number>(0);
  const [adminRemarks, setAdminRemarks] = useState('');
  const [busy, setBusy] = useState(false);
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  const load = useCallback(async () => {
    setErr('');
    try {
      const [incList, reqList] = await Promise.all([
        apiFetch<IncidentItem[]>('/api/incidents'),
        apiFetch<ReassignmentRequestItem[]>('/api/reassignments'),
      ]);
      setIncidents(incList);
      setRequests(reqList);
      if (incList.length > 0 && !selectedIncidentId) {
        setSelectedIncidentId(incList[0].id);
      }
    } catch (e) {
      setErr(e instanceof Error ? e.message : 'Unable to load incidents and reassignments.');
    }
  }, [selectedIncidentId]);

  useEffect(() => { void load(); }, [load]);

  const currentIncident = incidents.find((i) => i.id === selectedIncidentId) || null;
  const linkedRequest = currentIncident ? requests.find((r) => r.incidentId === currentIncident.id) : null;

  useEffect(() => {
    setRecs(null);
    setSelectedCandidateIdx(0);
    if (currentIncident && currentIncident.assignmentId && currentIncident.blocksDelivery) {
      apiFetch<RecommendationResponse>(`/api/reassignments/recommendations/${currentIncident.id}`)
        .then(setRecs)
        .catch(() => setRecs(null));
    }
  }, [currentIncident]);

  const runAction = async (fn: () => Promise<void>) => {
    setBusy(true); setErr(''); setMsg('');
    try {
      await fn();
      await load();
      onRefresh?.();
    } catch (e) {
      setErr(e instanceof Error ? e.message : 'Operation failed.');
    } finally {
      setBusy(false);
    }
  };

  const handleIncidentAction = (action: 'review' | 'approve' | 'reject' | 'resolve') => {
    if (!currentIncident) return;
    let remarks = adminRemarks.trim();
    if (action === 'reject' && !remarks) {
      const p = window.prompt('Enter mandatory rejection reason:', '');
      if (!p || !p.trim()) return;
      remarks = p.trim();
    }
    return runAction(async () => {
      const method = action === 'review' ? 'PATCH' : 'POST';
      await apiFetch(`/api/incidents/${currentIncident.id}/${action}`, {
        method,
        body: action === 'review' ? undefined : JSON.stringify({ adminRemarks: remarks, resolutionNotes: remarks }),
      });
      setMsg(`Incident ${currentIncident.incidentCode} updated (${action}).`);
    });
  };

  const handleCreateAndOrApproveReassignment = () => {
    if (!currentIncident) return;
    const chosen = recs?.candidates[selectedCandidateIdx];
    return runAction(async () => {
      let reqId = linkedRequest?.id;
      if (!reqId) {
        const created = await apiFetch<ReassignmentRequestItem>('/api/reassignments', {
          method: 'POST',
          body: JSON.stringify({
            incidentId: currentIncident.id,
            originalAssignmentId: currentIncident.assignmentId,
            proposedDriverId: chosen?.driverId,
            proposedVehicleId: chosen?.vehicleId,
            hostAssignmentId: chosen?.hostAssignmentId || undefined,
            reason: `Disruption recovery for ${currentIncident.incidentCode}`,
          }),
        });
        reqId = created.id;
      }
      if (chosen) {
        const approved = await apiFetch<ReassignmentRequestItem>(`/api/reassignments/${reqId}/approve`, {
          method: 'POST',
          body: JSON.stringify({
            proposedDriverId: chosen.driverId,
            proposedVehicleId: chosen.vehicleId,
            hostAssignmentId: chosen.hostAssignmentId || undefined,
            adminRemarks: adminRemarks.trim() || `Approved ${chosen.candidateType} replacement`,
          }),
        });
        setMsg(`Reassignment ${approved.requestCode} approved! Assignment updated atomically.`);
      } else {
        setMsg('Reassignment request created in PENDING state (no automatic candidate selected).');
      }
    });
  };

  const handleRejectReassignment = (reqId: number) => {
    const reason = window.prompt('Enter mandatory reassignment rejection reason:', '');
    if (!reason || !reason.trim()) return;
    return runAction(async () => {
      await apiFetch(`/api/reassignments/${reqId}/reject`, {
        method: 'POST',
        body: JSON.stringify({ adminRemarks: reason.trim() }),
      });
      setMsg('Reassignment request rejected; original assignment preserved.');
    });
  };

  const openIncidents = incidents.filter((i) => i.status !== 'RESOLVED' && i.status !== 'REJECTED').length;

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
        <span className="status-pill status-pill-danger" style={{ padding: '4px 12px', fontWeight: 700 }}>
          <AlertTriangleIcon size={14} color="#B72B3D" />
          <span>{openIncidents} Open Incident(s)</span>
        </span>
      </div>

      {err && <div className="dispatch-card" style={{ padding: 12, color: '#B72B3D', background: 'var(--color-danger-soft)' }}>{err}</div>}
      {msg && <div className="dispatch-card" style={{ padding: 12, color: '#087A51', background: 'var(--color-success-soft)' }}>{msg}</div>}

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(min(100%, 340px), 1fr))', gap: 18 }}>
        {/* Left: Incident Queue */}
        <div className="dispatch-card" style={{ padding: 18 }}>
          <h3 style={{ margin: '0 0 12px 0' }}>Reported Incidents ({incidents.length})</h3>
          {incidents.length === 0 ? (
            <p style={{ color: 'var(--color-text-muted)', fontSize: 13 }}>No incidents reported.</p>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              {incidents.map((inc) => {
                const selected = inc.id === selectedIncidentId;
                return (
                  <div
                    key={inc.id}
                    onClick={() => setSelectedIncidentId(inc.id)}
                    style={{
                      padding: 12, borderRadius: 10, cursor: 'pointer',
                      border: selected ? '2px solid var(--color-brand-500)' : '1px solid var(--color-border)',
                      backgroundColor: selected ? 'var(--color-brand-50)' : 'var(--color-surface-card)',
                    }}
                  >
                    <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12, fontWeight: 700 }}>
                      <span>{inc.incidentCode} · {inc.incidentType}</span>
                      <span className="status-pill status-pill-info">{inc.severity} · {inc.status}</span>
                    </div>
                    <div style={{ fontSize: 13, marginTop: 4 }}>{inc.driverName} {inc.vehiclePlate ? `(${inc.vehiclePlate})` : ''}</div>
                    <div style={{ fontSize: 12, color: 'var(--color-text-muted)', marginTop: 2 }}>{inc.description}</div>
                    <div style={{ fontSize: 11, color: 'var(--color-text-secondary)', marginTop: 4 }}>Priority {inc.priorityScore}/100: {inc.priorityReason}</div>
                  </div>
                );
              })}
            </div>
          )}
        </div>

        {/* Right: Incident Review & Replacement Recommendations */}
        <div className="dispatch-card" style={{ padding: 20 }}>
          {!currentIncident ? (
            <p style={{ color: 'var(--color-text-muted)' }}>Select an incident to review and manage recovery.</p>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <h3 style={{ margin: 0 }}>{currentIncident.incidentCode} — {currentIncident.incidentType}</h3>
                <span className="status-pill status-pill-info">{currentIncident.status}</span>
              </div>

              <div style={{ fontSize: 13, background: 'var(--color-surface-subtle)', padding: 12, borderRadius: 10 }}>
                <div><strong>Driver:</strong> {currentIncident.driverName} · <strong>Assignment:</strong> {currentIncident.assignmentCode || 'None'} · <strong>Vehicle:</strong> {currentIncident.vehiclePlate || 'None'}</div>
                <div><strong>Location:</strong> {currentIncident.location || 'Not specified'} · <strong>Blocks Delivery:</strong> {currentIncident.blocksDelivery ? 'YES' : 'NO'}</div>
                <div style={{ marginTop: 4 }}><strong>Description:</strong> {currentIncident.description}</div>
              </div>

              <input className="input" placeholder="Administrator remarks / resolution notes..." value={adminRemarks} onChange={(e) => setAdminRemarks(e.target.value)} />

              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                {currentIncident.status === 'REPORTED' && (
                  <button type="button" className="dispatch-btn dispatch-btn-secondary" disabled={busy} onClick={() => handleIncidentAction('review')}>Mark Under Review</button>
                )}
                {(currentIncident.status === 'REPORTED' || currentIncident.status === 'UNDER_REVIEW') && (
                  <>
                    <button type="button" className="dispatch-btn dispatch-btn-primary" disabled={busy} onClick={() => handleIncidentAction('approve')}>Approve Incident</button>
                    <button type="button" className="dispatch-btn" style={{ background: 'var(--color-danger-soft)', color: '#B72B3D', border: '1px solid #FCA5A5' }} disabled={busy} onClick={() => handleIncidentAction('reject')}>Reject Incident</button>
                  </>
                )}
                {currentIncident.status === 'APPROVED' && (
                  <button type="button" className="dispatch-btn dispatch-btn-secondary" disabled={busy} onClick={() => handleIncidentAction('resolve')}>Mark Resolved</button>
                )}
              </div>

              {currentIncident.blocksDelivery && currentIncident.assignmentId && (
                <div style={{ borderTop: '1px solid var(--color-border)', paddingTop: 14 }}>
                  <h4 style={{ margin: '0 0 8px 0' }}>Replacement Recommendations</h4>
                  {!recs ? (
                    <p style={{ fontSize: 13, color: 'var(--color-text-muted)' }}>No recommendations available.</p>
                  ) : (
                    <>
                      <p style={{ fontSize: 12, color: 'var(--color-text-secondary)', marginTop: 0 }}>
                        {recs.summary} ({recs.remainingParcelCount} undelivered parcels, {recs.remainingWeightKg} kg)
                      </p>
                      {recs.candidates.length === 0 ? (
                        <div style={{ padding: 10, borderRadius: 10, background: 'var(--color-danger-soft)', color: '#B72B3D', fontSize: 13 }}>
                          No eligible replacement drivers or spare-capacity vehicles currently available.
                        </div>
                      ) : (
                        <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                          {recs.candidates.map((c, idx) => (
                            <label
                              key={`${c.driverId}-${c.vehicleId}-${idx}`}
                              style={{
                                display: 'flex', gap: 10, padding: 10, borderRadius: 10, cursor: 'pointer',
                                border: selectedCandidateIdx === idx ? '2px solid var(--color-brand-500)' : '1px solid var(--color-border)',
                                background: selectedCandidateIdx === idx ? 'var(--color-brand-50)' : 'var(--color-surface-card)',
                              }}
                            >
                              <input type="radio" name="repCandidate" checked={selectedCandidateIdx === idx} onChange={() => setSelectedCandidateIdx(idx)} />
                              <div style={{ fontSize: 12, flex: 1 }}>
                                <div style={{ fontWeight: 700 }}>
                                  {c.driverName} — {c.vehiclePlate} ({c.vehicleType})
                                  <span style={{ marginLeft: 8, padding: '2px 8px', borderRadius: 999, background: c.candidateType === 'ACTIVE_ROUTE_SPARE_CAPACITY' ? 'var(--color-info-soft)' : 'var(--color-success-soft)', color: c.candidateType === 'ACTIVE_ROUTE_SPARE_CAPACITY' ? '#5636C5' : '#087A51', fontSize: 10 }}>
                                    {c.candidateType === 'ACTIVE_ROUTE_SPARE_CAPACITY' ? 'Active Route Spare Capacity' : 'Dedicated Available'}
                                  </span>
                                </div>
                                <div style={{ color: 'var(--color-text-secondary)', marginTop: 2 }}>{c.explanation}</div>
                              </div>
                            </label>
                          ))}
                        </div>
                      )}

                      {(!linkedRequest || linkedRequest.status === 'PENDING') && (
                        <div style={{ display: 'flex', gap: 8, marginTop: 12 }}>
                          <button
                            type="button"
                            className="dispatch-btn dispatch-btn-primary"
                            disabled={busy || (recs.candidates.length === 0 && !linkedRequest)}
                            onClick={handleCreateAndOrApproveReassignment}
                          >
                            <CheckIcon size={14} /> {linkedRequest ? 'Approve Selected Reassignment' : 'Create & Approve Reassignment'}
                          </button>
                          {linkedRequest && (
                            <button
                              type="button"
                              className="dispatch-btn"
                              style={{ background: 'var(--color-danger-soft)', color: '#B72B3D', border: '1px solid #FCA5A5' }}
                              disabled={busy}
                              onClick={() => handleRejectReassignment(linkedRequest.id)}
                            >
                              Reject Reassignment
                            </button>
                          )}
                        </div>
                      )}
                      {linkedRequest && linkedRequest.status !== 'PENDING' && (
                        <div style={{ marginTop: 10, padding: 10, borderRadius: 10, background: 'var(--color-success-soft)', color: '#087A51', fontSize: 13 }}>
                          Reassignment {linkedRequest.requestCode}: <strong>{linkedRequest.status}</strong> → {linkedRequest.proposedDriverName} ({linkedRequest.proposedVehiclePlate})
                        </div>
                      )}
                    </>
                  )}
                </div>
              )}
            </div>
          )}
        </div>
      </div>

      {/* Reassignment History */}
      <div className="dispatch-card" style={{ padding: 0, overflowX: 'auto' }}>
        <div className="dispatch-card-header">
          <span className="dispatch-card-title">Reassignment History &amp; Recovery Audit</span>
        </div>
        <table className="dispatch-activity-table">
          <thead>
            <tr><th>Request</th><th>Incident</th><th>Original</th><th>Replacement</th><th>Status</th><th>Remarks</th></tr>
          </thead>
          <tbody>
            {requests.length === 0 ? (
              <tr><td colSpan={6} style={{ textAlign: 'center', padding: 16, color: 'var(--color-text-muted)' }}>No reassignment requests yet.</td></tr>
            ) : requests.map((r) => (
              <tr key={r.id}>
                <td><strong>{r.requestCode}</strong></td>
                <td>{r.incidentCode} ({r.incidentSeverity})</td>
                <td>{r.originalDriverName} ({r.originalVehiclePlate})</td>
                <td>{r.proposedDriverName ? `${r.proposedDriverName} (${r.proposedVehiclePlate})` : '—'}</td>
                <td><span className="status-pill status-pill-info">{r.status}</span></td>
                <td>{r.adminRemarks || r.reason}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
};
