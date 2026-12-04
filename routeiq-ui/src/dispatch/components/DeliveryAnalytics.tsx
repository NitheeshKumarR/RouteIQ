import React, { useState } from 'react';
import {
  AnalyticsChartIcon,
  EmptyBarChartIllustration,
  ZapIcon,
  ScaleIcon,
  MapPinIcon,
  TrendingUpIcon,
} from './Icons';
import type { DeliveryAnalyticsData } from '../types/dispatch.types';

interface DeliveryAnalyticsProps {
  analytics?: DeliveryAnalyticsData;
}

type AnalyticsCategory = 'volume' | 'optimization' | 'capacity' | 'zones';

export const DeliveryAnalytics: React.FC<DeliveryAnalyticsProps> = ({ analytics }) => {
  const [selectedRange, setSelectedRange] = useState<'7 Days' | '30 Days' | '90 Days'>('7 Days');
  const [category, setCategory] = useState<AnalyticsCategory>('volume');
  const [showChart, setShowChart] = useState<boolean>(true);

  const ranges: ('7 Days' | '30 Days' | '90 Days')[] = ['7 Days', '30 Days', '90 Days'];

  const labels = analytics?.labels || ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];
  const deliveries = analytics?.deliveriesCompleted || [85, 92, 110, 105, 128, 94, 94];
  const onTime = analytics?.onTimePercentage || [98.2, 97.5, 99.0, 96.8, 98.5, 99.1, 98.7];
  const maxDelivery = Math.max(...deliveries, 140);

  // 2-Opt Route Optimization data across Chennai routes
  const routeSavings = [
    { route: 'RT-101 Central', originalKm: 26.4, optimizedKm: 21.6, savedKm: 4.8, pct: 18.2 },
    { route: 'RT-102 OMR', originalKm: 38.2, optimizedKm: 30.8, savedKm: 7.4, pct: 19.4 },
    { route: 'RT-103 Guindy', originalKm: 31.0, optimizedKm: 25.5, savedKm: 5.5, pct: 17.7 },
    { route: 'RT-104 North Port', originalKm: 44.5, optimizedKm: 36.2, savedKm: 8.3, pct: 18.7 },
  ];

  // Fleet Capacity utilization
  const fleetCapacity = [
    { vehicle: 'TN-01-AB-9082 (Tata Ace)', weightPct: 78, volumePct: 80, status: 'OPTIMAL' },
    { vehicle: 'TN-07-CD-1120 (Bolero)', weightPct: 90, volumePct: 92, status: 'NEAR_LIMIT' },
    { vehicle: 'TN-09-EV-4011 (Dost)', weightPct: 73, volumePct: 76, status: 'OPTIMAL' },
    { vehicle: 'TN-05-XY-7714 (TVS King)', weightPct: 78, volumePct: 80, status: 'OPTIMAL' },
  ];

  // Chennai Zones distribution
  const zoneDistribution = [
    { zone: 'Central Chennai & George Town', count: 38, pct: 25.7, color: '#1769E8' },
    { zone: 'OMR IT Corridor & Taramani', count: 45, pct: 30.4, color: '#16B979' },
    { zone: 'Guindy & Porur Industrial', count: 29, pct: 19.6, color: '#F59A18' },
    { zone: 'North Port & Manali Corridor', count: 36, pct: 24.3, color: '#7354E8' },
  ];

  return (
    <div className="dispatch-card">
      {/* Top Header */}
      <div className="dispatch-card-header">
        <div className="dispatch-card-header-left">
          <AnalyticsChartIcon size={18} color="#1769E8" />
          <span className="dispatch-card-title">Delivery Analytics</span>
        </div>

        <div className="dispatch-analytics-tabs">
          {ranges.map((range) => (
            <button
              key={range}
              type="button"
              className={`dispatch-tab-pill ${selectedRange === range ? 'active' : ''}`}
              onClick={() => setSelectedRange(range)}
            >
              {range}
            </button>
          ))}
        </div>
      </div>

      {/* Analytics Dimension Selector (Different Analytics) */}
      <div
        style={{
          display: 'flex',
          gap: 6,
          padding: '8px 20px',
          borderBottom: '1px solid var(--color-border)',
          backgroundColor: 'var(--color-surface-subtle)',
          overflowX: 'auto',
        }}
      >
        <button
          type="button"
          onClick={() => {
            setCategory('volume');
            setShowChart(true);
          }}
          style={{
            display: 'inline-flex',
            alignItems: 'center',
            gap: 4,
            padding: '4px 10px',
            fontSize: '11px',
            fontWeight: 600,
            borderRadius: 8,
            border: category === 'volume' ? '1px solid var(--color-brand-400)' : '1px solid var(--color-border)',
            backgroundColor: category === 'volume' ? 'var(--color-brand-50)' : 'var(--color-surface-card)',
            color: category === 'volume' ? 'var(--color-brand-600)' : 'var(--color-text-muted)',
            cursor: 'pointer',
            whiteSpace: 'nowrap',
          }}
        >
          <TrendingUpIcon size={12} color={category === 'volume' ? '#1769E8' : '#68789D'} />
          Volume & SLA
        </button>

        <button
          type="button"
          onClick={() => {
            setCategory('optimization');
            setShowChart(true);
          }}
          style={{
            display: 'inline-flex',
            alignItems: 'center',
            gap: 4,
            padding: '4px 10px',
            fontSize: '11px',
            fontWeight: 600,
            borderRadius: 8,
            border: category === 'optimization' ? '1px solid var(--color-brand-400)' : '1px solid var(--color-border)',
            backgroundColor: category === 'optimization' ? 'var(--color-brand-50)' : 'var(--color-surface-card)',
            color: category === 'optimization' ? 'var(--color-brand-600)' : 'var(--color-text-muted)',
            cursor: 'pointer',
            whiteSpace: 'nowrap',
          }}
        >
          <ZapIcon size={12} color={category === 'optimization' ? '#1769E8' : '#68789D'} />
          Route Savings (2-Opt)
        </button>

        <button
          type="button"
          onClick={() => {
            setCategory('capacity');
            setShowChart(true);
          }}
          style={{
            display: 'inline-flex',
            alignItems: 'center',
            gap: 4,
            padding: '4px 10px',
            fontSize: '11px',
            fontWeight: 600,
            borderRadius: 8,
            border: category === 'capacity' ? '1px solid var(--color-brand-400)' : '1px solid var(--color-border)',
            backgroundColor: category === 'capacity' ? 'var(--color-brand-50)' : 'var(--color-surface-card)',
            color: category === 'capacity' ? 'var(--color-brand-600)' : 'var(--color-text-muted)',
            cursor: 'pointer',
            whiteSpace: 'nowrap',
          }}
        >
          <ScaleIcon size={12} color={category === 'capacity' ? '#1769E8' : '#68789D'} />
          Fleet Payload
        </button>

        <button
          type="button"
          onClick={() => {
            setCategory('zones');
            setShowChart(true);
          }}
          style={{
            display: 'inline-flex',
            alignItems: 'center',
            gap: 4,
            padding: '4px 10px',
            fontSize: '11px',
            fontWeight: 600,
            borderRadius: 8,
            border: category === 'zones' ? '1px solid var(--color-brand-400)' : '1px solid var(--color-border)',
            backgroundColor: category === 'zones' ? 'var(--color-brand-50)' : 'var(--color-surface-card)',
            color: category === 'zones' ? 'var(--color-brand-600)' : 'var(--color-text-muted)',
            cursor: 'pointer',
            whiteSpace: 'nowrap',
          }}
        >
          <MapPinIcon size={12} color={category === 'zones' ? '#1769E8' : '#68789D'} />
          Chennai Zones
        </button>
      </div>

      <div className="dispatch-analytics-body" style={{ padding: '16px 20px' }}>
        {!showChart ? (
          <div className="dispatch-analytics-empty">
            <EmptyBarChartIllustration size={44} />
            <p style={{ margin: '14px 0 0 0', fontSize: '0.84rem', color: 'var(--color-text-muted)', fontWeight: 500 }}>
              Analytics will be available soon
            </p>
            <button
              type="button"
              onClick={() => setShowChart(true)}
              style={{
                marginTop: 10,
                fontSize: 11,
                color: 'var(--color-brand-600)',
                background: 'none',
                border: 'none',
                cursor: 'pointer',
                textDecoration: 'underline',
              }}
            >
              Show interactive charts
            </button>
          </div>
        ) : (
          <div style={{ width: '100%' }}>
            {/* 1. Category: Volume & SLA */}
            {category === 'volume' && (
              <div>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
                  <div style={{ display: 'flex', gap: 14, fontSize: '11px' }}>
                    <span style={{ color: 'var(--color-text-muted)' }}>
                      On-Time SLA: <strong style={{ color: 'var(--color-success)' }}>{analytics?.overallEfficiency || 98.4}%</strong>
                    </span>
                    <span style={{ color: 'var(--color-text-muted)' }}>
                      Avg Daily Volume: <strong style={{ color: 'var(--color-text-primary)' }}>101 parcels</strong>
                    </span>
                  </div>
                  <button
                    type="button"
                    onClick={() => setShowChart(false)}
                    style={{ fontSize: 11, color: 'var(--color-text-muted)', background: 'none', border: 'none', cursor: 'pointer' }}
                  >
                    Hide
                  </button>
                </div>

                <svg className="dispatch-analytics-chart-svg" viewBox="0 0 400 120" style={{ height: 130 }}>
                  <line x1="20" y1="20" x2="380" y2="20" stroke="#E2E8F4" strokeWidth="1" />
                  <line x1="20" y1="55" x2="380" y2="55" stroke="#E2E8F4" strokeWidth="1" />
                  <line x1="20" y1="90" x2="380" y2="90" stroke="#E2E8F4" strokeWidth="1" />

                  {deliveries.map((val, i) => {
                    const barWidth = 24;
                    const x = 32 + i * 50;
                    const barHeight = (val / maxDelivery) * 65;
                    const y = 90 - barHeight;

                    return (
                      <g key={labels[i]}>
                        <rect x={x} y={y} width={barWidth} height={barHeight} rx="4" fill="#1769E8" opacity="0.9" />
                        <text x={x + barWidth / 2} y={y - 4} textAnchor="middle" fontSize="9" fontWeight="700" fill="#0B1B4B">
                          {val}
                        </text>
                        <text x={x + barWidth / 2} y="104" textAnchor="middle" fontSize="10" fontWeight="500" fill="#68789D">
                          {labels[i]}
                        </text>
                        <text x={x + barWidth / 2} y="116" textAnchor="middle" fontSize="8" fontWeight="600" fill="#16B979">
                          {onTime[i]}%
                        </text>
                      </g>
                    );
                  })}
                </svg>
              </div>
            )}

            {/* 2. Category: 2-Opt Route Optimization Savings */}
            {category === 'optimization' && (
              <div>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
                  <div style={{ fontSize: '11px', color: 'var(--color-text-muted)' }}>
                    Total Saved Today: <strong style={{ color: 'var(--color-brand-600)' }}>26.0 km</strong> (~18.6% fuel reduction)
                  </div>
                  <span style={{ fontSize: '10px', backgroundColor: 'var(--color-brand-50)', color: 'var(--color-brand-600)', padding: '2px 8px', borderRadius: 999, fontWeight: 700 }}>
                    2-Opt Active
                  </span>
                </div>

                <div style={{ display: 'flex', flexDirection: 'column', gap: 7 }}>
                  {routeSavings.map((r) => (
                    <div key={r.route} style={{ fontSize: '11px' }}>
                      <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 2 }}>
                        <span style={{ fontWeight: 600, color: 'var(--color-text-secondary)' }}>{r.route}</span>
                        <span style={{ color: 'var(--color-success)', fontWeight: 700 }}>
                          -{r.savedKm} km ({r.pct}%)
                        </span>
                      </div>
                      <div style={{ display: 'flex', height: 7, borderRadius: 4, overflow: 'hidden', backgroundColor: 'var(--color-border)' }}>
                        <div
                          style={{
                            width: `${(r.optimizedKm / r.originalKm) * 100}%`,
                            backgroundColor: '#1769E8',
                          }}
                          title={`Optimized: ${r.optimizedKm} km`}
                        />
                        <div
                          style={{
                            width: `${(r.savedKm / r.originalKm) * 100}%`,
                            backgroundColor: '#16B979',
                          }}
                          title={`Saved: ${r.savedKm} km`}
                        />
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            )}

            {/* 3. Category: Fleet Payload Capacity */}
            {category === 'capacity' && (
              <div>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
                  <div style={{ fontSize: '11px', color: 'var(--color-text-muted)' }}>
                    Fleet Average Load: <strong style={{ color: 'var(--color-text-primary)' }}>82.6%</strong>
                  </div>
                  <span style={{ fontSize: '10px', backgroundColor: 'var(--color-success-soft)', color: '#087A51', padding: '2px 8px', borderRadius: 999, fontWeight: 700 }}>
                    4/4 Vehicles Active
                  </span>
                </div>

                <div style={{ display: 'flex', flexDirection: 'column', gap: 7 }}>
                  {fleetCapacity.map((f) => (
                    <div key={f.vehicle} style={{ fontSize: '11px' }}>
                      <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 2 }}>
                        <span style={{ fontWeight: 600, color: 'var(--color-text-secondary)' }}>{f.vehicle}</span>
                        <span style={{ color: f.weightPct >= 90 ? '#F59A18' : '#1769E8', fontWeight: 700 }}>
                          {f.weightPct}% weight / {f.volumePct}% vol
                        </span>
                      </div>
                      <div style={{ height: 6, borderRadius: 4, backgroundColor: 'var(--color-border)', overflow: 'hidden' }}>
                        <div
                          style={{
                            width: `${f.weightPct}%`,
                            backgroundColor: f.weightPct >= 90 ? '#F59A18' : '#1769E8',
                            height: '100%',
                            borderRadius: 4,
                          }}
                        />
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            )}

            {/* 4. Category: Chennai Zones Distribution */}
            {category === 'zones' && (
              <div>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
                  <div style={{ fontSize: '11px', color: 'var(--color-text-muted)' }}>
                    Total Parcels in Circulation: <strong style={{ color: 'var(--color-text-primary)' }}>148 parcels</strong>
                  </div>
                  <span style={{ fontSize: '10px', backgroundColor: 'var(--color-surface-subtle)', color: 'var(--color-text-secondary)', padding: '2px 8px', borderRadius: 999, fontWeight: 600 }}>
                    4 Hub Sectors
                  </span>
                </div>

                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(2, 1fr)', gap: 8 }}>
                  {zoneDistribution.map((z) => (
                    <div
                      key={z.zone}
                      style={{
                        padding: '6px 10px',
                        borderLeft: `3px solid ${z.color}`,
                        backgroundColor: 'var(--color-surface-subtle)',
                        borderRadius: 6,
                        fontSize: '11px',
                      }}
                    >
                      <div style={{ fontWeight: 600, color: 'var(--color-text-primary)', whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                        {z.zone}
                      </div>
                      <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: 2, color: 'var(--color-text-muted)' }}>
                        <span>{z.count} parcels</span>
                        <strong style={{ color: z.color }}>{z.pct}%</strong>
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  );
};
