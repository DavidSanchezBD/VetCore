import { CalendarClock, CalendarDays, PawPrint, Users, TrendingUp, TrendingDown, Cake, KeyRound, Clock, Plus, ChevronRight, Activity } from 'lucide-react'
import { cmd } from '../api'
import { useApp, useDados, ir } from '../contexto'
import { useIdioma } from '../i18n'
import { Avatar, Carregando, Pet, Perfil, StatusConsulta, Vazio } from '../components/ui'
import { Area, Barras, Rosca } from '../components/Graficos'

export default function Painel() {
  const { t, hora, diaCurto, mes, relativo, especie, idade, numero } = useIdioma()
  const { usuario, sessao, online } = useApp()
  const { dados: d, carregando } = useDados(() => cmd('painel.resumo'), [], ['consulta', 'animal', 'tutor', 'veterinario'])

  const h = new Date().getHours()
  const saudacao = t(h < 12 ? 'painel.bomDia' : h < 18 ? 'painel.boaTarde' : 'painel.boaNoite')
  const primeiroNome = usuario.nome.replace(/^(Dra?\.)\s*/i, '').split(' ')[0]

  if (carregando && !d) return <Carregando />
  if (!d) return null

  const variacao = d.realizadasMesAnterior ? Math.round(((d.realizadasMes - d.realizadasMesAnterior) / d.realizadasMesAnterior) * 100) : null

  const kpis = [
    { icone: CalendarClock, cor: 'var(--accent)', bg: 'var(--accent-soft)', valor: d.consultasHoje, rotulo: t('painel.kpi.hoje'), extra: t('painel.kpi.pendentes', d.pendentesHoje), ir: 'agenda' },
    { icone: CalendarDays, cor: 'var(--accent-2)', bg: 'var(--purple-soft)', valor: d.proximos7, rotulo: t('painel.kpi.semana'), extra: t('painel.kpi.canceladas', d.canceladas30), ir: 'agenda' },
    { icone: PawPrint, cor: 'var(--green)', bg: 'var(--green-soft)', valor: d.animais, rotulo: t('painel.kpi.pacientes'), extra: t('painel.kpi.realizadasMes', d.realizadasMes), variacao, ir: 'pacientes' },
    { icone: Users, cor: 'var(--orange)', bg: 'var(--orange-soft)', valor: d.tutores, rotulo: t('painel.kpi.tutores'), extra: t('painel.kpi.veterinarios', d.veterinarios), ir: 'tutores' },
  ]

  return (
    <div className="pagina">
      <div className="cabecalho-pagina">
        <div className="grow">
          <h2>{saudacao}, {primeiroNome} 👋</h2>
          <p>{sessao.acessoAnterior ? t('painel.ultimoAcesso', relativo(sessao.acessoAnterior)) : t('painel.primeiroAcesso')}</p>
        </div>
        <button className="btn" onClick={() => ir('pacientes')}><PawPrint size={16} /> {t('painel.verPacientes')}</button>
        <button className="btn btn-primario" onClick={() => { sessionStorage.setItem('novaConsulta', '1'); ir('agenda') }}><Plus size={16} /> {t('agenda.nova')}</button>
      </div>

      {sessao.senhaExpirada && (
        <div className="banner alerta">
          <KeyRound size={18} /> <span className="grow">{t('painel.senhaAntiga', sessao.diasDesdeTrocaSenha)}</span>
          <button className="btn btn-pequeno" onClick={() => ir('configuracoes')}>{t('painel.trocarSenha')}</button>
        </div>
      )}

      <div className="grade grade-4" style={{ marginBottom: 16 }}>
        {kpis.map((k, i) => (
          <div key={i} className="card kpi" style={{ color: k.cor, cursor: 'pointer' }} onClick={() => ir(k.ir)}>
            <div className="kpi-icone" style={{ background: k.bg }}><k.icone size={21} /></div>
            <div className="kpi-valor tnum" style={{ color: 'var(--text)' }}>{numero(k.valor)}</div>
            <div className="kpi-rotulo">{k.rotulo}</div>
            <div className="kpi-extra muted">
              {k.variacao !== undefined && k.variacao !== null && (
                <span className={`badge sem-ponto ${k.variacao >= 0 ? 'b-verde' : 'b-vermelho'}`} style={{ height: 20 }}>
                  {k.variacao >= 0 ? <TrendingUp size={12} /> : <TrendingDown size={12} />} {Math.abs(k.variacao)}%
                </span>
              )}
              {k.extra}
            </div>
          </div>
        ))}
      </div>

      <div className="grade grade-painel" style={{ marginBottom: 16 }}>
        <div className="card">
          <h3 className="card-titulo"><CalendarDays size={17} className="icone" /> {t('painel.graficoSemana')}</h3>
          <Barras
            dados={d.semana.map((s, i) => ({ valor: s.total, rotulo: i === 0 ? t('painel.hoje') : diaCurto(s.data) }))}
            rotulo={t('painel.consultas')}
          />
        </div>
        <div className="card">
          <h3 className="card-titulo"><PawPrint size={17} className="icone" /> {t('painel.graficoEspecies')}</h3>
          <Rosca dados={d.especies.map((e) => ({ rotulo: especie(e.especie), valor: e.total }))} centro={d.animais} legenda={t('painel.pacientes')} />
        </div>
      </div>

      <div className="grade grade-3">
        <div className="card" style={{ gridColumn: 'span 1' }}>
          <h3 className="card-titulo">
            <Clock size={17} className="icone" /> {t('painel.proximas')}
            <button className="btn btn-fantasma btn-pequeno right" onClick={() => ir('agenda')}>{t('comum.verTudo')} <ChevronRight size={14} /></button>
          </h3>
          {d.proximas.length === 0 && <Vazio emoji="☕" titulo={t('painel.semProximas')} />}
          {d.proximas.map((c) => (
            <div key={c.id} className="lista-linha" style={{ cursor: 'pointer' }} onClick={() => ir('pacientes/' + c.animalId)}>
              <div className="hora-chip tnum">{hora(c.dataHora)}</div>
              <div className="grow" style={{ minWidth: 0 }}>
                <div className="bold ellipsis">{c.animalNome} <span className="muted" style={{ fontWeight: 400 }}>· {c.tutorNome}</span></div>
                <div className="tiny muted ellipsis">{relativo(c.dataHora)} · {c.vetNome}</div>
              </div>
              <StatusConsulta status={c.status} />
            </div>
          ))}
        </div>

        <div className="card">
          <h3 className="card-titulo"><Activity size={17} className="icone" /> {t('painel.graficoMeses')}</h3>
          <Area dados={d.meses.map((m) => ({ valor: m.total, rotulo: mes(m.mes + '-01') }))} />
          <div className="separador" />
          <h3 className="card-titulo" style={{ marginBottom: 8 }}><Cake size={17} className="icone" /> {t('painel.aniversariantes')}</h3>
          {d.aniversariantes.length === 0 && <div className="small muted">{t('painel.semAniversariantes')}</div>}
          {d.aniversariantes.slice(0, 3).map((a) => (
            <div key={a.id} className="lista-linha" style={{ cursor: 'pointer', padding: '8px 2px' }} onClick={() => ir('pacientes/' + a.id)}>
              <Pet especie={a.especie} nome={a.nome} />
              <div className="grow">
                <div className="bold">{a.nome}</div>
                <div className="tiny muted">{t('painel.fazAnos', idade(a.idadeAnos + (a.diasAteAniversario === 0 ? 0 : 1), 0))}</div>
              </div>
              <span className={`badge sem-ponto ${a.diasAteAniversario === 0 ? 'b-roxo' : 'b-cinza'}`}>
                {a.diasAteAniversario === 0 ? '🎉 ' + t('painel.hoje') : t('painel.emDias', a.diasAteAniversario)}
              </span>
            </div>
          ))}
        </div>

        <div className="card">
          <h3 className="card-titulo"><Users size={17} className="icone" /> {t('painel.equipeOnline')}<span className="badge b-verde right">{online.length}</span></h3>
          {online.map((u) => (
            <div key={u.id} className="lista-linha">
              <Avatar nome={u.nome} online />
              <div className="grow">
                <div className="bold">{u.nome}{u.id === usuario.id && <span className="muted" style={{ fontWeight: 400 }}> ({t('comum.voce')})</span>}</div>
                <Perfil perfil={u.perfil} />
              </div>
            </div>
          ))}
          <button className="btn btn-bloco" style={{ marginTop: 14 }} onClick={() => ir('equipe')}>💬 {t('painel.abrirChat')}</button>
        </div>
      </div>
    </div>
  )
}
