package com.vetcore.view;

import com.vetcore.dao.AnimalDAO;
import com.vetcore.dao.ConsultaDAO;
import com.vetcore.dao.PrescricaoDAO;
import com.vetcore.dao.TutorDAO;
import com.vetcore.model.Animal;
import com.vetcore.model.Consulta;
import com.vetcore.model.Prescricao;
import com.vetcore.model.Tutor;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Accordion;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.sql.Date;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.List;

public class TelaPaciente {

    private VBox conteudoDinamico;
    private TextField txtBuscarCpf;
    private Button btnBuscar;

    private final AnimalDAO animalDAO = new AnimalDAO();
    private final TutorDAO tutorDAO = new TutorDAO();
    private final ConsultaDAO consultaDAO = new ConsultaDAO();
    private final PrescricaoDAO prescricaoDAO = new PrescricaoDAO();

    private final SimpleDateFormat sdfData = new SimpleDateFormat("dd/MM/yyyy");
    private final SimpleDateFormat sdfDataHora = new SimpleDateFormat("dd/MM/yyyy HH:mm");

    public VBox getLayout() {
        VBox layoutPrincipal = new VBox(20);
        layoutPrincipal.setPadding(new Insets(20));

        Label lblTitulo = new Label("Gerenciamento de Pacientes (Animais)");
        lblTitulo.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #2C3E50;");

        HBox barraOperacoes = new HBox(10);
        barraOperacoes.setAlignment(Pos.CENTER_LEFT);

        Button btnCadastrar = criarBotaoSubMenu("Cadastrar Paciente");
        Button btnConsultar = criarBotaoSubMenu("Histórico Clínico");
        Button btnAlterar = criarBotaoSubMenu("Alterar Dados");
        Button btnExcluir = criarBotaoSubMenu("Excluir Paciente");

        barraOperacoes.getChildren().addAll(btnCadastrar, btnConsultar, btnAlterar, btnExcluir);

        conteudoDinamico = new VBox(15);
        conteudoDinamico.setPadding(new Insets(10));

        carregarTelaConsultaHistorico();

        btnCadastrar.setOnAction(e -> carregarTelaCadastro());
        btnConsultar.setOnAction(e -> carregarTelaConsultaHistorico());
        btnAlterar.setOnAction(e -> carregarTelaAlteracao());
        btnExcluir.setOnAction(e -> carregarTelaExclusao());

        layoutPrincipal.getChildren().addAll(lblTitulo, barraOperacoes, conteudoDinamico);
        return layoutPrincipal;
    }

    private void carregarTelaCadastro() {
        conteudoDinamico.getChildren().clear();
        Label subTitulo = new Label("Novo Cadastro de Paciente");
        subTitulo.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #7f8c8d;");

        TextField txtIdTutor = new TextField();
        txtIdTutor.setPromptText("ID Numérico do Tutor Responsável");
        TextField txtNome = new TextField();
        txtNome.setPromptText("Nome do Animal");
        TextField txtEspecie = new TextField();
        txtEspecie.setPromptText("Espécie (Ex: Canino, Felino)");
        TextField txtRaca = new TextField();
        txtRaca.setPromptText("Raça");
        TextField txtPeso = new TextField();
        txtPeso.setPromptText("Peso (Ex: 4.5)");

        DatePicker dtpNascimento = new DatePicker();
        dtpNascimento.setPromptText("Data de Nascimento");

        Label lblFeedback = new Label();
        Button btnSalvar = criarBotaoAcao("Salvar Paciente", "#27AE60", "#2ECC71");

        btnSalvar.setOnAction(evento -> {
            try {
                Animal novoAnimal = new Animal();
                novoAnimal.setNome(txtNome.getText());
                novoAnimal.setEspecie(txtEspecie.getText());
                novoAnimal.setRaca(txtRaca.getText());
                novoAnimal.setPeso(Double.parseDouble(txtPeso.getText()));
                novoAnimal.setTutorId(Integer.parseInt(txtIdTutor.getText()));

                if (dtpNascimento.getValue() != null) {
                    novoAnimal.setDataNascimento(Date.valueOf(dtpNascimento.getValue()));
                }

                if (animalDAO.inserir(novoAnimal)) {
                    lblFeedback.setText("Paciente cadastrado com sucesso!");
                    lblFeedback.setStyle("-fx-text-fill: #27AE60; -fx-font-weight: bold;");
                    txtNome.clear();
                    txtEspecie.clear();
                    txtRaca.clear();
                    txtPeso.clear();
                    txtIdTutor.clear();
                    dtpNascimento.setValue(null);
                } else {
                    lblFeedback.setText("Erro. Verifique se o ID do Tutor existe no banco.");
                    lblFeedback.setStyle("-fx-text-fill: #C0392B;");
                }
            } catch (NumberFormatException ex) {
                lblFeedback.setText("Peso e ID do Tutor devem ser números válidos!");
                lblFeedback.setStyle("-fx-text-fill: #C0392B;");
            }
        });

        conteudoDinamico.getChildren().addAll(subTitulo, txtIdTutor, txtNome, txtEspecie, txtRaca, txtPeso,
                dtpNascimento, btnSalvar, lblFeedback);
    }

    private void carregarTelaConsultaHistorico() {
        conteudoDinamico.getChildren().clear();
        Label subTitulo = new Label("Consultar Prontuários por CPF do Tutor");
        subTitulo.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #7f8c8d;");

        HBox barraBusca = new HBox(10);
        txtBuscarCpf = new TextField();
        txtBuscarCpf.setPromptText("CPF do Tutor...");
        btnBuscar = criarBotaoAcao("Buscar Pacientes", "#2980B9", "#3498DB");
        barraBusca.getChildren().addAll(txtBuscarCpf, btnBuscar);

        ScrollPane scrollResultados = new ScrollPane();
        scrollResultados.setFitToWidth(true);
        scrollResultados.setStyle("-fx-background-color: transparent;");
        VBox painelCascata = new VBox(10);
        scrollResultados.setContent(painelCascata);

        btnBuscar.setOnAction(e -> {
            painelCascata.getChildren().clear();
            Tutor tutor = tutorDAO.buscarPorCpf(txtBuscarCpf.getText().trim());
            if (tutor != null) {
                Label lblTutorEncontrado = new Label(
                        "Tutor: " + tutor.getNome() + " | Telefone: " + tutor.getTelefone());
                lblTutorEncontrado.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #27AE60;");
                painelCascata.getChildren().add(lblTutorEncontrado);

                List<Animal> animais = animalDAO.buscarPorTutor(tutor.getId());
                if (animais.isEmpty()) {
                    painelCascata.getChildren().add(new Label("Nenhum paciente atrelado a este tutor."));
                } else {
                    Accordion sanfonaAnimais = new Accordion();
                    for (Animal animal : animais) {
                        String dataNasc = (animal.getDataNascimento() != null)
                                ? sdfData.format(animal.getDataNascimento())
                                : "N/A";
                        VBox layoutAnimal = criarCartaoInfo("Espécie: " + animal.getEspecie() + " | Raça: "
                                + animal.getRaca() + " | Peso: " + animal.getPeso() + "kg | Nasc: " + dataNasc,
                                "#ECF0F1");

                        // INJEÇÃO DO FORMULÁRIO DE NOVA CONSULTA (Para cada animal)
                        layoutAnimal.getChildren().add(criarFormularioNovaConsulta(animal.getId()));

                        Label lblHist = new Label("Histórico Clínico:");
                        lblHist.setStyle("-fx-font-weight: bold; -fx-padding: 10 0 5 0;");
                        layoutAnimal.getChildren().add(lblHist);

                        List<Consulta> consultas = consultaDAO.buscarPorAnimal(animal.getId());
                        if (consultas.isEmpty()) {
                            layoutAnimal.getChildren()
                                    .add(new Label("Nenhuma consulta registrada para este paciente."));
                        } else {
                            for (Consulta c : consultas) {
                                String dataFormatada = sdfDataHora.format(c.getDataHora());
                                VBox historico = criarCartaoInfo("Consulta ID " + c.getId() + " - Data: "
                                        + dataFormatada + "\nVet: " + c.getVetNome() + " | Diag: " + c.getDiagnostico(),
                                        "#FFFFFF");
                                historico.setStyle(
                                        "-fx-border-color: #3498DB; -fx-border-width: 0 0 0 4px; -fx-padding: 10;");

                                List<Prescricao> prescricoes = prescricaoDAO.buscarPorConsulta(c.getId());
                                for (Prescricao p : prescricoes) {
                                    historico.getChildren().add(criarLinhaPrescricaoDeletavel(p));
                                }

                                historico.getChildren().add(criarFormularioNovaPrescricao(c.getId()));
                                layoutAnimal.getChildren().add(historico);
                            }
                        }

                        String icone = animal.getEspecie().toLowerCase().contains("gato")
                                || animal.getEspecie().toLowerCase().contains("felino") ? "🐱 " : "🐶 ";
                        TitledPane painel = new TitledPane(icone + animal.getNome(), layoutAnimal);
                        sanfonaAnimais.getPanes().add(painel);
                    }
                    painelCascata.getChildren().add(sanfonaAnimais);
                }
            } else {
                painelCascata.getChildren().add(new Label("Tutor não encontrado."));
            }
        });

        conteudoDinamico.getChildren().addAll(subTitulo, barraBusca, scrollResultados);
    }

    // --- FORMULÁRIO INLINE PARA ADICIONAR CONSULTA ---
    private VBox criarFormularioNovaConsulta(int idAnimal) {
        VBox container = new VBox(5);
        container.setPadding(new Insets(10, 0, 10, 0));
        container.setStyle("-fx-border-color: #BDC3C7; -fx-border-width: 0 0 1px 0; -fx-padding: 0 0 10 0;");

        Button btnMostrarForm = new Button("➕ Registar Nova Consulta");
        btnMostrarForm.setStyle(
                "-fx-background-color: transparent; -fx-text-fill: #2980B9; -fx-font-weight: bold; -fx-cursor: hand; -fx-underline: true;");

        VBox form = new VBox(8);
        form.setVisible(false);
        form.setManaged(false);

        TextField txtVetId = new TextField();
        txtVetId.setPromptText("ID Numérico do Veterinário");
        TextField txtDiag = new TextField();
        txtDiag.setPromptText("Diagnóstico Inicial");
        TextField txtObs = new TextField();
        txtObs.setPromptText("Observações Médicas");

        Button btnSalvar = criarBotaoAcao("Gravar Consulta", "#2980B9", "#3498DB");
        Label lblErro = new Label();

        btnSalvar.setOnAction(e -> {
            try {
                Consulta c = new Consulta();
                c.setAnimalId(idAnimal);
                c.setVeterinarioId(Integer.parseInt(txtVetId.getText()));
                c.setDataHora(new Timestamp(System.currentTimeMillis())); // Capta o momento exato do atendimento
                c.setDiagnostico(txtDiag.getText());
                c.setObservacoes(txtObs.getText());
                c.setStatus("realizada");

                if (consultaDAO.inserir(c)) {
                    btnBuscar.fire(); // Faz a interface recarregar de imediato!
                } else {
                    lblErro.setText("Erro ao salvar. O ID do Veterinário existe?");
                    lblErro.setStyle("-fx-text-fill: #C0392B;");
                }
            } catch (NumberFormatException ex) {
                lblErro.setText("O ID do Veterinário deve ser um número inteiro.");
                lblErro.setStyle("-fx-text-fill: #C0392B;");
            }
        });

        form.getChildren().addAll(new Label("Nova Ficha de Atendimento:"), txtVetId, txtDiag, txtObs, btnSalvar,
                lblErro);

        btnMostrarForm.setOnAction(e -> {
            btnMostrarForm.setVisible(false);
            btnMostrarForm.setManaged(false);
            form.setVisible(true);
            form.setManaged(true);
        });

        container.getChildren().addAll(btnMostrarForm, form);
        return container;
    }

    private HBox criarLinhaPrescricaoDeletavel(Prescricao p) {
        HBox linha = new HBox(10);
        linha.setAlignment(Pos.CENTER_LEFT);
        linha.setPadding(new Insets(5, 0, 5, 10));

        Label lblP = new Label(
                "💊 " + p.getMedicamento() + " (" + p.getPosologia() + " - " + p.getDuracaoDias() + " dias)");
        lblP.setStyle("-fx-text-fill: #E67E22; -fx-font-weight: bold;");

        Button btnRemover = new Button("X");
        btnRemover.setStyle(
                "-fx-background-color: transparent; -fx-text-fill: #C0392B; -fx-font-weight: bold; -fx-cursor: hand;");

        btnRemover.setOnAction(e -> {
            if (prescricaoDAO.excluir(p.getId())) {
                btnBuscar.fire();
            }
        });

        linha.getChildren().addAll(btnRemover, lblP);
        return linha;
    }

    private VBox criarFormularioNovaPrescricao(int idConsulta) {
        VBox container = new VBox(5);
        container.setPadding(new Insets(10, 0, 0, 10));

        Button btnMostrarForm = new Button("+ Adicionar Nova Prescrição");
        btnMostrarForm.setStyle(
                "-fx-background-color: transparent; -fx-text-fill: #27AE60; -fx-font-weight: bold; -fx-cursor: hand; -fx-underline: true;");

        VBox form = new VBox(5);
        form.setVisible(false);
        form.setManaged(false);

        TextField txtMed = new TextField();
        txtMed.setPromptText("Nome do Medicamento");
        TextField txtPos = new TextField();
        txtPos.setPromptText("Posologia (Ex: 1 comprimido 8/8h)");
        TextField txtDias = new TextField();
        txtDias.setPromptText("Duração (Dias)");
        txtDias.setMaxWidth(100);

        Button btnSalvar = criarBotaoAcao("Salvar Prescrição", "#F39C12", "#F1C40F");

        btnSalvar.setOnAction(e -> {
            try {
                Prescricao p = new Prescricao();
                p.setConsultaId(idConsulta);
                p.setMedicamento(txtMed.getText());
                p.setPosologia(txtPos.getText());
                p.setDuracaoDias(Integer.parseInt(txtDias.getText()));

                if (prescricaoDAO.inserir(p)) {
                    btnBuscar.fire();
                }
            } catch (NumberFormatException ex) {
                txtDias.setStyle("-fx-border-color: red;");
            }
        });

        form.getChildren().addAll(txtMed, txtPos, txtDias, btnSalvar);

        btnMostrarForm.setOnAction(e -> {
            btnMostrarForm.setVisible(false);
            btnMostrarForm.setManaged(false);
            form.setVisible(true);
            form.setManaged(true);
        });

        container.getChildren().addAll(btnMostrarForm, form);
        return container;
    }

    private void carregarTelaAlteracao() {
        conteudoDinamico.getChildren().clear();
        Label subTitulo = new Label("Alterar Dados do Paciente");
        subTitulo.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #7f8c8d;");

        TextField txtBuscarId = new TextField();
        txtBuscarId.setPromptText("ID do Paciente...");
        Button btnCarregar = criarBotaoAcao("Carregar Dados", "#F39C12", "#F1C40F");
        VBox painelFormulario = new VBox(10);

        btnCarregar.setOnAction(e -> {
            painelFormulario.getChildren().clear();
            try {
                Animal encontrado = animalDAO.buscarPorId(Integer.parseInt(txtBuscarId.getText()));
                if (encontrado != null) {
                    TextField txtNome = new TextField(encontrado.getNome());
                    TextField txtPeso = new TextField(String.valueOf(encontrado.getPeso()));
                    DatePicker dtpNascimento = new DatePicker();
                    if (encontrado.getDataNascimento() != null)
                        dtpNascimento.setValue(encontrado.getDataNascimento().toLocalDate());

                    Button btnAtualizar = criarBotaoAcao("Salvar Alterações", "#27AE60", "#2ECC71");
                    Label lblMsg = new Label();

                    btnAtualizar.setOnAction(evt -> {
                        encontrado.setNome(txtNome.getText());
                        encontrado.setPeso(Double.parseDouble(txtPeso.getText()));
                        if (dtpNascimento.getValue() != null)
                            encontrado.setDataNascimento(Date.valueOf(dtpNascimento.getValue()));

                        if (animalDAO.alterar(encontrado)) {
                            lblMsg.setText("Atualizado com sucesso!");
                            lblMsg.setStyle("-fx-text-fill: #27AE60;");
                        }
                    });
                    painelFormulario.getChildren().addAll(new Label("Nome:"), txtNome, new Label("Peso:"), txtPeso,
                            new Label("Nascimento:"), dtpNascimento, btnAtualizar, lblMsg);
                }
            } catch (Exception ex) {
                painelFormulario.getChildren().add(new Label("ID Inválido!"));
            }
        });
        conteudoDinamico.getChildren().addAll(subTitulo, txtBuscarId, btnCarregar, painelFormulario);
    }

    private void carregarTelaExclusao() {
        conteudoDinamico.getChildren().clear();
        Label subTitulo = new Label("Excluir Paciente");
        subTitulo.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #C0392B;");

        TextField txtBuscarId = new TextField();
        txtBuscarId.setPromptText("ID do Paciente para exclusão...");
        Button btnDeletar = criarBotaoAcao("Excluir Registro", "#C0392B", "#E74C3C");
        Label lblFeedback = new Label();

        btnDeletar.setOnAction(e -> {
            try {
                if (animalDAO.excluir(Integer.parseInt(txtBuscarId.getText()))) {
                    lblFeedback.setText("Paciente removido com sucesso!");
                    lblFeedback.setStyle("-fx-text-fill: #27AE60;");
                } else {
                    lblFeedback.setText("Erro: Paciente possui consultas atreladas ou ID não existe.");
                    lblFeedback.setStyle("-fx-text-fill: #C0392B;");
                }
            } catch (Exception ex) {
                lblFeedback.setText("ID Inválido.");
            }
        });
        conteudoDinamico.getChildren().addAll(subTitulo, txtBuscarId, btnDeletar, lblFeedback);
    }

    private Button criarBotaoSubMenu(String texto) {
        Button btn = new Button(texto);
        String estiloNormal = "-fx-background-color: #E1E8ED; -fx-text-fill: #2C3E50; -fx-padding: 6px 12px; -fx-font-weight: bold; -fx-background-radius: 4px;";
        String estiloHover = "-fx-background-color: #74B9FF; -fx-text-fill: white; -fx-padding: 6px 12px; -fx-font-weight: bold; -fx-background-radius: 4px;";
        btn.setStyle(estiloNormal);
        btn.setCursor(Cursor.HAND);
        btn.setOnMouseEntered(e -> btn.setStyle(estiloHover));
        btn.setOnMouseExited(e -> btn.setStyle(estiloNormal));
        return btn;
    }

    private Button criarBotaoAcao(String texto, String corHexBase, String corHexHover) {
        Button btn = new Button(texto);
        String base = "-fx-background-color: " + corHexBase
                + "; -fx-text-fill: white; -fx-padding: 8px 16px; -fx-font-weight: bold; -fx-background-radius: 4px;";
        String hover = "-fx-background-color: " + corHexHover
                + "; -fx-text-fill: white; -fx-padding: 8px 16px; -fx-font-weight: bold; -fx-background-radius: 4px;";
        btn.setStyle(base);
        btn.setCursor(Cursor.HAND);
        btn.setOnMouseEntered(e -> btn.setStyle(hover));
        btn.setOnMouseExited(e -> btn.setStyle(base));
        return btn;
    }

    private VBox criarCartaoInfo(String texto, String corFundo) {
        VBox cartao = new VBox(5);
        cartao.setPadding(new Insets(10));
        cartao.setStyle("-fx-background-color: " + corFundo + "; -fx-border-color: #BDC3C7; -fx-border-radius: 5px;");
        cartao.getChildren().add(new Label(texto));
        return cartao;
    }
}