import { useEffect, useRef, useState } from 'react'
import {
  LayoutDashboard, CalendarDays, PawPrint, Users, Stethoscope, MessagesSquare, ShieldCheck, Settings,
  Search, LogOut, Lock, Moon, Sun, Languages, ChevronRight, CornerDownLeft,
} from 'lucide-react'
import { cmd, salvarPreferencia } from '../api'
import { useApp, ir } from '../contexto'
import { useIdioma } from '../i18n'
import { Avatar, Pet, Perfil, useAvisos } from './ui'

const NAV = [
  { id: 'painel', icone: LayoutDashboard },
  { id: 'agenda', icone: CalendarDays },
  { id: 'pacientes', icone: PawPrint },
  { id: 'tutores', icone: Users },
  { id: 'veterinarios', icone: Stethoscope },
  { id: 'equipe', icone: MessagesSquare },
]

export default function Layout({ rota, children }) {
  const { t } = useIdioma()
  const { usuario, naoLidas, setNaoLidas, setSessao, pode, online } = useApp()
  const { confirmar } = useAvisos()
  const [paleta, setPaleta] = useState(false)

  useEffect(() => {
    const f = (e) => {
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') { e.preventDefault(); setPaleta(true) }
    }
    window.addEventListener('keydown', f)
    return () => window.removeEventListener('keydown', f)
  }, [])

  useEffect(() => { if (rota === 'equipe') setNaoLidas(0) }, [rota, setNaoLidas])

  const sair = async () => {
    if (!(await confirmar({ titulo: t('sair.titulo'), texto: t('sair.texto'), confirmar: t('sair.confirmar') }))) return
    await cmd('sessao.logout').catch(() => {})
    setSessao(null)
    location.hash = ''
  }

  const itens = [...NAV]
  if (pode('ADMIN')) itens.push({ id: 'usuarios', icone: ShieldCheck })

  return (
    <div className="app">
      <aside className="sidebar">
        <div className="brand">
          <div className="brand-logo">🐾</div>
          <div>
            <div className="brand-nome">VetCore</div>
            <div className="brand-sub">{t('app.subtitulo')}</div>
          </div>
        </div>

        <button className="btn btn-bloco" style={{ justifyContent: 'flex-start', color: 'var(--muted)', marginBottom: 8 }} onClick={() => setPaleta(true)}>
          <Search size={16} /> <span className="grow" style={{ textAlign: 'left' }}>{t('busca.placeholder')}</span> <span className="kbd">Ctrl K</span>
        </button>

        <div className="nav-titulo">{t('nav.secao.clinica')}</div>
        {itens.map(({ id, icone: Icone }) => (
          <button key={id} className={`nav-item ${rota === id ? 'ativo' : ''}`} onClick={() => ir(id)}>
            <Icone size={18} /> {t('nav.' + id)}
            {id === 'equipe' && naoLidas > 0 && <span className="contador">{naoLidas}</span>}
          </button>
        ))}

        <div className="nav-titulo">{t('nav.secao.sistema')}</div>
        <button className={`nav-item ${rota === 'configuracoes' ? 'ativo' : ''}`} onClick={() => ir('configuracoes')}>
          <Settings size={18} /> {t('nav.configuracoes')}
        </button>

        <div className="sidebar-rodape">
          <div className="small muted" style={{ padding: '0 6px 8px' }}>
            <span style={{ color: 'var(--green)' }}>●</span> {t('online.contagem', online.length)}
          </div>
          <div className="cartao-usuario">
            <Avatar nome={usuario.nome} online />
            <div className="grow" style={{ minWidth: 0 }}>
              <div className="bold ellipsis">{usuario.nome}</div>
              <Perfil perfil={usuario.perfil} />
            </div>
            <button className="btn btn-fantasma btn-icone btn-pequeno" title={t('sair.titulo')} onClick={sair}><LogOut size={16} /></button>
          </div>
        </div>
      </aside>

      <div className="principal">
        <Topbar rota={rota} />
        <main className="conteudo">{children}</main>
      </div>
      {paleta && <Paleta aoFechar={() => setPaleta(false)} />}
    </div>
  )
}

function Topbar({ rota }) {
  const { t, codigo, setIdioma, dataLonga } = useIdioma()
  const { conexao, online } = useApp()
  const [menuIdioma, setMenuIdioma] = useState(false)
  const tema = document.documentElement.dataset.tema
  const trocarTema = () => {
    const novo = tema === 'claro' ? 'escuro' : 'claro'
    document.documentElement.dataset.tema = novo
    salvarPreferencia({ tema: novo })
    window.dispatchEvent(new Event('vetcore-tema'))
  }
  const [, forcar] = useState(0)
  useEffect(() => {
    const f = () => forcar((n) => n + 1)
    window.addEventListener('vetcore-tema', f)
    return () => window.removeEventListener('vetcore-tema', f)
  }, [])

  return (
    <header className="topbar">
      <div>
        <h1>{t('nav.' + rota)}</h1>
        <div className="tiny muted">{dataLonga(new Date())}</div>
      </div>
      <div className="right row" style={{ gap: 8 }}>
        <div className="row" style={{ gap: 0, marginRight: 6 }}>
          {online.slice(0, 4).map((u, i) => (
            <div key={u.id} style={{ marginLeft: i ? -8 : 0, border: '2px solid var(--bg)', borderRadius: '50%' }} title={u.nome}>
              <Avatar nome={u.nome} tamanho="pequeno" />
            </div>
          ))}
        </div>
        <span className="badge b-verde" title={conexao?.cifra}>
          <Lock size={11} style={{ marginLeft: -2 }} /> {t('topo.seguro')}
        </span>
        <div style={{ position: 'relative' }}>
          <button className="btn btn-fantasma btn-icone" title={t('config.idioma')} onClick={() => setMenuIdioma((v) => !v)}><Languages size={18} /></button>
          {menuIdioma && (
            <div className="card" style={{ position: 'absolute', right: 0, top: 44, padding: 6, width: 190, zIndex: 50 }} onMouseLeave={() => setMenuIdioma(false)}>
              {(conexao?.idiomas || []).map((i) => (
                <button key={i.codigo} className={`nav-item ${i.codigo === codigo ? 'ativo' : ''}`} onClick={() => { setIdioma(i.codigo); setMenuIdioma(false) }}>
                  <span className="mono tiny muted" style={{ width: 38 }}>{i.codigo}</span> {i.nome}
                </button>
              ))}
            </div>
          )}
        </div>
        <button className="btn btn-fantasma btn-icone" title={t('config.tema')} onClick={trocarTema}>
          {tema === 'claro' ? <Moon size={18} /> : <Sun size={18} />}
        </button>
      </div>
    </header>
  )
}

/** Paleta de comandos (Ctrl+K): busca pacientes e tutores e navega pelo sistema. */
function Paleta({ aoFechar }) {
  const { t } = useIdioma()
  const [q, setQ] = useState('')
  const [res, setRes] = useState([])
  const [ativo, setAtivo] = useState(0)
  const ref = useRef(null)

  useEffect(() => { ref.current?.focus() }, [])
  useEffect(() => {
    const paginas = ['painel', 'agenda', 'pacientes', 'tutores', 'veterinarios', 'equipe', 'configuracoes']
      .filter((p) => t('nav.' + p).toLowerCase().includes(q.toLowerCase()))
      .map((p) => ({ tipo: 'pagina', id: p, titulo: t('nav.' + p) }))
    if (q.trim().length < 2) { setRes(paginas); setAtivo(0); return }
    const timer = setTimeout(async () => {
      const [animais, tutores] = await Promise.all([
        cmd('animais.listar', { busca: q }).catch(() => []),
        cmd('tutores.listar', { busca: q }).catch(() => []),
      ])
      setRes([
        ...paginas,
        ...animais.slice(0, 6).map((a) => ({ tipo: 'animal', id: a.id, titulo: a.nome, sub: `${a.raca || a.especie} · ${a.tutorNome}`, especie: a.especie })),
        ...tutores.slice(0, 5).map((x) => ({ tipo: 'tutor', id: x.id, titulo: x.nome, sub: `${x.cpf} · ${x.telefone || ''}` })),
      ])
      setAtivo(0)
    }, 180)
    return () => clearTimeout(timer)
  }, [q, t])

  const abrir = (r) => {
    if (!r) return
    if (r.tipo === 'pagina') ir(r.id)
    if (r.tipo === 'animal') ir('pacientes/' + r.id)
    if (r.tipo === 'tutor') { sessionStorage.setItem('abrirTutor', r.id); ir('tutores'); window.dispatchEvent(new Event('vetcore-abrir-tutor')) }
    aoFechar()
  }

  return (
    <div className="overlay" onMouseDown={(e) => e.target === e.currentTarget && aoFechar()}>
      <div className="modal paleta">
        <div className="input-icone" style={{ padding: 12, borderBottom: '1px solid var(--border)' }}>
          <Search size={18} style={{ left: 26 }} />
          <input
            ref={ref} className="input" style={{ border: 0, boxShadow: 'none', background: 'transparent', fontSize: 16 }}
            placeholder={t('busca.placeholderLongo')} value={q} onChange={(e) => setQ(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === 'Escape') aoFechar()
              if (e.key === 'ArrowDown') { e.preventDefault(); setAtivo((a) => Math.min(a + 1, res.length - 1)) }
              if (e.key === 'ArrowUp') { e.preventDefault(); setAtivo((a) => Math.max(a - 1, 0)) }
              if (e.key === 'Enter') abrir(res[ativo])
            }}
          />
        </div>
        <div style={{ padding: 8, maxHeight: 420, overflowY: 'auto' }}>
          {res.length === 0 && <div className="muted small center" style={{ padding: 24 }}>{t('busca.nada')}</div>}
          {res.map((r, i) => (
            <div key={r.tipo + r.id} className={`paleta-item ${i === ativo ? 'ativo' : ''}`} onMouseEnter={() => setAtivo(i)} onClick={() => abrir(r)}>
              {r.tipo === 'animal' ? <Pet especie={r.especie} nome={r.titulo} /> : r.tipo === 'tutor' ? <Avatar nome={r.titulo} /> : <div className="pet" style={{ background: 'var(--surface-3)', width: 36, height: 36, fontSize: 16 }}><ChevronRight size={16} /></div>}
              <div className="grow">
                <div className="bold">{r.titulo}</div>
                <div className="tiny muted">{r.sub || t('busca.tipo.' + r.tipo)}</div>
              </div>
              {i === ativo && <CornerDownLeft size={15} className="muted" />}
            </div>
          ))}
        </div>
      </div>
    </div>
  )
}
