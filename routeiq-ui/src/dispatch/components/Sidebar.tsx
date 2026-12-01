import React from 'react';
import {
  LogoIcon,
  DashboardGridIcon,
  BoxParcelIcon,
  DriverUsersIcon,
  ReassignmentSyncIcon,
  AnalyticsChartIcon,
  SettingsGearIcon,
  LogoutDoorIcon,
  ChevronRightIcon,
} from './Icons';

interface SidebarProps {
  activeNav?: string;
  onNavClick?: (nav: string) => void;
}

export const Sidebar: React.FC<SidebarProps> = ({ activeNav = 'Dashboard', onNavClick }) => {
  const navItems = [
    { label: 'Dashboard', icon: <DashboardGridIcon size={18} />, hasChevron: false },
    { label: 'Parcel Management', icon: <BoxParcelIcon size={18} />, hasChevron: true },
    { label: 'Driver Management', icon: <DriverUsersIcon size={18} />, hasChevron: true },
    { label: 'User Management', icon: <DriverUsersIcon size={18} />, hasChevron: false },
    { label: 'Reassignment', icon: <ReassignmentSyncIcon size={18} />, hasChevron: false },
    { label: 'Analytics', icon: <AnalyticsChartIcon size={18} />, hasChevron: false },
    { label: 'Settings', icon: <SettingsGearIcon size={18} />, hasChevron: false },
  ];

  return (
    <aside className="dispatch-sidebar">
      <div>
        <div className="dispatch-sidebar-logo">
          <LogoIcon size={30} />
          <span className="dispatch-sidebar-brand">RouteIQ</span>
        </div>

        <nav className="dispatch-sidebar-nav">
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
                {item.hasChevron && (
                  <span className="dispatch-nav-chevron">
                    <ChevronRightIcon size={14} />
                  </span>
                )}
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
            <span>Logout</span>
          </div>
        </button>
      </div>
    </aside>
  );
};
