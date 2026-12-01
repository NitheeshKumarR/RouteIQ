import React from 'react'

export const TrackingBarcode: React.FC<{ value: string }> = ({ value }) => {
  // Deterministic visual bar pattern derived from trackingNumber characters
  const bars: { x: number; w: number }[] = []
  let x = 8
  for (let i = 0; i < value.length; i++) {
    const code = value.charCodeAt(i)
    const w1 = (code % 3) + 1.5
    const g1 = ((code >> 2) % 2) + 1.5
    const w2 = ((code >> 4) % 2) + 1
    bars.push({ x, w: w1 })
    x += w1 + g1
    bars.push({ x, w: w2 })
    x += w2 + 2
  }
  const width = Math.max(180, x + 8)

  return (
    <div style={{ display: 'inline-flex', flexDirection: 'column', alignItems: 'center', padding: '8px 12px', background: '#fff', border: '1px solid #E2E8F0', borderRadius: 8 }}>
      <svg width={width} height={42} viewBox={`0 0 ${width} 42`} role="img" aria-label={`Barcode for ${value}`}>
        {bars.map((b, idx) => (
          <rect key={idx} x={b.x} y={4} width={b.w} height={28} fill="#0F172A" />
        ))}
      </svg>
      <span style={{ fontSize: '11px', fontFamily: 'monospace', fontWeight: 700, letterSpacing: '0.08em', color: '#0F172A' }}>
        {value}
      </span>
    </div>
  )
}
