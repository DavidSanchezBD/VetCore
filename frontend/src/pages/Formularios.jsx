import { useEffect, useState } from 'react'
import { Loader2, PawPrint, UserPlus, Stethoscope } from 'lucide-react'
import { cmd } from '../api'
import { useIdioma } from '../i18n'
import { Campo, ESPECIES, Modal, cpfValido, emojiDe, hojeIso, mascaraCpf, mascaraTelefone, useAvisos } from '../components/ui'

/** Cadastro/edicao de tutor, com mascara e validacao de CPF tambem no navegador. */
export function FormTutor({ tutor, aoFechar, aoSalvar }) {
  const { t, erro } = useIdioma()
  const { toast } = useAvisos()
  const [f, setF] = useState({ nome: tutor?.nome || '', cpf: tutor?.cpf || '', telefone: tutor?.telefone || '', email: tutor?.email || '' })
  const [tocado, setTocado] = useState({})
  const [salvando, setSalvando] = useState(false)
  const erros = {
    nome: !f.nome.trim() && t('form.obrigatorio'),
    cpf: !cpfValido(f.cpf) && t('erro.cpf.invalido'),
    telefone: f.telefone && f.telefone.replace(/\D/g, '').length < 10 && t('erro.telefone.invalido'),
    email: f.email && !/^[\w.+-]+@[\w-]+(\.[\w-]+)+$/.test(f.email) && t('erro.email.invalido'),
  }
  const valido = !Object.values(erros).some(Boolean)

  const salvar = async (e) => {
    e.preventDefault()
    setTocado({ nome: 1, cpf: 1, telefone: 1, email: 1 })
    if (!valido) return
    setSalvando(true)
    try {
      const r = await cmd('tutores.salvar', { id: tutor?.id, ...f })
      toast(t(tutor ? 'tutores.atualizado' : 'tutores.cadastrado', r.nome))
      aoSalvar?.(r)
    } catch (ex) {
      toast(erro(ex), 'erro')
    } finally {
      setSalvando(false)
    }
  }
  const campo = (k) => ({ value: f[k], onBlur: () => setTocado({ ...tocado, [k]: 1 }), className: `input ${tocado[k] && erros[k] ? 'invalido' : ''}` })

  return (
    <Modal titulo={t(tutor ? 'tutores.editar' : 'tutores.novo')} icone={<UserPlus size={20} style={{ color: 'var(--accent)' }} />} aoFechar={aoFechar}
      rodape={<><button className="btn" onClick={aoFechar}>{t('comum.cancelar')}</button><button className="btn btn-primario" onClick={salvar} disabled={salvando}>{salvando && <Loader2 size={16} className="girar" />} {t('comum.salvar')}</button></>}>
      <form className="formulario formulario-2" onSubmit={salvar}>
        <Campo rotulo={t('tutores.nome') + ' *'} className="span-2" erro={tocado.nome && erros.nome}>
          <input autoFocus {...campo('nome')} onChange={(e) => setF({ ...f, nome: e.target.value })} />
        </Campo>
        <Campo rotulo={t('tutores.cpf') + ' *'} erro={tocado.cpf && erros.cpf}>
          <input {...campo('cpf')} className={campo('cpf').className + ' tnum'} placeholder="000.000.000-00" onChange={(e) => setF({ ...f, cpf: mascaraCpf(e.target.value) })} />
        </Campo>
        <Campo rotulo={t('tutores.telefone')} erro={tocado.telefone && erros.telefone}>
          <input {...campo('telefone')} className={campo('telefone').className + ' tnum'} placeholder="(11) 90000-0000" onChange={(e) => setF({ ...f, telefone: mascaraTelefone(e.target.value) })} />
        </Campo>
        <Campo rotulo={t('tutores.email')} className="span-2" erro={tocado.email && erros.email}>
          <input type="email" {...campo('email')} placeholder="nome@email.com" onChange={(e) => setF({ ...f, email: e.target.value })} />
        </Campo>
        <button hidden />
      </form>
    </Modal>
  )
}

/** Cadastro/edicao de animal. O tutor e escolhido numa lista com busca. */
export function FormAnimal({ animal, tutorFixo, aoFechar, aoSalvar }) {
  const { t, erro, especie: nomeEspecie, idade } = useIdioma()
  const { toast } = useAvisos()
  const [f, setF] = useState({
    nome: animal?.nome || '', especie: animal?.especie || 'Cachorro', raca: animal?.raca || '',
    peso: animal?.peso ? String(animal.peso).replace('.', ',') : '', dataNascimento: animal?.dataNascimento || '',
    tutorId: animal?.tutorId || tutorFixo?.id || '',
  })
  const [tutores, setTutores] = useState([])
  const [salvando, setSalvando] = useState(false)

  useEffect(() => { if (!tutorFixo) cmd('tutores.listar', { busca: '' }).then(setTutores).catch(() => {}) }, [tutorFixo])

  // idade calculada na hora a partir da data (so para mostrar)
  let idadeTxt = ''
  if (f.dataNascimento) {
    const n = new Date(f.dataNascimento + 'T12:00')
    const h = new Date()
    let meses = (h.getFullYear() - n.getFullYear()) * 12 + h.getMonth() - n.getMonth() - (h.getDate() < n.getDate() ? 1 : 0)
    if (meses >= 0) idadeTxt = idade(Math.floor(meses / 12), meses % 12)
  }

  const salvar = async (e) => {
    e?.preventDefault()
    if (!f.nome.trim() || !f.tutorId) return toast(t('form.preencha'), 'erro')
    setSalvando(true)
    try {
      const r = await cmd('animais.salvar', { id: animal?.id, ...f })
      toast(t(animal ? 'pacientes.atualizado' : 'pacientes.cadastrado', r.nome))
      aoSalvar?.(r)
    } catch (ex) {
      toast(erro(ex), 'erro')
    } finally {
      setSalvando(false)
    }
  }
  const especies = ESPECIES.includes(f.especie) ? ESPECIES : [f.especie, ...ESPECIES]

  return (
    <Modal titulo={t(animal ? 'pacientes.editar' : 'pacientes.novo')} icone={<PawPrint size={20} style={{ color: 'var(--accent)' }} />} aoFechar={aoFechar} tamanho="medio"
      rodape={<><button className="btn" onClick={aoFechar}>{t('comum.cancelar')}</button><button className="btn btn-primario" onClick={salvar} disabled={salvando}>{salvando && <Loader2 size={16} className="girar" />} {t('comum.salvar')}</button></>}>
      <form className="formulario formulario-2" onSubmit={salvar}>
        <Campo rotulo={t('pacientes.especie')} className="span-2">
          <div className="chips">
            {especies.map((es) => (
              <button type="button" key={es} className={`chip ${f.especie === es ? 'ativo' : ''}`} onClick={() => setF({ ...f, especie: es })}>{emojiDe(es)} {nomeEspecie(es)}</button>
            ))}
          </div>
        </Campo>
        <Campo rotulo={t('pacientes.nome') + ' *'}><input className="input" autoFocus value={f.nome} onChange={(e) => setF({ ...f, nome: e.target.value })} /></Campo>
        <Campo rotulo={t('pacientes.raca')}><input className="input" value={f.raca} onChange={(e) => setF({ ...f, raca: e.target.value })} /></Campo>
        <Campo rotulo={t('pacientes.peso')}><input className="input tnum" inputMode="decimal" value={f.peso} onChange={(e) => setF({ ...f, peso: e.target.value.replace(/[^\d.,]/g, '') })} placeholder="0,0" /></Campo>
        <Campo rotulo={t('pacientes.nascimento')} ajuda={idadeTxt && `${t('pacientes.idade')}: ${idadeTxt}`}>
          <input type="date" className="input" max={hojeIso()} value={f.dataNascimento} onChange={(e) => setF({ ...f, dataNascimento: e.target.value })} />
        </Campo>
        <Campo rotulo={t('pacientes.tutor') + ' *'} className="span-2">
          {tutorFixo ? <input className="input" disabled value={tutorFixo.nome} /> : (
            <select className="select" value={f.tutorId} onChange={(e) => setF({ ...f, tutorId: e.target.value })}>
              <option value="">{t('pacientes.escolhaTutor')}</option>
              {tutores.map((x) => <option key={x.id} value={x.id}>{x.nome} · {x.cpf}</option>)}
            </select>
          )}
        </Campo>
        <button hidden />
      </form>
    </Modal>
  )
}

/** Cadastro/edicao de veterinario (so administrador). */
export function FormVet({ vet, aoFechar, aoSalvar }) {
  const { t, erro } = useIdioma()
  const { toast } = useAvisos()
  const [f, setF] = useState({ nome: vet?.nome || '', crmv: vet?.crmv || 'CRMV-SP ', especialidade: vet?.especialidade || '' })
  const [salvando, setSalvando] = useState(false)
  const salvar = async (e) => {
    e?.preventDefault()
    setSalvando(true)
    try {
      const r = await cmd('veterinarios.salvar', { id: vet?.id, ...f })
      toast(t('comum.salvo'))
      aoSalvar?.(r)
    } catch (ex) { toast(erro(ex), 'erro') } finally { setSalvando(false) }
  }
  return (
    <Modal titulo={t(vet ? 'vets.editar' : 'vets.novo')} icone={<Stethoscope size={20} style={{ color: 'var(--accent)' }} />} aoFechar={aoFechar}
      rodape={<><button className="btn" onClick={aoFechar}>{t('comum.cancelar')}</button><button className="btn btn-primario" onClick={salvar} disabled={salvando || !f.nome.trim() || f.crmv.trim().length < 5}>{t('comum.salvar')}</button></>}>
      <form className="formulario" onSubmit={salvar}>
        <Campo rotulo={t('vets.nome') + ' *'}><input className="input" autoFocus value={f.nome} onChange={(e) => setF({ ...f, nome: e.target.value })} /></Campo>
        <div className="formulario formulario-2">
          <Campo rotulo="CRMV *"><input className="input" value={f.crmv} onChange={(e) => setF({ ...f, crmv: e.target.value.toUpperCase() })} /></Campo>
          <Campo rotulo={t('vets.especialidade')}><input className="input" value={f.especialidade} onChange={(e) => setF({ ...f, especialidade: e.target.value })} /></Campo>
        </div>
        <button hidden />
      </form>
    </Modal>
  )
}
