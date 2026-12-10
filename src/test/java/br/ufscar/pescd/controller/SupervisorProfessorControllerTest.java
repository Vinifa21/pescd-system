
package br.ufscar.pescd.controller;

import br.ufscar.pescd.dto.ApprovePlanFormDTO;
import br.ufscar.pescd.dto.ApproveReportFormDTO;
import br.ufscar.pescd.dto.SupervisorDashboardDTO;
import br.ufscar.pescd.entity.Offer;
import br.ufscar.pescd.entity.OfferStudent;
import br.ufscar.pescd.entity.Report;
import br.ufscar.pescd.entity.StatusChangeLog;
import br.ufscar.pescd.entity.User;
import br.ufscar.pescd.entity.WorkPlan;
import br.ufscar.pescd.repository.UserRepository;
import br.ufscar.pescd.service.SupervisorProfessorService;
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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SupervisorProfessorControllerTest {

    private static final Long ID_OFERTA = 1L;
    private static final Long ID_ALUNO = 3L;
    private static final String DASHBOARD = "redirect:/professor/supervisor/dashboard";

    private SupervisorProfessorService service;
    private UserRepository userRepository;
    private SeaweedFsStorageService storageService;
    private Authentication authentication;
    private RedirectAttributes redirectAttributes;
    private Model model;
    private SupervisorProfessorController controller;

    private User professor;
    private OfferStudent inscricao;

    @BeforeEach
    void preenche() {
        service = mock(SupervisorProfessorService.class);
        userRepository = mock(UserRepository.class);
        storageService = mock(SeaweedFsStorageService.class);
        authentication = mock(Authentication.class);
        redirectAttributes = mock(RedirectAttributes.class);
        model = new ExtendedModelMap();
        controller = new SupervisorProfessorController(service, userRepository, storageService);

        professor = new User();
        professor.setId(2L);
        professor.setUsername("supervisor");
        when(authentication.getName()).thenReturn("supervisor");
        when(userRepository.findByUsername("supervisor")).thenReturn(Optional.of(professor));

        inscricao = new OfferStudent();
        when(service.getEnrollmentForSupervisor(ID_OFERTA, ID_ALUNO, professor)).thenReturn(inscricao);
    }

    // ------------------------------------------------------------------
    // PS.01 - visualizar ofertas e alunos supervisionados
    // ------------------------------------------------------------------

    @Test
    @DisplayName("PS.01: painel lista as ofertas com os alunos supervisionados")
    void dashboard1() {
        List<SupervisorDashboardDTO> painel = List.of(new SupervisorDashboardDTO(new Offer(), List.of()));
        when(service.getDashboard(professor)).thenReturn(painel);

        String view = controller.dashboard(model, authentication);

        assertEquals("professor/supervisor/dashboard", view);
        assertSame(painel, model.asMap().get("dashboard"));
        assertSame(professor, model.asMap().get("professor"));
    }

    @Test
    void dashboard2_usuarioNaoEncontrado() {
        when(userRepository.findByUsername("supervisor")).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class, () -> {
            controller.dashboard(model, authentication);
        });
        assertEquals("Usuário não encontrado.", ex.getMessage());
    }

    // ------------------------------------------------------------------
    // PS.02 - aprovar plano de trabalho
    // ------------------------------------------------------------------

    @Test
    @DisplayName("PS.02 RN-2/RN-3: tela mostra nome do aluno e dados do plano, com formulário de parecer")
    void approvePlanForm1() {
        WorkPlan plano = new WorkPlan();
        when(service.getWorkPlan(inscricao)).thenReturn(plano);

        String view = controller.approvePlanForm(ID_OFERTA, ID_ALUNO, model, authentication);

        assertEquals("professor/supervisor/approve-plan", view);
        assertSame(inscricao, model.asMap().get("offerStudent"));
        assertSame(plano, model.asMap().get("workPlan"));
        assertInstanceOf(ApprovePlanFormDTO.class, model.asMap().get("form"));
    }

    @Test
    @DisplayName("PS.02 RN-3: parecer obrigatório; formulário inválido volta para a tela sem aprovar")
    void approvePlan1_errosDeValidacao() {
        ApprovePlanFormDTO form = new ApprovePlanFormDTO();
        BindingResult result = new BeanPropertyBindingResult(form, "form");
        result.rejectValue("parecer", "NotBlank", "O parecer é obrigatório.");
        WorkPlan plano = new WorkPlan();
        when(service.getWorkPlan(inscricao)).thenReturn(plano);

        String view = controller.approvePlan(ID_OFERTA, ID_ALUNO, form, result, model, authentication,
                redirectAttributes);

        assertEquals("professor/supervisor/approve-plan", view);
        assertSame(inscricao, model.asMap().get("offerStudent"));
        assertSame(plano, model.asMap().get("workPlan"));
        verify(service, never()).approvePlan(any(), any(), any(), any());
    }

    @Test
    @DisplayName("PS.02 RN-4: aprovação com sucesso volta ao painel com mensagem")
    void approvePlan2_sucesso() {
        ApprovePlanFormDTO form = new ApprovePlanFormDTO();
        form.setParecer("Plano adequado");
        BindingResult result = new BeanPropertyBindingResult(form, "form");

        String view = controller.approvePlan(ID_OFERTA, ID_ALUNO, form, result, model, authentication,
                redirectAttributes);

        assertEquals(DASHBOARD, view);
        verify(service).approvePlan(ID_OFERTA, ID_ALUNO, professor, "Plano adequado");
        verify(redirectAttributes).addFlashAttribute("successMessage",
                "Plano de trabalho aprovado com sucesso.");
    }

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
    @DisplayName("Mud2 / PS.02: parecer obrigatório ao reprovar; formulário inválido volta para a tela sem reprovar")
    void rejectPlan1_errosDeValidacao() {
        ApprovePlanFormDTO form = new ApprovePlanFormDTO();
        BindingResult result = new BeanPropertyBindingResult(form, "form");
        result.rejectValue("parecer", "NotBlank", "O parecer é obrigatório.");
        WorkPlan plano = new WorkPlan();
        when(service.getWorkPlan(inscricao)).thenReturn(plano);

        String view = controller.rejectPlan(ID_OFERTA, ID_ALUNO, form, result, model, authentication,
                redirectAttributes);

        assertEquals("professor/supervisor/approve-plan", view);
        assertSame(inscricao, model.asMap().get("offerStudent"));
        assertSame(plano, model.asMap().get("workPlan"));
        verify(service, never()).rejectPlan(any(), any(), any(), any());
    }

    @Test
    @DisplayName("Mud2 / PS.02: reprovação com sucesso volta ao painel com mensagem")
    void rejectPlan2_sucesso() {
        ApprovePlanFormDTO form = new ApprovePlanFormDTO();
        form.setParecer("Ajustar cronograma");
        BindingResult result = new BeanPropertyBindingResult(form, "form");

        String view = controller.rejectPlan(ID_OFERTA, ID_ALUNO, form, result, model, authentication,
                redirectAttributes);

        assertEquals(DASHBOARD, view);
        verify(service).rejectPlan(ID_OFERTA, ID_ALUNO, professor, "Ajustar cronograma");
        verify(redirectAttributes).addFlashAttribute("successMessage",
                "Plano de trabalho reprovado. O envio foi reaberto para o aluno.");
    }


    // ------------------------------------------------------------------
    // PS.03 - aprovar relatório
    // ------------------------------------------------------------------

    @Test
    @DisplayName("PS.03 RN-2/RN-3: tela mostra plano, relatório e logs, com a frequência do aluno pré-preenchida")
    void approveReportForm1() {
        WorkPlan plano = new WorkPlan();
        Report relatorio = new Report();
        relatorio.setFrequency(95);
        List<StatusChangeLog> logs = List.of(new StatusChangeLog());
        when(service.getWorkPlan(inscricao)).thenReturn(plano);
        when(service.getReport(inscricao)).thenReturn(relatorio);
        when(service.getStatusLogs(inscricao)).thenReturn(logs);

        String view = controller.approveReportForm(ID_OFERTA, ID_ALUNO, model, authentication);

        assertEquals("professor/supervisor/approve-report", view);
        assertSame(inscricao, model.asMap().get("offerStudent"));
        assertSame(plano, model.asMap().get("workPlan"));
        assertSame(relatorio, model.asMap().get("report"));
        assertSame(logs, model.asMap().get("statusLogs"));
        assertEquals(5, ((Object[]) model.asMap().get("gradeOptions")).length);
        ApproveReportFormDTO form = assertInstanceOf(ApproveReportFormDTO.class, model.asMap().get("form"));
        assertEquals(95, form.getFrequencia());
    }

    @Test
    @DisplayName("PS.03 RN-3: formulário inválido volta para a tela sem aprovar")
    void approveReport1_errosDeValidacao() {
        ApproveReportFormDTO form = new ApproveReportFormDTO();
        BindingResult result = new BeanPropertyBindingResult(form, "form");
        result.rejectValue("frequencia", "Max", "A frequência deve ser entre 0 e 100.");
        Report relatorio = new Report();
        when(service.getReport(inscricao)).thenReturn(relatorio);

        String view = controller.approveReport(ID_OFERTA, ID_ALUNO, form, result, model, authentication,
                redirectAttributes);

        assertEquals("professor/supervisor/approve-report", view);
        assertSame(relatorio, model.asMap().get("report"));
        assertTrue(model.containsAttribute("gradeOptions"));
        verify(service, never()).approveReport(any(), any(), any(), any());
    }

    @Test
    @DisplayName("PS.03 RN-4: aprovação com sucesso volta ao painel com mensagem")
    void approveReport2_sucesso() {
        ApproveReportFormDTO form = new ApproveReportFormDTO();
        BindingResult result = new BeanPropertyBindingResult(form, "form");

        String view = controller.approveReport(ID_OFERTA, ID_ALUNO, form, result, model, authentication,
                redirectAttributes);

        assertEquals(DASHBOARD, view);
        verify(service).approveReport(ID_OFERTA, ID_ALUNO, professor, form);
        verify(redirectAttributes).addFlashAttribute("successMessage", "Relatório aprovado com sucesso.");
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
    @DisplayName("Mud3 / PS.03: parecer obrigatório ao reprovar relatório; volta para a tela sem reprovar")
    void rejectReport1_parecerEmBranco() {
        ApproveReportFormDTO form = new ApproveReportFormDTO();
        form.setParecer("   ");
        BindingResult result = new BeanPropertyBindingResult(form, "form");
        Report relatorio = new Report();
        when(service.getReport(inscricao)).thenReturn(relatorio);

        String view = controller.rejectReport(ID_OFERTA, ID_ALUNO, form, result, model, authentication,
                redirectAttributes);

        assertEquals("professor/supervisor/approve-report", view);
        assertTrue(result.hasFieldErrors("parecer"));
        assertSame(relatorio, model.asMap().get("report"));
        assertTrue(model.containsAttribute("gradeOptions"));
        verify(service, never()).rejectReport(any(), any(), any(), any());
    }

    @Test
    @DisplayName("Mud3 / PS.03: reprovação de relatório com sucesso volta ao painel com mensagem")
    void rejectReport2_sucesso() {
        ApproveReportFormDTO form = new ApproveReportFormDTO();
        form.setParecer("Detalhar atividades");
        BindingResult result = new BeanPropertyBindingResult(form, "form");

        String view = controller.rejectReport(ID_OFERTA, ID_ALUNO, form, result, model, authentication,
                redirectAttributes);

        assertEquals(DASHBOARD, view);
        verify(service).rejectReport(ID_OFERTA, ID_ALUNO, professor, "Detalhar atividades");
        verify(redirectAttributes).addFlashAttribute("successMessage",
                "Relatório reprovado. O envio foi reaberto para o aluno.");
    }

}
 