import { useEffect, useMemo, useState } from 'react'
import { ChevronLeft, ChevronRight, Plus, List, Columns3, FileDown, Search, Phone, Stethoscope } from 'lucide-react'
import { cmd, exportar } from '../api'
import { useApp, useDados } from '../contexto'
import { useIdioma } from '../i18n'
import { Carregando, Pet, StatusConsulta, Vazio, hojeIso, somaDias, useAvisos } from '../components/ui'
import NovaConsulta from './NovaConsulta'
import Atendimento from './Atendimento'

/** Segunda-feira da semana de uma data ISO. */
const inicioSemana = (iso) => {
  const d = new Date(iso + 'T12:00')
  const dia = (d.getDay() + 6) % 7
  return somaDias(iso, -dia)
}

export default function Agenda() {
  const { t, diaSemana, dataLonga, hora, erro } = useIdioma()
  const { toast } = useAvisos()
  const [visao, setVisao] = useState('lista')
  const [ref, setRef] = useState(hojeIso())
  const [status, setStatus] = useState('')
  const [vet, setVet] = useState('')
  const [busca, setBusca] = useState('')
  const [nova, setNova] = useState(() => sessionStorage.getItem('novaConsulta') === '1')
  const [aberta, setAberta] = useState(null)

  useEffect(() => { sessionStorage.removeItem('novaConsulta') }, [])

  const periodo = useMemo(() => {
    if (visao === 'semana') { const ini = inicioSemana(ref); return [ini, somaDias(ini, 5)] }
    return [ref, somaDias(ref, 6)]
  }, [visao, ref])

  const { dados: vets } = useDados(() => cmd('veterinarios.listar'), [], ['veterinario'])
  const { dados: consultas, carregando, recarregar } = useDados(
    () => cmd('consultas.listar', { de: periodo[0], ate: periodo[1], status, veterinarioId: vet, busca }),
    [periodo[0], periodo[1], status, vet, busca],
    ['consulta', 'animal'],
  )

  const porDia = useMemo(() => {
    const m = {}
    for (const c of consultas || []) (m[c.dataHora.slice(0, 10)] ||= []).push(c)
    return m
  }, [consultas])

  const passo = visao === 'semana' ? 7 : 7
  const exportarAgenda = async () => {
    try {
      const r = await exportar({ tipo: 'agenda', data: ref })
      toast(t('exportar.ok', r.nome), 'sucesso', t('exportar.titulo'))
    } catch (e) { toast(erro(e), 'erro') }
  }

  const dias = visao === 'semana' ? [0, 1, 2, 3, 4, 5].map((i) => somaDias(periodo[0], i)) : Object.keys(porDia).sort()

  return (
    <div className="pagina">
      <div className="cabecalho-pagina">
        <div className="grow">
          <h2>{t('agenda.titulo')}</h2>
          <p>{dataLonga(periodo[0])} — {dataLonga(periodo[1])}</p>
        </div>
        <button className="btn" onClick={exportarAgenda}><FileDown size={16} /> {t('agenda.exportarDia')}</button>
        <button className="btn btn-primario" onClick={() => setNova(true)}><Plus size={16} /> {t('agenda.nova')}</button>
      </div>

      <div className="card row wrap" style={{ marginBottom: 18, padding: 12, gap: 10 }}>
        <div className="row" style={{ gap: 4 }}>
          <button className="btn btn-icone btn-pequeno" onClick={() => setRef(somaDias(ref, -passo))} aria-label={t('comum.anterior')}><ChevronLeft size={16} /></button>
          <button className="btn btn-pequeno" onClick={() => setRef(hojeIso())}>{t('painel.hoje')}</button>
          <button className="btn btn-icone btn-pequeno" onClick={() => setRef(somaDias(ref, passo))} aria-label={t('comum.proximo')}><ChevronRight size={16} /></button>
          <input type="date" className="input" style={{ height: 31, width: 150 }} value={ref} onChange={(e) => e.target.value && setRef(e.target.value)} />
        </div>
        <div className="chips">
          {['', 'agendada', 'realizada', 'cancelada'].map((s) => (
            <button key={s} className={`chip ${status === s ? 'ativo' : ''}`} onClick={() => setStatus(s)}>{s ? t('status.' + s) : t('comum.todos')}</button>
          ))}
        </div>
        <select className="select" style={{ height: 32, width: 200 }} value={vet} onChange={(e) => setVet(e.target.value)}>
          <option value="">{t('agenda.todosVets')}</option>
          {(vets || []).map((v) => <option key={v.id} value={v.id}>{v.nome}</option>)}
        </select>
        <div className="input-icone grow" style={{ minWidth: 160 }}>
          <Search size={15} />
          <input className="input" style={{ height: 32 }} placeholder={t('agenda.buscar')} value={busca} onChange={(e) => setBusca(e.target.value)} />
        </div>
        <div className="row" style={{ gap: 2, background: 'var(--surface-2)', padding: 3, borderRadius: 10 }}>
          <button className={`btn btn-pequeno ${visao === 'lista' ? '' : 'btn-fantasma'}`} onClick={() => setVisao('lista')}><List size={15} /> {t('agenda.lista')}</button>
          <button className={`btn btn-pequeno ${visao === 'semana' ? '' : 'btn-fantasma'}`} onClick={() => setVisao('semana')}><Columns3 size={15} /> {t('agenda.semana')}</button>
        </div>
      </div>

      {carregando && !consultas ? <Carregando /> : visao === 'semana' ? (
        <div className="semana">
          {dias.map((dia) => (
            <div key={dia} className={`semana-col ${dia === hojeIso() ? 'hoje' : ''}`}>
              <div className="semana-cab">
                <div className="bold">{diaSemana(dia)}</div>
                <div className="tiny muted">{t('agenda.nConsultas', (porDia[dia] || []).length)}</div>
              </div>
              {(porDia[dia] || []).map((c) => {
                const cor = { agendada: 'var(--yellow)', realizada: 'var(--green)', cancelada: 'var(--red)' }[c.status]
                return (
                  <div key={c.id} className="semana-evento" style={{ borderColor: cor, background: `color-mix(in srgb, ${cor} 12%, transparent)` }} onClick={() => setAberta(c.id)}>
                    <div className="bold tnum">{hora(c.dataHora)} · {c.animalNome}</div>
                    <div className="muted ellipsis">{c.vetNome}</div>
                  </div>
                )
              })}
            </div>
          ))}
        </div>
      ) : dias.length === 0 ? (
        <div className="card"><Vazio emoji="🗓️" titulo={t('agenda.vazia')} texto={t('agenda.vaziaTexto')}><button className="btn btn-primario" onClick={() => setNova(true)}><Plus size={16} /> {t('agenda.nova')}</button></Vazio></div>
      ) : (
        dias.map((dia) => (
          <div key={dia} className="dia-grupo">
            <h3 className="dia-titulo">
              <span>{dataLonga(dia)}</span>
              {dia === hojeIso() && <span className="badge b-azul">{t('painel.hoje')}</span>}
              <span className="small muted" style={{ fontWeight: 500 }}>{t('agenda.nConsultas', porDia[dia].length)}</span>
            </h3>
            {porDia[dia].map((c) => (
              <div key={c.id} className={`consulta-linha ${c.status}`} onClick={() => setAberta(c.id)}>
                <div className="hora-chip tnum">{hora(c.dataHora)}</div>
                <div className="row" style={{ minWidth: 0 }}>
                  <Pet especie={c.animalEspecie} nome={c.animalNome} />
                  <div style={{ minWidth: 0 }}>
                    <div className="bold nome-pet ellipsis">{c.animalNome}</div>
                    <div className="tiny muted ellipsis">{c.observacoes || c.diagnostico || '—'}</div>
                  </div>
                </div>
                <div style={{ minWidth: 0 }}>
                  <div className="small ellipsis">{c.tutorNome}</div>
                  <div className="tiny muted row" style={{ gap: 4 }}><Phone size={11} /> {c.tutorTelefone || '—'}</div>
                </div>
                <div className="small ellipsis row" style={{ gap: 6 }}><Stethoscope size={14} className="muted" /> {c.vetNome}</div>
                <div>{c.prescricoes.length > 0 && <span className="badge sem-ponto b-roxo">💊 {c.prescricoes.length}</span>}</div>
                <StatusConsulta status={c.status} />
              </div>
            ))}
          </div>
        ))
      )}

      {nova && <NovaConsulta aoFechar={() => setNova(false)} aoSalvar={() => { setNova(false); recarregar(true) }} />}
      {aberta && <Atendimento id={aberta} aoFechar={() => setAberta(null)} aoMudar={() => recarregar(true)} />}
    </div>
  )
}
