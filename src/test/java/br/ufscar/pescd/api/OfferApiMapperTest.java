package br.ufscar.pescd.api;

import br.ufscar.pescd.dto.OfferStudentSummaryResponse;
import br.ufscar.pescd.dto.StatusLogResponse;
import br.ufscar.pescd.dto.UserSummaryResponse;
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
import br.ufscar.pescd.repository.OfferStudentRepository;
import br.ufscar.pescd.repository.ReportRepository;
import br.ufscar.pescd.repository.StatusChangeLogRepository;
import br.ufscar.pescd.repository.WorkPlanRepository;
import br.ufscar.pescd.service.OfferApiMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Os records de resposta são lidos por posição do componente (a mesma ordem do
 * construtor usado pelo mapper), para não depender dos nomes dos acessores.
 */
class OfferApiMapperTest {

    private OfferStudentRepository offerStudentRepository;
    private WorkPlanRepository workPlanRepository;
    private DocumentationRepository documentationRepository;
    private ReportRepository reportRepository;
    private StatusChangeLogRepository statusChangeLogRepository;
    private OfferApiMapper mapper;

    private User professor;

    @BeforeEach
    void preenche() {
        offerStudentRepository = mock(OfferStudentRepository.class);
        workPlanRepository = mock(WorkPlanRepository.class);
        documentationRepository = mock(DocumentationRepository.class);
        reportRepository = mock(ReportRepository.class);
        statusChangeLogRepository = mock(StatusChangeLogRepository.class);
        mapper = new OfferApiMapper(offerStudentRepository, workPlanRepository, documentationRepository,
                reportRepository, statusChangeLogRepository);

        professor = new User();
        professor.setId(1L);
        professor.setFullName("Prof Silva");
        professor.setEmail("prof@ufscar.br");
        professor.setUsername("prof");
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static Object campo(Object registro, int indice) {
        try {
            return registro.getClass().getRecordComponents()[indice].getAccessor().invoke(registro);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private Offer oferta() {
        Offer o = new Offer();
        o.setId(1L);
        o.setName("Oferta 2026/1");
        o.setSemester("2026/1");
        o.setStartDate(LocalDate.of(2026, 3, 1));
        o.setEndDate(LocalDate.of(2026, 7, 31));
        o.setStatus(OfferStatus.EM_ANDAMENTO);
        o.setCreatedAt(LocalDateTime.of(2026, 2, 1, 10, 0));
        o.setResponsibleProfessor(professor);
        return o;
    }

    private OfferStudent inscricao(StudentOfferStatus status) {
        User aluno = new User();
        aluno.setId(3L);
        aluno.setFullName("Ana Aluna");
        aluno.setEmail("ana@ufscar.br");
        aluno.setUsername("ana");
        OfferStudent os = new OfferStudent();
        os.setId(7L);
        os.setOffer(oferta());
        os.setStudent(aluno);
        os.setStatus(status);
        os.setCreatedAt(LocalDateTime.of(2026, 3, 2, 9, 0));
        return os;
    }

    private OfferStudent concluidoPorRelatorio(int frequencia, GradeOption nota) {
        OfferStudent os = inscricao(StudentOfferStatus.CONCLUIDO_RESPONSAVEL);
        Report r = new Report();
        r.setResponsavelFrequencia(frequencia);
        r.setResponsavelNota(nota);
        r.setResponsavelApprovedAt(LocalDateTime.now());
        when(reportRepository.findByOfferStudent(os)).thenReturn(Optional.of(r));
        return os;
    }

    private OfferStudent concluidoPorDocumentacao(int frequencia, GradeOption nota) {
        OfferStudent os = inscricao(StudentOfferStatus.CONCLUIDO_RESPONSAVEL);
        Documentation d = new Documentation();
        d.setResponsavelFrequencia(frequencia);
        d.setResponsavelNota(nota);
        d.setResponsavelApprovedAt(LocalDateTime.now());
        when(documentationRepository.findByOfferStudent(os)).thenReturn(Optional.of(d));
        return os;
    }

    // ------------------------------------------------------------------
    // Usuário e oferta
    // ------------------------------------------------------------------

    @Test
    void toUserSummary1_nulo() {
        assertNull(mapper.toUserSummary(null));
    }

    @Test
    void toUserSummary2_dados() {
        assertEquals(new UserSummaryResponse(1L, "Prof Silva", "prof@ufscar.br", "prof"),
                mapper.toUserSummary(professor));
    }

    @Test
    @DisplayName("V.01 RN-1 / S.03: resumo da oferta com status, professor responsável e número de alunos")
    void toOfferSummary1() {
        Offer o = oferta();
        when(offerStudentRepository.countByOffer(o)).thenReturn(4L);

        Object resumo = mapper.toOfferSummary(o);

        assertEquals("Em andamento", campo(resumo, 6));
        assertEquals(new UserSummaryResponse(1L, "Prof Silva", "prof@ufscar.br", "prof"), campo(resumo, 11));
        assertNull(campo(resumo, 12));
        assertNull(campo(resumo, 13));
        assertEquals(4L, campo(resumo, 14));
    }

    @Test
    void toOfferSummary2_comSolicitanteEEncerrador() {
        Offer o = oferta();
        o.setStatus(OfferStatus.CONCLUIDA);
        o.setClosureRequestedBy(professor);
        o.setClosedBy(professor);

        Object resumo = mapper.toOfferSummary(o);

        assertEquals("Concluída", campo(resumo, 6));
        assertNotNull(campo(resumo, 12));
        assertNotNull(campo(resumo, 13));
    }

    @Test
    void toOfferDetails1() {
        OfferStudent a = inscricao(StudentOfferStatus.NAO_ENVIADO);
        OfferStudent b = inscricao(StudentOfferStatus.NAO_ENVIADO);

        Object detalhes = mapper.toOfferDetails(oferta(), List.of(a, b));

        assertNotNull(campo(detalhes, 0));
        assertEquals(2, ((List<?>) campo(detalhes, 1)).size());
    }

    // ------------------------------------------------------------------
    // Inscrição do aluno
    // ------------------------------------------------------------------

    @Test
    @DisplayName("S.03 RN-2: aluno sem nenhum envio não tem frequência, nota nem origem da conclusão")
    void toOfferStudentSummary1_semEnvios() {
        OfferStudentSummaryResponse r = mapper.toOfferStudentSummary(inscricao(StudentOfferStatus.NAO_ENVIADO));

        assertNull(r.finalFrequency());
        assertNull(r.finalGrade());
        assertNull(r.completionSource());
        assertNull(campo(r, 2));
        assertEquals("Não enviado", campo(r, 4));
        assertEquals(false, campo(r, 6));
        assertEquals(false, campo(r, 7));
        assertEquals(false, campo(r, 8));
        assertNull(campo(r, 12));
    }

    @Test
    @DisplayName("PR.01: concluído pelo relatório traz frequência e nota finais do responsável")
    void toOfferStudentSummary2_concluidoPorRelatorio() {
        OfferStudent os = concluidoPorRelatorio(90, GradeOption.A);

        OfferStudentSummaryResponse r = mapper.toOfferStudentSummary(os);

        assertEquals("REPORT", r.completionSource());
        assertEquals(90, r.finalFrequency());
        assertEquals(GradeOption.A, r.finalGrade());
        assertEquals("A — Excelente", campo(r, 12));
        assertEquals(true, campo(r, 8));
    }

    @Test
    @DisplayName("PR.02: concluído pela documentação traz frequência e nota finais do responsável")
    void toOfferStudentSummary3_concluidoPorDocumentacao() {
        OfferStudent os = concluidoPorDocumentacao(100, GradeOption.B);

        OfferStudentSummaryResponse r = mapper.toOfferStudentSummary(os);

        assertEquals("DOCUMENTATION", r.completionSource());
        assertEquals(100, r.finalFrequency());
        assertEquals(GradeOption.B, r.finalGrade());
        assertEquals(true, campo(r, 7));
    }

    @Test
    void toOfferStudentSummary4_relatorioSemConclusaoUsaDadosDaDocumentacao() {
        OfferStudent os = inscricao(StudentOfferStatus.RELATORIO_ENVIADO);
        when(reportRepository.findByOfferStudent(os)).thenReturn(Optional.of(new Report()));
        Documentation d = new Documentation();
        d.setResponsavelFrequencia(70);
        d.setResponsavelNota(GradeOption.C);
        d.setResponsavelApprovedAt(LocalDateTime.now());
        when(documentationRepository.findByOfferStudent(os)).thenReturn(Optional.of(d));

        OfferStudentSummaryResponse r = mapper.toOfferStudentSummary(os);

        assertEquals(70, r.finalFrequency());
        assertEquals(GradeOption.C, r.finalGrade());
        assertEquals("DOCUMENTATION", r.completionSource());
    }

    @Test
    void toOfferStudentSummary5_documentacaoSemConclusaoNaoTemOrigem() {
        OfferStudent os = inscricao(StudentOfferStatus.DOCUMENTACAO_ENVIADA);
        when(documentationRepository.findByOfferStudent(os)).thenReturn(Optional.of(new Documentation()));

        OfferStudentSummaryResponse r = mapper.toOfferStudentSummary(os);

        assertNull(r.completionSource());
        assertNull(r.finalFrequency());
        assertEquals(true, campo(r, 7));
    }

    @Test
    void toOfferStudentSummary6_comSupervisorEPlano() {
        OfferStudent os = inscricao(StudentOfferStatus.PLANO_ENVIADO);
        os.setSupervisor(professor);
        when(workPlanRepository.findByOfferStudent(os)).thenReturn(Optional.of(new WorkPlan()));

        Object r = mapper.toOfferStudentSummary(os);

        assertNotNull(campo(r, 2));
        assertEquals(true, campo(r, 6));
    }

    @Test
    void toStudentOfferSummary1() {
        Object r = mapper.toStudentOfferSummary(inscricao(StudentOfferStatus.NAO_ENVIADO));

        assertNotNull(campo(r, 0));
        assertNotNull(campo(r, 1));
    }

    @Test
    void toOfferStudentDetails1() {
        OfferStudent os = inscricao(StudentOfferStatus.PLANO_ENVIADO);
        StatusChangeLog log = new StatusChangeLog();
        log.setNewStatus(StudentOfferStatus.PLANO_ENVIADO);
        when(statusChangeLogRepository.findByOfferStudentOrderByChangedAtAsc(os)).thenReturn(List.of(log));

        Object r = mapper.toOfferStudentDetails(os);

        assertNotNull(campo(r, 0));
        assertNotNull(campo(r, 1));
        assertEquals(1, ((List<?>) campo(r, 2)).size());
    }

    @Test
    void toStudentEnrollmentDetails1_semEnvios() {
        Object r = mapper.toStudentEnrollmentDetails(inscricao(StudentOfferStatus.NAO_ENVIADO));

        assertNull(campo(r, 2));
        assertNull(campo(r, 3));
        assertNull(campo(r, 4));
        assertEquals(0, ((List<?>) campo(r, 5)).size());
    }

    @Test
    void toStudentEnrollmentDetails2_comEnvios() {
        OfferStudent os = inscricao(StudentOfferStatus.RELATORIO_ENVIADO);
        when(workPlanRepository.findByOfferStudent(os)).thenReturn(Optional.of(new WorkPlan()));
        when(documentationRepository.findByOfferStudent(os)).thenReturn(Optional.of(new Documentation()));
        when(reportRepository.findByOfferStudent(os)).thenReturn(Optional.of(new Report()));

        Object r = mapper.toStudentEnrollmentDetails(os);

        assertNotNull(campo(r, 2));
        assertNotNull(campo(r, 3));
        assertNotNull(campo(r, 4));
    }

    // ------------------------------------------------------------------
    // PR.03 RN-2 - estatísticas do encerramento
    // ------------------------------------------------------------------

    @Test
    @DisplayName("PR.03 RN-2: média de frequência, quantidade por estágio e por documentação, e por nota")
    void toResponsibleCloseSummary1_estatisticas() {
        OfferStudent porRelatorio = concluidoPorRelatorio(80, GradeOption.A);
        OfferStudent porDocumentacao = concluidoPorDocumentacao(100, GradeOption.A);
        OfferStudent semConclusao = inscricao(StudentOfferStatus.PLANO_ENVIADO);

        Object r = mapper.toResponsibleCloseSummary(oferta(),
                List.of(porRelatorio, porDocumentacao, semConclusao), true);

        assertEquals(3, ((List<?>) campo(r, 1)).size());
        assertEquals(new BigDecimal("90.00"), campo(r, 2));
        assertEquals(1L, campo(r, 3));
        assertEquals(1L, campo(r, 4));
        assertEquals(Map.of("A", 2L), campo(r, 5));
        assertEquals(true, campo(r, 6));
    }

    @Test
    void toResponsibleCloseSummary2_mediaArredondadaEmDuasCasas() {
        OfferStudent a = concluidoPorRelatorio(70, GradeOption.A);
        OfferStudent b = concluidoPorRelatorio(71, GradeOption.B);
        OfferStudent c = concluidoPorRelatorio(71, GradeOption.B);

        Object r = mapper.toResponsibleCloseSummary(oferta(), List.of(a, b, c), false);

        assertEquals(new BigDecimal("70.67"), campo(r, 2));
        assertEquals(Map.of("A", 1L, "B", 2L), campo(r, 5));
        assertEquals(false, campo(r, 6));
    }

    @Test
    void toResponsibleCloseSummary3_semAlunos() {
        Object r = mapper.toResponsibleCloseSummary(oferta(), List.of(), false);

        assertNull(campo(r, 2));
        assertEquals(0L, campo(r, 3));
        assertEquals(0L, campo(r, 4));
        assertEquals(Map.of(), campo(r, 5));
    }

    // ------------------------------------------------------------------
    // Logs de status
    // ------------------------------------------------------------------

    @Test
    @DisplayName("S.03 RN-3: log de mudança de status com nomes legíveis")
    void toStatusLog1_comStatusAnterior() {
        LocalDateTime quando = LocalDateTime.of(2026, 4, 1, 12, 0);
        StatusChangeLog log = new StatusChangeLog();
        log.setId(1L);
        log.setPreviousStatus(StudentOfferStatus.NAO_ENVIADO);
        log.setNewStatus(StudentOfferStatus.PLANO_ENVIADO);
        log.setDescription("Plano de trabalho enviado");
        log.setChangedAt(quando);

        assertEquals(new StatusLogResponse(1L, StudentOfferStatus.NAO_ENVIADO, "Não enviado",
                        StudentOfferStatus.PLANO_ENVIADO, "Plano enviado", "Plano de trabalho enviado", quando),
                mapper.toStatusLog(log));
    }

    @Test
    void toStatusLog2_semStatusAnterior() {
        StatusChangeLog log = new StatusChangeLog();
        log.setNewStatus(StudentOfferStatus.NAO_ENVIADO);

        Object r = mapper.toStatusLog(log);

        assertNull(campo(r, 1));
        assertNull(campo(r, 2));
        assertEquals("Não enviado", campo(r, 4));
    }

    // ------------------------------------------------------------------
    // Detalhes de plano, relatório e documentação
    // ------------------------------------------------------------------

    @Test
    void toWorkPlanDetails1() {
        WorkPlan plano = new WorkPlan();
        plano.setId(4L);
        plano.setDisciplineCode("COD1");
        plano.setFileName("plano.pdf");

        Object r = mapper.toWorkPlanDetails(plano);

        assertEquals(4L, campo(r, 0));
        assertEquals("COD1", campo(r, 1));
        assertEquals("plano.pdf", campo(r, 4));
    }

    @Test
    void toReportDetails1_semNotas() {
        Object r = mapper.toReportDetails(new Report());

        assertNull(campo(r, 7));
        assertNull(campo(r, 8));
        assertNull(campo(r, 12));
        assertNull(campo(r, 13));
    }

    @Test
    @DisplayName("PS.03 / PR.01: relatório com sugestão do supervisor e nota final do responsável")
    void toReportDetails2_comNotas() {
        Report relatorio = new Report();
        relatorio.setSupervisorNotaSugestao(GradeOption.B);
        relatorio.setResponsavelNota(GradeOption.A);

        Object r = mapper.toReportDetails(relatorio);

        assertEquals("B — Bom", campo(r, 8));
        assertEquals("A — Excelente", campo(r, 13));
    }

    @Test
    void toDocumentationDetails1_semNota() {
        Object r = mapper.toDocumentationDetails(new Documentation());

        assertNull(campo(r, 10));
        assertNull(campo(r, 11));
    }

    @Test
    @DisplayName("PR.02: documentação analisada traz nota e frequência do responsável")
    void toDocumentationDetails2_comNota() {
        Documentation doc = new Documentation();
        doc.setResponsavelNota(GradeOption.E);
        doc.setResponsavelFrequencia(40);

        Object r = mapper.toDocumentationDetails(doc);

        assertEquals(40, campo(r, 9));
        assertEquals("E — Reprovado", campo(r, 11));
    }
}
