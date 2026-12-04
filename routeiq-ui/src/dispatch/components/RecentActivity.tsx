import React, { useState } from 'react';
import { DashboardGridIcon, ArrowRightIcon, ClockTimeIcon } from './Icons';
import type { ActivityItem } from '../types/dispatch.types';

interface RecentActivityProps {
  activity?: ActivityItem[];
  onViewAll?: () => void;
}

export const RecentActivity: React.FC<RecentActivityProps> = ({ activity = [], onViewAll }) => {
  // Option to toggle between empty state matching Admin dashboard.jpg and live loaded activity
  const [showLiveTable, setShowLiveTable] = useState<boolean>(activity.length > 0);

  return (
    <div className="dispatch-card">
      <div className="dispatch-card-header">
        <div className="dispatch-card-header-left">
          <DashboardGridIcon size={18} color="#1769E8" />
          <span className="dispatch-card-title">Recent Activity</span>
        </div>

        <button
          type="button"
          className="dispatch-card-link"
          onClick={() => {
            setShowLiveTable(!showLiveTable);
            onViewAll && onViewAll();
          }}
        >
          <span>View All</span>
          <ArrowRightIcon size={14} />
        </button>
      </div>

      <div className="dispatch-activity-body">
        <table className="dispatch-activity-table">
          <thead>
            <tr>
              <th style={{ width: '22%' }}>Time</th>
              <th style={{ width: '33%' }}>Event</th>
              <th style={{ width: '45%' }}>Details</th>
            </tr>
          </thead>
          {showLiveTable && activity.length > 0 ? (
            <tbody>
              {activity.map((item, idx) => (
                <tr key={`${item.time}-${idx}`}>
                  <td style={{ fontWeight: 600, color: 'var(--color-text-secondary)' }}>{item.time}</td>
                  <td style={{ fontWeight: 600, color: 'var(--color-text-primary)' }}>{item.event}</td>
                  <td style={{ color: 'var(--color-text-muted)' }}>{item.details}</td>
                </tr>
              ))}
            </tbody>
          ) : (
            <tbody>
              <tr>
                <td colSpan={3} style={{ border: 'none', padding: 0 }}>
                  <div className="dispatch-activity-empty">
                    <ClockTimeIcon size={34} color="#68789D" />
                    <p style={{ margin: '10px 0 0 0', fontSize: '0.86rem', color: 'var(--color-text-muted)', fontWeight: 500 }}>
                      No recent activity
                    </p>
                    {activity.length > 0 && (
                      <button
                        type="button"
                        onClick={() => setShowLiveTable(true)}
                        style={{
                          marginTop: 8,
                          fontSize: 11,
                          color: 'var(--color-brand-600)',
                          background: 'none',
                          border: 'none',
                          cursor: 'pointer',
                          textDecoration: 'underline',
                        }}
                      >
                        Show {activity.length} recent activity logs
                      </button>
                    )}
                  </div>
                </td>
              </tr>
            </tbody>
          )}
        </table>
      </div>
    </div>
  );
};
