import React, { useEffect, useState } from 'react';
import { apiFetch } from '../../services/apiClient';

type AuditLog = {
  id: number;
  actorUsername: string;
  action: string;
  entityType: string;
  entityId?: number;
  details: string;
  createdAt: string;
};

export const SettingsView: React.FC = () => {
  const [logs, setLogs] = useState<AuditLog[]>([]);

  useEffect(() => {
    apiFetch<{ content: AuditLog[] }>('/api/admin/audit-logs?size=25')
      .then((res) => setLogs(res.content || []))
      .catch(() => {});
  }, []);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="dispatch-card" style={{ padding: 0, overflowX: 'auto' }}>
        <div className="dispatch-card-header">
          <span className="dispatch-card-title">Security Audit Trail</span>
        </div>
        <table className="dispatch-activity-table">
          <thead>
            <tr><th>Time</th><th>Actor</th><th>Action</th><th>Entity</th><th>Details</th></tr>
          </thead>
          <tbody>
            {logs.length === 0 ? (
              <tr><td colSpan={5} style={{ textAlign: 'center', padding: 20, color: 'var(--color-text-muted)' }}>No audit entries yet.</td></tr>
            ) : logs.map((l) => (
              <tr key={l.id}>
                <td>{new Date(l.createdAt).toLocaleString()}</td>
                <td><strong>{l.actorUsername}</strong></td>
                <td><span className="status-pill status-pill-info">{l.action}</span></td>
                <td>{l.entityType} {l.entityId ? `#${l.entityId}` : ''}</td>
                <td>{l.details}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
};
