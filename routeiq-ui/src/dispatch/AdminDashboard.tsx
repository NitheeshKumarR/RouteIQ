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
import { ChevronUpIcon, ChevronDownIcon } from './components/Icons';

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
  const [showStudio, setShowStudio] = useState<boolean>(true);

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
          systemStatus={dashboardData?.systemStatus || 'Online'}
          unreadCount={dashboardData?.unreadNotificationsCount || 2}
          userName="Admin"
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

              {/* Dispatch & Route Optimization Console */}
              <div>
                <div style={{ display: 'flex', justifyContent: 'flex-end', marginBottom: 6 }}>
                  <button
                    type="button"
                    onClick={() => setShowStudio(!showStudio)}
                    style={{
                      display: 'inline-flex',
                      alignItems: 'center',
                      gap: 4,
                      fontSize: 12,
                      fontWeight: 600,
                      color: '#2F65F6',
                      background: 'none',
                      border: 'none',
                      cursor: 'pointer',
                    }}
                  >
                    {showStudio ? (
                      <>
                        <ChevronUpIcon size={14} /> Collapse Optimization Console
                      </>
                    ) : (
                      <>
                        <ChevronDownIcon size={14} /> Expand Dispatch Optimization Console
                      </>
                    )}
                  </button>
                </div>

                {showStudio && (
                  <DispatchStudio
                    clusters={clusters}
                    assignments={assignments}
                    routes={routes}
                    onRouteOptimized={handleRouteOptimized}
                    onRefresh={loadData}
                    isBackendLive={isBackendLive}
                  />
                )}
              </div>
            </>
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
              <h3 style={{ fontSize: '1.2rem', fontWeight: 700, color: '#0F172A', marginBottom: 8 }}>
                Session Logged Out
              </h3>
              <p style={{ color: '#64748B', fontSize: '0.88rem', marginBottom: 20 }}>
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
