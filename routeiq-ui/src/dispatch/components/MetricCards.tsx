import React from 'react';
import { BoxParcelIcon, DriverUsersIcon, VehicleCarIcon, CheckCircleIcon } from './Icons';

interface MetricCardsProps {
  totalParcels?: number | string;
  activeDrivers?: number | string;
  availableVehicles?: number | string;
  completedDeliveries?: number | string;
  loading?: boolean;
}

export const MetricCards: React.FC<MetricCardsProps> = ({
  totalParcels = '—',
  activeDrivers = '—',
  availableVehicles = '—',
  completedDeliveries = '—',
  loading = false,
}) => {
  const cards = [
    {
      title: 'Total Parcels',
      value: loading ? '...' : totalParcels,
      icon: <BoxParcelIcon size={22} color="#2F65F6" />,
      colorClass: 'dispatch-kpi-icon-blue',
    },
    {
      title: 'Active Drivers',
      value: loading ? '...' : activeDrivers,
      icon: <DriverUsersIcon size={22} color="#10B981" />,
      colorClass: 'dispatch-kpi-icon-green',
    },
    {
      title: 'Available Vehicles',
      value: loading ? '...' : availableVehicles,
      icon: <VehicleCarIcon size={22} color="#F97316" />,
      colorClass: 'dispatch-kpi-icon-orange',
    },
    {
      title: 'Completed Deliveries',
      value: loading ? '...' : completedDeliveries,
      icon: <CheckCircleIcon size={22} color="#8B5CF6" />,
      colorClass: 'dispatch-kpi-icon-purple',
    },
  ];

  return (
    <div className="dispatch-kpi-grid">
      {cards.map((card) => (
        <div key={card.title} className="dispatch-kpi-card">
          <div className={`dispatch-kpi-icon-wrapper ${card.colorClass}`}>
            {card.icon}
          </div>
          <div className="dispatch-kpi-info">
            <span className="dispatch-kpi-title">{card.title}</span>
            <span className="dispatch-kpi-value">{card.value}</span>
          </div>
        </div>
      ))}
    </div>
  );
};
