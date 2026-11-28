import { useMemo, useState } from 'react'
import { Plus, Search, ArrowLeft, Pencil, Trash2, CalendarPlus, FileDown, Weight, Cake, User, Phone, Pill, ClipboardList } from 'lucide-react'
import { cmd, exportar } from '../api'
import { useApp, useDados, ir } from '../contexto'
import { useIdioma } from '../i18n'
import { Carregando, Pet, StatusConsulta, Vazio, emojiDe, useAvisos } from '../components/ui'
import { FormAnimal } from './Formularios'
import NovaConsulta from './NovaConsulta'
import Atendimento from './Atendimento'

export default function Pacientes({ id }) {
  return id ? <Prontuario id={Number(id)} /> : <Lista />
}

function Lista() {
  const { t, especie: nomeEspecie, idade, data } = useIdioma()
  const [busca, setBusca] = useState('')
  const [especie, setEspecie] = useState('')
  const [novo, setNovo] = useState(false)
  const { dados, carregando, recarregar } = useDados(() => cmd('animais.listar', { busca, especie }), [busca, especie], ['animal', 'tutor', 'consulta'])
  const { dados: especies } = useDados(() => cmd('animais.especies'), [], ['animal'])

  return (
    <div className="pagina">
      <div className="cabecalho-pagina">
        <div className="grow">
          <h2>{t('pacientes.titulo')}</h2>
          <p>{t('pacientes.subtitulo', dados?.length ?? '…')}</p>
        </div>
        <button className="btn btn-primario" onClick={() => setNovo(true)}><Plus size={16} /> {t('pacientes.novo')}</button>
      </div>
      <div className="row wrap" style={{ marginBottom: 18 }}>
        <div className="input-icone" style={{ width: 320 }}>
          <Search size={16} />
          <input className="input" placeholder={t('pacientes.buscar')} value={busca} onChange={(e) => setBusca(e.target.value)} />
        </div>
        <div className="chips">
          <button className={`chip ${!especie ? 'ativo' : ''}`} onClick={() => setEspecie('')}>{t('comum.todos')}</button>
          {(especies || []).map((es) => (
            <button key={es} className={`chip ${especie === es ? 'ativo' : ''}`} onClick={() => setEspecie(es)}>{emojiDe(es)} {nomeEspecie(es)}</button>
          ))}
        </div>
      </div>

      {carregando && !dados ? <Carregando /> : dados.length === 0 ? (
        <div className="card"><Vazio emoji="🐕" titulo={t('pacientes.vazio')} texto={t('pacientes.vazioTexto')} /></div>
      ) : (
        <div className="grade-pets">
          {dados.map((a) => (
            <div key={a.id} className="card pet-card" onClick={() => ir('pacientes/' + a.id)}>
              <div className="row">
                <Pet especie={a.especie} nome={a.nome} />
                <div className="grow" style={{ minWidth: 0 }}>
                  <div className="bold ellipsis" style={{ fontSize: 15.5 }}>{a.nome}</div>
                  <div className="small muted ellipsis">{nomeEspecie(a.especie)} · {a.raca || '—'}</div>
                </div>
                {a.diasAteAniversario === 0 && <span title={t('painel.aniversariantes')}>🎂</span>}
              </div>
              <div className="row small" style={{ gap: 14, color: 'var(--text-2)' }}>
                <span className="row" style={{ gap: 5 }}><Cake size={14} className="muted" /> {idade(a.idadeAnos, a.idadeMeses)}</span>
                <span className="row tnum" style={{ gap: 5 }}><Weight size={14} className="muted" /> {a.peso ? `${a.peso} kg` : '—'}</span>
              </div>
              <div className="separador" style={{ margin: 0 }} />
              <div className="row tiny muted">
                <User size={13} /> <span className="grow ellipsis">{a.tutorNome}</span>
                <span>{a.ultimaConsulta ? t('pacientes.ultimaConsulta', data(a.ultimaConsulta)) : t('pacientes.semConsulta')}</span>
              </div>
            </div>
          ))}
        </div>
      )}
      {novo && <FormAnimal aoFechar={() => setNovo(false)} aoSalvar={(r) => { setNovo(false); recarregar(true); ir('pacientes/' + r.id) }} />}
    </div>
  )
}

function Prontuario({ id }) {
  const { t, erro, idade, data, dataHora, especie: nomeEspecie, numero } = useIdioma()
  const { toast, confirmar } = useAvisos()
  const { pode } = useApp()
  const { dados: a, carregando, erro: falha, recarregar } = useDados(() => cmd('animais.obter', { id }), [id], ['animal', 'consulta', 'tutor'])
  const [editar, setEditar] = useState(false)
  const [agendar, setAgendar] = useState(false)
  const [aberta, setAberta] = useState(null)

  const stats = useMemo(() => {
    const cs = a?.consultas || []
    return {
      realizadas: cs.filter((c) => c.status === 'realizada').length,
      agendadas: cs.filter((c) => c.status === 'agendada').length,
      rx: cs.reduce((s, c) => s + c.prescricoes.length, 0),
    }
  }, [a])

  if (falha) return <div className="pagina"><div className="card"><Vazio emoji="🔍" titulo={erro(falha)}><button className="btn" onClick={() => ir('pacientes')}><ArrowLeft size={16} /> {t('comum.voltar')}</button></Vazio></div></div>
  if (carregando && !a) return <Carregando />

  const excluir = async () => {
    if (!(await confirmar({ titulo: t('pacientes.excluirTitulo'), texto: t('pacientes.excluirTexto', a.nome, a.consultas.length), confirmar: t('comum.excluir'), perigo: true }))) return
    try {
      await cmd('animais.excluir', { id })
      toast(t('comum.excluido'))
      ir('pacientes')
    } catch (e) { toast(erro(e), 'erro') }
  }
  const exportarProntuario = async () => {
    try {
      const r = await exportar({ tipo: 'prontuario', id })
      toast(t('exportar.ok', r.nome), 'sucesso', t('exportar.titulo'))
    } catch (e) { toast(erro(e), 'erro') }
  }

  return (
    <div className="pagina">
      <button className="btn btn-fantasma btn-pequeno" style={{ marginBottom: 14 }} onClick={() => ir('pacientes')}><ArrowLeft size={15} /> {t('pacientes.titulo')}</button>

      <div className="card row wrap" style={{ gap: 20, padding: 22, marginBottom: 16 }}>
        <Pet especie={a.especie} nome={a.nome} grande />
        <div className="grow">
          <div className="row" style={{ gap: 10 }}>
            <h2 style={{ margin: 0, fontSize: 26, letterSpacing: '-0.02em' }}>{a.nome}</h2>
            {a.diasAteAniversario === 0 && <span className="badge b-roxo">🎂 {t('pacientes.aniversarioHoje')}</span>}
          </div>
          <div className="muted" style={{ marginTop: 2 }}>{nomeEspecie(a.especie)} · {a.raca || '—'}</div>
          <div className="row wrap small" style={{ gap: 18, marginTop: 12, color: 'var(--text-2)' }}>
            <span className="row" style={{ gap: 6 }}><Cake size={15} className="muted" /> {idade(a.idadeAnos, a.idadeMeses)} {a.dataNascimento && <span className="muted">({data(a.dataNascimento)})</span>}</span>
            <span className="row tnum" style={{ gap: 6 }}><Weight size={15} className="muted" /> {a.peso ? `${numero(a.peso)} kg` : '—'}</span>
            <span className="row" style={{ gap: 6 }}><User size={15} className="muted" /> {a.tutor?.nome}</span>
            <span className="row tnum" style={{ gap: 6 }}><Phone size={15} className="muted" /> {a.tutor?.telefone || '—'}</span>
          </div>
        </div>
        <div className="row wrap" style={{ gap: 6 }}>
          <button className="btn" onClick={exportarProntuario}><FileDown size={16} /> {t('pacientes.exportar')}</button>
          <button className="btn" onClick={() => setEditar(true)}><Pencil size={16} /> {t('comum.editar')}</button>
          {pode('ADMIN', 'VETERINARIO', 'RECEPCAO') && <button className="btn btn-perigo btn-icone" onClick={excluir} title={t('comum.excluir')}><Trash2 size={16} /></button>}
          <button className="btn btn-primario" onClick={() => setAgendar(true)}><CalendarPlus size={16} /> {t('pacientes.agendar')}</button>
        </div>
      </div>

      <div className="grade grade-3" style={{ marginBottom: 16 }}>
        <div className="card"><div className="kpi-valor">{stats.realizadas}</div><div className="kpi-rotulo">{t('pacientes.statRealizadas')}</div></div>
        <div className="card"><div className="kpi-valor">{stats.agendadas}</div><div className="kpi-rotulo">{t('pacientes.statAgendadas')}</div></div>
        <div className="card"><div className="kpi-valor">{stats.rx}</div><div className="kpi-rotulo">{t('pacientes.statRx')}</div></div>
      </div>

      <div className="card">
        <h3 className="card-titulo"><ClipboardList size={17} className="icone" /> {t('pacientes.historico')}</h3>
        {a.consultas.length === 0 ? <Vazio emoji="📋" titulo={t('pacientes.semHistorico')} /> : (
          <div className="timeline">
            {a.consultas.map((c) => (
              <div key={c.id} className={`timeline-item ${c.status}`}>
                <div className="row" style={{ cursor: 'pointer' }} onClick={() => setAberta(c.id)}>
                  <b className="tnum">{dataHora(c.dataHora)}</b>
                  <StatusConsulta status={c.status} />
                  <span className="small muted">🩺 {c.vetNome}</span>
                </div>
                {c.diagnostico && <div style={{ marginTop: 6 }}><span className="muted small">{t('atend.diagnostico')}:</span> {c.diagnostico}</div>}
                {c.observacoes && <div className="small muted" style={{ marginTop: 3 }}>{c.observacoes}</div>}
                {c.prescricoes.map((p) => (
                  <div key={p.id} className="rx"><Pill size={15} style={{ color: 'var(--accent-2)' }} /> <b>{p.medicamento}</b> <span className="muted">· {p.posologia} · {t('atend.porDias', p.duracaoDias)}</span></div>
                ))}
              </div>
            ))}
          </div>
        )}
      </div>

      {editar && <FormAnimal animal={a} aoFechar={() => setEditar(false)} aoSalvar={() => { setEditar(false); recarregar(true) }} />}
      {agendar && <NovaConsulta animalInicial={a} aoFechar={() => setAgendar(false)} aoSalvar={() => { setAgendar(false); recarregar(true) }} />}
      {aberta && <Atendimento id={aberta} aoFechar={() => setAberta(null)} aoMudar={() => recarregar(true)} />}
    </div>
  )
}
