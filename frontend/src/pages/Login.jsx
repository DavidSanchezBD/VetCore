import { useState } from 'react'
import { Eye, EyeOff, KeyRound, Loader2, Lock, LogIn, Server, ShieldCheck, User, Wifi, WifiOff, Languages, MessagesSquare, CalendarCheck, Moon, Sun } from 'lucide-react'
import { cmd, conectar, salvarPreferencia } from '../api'
import { useApp } from '../contexto'
import { useIdioma } from '../i18n'
import { Campo } from '../components/ui'

export default function Login({ tema, setTema }) {
  const { t, erro, codigo, setIdioma } = useIdioma()
  const { conexao, setConexao, setSessao } = useApp()
  const [login, setLogin] = useState('')
  const [senha, setSenha] = useState('')
  const [ver, setVer] = useState(false)
  const [caps, setCaps] = useState(false)
  const [msg, setMsg] = useState('')
  const [enviando, setEnviando] = useState(false)
  const [host, setHost] = useState(conexao?.host || 'localhost')
  const [porta, setPorta] = useState(conexao?.porta || 5050)
  const [conectando, setConectando] = useState(false)
  const conectado = conexao?.conectado

  const entrar = async (e) => {
    e.preventDefault()
    if (!login || !senha) return setMsg(t('login.preencha'))
    setEnviando(true)
    setMsg('')
    try {
      const s = await cmd('sessao.login', { login, senha })
      setSenha('')
      setSessao(s)
    } catch (ex) {
      setMsg(erro(ex))
      setSenha('')
    } finally {
      setEnviando(false)
    }
  }

  const fazerConexao = async (e) => {
    e?.preventDefault()
    setConectando(true)
    setMsg('')
    try {
      setConexao(await conectar(host, porta))
    } catch (ex) {
      setMsg(erro(ex))
    } finally {
      setConectando(false)
    }
  }

  const verificaCaps = (e) => setCaps(e.getModifierState && e.getModifierState('CapsLock'))
  const trocarTema = () => {
    const n = tema === 'claro' ? 'escuro' : 'claro'
    setTema(n)
    salvarPreferencia({ tema: n })
  }

  return (
    <div className="login">
      <section className="login-arte">
        <div className="patas">
          {Array.from({ length: 36 }).map((_, i) => (
            <span key={i} style={{ position: 'absolute', left: `${(i * 37) % 100}%`, top: `${(i * 53) % 100}%`, transform: `rotate(${(i * 47) % 360}deg)` }}>🐾</span>
          ))}
        </div>
        <div className="row" style={{ gap: 12, position: 'relative' }}>
          <div className="brand-logo" style={{ width: 46, height: 46, fontSize: 24 }}>🐾</div>
          <div>
            <div style={{ fontWeight: 800, fontSize: 21, color: '#fff' }}>VetCore</div>
            <div style={{ fontSize: 12.5, color: '#7982a9' }}>{t('app.subtitulo')}</div>
          </div>
        </div>
        <div style={{ position: 'relative' }}>
          <h1 dangerouslySetInnerHTML={{ __html: t('login.slogan').replace(/\*(.+?)\*/g, '<span>$1</span>') }} />
          <p style={{ maxWidth: 460, fontSize: 15.5, color: '#a9b1d6', margin: '0 0 32px' }}>{t('login.descricao')}</p>
          <div className="login-recursos">
            <div className="login-recurso"><div><CalendarCheck size={19} /></div><span>{t('login.recurso1')}</span></div>
            <div className="login-recurso"><div><MessagesSquare size={19} /></div><span>{t('login.recurso2')}</span></div>
            <div className="login-recurso"><div><ShieldCheck size={19} /></div><span>{t('login.recurso3')}</span></div>
          </div>
        </div>
        <div style={{ fontSize: 12, color: '#565f89', position: 'relative' }}>ECM251 · Instituto Mauá de Tecnologia · 2026</div>
      </section>

      <section className="login-form-lado">
        <div className="login-form">
          <div className="row" style={{ marginBottom: 28 }}>
            <span className={`conexao-pill ${conectado ? 'b-verde' : 'b-vermelho'}`}>
              {conectado ? <Wifi size={14} /> : <WifiOff size={14} />}
              {conectado ? t('login.conectadoEm', `${conexao.host}:${conexao.porta}`) : t('login.desconectado')}
            </span>
            <div className="right row" style={{ gap: 4 }}>
              <div className="input-icone" style={{ width: 150 }}>
                <Languages size={15} />
                <select className="select" style={{ height: 34, paddingLeft: 34, fontSize: 13 }} value={codigo} onChange={(e) => setIdioma(e.target.value)} aria-label={t('config.idioma')}>
                  {(conexao?.idiomas || []).map((i) => <option key={i.codigo} value={i.codigo}>{i.nome}</option>)}
                </select>
              </div>
              <button className="btn btn-fantasma btn-icone btn-pequeno" onClick={trocarTema} title={t('config.tema')}>
                {tema === 'claro' ? <Moon size={16} /> : <Sun size={16} />}
              </button>
            </div>
          </div>

          <h2>{t('login.titulo')}</h2>
          <p className="muted" style={{ margin: '0 0 26px' }}>{t('login.subtitulo')}</p>

          {!conectado ? (
            <form className="formulario" onSubmit={fazerConexao}>
              <div className="banner alerta" style={{ marginBottom: 0 }}><Server size={18} /> {t('login.precisaConectar')}</div>
              <div className="row" style={{ alignItems: 'flex-end' }}>
                <Campo rotulo={t('login.servidor')} className="grow">
                  <input className="input" value={host} onChange={(e) => setHost(e.target.value)} />
                </Campo>
                <Campo rotulo={t('login.porta')}>
                  <input className="input tnum" style={{ width: 96 }} value={porta} onChange={(e) => setPorta(e.target.value.replace(/\D/g, ''))} />
                </Campo>
              </div>
              {msg && <div className="small" style={{ color: 'var(--red)' }}>{msg}</div>}
              <button className="btn btn-primario btn-bloco" style={{ height: 44 }} disabled={conectando}>
                {conectando ? <Loader2 className="girar" size={18} /> : <Wifi size={18} />} {t('login.conectar')}
              </button>
            </form>
          ) : (
            <form className="formulario" onSubmit={entrar}>
              <Campo rotulo={t('login.usuario')}>
                <div className="input-icone">
                  <User size={17} />
                  <input className="input" style={{ height: 44 }} autoFocus autoComplete="username" value={login} onChange={(e) => setLogin(e.target.value)} placeholder={t('login.usuarioPlaceholder')} />
                </div>
              </Campo>
              <Campo rotulo={t('login.senha')}>
                <div className="input-icone">
                  <KeyRound size={17} />
                  <input
                    className="input" style={{ height: 44, paddingRight: 44 }} type={ver ? 'text' : 'password'} autoComplete="current-password"
                    value={senha} onChange={(e) => setSenha(e.target.value)} onKeyUp={verificaCaps} onKeyDown={verificaCaps} placeholder="••••••••"
                  />
                  <button type="button" className="btn btn-fantasma btn-icone btn-pequeno acao-direita" onClick={() => setVer((v) => !v)} title={t(ver ? 'login.ocultar' : 'login.mostrar')}>
                    {ver ? <EyeOff size={16} /> : <Eye size={16} />}
                  </button>
                </div>
              </Campo>
              {caps && <div className="capslock"><Lock size={14} /> {t('login.capslock')}</div>}
              {msg && <div className="banner alerta" style={{ margin: 0, color: 'var(--red)', background: 'var(--red-soft)', borderColor: 'transparent' }}>{msg}</div>}
              <button className="btn btn-primario btn-bloco" style={{ height: 46, fontSize: 15, marginTop: 4 }} disabled={enviando}>
                {enviando ? <Loader2 className="girar" size={18} /> : <LogIn size={18} />} {t('login.entrar')}
              </button>
              <div className="tiny muted center" style={{ marginTop: 6, lineHeight: 1.6 }}>
                <Lock size={11} /> {t('login.seguranca')}<br />
                <span className="mono" title={conexao.cifra}>{t('login.chave')} {conexao.impressaoDigital}</span>
              </div>
            </form>
          )}
        </div>
      </section>
    </div>
  )
}
