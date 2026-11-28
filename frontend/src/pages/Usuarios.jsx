import { useEffect, useState } from 'react'
import { Plus, Pencil, Trash2, KeyRound, ShieldCheck, Copy, Lock, Loader2 } from 'lucide-react'
import { cmd } from '../api'
import { useApp, useDados } from '../contexto'
import { useIdioma } from '../i18n'
import { Avatar, Campo, Carregando, MedidorSenha, Modal, Perfil, Vazio, useAvisos } from '../components/ui'

export default function Usuarios() {
  const { t, erro, relativo, dataHora } = useIdioma()
  const { toast, confirmar } = useAvisos()
  const { usuario, pode, online } = useApp()
  const [form, setForm] = useState(null)
  const [temporaria, setTemporaria] = useState(null)
  const { dados, carregando, recarregar } = useDados(() => cmd('usuarios.listar'), [])

  if (!pode('ADMIN')) return <div className="pagina"><div className="card"><Vazio emoji="🔒" titulo={t('erro.permissao')} /></div></div>

  const redefinir = async (u) => {
    if (!(await confirmar({ titulo: t('usuarios.redefinirTitulo'), texto: t('usuarios.redefinirTexto', u.nome), confirmar: t('usuarios.redefinir') }))) return
    try { setTemporaria(await cmd('usuarios.redefinirSenha', { id: u.id })); recarregar(true) } catch (e) { toast(erro(e), 'erro') }
  }
  const excluir = async (u) => {
    if (!(await confirmar({ titulo: t('usuarios.excluirTitulo'), texto: t('usuarios.excluirTexto', u.nome), confirmar: t('comum.excluir'), perigo: true }))) return
    try { await cmd('usuarios.excluir', { id: u.id }); toast(t('comum.excluido')); recarregar(true) } catch (e) { toast(erro(e), 'erro') }
  }

  return (
    <div className="pagina">
      <div className="cabecalho-pagina">
        <div className="grow">
          <h2>{t('usuarios.titulo')}</h2>
          <p>{t('usuarios.subtitulo')}</p>
        </div>
        <button className="btn btn-primario" onClick={() => setForm({})}><Plus size={16} /> {t('usuarios.novo')}</button>
      </div>
      <div className="banner info"><ShieldCheck size={18} /> {t('usuarios.seguranca')}</div>
      {carregando && !dados ? <Carregando /> : (
        <div className="tabela-wrap">
          <table className="tabela">
            <thead><tr><th>{t('usuarios.usuario')}</th><th>{t('usuarios.perfil')}</th><th>{t('usuarios.situacao')}</th><th>{t('usuarios.ultimoAcesso')}</th><th>{t('usuarios.senhaAlterada')}</th><th /></tr></thead>
            <tbody>
              {dados.map((u) => (
                <tr key={u.id}>
                  <td>
                    <div className="row">
                      <Avatar nome={u.nome} online={online.some((o) => o.id === u.id)} />
                      <div><div className="bold">{u.nome}{u.id === usuario.id && <span className="muted" style={{ fontWeight: 400 }}> ({t('comum.voce')})</span>}</div><div className="tiny muted mono">@{u.login}</div></div>
                    </div>
                  </td>
                  <td><Perfil perfil={u.perfil} /></td>
                  <td>
                    {u.bloqueado ? <span className="badge b-laranja"><Lock size={11} /> {t('usuarios.bloqueado')}</span>
                      : u.ativo ? <span className="badge b-verde">{t('usuarios.ativo')}</span> : <span className="badge b-cinza">{t('usuarios.inativo')}</span>}
                  </td>
                  <td className="small" title={u.ultimoAcesso ? dataHora(u.ultimoAcesso) : ''}>{u.ultimoAcesso ? relativo(u.ultimoAcesso) : <span className="muted">{t('usuarios.nunca')}</span>}</td>
                  <td className="small muted">{u.senhaAlteradaEm ? relativo(u.senhaAlteradaEm) : '—'}</td>
                  <td>
                    <div className="acoes">
                      <button className="btn btn-fantasma btn-icone btn-pequeno" title={t('comum.editar')} onClick={() => setForm(u)}><Pencil size={15} /></button>
                      <button className="btn btn-fantasma btn-icone btn-pequeno" title={t('usuarios.redefinir')} onClick={() => redefinir(u)}><KeyRound size={15} /></button>
                      {u.id !== usuario.id && <button className="btn btn-fantasma btn-icone btn-pequeno" title={t('comum.excluir')} onClick={() => excluir(u)}><Trash2 size={15} /></button>}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {form && <FormUsuario u={form.id ? form : null} aoFechar={() => setForm(null)} aoSalvar={(r) => { setForm(null); recarregar(true); if (r.senhaTemporaria) setTemporaria(r) }} />}
      {temporaria && <SenhaTemporaria dados={temporaria} aoFechar={() => setTemporaria(null)} />}
    </div>
  )
}

function FormUsuario({ u, aoFechar, aoSalvar }) {
  const { t, erro } = useIdioma()
  const { toast } = useAvisos()
  const [f, setF] = useState({ nome: u?.nome || '', login: u?.login || '', perfil: u?.perfil || 'RECEPCAO', veterinarioId: u?.veterinarioId || '', ativo: u ? u.ativo : true, senha: '' })
  const [vets, setVets] = useState([])
  const [salvando, setSalvando] = useState(false)
  useEffect(() => { cmd('veterinarios.listar').then(setVets).catch(() => {}) }, [])

  const salvar = async (e) => {
    e?.preventDefault()
    setSalvando(true)
    try {
      const r = await cmd('usuarios.salvar', { id: u?.id, ...f, ativo: f.ativo })
      toast(t('comum.salvo'))
      aoSalvar(r)
    } catch (ex) { toast(erro(ex), 'erro') } finally { setSalvando(false) }
  }
  return (
    <Modal titulo={t(u ? 'usuarios.editar' : 'usuarios.novo')} aoFechar={aoFechar} icone={<ShieldCheck size={20} style={{ color: 'var(--accent)' }} />}
      rodape={<><button className="btn" onClick={aoFechar}>{t('comum.cancelar')}</button><button className="btn btn-primario" disabled={salvando} onClick={salvar}>{salvando && <Loader2 size={16} className="girar" />} {t('comum.salvar')}</button></>}>
      <form className="formulario formulario-2" onSubmit={salvar}>
        <Campo rotulo={t('usuarios.nome')} className="span-2"><input className="input" autoFocus value={f.nome} onChange={(e) => setF({ ...f, nome: e.target.value })} /></Campo>
        <Campo rotulo={t('usuarios.login')} ajuda={t('usuarios.loginAjuda')}><input className="input mono" value={f.login} onChange={(e) => setF({ ...f, login: e.target.value.toLowerCase().replace(/[^a-z0-9._-]/g, '') })} /></Campo>
        <Campo rotulo={t('usuarios.perfil')}>
          <select className="select" value={f.perfil} onChange={(e) => setF({ ...f, perfil: e.target.value })}>
            {['ADMIN', 'VETERINARIO', 'RECEPCAO'].map((p) => <option key={p} value={p}>{t('perfil.' + p)}</option>)}
          </select>
        </Campo>
        {f.perfil === 'VETERINARIO' && (
          <Campo rotulo={t('usuarios.vinculo')} className="span-2">
            <select className="select" value={f.veterinarioId} onChange={(e) => setF({ ...f, veterinarioId: e.target.value })}>
              <option value="">—</option>
              {(vets || []).map((v) => <option key={v.id} value={v.id}>{v.nome} · {v.crmv}</option>)}
            </select>
          </Campo>
        )}
        {!u && (
          <Campo rotulo={t('usuarios.senhaInicial')} className="span-2" ajuda={t('usuarios.senhaInicialAjuda')}>
            <input className="input" type="password" autoComplete="new-password" value={f.senha} onChange={(e) => setF({ ...f, senha: e.target.value })} />
            {f.senha && <MedidorSenha senha={f.senha} />}
          </Campo>
        )}
        {u && (
          <label className="row span-2" style={{ cursor: 'pointer' }}>
            <input type="checkbox" checked={f.ativo} onChange={(e) => setF({ ...f, ativo: e.target.checked })} /> {t('usuarios.contaAtiva')}
          </label>
        )}
        <button hidden />
      </form>
    </Modal>
  )
}

function SenhaTemporaria({ dados, aoFechar }) {
  const { t } = useIdioma()
  const { toast } = useAvisos()
  const copiar = async () => {
    try { await navigator.clipboard.writeText(dados.senhaTemporaria); toast(t('usuarios.copiada')) } catch { /* sem permissao */ }
  }
  return (
    <Modal titulo={t('usuarios.temporariaTitulo')} aoFechar={aoFechar} icone={<KeyRound size={20} style={{ color: 'var(--green)' }} />}
      rodape={<button className="btn btn-primario" onClick={aoFechar}>{t('comum.ok')}</button>}>
      <p style={{ marginTop: 0 }}>{t('usuarios.temporariaTexto', dados.login)}</p>
      <div className="row card" style={{ background: 'var(--surface-2)' }}>
        <span className="mono grow" style={{ fontSize: 20, letterSpacing: '0.08em' }}>{dados.senhaTemporaria}</span>
        <button className="btn btn-pequeno" onClick={copiar}><Copy size={14} /> {t('usuarios.copiar')}</button>
      </div>
      <p className="tiny muted">{t('usuarios.temporariaAviso')}</p>
    </Modal>
  )
}
