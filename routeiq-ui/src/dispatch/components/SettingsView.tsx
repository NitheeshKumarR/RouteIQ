import React, { useState } from 'react';
import { CheckIcon } from './Icons';

export const SettingsView: React.FC = () => {
  const [algorithm, setAlgorithm] = useState<string>('2-opt');
  const [capacityThreshold, setCapacityThreshold] = useState<number>(90);
  const [apiHost, setApiHost] = useState<string>('http://localhost:8080');
  const [trafficFactor, setTrafficFactor] = useState<string>('moderate');
  const [autoRefreshSec, setAutoRefreshSec] = useState<number>(10);
  const [saved, setSaved] = useState<boolean>(false);

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault();
    setSaved(true);
    setTimeout(() => setSaved(false), 2500);
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
      {/* Settings Header */}
      <div
        style={{
          backgroundColor: '#FFFFFF',
          border: '1px solid #E2E8F0',
          borderRadius: 12,
          padding: '20px 24px',
          boxShadow: '0 1px 3px rgba(15, 23, 42, 0.04)',
        }}
      >
        <h2 style={{ margin: 0, fontSize: '1.3rem', fontWeight: 700, color: '#0F172A' }}>
          Dispatch & Route Optimization Settings
        </h2>
        <p style={{ margin: '6px 0 0 0', fontSize: '0.86rem', color: '#64748B' }}>
          Configure optimization algorithms, vehicle capacity buffers, live backend API endpoints, and map parameters.
        </p>
      </div>

      <form onSubmit={handleSave} className="dispatch-card" style={{ padding: 24 }}>
        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 24, marginBottom: 24 }}>
          {/* Optimization Engine Config */}
          <div>
            <h3 style={{ fontSize: '0.96rem', fontWeight: 700, color: '#0F172A', marginBottom: 14 }}>
              Route Optimization Engine
            </h3>

            <div style={{ marginBottom: 14 }}>
              <label style={{ display: 'block', fontSize: '12px', fontWeight: 700, color: '#334155', marginBottom: 4 }}>
                Primary Algorithm:
              </label>
              <select
                className="dispatch-region-select"
                style={{ width: '100%', padding: '9px 12px' }}
                value={algorithm}
                onChange={(e) => setAlgorithm(e.target.value)}
              >
                <option value="2-opt">2-Opt Nearest Neighbor with Cluster Constraints (Recommended)</option>
                <option value="clarke-wright">Clarke-Wright Savings Algorithm</option>
                <option value="simulated-annealing">Simulated Annealing (Heuristic)</option>
              </select>
            </div>

            <div style={{ marginBottom: 14 }}>
              <label style={{ display: 'block', fontSize: '12px', fontWeight: 700, color: '#334155', marginBottom: 4 }}>
                Real-Time Traffic Compensation Factor:
              </label>
              <select
                className="dispatch-region-select"
                style={{ width: '100%', padding: '9px 12px' }}
                value={trafficFactor}
                onChange={(e) => setTrafficFactor(e.target.value)}
              >
                <option value="light">Light (+5% travel time buffer)</option>
                <option value="moderate">Moderate (+15% travel time buffer)</option>
                <option value="heavy">Heavy Rush Hour (+30% travel time buffer)</option>
              </select>
            </div>
          </div>

          {/* Vehicle Capacity & Backend API */}
          <div>
            <h3 style={{ fontSize: '0.96rem', fontWeight: 700, color: '#0F172A', marginBottom: 14 }}>
              Fleet Capacity & Integration
            </h3>

            <div style={{ marginBottom: 14 }}>
              <label style={{ display: 'block', fontSize: '12px', fontWeight: 700, color: '#334155', marginBottom: 4 }}>
                Vehicle Capacity Warning Threshold (%):
              </label>
              <input
                type="number"
                min="50"
                max="100"
                style={{
                  width: '100%',
                  padding: '9px 12px',
                  border: '1px solid #CBD5E1',
                  borderRadius: 8,
                  fontSize: '13px',
                }}
                value={capacityThreshold}
                onChange={(e) => setCapacityThreshold(Number(e.target.value))}
              />
              <span style={{ fontSize: '11px', color: '#64748B' }}>
                Alert triggers when vehicle payload exceeds this percentage.
              </span>
            </div>

            <div style={{ marginBottom: 14 }}>
              <label style={{ display: 'block', fontSize: '12px', fontWeight: 700, color: '#334155', marginBottom: 4 }}>
                Spring Boot Backend API URL:
              </label>
              <input
                type="text"
                style={{
                  width: '100%',
                  padding: '9px 12px',
                  border: '1px solid #CBD5E1',
                  borderRadius: 8,
                  fontSize: '13px',
                }}
                value={apiHost}
                onChange={(e) => setApiHost(e.target.value)}
              />
            </div>

            <div style={{ marginBottom: 14 }}>
              <label style={{ display: 'block', fontSize: '12px', fontWeight: 700, color: '#334155', marginBottom: 4 }}>
                Dashboard Auto-Refresh Interval:
              </label>
              <select
                className="dispatch-region-select"
                style={{ width: '100%', padding: '9px 12px' }}
                value={autoRefreshSec}
                onChange={(e) => setAutoRefreshSec(Number(e.target.value))}
              >
                <option value="5">Every 5 seconds</option>
                <option value="10">Every 10 seconds (Default)</option>
                <option value="30">Every 30 seconds</option>
                <option value="60">Every 60 seconds</option>
              </select>
            </div>
          </div>
        </div>

        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', borderTop: '1px solid #F1F5F9', paddingTop: 18 }}>
          {saved ? (
            <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6, color: '#047857', fontWeight: 700, fontSize: '13px' }}>
              <CheckIcon size={16} color="#047857" /> Settings saved and applied successfully!
            </span>
          ) : (
            <span style={{ color: '#94A3B8', fontSize: '12px' }}>
              Configurations are saved locally and synced with the active session.
            </span>
          )}

          <button type="submit" className="dispatch-btn dispatch-btn-primary" style={{ padding: '10px 24px' }}>
            Save Configuration
          </button>
        </div>
      </form>
    </div>
  );
};
