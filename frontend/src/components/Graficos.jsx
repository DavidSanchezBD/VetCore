// Graficos simples em SVG (sem biblioteca): barras, area e rosca.
import { useState } from 'react'

export function Barras({ dados, rotulo, destaque = 0, altura = 180 }) {
  const [hover, setHover] = useState(null)
  const max = Math.max(1, ...dados.map((d) => d.valor))
  const passo = Math.ceil(max / 4)
  const topo = passo * 4
  return (
    <div style={{ position: 'relative' }}>
      <svg viewBox={`0 0 ${dados.length * 60 + 30} ${altura + 30}`} width="100%" height={altura + 30} preserveAspectRatio="none" role="img">
        {[0, 1, 2, 3, 4].map((i) => {
          const y = 8 + (altura - 8) * (1 - i / 4)
          return (
            <g key={i}>
              <line x1="26" x2="100%" y1={y} y2={y} stroke="var(--border)" strokeDasharray={i ? '3 4' : ''} />
              <text x="18" y={y + 4} fontSize="10.5" fill="var(--muted)" textAnchor="end">{passo * i}</text>
            </g>
          )
        })}
        {dados.map((d, i) => {
          const h = ((altura - 8) * d.valor) / topo
          const x = 38 + i * 60
          return (
            <g key={i} onMouseEnter={() => setHover(i)} onMouseLeave={() => setHover(null)} style={{ cursor: 'default' }}>
              <rect x={x - 6} y={0} width={44} height={altura} fill="transparent" />
              <rect
                x={x} y={altura - h} width={32} height={Math.max(h, 2)} rx={7}
                fill={i === destaque ? 'url(#gradBarra)' : 'var(--accent)'} opacity={i === destaque || hover === i ? 1 : 0.38}
                style={{ transition: 'opacity .15s' }}
              />
              <text x={x + 16} y={altura + 20} fontSize="11" fill={i === destaque ? 'var(--text)' : 'var(--muted)'} textAnchor="middle" fontWeight={i === destaque ? 700 : 500}>
                {d.rotulo}
              </text>
            </g>
          )
        })}
        <defs>
          <linearGradient id="gradBarra" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0" stopColor="var(--accent-2)" />
            <stop offset="1" stopColor="var(--accent)" />
          </linearGradient>
        </defs>
      </svg>
      {hover !== null && (
        <div className="card small" style={{ position: 'absolute', top: 0, left: `calc(${((38 + hover * 60) / (dados.length * 60 + 30)) * 100}% - 20px)`, padding: '6px 10px', pointerEvents: 'none' }}>
          <b>{dados[hover].valor}</b> {rotulo}
        </div>
      )}
    </div>
  )
}

export function Area({ dados, altura = 170 }) {
  const max = Math.max(1, ...dados.map((d) => d.valor))
  const L = 300
  const pts = dados.map((d, i) => [10 + (i * (L - 20)) / Math.max(1, dados.length - 1), 10 + (altura - 30) * (1 - d.valor / max)])
  const linha = pts.map((p, i) => (i ? 'L' : 'M') + p[0].toFixed(1) + ' ' + p[1].toFixed(1)).join(' ')
  const area = `${linha} L ${pts[pts.length - 1][0]} ${altura - 20} L ${pts[0][0]} ${altura - 20} Z`
  return (
    <svg viewBox={`0 0 ${L} ${altura}`} width="100%" height={altura} preserveAspectRatio="none">
      <defs>
        <linearGradient id="gradArea" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="var(--accent-2)" stopOpacity="0.45" />
          <stop offset="1" stopColor="var(--accent-2)" stopOpacity="0" />
        </linearGradient>
      </defs>
      <path d={area} fill="url(#gradArea)" />
      <path d={linha} fill="none" stroke="var(--accent-2)" strokeWidth="2.5" strokeLinejoin="round" strokeLinecap="round" vectorEffect="non-scaling-stroke" />
      {pts.map((p, i) => (
        <g key={i}>
          <circle cx={p[0]} cy={p[1]} r="4" fill="var(--surface)" stroke="var(--accent-2)" strokeWidth="2" vectorEffect="non-scaling-stroke" />
          <text x={p[0]} y={p[1] - 9} fontSize="10" textAnchor="middle" fill="var(--text-2)" fontWeight="600">{dados[i].valor}</text>
          <text x={p[0]} y={altura - 4} fontSize="10" textAnchor="middle" fill="var(--muted)">{dados[i].rotulo}</text>
        </g>
      ))}
    </svg>
  )
}

const CORES = ['#7aa2f7', '#bb9af7', '#7dcfff', '#9ece6a', '#ff9e64', '#f7768e', '#e0af68']

export function Rosca({ dados, centro, legenda }) {
  const total = dados.reduce((s, d) => s + d.valor, 0) || 1
  let acumulado = 0
  const R = 52
  const C = 2 * Math.PI * R
  return (
    <div className="row" style={{ gap: 20, alignItems: 'center' }}>
      <svg viewBox="0 0 140 140" width="140" height="140">
        <circle cx="70" cy="70" r={R} fill="none" stroke="var(--surface-3)" strokeWidth="16" />
        {dados.map((d, i) => {
          const frac = d.valor / total
          const el = (
            <circle
              key={i} cx="70" cy="70" r={R} fill="none" stroke={CORES[i % CORES.length]} strokeWidth="16"
              strokeDasharray={`${Math.max(frac * C - 3, 0)} ${C}`} strokeDashoffset={-acumulado * C}
              transform="rotate(-90 70 70)" strokeLinecap="round"
            />
          )
          acumulado += frac
          return el
        })}
        <text x="70" y="68" textAnchor="middle" fontSize="24" fontWeight="750" fill="var(--text)">{centro}</text>
        <text x="70" y="86" textAnchor="middle" fontSize="10.5" fill="var(--muted)">{legenda}</text>
      </svg>
      <div className="col grow" style={{ gap: 8 }}>
        {dados.map((d, i) => (
          <div key={i} className="row small" style={{ gap: 8 }}>
            <span style={{ width: 10, height: 10, borderRadius: 3, background: CORES[i % CORES.length] }} />
            <span className="grow">{d.rotulo}</span>
            <b className="tnum">{d.valor}</b>
            <span className="muted tnum" style={{ width: 38, textAlign: 'right' }}>{Math.round((d.valor / total) * 100)}%</span>
          </div>
        ))}
      </div>
    </div>
  )
}
