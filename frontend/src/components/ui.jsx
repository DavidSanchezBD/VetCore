import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react'
import { AlertTriangle, CheckCircle2, Info, Loader2, X, XCircle, Megaphone } from 'lucide-react'
import { useIdioma } from '../i18n'

// ------------------------------------------------------------------ utilitarios
const CORES = ['#7aa2f7', '#bb9af7', '#7dcfff', '#9ece6a', '#ff9e64', '#f7768e', '#73daca', '#e0af68', '#2ac3de', '#c0a3ff']
export function corDe(texto = '') {
  let h = 0
  for (const c of String(texto)) h = (h * 31 + c.charCodeAt(0)) >>> 0
  return CORES[h % CORES.length]
}
export function iniciais(nome = '') {
  const p = String(nome).replace(/^(Dra?\.)\s*/i, '').trim().split(/\s+/)
  return ((p[0]?.[0] || '') + (p.length > 1 ? p[p.length - 1][0] : '')).toUpperCase()
}
const EMOJI = { cachorro: '🐶', cão: '🐶', cao: '🐶', gato: '🐱', coelho: '🐰', ave: '🐦', pássaro: '🐦', passaro: '🐦', peixe: '🐟', hamster: '🐹', réptil: '🦎', reptil: '🦎', tartaruga: '🐢', cavalo: '🐴', porquinho: '🐹' }
export const emojiDe = (especie = '') => EMOJI[String(especie).toLowerCase()] || '🐾'
export const ESPECIES = ['Cachorro', 'Gato', 'Coelho', 'Ave', 'Hamster', 'Réptil', 'Peixe', 'Outro']

export function mascaraCpf(v) {
  const d = String(v || '').replace(/\D/g, '').slice(0, 11)
  return d.replace(/(\d{3})(\d)/, '$1.$2').replace(/(\d{3})(\d)/, '$1.$2').replace(/(\d{3})(\d{1,2})$/, '$1-$2')
}
export function mascaraTelefone(v) {
  const d = String(v || '').replace(/\D/g, '').slice(0, 11)
  if (d.length <= 10) return d.replace(/(\d{2})(\d)/, '($1) $2').replace(/(\d{4})(\d)/, '$1-$2')
  return d.replace(/(\d{2})(\d)/, '($1) $2').replace(/(\d{5})(\d)/, '$1-$2')
}
export function cpfValido(cpf) {
  const d = String(cpf || '').replace(/\D/g, '')
  if (d.length !== 11 || /^(\d)\1+$/.test(d)) return false
  const dv = (base) => {
    let soma = 0
    for (let i = 0; i < base.length; i++) soma += Number(base[i]) * (base.length + 1 - i)
    const r = soma % 11
    return r < 2 ? 0 : 11 - r
  }
  const d1 = dv(d.slice(0, 9))
  const d2 = dv(d.slice(0, 9) + d1)
  return d.endsWith(`${d1}${d2}`)
}
export const hojeIso = () => {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}
export const isoDe = (d) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
export const somaDias = (iso, n) => {
  const d = new Date(iso + 'T12:00')
  d.setDate(d.getDate() + n)
  return isoDe(d)
}

// ------------------------------------------------------------------ componentes
export function Avatar({ nome, tamanho = '', online }) {
  return (
    <div className={`avatar ${tamanho}`} style={{ background: corDe(nome) }} title={nome}>
      {iniciais(nome)}
      {online && <span className="online" />}
    </div>
  )
}

export function Pet({ especie, nome, grande }) {
  const cor = corDe(nome || especie)
  return (
    <div className={`pet ${grande ? 'grande' : ''}`} style={{ background: cor + '26' }}>
      {emojiDe(especie)}
    </div>
  )
}

export function StatusConsulta({ status }) {
  const { t } = useIdioma()
  const cls = { agendada: 'b-amarelo', realizada: 'b-verde', cancelada: 'b-vermelho' }[status] || 'b-cinza'
  return <span className={`badge ${cls}`}>{t('status.' + status)}</span>
}

export function Perfil({ perfil }) {
  const { t } = useIdioma()
  const cls = { ADMIN: 'b-roxo', VETERINARIO: 'b-ciano', RECEPCAO: 'b-azul' }[perfil] || 'b-cinza'
  return <span className={`badge sem-ponto ${cls}`}>{t('perfil.' + perfil)}</span>
}

export function Carregando({ texto }) {
  return (
    <div className="carregando">
      <Loader2 className="girar" size={26} />
      {texto && <div className="small" style={{ marginTop: 10 }}>{texto}</div>}
    </div>
  )
}

export function Vazio({ emoji = '🐾', titulo, texto, children }) {
  return (
    <div className="vazio">
      <div className="icone-vazio">{emoji}</div>
      <h4>{titulo}</h4>
      {texto && <div className="small">{texto}</div>}
      {children && <div style={{ marginTop: 16 }}>{children}</div>}
    </div>
  )
}

export function Campo({ rotulo, ajuda, erro, children, className = '' }) {
  return (
    <div className={`campo ${className}`}>
      {rotulo && <label>{rotulo}</label>}
      {children}
      {erro ? <span className="erro-campo">{erro}</span> : ajuda ? <span className="ajuda">{ajuda}</span> : null}
    </div>
  )
}

/** Fecha com Esc e com clique fora. */
export function Modal({ titulo, icone, aoFechar, children, rodape, tamanho = '' }) {
  useEffect(() => {
    const f = (e) => e.key === 'Escape' && aoFechar?.()
    window.addEventListener('keydown', f)
    return () => window.removeEventListener('keydown', f)
  }, [aoFechar])
  return (
    <div className="overlay" onMouseDown={(e) => e.target === e.currentTarget && aoFechar?.()}>
      <div className={`modal ${tamanho}`} role="dialog" aria-modal="true">
        <div className="modal-cab">
          {icone}
          <h3 className="grow">{titulo}</h3>
          <button className="btn btn-fantasma btn-icone btn-pequeno" onClick={aoFechar} aria-label="Fechar"><X size={18} /></button>
        </div>
        <div className="modal-corpo">{children}</div>
        {rodape && <div className="modal-rodape">{rodape}</div>}
      </div>
    </div>
  )
}

export function Gaveta({ aoFechar, children }) {
  useEffect(() => {
    const f = (e) => e.key === 'Escape' && aoFechar?.()
    window.addEventListener('keydown', f)
    return () => window.removeEventListener('keydown', f)
  }, [aoFechar])
  return (
    <>
      <div className="gaveta-overlay" onClick={aoFechar} />
      <aside className="gaveta">{children}</aside>
    </>
  )
}

export function MedidorSenha({ senha }) {
  const { t } = useIdioma()
  let p = 0
  if (senha.length >= 8) p++
  if (senha.length >= 12) p++
  if (/[a-z]/.test(senha) && /[A-Z]/.test(senha)) p++
  if (/\d/.test(senha) && /[^A-Za-z0-9]/.test(senha)) p++
  const cores = ['var(--red)', 'var(--red)', 'var(--orange)', 'var(--yellow)', 'var(--green)']
  return (
    <div className="col" style={{ gap: 6 }}>
      <div className="medidor">
        {[0, 1, 2, 3].map((i) => <span key={i} style={{ background: i < p ? cores[p] : undefined }} />)}
      </div>
      <span className="tiny muted">{t('senha.forca')}: <b style={{ color: cores[p] }}>{t('senha.forca' + p)}</b></span>
    </div>
  )
}

// ------------------------------------------------------------------ toasts e confirmacao
const CtxAvisos = createContext(null)

export function ProvedorAvisos({ children }) {
  const [toasts, setToasts] = useState([])
  const [confirmacao, setConfirmacao] = useState(null)
  const id = useRef(0)

  const toast = useCallback((texto, tipo = 'sucesso', titulo, duracao = 4200) => {
    const n = ++id.current
    setToasts((l) => [...l.slice(-4), { n, texto, tipo, titulo }])
    setTimeout(() => setToasts((l) => l.filter((x) => x.n !== n)), duracao)
  }, [])

  const confirmar = useCallback(
    (opcoes) => new Promise((resolve) => setConfirmacao({ ...opcoes, resolve })),
    [],
  )

  const icones = {
    sucesso: [<CheckCircle2 size={17} />, 'var(--green-soft)', 'var(--green)'],
    erro: [<XCircle size={17} />, 'var(--red-soft)', 'var(--red)'],
    info: [<Info size={17} />, 'var(--accent-soft)', 'var(--accent)'],
    aviso: [<Megaphone size={17} />, 'var(--orange-soft)', 'var(--orange)'],
  }

  return (
    <CtxAvisos.Provider value={{ toast, confirmar }}>
      {children}
      <div className="toasts" aria-live="polite">
        {toasts.map((x) => {
          const [ic, bg, cor] = icones[x.tipo] || icones.info
          return (
            <div key={x.n} className={`toast ${x.tipo}`}>
              <div className="icone-toast" style={{ background: bg, color: cor }}>{ic}</div>
              <div className="grow">
                {x.titulo && <div className="bold" style={{ marginBottom: 2 }}>{x.titulo}</div>}
                <div className="small" style={{ color: 'var(--text-2)' }}>{x.texto}</div>
              </div>
            </div>
          )
        })}
      </div>
      {confirmacao && <DialogoConfirmacao {...confirmacao} fechar={(r) => { confirmacao.resolve(r); setConfirmacao(null) }} />}
    </CtxAvisos.Provider>
  )
}

function DialogoConfirmacao({ titulo, texto, confirmar, perigo, fechar }) {
  const { t } = useIdioma()
  return (
    <Modal
      titulo={titulo}
      aoFechar={() => fechar(false)}
      icone={<div className="icone-toast" style={{ width: 34, height: 34, borderRadius: 10, display: 'grid', placeItems: 'center', background: perigo ? 'var(--red-soft)' : 'var(--accent-soft)', color: perigo ? 'var(--red)' : 'var(--accent)' }}><AlertTriangle size={18} /></div>}
      rodape={
        <>
          <button className="btn" onClick={() => fechar(false)}>{t('comum.cancelar')}</button>
          <button className={`btn ${perigo ? 'btn-perigo' : 'btn-primario'}`} autoFocus onClick={() => fechar(true)}>{confirmar || t('comum.confirmar')}</button>
        </>
      }
    >
      <p style={{ margin: 0, color: 'var(--text-2)' }}>{texto}</p>
    </Modal>
  )
}

export const useAvisos = () => useContext(CtxAvisos)
