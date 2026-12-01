import React, { useEffect, useState } from 'react'
import { createParcel, fetchSavedAddresses, type AddressDto } from '../../services/parcelApi'
import { FormMessage } from '../auth/FormMessage'

interface CreateParcelModalProps {
  isOpen: boolean
  isAdmin?: boolean
  onClose: () => void
  onCreated: () => void
}

export const CreateParcelModal: React.FC<CreateParcelModalProps> = ({ isOpen, isAdmin, onClose, onCreated }) => {
  const [savedAddresses, setSavedAddresses] = useState<AddressDto[]>([])
  const [selectedSavedId, setSelectedSavedId] = useState<string>('')
  const [customerId, setCustomerId] = useState<string>('')
  const [recipientName, setRecipientName] = useState('')
  const [recipientPhone, setRecipientPhone] = useState('')
  const [recipientEmail, setRecipientEmail] = useState('')
  const [description, setDescription] = useState('')
  const [category, setCategory] = useState('General')
  const [weightKg, setWeightKg] = useState('2.5')
  const [deliveryInstructions, setDeliveryInstructions] = useState('')
  const [deliveryDeadline, setDeliveryDeadline] = useState(() => {
    const dt = new Date(Date.now() + 48 * 3600 * 1000)
    return dt.toISOString().slice(0, 16)
  })
  const [addressLine1, setAddressLine1] = useState('')
  const [addressLine2, setAddressLine2] = useState('')
  const [landmark, setLandmark] = useState('')
  const [city, setCity] = useState('')
  const [state, setState] = useState('')
  const [postalCode, setPostalCode] = useState('')
  const [country, setCountry] = useState('India')
  const [latitude, setLatitude] = useState('')
  const [longitude, setLongitude] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    if (isOpen && !isAdmin) {
      fetchSavedAddresses().then(setSavedAddresses).catch(() => {})
    }
  }, [isOpen, isAdmin])

  if (!isOpen) return null

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    setError('')
    const weight = Number(weightKg)
    if (!recipientName.trim() || !recipientPhone.trim() || !description.trim()) {
      setError('Recipient name, phone, and description are required.')
      return
    }
    if (!Number.isFinite(weight) || weight <= 0) {
      setError('Weight must be greater than zero.')
      return
    }
    if (!selectedSavedId && (!addressLine1.trim() || !city.trim() || !postalCode.trim())) {
      setError('Delivery address line 1, city, and postal code are required.')
      return
    }

    setSubmitting(true)
    try {
      const payload: Record<string, unknown> = {
        recipientName: recipientName.trim(),
        recipientPhone: recipientPhone.trim(),
        recipientEmail: recipientEmail.trim() || undefined,
        description: description.trim(),
        category,
        weightKg: weight,
        deliveryInstructions: deliveryInstructions.trim() || undefined,
        deliveryDeadline: deliveryDeadline.length === 16 ? `${deliveryDeadline}:00` : deliveryDeadline,
        customerId: isAdmin && customerId.trim() ? Number(customerId.trim()) : undefined,
      }
      if (selectedSavedId) {
        payload.savedAddressId = Number(selectedSavedId)
      } else {
        payload.deliveryAddress = {
          addressLine1: addressLine1.trim(),
          addressLine2: addressLine2.trim() || undefined,
          landmark: landmark.trim() || undefined,
          city: city.trim(),
          state: state.trim() || undefined,
          postalCode: postalCode.trim(),
          country: country.trim() || 'India',
          latitude: latitude.trim() ? Number(latitude) : null,
          longitude: longitude.trim() ? Number(longitude) : null,
        }
      }
      await createParcel(payload)
      onCreated()
      onClose()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to create parcel.')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div style={{
      position: 'fixed', inset: 0, background: 'rgba(15, 23, 42, 0.48)', zIndex: 1000,
      display: 'flex', alignItems: 'center', justifyContent: 'center', padding: 16,
    }}>
      <div className="content-card" style={{ width: '100%', maxWidth: 640, maxHeight: '90vh', overflowY: 'auto', padding: 24 }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 14 }}>
          <h2 style={{ margin: 0, fontSize: '1.2rem' }}>Create New Parcel</h2>
          <button type="button" className="button button-secondary" onClick={onClose}>Close</button>
        </div>
        {error && <FormMessage message={error} />}
        <form onSubmit={handleSubmit} style={{ display: 'flex', flexDirection: 'column', gap: 12, marginTop: 10 }}>
          {isAdmin && (
            <div className="form-field">
              <label htmlFor="cp-cust">Customer User ID *</label>
              <input id="cp-cust" className="input" type="number" required value={customerId} onChange={(e) => setCustomerId(e.target.value)} placeholder="e.g. 1" />
            </div>
          )}

          <div className="form-grid">
            <div className="form-field">
              <label htmlFor="cp-rname">Recipient Name *</label>
              <input id="cp-rname" className="input" value={recipientName} onChange={(e) => setRecipientName(e.target.value)} />
            </div>
            <div className="form-field">
              <label htmlFor="cp-rphone">Recipient Phone *</label>
              <input id="cp-rphone" className="input" value={recipientPhone} placeholder="+91 9876543210" onChange={(e) => setRecipientPhone(e.target.value)} />
            </div>
          </div>

          <div className="form-grid">
            <div className="form-field">
              <label htmlFor="cp-remail">Recipient Email</label>
              <input id="cp-remail" className="input" type="email" value={recipientEmail} onChange={(e) => setRecipientEmail(e.target.value)} />
            </div>
            <div className="form-field">
              <label htmlFor="cp-cat">Category</label>
              <select id="cp-cat" className="input" value={category} onChange={(e) => setCategory(e.target.value)}>
                <option value="General">General</option>
                <option value="Electronics">Electronics</option>
                <option value="Documents">Documents</option>
                <option value="Fragile">Fragile</option>
                <option value="Medical">Medical</option>
              </select>
            </div>
          </div>

          <div className="form-field">
            <label htmlFor="cp-desc">Parcel Description *</label>
            <input id="cp-desc" className="input" value={description} onChange={(e) => setDescription(e.target.value)} />
          </div>

          <div className="form-grid">
            <div className="form-field">
              <label htmlFor="cp-weight">Weight (kg) *</label>
              <input id="cp-weight" className="input" type="number" step="0.01" min="0.01" value={weightKg} onChange={(e) => setWeightKg(e.target.value)} />
            </div>
            <div className="form-field">
              <label htmlFor="cp-deadline">Delivery Deadline *</label>
              <input id="cp-deadline" className="input" type="datetime-local" value={deliveryDeadline} onChange={(e) => setDeliveryDeadline(e.target.value)} />
            </div>
          </div>

          {!isAdmin && savedAddresses.length > 0 && (
            <div className="form-field">
              <label htmlFor="cp-saved">Use Saved Address (optional)</label>
              <select id="cp-saved" className="input" value={selectedSavedId} onChange={(e) => setSelectedSavedId(e.target.value)}>
                <option value="">-- Enter new address --</option>
                {savedAddresses.map((a) => (
                  <option key={a.id} value={a.id}>
                    {a.label || a.city}: {a.addressLine1}, {a.city} ({a.postalCode})
                  </option>
                ))}
              </select>
            </div>
          )}

          {!selectedSavedId && (
            <>
              <div className="form-field">
                <label htmlFor="cp-addr1">Address Line 1 *</label>
                <input id="cp-addr1" className="input" value={addressLine1} onChange={(e) => setAddressLine1(e.target.value)} />
              </div>
              <div className="form-grid">
                <div className="form-field">
                  <label htmlFor="cp-addr2">Address Line 2</label>
                  <input id="cp-addr2" className="input" value={addressLine2} onChange={(e) => setAddressLine2(e.target.value)} />
                </div>
                <div className="form-field">
                  <label htmlFor="cp-landmark">Landmark</label>
                  <input id="cp-landmark" className="input" value={landmark} onChange={(e) => setLandmark(e.target.value)} />
                </div>
              </div>
              <div className="form-grid">
                <div className="form-field">
                  <label htmlFor="cp-city">City *</label>
                  <input id="cp-city" className="input" value={city} onChange={(e) => setCity(e.target.value)} />
                </div>
                <div className="form-field">
                  <label htmlFor="cp-state">State</label>
                  <input id="cp-state" className="input" value={state} onChange={(e) => setState(e.target.value)} />
                </div>
              </div>
              <div className="form-grid">
                <div className="form-field">
                  <label htmlFor="cp-zip">Postal Code *</label>
                  <input id="cp-zip" className="input" value={postalCode} onChange={(e) => setPostalCode(e.target.value)} />
                </div>
                <div className="form-field">
                  <label htmlFor="cp-country">Country</label>
                  <input id="cp-country" className="input" value={country} onChange={(e) => setCountry(e.target.value)} />
                </div>
              </div>
              <div className="form-grid">
                <div className="form-field">
                  <label htmlFor="cp-lat">Latitude (optional, for clustering)</label>
                  <input id="cp-lat" className="input" type="number" step="0.000001" placeholder="e.g. 13.0827" value={latitude} onChange={(e) => setLatitude(e.target.value)} />
                </div>
                <div className="form-field">
                  <label htmlFor="cp-lon">Longitude (optional, for clustering)</label>
                  <input id="cp-lon" className="input" type="number" step="0.000001" placeholder="e.g. 80.2707" value={longitude} onChange={(e) => setLongitude(e.target.value)} />
                </div>
              </div>
            </>
          )}

          <div className="form-field">
            <label htmlFor="cp-inst">Special Delivery Instructions</label>
            <input id="cp-inst" className="input" value={deliveryInstructions} onChange={(e) => setDeliveryInstructions(e.target.value)} />
          </div>

          <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10, marginTop: 8 }}>
            <button type="button" className="button button-secondary" onClick={onClose}>Cancel</button>
            <button type="submit" className="button button-primary" disabled={submitting}>
              {submitting ? 'Creating Parcel...' : 'Create Parcel'}
            </button>
          </div>
        </form>
      </div>
    </div>
  )
}
