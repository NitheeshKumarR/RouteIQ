import React, { useEffect, useState } from 'react';
import './dispatch.css';
import { Sidebar } from './components/Sidebar';
import { TopHeader } from './components/TopHeader';
import { MetricCards } from './components/MetricCards';
import { OperationsMap } from './components/OperationsMap';
import { RecentAlerts } from './components/RecentAlerts';
import { RecentActivity } from './components/RecentActivity';
import { DeliveryAnalytics } from './components/DeliveryAnalytics';
import { DispatchStudio } from './components/DispatchStudio';
import { ReassignmentView } from './components/ReassignmentView';
import { SettingsView } from './components/SettingsView';
import { ParcelManagementView } from './components/ParcelManagementView';
import { DriverManagementView } from './components/DriverManagementView';
import { AnalyticsView } from './components/AnalyticsView';
import { UserManagementPage } from '../pages/admin/UserManagementPage';

import type {
  DashboardSummary,
  Cluster,
  Assignment,
  Route,
  RouteOptimizationResult,
} from './types/dispatch.types';
import {
  fetchDashboardSummary,
  fetchClusters,
  fetchAssignments,
  fetchRoutes,
} from './services/dispatchApi';

interface AdminDashboardProps {
  onLogout?: () => void;
}

export const AdminDashboard: React.FC<AdminDashboardProps> = ({ onLogout }) => {
  const [activeNav, setActiveNav] = useState<string>('Dashboard');
  const [dashboardData, setDashboardData] = useState<DashboardSummary | null>(null);
  const [clusters, setClusters] = useState<Cluster[]>([]);
  const [assignments, setAssignments] = useState<Assignment[]>([]);
  const [routes, setRoutes] = useState<Route[]>([]);
  const [isBackendLive, setIsBackendLive] = useState<boolean>(false);
  const [loading, setLoading] = useState<boolean>(true);
  const [selectedRegion, setSelectedRegion] = useState<string>('All Regions');

  // Load all module data from Spring Boot endpoints
  const loadData = async () => {
    setLoading(true);
    try {
      const [dashRes, clustersRes, assignmentsRes, routesRes] = await Promise.all([
        fetchDashboardSummary(),
        fetchClusters(),
        fetchAssignments(),
        fetchRoutes(),
      ]);

      setDashboardData(dashRes.data);
      setClusters(clustersRes.data);
      setAssignments(assignmentsRes.data);
      setRoutes(routesRes.data);
      setIsBackendLive(dashRes.isLive || clustersRes.isLive || assignmentsRes.isLive || routesRes.isLive);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
    // Auto-poll backend every 10 seconds to detect when Spring Boot starts up
    const interval = setInterval(() => {
      fetchDashboardSummary().then((res) => {
        if (res.isLive) {
          setIsBackendLive(true);
          setDashboardData(res.data);
        }
      });
    }, 10000);
    return () => clearInterval(interval);
  }, []);

  const handleRouteOptimized = (optResult: RouteOptimizationResult) => {
    // Update local routes state to reflect new stop sequence and distance
    setRoutes((prevRoutes) =>
      prevRoutes.map((r) => {
        if (r.id === optResult.routeId) {
          return {
            ...r,
            totalDistanceKm: optResult.optimizedDistanceKm,
            estimatedDurationMinutes: optResult.optimizedDurationMinutes,
            optimized: true,
            stops: optResult.orderedStops,
          };
        }
        return r;
      })
    );

    // Also update dashboard recent activity
    if (dashboardData) {
      const newActivity = [
        {
          time: 'Just now',
          event: `${optResult.routeCode} Optimized`,
          details: `Saved ${optResult.distanceSavedKm} km (${optResult.optimizationPercentage}%) via 2-opt`,
        },
        ...dashboardData.recentActivity,
      ];
      setDashboardData({
        ...dashboardData,
        recentActivity: newActivity,
      });
    }
  };

  const headerMeta: Record<string, { eyebrow: string; title: string; subtitle: string }> = {
    Dashboard: {
      eyebrow: 'Admin Portal',
      title: 'Admin Dashboard',
      subtitle: 'Monitor operations, live routes, and manage disruptions.',
    },
    'Dispatch Console': {
      eyebrow: 'Dispatch',
      title: 'Dispatch Console',
      subtitle: 'Generate DBSCAN clusters, assign drivers & vehicles, optimize 2-opt routes, and validate capacity.',
    },
    'Parcel Management': {
      eyebrow: 'Shipments',
      title: 'Parcel Management',
      subtitle: 'Manage all shipments, verify geocoding coordinates, and inspect timelines.',
    },
    'Driver Management': {
      eyebrow: 'Fleet',
      title: 'Driver & Fleet Management',
      subtitle: 'Verify driver licences, manage vehicles, and monitor dispatch capacity.',
    },
    'User Management': {
      eyebrow: 'Accounts',
      title: 'User Management',
      subtitle: 'Manage customers, drivers, approvals, and account status.',
    },
    Reassignment: {
      eyebrow: 'Disruptions',
      title: 'Incidents & Recovery',
      subtitle: 'Review driver incident reports, evaluate candidates, and approve reassignments.',
    },
    Analytics: {
      eyebrow: 'Insights',
      title: 'Operations Analytics',
      subtitle: 'Live metrics computed from parcel, dispatch, route, and incident records.',
    },
    Settings: {
      eyebrow: 'Security',
      title: 'Settings & Audit Trail',
      subtitle: 'Audit log of account approvals, rejections, suspensions, and updates.',
    },
  };
  const currentHeader = headerMeta[activeNav] || headerMeta.Dashboard;

  return (
    <div className="dispatch-root">
      {/* 1. Left Sidebar Navigation */}
      <Sidebar
        activeNav={activeNav}
        onNavClick={(nav) => {
          if (nav === 'Logout') {
            if (onLogout) {
              onLogout();
              return;
            }
            setActiveNav(nav);
            return;
          }
          setActiveNav(nav);
        }}
      />

      {/* 2. Main Content Area */}
      <div className="dispatch-main">
        {/* Top Header */}
        <TopHeader
          eyebrow={currentHeader.eyebrow}
          title={currentHeader.title}
          subtitle={currentHeader.subtitle}
          systemStatus={dashboardData?.systemStatus || 'Online'}
          unreadCount={dashboardData?.unreadNotificationsCount || 2}
          onNavigate={(nav) => setActiveNav(nav)}
          alerts={dashboardData?.recentAlerts}
        />

        {/* Dynamic View Container based on selected Sidebar item */}
        <div className="dispatch-content">
          {activeNav === 'Dashboard' && (
            <>
              {/* Top 4 KPI Metrics */}
              <MetricCards
                totalParcels={dashboardData?.totalParcels}
                activeDrivers={dashboardData?.activeDrivers}
                availableVehicles={dashboardData?.availableVehicles}
                completedDeliveries={dashboardData?.completedDeliveries}
                loading={loading}
              />

              {/* Middle Row: Real OpenStreetMap & Recent Alerts */}
              <div className="dispatch-row dispatch-row-map">
                <OperationsMap
                  clusters={clusters}
                  routes={routes}
                  selectedRegion={selectedRegion}
                  onRegionChange={(reg) => setSelectedRegion(reg)}
                />

                <RecentAlerts
                  alerts={dashboardData?.recentAlerts}
                  onViewAll={() => setActiveNav('Reassignment')}
                />
              </div>

              {/* Bottom Row: Recent Activity & Delivery Analytics */}
              <div className="dispatch-row dispatch-row-bottom">
                <RecentActivity
                  activity={dashboardData?.recentActivity}
                  onViewAll={() => setActiveNav('Analytics')}
                />

                <DeliveryAnalytics analytics={dashboardData?.deliveryAnalytics} />
              </div>
            </>
          )}

          {/* Dedicated Dispatch Console Page */}
          {activeNav === 'Dispatch Console' && (
            <DispatchStudio
              clusters={clusters}
              assignments={assignments}
              routes={routes}
              onRouteOptimized={handleRouteOptimized}
              onRefresh={loadData}
              onNavigate={(nav) => setActiveNav(nav)}
              isBackendLive={isBackendLive}
            />
          )}

          {/* Reassignment View */}
          {activeNav === 'Reassignment' && (
            <ReassignmentView assignments={assignments} routes={routes} onRefresh={loadData} />
          )}

          {/* Settings View */}
          {activeNav === 'Settings' && <SettingsView />}

          {/* Parcel Management View */}
          {activeNav === 'Parcel Management' && (
            <ParcelManagementView clusters={clusters} routes={routes} onRefresh={loadData} />
          )}

          {/* Driver Management View */}
          {activeNav === 'Driver Management' && (
            <DriverManagementView assignments={assignments} onRefresh={loadData} />
          )}

          {/* User Management View */}
          {activeNav === 'User Management' && <UserManagementPage />}

          {/* Analytics View */}
          {activeNav === 'Analytics' && (
            <AnalyticsView analytics={dashboardData?.deliveryAnalytics} />
          )}

          {/* Logout state feedback */}
          {activeNav === 'Logout' && (
            <div
              className="dispatch-card"
              style={{
                padding: '40px',
                textAlign: 'center',
                maxWidth: '460px',
                margin: '60px auto',
              }}
            >
              <h3 style={{ fontSize: '1.2rem', fontWeight: 700, color: 'var(--color-text-primary)', marginBottom: 8 }}>
                Session Logged Out
              </h3>
              <p style={{ color: 'var(--color-text-muted)', fontSize: '0.88rem', marginBottom: 20 }}>
                You have logged out of the RouteIQ Dispatch Admin panel.
              </p>
              <button
                type="button"
                className="dispatch-btn dispatch-btn-primary"
                onClick={() => setActiveNav('Dashboard')}
              >
                Return to Admin Dashboard
              </button>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

export default AdminDashboard;
