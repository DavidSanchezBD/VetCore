// Comunicacao com a ponte HTTP do cliente Java.
// Toda chamada leva o cabecalho X-VetCore (a ponte recusa pedidos sem ele).

export class ErroApi extends Error {
  constructor(chave) {
    super(chave)
    const [k, ...resto] = String(chave || 'erro.interno').split('|')
    this.chave = k
    this.detalhe = resto.join('|')
  }
}

function corpo(params) {
  const b = new URLSearchParams()
  Object.entries(params || {}).forEach(([k, v]) => {
    if (v !== undefined && v !== null) b.append(k, typeof v === 'boolean' ? String(v) : String(v))
  })
  return b
}

async function post(url, params) {
  let r
  try {
    r = await fetch(url, {
      method: 'POST',
      headers: { 'X-VetCore': '1', 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
      body: corpo(params),
    })
  } catch {
    throw new ErroApi('erro.ponte')
  }
  const j = await r.json().catch(() => ({ ok: false, erro: 'erro.ponte' }))
  if (!j.ok) throw new ErroApi(j.erro)
  return j.dados
}

/** Executa um comando no servidor VetCore (via socket cifrado). */
export function cmd(comando, params) {
  return post(`/api/cmd/${comando}`, params)
}

export async function estado() {
  const r = await fetch('/api/estado', { headers: { 'X-VetCore': '1' } })
  return r.json()
}

export async function traducoes(idioma) {
  const r = await fetch(`/api/i18n?idioma=${encodeURIComponent(idioma)}`, { headers: { 'X-VetCore': '1' } })
  return r.json()
}

export const conectar = (host, porta) => post('/api/conectar', { host, porta })
export const exportar = (params) => post('/api/exportar', params)
export const abrirPasta = () => post('/api/abrirPasta', {})
export const salvarPreferencia = (params) => post('/api/preferencia', params).catch(() => {})

/**
 * Escuta os eventos em tempo real (Server-Sent Events) usando fetch com streaming,
 * porque o EventSource do navegador nao deixa mandar o cabecalho X-VetCore.
 * Reconecta sozinho se a ponte cair.
 */
export function escutarEventos(aoReceber) {
  let ativo = true
  let controlador = null

  async function loop() {
    while (ativo) {
      try {
        controlador = new AbortController()
        const r = await fetch('/api/eventos', { headers: { 'X-VetCore': '1' }, signal: controlador.signal })
        const leitor = r.body.getReader()
        const dec = new TextDecoder()
        let buffer = ''
        while (ativo) {
          const { value, done } = await leitor.read()
          if (done) break
          buffer += dec.decode(value, { stream: true })
          let fim
          while ((fim = buffer.indexOf('\n\n')) >= 0) {
            const bloco = buffer.slice(0, fim)
            buffer = buffer.slice(fim + 2)
            let nome = 'message'
            let dados = ''
            for (const linha of bloco.split('\n')) {
              if (linha.startsWith('event: ')) nome = linha.slice(7)
              else if (linha.startsWith('data: ')) dados += linha.slice(6)
            }
            if (dados) {
              try { aoReceber(nome, JSON.parse(dados)) } catch { /* bloco invalido */ }
            }
          }
        }
      } catch {
        /* ponte fora do ar: tenta de novo */
      }
      if (ativo) {
        aoReceber('ponte', { online: false })
        await new Promise((res) => setTimeout(res, 2000))
      }
    }
  }
  loop()
  return () => { ativo = false; controlador?.abort() }
}
