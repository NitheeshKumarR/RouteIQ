import { useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { initialParcels, type Parcel, type Status } from './data';
import './App.css';
const statuses: Status[] = ['Created', 'In transit', 'Delivered', 'Delayed', 'Cancelled'];
const formatTime = (s: string) => new Date(s).toLocaleString('en-IN', { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' });
function Icon({ name, size = 22 }: {
    name: string;
    size?: number;
}) {
    const paths: Record<string, string> = { box: 'M12 3 22 8 12 13 2 8 12 3M2 8v11l10 5 10-5V8M12 13v11M7 5.5l10 5', home: 'm3 10 9-7 9 7M5 9v13h14V9M9 22v-8h6v8', truck: 'M2 5h12v14H2ZM14 10h4l4 5v4h-8M4 20h4M16 20h4', check: 'm7 12 4 4 7-9M21 12a9 9 0 1 1-9-9', clock: 'M12 7v6l4 2M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0', bell: 'M5 18h14l-2-4V9a5 5 0 0 0-10 0v5l-2 4M10 22h4', chart: 'M4 21v-8h3v8M11 21V8h3v13M18 21V3h3v18', pin: 'M20 10c0 6-8 13-8 13S4 16 4 10a8 8 0 1 1 16 0M15 10a3 3 0 1 1-6 0 3 3 0 0 1 6 0', search: 'M17 10a7 7 0 1 1-14 0 7 7 0 0 1 14 0m-2 5 7 7', arrow: 'M4 12h16m-6-6 6 6-6 6' };
    return <svg width={size} height={size} viewBox="0 0 24 26" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><path d={paths[name] || paths.box}/></svg>;
}
function readParcels(): Parcel[] {
    try {
        const raw = localStorage.getItem('routeiq-parcels-v1');
        if (raw) {
            const saved: unknown = JSON.parse(raw);
            if (Array.isArray(saved) && saved.every(p => p && typeof p.id === 'string' && Array.isArray(p.history) && typeof p.weight === 'number' && statuses.includes(p.status)))
                return saved;
        }
    }
    catch { /* Fall back to demo data if storage is unavailable. */ }
    return initialParcels;
}
export default function App() {
    const [parcels, setParcels] = useState<Parcel[]>(readParcels);
    const [page, setPage] = useState('My Orders');
    const [query, setQuery] = useState('');
    const [filter, setFilter] = useState('All status');
    const [selectedId, setSelectedId] = useState(initialParcels[0].id);
    const [modal, setModal] = useState<Parcel | 'new' | null>(null);
    const [notice, setNotice] = useState('');
    const [expanded, setExpanded] = useState(false);
    const [period, setPeriod] = useState(30);
    const scoped = page === 'Parcel Management' ? parcels : parcels.filter(p => p.recipient === 'Nitheesh Kumar');
    useEffect(() => {
        if (!modal)
            return;
        const previous = document.activeElement as HTMLElement | null;
        const overflow = document.body.style.overflow;
        document.body.style.overflow = 'hidden';
        const dialog = document.querySelector<HTMLElement>('[role=dialog]');
        const elements = () => Array.from(dialog?.querySelectorAll<HTMLElement>('button, input, select, textarea, [tabindex="0"]') || []);
        const trap = (event: globalThis.KeyboardEvent) => {
            if (event.key === 'Escape') {
                setModal(null);
                return;
            }
            if (event.key !== 'Tab')
                return;
            const items = elements(), first = items[0], last = items[items.length - 1];
            if (event.shiftKey && document.activeElement === first) {
                event.preventDefault();
                last?.focus();
            }
            if (!event.shiftKey && document.activeElement === last) {
                event.preventDefault();
                first?.focus();
            }
        };
        document.addEventListener('keydown', trap);
        return () => { document.removeEventListener('keydown', trap); document.body.style.overflow = overflow; previous?.focus(); };
    }, [modal]);
    const selected = scoped.find(p => p.id === selectedId) || scoped[0];
    const visible = scoped.filter(p => `${p.id} ${p.recipient} ${p.city}`.toLowerCase().includes(query.toLowerCase()) && (filter === 'All status' || p.status === filter));
    const events = scoped.flatMap(p => p.history.map(h => ({ ...h, id: p.id }))).sort((a, b) => b.time.localeCompare(a.time));
    const periodParcels = scoped.filter(p => new Date(p.history[0]?.time || 0).getTime() >= Date.now() - period * 86400000);
    const delivered = periodParcels.filter(p => p.status === 'Delivered').length;
    function update(next: Parcel[]) { setParcels(next); try {
        localStorage.setItem('routeiq-parcels-v1', JSON.stringify(next));
    }
    catch {
        setNotice('Saved for this session. Browser storage is unavailable.');
    } }
    function save(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();
        const form = new FormData(event.currentTarget);
        const old = modal && modal !== 'new' ? modal : undefined;
        const status = (form.get('status') || 'Created') as Status;
        const parcel: Parcel = { id: old?.id || `RIQ-${crypto.randomUUID().slice(0, 8).toUpperCase()}`, recipient: String(form.get('recipient')).trim(), address: String(form.get('address')).trim(), city: String(form.get('city')).trim(), weight: Number(form.get('weight')), deadline: String(form.get('deadline')), status, driver: old?.driver || 'Awaiting dispatch', history: [...(old?.history || []), ...(!old || old.status !== status ? [{ status, time: new Date().toISOString(), description: old ? `Status changed to ${status}. Tracking ID retained.` : 'Parcel registered. Awaiting dispatch assignment.' }] : [])] };
        if (!parcel.recipient || !parcel.address || !parcel.city) {
            setNotice('Enter a recipient and complete delivery address.');
            return;
        }
        update(old ? parcels.map(p => p.id === old.id ? parcel : p) : [parcel, ...parcels]);
        setSelectedId(parcel.id);
        setModal(null);
        setNotice(old ? 'Parcel updated. Tracking history preserved.' : 'Parcel created successfully.');
    }
    return <div className="dashboard-shell">
  <aside className="dashboard-sidebar sidebar"><a className="brand" href="#" onClick={() => setPage('My Orders')}><span className="brand-icon"><Icon name="box" size={30}/></span><span>Route<span className="brand-accent">IQ</span></span></a><div className="workspace-label">CUSTOMER WORKSPACE</div><nav aria-label="Main navigation">{[['My Orders', 'home'], ['Parcel Management', 'box'], ['Analytics', 'chart']].map(([label, icon]) => <button key={label} className={`nav-item ${page === label ? 'active' : ''}`} onClick={() => setPage(label)}><Icon name={icon}/><span>{label}</span>{page === label && <span className="nav-dot"/>}</button>)}</nav><div className="sidebar-bottom"><div className="support-box"><span className="live-dot"/> Always moving forward<p>Your deliveries, connected.</p></div><div className="sidebar-user"><div className="avatar">NK</div><div><strong>Nitheesh Kumar</strong><small>Customer · Demo account</small></div></div></div></aside>
  <main className="dashboard-main"><header className="page-header"><div><div className="eyebrow">YOUR DELIVERY COMMAND CENTER</div><h1>{page}</h1><p>{page === 'Parcel Management' ? 'Create parcels and keep delivery details up to date.' : page === 'Analytics' ? 'A closer look at your delivery performance.' : 'Track and manage your deliveries, all in one place.'}</p></div><div className="header-actions"><button className="notification-button" aria-label="View recent updates" onClick={() => { setExpanded(!expanded); document.getElementById('recent-updates')?.scrollIntoView({ behavior: 'smooth' }); }}><Icon name="bell"/><span className="notification-dot"/></button><span className="header-divider"/><div className="avatar">NK</div><span className="header-name">Nitheesh Kumar<small>Customer account</small></span></div></header>
  <div className="demo-banner"><span><span className="live-dot"/> Interactive demo <span className="banner-detail">· Sample deliveries stored in this browser</span></span><button onClick={() => setModal('new')}>+ Create parcel</button></div>
  {notice && <div className="notice" role="status">{notice}<button aria-label="Dismiss message" onClick={() => setNotice('')}>×</button></div>}
  <section className="stats-grid" aria-label="Order overview">{[['Total Orders', scoped.length, 'box', 'blue', 'All your shipments'], ['In Transit', scoped.filter(p => p.status === 'In transit').length, 'truck', 'blue', 'On the way to you'], ['Delivered', scoped.filter(p => p.status === 'Delivered').length, 'check', 'green', 'Safely at their destination'], ['Delayed', scoped.filter(p => p.status === 'Delayed').length, 'clock', 'orange', 'Keeping an eye on these']].map(([label, count, icon, color, hint]) => <article className="content-card stat" key={label}><div className={`stat-icon ${color}`}><Icon name={String(icon)} size={29}/></div><div><span className="stat-label">{label}</span><strong>{count}</strong><small>{hint}</small></div></article>)}</section>
  {page !== 'Analytics' && <div className="orders-grid"><section className="content-card orders-card"><div className="card-header"><h2><Icon name="box"/>{page === 'Parcel Management' ? 'All Parcels' : 'Your Orders'}<span className="count-chip">{visible.length}</span></h2><div className="table-controls"><label className="search-control"><Icon name="search" size={16}/><input aria-label="Search parcels" placeholder="Search ID, name, city…" value={query} onChange={e => setQuery(e.target.value)}/></label><select aria-label="Filter by parcel status" value={filter} onChange={e => setFilter(e.target.value)}><option>All status</option>{statuses.map(s => <option key={s}>{s}</option>)}</select></div></div><div className="table-scroll"><table><thead><tr><th>SHIPMENT / RECIPIENT</th><th>DESTINATION</th><th>STATUS</th><th><span className="sr-only">Actions</span></th></tr></thead><tbody>{visible.map(p => <tr className={p.id === selectedId ? 'selected-row' : ''} key={p.id}><td><button className="order-link" onClick={() => setSelectedId(p.id)}>{p.id}</button><span className="cell-secondary">{p.recipient}</span></td><td>{p.city}<span className="cell-secondary">{p.weight} kg · Due {new Date(`${p.deadline}T12:00:00`).toLocaleDateString('en-IN', { day: 'numeric', month: 'short' })}</span></td><td><span className={`parcel-status ${p.status.toLowerCase().replace(' ', '-')}`}><span />{p.status}</span></td><td>{page === 'Parcel Management' ? <button className="text-button" onClick={() => setModal(p)}>Edit</button> : <button className="row-arrow" aria-label={`Track ${p.id}`} onClick={() => setSelectedId(p.id)}><Icon name="arrow" size={16}/></button>}</td></tr>)}</tbody></table>{!visible.length && <div className="empty-state"><Icon name="box" size={42}/><h3>No parcels found</h3><p>{parcels.length ? 'Try another search or status filter.' : 'Create your first parcel to get started.'}</p><button className="text-button" onClick={() => { setQuery(''); setFilter('All status'); }}>Clear filters</button></div>}</div><div className="table-footer">Showing {visible.length} of {scoped.length} parcels<span><span className="live-dot"/> Updated locally</span></div></section>
  <section className="content-card tracking-card"><div className="card-header"><h2><Icon name="pin"/>Shipment Tracking</h2><span className="tiny-label">DEMO</span></div>{selected ? <><div className="tracking-map"><svg className="map-art" viewBox="0 0 500 160" preserveAspectRatio="xMidYMid slice" aria-hidden="true"><defs><pattern id="streets" width="85" height="65" patternTransform="rotate(-28)" patternUnits="userSpaceOnUse"><rect width="85" height="65" fill="#eef3fb"/><path d="M0 0h85 M0 0v65 M35 0v65" stroke="white" strokeWidth="9"/></pattern></defs><rect width="500" height="160" fill="url(#streets)"/><path d="M50 125C110 130 120 55 200 75S300 120 355 40" fill="none" stroke="#bed5fd" strokeWidth="16"/><path d="M50 125C110 130 120 55 200 75S300 120 355 40" fill="none" stroke="#1769e8" strokeWidth="3" strokeDasharray="6 5"/><circle cx="50" cy="125" r="7" fill="white" stroke="#1769e8" strokeWidth="4"/><circle cx="355" cy="40" r="14" fill="#1769e8" stroke="white" strokeWidth="5"/></svg><span className="map-caption"><Icon name="pin" size={13}/>{selected.city} · Illustrative route</span></div><div className="tracking-content"><div className="tracking-heading"><div><small>TRACKING NUMBER</small><strong>{selected.id}</strong></div><span className={`parcel-status ${selected.status.toLowerCase().replace(' ', '-')}`}>{selected.status}</span></div><p className="address-line">{selected.recipient} · {selected.address}, {selected.city}</p><div className="tracking-meta"><span>Assigned driver<strong>{selected.driver}</strong></span><span>Delivery deadline<strong>{selected.deadline}</strong></span></div><ol className="timeline">{[...selected.history].reverse().map((h, i) => <li key={`${h.time}-${i}`} className={i === 0 ? 'current' : ''}><span className="timeline-dot"/><div><strong>{h.status}</strong><time>{formatTime(h.time)}</time><p>{h.description}</p></div></li>)}</ol></div></> : <div className="empty-state"><Icon name="pin" size={40}/><p>Select a parcel to view its tracking history.</p></div>}</section></div>}
  <div className={`bottom-grid ${page === 'Analytics' ? 'analytics-page' : ''}`}><section className="content-card" id="recent-updates"><div className="card-header"><h2><Icon name="bell"/>Recent Updates</h2><button className="text-button" onClick={() => setExpanded(!expanded)}>{expanded ? 'Show less' : 'View all'} &rarr;</button></div><div className="updates">{events.slice(0, expanded ? events.length : 3).map((e, i) => <div className="update" key={`${e.id}-${e.time}-${i}`}><span className={`update-icon ${e.status === 'Delayed' ? 'orange' : 'blue'}`}><Icon name={e.status === 'Delayed' ? 'clock' : 'box'} size={17}/></span><div><strong>{e.status === 'Delayed' ? 'Delivery update' : e.status === 'Delivered' ? 'Delivered successfully' : 'Shipment update'}</strong><p>{e.id} · {e.description}</p><time>{formatTime(e.time)}</time></div></div>)}{!events.length && <div className="empty-state">Your parcel updates will appear here.</div>}</div></section><section className="content-card"><div className="card-header"><h2><Icon name="chart"/>Delivery Analytics</h2><div className="period-controls">{[30, 90, 365].map(n => <button key={n} className={period === n ? 'chosen' : ''} onClick={() => setPeriod(n)}>{n === 365 ? '1 Year' : `${n} Days`}</button>)}</div></div><div className="analytics-content"><div className="analytics-summary"><strong>{periodParcels.length ? Math.round(delivered / periodParcels.length * 100) : 0}<span>%</span></strong><p>Delivered share<small>of parcels created in this period</small></p></div><div className="bar-chart" role="img" aria-label={`Parcel status counts over ${period} days: ${statuses.map(s => `${s}: ${periodParcels.filter(p => p.status === s).length}`).join(', ')}`}>{statuses.map(s => { const count = periodParcels.filter(p => p.status === s).length; return <div className="bar-column" key={s}><span>{count}</span><div className={`chart-bar ${s === 'Delivered' ? 'green-bar' : s === 'Delayed' ? 'orange-bar' : ''}`} style={{ height: `${Math.max(3, count / Math.max(1, periodParcels.length) * 90)}px` }}/><small>{s}</small></div>; })}</div></div></section></div><footer className="page-footer"><span>RouteIQ <span> / </span> Every parcel. Every mile.</span><span>Parcel & Customer Management</span></footer></main>
  {modal && <div className="modal-backdrop" onClick={e => { if (e.target === e.currentTarget)
        setModal(null); }} onKeyDown={e => { if (e.key === 'Escape')
        setModal(null); }}><section role="dialog" aria-modal="true" aria-labelledby="parcel-form-title" className="parcel-modal"><div className="card-header"><h2 id="parcel-form-title">{modal === 'new' ? 'Create a parcel' : 'Edit parcel'}</h2><button className="close-button" aria-label="Close dialog" onClick={() => setModal(null)}>×</button></div><form onSubmit={save}><p className="form-note">{modal === 'new' ? 'A unique tracking ID is generated when you save.' : `${modal.id} · Tracking history is always retained.`}</p><label>Recipient name<input autoFocus required maxLength={100} name="recipient" defaultValue={modal === 'new' ? '' : modal.recipient}/></label><label>Delivery address<textarea required maxLength={300} name="address" defaultValue={modal === 'new' ? '' : modal.address}/></label><div className="form-grid"><label>City<input required name="city" maxLength={80} defaultValue={modal === 'new' ? '' : modal.city}/></label><label>Weight (kg)<input type="number" required name="weight" min="0.1" max="1000" step="0.1" defaultValue={modal === 'new' ? 1 : modal.weight}/></label><label>Delivery deadline<input required type="date" name="deadline" defaultValue={modal === 'new' ? new Date().toISOString().slice(0, 10) : modal.deadline}/></label>{modal !== 'new' && <label>Status<select name="status" defaultValue={modal.status}>{statuses.map(s => <option key={s}>{s}</option>)}</select></label>}</div><p className="form-note">Demo management controls. Production permissions must be enforced by the backend.</p><div className="form-actions"><button type="button" className="button button-secondary" onClick={() => setModal(null)}>Cancel</button><button className="button button-primary">{modal === 'new' ? 'Create parcel' : 'Save changes'}</button></div></form></section></div>}
 </div>;
}
