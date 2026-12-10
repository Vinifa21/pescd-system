
package br.ufscar.pescd.service;

import br.ufscar.pescd.dto.ApprovePlanFormDTO;
import br.ufscar.pescd.dto.ApproveReportFormDTO;
import br.ufscar.pescd.dto.OfferDetailsResponse;
import br.ufscar.pescd.dto.OfferStudentDetailsResponse;
import br.ufscar.pescd.dto.OfferStudentSummaryResponse;
import br.ufscar.pescd.dto.ReportDetailsResponse;
import br.ufscar.pescd.dto.SupervisorDashboardDTO;
import br.ufscar.pescd.dto.WorkPlanDetailsResponse;
import br.ufscar.pescd.entity.Offer;
import br.ufscar.pescd.entity.OfferStudent;
import br.ufscar.pescd.entity.Report;
import br.ufscar.pescd.entity.StatusChangeLog;
import br.ufscar.pescd.entity.User;
import br.ufscar.pescd.entity.WorkPlan;
import br.ufscar.pescd.enums.GradeOption;
import br.ufscar.pescd.enums.StudentOfferStatus;
import br.ufscar.pescd.repository.OfferStudentRepository;
import br.ufscar.pescd.repository.ReportRepository;
import br.ufscar.pescd.repository.StatusChangeLogRepository;
import br.ufscar.pescd.repository.WorkPlanRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertNull;

class SupervisorProfessorServiceTest {

    private static final Long ID_OFERTA = 1L;
    private static final Long ID_ALUNO = 3L;

    private OfferStudentRepository offerStudentRepository;
    private WorkPlanRepository workPlanRepository;
    private ReportRepository reportRepository;
    private StatusChangeLogRepository statusChangeLogRepository;
    private OfferApiMapper offerApiMapper;
    private SupervisorProfessorService service;

    private User supervisor;
    private User outroProfessor;
    private Offer oferta;
    private OfferStudent inscricao;
    private WorkPlan plano;
    private Report relatorio;

    @BeforeEach
    void preenche() {
        offerStudentRepository = mock(OfferStudentRepository.class);
        workPlanRepository = mock(WorkPlanRepository.class);
        reportRepository = mock(ReportRepository.class);
        statusChangeLogRepository = mock(StatusChangeLogRepository.class);
        offerApiMapper = mock(OfferApiMapper.class);
        service = new SupervisorProfessorService(offerStudentRepository, workPlanRepository, reportRepository,
                statusChangeLogRepository, offerApiMapper);

        supervisor = new User();
        supervisor.setId(2L);
        supervisor.setUsername("supervisor");

        outroProfessor = new User();
        outroProfessor.setId(99L);
        outroProfessor.setUsername("outro");

        User aluno = new User();
        aluno.setId(ID_ALUNO);

        oferta = new Offer();
        oferta.setId(ID_OFERTA);
        oferta.setSemester("2026/1");

        inscricao = new OfferStudent();
        inscricao.setOffer(oferta);
        inscricao.setStudent(aluno);
        inscricao.setSupervisor(supervisor);
        inscricao.setStatus(StudentOfferStatus.PLANO_ENVIADO);

        plano = new WorkPlan();
        relatorio = new Report();

        when(offerStudentRepository.findByOffer_IdAndStudent_Id(ID_OFERTA, ID_ALUNO))
                .thenReturn(Optional.of(inscricao));
        when(workPlanRepository.findByOfferStudent(inscricao)).thenReturn(Optional.of(plano));
        when(reportRepository.findByOfferStudent(inscricao)).thenReturn(Optional.of(relatorio));
    }

    private ApproveReportFormDTO formRelatorio(Integer frequencia, GradeOption nota) {
        ApproveReportFormDTO form = new ApproveReportFormDTO();
        form.setParecer("Relatório satisfatório");
        form.setFrequencia(frequencia);
        form.setNotaSugestao(nota);
        return form;
    }

    // ------------------------------------------------------------------
    // PS.01 - visualizar ofertas e alunos supervisionados
    // ------------------------------------------------------------------

    @Test
    @DisplayName("PS.01 RN-2: lista as ofertas com os alunos sob supervisão, por semestre decrescente")
    void getDashboard1() {
        Offer antiga = new Offer();
        antiga.setSemester("2025/2");
        OfferStudent daAntiga = new OfferStudent();
        daAntiga.setOffer(antiga);
        OfferStudent outroDaAtual = new OfferStudent();
        outroDaAtual.setOffer(oferta);
        when(offerStudentRepository.findBySupervisor(supervisor))
                .thenReturn(List.of(daAntiga, inscricao, outroDaAtual));

        List<SupervisorDashboardDTO> dashboard = service.getDashboard(supervisor);

        assertEquals(2, dashboard.size());
        assertSame(oferta, dashboard.get(0).getOffer());
        assertEquals(2, dashboard.get(0).getSupervisedStudents().size());
        assertSame(antiga, dashboard.get(1).getOffer());
    }

    @Test
    void getDashboard2_semAlunosSupervisionados() {
        when(offerStudentRepository.findBySupervisor(supervisor)).thenReturn(List.of());

        assertTrue(service.getDashboard(supervisor).isEmpty());
    }

    @Test
    void getDashboardForApi1() {
        OfferDetailsResponse detalhes = mock(OfferDetailsResponse.class);
        when(offerStudentRepository.findBySupervisor(supervisor)).thenReturn(List.of(inscricao));
        when(offerApiMapper.toOfferDetails(oferta, List.of(inscricao))).thenReturn(detalhes);

        assertEquals(List.of(detalhes), service.getDashboardForApi(supervisor));
    }

    @Test
    void getEnrollmentDetailsForApi1() {
        OfferStudentDetailsResponse detalhes = mock(OfferStudentDetailsResponse.class);
        when(offerApiMapper.toOfferStudentDetails(inscricao)).thenReturn(detalhes);

        assertSame(detalhes, service.getEnrollmentDetailsForApi(ID_OFERTA, ID_ALUNO, supervisor));
    }

    // ------------------------------------------------------------------
    // Acesso e leitura
    // ------------------------------------------------------------------

    @Test
    void getEnrollmentForSupervisor1() {
        assertSame(inscricao, service.getEnrollmentForSupervisor(ID_OFERTA, ID_ALUNO, supervisor));
    }

    @Test
    void getEnrollmentForSupervisor2_inscricaoNaoEncontrada() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.getEnrollmentForSupervisor(ID_OFERTA, 77L, supervisor);
        });
        assertEquals("Inscrição não encontrada.", ex.getMessage());
    }

    @Test
    @DisplayName("RNG-1: só o supervisor do aluno acessa a inscrição")
    void getEnrollmentForSupervisor3_outroProfessor() {
        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () -> {
            service.getEnrollmentForSupervisor(ID_OFERTA, ID_ALUNO, outroProfessor);
        });
        assertEquals("Você não é o supervisor deste aluno nesta oferta.", ex.getMessage());
    }

    @Test
    @DisplayName("RNG-1: inscrição sem supervisor (fluxo de documentação) nega acesso a qualquer supervisor")
    void getEnrollmentForSupervisor4_semSupervisor() {
        inscricao.setSupervisor(null);

        assertThrows(AccessDeniedException.class, () -> {
            service.getEnrollmentForSupervisor(ID_OFERTA, ID_ALUNO, supervisor);
        });
    }

    @Test
    void getWorkPlan1_existente() {
        assertSame(plano, service.getWorkPlan(inscricao));
    }

    @Test
    void getWorkPlan2_inexistente() {
        when(workPlanRepository.findByOfferStudent(inscricao)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.getWorkPlan(inscricao);
        });
        assertEquals("Plano de trabalho não encontrado.", ex.getMessage());
    }

    @Test
    void getReport1_existente() {
        assertSame(relatorio, service.getReport(inscricao));
    }

    @Test
    void getReport2_inexistente() {
        when(reportRepository.findByOfferStudent(inscricao)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.getReport(inscricao);
        });
        assertEquals("Relatório não encontrado.", ex.getMessage());
    }

    @Test
    void getStatusLogs1() {
        List<StatusChangeLog> logs = List.of(new StatusChangeLog());
        when(statusChangeLogRepository.findByOfferStudentOrderByChangedAtAsc(inscricao)).thenReturn(logs);

        assertSame(logs, service.getStatusLogs(inscricao));
    }

    @Test
    void getWorkPlanDetailsForApi1() {
        WorkPlanDetailsResponse detalhes = mock(WorkPlanDetailsResponse.class);
        when(offerApiMapper.toWorkPlanDetails(plano)).thenReturn(detalhes);

        assertSame(detalhes, service.getWorkPlanDetailsForApi(ID_OFERTA, ID_ALUNO, supervisor));
    }

    @Test
    void getReportDetailsForApi1() {
        ReportDetailsResponse detalhes = mock(ReportDetailsResponse.class);
        when(offerApiMapper.toReportDetails(relatorio)).thenReturn(detalhes);

        assertSame(detalhes, service.getReportDetailsForApi(ID_OFERTA, ID_ALUNO, supervisor));
    }

    // ------------------------------------------------------------------
    // PS.02 - aprovar plano de trabalho
    // ------------------------------------------------------------------

    @Test
    @DisplayName("PS.02 RN-4: ao aprovar, grava parecer e timestamp, muda o status e registra o log")
    void approvePlan1_sucesso() {
        service.approvePlan(ID_OFERTA, ID_ALUNO, supervisor, "Plano adequado");

        assertEquals("Plano adequado", plano.getSupervisorParecer());
        assertNotNull(plano.getSupervisorApprovedAt());
        verify(workPlanRepository).save(plano);

        ArgumentCaptor<StatusChangeLog> logCaptor = ArgumentCaptor.forClass(StatusChangeLog.class);
        verify(statusChangeLogRepository).save(logCaptor.capture());
        assertEquals(StudentOfferStatus.PLANO_ENVIADO, logCaptor.getValue().getPreviousStatus());
        assertEquals(StudentOfferStatus.PLANO_APROVADO, logCaptor.getValue().getNewStatus());

        assertEquals(StudentOfferStatus.PLANO_APROVADO, inscricao.getStatus());
        verify(offerStudentRepository).save(inscricao);
    }

    @ParameterizedTest
    @EnumSource(value = StudentOfferStatus.class, names = "PLANO_ENVIADO", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("PS.02 PC-2: só aprova quando o status é 'plano enviado'")
    void approvePlan2_statusInvalido(StudentOfferStatus status) {
        inscricao.setStatus(status);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.approvePlan(ID_OFERTA, ID_ALUNO, supervisor, "Parecer");
        });
        assertTrue(ex.getMessage().contains(status.getDisplayName()));
        verify(workPlanRepository, never()).save(any());
        verify(statusChangeLogRepository, never()).save(any());
    }

    @Test
    void approvePlan3_planoInexistente() {
        when(workPlanRepository.findByOfferStudent(inscricao)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> {
            service.approvePlan(ID_OFERTA, ID_ALUNO, supervisor, "Parecer");
        });
        verify(statusChangeLogRepository, never()).save(any());
    }

    @Test
    @DisplayName("RNG-1: outro professor não aprova o plano")
    void approvePlan4_outroProfessor() {
        assertThrows(AccessDeniedException.class, () -> {
            service.approvePlan(ID_OFERTA, ID_ALUNO, outroProfessor, "Parecer");
        });
        verify(workPlanRepository, never()).save(any());
    }

    @Test
    void approvePlanForApi1() {
        OfferStudentSummaryResponse resumo = mock(OfferStudentSummaryResponse.class);
        when(offerApiMapper.toOfferStudentSummary(inscricao)).thenReturn(resumo);
        ApprovePlanFormDTO form = new ApprovePlanFormDTO();
        form.setParecer("Plano adequado");

        assertSame(resumo, service.approvePlanForApi(ID_OFERTA, ID_ALUNO, supervisor, form));
        assertEquals("Plano adequado", plano.getSupervisorParecer());
    }

    @Test
    @DisplayName("Mud2 / PS.02: ao reprovar plano, grava parecer, limpa aprovação, volta status para NAO_ENVIADO e registra log")
    void rejectPlan1_sucesso() {
        plano.setSupervisorApprovedAt(java.time.LocalDateTime.now());

        service.rejectPlan(ID_OFERTA, ID_ALUNO, supervisor, "Ajustar cronograma");

        assertEquals("Ajustar cronograma", plano.getSupervisorParecer());
        assertNull(plano.getSupervisorApprovedAt());
        verify(workPlanRepository).save(plano);

        ArgumentCaptor<StatusChangeLog> logCaptor = ArgumentCaptor.forClass(StatusChangeLog.class);
        verify(statusChangeLogRepository).save(logCaptor.capture());
        assertEquals(StudentOfferStatus.PLANO_ENVIADO, logCaptor.getValue().getPreviousStatus());
        assertEquals(StudentOfferStatus.NAO_ENVIADO, logCaptor.getValue().getNewStatus());
        assertTrue(logCaptor.getValue().getDescription().contains("Ajustar cronograma"));

        assertEquals(StudentOfferStatus.NAO_ENVIADO, inscricao.getStatus());
        verify(offerStudentRepository).save(inscricao);
    }

    @ParameterizedTest
    @EnumSource(value = StudentOfferStatus.class, names = "PLANO_ENVIADO", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("Mud2 / PS.02: só reprova plano quando o status é 'plano enviado'")
    void rejectPlan2_statusInvalido(StudentOfferStatus status) {
        inscricao.setStatus(status);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.rejectPlan(ID_OFERTA, ID_ALUNO, supervisor, "Ajustar cronograma");
        });
        assertTrue(ex.getMessage().contains(status.getDisplayName()));
        verify(workPlanRepository, never()).save(any());
        verify(statusChangeLogRepository, never()).save(any());
    }

    @Test
    @DisplayName("Mud2 / RNG-1: outro professor não reprova o plano")
    void rejectPlan3_outroProfessor() {
        assertThrows(AccessDeniedException.class, () -> {
            service.rejectPlan(ID_OFERTA, ID_ALUNO, outroProfessor, "Ajustar");
        });
        verify(workPlanRepository, never()).save(any());
    }

    @Test
    void rejectPlanForApi1() {
        OfferStudentSummaryResponse resumo = mock(OfferStudentSummaryResponse.class);
        when(offerApiMapper.toOfferStudentSummary(inscricao)).thenReturn(resumo);
        ApprovePlanFormDTO form = new ApprovePlanFormDTO();
        form.setParecer("Falta detalhamento");

        assertSame(resumo, service.rejectPlanForApi(ID_OFERTA, ID_ALUNO, supervisor, form));
        assertEquals("Falta detalhamento", plano.getSupervisorParecer());
        assertEquals(StudentOfferStatus.NAO_ENVIADO, inscricao.getStatus());
    }


    // ------------------------------------------------------------------
    // PS.03 - aprovar relatório
    // ------------------------------------------------------------------

    @Test
    @DisplayName("PS.03 RN-4: ao aprovar, grava parecer, frequência e sugestão de nota e muda o status")
    void approveReport1_sucesso() {
        inscricao.setStatus(StudentOfferStatus.RELATORIO_ENVIADO);

        service.approveReport(ID_OFERTA, ID_ALUNO, supervisor, formRelatorio(90, GradeOption.B));

        assertEquals("Relatório satisfatório", relatorio.getSupervisorParecer());
        assertEquals(90, relatorio.getSupervisorFrequencia());
        assertEquals(GradeOption.B, relatorio.getSupervisorNotaSugestao());
        assertNotNull(relatorio.getSupervisorApprovedAt());
        verify(reportRepository).save(relatorio);

        ArgumentCaptor<StatusChangeLog> logCaptor = ArgumentCaptor.forClass(StatusChangeLog.class);
        verify(statusChangeLogRepository).save(logCaptor.capture());
        assertEquals(StudentOfferStatus.RELATORIO_ENVIADO, logCaptor.getValue().getPreviousStatus());
        assertEquals(StudentOfferStatus.RELATORIO_APROVADO_SUPERVISOR, logCaptor.getValue().getNewStatus());
        assertEquals(StudentOfferStatus.RELATORIO_APROVADO_SUPERVISOR, inscricao.getStatus());
    }

    @ParameterizedTest
    @EnumSource(value = StudentOfferStatus.class, names = "RELATORIO_ENVIADO", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("PS.03 PC-2: só aprova quando o status é 'relatório enviado'")
    void approveReport2_statusInvalido(StudentOfferStatus status) {
        inscricao.setStatus(status);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.approveReport(ID_OFERTA, ID_ALUNO, supervisor, formRelatorio(90, GradeOption.B));
        });
        assertTrue(ex.getMessage().contains(status.getDisplayName()));
        verify(reportRepository, never()).save(any());
        verify(statusChangeLogRepository, never()).save(any());
    }

    @Test
    void approveReport3_relatorioInexistente() {
        inscricao.setStatus(StudentOfferStatus.RELATORIO_ENVIADO);
        when(reportRepository.findByOfferStudent(inscricao)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> {
            service.approveReport(ID_OFERTA, ID_ALUNO, supervisor, formRelatorio(90, GradeOption.B));
        });
        verify(statusChangeLogRepository, never()).save(any());
    }

    @Test
    @DisplayName("RNG-1: outro professor não aprova o relatório")
    void approveReport4_outroProfessor() {
        inscricao.setStatus(StudentOfferStatus.RELATORIO_ENVIADO);

        assertThrows(AccessDeniedException.class, () -> {
            service.approveReport(ID_OFERTA, ID_ALUNO, outroProfessor, formRelatorio(90, GradeOption.B));
        });
        verify(reportRepository, never()).save(any());
    }

    @Test
    void approveReportForApi1() {
        inscricao.setStatus(StudentOfferStatus.RELATORIO_ENVIADO);
        OfferStudentSummaryResponse resumo = mock(OfferStudentSummaryResponse.class);
        when(offerApiMapper.toOfferStudentSummary(inscricao)).thenReturn(resumo);

        assertSame(resumo, service.approveReportForApi(ID_OFERTA, ID_ALUNO, supervisor,
                formRelatorio(90, GradeOption.B)));
        assertEquals(StudentOfferStatus.RELATORIO_APROVADO_SUPERVISOR, inscricao.getStatus());
    }

    @Test
    @DisplayName("Mud3 / PS.03: ao reprovar relatório, grava parecer, limpa aprovação, volta status para PLANO_APROVADO e registra log")
    void rejectReport1_sucesso() {
        inscricao.setStatus(StudentOfferStatus.RELATORIO_ENVIADO);
        relatorio.setSupervisorFrequencia(90);
        relatorio.setSupervisorNotaSugestao(GradeOption.B);
        relatorio.setSupervisorApprovedAt(java.time.LocalDateTime.now());

        service.rejectReport(ID_OFERTA, ID_ALUNO, supervisor, "Detalhar atividades realizadas");

        assertEquals("Detalhar atividades realizadas", relatorio.getSupervisorParecer());
        assertNull(relatorio.getSupervisorFrequencia());
        assertNull(relatorio.getSupervisorNotaSugestao());
        assertNull(relatorio.getSupervisorApprovedAt());
        verify(reportRepository).save(relatorio);

        ArgumentCaptor<StatusChangeLog> logCaptor = ArgumentCaptor.forClass(StatusChangeLog.class);
        verify(statusChangeLogRepository).save(logCaptor.capture());
        assertEquals(StudentOfferStatus.RELATORIO_ENVIADO, logCaptor.getValue().getPreviousStatus());
        assertEquals(StudentOfferStatus.PLANO_APROVADO, logCaptor.getValue().getNewStatus());
        assertTrue(logCaptor.getValue().getDescription().contains("Detalhar atividades realizadas"));

        assertEquals(StudentOfferStatus.PLANO_APROVADO, inscricao.getStatus());
        verify(offerStudentRepository).save(inscricao);
    }

    @ParameterizedTest
    @EnumSource(value = StudentOfferStatus.class, names = "RELATORIO_ENVIADO", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("Mud3 / PS.03: só reprova relatório quando o status é 'relatório enviado'")
    void rejectReport2_statusInvalido(StudentOfferStatus status) {
        inscricao.setStatus(status);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.rejectReport(ID_OFERTA, ID_ALUNO, supervisor, "Revisar relatório");
        });
        assertTrue(ex.getMessage().contains(status.getDisplayName()));
        verify(reportRepository, never()).save(any());
        verify(statusChangeLogRepository, never()).save(any());
    }

    @Test
    @DisplayName("Mud3 / RNG-1: outro professor não reprova o relatório")
    void rejectReport3_outroProfessor() {
        inscricao.setStatus(StudentOfferStatus.RELATORIO_ENVIADO);

        assertThrows(AccessDeniedException.class, () -> {
            service.rejectReport(ID_OFERTA, ID_ALUNO, outroProfessor, "Revisar");
        });
        verify(reportRepository, never()).save(any());
    }

    @Test
    void rejectReportForApi1() {
        inscricao.setStatus(StudentOfferStatus.RELATORIO_ENVIADO);
        OfferStudentSummaryResponse resumo = mock(OfferStudentSummaryResponse.class);
        when(offerApiMapper.toOfferStudentSummary(inscricao)).thenReturn(resumo);
        ApprovePlanFormDTO form = new ApprovePlanFormDTO();
        form.setParecer("Falta conclusão");

        assertSame(resumo, service.rejectReportForApi(ID_OFERTA, ID_ALUNO, supervisor, form));
        assertEquals("Falta conclusão", relatorio.getSupervisorParecer());
        assertEquals(StudentOfferStatus.PLANO_APROVADO, inscricao.getStatus());
    }

}
 