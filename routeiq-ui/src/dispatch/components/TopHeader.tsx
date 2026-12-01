import React, { useState, useRef, useEffect } from 'react';
import {
  BellNotificationIcon,
  ChevronDownIcon,
  XCloseIcon,
  AlertTriangleIcon,
  CheckCheckIcon,
  ZapIcon,
} from './Icons';
import type { AlertItem } from '../types/dispatch.types';

export interface NotificationItem {
  id: string;
  title: string;
  message: string;
  time: string;
  severity: 'CRITICAL' | 'WARNING' | 'INFO';
  read: boolean;
  targetNav?: string;
  actionLabel?: string;
}

interface TopHeaderProps {
  systemStatus?: string;
  unreadCount?: number;
  userName?: string;
  onNavigate?: (nav: string) => void;
  alerts?: AlertItem[];
}

export const TopHeader: React.FC<TopHeaderProps> = ({
  systemStatus = 'Online',
  unreadCount: _initialUnreadCount = 2,
  userName = 'Admin',
  onNavigate,
  alerts = [],
}) => {
  const [isOpen, setIsOpen] = useState<boolean>(false);
  const [filter, setFilter] = useState<'ALL' | 'UNREAD' | 'CRITICAL'>('ALL');
  const dropdownRef = useRef<HTMLDivElement>(null);

  // Initialize notifications from real backend /api/notifications + alerts
  const [notifications, setNotifications] = useState<NotificationItem[]>([]);

  useEffect(() => {
    let mounted = true;
    import('../../services/apiClient').then(({ apiFetch }) => {
      apiFetch<Array<{ id: number; title: string; message: string; severity: string; read: boolean; targetRoute?: string; createdAt: string }>>('/api/notifications')
        .then((items) => {
          if (!mounted) return;
          setNotifications(items.map((n) => ({
            id: `db-${n.id}`,
            title: n.title,
            message: n.message,
            time: new Date(n.createdAt).toLocaleTimeString(),
            severity: (n.severity as 'CRITICAL' | 'WARNING' | 'INFO') || 'INFO',
            read: n.read,
            targetNav: n.targetRoute || 'Reassignment',
            actionLabel: 'Open',
          })));
        })
        .catch(() => {});
    });
    return () => { mounted = false; };
  }, []);

  // Sync backend alerts into notification stream if new ones arrive
  useEffect(() => {
    if (alerts && alerts.length > 0) {
      setNotifications((prev) => {
        const existingIds = new Set(prev.map((n) => n.id));
        const newItems: NotificationItem[] = alerts
          .filter((a) => !existingIds.has(a.id))
          .map((a) => ({
            id: a.id,
            title: a.title,
            message: a.description,
            time: a.timestamp,
            severity: a.severity,
            read: false,
            targetNav: a.severity === 'CRITICAL' ? 'Reassignment' : 'Dashboard',
            actionLabel: a.severity === 'CRITICAL' ? 'View Reassignment' : 'View Details',
          }));
        return newItems.length > 0 ? [...newItems, ...prev] : prev;
      });
    }
  }, [alerts]);

  // Close popover when clicking outside or pressing Escape
  useEffect(() => {
    const handleClickOutside = (e: MouseEvent) => {
      if (dropdownRef.current && !dropdownRef.current.contains(e.target as Node)) {
        setIsOpen(false);
      }
    };

    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        setIsOpen(false);
      }
    };

    if (isOpen) {
      document.addEventListener('mousedown', handleClickOutside);
      document.addEventListener('keydown', handleKeyDown);
    }
    return () => {
      document.removeEventListener('mousedown', handleClickOutside);
      document.removeEventListener('keydown', handleKeyDown);
    };
  }, [isOpen]);

  const unreadCount = notifications.filter((n) => !n.read).length;

  const handleMarkAllRead = () => {
    setNotifications((prev) => prev.map((n) => ({ ...n, read: true })));
  };

  const handleToggleRead = (id: string, e: React.MouseEvent) => {
    e.stopPropagation();
    setNotifications((prev) =>
      prev.map((n) => (n.id === id ? { ...n, read: !n.read } : n))
    );
  };

  const handleDismiss = (id: string, e: React.MouseEvent) => {
    e.stopPropagation();
    setNotifications((prev) => prev.filter((n) => n.id !== id));
  };

  const handleClearAll = () => {
    setNotifications([]);
  };

  const handleItemClick = (item: NotificationItem) => {
    // Mark as read
    setNotifications((prev) =>
      prev.map((n) => (n.id === item.id ? { ...n, read: true } : n))
    );

    // Navigate to respective view
    if (item.targetNav && onNavigate) {
      onNavigate(item.targetNav);
      setIsOpen(false);
    }
  };

  const filteredNotifications = notifications.filter((n) => {
    if (filter === 'UNREAD') return !n.read;
    if (filter === 'CRITICAL') return n.severity === 'CRITICAL';
    return true;
  });

  return (
    <header className="dispatch-header">
      <div className="dispatch-header-title">
        <h1>Admin Dashboard</h1>
        <p>Monitor operations and manage disruptions</p>
      </div>

      <div className="dispatch-header-actions">
        {/* Live System Status Pill */}
        <div className="dispatch-status-badge">
          <span className="dispatch-status-dot" />
          <span>{systemStatus}</span>
        </div>

        {/* Interactive Notifications Button & Popover Dropdown */}
        <div className="dispatch-notifications-wrapper" ref={dropdownRef}>
          <button
            type="button"
            className={`dispatch-notification-btn ${isOpen ? 'active' : ''}`}
            aria-label="View notifications"
            title={`${unreadCount} unread alerts (Click to open)`}
            onClick={() => setIsOpen((prev) => !prev)}
          >
            <BellNotificationIcon size={19} />
            {unreadCount > 0 && (
              <span className="dispatch-notification-badge">{unreadCount}</span>
            )}
          </button>

          {/* Popover Dropdown */}
          {isOpen && (
            <div className="dispatch-notifications-popover" role="dialog" aria-label="Notifications">
              {/* Dropdown Header */}
              <div className="dispatch-notif-header">
                <div className="dispatch-notif-title-row">
                  <h3 className="dispatch-notif-title">Notifications</h3>
                  {unreadCount > 0 && (
                    <span className="dispatch-notif-badge-count">{unreadCount} New</span>
                  )}
                </div>

                <div className="dispatch-notif-actions-header">
                  {unreadCount > 0 && (
                    <button
                      type="button"
                      className="dispatch-notif-text-btn"
                      onClick={handleMarkAllRead}
                      title="Mark all notifications as read"
                    >
                      Mark all read
                    </button>
                  )}
                  <button
                    type="button"
                    className="dispatch-notif-close-btn"
                    onClick={() => setIsOpen(false)}
                    aria-label="Close notifications menu"
                  >
                    <XCloseIcon size={16} />
                  </button>
                </div>
              </div>

              {/* Filter Tabs */}
              <div className="dispatch-notif-tabs">
                <button
                  type="button"
                  className={`dispatch-notif-tab ${filter === 'ALL' ? 'active' : ''}`}
                  onClick={() => setFilter('ALL')}
                >
                  All ({notifications.length})
                </button>
                <button
                  type="button"
                  className={`dispatch-notif-tab ${filter === 'UNREAD' ? 'active' : ''}`}
                  onClick={() => setFilter('UNREAD')}
                >
                  Unread ({unreadCount})
                </button>
                <button
                  type="button"
                  className={`dispatch-notif-tab ${filter === 'CRITICAL' ? 'active' : ''}`}
                  onClick={() => setFilter('CRITICAL')}
                >
                  Critical ({notifications.filter((n) => n.severity === 'CRITICAL').length})
                </button>
              </div>

              {/* Notification Items List */}
              <div className="dispatch-notif-list">
                {filteredNotifications.length === 0 ? (
                  <div className="dispatch-notif-empty">
                    <CheckCheckIcon size={34} color="#10B981" />
                    <p style={{ margin: '10px 0 2px 0', fontSize: '13px', fontWeight: 600, color: '#334155' }}>
                      {filter === 'UNREAD'
                        ? 'No unread notifications'
                        : filter === 'CRITICAL'
                        ? 'No critical alerts'
                        : 'No notifications'}
                    </p>
                    <span style={{ fontSize: '12px', color: '#94A3B8' }}>
                      All operational dispatches are currently running smoothly.
                    </span>
                  </div>
                ) : (
                  filteredNotifications.map((item) => (
                    <div
                      key={item.id}
                      className={`dispatch-notif-item ${!item.read ? 'unread' : ''}`}
                      onClick={() => handleItemClick(item)}
                    >
                      <div className="dispatch-notif-icon-col">
                        <div
                          className={`dispatch-notif-icon-circle ${item.severity.toLowerCase()}`}
                        >
                          {item.severity === 'CRITICAL' ? (
                            <AlertTriangleIcon size={16} color="#EF4444" />
                          ) : item.severity === 'WARNING' ? (
                            <AlertTriangleIcon size={16} color="#F59E0B" />
                          ) : (
                            <ZapIcon size={16} color="#2F65F6" />
                          )}
                        </div>
                      </div>

                      <div className="dispatch-notif-content">
                        <div className="dispatch-notif-item-top">
                          <span className="dispatch-notif-item-title">{item.title}</span>
                          <span className="dispatch-notif-item-time">{item.time}</span>
                        </div>

                        <p className="dispatch-notif-item-desc">{item.message}</p>

                        <div className="dispatch-notif-item-footer">
                          {item.actionLabel ? (
                            <span className="dispatch-notif-action-tag">
                              {item.actionLabel} →
                            </span>
                          ) : (
                            <span />
                          )}

                          <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                            <button
                              type="button"
                              className="dispatch-notif-dismiss-btn"
                              title={item.read ? 'Mark as unread' : 'Mark as read'}
                              onClick={(e) => handleToggleRead(item.id, e)}
                            >
                              <span style={{ fontSize: '11px', color: '#64748B' }}>
                                {item.read ? 'Unread' : 'Read'}
                              </span>
                            </button>
                            <button
                              type="button"
                              className="dispatch-notif-dismiss-btn"
                              title="Dismiss notification"
                              onClick={(e) => handleDismiss(item.id, e)}
                            >
                              <XCloseIcon size={13} color="#94A3B8" />
                            </button>
                          </div>
                        </div>
                      </div>
                    </div>
                  ))
                )}
              </div>

              {/* Dropdown Footer */}
              <div className="dispatch-notif-footer">
                <button
                  type="button"
                  className="dispatch-notif-text-btn"
                  onClick={handleClearAll}
                  style={{ color: '#94A3B8' }}
                >
                  Clear all
                </button>

                {onNavigate && (
                  <button
                    type="button"
                    className="dispatch-notif-text-btn"
                    onClick={() => {
                      onNavigate('Reassignment');
                      setIsOpen(false);
                    }}
                    style={{ fontWeight: 700 }}
                  >
                    Open Disruption Queue →
                  </button>
                )}
              </div>
            </div>
          )}
        </div>

        {/* User Profile */}
        <div className="dispatch-user-profile" title="Admin profile menu">
          <div className="dispatch-user-avatar">
            <span>A</span>
          </div>
          <span className="dispatch-user-name">{userName}</span>
          <ChevronDownIcon size={14} />
        </div>
      </div>
    </header>
  );
};
