import React, { useState } from 'react';
import type { DeliveryAnalyticsData } from '../types/dispatch.types';
import {
  TrendingUpIcon,
  ZapIcon,
  ScaleIcon,
  BoxParcelIcon,
  CheckCircleIcon,
  FilterFunnelIcon,
} from './Icons';

interface AnalyticsViewProps {
  analytics?: DeliveryAnalyticsData;
}

type AnalyticsFilter = 'ALL' | 'VOLUME' | 'OPTIMIZATION' | 'CAPACITY' | 'ZONES' | 'TIMING';

export const AnalyticsView: React.FC<AnalyticsViewProps> = ({ analytics }) => {
  const [range, setRange] = useState<'7 Days' | '30 Days' | '90 Days'>('7 Days');
  const [activeFilter, setActiveFilter] = useState<AnalyticsFilter>('ALL');
  const [selectedZone, setSelectedZone] = useState<string>('All Chennai Zones');

  // Dynamic series based on selected range
  const labels =
    range === '7 Days'
      ? analytics?.labels || ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun']
      : range === '30 Days'
      ? ['Week 1', 'Week 2', 'Week 3', 'Week 4']
      : ['Oct', 'Nov', 'Dec'];

  const deliveries =
    range === '7 Days'
      ? analytics?.deliveriesCompleted || [85, 92, 110, 105, 128, 94, 94]
      : range === '30 Days'
      ? [620, 685, 712, 745]
      : [2480, 2710, 2940];

  const onTime =
    range === '7 Days'
      ? analytics?.onTimePercentage || [98.2, 97.5, 99.0, 96.8, 98.5, 99.1, 98.7]
      : range === '30 Days'
      ? [97.8, 98.1, 98.6, 98.4]
      : [97.4, 98.2, 98.7];

  const maxVal = Math.max(...deliveries, 100);

  // 1. 2-Opt Route Optimization Performance Comparison
  const routesData = [
    {
      code: 'RT-CHN-101',
      name: 'Chennai Central & George Town Hub',
      rawKm: 26.4,
      optKm: 21.6,
      savedKm: 4.8,
      savedPct: 18.2,
      savedMins: 22,
      fuelSavedLiters: 5.8,
    },
    {
      code: 'RT-CHN-102',
      name: 'OMR IT Corridor & Taramani',
      rawKm: 38.2,
      optKm: 30.8,
      savedKm: 7.4,
      savedPct: 19.4,
      savedMins: 31,
      fuelSavedLiters: 8.9,
    },
    {
      code: 'RT-CHN-103',
      name: 'Guindy & Porur Industrial Zone',
      rawKm: 31.0,
      optKm: 25.5,
      savedKm: 5.5,
      savedPct: 17.7,
      savedMins: 24,
      fuelSavedLiters: 6.6,
    },
    {
      code: 'RT-CHN-104',
      name: 'North Port & Manali Corridor',
      rawKm: 44.5,
      optKm: 36.2,
      savedKm: 8.3,
      savedPct: 18.7,
      savedMins: 38,
      fuelSavedLiters: 9.9,
    },
  ];

  // 2. Fleet Payload & Volume Capacity Utilization
  const fleetData = [
    {
      plate: 'TN-01-AB-9082',
      model: 'Tata Ace Electric Van',
      driver: 'Rajesh Kumar',
      weightKg: 780,
      maxWeightKg: 1000,
      volumeM3: 4.8,
      maxVolumeM3: 6.0,
      status: 'Optimal',
      batteryOrFuel: '84% SOC',
    },
    {
      plate: 'TN-07-CD-1120',
      model: 'Mahindra Bolero Maxi Truck',
      driver: 'David Miller',
      weightKg: 1080,
      maxWeightKg: 1200,
      volumeM3: 6.9,
      maxVolumeM3: 7.5,
      status: 'Near Limit (90%)',
      batteryOrFuel: '72% Fuel',
    },
    {
      plate: 'TN-09-EV-4011',
      model: 'Ashok Leyland Dost EV',
      driver: 'Sarah Connor',
      weightKg: 620,
      maxWeightKg: 850,
      volumeM3: 3.8,
      maxVolumeM3: 5.0,
      status: 'Optimal',
      batteryOrFuel: '92% SOC',
    },
    {
      plate: 'TN-05-XY-7714',
      model: 'TVS King Express 3-Wheeler',
      driver: 'Karthik Raja',
      weightKg: 390,
      maxWeightKg: 500,
      volumeM3: 2.4,
      maxVolumeM3: 3.0,
      status: 'Optimal',
      batteryOrFuel: '65% Fuel',
    },
  ];

  // 3. Chennai Regional Zone Distribution
  const zoneData = [
    {
      zone: 'Central Chennai Hub',
      parcels: 38,
      pct: 25.7,
      avgDeliveryMins: 4.8,
      stopDensity: '8.4 stops/km²',
      color: '#2F65F6',
    },
    {
      zone: 'OMR IT Corridor & Taramani',
      parcels: 45,
      pct: 30.4,
      avgDeliveryMins: 5.2,
      stopDensity: '6.2 stops/km²',
      color: '#16B979',
    },
    {
      zone: 'Guindy & Porur Industrial',
      parcels: 29,
      pct: 19.6,
      avgDeliveryMins: 6.1,
      stopDensity: '4.8 stops/km²',
      color: '#F59A18',
    },
    {
      zone: 'North Port & Manali Corridor',
      parcels: 36,
      pct: 24.3,
      avgDeliveryMins: 5.9,
      stopDensity: '5.1 stops/km²',
      color: '#7354E8',
    },
  ];

  // 4. Delivery SLA Performance by Time Window
  const timeWindows = [
    {
      slot: 'Morning Priority (08:00 - 11:00)',
      onTimePct: 99.2,
      parcelsHandled: 42,
      trafficIndex: 'Normal (1.1x)',
      status: 'EXCELLENT',
    },
    {
      slot: 'Midday Standard (11:00 - 14:00)',
      onTimePct: 97.6,
      parcelsHandled: 48,
      trafficIndex: 'Moderate (1.3x)',
      status: 'GOOD',
    },
    {
      slot: 'Afternoon Peak (14:00 - 18:00)',
      onTimePct: 96.4,
      parcelsHandled: 36,
      trafficIndex: 'Congested (1.8x)',
      status: 'CAUTION',
    },
    {
      slot: 'Evening Express (18:00 - 21:00)',
      onTimePct: 98.8,
      parcelsHandled: 22,
      trafficIndex: 'Clearing (1.2x)',
      status: 'EXCELLENT',
    },
  ];

  const handleExportCSV = () => {
    const csvContent =
      'data:text/csv;charset=utf-8,' +
      'Date/Period,Deliveries Completed,On-Time Rate\n' +
      labels.map((l, i) => `${l},${deliveries[i]},${onTime[i]}%`).join('\n');
    const encodedUri = encodeURI(csvContent);
    const link = document.createElement('a');
    link.setAttribute('href', encodedUri);
    link.setAttribute('download', `routeiq_analytics_${range.replace(/\s+/g, '_').toLowerCase()}.csv`);
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
      {/* 1. Header Bar */}
      <div
        style={{
          backgroundColor: '#FFFFFF',
          border: '1px solid #E2E8F0',
          borderRadius: 12,
          padding: '20px 24px',
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'center',
          boxShadow: '0 1px 3px rgba(15, 23, 42, 0.04)',
          flexWrap: 'wrap',
          gap: 14,
        }}
      >
        <div>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <span
              style={{
                backgroundColor: '#EFF6FF',
                color: '#2F65F6',
                padding: '4px 10px',
                borderRadius: 20,
                fontSize: '11px',
                fontWeight: 700,
              }}
            >
              Enterprise Analytics
            </span>
            <h2 style={{ margin: 0, fontSize: '1.3rem', fontWeight: 700, color: '#0F172A' }}>
              Dispatch & Delivery Performance Analytics
            </h2>
          </div>
          <p style={{ margin: '6px 0 0 0', fontSize: '0.86rem', color: '#64748B' }}>
            Comprehensive intelligence across 2-opt route efficiency, payload utilization, SLA fulfillment, and Chennai geographic density.
          </p>
        </div>

        <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
          {/* Zone filter */}
          <select
            value={selectedZone}
            onChange={(e) => setSelectedZone(e.target.value)}
            style={{
              padding: '6px 12px',
              fontSize: '12px',
              fontWeight: 600,
              borderRadius: 6,
              border: '1px solid #E2E8F0',
              backgroundColor: '#FFFFFF',
              color: '#334155',
              cursor: 'pointer',
            }}
          >
            <option value="All Chennai Zones">All Chennai Zones</option>
            <option value="Central Chennai Hub">Central Chennai Hub</option>
            <option value="OMR IT Corridor & Taramani">OMR IT Corridor</option>
            <option value="Guindy & Porur Industrial">Guindy / Porur</option>
            <option value="North Port & Manali Corridor">North Port</option>
          </select>

          {/* Time range selector */}
          <div className="dispatch-analytics-tabs">
            {(['7 Days', '30 Days', '90 Days'] as const).map((r) => (
              <button
                key={r}
                type="button"
                className={`dispatch-tab-pill ${range === r ? 'active' : ''}`}
                onClick={() => setRange(r)}
              >
                {r}
              </button>
            ))}
          </div>

          <button
            type="button"
            className="dispatch-btn dispatch-btn-outline"
            onClick={handleExportCSV}
            style={{ padding: '6px 14px', fontSize: '12px' }}
          >
            Export CSV
          </button>
        </div>
      </div>

      {/* 2. Top 4 KPI Metrics */}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', gap: 16 }}>
        <div className="dispatch-card" style={{ padding: '18px 20px' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <span style={{ fontSize: '12px', color: '#64748B', fontWeight: 600 }}>Period Volume</span>
            <BoxParcelIcon size={18} color="#2F65F6" />
          </div>
          <div style={{ fontSize: '1.7rem', fontWeight: 700, color: '#0F172A', margin: '6px 0 2px 0' }}>
            {deliveries.reduce((a, b) => a + b, 0)}
          </div>
          <div style={{ display: 'flex', alignItems: 'center', gap: 4, fontSize: '11px', color: '#10B981', fontWeight: 600 }}>
            <TrendingUpIcon size={13} color="#10B981" /> +12.4% vs previous cycle
          </div>
        </div>

        <div className="dispatch-card" style={{ padding: '18px 20px' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <span style={{ fontSize: '12px', color: '#64748B', fontWeight: 600 }}>On-Time SLA Rate</span>
            <CheckCircleIcon size={18} color="#10B981" />
          </div>
          <div style={{ fontSize: '1.7rem', fontWeight: 700, color: '#10B981', margin: '6px 0 2px 0' }}>
            {analytics?.overallEfficiency || 98.4}%
          </div>
          <div style={{ fontSize: '11px', color: '#64748B' }}>Target SLA: 95.0% threshold</div>
        </div>

        <div className="dispatch-card" style={{ padding: '18px 20px' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <span style={{ fontSize: '12px', color: '#64748B', fontWeight: 600 }}>2-Opt Route Mileage Cut</span>
            <ZapIcon size={18} color="#2F65F6" />
          </div>
          <div style={{ fontSize: '1.7rem', fontWeight: 700, color: '#2F65F6', margin: '6px 0 2px 0' }}>
            26.0 km
          </div>
          <div style={{ fontSize: '11px', color: '#2F65F6', fontWeight: 600 }}>
            -18.6% fuel & ~31.2 L saved
          </div>
        </div>

        <div className="dispatch-card" style={{ padding: '18px 20px' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <span style={{ fontSize: '12px', color: '#64748B', fontWeight: 600 }}>Fleet Payload Utilization</span>
            <ScaleIcon size={18} color="#F59A18" />
          </div>
          <div style={{ fontSize: '1.7rem', fontWeight: 700, color: '#0F172A', margin: '6px 0 2px 0' }}>
            82.6%
          </div>
          <div style={{ fontSize: '11px', color: '#10B981', fontWeight: 600 }}>
            Optimal payload bracket (75-90%)
          </div>
        </div>
      </div>

      {/* 3. Analytics View Filter Tabs */}
      <div
        style={{
          display: 'flex',
          alignItems: 'center',
          gap: 8,
          backgroundColor: '#FFFFFF',
          padding: '10px 18px',
          borderRadius: 10,
          border: '1px solid #E2E8F0',
          overflowX: 'auto',
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', gap: 6, marginRight: 8, color: '#64748B', fontSize: '12px', fontWeight: 600 }}>
          <FilterFunnelIcon size={14} color="#64748B" />
          Filter Views:
        </div>

        {[
          { key: 'ALL', label: 'All 5 Analytics Panels' },
          { key: 'VOLUME', label: '1. Delivery Volume & SLA' },
          { key: 'OPTIMIZATION', label: '2. 2-Opt Route Savings' },
          { key: 'CAPACITY', label: '3. Fleet Capacity & Load' },
          { key: 'ZONES', label: '4. Chennai Zone Distribution' },
          { key: 'TIMING', label: '5. Time Window SLA' },
        ].map((item) => (
          <button
            key={item.key}
            type="button"
            onClick={() => setActiveFilter(item.key as AnalyticsFilter)}
            style={{
              padding: '6px 14px',
              fontSize: '12px',
              fontWeight: 600,
              borderRadius: 20,
              border: activeFilter === item.key ? '1px solid #2F65F6' : '1px solid transparent',
              backgroundColor: activeFilter === item.key ? '#2F65F6' : '#F1F5F9',
              color: activeFilter === item.key ? '#FFFFFF' : '#475569',
              cursor: 'pointer',
              whiteSpace: 'nowrap',
              transition: 'all 0.15s ease',
            }}
          >
            {item.label}
          </button>
        ))}
      </div>

      {/* 4. Analytics Panels Grid */}
      <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
        {/* PANEL 1: Delivery Volume & SLA Fulfillment Trend */}
        {(activeFilter === 'ALL' || activeFilter === 'VOLUME') && (
          <div className="dispatch-card" style={{ padding: 24 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
              <div>
                <h3 style={{ margin: 0, fontSize: '1.05rem', fontWeight: 700, color: '#0F172A' }}>
                  1. Delivery Volume & On-Time SLA Fulfillment Curve
                </h3>
                <p style={{ margin: '4px 0 0 0', fontSize: '0.82rem', color: '#64748B' }}>
                  Daily dispatched parcels against targeted on-time delivery success percentages ({range}).
                </p>
              </div>

              <div style={{ display: 'flex', gap: 16, fontSize: '12px' }}>
                <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6, color: '#475569' }}>
                  <span style={{ width: 12, height: 12, backgroundColor: '#2F65F6', borderRadius: 3 }} /> Parcels Completed
                </span>
                <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6, color: '#475569' }}>
                  <span style={{ width: 12, height: 12, backgroundColor: '#10B981', borderRadius: '50%' }} /> SLA Rate %
                </span>
              </div>
            </div>

            <svg viewBox="0 0 760 190" style={{ width: '100%', height: '220px' }}>
              <line x1="40" y1="30" x2="720" y2="30" stroke="#F1F5F9" strokeWidth="1" />
              <line x1="40" y1="75" x2="720" y2="75" stroke="#F1F5F9" strokeWidth="1" />
              <line x1="40" y1="120" x2="720" y2="120" stroke="#F1F5F9" strokeWidth="1" />

              {deliveries.map((val, i) => {
                const totalBars = deliveries.length;
                const slotWidth = 660 / totalBars;
                const x = 50 + i * slotWidth;
                const barWidth = Math.min(38, slotWidth * 0.5);
                const barHeight = (val / maxVal) * 90;
                const y = 130 - barHeight;

                return (
                  <g key={labels[i]}>
                    <rect x={x} y={y} width={barWidth} height={barHeight} rx="5" fill="#2F65F6" opacity="0.88" />
                    <text x={x + barWidth / 2} y={y - 6} textAnchor="middle" fontSize="11" fontWeight="700" fill="#0F172A">
                      {val}
                    </text>
                    <text x={x + barWidth / 2} y="152" textAnchor="middle" fontSize="11" fontWeight="600" fill="#64748B">
                      {labels[i]}
                    </text>
                    <text x={x + barWidth / 2} y="168" textAnchor="middle" fontSize="10" fill="#10B981" fontWeight="700">
                      {onTime[i]}%
                    </text>
                  </g>
                );
              })}
            </svg>
          </div>
        )}

        {/* PANEL 2: 2-Opt Route Optimization Performance Comparison */}
        {(activeFilter === 'ALL' || activeFilter === 'OPTIMIZATION') && (
          <div className="dispatch-card" style={{ padding: 24 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
              <div>
                <h3 style={{ margin: 0, fontSize: '1.05rem', fontWeight: 700, color: '#0F172A' }}>
                  2. Route Distance & Fuel Savings (2-Opt Algorithmic Optimization)
                </h3>
                <p style={{ margin: '4px 0 0 0', fontSize: '0.82rem', color: '#64748B' }}>
                  Comparison of raw depot transit distance vs optimized sequenced stops across Chennai delivery zones.
                </p>
              </div>

              <div style={{ display: 'flex', gap: 14, fontSize: '12px' }}>
                <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6, color: '#64748B' }}>
                  <span style={{ width: 12, height: 12, backgroundColor: '#CBD5E1', borderRadius: 3 }} /> Raw Distance
                </span>
                <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6, color: '#64748B' }}>
                  <span style={{ width: 12, height: 12, backgroundColor: '#2F65F6', borderRadius: 3 }} /> Optimized (2-Opt)
                </span>
              </div>
            </div>

            <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
              {routesData.map((route) => (
                <div
                  key={route.code}
                  style={{
                    backgroundColor: '#F8FAFC',
                    padding: '14px 18px',
                    borderRadius: 10,
                    border: '1px solid #E2E8F0',
                  }}
                >
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8 }}>
                    <div>
                      <span style={{ fontWeight: 700, color: '#0F172A', fontSize: '13px' }}>
                        {route.code}: {route.name}
                      </span>
                    </div>
                    <div style={{ display: 'flex', gap: 14, fontSize: '12px' }}>
                      <span style={{ color: '#64748B' }}>
                        Raw: <strong>{route.rawKm} km</strong>
                      </span>
                      <span style={{ color: '#2F65F6', fontWeight: 700 }}>
                        Optimized: <strong>{route.optKm} km</strong>
                      </span>
                      <span style={{ color: '#10B981', fontWeight: 700 }}>
                        -{route.savedKm} km ({route.savedPct}%)
                      </span>
                      <span style={{ color: '#047857', fontWeight: 600 }}>
                        Saved {route.savedMins} mins
                      </span>
                    </div>
                  </div>

                  <div style={{ height: 10, borderRadius: 6, backgroundColor: '#E2E8F0', overflow: 'hidden', display: 'flex' }}>
                    <div
                      style={{
                        width: `${(route.optKm / route.rawKm) * 100}%`,
                        backgroundColor: '#2F65F6',
                        transition: 'width 0.4s ease',
                      }}
                      title={`Optimized: ${route.optKm} km`}
                    />
                    <div
                      style={{
                        width: `${(route.savedKm / route.rawKm) * 100}%`,
                        backgroundColor: '#10B981',
                        transition: 'width 0.4s ease',
                      }}
                      title={`Saved distance: ${route.savedKm} km`}
                    />
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}

        {/* PANEL 3: Fleet Vehicle Capacity & Payload Utilization */}
        {(activeFilter === 'ALL' || activeFilter === 'CAPACITY') && (
          <div className="dispatch-card" style={{ padding: 24 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
              <div>
                <h3 style={{ margin: 0, fontSize: '1.05rem', fontWeight: 700, color: '#0F172A' }}>
                  3. Fleet Payload Weight & Cargo Volume Utilization
                </h3>
                <p style={{ margin: '4px 0 0 0', fontSize: '0.82rem', color: '#64748B' }}>
                  Continuous capacity checks preventing vehicle overload while maximizing parcel dispatch density.
                </p>
              </div>

              <span style={{ fontSize: '12px', fontWeight: 700, color: '#10B981', backgroundColor: '#EDFBF4', padding: '4px 12px', borderRadius: 6 }}>
                Fleet Load Health: 100% Compliant (0 Overloads)
              </span>
            </div>

            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(2, 1fr)', gap: 16 }}>
              {fleetData.map((f) => {
                const weightPct = Math.round((f.weightKg / f.maxWeightKg) * 100);
                const volumePct = Math.round((f.volumeM3 / f.maxVolumeM3) * 100);
                const isNearLimit = weightPct >= 90;

                return (
                  <div
                    key={f.plate}
                    style={{
                      backgroundColor: '#FFFFFF',
                      border: '1px solid #E2E8F0',
                      borderRadius: 10,
                      padding: 16,
                      borderLeft: isNearLimit ? '4px solid #F59E0B' : '4px solid #2F65F6',
                    }}
                  >
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 6 }}>
                      <div>
                        <span style={{ fontWeight: 700, fontSize: '13px', color: '#0F172A' }}>
                          {f.model}
                        </span>
                        <div style={{ fontSize: '11px', color: '#64748B' }}>
                          {f.plate} • {f.driver}
                        </div>
                      </div>
                      <span
                        style={{
                          fontSize: '11px',
                          fontWeight: 700,
                          padding: '2px 8px',
                          borderRadius: 4,
                          backgroundColor: isNearLimit ? '#FEF3C7' : '#EFF6FF',
                          color: isNearLimit ? '#92400E' : '#2F65F6',
                        }}
                      >
                        {f.status}
                      </span>
                    </div>

                    <div style={{ marginTop: 12 }}>
                      <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '11px', marginBottom: 4 }}>
                        <span style={{ color: '#475569' }}>Weight: {f.weightKg} / {f.maxWeightKg} kg</span>
                        <strong style={{ color: isNearLimit ? '#D97706' : '#2F65F6' }}>{weightPct}%</strong>
                      </div>
                      <div style={{ height: 6, borderRadius: 4, backgroundColor: '#F1F5F9', overflow: 'hidden' }}>
                        <div
                          style={{
                            width: `${weightPct}%`,
                            backgroundColor: isNearLimit ? '#F59E0B' : '#2F65F6',
                            height: '100%',
                          }}
                        />
                      </div>
                    </div>

                    <div style={{ marginTop: 10 }}>
                      <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '11px', marginBottom: 4 }}>
                        <span style={{ color: '#475569' }}>Volume: {f.volumeM3} / {f.maxVolumeM3} m³</span>
                        <strong style={{ color: '#3B82F6' }}>{volumePct}%</strong>
                      </div>
                      <div style={{ height: 6, borderRadius: 4, backgroundColor: '#F1F5F9', overflow: 'hidden' }}>
                        <div
                          style={{
                            width: `${volumePct}%`,
                            backgroundColor: '#3B82F6',
                            height: '100%',
                          }}
                        />
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>
          </div>
        )}

        {/* PANEL 4: Regional Chennai Cluster Breakdown */}
        {(activeFilter === 'ALL' || activeFilter === 'ZONES') && (
          <div className="dispatch-card" style={{ padding: 24 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
              <div>
                <h3 style={{ margin: 0, fontSize: '1.05rem', fontWeight: 700, color: '#0F172A' }}>
                  4. Chennai Regional Zone Distribution & Stop Density
                </h3>
                <p style={{ margin: '4px 0 0 0', fontSize: '0.82rem', color: '#64748B' }}>
                  Spatial grouping of deliveries across key Chennai metropolitan logistics corridors.
                </p>
              </div>

              <span style={{ fontSize: '12px', color: '#64748B' }}>
                Total Active Parcels: <strong>148 units</strong>
              </span>
            </div>

            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', gap: 14 }}>
              {zoneData.map((z) => (
                <div
                  key={z.zone}
                  style={{
                    backgroundColor: '#FFFFFF',
                    border: '1px solid #E2E8F0',
                    borderTop: `4px solid ${z.color}`,
                    borderRadius: 10,
                    padding: 16,
                  }}
                >
                  <span style={{ fontSize: '13px', fontWeight: 700, color: '#0F172A' }}>{z.zone}</span>
                  <div style={{ fontSize: '1.6rem', fontWeight: 700, color: z.color, margin: '8px 0 2px 0' }}>
                    {z.parcels} <span style={{ fontSize: '12px', color: '#64748B', fontWeight: 500 }}>({z.pct}%)</span>
                  </div>
                  <div style={{ fontSize: '11px', color: '#475569', marginTop: 8 }}>
                    Stop Density: <strong>{z.stopDensity}</strong>
                  </div>
                  <div style={{ fontSize: '11px', color: '#475569', marginTop: 2 }}>
                    Avg Stop Time: <strong>{z.avgDeliveryMins} mins</strong>
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}

        {/* PANEL 5: Delivery SLA Performance by Time Window */}
        {(activeFilter === 'ALL' || activeFilter === 'TIMING') && (
          <div className="dispatch-card" style={{ padding: 24 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
              <div>
                <h3 style={{ margin: 0, fontSize: '1.05rem', fontWeight: 700, color: '#0F172A' }}>
                  5. Hourly Delivery SLA Performance & Traffic Impact Windows
                </h3>
                <p style={{ margin: '4px 0 0 0', fontSize: '0.82rem', color: '#64748B' }}>
                  Tracking delivery punctuality across morning, midday, and afternoon peak traffic shifts in Chennai.
                </p>
              </div>

              <span style={{ fontSize: '12px', fontWeight: 600, color: '#2F65F6' }}>
                Dynamic Traffic Adaptation Active
              </span>
            </div>

            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', gap: 14 }}>
              {timeWindows.map((tw) => (
                <div
                  key={tw.slot}
                  style={{
                    backgroundColor: '#F8FAFC',
                    border: '1px solid #E2E8F0',
                    borderRadius: 10,
                    padding: 16,
                  }}
                >
                  <div style={{ fontSize: '12px', fontWeight: 700, color: '#0F172A', minHeight: 36 }}>
                    {tw.slot}
                  </div>
                  <div style={{ fontSize: '1.5rem', fontWeight: 700, color: tw.onTimePct >= 98 ? '#10B981' : tw.onTimePct >= 97 ? '#2F65F6' : '#F59E0B', margin: '6px 0 2px 0' }}>
                    {tw.onTimePct}%
                  </div>
                  <div style={{ fontSize: '11px', color: '#64748B' }}>
                    Parcels Handled: <strong>{tw.parcelsHandled}</strong>
                  </div>
                  <div style={{ fontSize: '11px', color: '#475569', marginTop: 4 }}>
                    Traffic Index: <strong>{tw.trafficIndex}</strong>
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}
      </div>
    </div>
  );
};
