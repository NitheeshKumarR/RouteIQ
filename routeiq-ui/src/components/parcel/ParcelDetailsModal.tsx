import React, { useEffect, useState } from 'react'
import { cancelParcel, fetchParcelDetails, updateParcel, type ParcelDetail } from '../../services/parcelApi'
import { TrackingBarcode } from './TrackingBarcode'
import { FormMessage } from '../auth/FormMessage'

interface ParcelDetailsModalProps {
  parcelId: number | null
  isAdmin?: boolean
  onClose: () => void
  onUpdated: () => void
}

export const ParcelDetailsModal: React.FC<ParcelDetailsModalProps> = ({ parcelId, isAdmin, onClose, onUpdated }) => {
  const [detail, setDetail] = useState<ParcelDetail | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [editingCoords, setEditingCoords] = useState(false)
  const [lat, setLat] = useState('')
  const [lon, setLon] = useState('')

  useEffect(() => {
    if (!parcelId) return
    setLoading(true)
    setError('')
    fetchParcelDetails(parcelId)
      .then((d) => {
        setDetail(d)
        setLat(d.deliveryAddress.latitude != null ? String(d.deliveryAddress.latitude) : '')
        setLon(d.deliveryAddress.longitude != null ? String(d.deliveryAddress.longitude) : '')
      })
      .catch((e) => setError(e instanceof Error ? e.message : 'Unable to load parcel details'))
      .finally(() => setLoading(false))
  }, [parcelId])

  if (!parcelId) return null

  const handleCancel = async () => {
    if (!detail) return
    const reason = window.prompt('Enter cancellation reason (optional):', 'Cancelled by user')
    if (reason === null) return
    try {
      const updated = await cancelParcel(detail.id, reason)
      setDetail(updated)
      onUpdated()
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Cancellation failed.')
    }
  }

  const handleSaveCoords = async () => {
    if (!detail) return
    try {
      const updated = await updateParcel(detail.id, {
        deliveryAddress: {
          ...detail.deliveryAddress,
          latitude: lat.trim() ? Number(lat) : null,
          longitude: lon.trim() ? Number(lon) : null,
        },
      })
      setDetail(updated)
      setEditingCoords(false)
      onUpdated()
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Coordinate update failed.')
    }
  }

  const canCancel = detail && (isAdmin
    ? !['DELIVERED', 'CANCELLED', 'OUT_FOR_DELIVERY'].includes(detail.status)
    : detail.status === 'CREATED')

  return (
    <div style={{
      position: 'fixed', inset: 0, background: 'rgba(15, 23, 42, 0.5)', zIndex: 1000,
      display: 'flex', alignItems: 'center', justifyContent: 'center', padding: 16,
    }}>
      <div className="content-card" style={{ width: '100%', maxWidth: 760, maxHeight: '90vh', overflowY: 'auto', padding: 24 }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 14 }}>
          <h2 style={{ margin: 0 }}>Parcel Details {detail ? `— ${detail.trackingNumber}` : ''}</h2>
          <button type="button" className="button button-secondary" onClick={onClose}>Close</button>
        </div>

        {error && <FormMessage message={error} />}
        {loading && <p>Loading parcel details...</p>}

        {detail && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 12, alignItems: 'center' }}>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                <span className="status-pill status-pill-info">{detail.status}</span>
                <span className="status-pill status-pill-success">Deadline: {detail.deadlineStatus}</span>
                {detail.deliveryAddress.missingCoordinates && (
                  <span className="status-pill status-pill-warning" style={{ fontSize: 12 }}>
                    Missing Coordinates (Needs Geocoding)
                  </span>
                )}
              </div>
              <TrackingBarcode value={detail.trackingNumber} />
            </div>

            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 14 }}>
              <div style={{ padding: 14, border: '1px solid var(--color-border)', borderRadius: 10 }}>
                <h4 style={{ margin: '0 0 8px 0' }}>Shipment Info</h4>
                <div style={{ fontSize: 13, lineHeight: 1.7 }}>
                  <div><strong>Description:</strong> {detail.description}</div>
                  <div><strong>Weight:</strong> {detail.weightKg} kg</div>
                  <div><strong>Deadline:</strong> {new Date(detail.deliveryDeadline).toLocaleString()}</div>
                  <div><strong>Instructions:</strong> {detail.deliveryInstructions || 'None'}</div>
                </div>
              </div>

              <div style={{ padding: 14, border: '1px solid var(--color-border)', borderRadius: 10 }}>
                <h4 style={{ margin: '0 0 8px 0' }}>Recipient &amp; Destination</h4>
                <div style={{ fontSize: 13, lineHeight: 1.7 }}>
                  <div><strong>Recipient:</strong> {detail.recipientName} ({detail.recipientPhone})</div>
                  <div><strong>Address:</strong> {detail.deliveryAddress.addressLine1}, {detail.deliveryAddress.city}, {detail.deliveryAddress.state} {detail.deliveryAddress.postalCode}</div>
                  <div><strong>Coordinates:</strong> {detail.deliveryAddress.latitude != null ? `${detail.deliveryAddress.latitude}, ${detail.deliveryAddress.longitude}` : 'Unresolved'}</div>
                </div>
                {isAdmin && (
                  <div style={{ marginTop: 8 }}>
                    {!editingCoords ? (
                      <button type="button" className="text-button" onClick={() => setEditingCoords(true)}>Set Coordinates</button>
                    ) : (
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        <input className="input" style={{ width: 95 }} placeholder="Lat" value={lat} onChange={(e) => setLat(e.target.value)} />
                        <input className="input" style={{ width: 95 }} placeholder="Lon" value={lon} onChange={(e) => setLon(e.target.value)} />
                        <button type="button" className="button button-primary" style={{ padding: '4px 10px' }} onClick={handleSaveCoords}>Save</button>
                      </div>
                    )}
                  </div>
                )}
              </div>

              <div style={{ padding: 14, border: '1px solid var(--color-border)', borderRadius: 10 }}>
                <h4 style={{ margin: '0 0 8px 0' }}>Dispatch &amp; Driver</h4>
                <div style={{ fontSize: 13, lineHeight: 1.7 }}>
                  <div><strong>Assignment ID:</strong> {detail.currentAssignmentId ?? 'Unassigned'}</div>
                  <div><strong>Assigned Driver:</strong> {detail.currentDriverName || 'Pending dispatch'}</div>
                  <div><strong>Vehicle Plate:</strong> {detail.currentVehiclePlate || '—'}</div>
                </div>
              </div>
            </div>

            {detail.proofOfDelivery && (
              <div style={{ padding: 14, border: '1px solid #A7F3D0', background: 'var(--color-success-soft)', borderRadius: 10 }}>
                <h4 style={{ margin: '0 0 6px 0', color: '#087A51' }}>Digital Proof of Delivery</h4>
                <div style={{ fontSize: 13, color: '#087A51', lineHeight: 1.6 }}>
                  <div><strong>Confirmed By Recipient:</strong> {detail.proofOfDelivery.recipientName}</div>
                  <div><strong>Delivered At:</strong> {new Date(detail.proofOfDelivery.deliveredAt).toLocaleString()}</div>
                  <div><strong>Driver:</strong> {detail.proofOfDelivery.driverName}</div>
                  {detail.proofOfDelivery.remarks && <div><strong>Remarks:</strong> {detail.proofOfDelivery.remarks}</div>}
                  {detail.proofOfDelivery.hasSignatureOrPhoto && detail.proofOfDelivery.fileReferenceUrl && (
                    <a href={detail.proofOfDelivery.fileReferenceUrl} target="_blank" rel="noreferrer" style={{ fontWeight: 700, textDecoration: 'underline' }}>
                      View Signature / Delivery Photo
                    </a>
                  )}
                </div>
              </div>
            )}

            <div>
              <h4 style={{ margin: '0 0 8px 0' }}>Tracking Timeline ({detail.history.length} events)</h4>
              <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                {detail.history.map((ev) => (
                  <div key={ev.id} style={{ padding: '10px 12px', borderLeft: '3px solid var(--color-brand-500)', background: 'var(--color-surface-subtle)', borderRadius: 6 }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12, fontWeight: 700 }}>
                      <span>{ev.eventType} ({ev.status})</span>
                      <span style={{ color: 'var(--color-text-muted)' }}>{new Date(ev.eventTime).toLocaleString()}</span>
                    </div>
                    <div style={{ fontSize: 13, marginTop: 2 }}>{ev.description}</div>
                    <div style={{ fontSize: 11, color: 'var(--color-text-muted)', marginTop: 2 }}>
                      {ev.location ? `Location: ${ev.location} · ` : ''}Source: {ev.sourceModule}
                    </div>
                  </div>
                ))}
              </div>
            </div>

            {canCancel && (
              <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
                <button type="button" className="button" style={{ background: 'var(--color-danger-soft)', color: '#B72B3D', border: '1px solid #FCA5A5' }} onClick={handleCancel}>
                  Cancel Parcel
                </button>
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  )
}
