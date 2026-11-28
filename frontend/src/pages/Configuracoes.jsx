import { useState } from 'react'
import { KeyRound, Languages, Palette, ShieldCheck, FolderOpen, Info, Eye, EyeOff, Loader2, Moon, Sun, Server, Lock, Cpu } from 'lucide-react'
import { abrirPasta, cmd, salvarPreferencia } from '../api'
import { useApp } from '../contexto'
import { useIdioma } from '../i18n'
import { Avatar, Campo, MedidorSenha, Perfil, useAvisos } from '../components/ui'

export default function Configuracoes({ tema, setTema }) {
  const { t, erro, codigo, setIdioma, relativo } = useIdioma()
  const { toast } = useAvisos()
  const { usuario, sessao, conexao, setSessao } = useApp()
  const [s, setS] = useState({ atual: '', nova: '', confirma: '' })
  const [ver, setVer] = useState(false)
  const [salvando, setSalvando] = useState(false)

  const regras = [
    [s.nova.length >= 8, t('senha.regra.tamanho')],
    [/[a-z]/.test(s.nova) && /[A-Z]/.test(s.nova), t('senha.regra.letras')],
    [/\d/.test(s.nova), t('senha.regra.digito')],
    [/[^A-Za-z0-9\s]/.test(s.nova), t('senha.regra.simbolo')],
    [s.nova && !s.nova.toLowerCase().includes(usuario.login), t('senha.regra.login')],
  ]
  const confere = s.nova && s.nova === s.confirma

  const trocar = async (e) => {
    e.preventDefault()
    if (!confere) return toast(t('senha.naoConfere'), 'erro')
    setSalvando(true)
    try {
      await cmd('sessao.alterarSenha', { atual: s.atual, nova: s.nova })
      setS({ atual: '', nova: '', confirma: '' })
      setSessao({ ...sessao, senhaExpirada: false, diasDesdeTrocaSenha: 0 })
      toast(t('senha.alterada'))
    } catch (ex) { toast(erro(ex), 'erro') } finally { setSalvando(false) }
  }
  const mudaTema = (n) => { setTema(n); salvarPreferencia({ tema: n }); window.dispatchEvent(new Event('vetcore-tema')) }

  return (
    <div className="pagina">
      <div className="cabecalho-pagina"><div className="grow"><h2>{t('config.titulo')}</h2><p>{t('config.subtitulo')}</p></div></div>
      <div className="grade grade-2">
        <div className="col" style={{ gap: 16 }}>
          <div className="card row" style={{ gap: 16 }}>
            <Avatar nome={usuario.nome} tamanho="grande" />
            <div className="grow">
              <div className="bold" style={{ fontSize: 17 }}>{usuario.nome}</div>
              <div className="small muted mono">@{usuario.login}</div>
              <div style={{ marginTop: 6 }}><Perfil perfil={usuario.perfil} /></div>
            </div>
            <div className="small muted" style={{ textAlign: 'right' }}>{t('config.senhaTrocada')}<br /><b>{usuario.senhaAlteradaEm ? relativo(usuario.senhaAlteradaEm) : '—'}</b></div>
          </div>

          <form className="card formulario" onSubmit={trocar}>
            <h3 className="card-titulo" style={{ margin: 0 }}><KeyRound size={17} className="icone" /> {t('config.trocarSenha')}</h3>
            <Campo rotulo={t('config.senhaAtual')}>
              <input className="input" type={ver ? 'text' : 'password'} autoComplete="current-password" value={s.atual} onChange={(e) => setS({ ...s, atual: e.target.value })} />
            </Campo>
            <Campo rotulo={t('config.senhaNova')}>
              <div className="input-icone">
                <KeyRound size={16} />
                <input className="input" type={ver ? 'text' : 'password'} autoComplete="new-password" value={s.nova} onChange={(e) => setS({ ...s, nova: e.target.value })} style={{ paddingRight: 44 }} />
                <button type="button" className="btn btn-fantasma btn-icone btn-pequeno acao-direita" onClick={() => setVer(!ver)}>{ver ? <EyeOff size={15} /> : <Eye size={15} />}</button>
              </div>
              <MedidorSenha senha={s.nova} />
            </Campo>
            <div className="col" style={{ gap: 4 }}>
              {regras.map(([ok, txt], i) => <div key={i} className="small" style={{ color: ok ? 'var(--green)' : 'var(--muted)' }}>{ok ? '✓' : '○'} {txt}</div>)}
            </div>
            <Campo rotulo={t('config.senhaConfirma')} erro={s.confirma && !confere ? t('senha.naoConfere') : null}>
              <input className={`input ${s.confirma && !confere ? 'invalido' : ''}`} type={ver ? 'text' : 'password'} autoComplete="new-password" value={s.confirma} onChange={(e) => setS({ ...s, confirma: e.target.value })} />
            </Campo>
            <button className="btn btn-primario" disabled={salvando || !s.atual || !confere || regras.some(([ok]) => !ok)}>
              {salvando && <Loader2 size={16} className="girar" />} {t('config.salvarSenha')}
            </button>
          </form>
        </div>

        <div className="col" style={{ gap: 16 }}>
          <div className="card">
            <h3 className="card-titulo"><Languages size={17} className="icone" /> {t('config.idioma')}</h3>
            <div className="chips">
              {(conexao?.idiomas || []).map((i) => (
                <button key={i.codigo} className={`chip ${codigo === i.codigo ? 'ativo' : ''}`} onClick={() => setIdioma(i.codigo)}>{i.nome} <span className="tiny muted mono">{i.codigo}</span></button>
              ))}
            </div>
            <p className="tiny muted" style={{ marginBottom: 0 }}>{t('config.idiomaAjuda')}</p>
          </div>

          <div className="card">
            <h3 className="card-titulo"><Palette size={17} className="icone" /> {t('config.tema')}</h3>
            <div className="row">
              <button className={`chip ${tema === 'escuro' ? 'ativo' : ''}`} onClick={() => mudaTema('escuro')}><Moon size={14} /> {t('config.escuro')}</button>
              <button className={`chip ${tema === 'claro' ? 'ativo' : ''}`} onClick={() => mudaTema('claro')}><Sun size={14} /> {t('config.claro')}</button>
            </div>
          </div>

          <div className="card">
            <h3 className="card-titulo"><ShieldCheck size={17} className="icone" /> {t('config.seguranca')}</h3>
            <div className="col small" style={{ gap: 10 }}>
              <div className="row"><Server size={15} className="muted" /> <span className="muted" style={{ width: 150 }}>{t('config.servidor')}</span> <span className="mono">{conexao.host}:{conexao.porta}</span></div>
              <div className="row"><Lock size={15} className="muted" /> <span className="muted" style={{ width: 150 }}>{t('config.cifra')}</span> {conexao.cifra}</div>
              <div className="row"><Cpu size={15} className="muted" /> <span className="muted" style={{ width: 150 }}>{t('config.chave')}</span> <span className="mono">{conexao.impressaoDigital}</span></div>
            </div>
            <p className="tiny muted" style={{ marginBottom: 0 }}>{t('config.segurancaTexto')}</p>
          </div>

          <div className="card">
            <h3 className="card-titulo"><FolderOpen size={17} className="icone" /> {t('config.relatorios')}</h3>
            <div className="row">
              <span className="small mono muted grow ellipsis">{conexao.pastaRelatorios}</span>
              <button className="btn btn-pequeno" onClick={() => abrirPasta()}><FolderOpen size={14} /> {t('config.abrirPasta')}</button>
            </div>
          </div>

          <div className="card">
            <h3 className="card-titulo"><Info size={17} className="icone" /> {t('config.sobre')}</h3>
            <p className="small" style={{ marginTop: 0, color: 'var(--text-2)' }}>{t('config.sobreTexto')}</p>
            <div className="row wrap" style={{ gap: 8 }}>
              {['David Sanchez Bittencourt Daniel', 'Kauã Bueno Marcatto Ortega', 'Mateus Yuji Ohira'].map((n) => (
                <div key={n} className="row" style={{ gap: 8 }}><Avatar nome={n} tamanho="pequeno" /><span className="small">{n}</span></div>
              ))}
            </div>
            <p className="tiny muted" style={{ marginBottom: 0 }}>VetCore {conexao.versao} · ECM251 · IMT 2026</p>
          </div>
        </div>
      </div>
    </div>
  )
}
