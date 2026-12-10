
package br.ufscar.pescd.service;

import br.ufscar.pescd.dto.AnalyzeDocumentationFormDTO;
import br.ufscar.pescd.dto.ConcludeReportFormDTO;
import br.ufscar.pescd.dto.DocumentationDetailsResponse;
import br.ufscar.pescd.dto.OfferDetailsResponse;
import br.ufscar.pescd.dto.OfferStudentDetailsResponse;
import br.ufscar.pescd.dto.OfferStudentSummaryResponse;
import br.ufscar.pescd.dto.OfferSummaryResponse;
import br.ufscar.pescd.dto.ReportDetailsResponse;
import br.ufscar.pescd.dto.ResponsavelDashboardDTO;
import br.ufscar.pescd.dto.ResponsibleCloseOfferSummaryResponse;
import br.ufscar.pescd.entity.Documentation;
import br.ufscar.pescd.entity.Offer;
import br.ufscar.pescd.entity.OfferStudent;
import br.ufscar.pescd.entity.Report;
import br.ufscar.pescd.entity.StatusChangeLog;
import br.ufscar.pescd.entity.User;
import br.ufscar.pescd.entity.WorkPlan;
import br.ufscar.pescd.enums.GradeOption;
import br.ufscar.pescd.enums.OfferStatus;
import br.ufscar.pescd.enums.StudentOfferStatus;
import br.ufscar.pescd.repository.DocumentationRepository;
import br.ufscar.pescd.repository.OfferRepository;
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
import br.ufscar.pescd.dto.ApprovePlanFormDTO;
import static org.junit.jupiter.api.Assertions.assertNull;


class ProfessorResponsavelServiceTest {

    private static final Long ID_OFERTA = 1L;
    private static final Long ID_ALUNO = 3L;


    private OfferRepository offerRepository;
    private OfferStudentRepository offerStudentRepository;
    private WorkPlanRepository workPlanRepository;
    private ReportRepository reportRepository;
    private DocumentationRepository documentationRepository;
    private StatusChangeLogRepository statusChangeLogRepository;
    private OfferApiMapper offerApiMapper;
    private ProfessorResponsavelService service;

    private User professor;
    private User outroProfessor;
    private User aluno;
    private Offer oferta;
    private OfferStudent inscricao;
    private Report relatorio;
    private Documentation documentacao;

    @BeforeEach
    void preenche() {
        offerRepository = mock(OfferRepository.class);
        offerStudentRepository = mock(OfferStudentRepository.class);
        workPlanRepository = mock(WorkPlanRepository.class);
        reportRepository = mock(ReportRepository.class);
        documentationRepository = mock(DocumentationRepository.class);
        statusChangeLogRepository = mock(StatusChangeLogRepository.class);
        offerApiMapper = mock(OfferApiMapper.class);
        service = new ProfessorResponsavelService(offerStudentRepository, workPlanRepository, reportRepository,
                documentationRepository, statusChangeLogRepository, offerRepository, offerApiMapper);

        professor = usuario(2L, "prof", "Prof Responsável");
        outroProfessor = usuario(99L, "outro", "Outro Professor");
        aluno = usuario(ID_ALUNO, "aluno", "Ana Silva");

        oferta = new Offer();
        oferta.setId(ID_OFERTA);
        oferta.setSemester("2026/1");
        oferta.setStatus(OfferStatus.EM_ANDAMENTO);
        oferta.setResponsibleProfessor(professor);

        inscricao = new OfferStudent();
        inscricao.setOffer(oferta);
        inscricao.setStudent(aluno);
        inscricao.setStatus(StudentOfferStatus.RELATORIO_APROVADO_SUPERVISOR);

        relatorio = new Report();
        documentacao = new Documentation();

        when(offerRepository.findById(ID_OFERTA)).thenReturn(Optional.of(oferta));
        when(offerStudentRepository.findByOffer_IdAndStudent_Id(ID_OFERTA, ID_ALUNO))
                .thenReturn(Optional.of(inscricao));
        when(reportRepository.findByOfferStudent(inscricao)).thenReturn(Optional.of(relatorio));
        when(documentationRepository.findByOfferStudent(inscricao)).thenReturn(Optional.of(documentacao));
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private User usuario(Long id, String username, String nomeCompleto) {
        User u = new User();
        u.setId(id);
        u.setUsername(username);
        u.setFullName(nomeCompleto);
        return u;
    }

    private OfferStudent inscricaoDe(String nome, StudentOfferStatus status) {
        OfferStudent os = new OfferStudent();
        os.setOffer(oferta);
        os.setStudent(usuario(null, nome, nome));
        os.setStatus(status);
        return os;
    }

    private ConcludeReportFormDTO formConclusao(Integer frequencia, GradeOption nota) {
        ConcludeReportFormDTO form = new ConcludeReportFormDTO();
        form.setParecer("Parecer do responsável");
        form.setFrequencia(frequencia);
        form.setNota(nota);
        return form;
    }

    private AnalyzeDocumentationFormDTO formAnalise(Integer frequencia, GradeOption nota) {
        AnalyzeDocumentationFormDTO form = new AnalyzeDocumentationFormDTO();
        form.setParecer("Documentação adequada");
        form.setFrequencia(frequencia);
        form.setNota(nota);
        return form;
    }

    // ------------------------------------------------------------------
    // PR.04 - acompanhar ofertas
    // ------------------------------------------------------------------

    @Test
    @DisplayName("PR.04: ofertas do responsável agrupadas e ordenadas por semestre decrescente")
    void getDashboard1() {
        Offer antiga = new Offer();
        antiga.setSemester("2025/2");
        antiga.setResponsibleProfessor(professor);
        OfferStudent daAntiga = new OfferStudent();
        daAntiga.setOffer(antiga);
        OfferStudent a = inscricaoDe("Ana", StudentOfferStatus.NAO_ENVIADO);
        OfferStudent b = inscricaoDe("Bruno", StudentOfferStatus.NAO_ENVIADO);
        when(offerStudentRepository.findByOffer_ResponsibleProfessor(professor))
                .thenReturn(List.of(daAntiga, a, b));

        List<ResponsavelDashboardDTO> dashboard = service.getDashboard(professor);

        assertEquals(2, dashboard.size());
        assertSame(oferta, dashboard.get(0).getOffer());
        assertEquals(2, dashboard.get(0).getStudents().size());
        assertSame(antiga, dashboard.get(1).getOffer());
        assertEquals(1, dashboard.get(1).getStudents().size());
    }

    @Test
    void getDashboard2_semInscricoes() {
        when(offerStudentRepository.findByOffer_ResponsibleProfessor(professor)).thenReturn(List.of());

        assertTrue(service.getDashboard(professor).isEmpty());
    }

    @Test
    void getDashboardForApi1() {
        OfferDetailsResponse detalhes = mock(OfferDetailsResponse.class);
        OfferStudent a = inscricaoDe("Ana", StudentOfferStatus.NAO_ENVIADO);
        when(offerStudentRepository.findByOffer_ResponsibleProfessor(professor)).thenReturn(List.of(a));
        when(offerApiMapper.toOfferDetails(oferta, List.of(a))).thenReturn(detalhes);

        assertEquals(List.of(detalhes), service.getDashboardForApi(professor));
    }

    @Test
    @DisplayName("PR.04 RN-1: o responsável vê os detalhes da sua oferta")
    void getOfferDetailsForApi1() {
        List<OfferStudent> alunos = List.of(inscricao);
        OfferDetailsResponse detalhes = mock(OfferDetailsResponse.class);
        when(offerStudentRepository.findByOffer(oferta)).thenReturn(alunos);
        when(offerApiMapper.toOfferDetails(oferta, alunos)).thenReturn(detalhes);

        assertSame(detalhes, service.getOfferDetailsForApi(ID_OFERTA, professor));
    }

    @Test
    @DisplayName("RNG-1: outro professor não acessa a oferta")
    void getOfferDetailsForApi2_outroProfessor() {
        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () -> {
            service.getOfferDetailsForApi(ID_OFERTA, outroProfessor);
        });
        assertEquals("Você não é o professor responsável desta oferta.", ex.getMessage());
    }

    @Test
    @DisplayName("RNG-1: oferta sem responsável definido nega acesso")
    void getOfferDetailsForApi3_ofertaSemResponsavel() {
        oferta.setResponsibleProfessor(null);

        assertThrows(AccessDeniedException.class, () -> {
            service.getOfferDetailsForApi(ID_OFERTA, professor);
        });
    }

    @Test
    void getOfferDetailsForApi4_ofertaInexistente() {
        when(offerRepository.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.getOfferDetailsForApi(99L, professor);
        });
        assertEquals("Oferta não encontrada.", ex.getMessage());
    }

    @Test
    void searchStudentsByNameForApi1_semNomeRetornaTodos() {
        OfferStudent ana = inscricaoDe("Ana Silva", StudentOfferStatus.NAO_ENVIADO);
        OfferStudent bruno = inscricaoDe("Bruno Souza", StudentOfferStatus.NAO_ENVIADO);
        OfferStudentSummaryResponse resumoAna = mock(OfferStudentSummaryResponse.class);
        OfferStudentSummaryResponse resumoBruno = mock(OfferStudentSummaryResponse.class);
        when(offerStudentRepository.findByOffer(oferta)).thenReturn(List.of(ana, bruno));
        when(offerApiMapper.toOfferStudentSummary(ana)).thenReturn(resumoAna);
        when(offerApiMapper.toOfferStudentSummary(bruno)).thenReturn(resumoBruno);

        assertEquals(List.of(resumoAna, resumoBruno),
                service.searchStudentsByNameForApi(ID_OFERTA, professor, null));
        assertEquals(List.of(resumoAna, resumoBruno),
                service.searchStudentsByNameForApi(ID_OFERTA, professor, "   "));
    }

    @Test
    void searchStudentsByNameForApi2_filtraIgnorandoMaiusculas() {
        OfferStudent ana = inscricaoDe("Ana Silva", StudentOfferStatus.NAO_ENVIADO);
        OfferStudent bruno = inscricaoDe("Bruno Souza", StudentOfferStatus.NAO_ENVIADO);
        OfferStudentSummaryResponse resumoBruno = mock(OfferStudentSummaryResponse.class);
        when(offerStudentRepository.findByOffer(oferta)).thenReturn(List.of(ana, bruno));
        when(offerApiMapper.toOfferStudentSummary(bruno)).thenReturn(resumoBruno);

        assertEquals(List.of(resumoBruno), service.searchStudentsByNameForApi(ID_OFERTA, professor, "  BRUNO "));
    }

    @Test
    void searchStudentsByNameForApi3_semResultados() {
        OfferStudent ana = inscricaoDe("Ana Silva", StudentOfferStatus.NAO_ENVIADO);
        when(offerStudentRepository.findByOffer(oferta)).thenReturn(List.of(ana));

        assertTrue(service.searchStudentsByNameForApi(ID_OFERTA, professor, "xyz").isEmpty());
    }

    // ------------------------------------------------------------------
    // Acesso e leitura de dados do aluno
    // ------------------------------------------------------------------

    @Test
    void getEnrollmentForResponsavel1() {
        assertSame(inscricao, service.getEnrollmentForResponsavel(ID_OFERTA, ID_ALUNO, professor));
    }

    @Test
    void getEnrollmentForResponsavel2_inscricaoNaoEncontrada() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.getEnrollmentForResponsavel(ID_OFERTA, 77L, professor);
        });
        assertEquals("Inscrição não encontrada.", ex.getMessage());
    }

    @Test
    @DisplayName("RNG-1: só o professor responsável da oferta acessa a inscrição")
    void getEnrollmentForResponsavel3_outroProfessor() {
        assertThrows(AccessDeniedException.class, () -> {
            service.getEnrollmentForResponsavel(ID_OFERTA, ID_ALUNO, outroProfessor);
        });
    }

    @Test
    void getEnrollmentDetailsForApi1() {
        OfferStudentDetailsResponse detalhes = mock(OfferStudentDetailsResponse.class);
        when(offerApiMapper.toOfferStudentDetails(inscricao)).thenReturn(detalhes);

        assertSame(detalhes, service.getEnrollmentDetailsForApi(ID_OFERTA, ID_ALUNO, professor));
    }

    @Test
    void getWorkPlan1_existente() {
        WorkPlan plano = new WorkPlan();
        when(workPlanRepository.findByOfferStudent(inscricao)).thenReturn(Optional.of(plano));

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
    void getDocumentation1_existente() {
        assertSame(documentacao, service.getDocumentation(inscricao));
    }

    @Test
    void getDocumentation2_inexistente() {
        when(documentationRepository.findByOfferStudent(inscricao)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.getDocumentation(inscricao);
        });
        assertEquals("Documentação não encontrada.", ex.getMessage());
    }

    @Test
    void getStatusLogs1() {
        List<StatusChangeLog> logs = List.of(new StatusChangeLog());
        when(statusChangeLogRepository.findByOfferStudentOrderByChangedAtAsc(inscricao)).thenReturn(logs);

        assertSame(logs, service.getStatusLogs(inscricao));
    }

    @Test
    void getReportDetailsForApi1() {
        ReportDetailsResponse detalhes = mock(ReportDetailsResponse.class);
        when(offerApiMapper.toReportDetails(relatorio)).thenReturn(detalhes);

        assertSame(detalhes, service.getReportDetailsForApi(ID_OFERTA, ID_ALUNO, professor));
    }

    @Test
    void getDocumentationDetailsForApi1() {
        DocumentationDetailsResponse detalhes = mock(DocumentationDetailsResponse.class);
        when(offerApiMapper.toDocumentationDetails(documentacao)).thenReturn(detalhes);

        assertSame(detalhes, service.getDocumentationDetailsForApi(ID_OFERTA, ID_ALUNO, professor));
    }

    @Test
    void getOffer1() {
        assertSame(oferta, service.getOffer(ID_OFERTA));
    }

    @Test
    void getOfferStudents1() {
        List<OfferStudent> alunos = List.of(inscricao);
        when(offerStudentRepository.findByOffer(oferta)).thenReturn(alunos);

        assertSame(alunos, service.getOfferStudents(ID_OFERTA));
    }

    // ------------------------------------------------------------------
    // PR.01 - concluir relatório
    // ------------------------------------------------------------------

    @Test
    @DisplayName("PR.01 RN-4: ao concluir, grava parecer/frequência/nota, muda o status e registra o log")
    void concludeReport1_sucesso() {
        service.concludeReport(ID_OFERTA, ID_ALUNO, professor, formConclusao(85, GradeOption.A));

        assertEquals("Parecer do responsável", relatorio.getResponsavelParecer());
        assertEquals(85, relatorio.getResponsavelFrequencia());
        assertEquals(GradeOption.A, relatorio.getResponsavelNota());
        assertNotNull(relatorio.getResponsavelApprovedAt());
        verify(reportRepository).save(relatorio);

        ArgumentCaptor<StatusChangeLog> logCaptor = ArgumentCaptor.forClass(StatusChangeLog.class);
        verify(statusChangeLogRepository).save(logCaptor.capture());
        assertEquals(StudentOfferStatus.RELATORIO_APROVADO_SUPERVISOR, logCaptor.getValue().getPreviousStatus());
        assertEquals(StudentOfferStatus.CONCLUIDO_RESPONSAVEL, logCaptor.getValue().getNewStatus());

        assertEquals(StudentOfferStatus.CONCLUIDO_RESPONSAVEL, inscricao.getStatus());
        verify(offerStudentRepository).save(inscricao);
    }

    @Test
    @DisplayName("PR.01 RN-3: frequência e nota do supervisor podem ser alteradas pelo responsável")
    void concludeReport2_valoresDiferentesDoSupervisor() {
        relatorio.setSupervisorFrequencia(80);
        relatorio.setSupervisorNotaSugestao(GradeOption.B);

        service.concludeReport(ID_OFERTA, ID_ALUNO, professor, formConclusao(70, GradeOption.C));

        assertEquals(70, relatorio.getResponsavelFrequencia());
        assertEquals(GradeOption.C, relatorio.getResponsavelNota());
        assertEquals(80, relatorio.getSupervisorFrequencia());
        assertEquals(GradeOption.B, relatorio.getSupervisorNotaSugestao());
    }

    @ParameterizedTest
    @EnumSource(value = StudentOfferStatus.class, names = "RELATORIO_APROVADO_SUPERVISOR",
            mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("PR.01 PC-2: só conclui quando o status é 'relatório aprovado pelo supervisor'")
    void concludeReport3_statusInvalido(StudentOfferStatus status) {
        inscricao.setStatus(status);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.concludeReport(ID_OFERTA, ID_ALUNO, professor, formConclusao(85, GradeOption.A));
        });
        assertTrue(ex.getMessage().contains(status.getDisplayName()));
        verify(reportRepository, never()).save(any());
        verify(statusChangeLogRepository, never()).save(any());
    }

    @Test
    void concludeReport4_relatorioInexistente() {
        when(reportRepository.findByOfferStudent(inscricao)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> {
            service.concludeReport(ID_OFERTA, ID_ALUNO, professor, formConclusao(85, GradeOption.A));
        });
        verify(statusChangeLogRepository, never()).save(any());
    }

    @Test
    @DisplayName("RNG-1: outro professor não conclui o relatório")
    void concludeReport5_outroProfessor() {
        assertThrows(AccessDeniedException.class, () -> {
            service.concludeReport(ID_OFERTA, ID_ALUNO, outroProfessor, formConclusao(85, GradeOption.A));
        });
        verify(reportRepository, never()).save(any());
    }

    @Test
    void concludeReportForApi1() {
        OfferStudentSummaryResponse resumo = mock(OfferStudentSummaryResponse.class);
        when(offerApiMapper.toOfferStudentSummary(inscricao)).thenReturn(resumo);

        assertSame(resumo, service.concludeReportForApi(ID_OFERTA, ID_ALUNO, professor,
                formConclusao(85, GradeOption.A)));
        assertEquals(StudentOfferStatus.CONCLUIDO_RESPONSAVEL, inscricao.getStatus());
    }

    // ------------------------------------------------------------------
    // PR.02 - analisar documentação
    // ------------------------------------------------------------------

    @Test
    @DisplayName("PR.02 RN-4: ao finalizar, grava parecer/frequência/nota e conclui o aluno")
    void analyzeDocumentation1_sucesso() {
        inscricao.setStatus(StudentOfferStatus.DOCUMENTACAO_ENVIADA);

        service.analyzeDocumentation(ID_OFERTA, ID_ALUNO, professor, formAnalise(100, GradeOption.B));

        assertEquals("Documentação adequada", documentacao.getResponsavelParecer());
        assertEquals(100, documentacao.getResponsavelFrequencia());
        assertEquals(GradeOption.B, documentacao.getResponsavelNota());
        assertNotNull(documentacao.getResponsavelApprovedAt());
        verify(documentationRepository).save(documentacao);

        ArgumentCaptor<StatusChangeLog> logCaptor = ArgumentCaptor.forClass(StatusChangeLog.class);
        verify(statusChangeLogRepository).save(logCaptor.capture());
        assertEquals(StudentOfferStatus.DOCUMENTACAO_ENVIADA, logCaptor.getValue().getPreviousStatus());
        assertEquals(StudentOfferStatus.CONCLUIDO_RESPONSAVEL, logCaptor.getValue().getNewStatus());
        assertEquals(StudentOfferStatus.CONCLUIDO_RESPONSAVEL, inscricao.getStatus());
    }

    @ParameterizedTest
    @EnumSource(value = StudentOfferStatus.class, names = "DOCUMENTACAO_ENVIADA", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("PR.02 PC-2: só analisa quando o status é 'documentação enviada'")
    void analyzeDocumentation2_statusInvalido(StudentOfferStatus status) {
        inscricao.setStatus(status);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.analyzeDocumentation(ID_OFERTA, ID_ALUNO, professor, formAnalise(100, GradeOption.B));
        });
        assertTrue(ex.getMessage().contains(status.getDisplayName()));
        verify(documentationRepository, never()).save(any());
    }

    @Test
    void analyzeDocumentation3_documentacaoInexistente() {
        inscricao.setStatus(StudentOfferStatus.DOCUMENTACAO_ENVIADA);
        when(documentationRepository.findByOfferStudent(inscricao)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> {
            service.analyzeDocumentation(ID_OFERTA, ID_ALUNO, professor, formAnalise(100, GradeOption.B));
        });
        verify(statusChangeLogRepository, never()).save(any());
    }

    @Test
    @DisplayName("RNG-1: outro professor não analisa a documentação")
    void analyzeDocumentation4_outroProfessor() {
        inscricao.setStatus(StudentOfferStatus.DOCUMENTACAO_ENVIADA);

        assertThrows(AccessDeniedException.class, () -> {
            service.analyzeDocumentation(ID_OFERTA, ID_ALUNO, outroProfessor, formAnalise(100, GradeOption.B));
        });
    }

    @Test
    void analyzeDocumentationForApi1() {
        inscricao.setStatus(StudentOfferStatus.DOCUMENTACAO_ENVIADA);
        OfferStudentSummaryResponse resumo = mock(OfferStudentSummaryResponse.class);
        when(offerApiMapper.toOfferStudentSummary(inscricao)).thenReturn(resumo);

        assertSame(resumo, service.analyzeDocumentationForApi(ID_OFERTA, ID_ALUNO, professor,
                formAnalise(100, GradeOption.B)));
    }

    @Test
    @DisplayName("Mud4 / PR.02: ao devolver documentação, grava parecer, limpa aprovação, volta status para NAO_ENVIADO e registra log")
    void returnDocumentation1_sucesso() {
        inscricao.setStatus(StudentOfferStatus.DOCUMENTACAO_ENVIADA);
        documentacao.setResponsavelFrequencia(100);
        documentacao.setResponsavelNota(GradeOption.A);
        documentacao.setResponsavelApprovedAt(java.time.LocalDateTime.now());

        service.returnDocumentation(ID_OFERTA, ID_ALUNO, professor, "Comprovante ilegível");

        assertEquals("Comprovante ilegível", documentacao.getResponsavelParecer());
        assertNull(documentacao.getResponsavelFrequencia());
        assertNull(documentacao.getResponsavelNota());
        assertNull(documentacao.getResponsavelApprovedAt());
        verify(documentationRepository).save(documentacao);

        ArgumentCaptor<StatusChangeLog> logCaptor = ArgumentCaptor.forClass(StatusChangeLog.class);
        verify(statusChangeLogRepository).save(logCaptor.capture());
        assertEquals(StudentOfferStatus.DOCUMENTACAO_ENVIADA, logCaptor.getValue().getPreviousStatus());
        assertEquals(StudentOfferStatus.NAO_ENVIADO, logCaptor.getValue().getNewStatus());
        assertTrue(logCaptor.getValue().getDescription().contains("Comprovante ilegível"));

        assertEquals(StudentOfferStatus.NAO_ENVIADO, inscricao.getStatus());
        verify(offerStudentRepository).save(inscricao);
    }

    @ParameterizedTest
    @EnumSource(value = StudentOfferStatus.class, names = "DOCUMENTACAO_ENVIADA", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("Mud4 / PR.02: só devolve documentação quando o status é 'documentação enviada'")
    void returnDocumentation2_statusInvalido(StudentOfferStatus status) {
        inscricao.setStatus(status);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.returnDocumentation(ID_OFERTA, ID_ALUNO, professor, "Reenviar comprovante");
        });
        assertTrue(ex.getMessage().contains(status.getDisplayName()));
        verify(documentationRepository, never()).save(any());
        verify(statusChangeLogRepository, never()).save(any());
    }

    @Test
    @DisplayName("Mud4 / RNG-1: outro professor não devolve a documentação")
    void returnDocumentation3_outroProfessor() {
        inscricao.setStatus(StudentOfferStatus.DOCUMENTACAO_ENVIADA);

        assertThrows(AccessDeniedException.class, () -> {
            service.returnDocumentation(ID_OFERTA, ID_ALUNO, outroProfessor, "Reenviar");
        });
        verify(documentationRepository, never()).save(any());
    }

    @Test
    void returnDocumentationForApi1() {
        inscricao.setStatus(StudentOfferStatus.DOCUMENTACAO_ENVIADA);
        OfferStudentSummaryResponse resumo = mock(OfferStudentSummaryResponse.class);
        when(offerApiMapper.toOfferStudentSummary(inscricao)).thenReturn(resumo);
        ApprovePlanFormDTO form = new ApprovePlanFormDTO();
        form.setParecer("Falta assinatura");

        assertSame(resumo, service.returnDocumentationForApi(ID_OFERTA, ID_ALUNO, professor, form));
        assertEquals("Falta assinatura", documentacao.getResponsavelParecer());
        assertEquals(StudentOfferStatus.NAO_ENVIADO, inscricao.getStatus());
    }


    // ------------------------------------------------------------------
    // PR.03 - encerrar oferta
    // ------------------------------------------------------------------

    @Test
    @DisplayName("PR.03 RN-4: com todos concluídos, a oferta passa a aguardar o encerramento do secretário")
    void closeOffer1_sucesso() {
        OfferStudent a = inscricaoDe("Ana", StudentOfferStatus.CONCLUIDO_RESPONSAVEL);
        OfferStudent b = inscricaoDe("Bruno", StudentOfferStatus.CONCLUIDO_RESPONSAVEL);
        when(offerStudentRepository.findByOffer(oferta)).thenReturn(List.of(a, b));

        service.closeOffer(ID_OFERTA, professor, "Boas lições");

        assertEquals(OfferStatus.AGUARDANDO_ENCERRAMENTO_SECRETARIO, oferta.getStatus());
        assertEquals("Boas lições", oferta.getLessonsLearned());
        assertNotNull(oferta.getClosureRequestedAt());
        assertSame(professor, oferta.getClosureRequestedBy());
        verify(offerRepository).save(oferta);
    }

    @ParameterizedTest
    @EnumSource(value = StudentOfferStatus.class, names = "CONCLUIDO_RESPONSAVEL", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("PR.03 PC-2: qualquer aluno não concluído impede o encerramento")
    void closeOffer2_alunoNaoConcluido(StudentOfferStatus pendente) {
        OfferStudent a = inscricaoDe("Ana", StudentOfferStatus.CONCLUIDO_RESPONSAVEL);
        OfferStudent b = inscricaoDe("Bruno", pendente);
        when(offerStudentRepository.findByOffer(oferta)).thenReturn(List.of(a, b));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.closeOffer(ID_OFERTA, professor, "Lições");
        });
        assertEquals("Todos os alunos devem estar concluídos antes do encerramento.", ex.getMessage());
        assertEquals(OfferStatus.EM_ANDAMENTO, oferta.getStatus());
        verify(offerRepository, never()).save(any());
    }

    @Test
    @DisplayName("PR.03: apenas o responsável da oferta pode solicitar o encerramento")
    void closeOffer3_outroProfessor() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.closeOffer(ID_OFERTA, outroProfessor, "Lições");
        });
        assertEquals("Você não é o responsável por esta oferta.", ex.getMessage());
        verify(offerRepository, never()).save(any());
    }

    @Test
    void closeOffer4_ofertaInexistente() {
        when(offerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> {
            service.closeOffer(99L, professor, "Lições");
        });
    }

    @Test
    @DisplayName("PR.03: oferta sem alunos inscritos pode ser enviada para encerramento (allMatch vazio)")
    void closeOffer5_ofertaSemAlunos() {
        when(offerStudentRepository.findByOffer(oferta)).thenReturn(List.of());

        service.closeOffer(ID_OFERTA, professor, "Sem alunos neste semestre");

        assertEquals(OfferStatus.AGUARDANDO_ENCERRAMENTO_SECRETARIO, oferta.getStatus());
    }

    @Test
    void closeOfferForApi1() {
        when(offerStudentRepository.findByOffer(oferta))
                .thenReturn(List.of(inscricaoDe("Ana", StudentOfferStatus.CONCLUIDO_RESPONSAVEL)));
        OfferSummaryResponse resumo = mock(OfferSummaryResponse.class);
        when(offerApiMapper.toOfferSummary(oferta)).thenReturn(resumo);

        assertSame(resumo, service.closeOfferForApi(ID_OFERTA, professor, "Lições"));
    }

    @Test
    @DisplayName("PR.03 RN-1: o resumo indica que o encerramento pode ser solicitado")
    void getCloseOfferSummaryForApi1_podeEncerrar() {
        List<OfferStudent> alunos = List.of(inscricaoDe("Ana", StudentOfferStatus.CONCLUIDO_RESPONSAVEL));
        ResponsibleCloseOfferSummaryResponse resumo = mock(ResponsibleCloseOfferSummaryResponse.class);
        when(offerStudentRepository.findByOffer(oferta)).thenReturn(alunos);
        when(offerApiMapper.toResponsibleCloseSummary(oferta, alunos, true)).thenReturn(resumo);

        assertSame(resumo, service.getCloseOfferSummaryForApi(ID_OFERTA, professor));
    }

    @Test
    @DisplayName("PR.03 RN-1: com aluno pendente, o resumo indica que não pode encerrar")
    void getCloseOfferSummaryForApi2_naoPodeEncerrar() {
        List<OfferStudent> alunos = List.of(inscricaoDe("Ana", StudentOfferStatus.PLANO_ENVIADO));
        ResponsibleCloseOfferSummaryResponse resumo = mock(ResponsibleCloseOfferSummaryResponse.class);
        when(offerStudentRepository.findByOffer(oferta)).thenReturn(alunos);
        when(offerApiMapper.toResponsibleCloseSummary(oferta, alunos, false)).thenReturn(resumo);

        assertSame(resumo, service.getCloseOfferSummaryForApi(ID_OFERTA, professor));
    }
}
 