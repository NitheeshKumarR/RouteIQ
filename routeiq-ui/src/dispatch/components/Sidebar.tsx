import React from 'react';
import {
  DashboardGridIcon,
  BoxParcelIcon,
  DriverUsersIcon,
  ReassignmentSyncIcon,
  AnalyticsChartIcon,
  SettingsGearIcon,
  LogoutDoorIcon,
  ZapIcon,
} from './Icons';

interface SidebarProps {
  activeNav?: string;
  onNavClick?: (nav: string) => void;
}

export const Sidebar: React.FC<SidebarProps> = ({ activeNav = 'Dashboard', onNavClick }) => {
  const navItems = [
    { label: 'Dashboard', icon: <DashboardGridIcon size={18} /> },
    { label: 'Dispatch Console', icon: <ZapIcon size={18} /> },
    { label: 'Parcel Management', icon: <BoxParcelIcon size={18} /> },
    { label: 'Driver Management', icon: <DriverUsersIcon size={18} /> },
    { label: 'User Management', icon: <DriverUsersIcon size={18} /> },
    { label: 'Reassignment', icon: <ReassignmentSyncIcon size={18} /> },
    { label: 'Analytics', icon: <AnalyticsChartIcon size={18} /> },
    { label: 'Settings', icon: <SettingsGearIcon size={18} /> },
  ];

  return (
    <aside className="dispatch-sidebar">
      <div>
        <div className="dispatch-sidebar-logo">
          <span className="brand-mark brand-mark-small">R</span>
          <span className="brand-wordmark">Route<span>IQ</span></span>
        </div>

        <nav className="dispatch-sidebar-nav" aria-label="Admin navigation">
          {navItems.map((item) => {
            const isActive = activeNav === item.label;
            return (
              <button
                key={item.label}
                type="button"
                className={`dispatch-nav-item ${isActive ? 'active' : ''}`}
                onClick={() => onNavClick && onNavClick(item.label)}
              >
                <div className="dispatch-nav-item-content">
                  {item.icon}
                  <span>{item.label}</span>
                </div>
              </button>
            );
          })}
        </nav>
      </div>

      <div className="dispatch-sidebar-footer">
        <button
          type="button"
          className="dispatch-nav-item"
          onClick={() => onNavClick && onNavClick('Logout')}
        >
          <div className="dispatch-nav-item-content">
            <LogoutDoorIcon size={18} />
            <span>Sign out</span>
          </div>
        </button>
      </div>
    </aside>
  );
};
