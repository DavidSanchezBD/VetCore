import { useEffect, useState } from 'react'
import { CalendarPlus, Loader2, Search, X } from 'lucide-react'
import { cmd } from '../api'
import { useIdioma } from '../i18n'
import { Campo, Modal, Pet, hojeIso, somaDias, useAvisos } from '../components/ui'

/**
 * Agendamento. O servidor devolve os horarios do dia do veterinario escolhido
 * (livres, ocupados e passados) e valida tudo de novo ao salvar.
 */
export default function NovaConsulta({ aoFechar, aoSalvar, animalInicial, consulta }) {
  const { t, erro, dataLonga } = useIdioma()
  const { toast } = useAvisos()
  const reagendar = !!consulta
  const [animal, setAnimal] = useState(animalInicial || (consulta ? { id: consulta.animalId, nome: consulta.animalNome, especie: consulta.animalEspecie, tutorNome: consulta.tutorNome } : null))
  const [busca, setBusca] = useState('')
  const [achados, setAchados] = useState([])
  const [vets, setVets] = useState([])
  const [vet, setVet] = useState(consulta ? String(consulta.veterinarioId) : '')
  const [dia, setDia] = useState(consulta ? consulta.dataHora.slice(0, 10) : proximoDiaUtil())
  const [horarios, setHorarios] = useState(null)
  const [escolhido, setEscolhido] = useState(consulta ? consulta.dataHora : '')
  const [obs, setObs] = useState(consulta?.observacoes || '')
  const [salvando, setSalvando] = useState(false)

  useEffect(() => { cmd('veterinarios.listar').then((v) => { setVets(v); if (!vet && v[0]) setVet(String(v[0].id)) }) }, []) // eslint-disable-line

  useEffect(() => {
    if (animal || busca.trim().length < 1) { setAchados([]); return }
    const tm = setTimeout(() => cmd('animais.listar', { busca }).then(setAchados).catch(() => {}), 160)
    return () => clearTimeout(tm)
  }, [busca, animal])

  useEffect(() => {
    if (!vet || !dia) return
    setHorarios(null)
    cmd('consultas.horarios', { veterinarioId: vet, data: dia, ignorarId: consulta?.id }).then(setHorarios).catch(() => setHorarios([]))
    if (!reagendar || escolhido.slice(0, 10) !== dia) setEscolhido('')
  }, [vet, dia]) // eslint-disable-line

  const salvar = async () => {
    setSalvando(true)
    try {
      if (reagendar) {
        await cmd('consultas.salvar', { id: consulta.id, veterinarioId: vet, dataHora: escolhido, observacoes: obs })
        toast(t('agenda.reagendada'))
      } else {
        await cmd('consultas.agendar', { animalId: animal.id, veterinarioId: vet, dataHora: escolhido, observacoes: obs })
        toast(t('agenda.agendada', animal.nome))
      }
      aoSalvar?.()
    } catch (e) {
      toast(erro(e), 'erro')
    } finally {
      setSalvando(false)
    }
  }

  const livres = (horarios || []).filter((h) => h.livre).length

  return (
    <Modal
      titulo={t(reagendar ? 'agenda.reagendar' : 'agenda.nova')}
      icone={<CalendarPlus size={20} style={{ color: 'var(--accent)' }} />}
      tamanho="medio"
      aoFechar={aoFechar}
      rodape={
        <>
          <button className="btn" onClick={aoFechar}>{t('comum.cancelar')}</button>
          <button className="btn btn-primario" disabled={!animal || !vet || !escolhido || salvando} onClick={salvar}>
            {salvando && <Loader2 size={16} className="girar" />} {t(reagendar ? 'agenda.confirmarReagendar' : 'agenda.confirmar')}
          </button>
        </>
      }
    >
      <div className="formulario">
        <Campo rotulo={t('agenda.paciente')}>
          {animal ? (
            <div className="row card" style={{ padding: 10 }}>
              <Pet especie={animal.especie} nome={animal.nome} />
              <div className="grow">
                <div className="bold">{animal.nome}</div>
                <div className="tiny muted">{animal.tutorNome}</div>
              </div>
              {!reagendar && !animalInicial && <button className="btn btn-fantasma btn-icone btn-pequeno" onClick={() => setAnimal(null)}><X size={16} /></button>}
            </div>
          ) : (
            <div style={{ position: 'relative' }}>
              <div className="input-icone">
                <Search size={16} />
                <input className="input" autoFocus placeholder={t('agenda.buscarPaciente')} value={busca} onChange={(e) => setBusca(e.target.value)} />
              </div>
              {achados.length > 0 && (
                <div className="card" style={{ position: 'absolute', left: 0, right: 0, top: 44, zIndex: 5, padding: 6, maxHeight: 240, overflowY: 'auto' }}>
                  {achados.map((a) => (
                    <div key={a.id} className="paleta-item" onClick={() => setAnimal(a)}>
                      <Pet especie={a.especie} nome={a.nome} />
                      <div><div className="bold">{a.nome}</div><div className="tiny muted">{a.raca || a.especie} · {a.tutorNome}</div></div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          )}
        </Campo>

        <div className="formulario formulario-2">
          <Campo rotulo={t('agenda.veterinario')}>
            <select className="select" value={vet} onChange={(e) => setVet(e.target.value)}>
              {vets.map((v) => <option key={v.id} value={v.id}>{v.nome} · {v.especialidade}</option>)}
            </select>
          </Campo>
          <Campo rotulo={t('agenda.data')} ajuda={<span>{dia ? dataLonga(dia) : ''}</span>}>
            <input type="date" className="input" min={hojeIso()} value={dia} onChange={(e) => setDia(e.target.value)} />
          </Campo>
        </div>

        <Campo rotulo={t('agenda.horario')} ajuda={horarios && horarios.length > 0 ? t('agenda.livres', livres) : null}>
          {!horarios ? <div className="muted small"><Loader2 size={14} className="girar" /> {t('comum.carregando')}</div>
            : horarios.length === 0 ? <div className="banner alerta" style={{ margin: 0 }}>{t('agenda.fechado')}</div>
            : (
              <div className="horarios">
                {horarios.map((h) => (
                  <button
                    key={h.dataHora} type="button" disabled={!h.livre && h.dataHora !== escolhido}
                    className={`horario tnum ${escolhido === h.dataHora ? 'escolhido' : ''}`}
                    title={h.passado ? t('agenda.passou') : !h.livre ? t('agenda.ocupado') : ''}
                    onClick={() => setEscolhido(h.dataHora)}
                  >{h.hora}</button>
                ))}
              </div>
            )}
        </Campo>

        <Campo rotulo={t('agenda.motivo')}>
          <textarea className="textarea" rows={2} value={obs} onChange={(e) => setObs(e.target.value)} placeholder={t('agenda.motivoPlaceholder')} />
        </Campo>
      </div>
    </Modal>
  )
}

function proximoDiaUtil() {
  let d = hojeIso()
  const agora = new Date()
  if (agora.getHours() >= 17) d = somaDias(d, 1)
  if (new Date(d + 'T12:00').getDay() === 0) d = somaDias(d, 1)
  return d
}
