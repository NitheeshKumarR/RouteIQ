import React, { useState } from 'react';
import { AlertTriangleIcon, ArrowRightIcon, EmptyBellIllustration } from './Icons';
import type { AlertItem } from '../types/dispatch.types';

interface RecentAlertsProps {
  alerts?: AlertItem[];
  onViewAll?: () => void;
}

export const RecentAlerts: React.FC<RecentAlertsProps> = ({ alerts = [], onViewAll }) => {
  const [showActiveAlerts, setShowActiveAlerts] = useState<boolean>(false);

  const hasAlerts = alerts.length > 0 && showActiveAlerts;

  return (
    <div className="dispatch-card">
      <div className="dispatch-card-header">
        <div className="dispatch-card-header-left">
          <AlertTriangleIcon size={18} color="#E84654" />
          <span className="dispatch-card-title">Recent Alerts</span>
        </div>

        <button
          type="button"
          className="dispatch-card-link"
          onClick={() => {
            if (alerts.length > 0) {
              setShowActiveAlerts(!showActiveAlerts);
            }
            onViewAll && onViewAll();
          }}
        >
          <span>View All</span>
          <ArrowRightIcon size={14} />
        </button>
      </div>

      {!hasAlerts ? (
        <div className="dispatch-alerts-body">
          <EmptyBellIllustration size={56} />
          <h4 className="dispatch-empty-title">No recent Alerts</h4>
          <p className="dispatch-empty-sub">You're all clear!</p>
          {alerts.length > 0 && (
            <button
              type="button"
              onClick={() => setShowActiveAlerts(true)}
              style={{
                marginTop: 12,
                fontSize: 11,
                color: 'var(--color-brand-600)',
                background: 'none',
                border: 'none',
                cursor: 'pointer',
                textDecoration: 'underline',
              }}
            >
              Show {alerts.length} background alert notifications
            </button>
          )}
        </div>
      ) : (
        <div className="dispatch-alert-list">
          {alerts.map((alert) => (
            <div
              key={alert.id}
              className={`dispatch-alert-item ${
                alert.severity === 'WARNING'
                  ? 'warning'
                  : alert.severity === 'INFO'
                  ? 'info'
                  : ''
              }`}
            >
              <div>
                <div className="dispatch-alert-title">{alert.title}</div>
                <div className="dispatch-alert-desc">{alert.description}</div>
              </div>
              <span className="dispatch-alert-time">{alert.timestamp}</span>
            </div>
          ))}
          <button
            type="button"
            onClick={() => setShowActiveAlerts(false)}
            style={{
              marginTop: 6,
              fontSize: 11,
              color: 'var(--color-text-muted)',
              background: 'none',
              border: 'none',
              cursor: 'pointer',
              alignSelf: 'center',
            }}
          >
            Show clear state
          </button>
        </div>
      )}
    </div>
  );
};
