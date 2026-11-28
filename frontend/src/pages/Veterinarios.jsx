import { useState } from 'react'
import { Plus, Search, Pencil, Trash2, CalendarClock, BadgeCheck } from 'lucide-react'
import { cmd } from '../api'
import { useApp, useDados } from '../contexto'
import { useIdioma } from '../i18n'
import { Avatar, Carregando, Vazio, useAvisos } from '../components/ui'
import { FormVet } from './Formularios'

export default function Veterinarios() {
  const { t, erro } = useIdioma()
  const { toast, confirmar } = useAvisos()
  const { pode, online } = useApp()
  const [busca, setBusca] = useState('')
  const [form, setForm] = useState(null)
  const { dados, carregando, recarregar } = useDados(() => cmd('veterinarios.listar', { busca }), [busca], ['veterinario', 'consulta'])
  const admin = pode('ADMIN')

  const excluir = async (v) => {
    if (!(await confirmar({ titulo: t('vets.excluirTitulo'), texto: t('vets.excluirTexto', v.nome), confirmar: t('comum.excluir'), perigo: true }))) return
    try {
      await cmd('veterinarios.excluir', { id: v.id })
      toast(t('comum.excluido'))
      recarregar(true)
    } catch (e) { toast(erro(e), 'erro') }
  }

  return (
    <div className="pagina">
      <div className="cabecalho-pagina">
        <div className="grow">
          <h2>{t('vets.titulo')}</h2>
          <p>{t('vets.subtitulo', dados?.length ?? '…')}</p>
        </div>
        {admin && <button className="btn btn-primario" onClick={() => setForm({})}><Plus size={16} /> {t('vets.novo')}</button>}
      </div>
      <div className="input-icone" style={{ width: 340, marginBottom: 18 }}>
        <Search size={16} />
        <input className="input" placeholder={t('vets.buscar')} value={busca} onChange={(e) => setBusca(e.target.value)} />
      </div>
      {carregando && !dados ? <Carregando /> : dados.length === 0 ? <div className="card"><Vazio emoji="🩺" titulo={t('vets.vazio')} /></div> : (
        <div className="grade-pets">
          {dados.map((v) => (
            <div key={v.id} className="card col" style={{ gap: 14 }}>
              <div className="row">
                <Avatar nome={v.nome} tamanho="grande" online={online.some((u) => u.nome === v.nome)} />
                <div className="grow" style={{ minWidth: 0 }}>
                  <div className="bold ellipsis" style={{ fontSize: 15.5 }}>{v.nome}</div>
                  <div className="small muted row" style={{ gap: 4 }}><BadgeCheck size={14} style={{ color: 'var(--accent)' }} /> <span className="mono">{v.crmv}</span></div>
                </div>
              </div>
              <div className="row">
                <span className="badge sem-ponto b-roxo">{v.especialidade || t('vets.semEspecialidade')}</span>
                <span className="badge sem-ponto b-cinza right"><CalendarClock size={12} /> {t('vets.hoje', v.consultasHoje)}</span>
              </div>
              {admin && (
                <div className="row" style={{ gap: 6 }}>
                  <button className="btn btn-pequeno grow" onClick={() => setForm(v)}><Pencil size={14} /> {t('comum.editar')}</button>
                  <button className="btn btn-pequeno btn-perigo btn-icone" onClick={() => excluir(v)} title={t('comum.excluir')}><Trash2 size={14} /></button>
                </div>
              )}
            </div>
          ))}
        </div>
      )}
      {form && <FormVet vet={form.id ? form : null} aoFechar={() => setForm(null)} aoSalvar={() => { setForm(null); recarregar(true) }} />}
    </div>
  )
}
