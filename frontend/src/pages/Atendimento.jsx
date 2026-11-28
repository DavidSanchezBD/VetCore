import { useEffect, useState } from 'react'
import { CheckCircle2, CalendarClock, FileDown, Loader2, Pill, Printer, Trash2, XCircle, Plus, Stethoscope, ExternalLink } from 'lucide-react'
import { cmd, exportar } from '../api'
import { useApp, ir } from '../contexto'
import { useIdioma } from '../i18n'
import { Campo, Carregando, Modal, Pet, StatusConsulta, useAvisos } from '../components/ui'
import NovaConsulta from './NovaConsulta'

/** Tela de atendimento de uma consulta: diagnostico, prescricoes, status, receita. */
export default function Atendimento({ id, aoFechar, aoMudar }) {
  const { t, erro, dataLonga, hora, dataHora } = useIdioma()
  const { toast, confirmar } = useAvisos()
  const { pode, assinar } = useApp()
  const [c, setC] = useState(null)
  const [diag, setDiag] = useState('')
  const [obs, setObs] = useState('')
  const [rx, setRx] = useState({ medicamento: '', posologia: '', duracaoDias: '7' })
  const [ocupado, setOcupado] = useState(false)
  const [reagendar, setReagendar] = useState(false)
  const clinico = pode('ADMIN', 'VETERINARIO')

  const carregar = () => cmd('consultas.obter', { id }).then((x) => { setC(x); setDiag(x.diagnostico || ''); setObs(x.observacoes || '') })
  useEffect(() => { carregar().catch((e) => { toast(erro(e), 'erro'); aoFechar() }) }, [id]) // eslint-disable-line
  useEffect(() => assinar((ev) => {                     // outro usuario mexeu nesta consulta
    if (ev.tipo === 'dados' && ev.dados.entidade === 'consulta' && ev.dados.id === id) cmd('consultas.obter', { id }).then(setC).catch(() => {})
  }), [assinar, id])

  const executa = async (fn, msg) => {
    setOcupado(true)
    try {
      const r = await fn()
      if (r && r.id) setC(r)
      if (msg) toast(msg)
      aoMudar?.()
      return r
    } catch (e) {
      toast(erro(e), 'erro')
    } finally {
      setOcupado(false)
    }
  }

  if (!c) return <Modal titulo="…" aoFechar={aoFechar}><Carregando /></Modal>

  const salvar = (status) => executa(() => cmd('consultas.salvar', {
    id, status: status || c.status, observacoes: obs, ...(clinico ? { diagnostico: diag } : {}),
  }), t(status === 'realizada' ? 'atend.finalizada' : status === 'cancelada' ? 'atend.cancelada' : 'comum.salvo'))

  const cancelar = async () => {
    if (await confirmar({ titulo: t('atend.cancelarTitulo'), texto: t('atend.cancelarTexto', c.animalNome), confirmar: t('atend.cancelarConfirmar'), perigo: true })) salvar('cancelada')
  }
  const excluir = async () => {
    if (!(await confirmar({ titulo: t('atend.excluirTitulo'), texto: t('atend.excluirTexto'), confirmar: t('comum.excluir'), perigo: true }))) return
    if (await executa(() => cmd('consultas.excluir', { id }), t('comum.excluido'))) aoFechar()
  }
  const addRx = async (e) => {
    e.preventDefault()
    if (!rx.medicamento.trim()) return
    const r = await executa(() => cmd('prescricoes.adicionar', { consultaId: id, ...rx }), t('atend.rxAdicionada'))
    if (r) setRx({ medicamento: '', posologia: '', duracaoDias: '7' })
  }
  const exportarReceita = async () => {
    try {
      const r = await exportar({ tipo: 'receita', id })
      toast(t('exportar.ok', r.nome), 'sucesso', t('exportar.titulo'))
    } catch (e) { toast(erro(e), 'erro') }
  }

  const editavel = c.status !== 'cancelada'

  return (
    <>
      <Modal
        titulo={t('atend.titulo')}
        icone={<Stethoscope size={20} style={{ color: 'var(--accent)' }} />}
        tamanho="largo"
        aoFechar={aoFechar}
        rodape={
          <>
            {pode('ADMIN', 'RECEPCAO') && c.status !== 'realizada' && <button className="btn btn-fantasma" style={{ color: 'var(--red)' }} onClick={excluir} disabled={ocupado}><Trash2 size={16} /> {t('comum.excluir')}</button>}
            <div className="grow" />
            {c.status === 'agendada' && <button className="btn" onClick={() => setReagendar(true)} disabled={ocupado}><CalendarClock size={16} /> {t('agenda.reagendar')}</button>}
            {c.status === 'agendada' && <button className="btn btn-perigo" onClick={cancelar} disabled={ocupado}><XCircle size={16} /> {t('atend.cancelarConsulta')}</button>}
            {editavel && <button className="btn" onClick={() => salvar()} disabled={ocupado}>{t('comum.salvar')}</button>}
            {c.status === 'agendada' && clinico && (
              <button className="btn btn-primario" onClick={() => salvar('realizada')} disabled={ocupado}>
                {ocupado ? <Loader2 size={16} className="girar" /> : <CheckCircle2 size={16} />} {t('atend.finalizar')}
              </button>
            )}
          </>
        }
      >
        <div className="row card" style={{ padding: 14, marginBottom: 18, background: 'var(--surface-2)' }}>
          <Pet especie={c.animalEspecie} nome={c.animalNome} grande />
          <div className="grow">
            <div className="row" style={{ gap: 8 }}>
              <h3 style={{ margin: 0, fontSize: 19 }}>{c.animalNome}</h3>
              <StatusConsulta status={c.status} />
            </div>
            <div className="small muted" style={{ marginTop: 2 }}>{c.tutorNome} · {c.tutorTelefone}</div>
            <div className="small" style={{ marginTop: 6 }}>
              📅 {dataLonga(c.dataHora)} · <b className="tnum">{hora(c.dataHora)}</b> · 🩺 {c.vetNome} <span className="muted">({c.vetCrmv})</span>
            </div>
          </div>
          <button className="btn btn-pequeno" onClick={() => { aoFechar(); ir('pacientes/' + c.animalId) }}><ExternalLink size={14} /> {t('atend.prontuario')}</button>
        </div>

        <div className="grade grade-2" style={{ gap: 20 }}>
          <div className="formulario">
            <Campo rotulo={t('atend.diagnostico')} ajuda={!clinico ? t('atend.soVet') : null}>
              <textarea className="textarea" rows={5} value={diag} disabled={!clinico || !editavel} onChange={(e) => setDiag(e.target.value)} placeholder={t('atend.diagnosticoPlaceholder')} />
            </Campo>
            <Campo rotulo={t('atend.observacoes')}>
              <textarea className="textarea" rows={4} value={obs} disabled={!editavel} onChange={(e) => setObs(e.target.value)} />
            </Campo>
          </div>

          <div>
            <div className="row" style={{ marginBottom: 8 }}>
              <h4 style={{ margin: 0 }} className="row"><Pill size={16} /> {t('atend.prescricoes')}</h4>
              <div className="right row" style={{ gap: 4 }}>
                <button className="btn btn-pequeno btn-fantasma" disabled={!c.prescricoes.length} onClick={() => window.print()} title={t('atend.imprimir')}><Printer size={15} /></button>
                <button className="btn btn-pequeno btn-fantasma" disabled={!c.prescricoes.length} onClick={exportarReceita} title={t('atend.exportarReceita')}><FileDown size={15} /></button>
              </div>
            </div>
            {c.prescricoes.length === 0 && <div className="small muted card" style={{ padding: 14, textAlign: 'center' }}>{t('atend.semRx')}</div>}
            {c.prescricoes.map((p) => (
              <div key={p.id} className="rx">
                <span style={{ fontSize: 18 }}>💊</span>
                <div className="grow">
                  <div className="bold">{p.medicamento}</div>
                  <div className="tiny muted">{p.posologia || '—'} · {t('atend.porDias', p.duracaoDias)}</div>
                </div>
                {clinico && editavel && (
                  <button className="btn btn-fantasma btn-icone btn-pequeno" onClick={() => executa(() => cmd('prescricoes.excluir', { id: p.id }), t('atend.rxRemovida'))}><Trash2 size={14} /></button>
                )}
              </div>
            ))}
            {clinico && editavel && (
              <form onSubmit={addRx} className="card formulario" style={{ marginTop: 12, padding: 12, gap: 8 }}>
                <input className="input" placeholder={t('atend.medicamento')} value={rx.medicamento} onChange={(e) => setRx({ ...rx, medicamento: e.target.value })} />
                <div className="row">
                  <input className="input grow" placeholder={t('atend.posologia')} value={rx.posologia} onChange={(e) => setRx({ ...rx, posologia: e.target.value })} />
                  <input className="input tnum" style={{ width: 80 }} type="number" min="0" max="365" title={t('atend.dias')} value={rx.duracaoDias} onChange={(e) => setRx({ ...rx, duracaoDias: e.target.value })} />
                  <button className="btn btn-sucesso btn-icone" disabled={!rx.medicamento.trim() || ocupado} title={t('atend.adicionarRx')}><Plus size={17} /></button>
                </div>
              </form>
            )}
          </div>
        </div>
      </Modal>

      {/* Receita para impressao (so aparece no papel) */}
      <div className="so-impressao">
        <h2 style={{ margin: 0 }}>🐾 VetCore — {t('atend.receituario')}</h2>
        <p>{t('agenda.paciente')}: <b>{c.animalNome}</b> ({c.animalEspecie}) · {t('nav.tutores')}: {c.tutorNome}<br />{dataHora(c.dataHora)}</p>
        <hr />
        <ol>{c.prescricoes.map((p) => <li key={p.id} style={{ marginBottom: 12 }}><b>{p.medicamento}</b><br />{p.posologia} — {t('atend.porDias', p.duracaoDias)}</li>)}</ol>
        <p style={{ marginTop: 80, textAlign: 'center' }}>______________________________<br />{c.vetNome} — {c.vetCrmv}</p>
      </div>

      {reagendar && <NovaConsulta consulta={c} aoFechar={() => setReagendar(false)} aoSalvar={() => { setReagendar(false); carregar(); aoMudar?.() }} />}
    </>
  )
}
