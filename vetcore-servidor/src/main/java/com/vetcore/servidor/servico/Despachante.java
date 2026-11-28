package com.vetcore.servidor.servico;

import com.vetcore.comum.Mensagem;
import com.vetcore.comum.Protocolo;
import com.vetcore.servidor.dao.AnimalDAO;
import com.vetcore.servidor.dao.ChatDAO;
import com.vetcore.servidor.dao.ConsultaDAO;
import com.vetcore.servidor.dao.PainelDAO;
import com.vetcore.servidor.dao.PrescricaoDAO;
import com.vetcore.servidor.dao.TutorDAO;
import com.vetcore.servidor.dao.UsuarioDAO;
import com.vetcore.servidor.dao.VeterinarioDAO;
import com.vetcore.servidor.log.Auditoria;
import com.vetcore.servidor.modelo.Animal;
import com.vetcore.servidor.modelo.Consulta;
import com.vetcore.servidor.modelo.Prescricao;
import com.vetcore.servidor.modelo.Tutor;
import com.vetcore.servidor.modelo.Usuario;
import com.vetcore.servidor.modelo.Usuario.Perfil;
import com.vetcore.servidor.modelo.Veterinario;
import com.vetcore.servidor.rede.AtendenteCliente;
import com.vetcore.servidor.rede.ServidorVetCore;
import com.vetcore.servidor.rede.Sessao;
import com.vetcore.servidor.seguranca.Senhas;
import com.vetcore.servidor.util.Datas;
import com.vetcore.servidor.util.Validadores;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;

/**
 * Recebe cada requisicao vinda do socket, confere a permissao do usuario logado,
 * aplica as regras de negocio e chama os DAOs. Devolve sempre uma Mensagem de
 * resposta (ok + dados, ou erro com a chave de traducao).
 *
 * Perfis:
 *   ADMIN       -> tudo, inclusive usuarios;
 *   VETERINARIO -> atendimento clinico (diagnostico e prescricoes);
 *   RECEPCAO    -> cadastros e agenda, sem diagnostico nem prescricao.
 */
public class Despachante
{   private final ServidorVetCore servidor;
    private final TutorDAO tutores = new TutorDAO();
    private final AnimalDAO animais = new AnimalDAO();
    private final VeterinarioDAO veterinarios = new VeterinarioDAO();
    private final ConsultaDAO consultas = new ConsultaDAO();
    private final PrescricaoDAO prescricoes = new PrescricaoDAO();
    private final UsuarioDAO usuarios = new UsuarioDAO();
    private final ChatDAO chat = new ChatDAO();
    private final PainelDAO painel = new PainelDAO();

    public Despachante(ServidorVetCore servidor)
    {   this.servidor = servidor;
    }

    public Mensagem processar(Mensagem req, AtendenteCliente atendente)
    {   Sessao s = atendente.getSessao();
        String cmd = req.getComando() == null ? "" : req.getComando();
        try
        {   if (!cmd.equals("sessao.login") && !cmd.equals("sistema.ping") && !s.logado())
                throw new ErroNegocio("erro.naoLogado");
            Object dados = executa(cmd, req, s, atendente);
            return Mensagem.resposta(req.getId(), dados);
        }
        catch (ErroNegocio e)
        {   return Mensagem.erro(req.getId(), e.getMessage());
        }
        catch (IllegalArgumentException e)
        {   String m = e.getMessage();
            return Mensagem.erro(req.getId(), m != null && m.startsWith("erro.") ? m : "erro.parametro");
        }
        catch (SQLIntegrityConstraintViolationException e)
        {   String m = e.getMessage() == null ? "" : e.getMessage();
            return Mensagem.erro(req.getId(), m.contains("Duplicate") ? "erro.duplicado" : "erro.emUso");
        }
        catch (SQLException e)
        {   Auditoria.registrar(s.getOrigem(), s.nomeUsuario(), Auditoria.Tipo.ERRO, cmd, "SQL: " + e.getMessage());
            return Mensagem.erro(req.getId(), "erro.banco");
        }
        catch (RuntimeException e)
        {   Auditoria.registrar(s.getOrigem(), s.nomeUsuario(), Auditoria.Tipo.ERRO, cmd, e.toString());
            return Mensagem.erro(req.getId(), "erro.interno");
        }
    }

    private Object executa(String cmd, Mensagem r, Sessao s, AtendenteCliente a) throws SQLException
    {   switch (cmd)
        {   case "sistema.ping":            return "pong";
            // ----------------------------------------------------- sessao
            case "sessao.login":            return login(r, s, a);
            case "sessao.logout":           return logout(s);
            case "sessao.alterarSenha":     return alterarSenha(r, s);
            case "sessao.forcaSenha":       return Senhas.forca(r.getParametros().get("senha"));
            // ----------------------------------------------------- painel
            case "painel.resumo":           return resumo();
            // ----------------------------------------------------- tutores
            case "tutores.listar":          return mapas(tutores.listar(r.param("busca")));
            case "tutores.obter":           return obterTutor(inteiro(r, "id"));
            case "tutores.salvar":          return salvarTutor(r, s);
            case "tutores.excluir":         return excluirTutor(r, s);
            // ----------------------------------------------------- animais
            case "animais.listar":          return mapasAnimais(animais.listar(r.param("busca"), r.param("especie"), inteiroOpc(r, "tutorId")));
            case "animais.especies":        return new ArrayList<Object>(animais.especies());
            case "animais.obter":           return obterAnimal(inteiro(r, "id"));
            case "animais.salvar":          return salvarAnimal(r, s);
            case "animais.excluir":         return excluirAnimal(r, s);
            // ----------------------------------------------------- veterinarios
            case "veterinarios.listar":     return mapasVets(veterinarios.listar(r.param("busca")));
            case "veterinarios.salvar":     exige(s, Perfil.ADMIN); return salvarVet(r, s);
            case "veterinarios.excluir":    exige(s, Perfil.ADMIN); return excluirVet(r, s);
            // ----------------------------------------------------- consultas
            case "consultas.listar":        return listarConsultas(r);
            case "consultas.obter":         return obterConsulta(inteiro(r, "id"));
            case "consultas.horarios":      return horarios(r);
            case "consultas.agendar":       return agendar(r, s);
            case "consultas.salvar":        return salvarConsulta(r, s);
            case "consultas.excluir":       exige(s, Perfil.ADMIN, Perfil.RECEPCAO); return excluirConsulta(r, s);
            // ----------------------------------------------------- prescricoes
            case "prescricoes.adicionar":   exige(s, Perfil.ADMIN, Perfil.VETERINARIO); return adicionarPrescricao(r, s);
            case "prescricoes.excluir":     exige(s, Perfil.ADMIN, Perfil.VETERINARIO); return excluirPrescricao(r, s);
            // ----------------------------------------------------- usuarios
            case "usuarios.listar":         exige(s, Perfil.ADMIN); return mapasUsuarios(usuarios.listar());
            case "usuarios.salvar":         exige(s, Perfil.ADMIN); return salvarUsuario(r, s);
            case "usuarios.redefinirSenha": exige(s, Perfil.ADMIN); return redefinirSenha(r, s);
            case "usuarios.excluir":        exige(s, Perfil.ADMIN); return excluirUsuario(r, s);
            // ----------------------------------------------------- chat e presenca
            case "chat.historico":          return new ArrayList<Object>(chat.ultimas(100));
            case "chat.enviar":             return enviarChat(r, s, a);
            case "online.listar":           return servidor.online();
            // ----------------------------------------------------- relatorios
            case "relatorios.gerar":        return Relatorios.gerar(r.param("tipo"), r, s, this);
            default:
                throw new ErroNegocio("erro.comandoDesconhecido");
        }
    }

    // =====================================================================
    //  Sessao, login e senhas
    // =====================================================================

    private Object login(Mensagem r, Sessao s, AtendenteCliente a) throws SQLException
    {   String login = r.param("login").toLowerCase();
        String senha = r.getParametros().getOrDefault("senha", "");
        LocalDateTime agora = LocalDateTime.now();
        Usuario u = login.isEmpty() ? null : usuarios.buscarPorLogin(login);

        if (u != null && u.estaBloqueado(agora))
        {   seguranca(s, login, "LOGIN_BLOQUEADO", "Conta bloqueada ate " + u.getBloqueadoAte().format(Datas.LOG));
            throw new ErroNegocio("erro.login.bloqueado");
        }
        if (u == null || !u.isAtivo() || !Senhas.confere(senha.toCharArray(), u.getSenhaHash()))
        {   // atraso crescente por conexao: atrapalha quem tenta adivinhar senhas
            s.setFalhasSeguidas(s.getFalhasSeguidas() + 1);
            dorme(Math.min(3000, 400L * s.getFalhasSeguidas()));
            if (u != null && u.isAtivo())
            {   int tentativas = u.getTentativasFalhas() + 1;
                LocalDateTime bloqueio = tentativas >= Senhas.MAX_TENTATIVAS ? agora.plusMinutes(Senhas.MINUTOS_BLOQUEIO).withNano(0) : null;
                usuarios.registrarFalha(u.getId(), bloqueio != null ? 0 : tentativas, bloqueio);
                seguranca(s, login, "LOGIN_FALHOU", "Senha incorreta (" + tentativas + "/" + Senhas.MAX_TENTATIVAS + ")");
                if (bloqueio != null)
                {   seguranca(s, login, "CONTA_BLOQUEADA", "Bloqueada por " + Senhas.MINUTOS_BLOQUEIO + " minutos");
                    throw new ErroNegocio("erro.login.bloqueado");
                }
            }
            else
                seguranca(s, login, "LOGIN_FALHOU", u == null ? "Usuario inexistente" : "Usuario inativo");
            throw new ErroNegocio("erro.login.invalido");
        }

        s.setFalhasSeguidas(0);
        usuarios.registrarAcesso(u.getId());
        LocalDateTime acessoAnterior = u.getUltimoAcesso();
        s.setUsuario(u);
        seguranca(s, login, "LOGIN", "Login aceito (" + u.getPerfil() + ")");
        servidor.avisaPresenca();

        LinkedHashMap<String, Object> d = new LinkedHashMap<>();
        d.put("usuario", u.paraMapa());
        d.put("acessoAnterior", Datas.iso(acessoAnterior));
        long diasSenha = u.getSenhaAlteradaEm() == null ? 999
                       : java.time.temporal.ChronoUnit.DAYS.between(u.getSenhaAlteradaEm().toLocalDate(), LocalDate.now());
        d.put("diasDesdeTrocaSenha", diasSenha);
        d.put("senhaExpirada", diasSenha > 90);
        d.put("impressaoDigital", com.vetcore.comum.cripto.CryptoRSA.impressaoDigital(servidor.getRsa().getChavePublica()));
        return d;
    }

    private Object logout(Sessao s)
    {   if (s.logado())
        {   seguranca(s, s.nomeUsuario(), "LOGOUT", "Saiu do sistema");
            s.setUsuario(null);
            servidor.avisaPresenca();
        }
        return true;
    }

    private Object alterarSenha(Mensagem r, Sessao s) throws SQLException
    {   Usuario u = usuarios.buscarPorId(s.getUsuario().getId());
        String atual = r.getParametros().getOrDefault("atual", "");
        String nova = r.getParametros().getOrDefault("nova", "");
        if (!Senhas.confere(atual.toCharArray(), u.getSenhaHash()))
        {   seguranca(s, u.getLogin(), "SENHA_FALHOU", "Senha atual incorreta");
            throw new ErroNegocio("erro.senha.atualIncorreta");
        }
        if (atual.equals(nova))
            throw new ErroNegocio("erro.senha.igual");
        String problema = Senhas.problemaNaSenha(nova, u.getLogin());
        if (problema != null)
            throw new ErroNegocio(problema);
        usuarios.alterarSenha(u.getId(), Senhas.gerarHash(nova.toCharArray()));
        s.setUsuario(usuarios.buscarPorId(u.getId()));
        seguranca(s, u.getLogin(), "SENHA_ALTERADA", "Senha alterada pelo proprio usuario");
        return true;
    }

    // =====================================================================
    //  Painel
    // =====================================================================

    private Object resumo() throws SQLException
    {   LinkedHashMap<String, Object> d = painel.resumo();
        LocalDate hoje = LocalDate.now();
        List<Consulta> prox = consultas.listar(hoje, hoje.plusDays(30), "agendada", 0, 0, null, false, false);
        ArrayList<Object> proximas = new ArrayList<>();
        LocalDateTime agora = LocalDateTime.now().minusMinutes(Datas.DURACAO_CONSULTA_MIN);
        for (Consulta c : prox)
            if (c.getDataHora().isAfter(agora) && proximas.size() < 6)
                proximas.add(c.paraMapa());
        d.put("proximas", proximas);
        d.put("aniversariantes", mapasAnimais(animais.aniversariantes(10)));
        d.put("online", servidor.online());
        return d;
    }

    // =====================================================================
    //  Tutores
    // =====================================================================

    private Object obterTutor(int id) throws SQLException
    {   Tutor t = tutores.buscarPorId(id);
        if (t == null)
            throw new ErroNegocio("erro.naoEncontrado");
        LinkedHashMap<String, Object> d = t.paraMapa();
        d.put("animais", mapasAnimais(animais.listar("", null, id)));
        return d;
    }

    private Object salvarTutor(Mensagem r, Sessao s) throws SQLException
    {   int id = inteiroOpc(r, "id");
        String nome = obrigatorio(r, "nome", 100);
        String cpf = r.param("cpf");
        if (!Validadores.cpfValido(cpf))
            throw new ErroNegocio("erro.cpf.invalido");
        cpf = Validadores.formataCpf(cpf);
        String tel = r.param("telefone");
        if (!Validadores.telefoneValido(tel))
            throw new ErroNegocio("erro.telefone.invalido");
        String email = r.param("email");
        if (!Validadores.emailValido(email))
            throw new ErroNegocio("erro.email.invalido");

        Tutor existente = tutores.buscarPorCpf(cpf);
        if (existente != null && existente.getId() != id)
            throw new ErroNegocio("erro.cpf.duplicado");

        Tutor t = new Tutor(nome, cpf, Validadores.formataTelefone(tel), email.isEmpty() ? null : email);
        if (id > 0)
        {   t.setId(id);
            if (!tutores.alterar(t))
                throw new ErroNegocio("erro.naoEncontrado");
        }
        else
            tutores.inserir(t);
        mudou(s, "tutor", id > 0 ? "alterar" : "inserir", t.getId(), t.getNome());
        return tutores.buscarPorId(t.getId()).paraMapa();
    }

    private Object excluirTutor(Mensagem r, Sessao s) throws SQLException
    {   int id = inteiro(r, "id");
        Tutor t = tutores.buscarPorId(id);
        if (t == null)
            throw new ErroNegocio("erro.naoEncontrado");
        if (t.getQtdAnimais() > 0)
            throw new ErroNegocio("erro.tutor.temAnimais");
        tutores.excluir(id);
        mudou(s, "tutor", "excluir", id, t.getNome());
        return true;
    }

    // =====================================================================
    //  Animais
    // =====================================================================

    private Object obterAnimal(int id) throws SQLException
    {   Animal a = animais.buscarPorId(id);
        if (a == null)
            throw new ErroNegocio("erro.naoEncontrado");
        LinkedHashMap<String, Object> d = a.paraMapa();
        Tutor t = tutores.buscarPorId(a.getTutorId());
        d.put("tutor", t == null ? null : t.paraMapa());
        ArrayList<Object> hist = new ArrayList<>();
        for (Consulta c : consultas.listar(null, null, null, 0, id, null, true, true))
            hist.add(c.paraMapa());
        d.put("consultas", hist);
        return d;
    }

    private Object salvarAnimal(Mensagem r, Sessao s) throws SQLException
    {   int id = inteiroOpc(r, "id");
        Animal a = new Animal();
        a.setId(id);
        a.setNome(obrigatorio(r, "nome", 60));
        a.setEspecie(obrigatorio(r, "especie", 40));
        a.setRaca(opcional(r, "raca", 60));
        double peso;
        try
        {   peso = r.param("peso").isEmpty() ? 0 : Double.parseDouble(r.param("peso").replace(',', '.'));
        }
        catch (NumberFormatException e)
        {   throw new ErroNegocio("erro.peso.invalido");
        }
        if (peso < 0 || peso > 999)
            throw new ErroNegocio("erro.peso.invalido");
        a.setPeso(peso);
        LocalDate nasc = Datas.data(r.param("dataNascimento"));
        if (nasc != null && (nasc.isAfter(LocalDate.now()) || nasc.isBefore(LocalDate.now().minusYears(60))))
            throw new ErroNegocio("erro.nascimento.invalido");
        a.setDataNascimento(nasc);
        int tutorId = inteiro(r, "tutorId");
        if (tutores.buscarPorId(tutorId) == null)
            throw new ErroNegocio("erro.tutor.inexistente");
        a.setTutorId(tutorId);

        if (id > 0)
        {   if (!animais.alterar(a))
                throw new ErroNegocio("erro.naoEncontrado");
        }
        else
            animais.inserir(a);
        mudou(s, "animal", id > 0 ? "alterar" : "inserir", a.getId(), a.getNome());
        return animais.buscarPorId(a.getId()).paraMapa();
    }

    private Object excluirAnimal(Mensagem r, Sessao s) throws SQLException
    {   int id = inteiro(r, "id");
        Animal a = animais.buscarPorId(id);
        if (a == null)
            throw new ErroNegocio("erro.naoEncontrado");
        if (s.getUsuario().getPerfil() == Perfil.RECEPCAO && a.getUltimaConsulta() != null)
            throw new ErroNegocio("erro.permissao");      // recepcao nao apaga prontuario com historico
        animais.excluir(id);
        mudou(s, "animal", "excluir", id, a.getNome());
        return true;
    }

    // =====================================================================
    //  Veterinarios
    // =====================================================================

    private Object salvarVet(Mensagem r, Sessao s) throws SQLException
    {   int id = inteiroOpc(r, "id");
        Veterinario v = new Veterinario(obrigatorio(r, "nome", 100), obrigatorio(r, "crmv", 20).toUpperCase(),
                                        opcional(r, "especialidade", 80));
        if (id > 0)
        {   v.setId(id);
            if (!veterinarios.alterar(v))
                throw new ErroNegocio("erro.naoEncontrado");
        }
        else
            veterinarios.inserir(v);
        mudou(s, "veterinario", id > 0 ? "alterar" : "inserir", v.getId(), v.getNome());
        return veterinarios.buscarPorId(v.getId()).paraMapa();
    }

    private Object excluirVet(Mensagem r, Sessao s) throws SQLException
    {   int id = inteiro(r, "id");
        Veterinario v = veterinarios.buscarPorId(id);
        if (v == null)
            throw new ErroNegocio("erro.naoEncontrado");
        try
        {   veterinarios.excluir(id);
        }
        catch (SQLIntegrityConstraintViolationException e)
        {   throw new ErroNegocio("erro.vet.temConsultas");
        }
        mudou(s, "veterinario", "excluir", id, v.getNome());
        return true;
    }

    // =====================================================================
    //  Consultas e agenda
    // =====================================================================

    private Object listarConsultas(Mensagem r) throws SQLException
    {   LocalDate de = Datas.data(r.param("de"));
        LocalDate ate = Datas.data(r.param("ate"));
        if (de != null && ate != null && ate.isBefore(de))
            throw new ErroNegocio("erro.periodo.invalido");
        boolean recentes = "desc".equals(r.param("ordem"));
        ArrayList<Object> lista = new ArrayList<>();
        for (Consulta c : consultas.listar(de, ate, r.param("status"), inteiroOpc(r, "veterinarioId"),
                                           inteiroOpc(r, "animalId"), r.param("busca"), true, recentes))
            lista.add(c.paraMapa());
        return lista;
    }

    private Object obterConsulta(int id) throws SQLException
    {   Consulta c = consultas.buscarPorId(id);
        if (c == null)
            throw new ErroNegocio("erro.naoEncontrado");
        return c.paraMapa();
    }

    /** Horarios livres e ocupados de um veterinario num dia (para a tela de agendamento). */
    private Object horarios(Mensagem r) throws SQLException
    {   int vet = inteiro(r, "veterinarioId");
        LocalDate dia = Datas.data(r.param("data"));
        if (dia == null)
            throw new ErroNegocio("erro.data.invalida");
        Set<LocalDateTime> ocupados = consultas.ocupados(vet, dia);
        int ignorar = inteiroOpc(r, "ignorarId");
        if (ignorar > 0)
        {   Consulta atual = consultas.buscarPorId(ignorar);
            if (atual != null)
                ocupados.remove(atual.getDataHora());
        }
        LocalDateTime agora = LocalDateTime.now();
        ArrayList<Object> lista = new ArrayList<>();
        for (LocalDateTime h : Datas.horariosDoDia(dia))
        {   LinkedHashMap<String, Object> m = new LinkedHashMap<>();
            m.put("dataHora", Datas.iso(h));
            m.put("hora", h.toLocalTime().toString());
            m.put("livre", !ocupados.contains(h) && !h.isBefore(agora));
            m.put("passado", h.isBefore(agora));
            lista.add(m);
        }
        return lista;
    }

    private void validaHorario(int vetId, int animalId, LocalDateTime quando, int ignorarId) throws SQLException
    {   String problema = Datas.problemaNoHorario(quando, LocalDateTime.now());
        if (problema != null)
            throw new ErroNegocio(problema);
        if (consultas.temConflito(vetId, quando, ignorarId))
            throw new ErroNegocio("erro.agenda.conflito");
        if (consultas.animalOcupado(animalId, quando, ignorarId))
            throw new ErroNegocio("erro.agenda.animalOcupado");
    }

    private Object agendar(Mensagem r, Sessao s) throws SQLException
    {   Consulta c = new Consulta();
        c.setAnimalId(inteiro(r, "animalId"));
        c.setVeterinarioId(inteiro(r, "veterinarioId"));
        c.setDataHora(Datas.dataHora(r.param("dataHora")));
        c.setObservacoes(opcional(r, "observacoes", 2000));
        c.setStatus("agendada");
        if (animais.buscarPorId(c.getAnimalId()) == null || veterinarios.buscarPorId(c.getVeterinarioId()) == null)
            throw new ErroNegocio("erro.naoEncontrado");
        validaHorario(c.getVeterinarioId(), c.getAnimalId(), c.getDataHora(), 0);
        consultas.inserir(c);
        Consulta salva = consultas.buscarPorId(c.getId());
        mudou(s, "consulta", "agendar", c.getId(), salva.getAnimalNome() + " " + c.getDataHora().format(Datas.BR_DATA_HORA));
        return salva.paraMapa();
    }

    /** Atualiza status, diagnostico, observacoes ou reagenda (data/veterinario). */
    private Object salvarConsulta(Mensagem r, Sessao s) throws SQLException
    {   int id = inteiro(r, "id");
        Consulta c = consultas.buscarPorId(id);
        if (c == null)
            throw new ErroNegocio("erro.naoEncontrado");
        Perfil perfil = s.getUsuario().getPerfil();

        String status = r.param("status").isEmpty() ? c.getStatus() : r.param("status");
        if (!List.of("agendada", "realizada", "cancelada").contains(status))
            throw new ErroNegocio("erro.parametro");
        if (status.equals("realizada") && perfil == Perfil.RECEPCAO)
            throw new ErroNegocio("erro.permissao");

        int vet = r.param("veterinarioId").isEmpty() ? c.getVeterinarioId() : inteiro(r, "veterinarioId");
        LocalDateTime quando = r.param("dataHora").isEmpty() ? c.getDataHora() : Datas.dataHora(r.param("dataHora"));
        boolean reagendou = !quando.equals(c.getDataHora()) || vet != c.getVeterinarioId();
        if (reagendou)
        {   if (!c.getStatus().equals("agendada"))
                throw new ErroNegocio("erro.agenda.soAgendada");
            validaHorario(vet, c.getAnimalId(), quando, id);
        }
        if (status.equals("realizada") && quando.isAfter(LocalDateTime.now().plusMinutes(Datas.DURACAO_CONSULTA_MIN)))
            throw new ErroNegocio("erro.agenda.realizadaFutura");

        c.setVeterinarioId(vet);
        c.setDataHora(quando);
        c.setStatus(status);
        if (r.getParametros().containsKey("observacoes"))
            c.setObservacoes(opcional(r, "observacoes", 2000));
        if (r.getParametros().containsKey("diagnostico"))
        {   if (perfil == Perfil.RECEPCAO)
                throw new ErroNegocio("erro.permissao");
            c.setDiagnostico(opcional(r, "diagnostico", 4000));
        }
        consultas.alterar(c);
        mudou(s, "consulta", reagendou ? "reagendar" : status, id, c.getAnimalNome());
        return consultas.buscarPorId(id).paraMapa();
    }

    private Object excluirConsulta(Mensagem r, Sessao s) throws SQLException
    {   int id = inteiro(r, "id");
        Consulta c = consultas.buscarPorId(id);
        if (c == null)
            throw new ErroNegocio("erro.naoEncontrado");
        if (c.getStatus().equals("realizada") && s.getUsuario().getPerfil() != Perfil.ADMIN)
            throw new ErroNegocio("erro.permissao");
        consultas.excluir(id);
        mudou(s, "consulta", "excluir", id, c.getAnimalNome());
        return true;
    }

    // =====================================================================
    //  Prescricoes
    // =====================================================================

    private Object adicionarPrescricao(Mensagem r, Sessao s) throws SQLException
    {   int consultaId = inteiro(r, "consultaId");
        Consulta c = consultas.buscarPorId(consultaId);
        if (c == null)
            throw new ErroNegocio("erro.naoEncontrado");
        if (c.getStatus().equals("cancelada"))
            throw new ErroNegocio("erro.prescricao.cancelada");
        int dias = inteiroOpc(r, "duracaoDias");
        if (dias < 0 || dias > 365)
            throw new ErroNegocio("erro.prescricao.duracao");
        Prescricao p = new Prescricao(consultaId, obrigatorio(r, "medicamento", 100), opcional(r, "posologia", 200), dias);
        prescricoes.inserir(p);
        mudou(s, "consulta", "prescrever", consultaId, c.getAnimalNome() + ": " + p.getMedicamento());
        return consultas.buscarPorId(consultaId).paraMapa();
    }

    private Object excluirPrescricao(Mensagem r, Sessao s) throws SQLException
    {   int id = inteiro(r, "id");
        int consultaId = prescricoes.consultaDa(id);
        if (consultaId == 0)
            throw new ErroNegocio("erro.naoEncontrado");
        prescricoes.excluir(id);
        mudou(s, "consulta", "prescrever", consultaId, "prescricao " + id + " removida");
        return consultas.buscarPorId(consultaId).paraMapa();
    }

    // =====================================================================
    //  Usuarios (so ADMIN)
    // =====================================================================

    private Object salvarUsuario(Mensagem r, Sessao s) throws SQLException
    {   int id = inteiroOpc(r, "id");
        Usuario u = id > 0 ? usuarios.buscarPorId(id) : new Usuario();
        if (u == null)
            throw new ErroNegocio("erro.naoEncontrado");
        String login = obrigatorio(r, "login", 40).toLowerCase();
        if (!login.matches("[a-z0-9._-]{3,40}"))
            throw new ErroNegocio("erro.login.formato");
        Usuario mesmoLogin = usuarios.buscarPorLogin(login);
        if (mesmoLogin != null && mesmoLogin.getId() != id)
            throw new ErroNegocio("erro.login.duplicado");

        Perfil perfilAntigo = u.getPerfil();
        boolean ativoAntigo = u.isAtivo();
        u.setNome(obrigatorio(r, "nome", 100));
        u.setLogin(login);
        try
        {   u.setPerfil(Perfil.valueOf(r.param("perfil")));
        }
        catch (IllegalArgumentException e)
        {   throw new ErroNegocio("erro.parametro");
        }
        int vet = inteiroOpc(r, "veterinarioId");
        u.setVeterinarioId(u.getPerfil() == Perfil.VETERINARIO && vet > 0 ? vet : null);
        u.setAtivo(!"false".equals(r.param("ativo")) && !"0".equals(r.param("ativo")));

        // nao deixa o sistema ficar sem nenhum administrador ativo
        if (id > 0 && perfilAntigo == Perfil.ADMIN && ativoAntigo
            && (u.getPerfil() != Perfil.ADMIN || !u.isAtivo()) && usuarios.contaAdminsAtivos() <= 1)
            throw new ErroNegocio("erro.usuario.ultimoAdmin");

        String senhaTemp = null;
        if (id > 0)
            usuarios.alterar(u);
        else
        {   String senha = r.getParametros().getOrDefault("senha", "");
            if (senha.isEmpty())
                senha = senhaTemp = Senhas.gerarTemporaria();
            String problema = Senhas.problemaNaSenha(senha, login);
            if (problema != null)
                throw new ErroNegocio(problema);
            u.setSenhaHash(Senhas.gerarHash(senha.toCharArray()));
            usuarios.inserir(u);
        }
        seguranca(s, s.nomeUsuario(), id > 0 ? "USUARIO_ALTERADO" : "USUARIO_CRIADO", login + " (" + u.getPerfil() + ")");
        LinkedHashMap<String, Object> d = usuarios.buscarPorId(u.getId()).paraMapa();
        if (senhaTemp != null)
            d.put("senhaTemporaria", senhaTemp);
        return d;
    }

    private Object redefinirSenha(Mensagem r, Sessao s) throws SQLException
    {   Usuario u = usuarios.buscarPorId(inteiro(r, "id"));
        if (u == null)
            throw new ErroNegocio("erro.naoEncontrado");
        String temp = Senhas.gerarTemporaria();
        usuarios.alterarSenha(u.getId(), Senhas.gerarHash(temp.toCharArray()));
        seguranca(s, s.nomeUsuario(), "SENHA_REDEFINIDA", "Senha temporaria gerada para " + u.getLogin());
        LinkedHashMap<String, Object> d = new LinkedHashMap<>();
        d.put("login", u.getLogin());
        d.put("senhaTemporaria", temp);
        return d;
    }

    private Object excluirUsuario(Mensagem r, Sessao s) throws SQLException
    {   int id = inteiro(r, "id");
        if (id == s.getUsuario().getId())
            throw new ErroNegocio("erro.usuario.proprio");
        Usuario u = usuarios.buscarPorId(id);
        if (u == null)
            throw new ErroNegocio("erro.naoEncontrado");
        if (u.getPerfil() == Perfil.ADMIN && u.isAtivo() && usuarios.contaAdminsAtivos() <= 1)
            throw new ErroNegocio("erro.usuario.ultimoAdmin");
        usuarios.excluir(id);
        seguranca(s, s.nomeUsuario(), "USUARIO_EXCLUIDO", u.getLogin());
        return true;
    }

    // =====================================================================
    //  Chat da equipe
    // =====================================================================

    private Object enviarChat(Mensagem r, Sessao s, AtendenteCliente a) throws SQLException
    {   String texto = r.param("texto");
        if (texto.isEmpty())
            throw new ErroNegocio("erro.campoObrigatorio");
        if (texto.length() > 1000)
            texto = texto.substring(0, 1000);
        Usuario u = s.getUsuario();
        LinkedHashMap<String, Object> msg = chat.inserir(u.getId(), u.getNome(), u.getPerfil().name(), texto);
        servidor.broadcast(Mensagem.evento(Protocolo.EV_CHAT, msg), a);   // os outros recebem pelo socket
        Auditoria.registrar(s.getOrigem(), u.getLogin(), Auditoria.Tipo.INFO, "CHAT", texto.length() + " caracteres");
        return msg;
    }

    // =====================================================================
    //  Auxiliares
    // =====================================================================

    /** Avisa todos os clientes que algo mudou (eles recarregam a tela) e registra no log. */
    void mudou(Sessao s, String entidade, String acao, int id, String descricao)
    {   LinkedHashMap<String, Object> ev = new LinkedHashMap<>();
        ev.put("entidade", entidade);
        ev.put("acao", acao);
        ev.put("id", id);
        ev.put("descricao", descricao);
        ev.put("por", s.getUsuario().getNome());
        ev.put("porId", s.getUsuario().getId());
        servidor.broadcast(Mensagem.evento(Protocolo.EV_DADOS, ev), null);
        Auditoria.registrar(s.getOrigem(), s.nomeUsuario(), Auditoria.Tipo.DADOS,
                            entidade.toUpperCase() + "_" + acao.toUpperCase(), "#" + id + " " + descricao);
    }

    private void seguranca(Sessao s, String usuario, String acao, String detalhe)
    {   Auditoria.registrar(s.getOrigem(), usuario, Auditoria.Tipo.SEGURANCA, acao, detalhe);
    }

    private static void exige(Sessao s, Perfil... permitidos)
    {   Perfil p = s.getUsuario().getPerfil();
        for (Perfil ok : permitidos)
            if (ok == p)
                return;
        throw new ErroNegocio("erro.permissao");
    }

    static int inteiro(Mensagem r, String nome)
    {   try
        {   return Integer.parseInt(r.param(nome));
        }
        catch (NumberFormatException e)
        {   throw new ErroNegocio("erro.parametro");
        }
    }

    static int inteiroOpc(Mensagem r, String nome)
    {   return r.param(nome).isEmpty() ? 0 : inteiro(r, nome);
    }

    private static String obrigatorio(Mensagem r, String nome, int max)
    {   String v = r.param(nome);
        if (v.isEmpty())
            throw new ErroNegocio("erro.campoObrigatorio");
        if (v.length() > max)
            throw new ErroNegocio("erro.campoLongo");
        return v;
    }

    private static String opcional(Mensagem r, String nome, int max)
    {   String v = r.param(nome);
        if (v.length() > max)
            throw new ErroNegocio("erro.campoLongo");
        return v.isEmpty() ? null : v;
    }

    private static void dorme(long ms)
    {   try
        {   Thread.sleep(ms);
        }
        catch (InterruptedException e)
        {   Thread.currentThread().interrupt();
        }
    }

    private static ArrayList<Object> mapas(List<Tutor> l)
    {   ArrayList<Object> a = new ArrayList<>();
        for (Tutor t : l) a.add(t.paraMapa());
        return a;
    }

    static ArrayList<Object> mapasAnimais(List<Animal> l)
    {   ArrayList<Object> a = new ArrayList<>();
        for (Animal x : l) a.add(x.paraMapa());
        return a;
    }

    private static ArrayList<Object> mapasVets(List<Veterinario> l)
    {   ArrayList<Object> a = new ArrayList<>();
        for (Veterinario v : l) a.add(v.paraMapa());
        return a;
    }

    private static ArrayList<Object> mapasUsuarios(List<Usuario> l)
    {   ArrayList<Object> a = new ArrayList<>();
        for (Usuario u : l) a.add(u.paraMapa());
        return a;
    }

    // acesso aos DAOs para a classe Relatorios
    TutorDAO tutores()              { return tutores; }
    AnimalDAO animais()             { return animais; }
    ConsultaDAO consultas()         { return consultas; }
}
