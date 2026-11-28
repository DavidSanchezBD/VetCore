import { useEffect, useRef, useState } from 'react'
import { Send, Lock } from 'lucide-react'
import { cmd } from '../api'
import { useApp } from '../contexto'
import { useIdioma } from '../i18n'
import { Avatar, Carregando, Perfil, useAvisos } from '../components/ui'

/**
 * Chat da equipe: a evolucao do "batepapo" da aula 23. Cada mensagem vai pelo socket
 * cifrado ate o servidor, que grava no MySQL e repassa para os outros clientes.
 */
export default function Equipe() {
  const { t, hora, data, erro } = useIdioma()
  const { toast } = useAvisos()
  const { usuario, online, assinar } = useApp()
  const [msgs, setMsgs] = useState(null)
  const [texto, setTexto] = useState('')
  const [enviando, setEnviando] = useState(false)
  const fim = useRef(null)

  useEffect(() => { cmd('chat.historico').then(setMsgs).catch(() => setMsgs([])) }, [])
  useEffect(() => assinar((ev) => { if (ev.tipo === 'chat') setMsgs((m) => [...(m || []), ev.dados]) }), [assinar])
  useEffect(() => { fim.current?.scrollIntoView({ behavior: 'smooth' }) }, [msgs])

  const enviar = async (e) => {
    e.preventDefault()
    const txt = texto.trim()
    if (!txt) return
    setEnviando(true)
    try {
      const m = await cmd('chat.enviar', { texto: txt })
      setMsgs((l) => [...(l || []), m])
      setTexto('')
    } catch (ex) { toast(erro(ex), 'erro') } finally { setEnviando(false) }
  }

  let ultimoDia = ''
  let ultimoAutor = null

  return (
    <div className="pagina">
      <div className="cabecalho-pagina">
        <div className="grow">
          <h2>{t('equipe.titulo')}</h2>
          <p className="row" style={{ gap: 6 }}><Lock size={13} /> {t('equipe.subtitulo')}</p>
        </div>
      </div>
      <div className="chat">
        <div className="card chat-janela">
          <div className="chat-mensagens">
            {!msgs ? <Carregando /> : msgs.map((m) => {
              const dia = m.enviadaEm?.slice(0, 10)
              const novoDia = dia !== ultimoDia
              ultimoDia = dia
              const minha = m.usuarioId === usuario.id
              const mostraAutor = novoDia || ultimoAutor !== m.usuarioId
              ultimoAutor = m.usuarioId
              return (
                <div key={m.id}>
                  {novoDia && <div className="center tiny muted" style={{ margin: '14px 0 6px' }}><span className="badge sem-ponto b-cinza">{data(dia)}</span></div>}
                  {mostraAutor && <div className={`bolha-autor ${minha ? 'minha' : ''}`}>{minha ? t('comum.voce') : m.nome}</div>}
                  <div className={`bolha-linha ${minha ? 'minha' : ''}`}>
                    <div style={{ width: 36 }}>{mostraAutor && !minha && <Avatar nome={m.nome} />}</div>
                    <div className="bolha">{m.texto}</div>
                    <span className="tiny muted tnum">{hora(m.enviadaEm)}</span>
                  </div>
                </div>
              )
            })}
            <div ref={fim} />
          </div>
          <form className="chat-entrada" onSubmit={enviar}>
            <input className="input grow" placeholder={t('equipe.escreva')} value={texto} maxLength={1000} onChange={(e) => setTexto(e.target.value)} autoFocus />
            <button className="btn btn-primario" disabled={enviando || !texto.trim()}><Send size={16} /> {t('equipe.enviar')}</button>
          </form>
        </div>
        <div className="card" style={{ overflowY: 'auto' }}>
          <h3 className="card-titulo">{t('painel.equipeOnline')} <span className="badge b-verde right">{online.length}</span></h3>
          {online.map((u) => (
            <div key={u.id} className="lista-linha">
              <Avatar nome={u.nome} online />
              <div className="grow" style={{ minWidth: 0 }}>
                <div className="bold ellipsis">{u.nome}</div>
                <Perfil perfil={u.perfil} />
              </div>
            </div>
          ))}
          <p className="tiny muted" style={{ marginTop: 14 }}>{t('equipe.dica')}</p>
        </div>
      </div>
    </div>
  )
}
