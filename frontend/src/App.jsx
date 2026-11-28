import { useEffect, useState } from 'react'
import { Loader2, PlugZap, RefreshCw } from 'lucide-react'
import { estado as lerEstado, conectar } from './api'
import { ProvedorIdioma, useIdioma } from './i18n'
import { ProvedorApp, useApp, useRota } from './contexto'
import { ProvedorAvisos, useAvisos } from './components/ui'
import Layout from './components/Layout'
import Login from './pages/Login'
import Painel from './pages/Painel'
import Agenda from './pages/Agenda'
import Pacientes from './pages/Pacientes'
import Tutores from './pages/Tutores'
import Veterinarios from './pages/Veterinarios'
import Equipe from './pages/Equipe'
import Usuarios from './pages/Usuarios'
import Configuracoes from './pages/Configuracoes'

export default function App() {
  const [inicial, setInicial] = useState(null)
  const [tema, setTema] = useState('escuro')

  useEffect(() => {
    lerEstado()
      .then((e) => { setInicial(e); setTema(e.tema || 'escuro') })
      .catch(() => setInicial({ conectado: false, erro: 'erro.ponte', idiomas: [] }))
  }, [])

  useEffect(() => { document.documentElement.dataset.tema = tema }, [tema])

  if (!inicial) {
    return <div className="carregando" style={{ height: '100vh' }}><Loader2 className="girar" size={30} /></div>
  }
  return (
    <ProvedorIdioma inicial={inicial.idioma}>
      <ProvedorAvisos>
        <ComEventos inicial={inicial} tema={tema} setTema={setTema} />
      </ProvedorAvisos>
    </ProvedorIdioma>
  )
}

/** Liga os eventos do servidor aos toasts (chat, avisos e alteracoes de outros usuarios). */
function ComEventos({ inicial, tema, setTema }) {
  const { toast } = useAvisos()
  const { t } = useIdioma()

  const aoEvento = (ev) => {
    const d = ev.dados || {}
    if (ev.tipo === 'aviso') toast(d.texto, 'aviso', t('evento.avisoServidor'), 12000)
    if (ev.tipo === 'chat' && !location.hash.startsWith('#/equipe')) toast(d.texto, 'info', `💬 ${d.nome}`)
    if (ev.tipo === 'dados' && d.porId !== window.__vetcoreUsuarioId) {
      toast(t('evento.dados.' + d.acao, d.por, t('entidade.' + d.entidade), d.descricao || ''), 'info', t('evento.tempoReal'), 3500)
    }
  }

  return (
    <ProvedorApp estadoInicial={inicial} aoEvento={aoEvento}>
      <Conteudo tema={tema} setTema={setTema} />
    </ProvedorApp>
  )
}

function Conteudo({ tema, setTema }) {
  const { sessao, conexao, ponteOnline, usuario } = useApp()
  const { pronto } = useIdioma()
  const rota = useRota()
  window.__vetcoreUsuarioId = usuario?.id

  if (!pronto) return <div className="carregando" style={{ height: '100vh' }}><Loader2 className="girar" size={30} /></div>
  if (!sessao) return <Login tema={tema} setTema={setTema} />

  const paginas = {
    painel: <Painel />,
    agenda: <Agenda />,
    pacientes: <Pacientes id={rota[1]} />,
    tutores: <Tutores />,
    veterinarios: <Veterinarios />,
    equipe: <Equipe />,
    usuarios: <Usuarios />,
    configuracoes: <Configuracoes tema={tema} setTema={setTema} />,
  }
  return (
    <>
      <Layout rota={rota[0]}>{paginas[rota[0]] || <Painel />}</Layout>
      {(!conexao?.conectado || !ponteOnline) && <Desconectado ponte={!ponteOnline} />}
    </>
  )
}

/** Tela por cima de tudo quando a conexao com o servidor cai. */
function Desconectado({ ponte }) {
  const { t, erro } = useIdioma()
  const { conexao, setConexao } = useApp()
  const [tentando, setTentando] = useState(false)
  const [msg, setMsg] = useState('')

  const reconectar = async () => {
    setTentando(true)
    setMsg('')
    try {
      const e = await conectar(conexao.host, conexao.porta)
      setConexao(e)
    } catch (e) {
      setMsg(erro(e))
    } finally {
      setTentando(false)
    }
  }
  return (
    <div className="desconectado">
      <div className="card center" style={{ maxWidth: 420, padding: 30 }}>
        <div style={{ width: 60, height: 60, borderRadius: 18, margin: '0 auto 14px', display: 'grid', placeItems: 'center', background: 'var(--red-soft)', color: 'var(--red)' }}>
          <PlugZap size={28} />
        </div>
        <h3 style={{ margin: '0 0 6px' }}>{t(ponte ? 'desconectado.ponte' : 'desconectado.titulo')}</h3>
        <p className="muted small" style={{ margin: '0 0 18px' }}>{t(ponte ? 'desconectado.ponteTexto' : 'desconectado.texto', `${conexao?.host}:${conexao?.porta}`)}</p>
        {msg && <p className="small" style={{ color: 'var(--red)' }}>{msg}</p>}
        {!ponte && (
          <button className="btn btn-primario" onClick={reconectar} disabled={tentando}>
            {tentando ? <Loader2 size={16} className="girar" /> : <RefreshCw size={16} />} {t('desconectado.reconectar')}
          </button>
        )}
        <p className="tiny muted" style={{ marginTop: 14 }}>{t('desconectado.dica')}</p>
      </div>
    </div>
  )
}
