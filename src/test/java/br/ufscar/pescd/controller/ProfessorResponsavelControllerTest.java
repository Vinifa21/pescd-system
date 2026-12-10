
package br.ufscar.pescd.controller;

import br.ufscar.pescd.dto.AnalyzeDocumentationFormDTO;
import br.ufscar.pescd.dto.CloseOfferFormDTO;
import br.ufscar.pescd.dto.ConcludeReportFormDTO;
import br.ufscar.pescd.dto.ResponsavelDashboardDTO;
import br.ufscar.pescd.entity.Documentation;
import br.ufscar.pescd.entity.Offer;
import br.ufscar.pescd.entity.OfferStudent;
import br.ufscar.pescd.entity.Report;
import br.ufscar.pescd.entity.StatusChangeLog;
import br.ufscar.pescd.entity.User;
import br.ufscar.pescd.entity.WorkPlan;
import br.ufscar.pescd.enums.GradeOption;
import br.ufscar.pescd.repository.UserRepository;
import br.ufscar.pescd.service.ProfessorResponsavelService;
import br.ufscar.pescd.storage.SeaweedFsStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProfessorResponsavelControllerTest {


    private static final Long ID_OFERTA = 1L;
    private static final Long ID_ALUNO = 3L;
    private static final String DASHBOARD = "redirect:/professor/responsavel/dashboard";

    private ProfessorResponsavelService service;
    private UserRepository userRepository;
    private SeaweedFsStorageService storageService;
    private Authentication authentication;
    private RedirectAttributes redirectAttributes;
    private Model model;
    private ProfessorResponsavelController controller;

    private User professor;
    private Offer oferta;
    private OfferStudent inscricao;

    @BeforeEach
    void preenche() {
        service = mock(ProfessorResponsavelService.class);
        userRepository = mock(UserRepository.class);
        storageService = mock(SeaweedFsStorageService.class);
        authentication = mock(Authentication.class);
        redirectAttributes = mock(RedirectAttributes.class);
        model = new ExtendedModelMap();
        controller = new ProfessorResponsavelController(service, userRepository, storageService);

        professor = new User();
        professor.setId(2L);
        professor.setUsername("prof");
        when(authentication.getName()).thenReturn("prof");
        when(userRepository.findByUsername("prof")).thenReturn(Optional.of(professor));

        oferta = new Offer();
        oferta.setId(ID_OFERTA);
        oferta.setResponsibleProfessor(professor);
        when(service.getOffer(ID_OFERTA)).thenReturn(oferta);

        inscricao = new OfferStudent();
        when(service.getEnrollmentForResponsavel(ID_OFERTA, ID_ALUNO, professor)).thenReturn(inscricao);
    }

    private OfferStudent alunoNomeado(String nome) {
        User u = new User();
        u.setFullName(nome);
        OfferStudent os = new OfferStudent();
        os.setStudent(u);
        return os;
    }

    // ------------------------------------------------------------------
    // PR.04 - acompanhar ofertas
    // ------------------------------------------------------------------

    @Test
    @DisplayName("PR.04: painel do responsável lista as ofertas e o professor")
    void dashboard1() {
        List<ResponsavelDashboardDTO> painel = List.of(new ResponsavelDashboardDTO(oferta, List.of()));
        when(service.getDashboard(professor)).thenReturn(painel);

        String view = controller.dashboard(model, authentication);

        assertEquals("professor/responsavel/dashboard", view);
        assertSame(painel, model.asMap().get("dashboard"));
        assertSame(professor, model.asMap().get("professor"));
    }

    @Test
    void dashboard2_usuarioNaoEncontrado() {
        when(userRepository.findByUsername("prof")).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class, () -> {
            controller.dashboard(model, authentication);
        });
        assertEquals("Usuário não encontrado.", ex.getMessage());
    }

    @Test
    @DisplayName("PR.04 RN-1: detalhes da oferta sem filtro mostram todos os alunos")
    void offerDetails1_semFiltro() {
        List<OfferStudent> alunos = List.of(alunoNomeado("Ana Silva"), alunoNomeado("Bruno Souza"));
        when(service.getOfferStudents(ID_OFERTA)).thenReturn(alunos);

        String view = controller.offerDetails(ID_OFERTA, null, authentication, model);

        assertEquals("professor/responsavel/offer-details", view);
        assertSame(oferta, model.asMap().get("offer"));
        assertEquals(alunos, model.asMap().get("students"));
        assertNull(model.asMap().get("nome"));
    }

    @Test
    void offerDetails2_nomeEmBrancoNaoFiltra() {
        List<OfferStudent> alunos = List.of(alunoNomeado("Ana Silva"), alunoNomeado("Bruno Souza"));
        when(service.getOfferStudents(ID_OFERTA)).thenReturn(alunos);

        controller.offerDetails(ID_OFERTA, "   ", authentication, model);

        assertEquals(alunos, model.asMap().get("students"));
    }

    @Test
    void offerDetails3_filtraPorNomeIgnorandoMaiusculas() {
        OfferStudent ana = alunoNomeado("Ana Silva");
        when(service.getOfferStudents(ID_OFERTA)).thenReturn(List.of(ana, alunoNomeado("Bruno Souza")));

        controller.offerDetails(ID_OFERTA, "ANA", authentication, model);

        assertEquals(List.of(ana), model.asMap().get("students"));
        assertEquals("ANA", model.asMap().get("nome"));
    }

    @Test
    @DisplayName("RNG-1: outro professor não vê os detalhes da oferta")
    void offerDetails4_naoEhResponsavel() {
        User outro = new User();
        outro.setId(99L);
        oferta.setResponsibleProfessor(outro);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            controller.offerDetails(ID_OFERTA, null, authentication, model);
        });
        assertEquals("Você não é responsável por esta oferta.", ex.getMessage());
    }

    // ------------------------------------------------------------------
    // PR.01 - concluir relatório
    // ------------------------------------------------------------------

    @Test
    @DisplayName("PR.01 RN-2/RN-3: tela mostra plano, relatório e logs, com frequência e nota pré-preenchidas pelo supervisor")
    void concludeReportForm1() {
        WorkPlan plano = new WorkPlan();
        Report relatorio = new Report();
        relatorio.setSupervisorFrequencia(80);
        relatorio.setSupervisorNotaSugestao(GradeOption.B);
        List<StatusChangeLog> logs = List.of(new StatusChangeLog());
        when(service.getWorkPlan(inscricao)).thenReturn(plano);
        when(service.getReport(inscricao)).thenReturn(relatorio);
        when(service.getStatusLogs(inscricao)).thenReturn(logs);

        String view = controller.concludeReportForm(ID_OFERTA, ID_ALUNO, model, authentication);

        assertEquals("professor/responsavel/conclude-report", view);
        assertSame(inscricao, model.asMap().get("offerStudent"));
        assertSame(plano, model.asMap().get("workPlan"));
        assertSame(relatorio, model.asMap().get("report"));
        assertSame(logs, model.asMap().get("statusLogs"));
        assertEquals(5, ((GradeOption[]) model.asMap().get("gradeOptions")).length);
        ConcludeReportFormDTO form = assertInstanceOf(ConcludeReportFormDTO.class, model.asMap().get("form"));
        assertEquals(80, form.getFrequencia());
        assertEquals(GradeOption.B, form.getNota());
    }

    @Test
    @DisplayName("PR.01 RN-3: formulário inválido volta para a tela sem concluir")
    void concludeReport1_errosDeValidacao() {
        ConcludeReportFormDTO form = new ConcludeReportFormDTO();
        BindingResult result = new BeanPropertyBindingResult(form, "form");
        result.rejectValue("parecer", "NotBlank", "O parecer é obrigatório.");
        Report relatorio = new Report();
        when(service.getReport(inscricao)).thenReturn(relatorio);

        String view = controller.concludeReport(ID_OFERTA, ID_ALUNO, form, result, model, authentication,
                redirectAttributes);

        assertEquals("professor/responsavel/conclude-report", view);
        assertSame(inscricao, model.asMap().get("offerStudent"));
        assertSame(relatorio, model.asMap().get("report"));
        assertTrue(model.containsAttribute("gradeOptions"));
        verify(service, never()).concludeReport(any(), any(), any(), any());
    }

    @Test
    @DisplayName("PR.01 RN-4: conclusão com sucesso volta ao painel com mensagem")
    void concludeReport2_sucesso() {
        ConcludeReportFormDTO form = new ConcludeReportFormDTO();
        BindingResult result = new BeanPropertyBindingResult(form, "form");

        String view = controller.concludeReport(ID_OFERTA, ID_ALUNO, form, result, model, authentication,
                redirectAttributes);

        assertEquals(DASHBOARD, view);
        verify(service).concludeReport(ID_OFERTA, ID_ALUNO, professor, form);
        verify(redirectAttributes).addFlashAttribute("successMessage", "Relatório concluído com sucesso.");
    }

    // ------------------------------------------------------------------
    // PR.02 - analisar documentação
    // ------------------------------------------------------------------

    @Test
    @DisplayName("PR.02 RN-2: tela mostra a documentação enviada e o histórico de status")
    void analyzeDocumentationForm1() {
        Documentation doc = new Documentation();
        List<StatusChangeLog> logs = List.of(new StatusChangeLog());
        when(service.getDocumentation(inscricao)).thenReturn(doc);
        when(service.getStatusLogs(inscricao)).thenReturn(logs);

        String view = controller.analyzeDocumentationForm(ID_OFERTA, ID_ALUNO, model, authentication);

        assertEquals("professor/responsavel/analyze-documentation", view);
        assertSame(inscricao, model.asMap().get("offerStudent"));
        assertSame(doc, model.asMap().get("documentation"));
        assertSame(logs, model.asMap().get("statusLogs"));
        assertInstanceOf(AnalyzeDocumentationFormDTO.class, model.asMap().get("form"));
    }

    @Test
    @DisplayName("PR.02 RN-3: formulário inválido volta para a tela sem finalizar")
    void analyzeDocumentation1_errosDeValidacao() {
        AnalyzeDocumentationFormDTO form = new AnalyzeDocumentationFormDTO();
        BindingResult result = new BeanPropertyBindingResult(form, "form");
        result.rejectValue("nota", "NotNull", "A nota é obrigatória.");
        Documentation doc = new Documentation();
        when(service.getDocumentation(inscricao)).thenReturn(doc);

        String view = controller.analyzeDocumentation(ID_OFERTA, ID_ALUNO, form, result, model,
                authentication, redirectAttributes);

        assertEquals("professor/responsavel/analyze-documentation", view);
        assertSame(doc, model.asMap().get("documentation"));
        verify(service, never()).analyzeDocumentation(any(), any(), any(), any());
    }

    @Test
    @DisplayName("PR.02 RN-4: finalização com sucesso volta ao painel com mensagem")
    void analyzeDocumentation2_sucesso() {
        AnalyzeDocumentationFormDTO form = new AnalyzeDocumentationFormDTO();
        BindingResult result = new BeanPropertyBindingResult(form, "form");

        String view = controller.analyzeDocumentation(ID_OFERTA, ID_ALUNO, form, result, model,
                authentication, redirectAttributes);

        assertEquals(DASHBOARD, view);
        verify(service).analyzeDocumentation(ID_OFERTA, ID_ALUNO, professor, form);
        verify(redirectAttributes).addFlashAttribute("successMessage", "Documentação analisada com sucesso.");
    }

    @Test
    @DisplayName("Mud4 / PR.02: parecer obrigatório ao devolver documentação; volta para a tela sem devolver")
    void returnDocumentation1_parecerEmBranco() {
        AnalyzeDocumentationFormDTO form = new AnalyzeDocumentationFormDTO();
        form.setParecer("   ");
        BindingResult result = new BeanPropertyBindingResult(form, "form");
        Documentation doc = new Documentation();
        when(service.getDocumentation(inscricao)).thenReturn(doc);

        String view = controller.returnDocumentation(ID_OFERTA, ID_ALUNO, form, result, model,
                authentication, redirectAttributes);

        assertEquals("professor/responsavel/analyze-documentation", view);
        assertTrue(result.hasFieldErrors("parecer"));
        assertSame(doc, model.asMap().get("documentation"));
        assertTrue(model.containsAttribute("gradeOptions"));
        verify(service, never()).returnDocumentation(any(), any(), any(), any());
    }

    @Test
    @DisplayName("Mud4 / PR.02: devolução de documentação com sucesso volta ao painel com mensagem")
    void returnDocumentation2_sucesso() {
        AnalyzeDocumentationFormDTO form = new AnalyzeDocumentationFormDTO();
        form.setParecer("Comprovante ilegível");
        BindingResult result = new BeanPropertyBindingResult(form, "form");

        String view = controller.returnDocumentation(ID_OFERTA, ID_ALUNO, form, result, model,
                authentication, redirectAttributes);

        assertEquals(DASHBOARD, view);
        verify(service).returnDocumentation(ID_OFERTA, ID_ALUNO, professor, "Comprovante ilegível");
        verify(redirectAttributes).addFlashAttribute("successMessage",
                "Documentação devolvida. O envio foi reaberto para o aluno.");
    }


    // ------------------------------------------------------------------
    // PR.03 - encerrar oferta
    // ------------------------------------------------------------------

    @Test
    @DisplayName("PR.03 RN-3: tela de encerramento traz a oferta e o formulário de lições aprendidas")
    void closeOfferForm1() {
        String view = controller.closeOfferForm(ID_OFERTA, model, authentication);

        assertEquals("professor/responsavel/close-offer", view);
        assertSame(oferta, model.asMap().get("offer"));
        assertInstanceOf(CloseOfferFormDTO.class, model.asMap().get("form"));
    }

    @Test
    @DisplayName("PR.03 RN-3: lições aprendidas obrigatórias; formulário inválido volta para a tela")
    void closeOffer1_errosDeValidacao() {
        CloseOfferFormDTO form = new CloseOfferFormDTO();
        BindingResult result = new BeanPropertyBindingResult(form, "form");
        result.rejectValue("lessonsLearned", "NotBlank", "obrigatório");

        String view = controller.closeOffer(ID_OFERTA, form, result, authentication, model, redirectAttributes);

        assertEquals("professor/responsavel/close-offer", view);
        assertSame(oferta, model.asMap().get("offer"));
        verify(service, never()).closeOffer(any(), any(), any());
    }

    @Test
    @DisplayName("PR.03 RN-4: encerramento com sucesso envia a oferta ao secretário")
    void closeOffer2_sucesso() {
        CloseOfferFormDTO form = new CloseOfferFormDTO();
        form.setLessonsLearned("Boas lições");
        BindingResult result = new BeanPropertyBindingResult(form, "form");

        String view = controller.closeOffer(ID_OFERTA, form, result, authentication, model, redirectAttributes);

        assertEquals(DASHBOARD, view);
        verify(service).closeOffer(ID_OFERTA, professor, "Boas lições");
        verify(redirectAttributes).addFlashAttribute("successMessage", "Oferta enviada para encerramento.");
    }

    @Test
    @DisplayName("PR.03 PC-2: aluno pendente exibe a mensagem de erro")
    void closeOffer3_erroDeNegocio() {
        CloseOfferFormDTO form = new CloseOfferFormDTO();
        form.setLessonsLearned("Lições");
        BindingResult result = new BeanPropertyBindingResult(form, "form");
        org.mockito.Mockito.doThrow(new IllegalArgumentException(
                        "Todos os alunos devem estar concluídos antes do encerramento."))
                .when(service).closeOffer(ID_OFERTA, professor, "Lições");

        String view = controller.closeOffer(ID_OFERTA, form, result, authentication, model, redirectAttributes);

        assertEquals(DASHBOARD, view);
        verify(redirectAttributes).addFlashAttribute("errorMessage",
                "Todos os alunos devem estar concluídos antes do encerramento.");
        verify(redirectAttributes, never()).addFlashAttribute(eq("successMessage"), any());
    }

    // ------------------------------------------------------------------
    // Downloads
    // ------------------------------------------------------------------

    @Test
    void downloadPlan1() {
        WorkPlan plano = new WorkPlan();
        plano.setContentType("application/pdf");
        plano.setFileName("plano.pdf");
        plano.setFileFid("fid-plano");
        when(service.getWorkPlan(inscricao)).thenReturn(plano);
        when(storageService.read("fid-plano")).thenReturn(new byte[]{1, 2});

        ResponseEntity<byte[]> resposta = controller.downloadPlan(ID_OFERTA, ID_ALUNO, authentication);

        assertEquals(200, resposta.getStatusCode().value());
        assertEquals(MediaType.APPLICATION_PDF, resposta.getHeaders().getContentType());
        assertEquals("inline; filename=\"plano.pdf\"",
                resposta.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION));
        assertArrayEquals(new byte[]{1, 2}, resposta.getBody());
    }

    @Test
    void downloadReport1() {
        Report relatorio = new Report();
        relatorio.setContentType("application/pdf");
        relatorio.setFileName("relatorio.pdf");
        relatorio.setFileFid("fid-rel");
        when(service.getReport(inscricao)).thenReturn(relatorio);
        when(storageService.read("fid-rel")).thenReturn(new byte[]{3});

        ResponseEntity<byte[]> resposta = controller.downloadReport(ID_OFERTA, ID_ALUNO, authentication);

        assertEquals(200, resposta.getStatusCode().value());
        assertEquals("inline; filename=\"relatorio.pdf\"",
                resposta.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION));
        assertArrayEquals(new byte[]{3}, resposta.getBody());
    }

    @Test
    void downloadDocumentation1() {
        Documentation doc = new Documentation();
        doc.setContentType("application/pdf");
        doc.setFileName("comprovante.pdf");
        doc.setFileFid("fid-doc");
        when(service.getDocumentation(inscricao)).thenReturn(doc);
        when(storageService.read("fid-doc")).thenReturn(new byte[]{4});

        ResponseEntity<byte[]> resposta = controller.downloadDocumentation(ID_OFERTA, ID_ALUNO, authentication);

        assertEquals(200, resposta.getStatusCode().value());
        assertEquals("inline; filename=\"comprovante.pdf\"",
                resposta.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION));
        assertArrayEquals(new byte[]{4}, resposta.getBody());
    }
}
 