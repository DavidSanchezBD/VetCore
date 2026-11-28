import { useEffect, useState } from 'react'
import { Plus, Search, Pencil, Trash2, FileDown, Mail, Phone, X, PawPrint, IdCard } from 'lucide-react'
import { cmd, exportar } from '../api'
import { useDados, ir } from '../contexto'
import { useIdioma } from '../i18n'
import { Avatar, Carregando, Gaveta, Pet, Vazio, useAvisos } from '../components/ui'
import { FormAnimal, FormTutor } from './Formularios'

export default function Tutores() {
  const { t, erro } = useIdioma()
  const { toast, confirmar } = useAvisos()
  const [busca, setBusca] = useState('')
  const [form, setForm] = useState(null)       // null | {} (novo) | tutor
  const [aberto, setAberto] = useState(null)
  const { dados, carregando, recarregar } = useDados(() => cmd('tutores.listar', { busca }), [busca], ['tutor', 'animal'])

  // aberto pela paleta de busca (Ctrl+K)
  useEffect(() => {
    const abrir = () => {
      const id = sessionStorage.getItem('abrirTutor')
      if (id) { sessionStorage.removeItem('abrirTutor'); setAberto(Number(id)) }
    }
    abrir()
    window.addEventListener('vetcore-abrir-tutor', abrir)
    return () => window.removeEventListener('vetcore-abrir-tutor', abrir)
  }, [])

  const excluir = async (x) => {
    if (!(await confirmar({ titulo: t('tutores.excluirTitulo'), texto: t('tutores.excluirTexto', x.nome), confirmar: t('comum.excluir'), perigo: true }))) return
    try {
      await cmd('tutores.excluir', { id: x.id })
      toast(t('comum.excluido'))
      recarregar(true)
    } catch (e) { toast(erro(e), 'erro') }
  }
  const exportarLista = async () => {
    try {
      const r = await exportar({ tipo: 'tutores' })
      toast(t('exportar.ok', r.nome), 'sucesso', t('exportar.titulo'))
    } catch (e) { toast(erro(e), 'erro') }
  }

  return (
    <div className="pagina">
      <div className="cabecalho-pagina">
        <div className="grow">
          <h2>{t('tutores.titulo')}</h2>
          <p>{t('tutores.subtitulo', dados?.length ?? '…')}</p>
        </div>
        <button className="btn" onClick={exportarLista}><FileDown size={16} /> {t('tutores.exportar')}</button>
        <button className="btn btn-primario" onClick={() => setForm({})}><Plus size={16} /> {t('tutores.novo')}</button>
      </div>

      <div className="input-icone" style={{ width: 360, marginBottom: 16 }}>
        <Search size={16} />
        <input className="input" placeholder={t('tutores.buscar')} value={busca} onChange={(e) => setBusca(e.target.value)} />
      </div>

      {carregando && !dados ? <Carregando /> : dados.length === 0 ? (
        <div className="card"><Vazio emoji="👤" titulo={t('tutores.vazio')} /></div>
      ) : (
        <div className="tabela-wrap">
          <table className="tabela">
            <thead>
              <tr><th>{t('tutores.nome')}</th><th>{t('tutores.cpf')}</th><th>{t('tutores.contato')}</th><th>{t('tutores.animais')}</th><th /></tr>
            </thead>
            <tbody>
              {dados.map((x) => (
                <tr key={x.id} className="clicavel" onClick={() => setAberto(x.id)}>
                  <td><div className="row"><Avatar nome={x.nome} /><span className="bold">{x.nome}</span></div></td>
                  <td className="tnum mono">{x.cpf}</td>
                  <td>
                    <div className="small tnum">{x.telefone || '—'}</div>
                    <div className="tiny muted">{x.email || '—'}</div>
                  </td>
                  <td><span className={`badge sem-ponto ${x.qtdAnimais ? 'b-azul' : 'b-cinza'}`}>🐾 {x.qtdAnimais}</span></td>
                  <td onClick={(e) => e.stopPropagation()}>
                    <div className="acoes">
                      <button className="btn btn-fantasma btn-icone btn-pequeno" title={t('comum.editar')} onClick={() => setForm(x)}><Pencil size={15} /></button>
                      <button className="btn btn-fantasma btn-icone btn-pequeno" title={t('comum.excluir')} onClick={() => excluir(x)}><Trash2 size={15} /></button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {form && <FormTutor tutor={form.id ? form : null} aoFechar={() => setForm(null)} aoSalvar={() => { setForm(null); recarregar(true) }} />}
      {aberto && <DetalheTutor id={aberto} aoFechar={() => setAberto(null)} aoEditar={(x) => setForm(x)} />}
    </div>
  )
}

function DetalheTutor({ id, aoFechar, aoEditar }) {
  const { t, idade, especie } = useIdioma()
  const [novoAnimal, setNovoAnimal] = useState(false)
  const { dados: x, recarregar } = useDados(() => cmd('tutores.obter', { id }), [id], ['tutor', 'animal'])
  return (
    <Gaveta aoFechar={aoFechar}>
      {!x ? <Carregando /> : (
        <>
          <div className="modal-cab">
            <Avatar nome={x.nome} tamanho="grande" />
            <div className="grow">
              <h3 style={{ margin: 0, fontSize: 19 }}>{x.nome}</h3>
              <div className="small muted">{t('tutores.tutorDesde')}</div>
            </div>
            <button className="btn btn-pequeno" onClick={() => aoEditar(x)}><Pencil size={14} /> {t('comum.editar')}</button>
            <button className="btn btn-fantasma btn-icone btn-pequeno" onClick={aoFechar}><X size={18} /></button>
          </div>
          <div className="modal-corpo" style={{ flex: 1 }}>
            <div className="card col" style={{ gap: 12, marginBottom: 18 }}>
              <div className="row"><IdCard size={16} className="muted" /> <span className="muted small" style={{ width: 80 }}>CPF</span> <span className="mono">{x.cpf}</span></div>
              <div className="row"><Phone size={16} className="muted" /> <span className="muted small" style={{ width: 80 }}>{t('tutores.telefone')}</span> <span className="tnum">{x.telefone || '—'}</span></div>
              <div className="row"><Mail size={16} className="muted" /> <span className="muted small" style={{ width: 80 }}>E-mail</span> {x.email ? <a href={`mailto:${x.email}`}>{x.email}</a> : '—'}</div>
            </div>
            <div className="row" style={{ marginBottom: 10 }}>
              <h4 style={{ margin: 0 }} className="row"><PawPrint size={16} /> {t('tutores.seusAnimais')} ({x.animais.length})</h4>
              <button className="btn btn-pequeno right" onClick={() => setNovoAnimal(true)}><Plus size={14} /> {t('pacientes.novo')}</button>
            </div>
            {x.animais.length === 0 && <div className="small muted card center">{t('tutores.semAnimais')}</div>}
            {x.animais.map((a) => (
              <div key={a.id} className="card row" style={{ marginBottom: 8, padding: 12, cursor: 'pointer' }} onClick={() => { aoFechar(); ir('pacientes/' + a.id) }}>
                <Pet especie={a.especie} nome={a.nome} />
                <div className="grow">
                  <div className="bold">{a.nome}</div>
                  <div className="tiny muted">{especie(a.especie)} · {a.raca || '—'} · {idade(a.idadeAnos, a.idadeMeses)}</div>
                </div>
              </div>
            ))}
          </div>
          {novoAnimal && <FormAnimal tutorFixo={x} aoFechar={() => setNovoAnimal(false)} aoSalvar={() => { setNovoAnimal(false); recarregar(true) }} />}
        </>
      )}
    </Gaveta>
  )
}
