import React, { useEffect, useRef, useState } from 'react';
import { MapPinIcon, TargetIcon } from './Icons';
import type { Cluster, Route, RouteStop } from '../types/dispatch.types';

interface OperationsMapProps {
  clusters?: Cluster[];
  routes?: Route[];
  onRegionChange?: (region: string) => void;
  selectedRegion?: string;
}

export const OperationsMap: React.FC<OperationsMapProps> = ({
  clusters = [],
  routes = [],
  onRegionChange,
  selectedRegion = 'All Regions',
}) => {
  const mapContainerRef = useRef<HTMLDivElement | null>(null);
  const leafletMapRef = useRef<any>(null);
  const markersLayerRef = useRef<any>(null);
  const routesLayerRef = useRef<any>(null);
  const clustersLayerRef = useRef<any>(null);

  const [mapLoaded, setMapLoaded] = useState<boolean>(false);
  const [, setActiveStop] = useState<RouteStop | null>(null);

  const activeRoute = routes.length > 0 ? routes[0] : null;
  const stops = activeRoute?.stops || [];

  // Ensure Leaflet JS and CSS are loaded into the page
  useEffect(() => {
    const ensureLeaflet = () => {
      // 1. Inject Leaflet CSS if not already present
      if (!document.getElementById('leaflet-css')) {
        const link = document.createElement('link');
        link.id = 'leaflet-css';
        link.rel = 'stylesheet';
        link.href = 'https://unpkg.com/leaflet@1.9.4/dist/leaflet.css';
        link.crossOrigin = '';
        document.head.appendChild(link);
      }

      // 2. Check if Leaflet JS is already on window
      if ((window as any).L) {
        setMapLoaded(true);
        return;
      }

      // 3. Inject Leaflet JS if not already loaded
      if (!document.getElementById('leaflet-js')) {
        const script = document.createElement('script');
        script.id = 'leaflet-js';
        script.src = 'https://unpkg.com/leaflet@1.9.4/dist/leaflet.js';
        script.crossOrigin = '';
        script.onload = () => setMapLoaded(true);
        document.head.appendChild(script);
      } else {
        const checkInterval = setInterval(() => {
          if ((window as any).L) {
            clearInterval(checkInterval);
            setMapLoaded(true);
          }
        }, 100);
      }
    };

    ensureLeaflet();
  }, []);

  // Initialize the real OpenStreetMap instance once Leaflet is ready
  useEffect(() => {
    if (!mapLoaded || !mapContainerRef.current) return;
    const L = (window as any).L;
    if (!L) return;

    // Cleanup previous map instance if re-initializing
    if (leafletMapRef.current) {
      leafletMapRef.current.remove();
      leafletMapRef.current = null;
    }

    // Default center: Chennai, Tamil Nadu, India [13.0400, 80.2300]
    const map = L.map(mapContainerRef.current, {
      center: [13.0400, 80.2300],
      zoom: 12,
      zoomControl: false, // We use custom bottom-left buttons matching Admin dashboard.jpg
    });

    // Real OpenStreetMap Tile Layer
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19,
      attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors',
    }).addTo(map);

    // Layer groups for markers, routes, and clusters
    clustersLayerRef.current = L.layerGroup().addTo(map);
    routesLayerRef.current = L.layerGroup().addTo(map);
    markersLayerRef.current = L.layerGroup().addTo(map);

    leafletMapRef.current = map;

    return () => {
      if (leafletMapRef.current) {
        leafletMapRef.current.remove();
        leafletMapRef.current = null;
      }
    };
  }, [mapLoaded]);

  // Update real map elements (Clusters, Route Polyline, Sequenced Stop Markers)
  useEffect(() => {
    const map = leafletMapRef.current;
    const L = (window as any).L;
    if (!map || !L) return;

    // 1. Render Cluster Boundaries
    if (clustersLayerRef.current) {
      clustersLayerRef.current.clearLayers();
      clusters.forEach((cluster) => {
        const circle = L.circle([cluster.centerLatitude, cluster.centerLongitude], {
          radius: cluster.radiusMeters || 1200,
          color: cluster.color,
          fillColor: cluster.color,
          fillOpacity: 0.12,
          weight: 2,
          dashArray: '6, 6',
        });

        circle.bindTooltip(
          `<strong>${cluster.name}</strong><br/>${cluster.parcelCount} parcels | ${cluster.priority}`,
          { direction: 'top', className: 'dispatch-map-tooltip' }
        );

        circle.addTo(clustersLayerRef.current);
      });
    }

    // 2. Render Route Polyline & Stops in Chennai, Tamil Nadu
    if (routesLayerRef.current && markersLayerRef.current) {
      routesLayerRef.current.clearLayers();
      markersLayerRef.current.clearLayers();

      // Plot actual stops with valid coordinates from backend routes (never invent fallback stops)
      const activeStops = stops.filter(
        (s) => Number.isFinite(s.latitude) && Number.isFinite(s.longitude) && s.latitude !== 0 && s.longitude !== 0
      );

      const latLngs = activeStops.map((s) => [s.latitude, s.longitude] as [number, number]);

      if (latLngs.length > 0) {
        const polyline = L.polyline(latLngs, {
          color: '#1769E8',
          weight: 4.5,
          opacity: 0.85,
          lineJoin: 'round',
        });
        polyline.addTo(routesLayerRef.current);
        map.fitBounds(latLngs, { padding: [36, 36], maxZoom: 14 });
      } else if (clusters.length > 0) {
        const cCoords = clusters
          .filter((c) => c.centerLatitude !== 0 && c.centerLongitude !== 0)
          .map((c) => [c.centerLatitude, c.centerLongitude] as [number, number]);
        if (cCoords.length > 0) {
          map.fitBounds(cCoords, { padding: [36, 36], maxZoom: 13 });
        }
      }

      // Add Numbered Markers for each delivery stop
      activeStops.forEach((stop) => {
        const isCompleted = stop.status === 'COMPLETED';
        const isEnRoute = stop.status === 'IN_TRANSIT';

        const markerClass = isCompleted
          ? 'dispatch-leaflet-marker delivered'
          : isEnRoute
          ? 'dispatch-leaflet-marker en-route'
          : 'dispatch-leaflet-marker';

        const customIcon = L.divIcon({
          className: 'custom-div-icon',
          html: `<div class="${markerClass}" title="Stop #${stop.stopOrder}: ${stop.recipientName}">${stop.stopOrder}</div>`,
          iconSize: [28, 28],
          iconAnchor: [14, 14],
        });

        const marker = L.marker([stop.latitude, stop.longitude], { icon: customIcon });

        // Popup content on stop click
        const popupHtml = `
          <div style="font-family: Google Sans, ui-sans-serif, system-ui, sans-serif; font-size: 12px; min-width: 180px; line-height: 1.4;">
            <div style="font-weight: 700; color: #0B1B4B; margin-bottom: 4px; font-size: 13px;">
              Stop #${stop.stopOrder}: ${stop.recipientName}
            </div>
            <div style="color: #314268; margin-bottom: 3px;">Address: ${stop.address}</div>
            <div style="color: #68789D;">Tracking: <strong>${stop.parcelTrackingNumber}</strong> (${stop.packageWeightKg} kg)</div>
            <div style="color: #68789D;">ETA: <strong>${stop.estimatedArrival}</strong></div>
            <div style="margin-top: 6px;">
              <span style="background-color: ${isCompleted ? '#E3F8EF' : '#EEE9FF'}; color: ${isCompleted ? '#087A51' : '#5636C5'}; padding: 2px 8px; border-radius: 999px; font-weight: 600; font-size: 10px;">
                ${stop.status}
              </span>
            </div>
          </div>
        `;

        marker.bindPopup(popupHtml);
        marker.on('click', () => setActiveStop(stop));
        marker.addTo(markersLayerRef.current);
      });
    }
  }, [mapLoaded, clusters, stops]);

  // Handle region dropdown changes: smoothly fly map to the selected Chennai sector
  useEffect(() => {
    const map = leafletMapRef.current;
    if (!map) return;

    const sectorCenters: Record<string, [number, number, number]> = {
      'All Regions': [13.0400, 80.2300, 12],
      'Central Chennai': [13.0827, 80.2757, 13],
      'OMR / South Chennai': [12.9719, 80.2437, 13],
      'Guindy & West Corridor': [13.0067, 80.2025, 13],
      'North Port Zone': [13.1400, 80.2600, 13],
    };

    const target = sectorCenters[selectedRegion];
    if (target) {
      map.flyTo([target[0], target[1]], target[2], { duration: 1.2 });
    }
  }, [selectedRegion]);

  const handleZoomIn = () => {
    if (leafletMapRef.current) leafletMapRef.current.zoomIn();
  };

  const handleZoomOut = () => {
    if (leafletMapRef.current) leafletMapRef.current.zoomOut();
  };

  const handleRecenter = () => {
    if (leafletMapRef.current && stops.length > 0) {
      const latLngs = stops.map((s) => [s.latitude, s.longitude]);
      leafletMapRef.current.fitBounds(latLngs, { padding: [40, 40] });
    }
  };

  return (
    <div className="dispatch-card">
      <div className="dispatch-card-header">
        <div className="dispatch-card-header-left">
          <MapPinIcon size={20} color="#1769E8" />
          <span className="dispatch-card-title">Operations Map</span>
        </div>

        <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
          <select
            className="dispatch-region-select"
            value={selectedRegion}
            onChange={(e) => onRegionChange && onRegionChange(e.target.value)}
          >
            <option value="All Regions">All Regions (Chennai)</option>
            <option value="Central Chennai">Central Chennai (Parrys & Central)</option>
            <option value="OMR / South Chennai">OMR / South Chennai (Tidel & Velachery)</option>
            <option value="Guindy & West Corridor">Guindy & West Corridor (Porur & SIDCO)</option>
            <option value="North Port Zone">North Port Zone (Manali & Port)</option>
          </select>
        </div>
      </div>

      <div className="dispatch-map-container">
        {/* Real OpenStreetMap Container */}
        <div ref={mapContainerRef} className="dispatch-real-map-div" />

        {/* Live Map Status Pill */}
        <div className="dispatch-map-badge">
          <span className="dispatch-status-dot" />
          <span>Real OpenStreetMap • Chennai, Tamil Nadu • {stops.length} Live Stops Plotted</span>
        </div>

        {/* Zoom Controls on Bottom-Left (matching Admin dashboard.jpg) */}
        <div className="dispatch-map-zoom-controls">
          <button
            type="button"
            className="dispatch-map-zoom-btn"
            onClick={handleZoomIn}
            title="Zoom In"
            aria-label="Zoom in"
          >
            +
          </button>
          <button
            type="button"
            className="dispatch-map-zoom-btn"
            onClick={handleZoomOut}
            title="Zoom Out"
            aria-label="Zoom out"
          >
            −
          </button>
        </div>

        {/* Recenter button on Bottom-Right */}
        <button
          type="button"
          onClick={handleRecenter}
          style={{
            position: 'absolute',
            bottom: '16px',
            right: '16px',
            zIndex: 10,
            backgroundColor: '#FFFFFF',
            border: '1px solid var(--color-border-strong)',
            borderRadius: 'var(--control-radius)',
            padding: '6px 12px',
            fontSize: '11px',
            fontWeight: 600,
            color: 'var(--color-text-primary)',
            boxShadow: 'var(--card-shadow)',
            cursor: 'pointer',
          }}
        >
          <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
            <TargetIcon size={14} color="var(--color-brand-600)" />
            <span>Recenter Route</span>
          </span>
        </button>
      </div>
    </div>
  );
};
