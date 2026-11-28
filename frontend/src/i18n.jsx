// Internacionalizacao da interface.
// As traducoes NAO ficam no JavaScript: vem do cliente Java (ResourceBundle
// web_xx_YY.properties) pela rota /api/i18n. Aqui so aplicamos o texto e
// formatamos datas e numeros no padrao do idioma (Intl).
import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { traducoes } from './api'

const Ctx = createContext(null)

export function ProvedorIdioma({ inicial, children }) {
  const [codigo, setCodigo] = useState(inicial || 'pt_BR')
  const [pacote, setPacote] = useState({ tag: 'pt-BR', textos: {} })
  const [pronto, setPronto] = useState(false)

  useEffect(() => {
    let vivo = true
    traducoes(codigo)
      .then((p) => {
        if (!vivo) return
        setPacote(p)
        setPronto(true)
        document.documentElement.lang = p.tag
      })
      .catch(() => setPronto(true))
    return () => { vivo = false }
  }, [codigo])

  const t = useCallback(
    (chave, ...args) => {
      let s = pacote.textos?.[chave]
      if (s === undefined) return chave
      args.forEach((a, i) => { s = s.replaceAll(`{${i}}`, a) })
      return s
    },
    [pacote],
  )

  const valor = useMemo(() => {
    const tag = pacote.tag || 'pt-BR'
    const fData = new Intl.DateTimeFormat(tag, { day: '2-digit', month: '2-digit', year: 'numeric' })
    const fDataLonga = new Intl.DateTimeFormat(tag, { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })
    const fDiaSemana = new Intl.DateTimeFormat(tag, { weekday: 'short', day: '2-digit', month: '2-digit' })
    const fDiaCurto = new Intl.DateTimeFormat(tag, { weekday: 'short' })
    const fMes = new Intl.DateTimeFormat(tag, { month: 'short' })
    const fHora = new Intl.DateTimeFormat(tag, { hour: '2-digit', minute: '2-digit' })
    const fDataHora = new Intl.DateTimeFormat(tag, { day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit' })
    const rel = new Intl.RelativeTimeFormat(tag, { numeric: 'auto' })
    const num = new Intl.NumberFormat(tag, { maximumFractionDigits: 2 })
    const paraData = (iso) => (iso ? new Date(iso.length === 10 ? iso + 'T00:00' : iso) : null)
    // so a primeira letra maiuscula ("Terca-feira, 24 de novembro", nao "Terca-Feira, 24 De Novembro")
    const cap = (s) => s.charAt(0).toLocaleUpperCase(tag) + s.slice(1)
    return {
      codigo, tag, t, pronto,
      setIdioma: setCodigo,
      data: (iso) => (iso ? fData.format(paraData(iso)) : '—'),
      dataLonga: (d) => cap(fDataLonga.format(d instanceof Date ? d : paraData(d))),
      diaSemana: (iso) => cap(fDiaSemana.format(paraData(iso))),
      diaCurto: (iso) => fDiaCurto.format(paraData(iso)).replace('.', ''),
      mes: (iso) => fMes.format(paraData(iso)),
      hora: (iso) => (iso ? fHora.format(paraData(iso)) : ''),
      dataHora: (iso) => (iso ? fDataHora.format(paraData(iso)) : '—'),
      numero: (n) => num.format(n ?? 0),
      relativo: (iso) => {
        if (!iso) return ''
        const seg = (paraData(iso) - new Date()) / 1000
        const abs = Math.abs(seg)
        if (abs < 60) return rel.format(Math.round(seg), 'second')
        if (abs < 3600) return rel.format(Math.round(seg / 60), 'minute')
        if (abs < 86400) return rel.format(Math.round(seg / 3600), 'hour')
        if (abs < 86400 * 30) return rel.format(Math.round(seg / 86400), 'day')
        return rel.format(Math.round(seg / (86400 * 30)), 'month')
      },
      idade: (anos, meses) => {
        if (anos === null || anos === undefined) return '—'
        if (anos === 0) return t(meses === 1 ? 'idade.mes' : 'idade.meses', meses)
        return t(anos === 1 ? 'idade.ano' : 'idade.anos', anos) + (meses ? ' ' + t('idade.e') + ' ' + t(meses === 1 ? 'idade.mes' : 'idade.meses', meses) : '')
      },
      erro: (e) => {
        const chave = e?.chave || String(e?.message || e || 'erro.interno')
        const txt = t(chave)
        return e?.detalhe ? `${txt} (${e.detalhe})` : txt
      },
      especie: (nome) => {
        const k = 'especie.' + nome
        const tr = pacote.textos?.[k]
        return tr ?? nome
      },
    }
  }, [codigo, pacote, t, pronto])

  return <Ctx.Provider value={valor}>{children}</Ctx.Provider>
}

export const useIdioma = () => useContext(Ctx)
