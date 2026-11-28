// Estado global da interface: conexao com o servidor, usuario logado, usuarios
// online, mensagens de chat nao lidas e os eventos em tempo real vindos do socket.
import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react'
import { cmd, escutarEventos } from './api'

const Ctx = createContext(null)
export const useApp = () => useContext(Ctx)

export function ProvedorApp({ estadoInicial, children, aoEvento }) {
  const [conexao, setConexao] = useState(estadoInicial)
  const [sessao, setSessao] = useState(estadoInicial?.sessao || null)
  const [online, setOnline] = useState([])
  const [naoLidas, setNaoLidas] = useState(0)
  const [ponteOnline, setPonteOnline] = useState(true)
  const ouvintes = useRef(new Set())
  const aoEventoRef = useRef(aoEvento)
  aoEventoRef.current = aoEvento

  useEffect(() => {
    return escutarEventos((nome, dados) => {
      if (nome === 'ponte') return setPonteOnline(false)
      setPonteOnline(true)
      if (nome === 'conexao') {
        setConexao(dados)
        if (!dados.conectado) setSessao(null)
        return
      }
      if (nome === 'servidor') {
        if (dados.tipo === 'presenca') setOnline(dados.dados || [])
        if (dados.tipo === 'chat' && !location.hash.startsWith('#/equipe')) setNaoLidas((n) => n + 1)
        ouvintes.current.forEach((f) => f(dados))
        aoEventoRef.current?.(dados)
      }
    })
  }, [])

  useEffect(() => {
    if (sessao) cmd('online.listar').then(setOnline).catch(() => {})
  }, [sessao])

  /** Paginas assinam eventos (ex.: recarregar a lista quando alguem muda um tutor). */
  const assinar = useCallback((f) => {
    ouvintes.current.add(f)
    return () => ouvintes.current.delete(f)
  }, [])

  const valor = {
    conexao, setConexao, sessao, setSessao, online, naoLidas, setNaoLidas, ponteOnline, assinar,
    usuario: sessao?.usuario || null,
    pode: (...perfis) => perfis.includes(sessao?.usuario?.perfil),
  }
  return <Ctx.Provider value={valor}>{children}</Ctx.Provider>
}

/**
 * Carrega dados com um comando e recarrega sozinho quando chega um evento
 * "dados" de uma das entidades informadas (alguem alterou em outro computador).
 */
export function useDados(carregar, deps, entidades = []) {
  const { assinar } = useApp()
  const [dados, setDados] = useState(null)
  const [erro, setErro] = useState(null)
  const [carregando, setCarregando] = useState(true)
  const carregarRef = useRef(carregar)
  carregarRef.current = carregar

  const recarregar = useCallback(async (silencioso) => {
    if (!silencioso) setCarregando(true)
    try {
      setDados(await carregarRef.current())
      setErro(null)
    } catch (e) {
      setErro(e)
    } finally {
      setCarregando(false)
    }
  }, [])

  useEffect(() => { recarregar() }, deps) // eslint-disable-line react-hooks/exhaustive-deps

  useEffect(() => {
    if (!entidades.length) return
    return assinar((ev) => {
      if (ev.tipo === 'dados' && entidades.includes(ev.dados?.entidade)) recarregar(true)
    })
  }, [assinar, recarregar, entidades.join(',')]) // eslint-disable-line react-hooks/exhaustive-deps

  return { dados, setDados, erro, carregando, recarregar }
}

/** Rota atual a partir do hash (#/pacientes/12 -> ['pacientes', '12']). */
export function useRota() {
  const ler = () => (location.hash.replace(/^#\/?/, '') || 'painel').split('/')
  const [rota, setRota] = useState(ler)
  useEffect(() => {
    const f = () => setRota(ler())
    window.addEventListener('hashchange', f)
    return () => window.removeEventListener('hashchange', f)
  }, [])
  return rota
}
export const ir = (caminho) => { location.hash = '#/' + caminho }
