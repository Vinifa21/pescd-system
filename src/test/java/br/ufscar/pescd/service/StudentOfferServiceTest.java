package br.ufscar.pescd.service;

import br.ufscar.pescd.dto.DocumentationForm;
import br.ufscar.pescd.dto.ReportForm;
import br.ufscar.pescd.dto.StudentEnrollmentDetailsResponse;
import br.ufscar.pescd.dto.StudentOfferSummaryResponse;
import br.ufscar.pescd.dto.UserSummaryResponse;
import br.ufscar.pescd.dto.WorkPlanForm;
import br.ufscar.pescd.entity.Documentation;
import br.ufscar.pescd.entity.Offer;
import br.ufscar.pescd.entity.OfferStudent;
import br.ufscar.pescd.entity.Report;
import br.ufscar.pescd.entity.StatusChangeLog;
import br.ufscar.pescd.entity.User;
import br.ufscar.pescd.entity.WorkPlan;
import br.ufscar.pescd.enums.OfferStatus;
import br.ufscar.pescd.enums.StudentOfferStatus;
import br.ufscar.pescd.enums.UserRole;
import br.ufscar.pescd.repository.DocumentationRepository;
import br.ufscar.pescd.repository.OfferStudentRepository;
import br.ufscar.pescd.repository.ReportRepository;
import br.ufscar.pescd.repository.StatusChangeLogRepository;
import br.ufscar.pescd.repository.UserRepository;
import br.ufscar.pescd.repository.WorkPlanRepository;
import br.ufscar.pescd.storage.SeaweedFsStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("aluno")
class StudentOfferServiceTest {

    private static final Long ID_INSCRICAO = 10L;
    private static final Long ID_SUPERVISOR = 2L;
    private static final long CINCO_MB = 5L * 1024 * 1024;

    private OfferStudentRepository offerStudentRepository;
    private UserRepository userRepository;
    private WorkPlanRepository workPlanRepository;
    private DocumentationRepository documentationRepository;
    private ReportRepository reportRepository;
    private StatusChangeLogRepository statusChangeLogRepository;
    private OfferApiMapper offerApiMapper;
    private SeaweedFsStorageService storageService;
    private StudentOfferService service;

    private User aluno;
    private User professor;
    private Offer oferta;
    private OfferStudent inscricao;

    @BeforeEach
    void preenche() {
        offerStudentRepository = mock(OfferStudentRepository.class);
        userRepository = mock(UserRepository.class);
        workPlanRepository = mock(WorkPlanRepository.class);
        documentationRepository = mock(DocumentationRepository.class);
        reportRepository = mock(ReportRepository.class);
        statusChangeLogRepository = mock(StatusChangeLogRepository.class);
        offerApiMapper = mock(OfferApiMapper.class);
        storageService = mock(SeaweedFsStorageService.class);

        service = new StudentOfferService(offerStudentRepository, userRepository, workPlanRepository,
                documentationRepository, reportRepository, statusChangeLogRepository,
                offerApiMapper, storageService);

        aluno = new User();
        aluno.setId(1L);
        aluno.setUsername("aluno");

        professor = new User();
        professor.setId(ID_SUPERVISOR);
        professor.setUsername("prof");
        professor.setRole(UserRole.PROFESSOR);

        oferta = new Offer();
        oferta.setStatus(OfferStatus.EM_ANDAMENTO);

        inscricao = new OfferStudent();
        inscricao.setId(ID_INSCRICAO);
        inscricao.setOffer(oferta);
        inscricao.setStudent(aluno);
        inscricao.setStatus(StudentOfferStatus.NAO_ENVIADO);

        when(offerStudentRepository.findById(ID_INSCRICAO)).thenReturn(Optional.of(inscricao));
        when(userRepository.findByUsername("aluno")).thenReturn(Optional.of(aluno));
        when(userRepository.findById(ID_SUPERVISOR)).thenReturn(Optional.of(professor));
        when(workPlanRepository.findByOfferStudent(inscricao)).thenReturn(Optional.empty());
        when(documentationRepository.findByOfferStudent(inscricao)).thenReturn(Optional.empty());
        when(reportRepository.findByOfferStudent(inscricao)).thenReturn(Optional.empty());
        when(storageService.store(any(), any(), any())).thenReturn("fid-novo");
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private MultipartFile arquivo(String nome, String tipo, long tamanho) throws IOException {
        MultipartFile f = mock(MultipartFile.class);
        when(f.isEmpty()).thenReturn(false);
        when(f.getSize()).thenReturn(tamanho);
        when(f.getContentType()).thenReturn(tipo);
        when(f.getOriginalFilename()).thenReturn(nome);
        when(f.getBytes()).thenReturn(new byte[]{1, 2, 3});
        return f;
    }

    private MultipartFile pdfValido() throws IOException {
        return arquivo("arquivo.pdf", "application/pdf", 1024);
    }

    private WorkPlanForm formPlano(MultipartFile file) {
        WorkPlanForm form = new WorkPlanForm();
        form.setDisciplineCode("COD1");
        form.setDisciplineName("Engenharia de Software");
        form.setDisciplineCourse("Computação");
        form.setSupervisorId(ID_SUPERVISOR);
        form.setFile(file);
        return form;
    }

    private DocumentationForm formDocumentacao(MultipartFile file) {
        DocumentationForm form = new DocumentationForm();
        form.setInstitutionName("USP");
        form.setDisciplineName("Algoritmos");
        form.setDisciplineCourse("Computação");
        form.setWorkloadHours(60);
        form.setFile(file);
        return form;
    }

    private ReportForm formRelatorio(MultipartFile file) {
        ReportForm form = new ReportForm();
        form.setFrequency(90);
        form.setFile(file);
        return form;
    }

    // ------------------------------------------------------------------
    // getEnrollment / findStudentEnrollments / listagens (AL.01)
    // ------------------------------------------------------------------

    @Test
    void getEnrollment1() {
        assertSame(inscricao, service.getEnrollment(ID_INSCRICAO, "aluno"));
    }

    @Test
    void getEnrollment2_inscricaoNaoEncontrada() {
        when(offerStudentRepository.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.getEnrollment(99L, "aluno");
        });
        assertEquals("Inscrição não encontrada.", ex.getMessage());
    }

    @Test
    void getEnrollment3_inscricaoDeOutroAluno() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.getEnrollment(ID_INSCRICAO, "outro");
        });
        assertEquals("Esta inscrição não pertence ao aluno logado.", ex.getMessage());
    }

    @Test
    void findStudentEnrollments1() {
        when(offerStudentRepository.findByStudent(aluno)).thenReturn(List.of(inscricao));

        assertEquals(List.of(inscricao), service.findStudentEnrollments("aluno"));
    }

    @Test
    void findStudentEnrollments2_alunoNaoEncontrado() {
        when(userRepository.findByUsername("fantasma")).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.findStudentEnrollments("fantasma");
        });
        assertEquals("Aluno não encontrado.", ex.getMessage());
    }

    @Test
    void listEnrollmentsForApi1() {
        StudentOfferSummaryResponse resumo = new StudentOfferSummaryResponse(null, null);
        when(offerStudentRepository.findByStudent(aluno)).thenReturn(List.of(inscricao));
        when(offerApiMapper.toStudentOfferSummary(inscricao)).thenReturn(resumo);

        assertEquals(List.of(resumo), service.listEnrollmentsForApi("aluno"));
    }

    @Test
    void listEnrollmentsForApi2_semInscricoes() {
        when(offerStudentRepository.findByStudent(aluno)).thenReturn(List.of());

        assertTrue(service.listEnrollmentsForApi("aluno").isEmpty());
    }

    @Test
    void getEnrollmentDetailsForApi1() {
        StudentEnrollmentDetailsResponse detalhes =
                new StudentEnrollmentDetailsResponse(null, null, null, null, null, null);
        when(offerApiMapper.toStudentEnrollmentDetails(inscricao)).thenReturn(detalhes);

        assertSame(detalhes, service.getEnrollmentDetailsForApi(ID_INSCRICAO, "aluno"));
    }

    @Test
    void listProfessors1() {
        when(userRepository.findByRole(UserRole.PROFESSOR)).thenReturn(List.of(professor));

        assertEquals(List.of(professor), service.listProfessors());
    }

    @Test
    void listProfessorsForApi1() {
        UserSummaryResponse resumo = mock(UserSummaryResponse.class);
        when(userRepository.findByRole(UserRole.PROFESSOR)).thenReturn(List.of(professor));
        when(offerApiMapper.toUserSummary(professor)).thenReturn(resumo);

        assertEquals(List.of(resumo), service.listProfessorsForApi());
    }

    // ------------------------------------------------------------------
    // getWorkPlan / getDocumentation / getReport / getStatusLogs
    // ------------------------------------------------------------------

    @Test
    void getWorkPlan1_existente() {
        WorkPlan plano = new WorkPlan();
        when(workPlanRepository.findByOfferStudent(inscricao)).thenReturn(Optional.of(plano));

        assertSame(plano, service.getWorkPlan(inscricao));
    }

    @Test
    void getWorkPlan2_inexistente() {
        assertNull(service.getWorkPlan(inscricao));
    }

    @Test
    void getDocumentation1_existente() {
        Documentation doc = new Documentation();
        when(documentationRepository.findByOfferStudent(inscricao)).thenReturn(Optional.of(doc));

        assertSame(doc, service.getDocumentation(inscricao));
    }

    @Test
    void getDocumentation2_inexistente() {
        assertNull(service.getDocumentation(inscricao));
    }

    @Test
    void getReport1_existente() {
        Report relatorio = new Report();
        when(reportRepository.findByOfferStudent(inscricao)).thenReturn(Optional.of(relatorio));

        assertSame(relatorio, service.getReport(inscricao));
    }

    @Test
    void getReport2_inexistente() {
        assertNull(service.getReport(inscricao));
    }

    @Test
    void getStatusLogs1() {
        List<StatusChangeLog> logs = List.of(new StatusChangeLog());
        when(statusChangeLogRepository.findByOfferStudentOrderByChangedAtAsc(inscricao)).thenReturn(logs);

        assertSame(logs, service.getStatusLogs(inscricao));
    }

    // ------------------------------------------------------------------
    // AL.02 - submitWorkPlan
    // ------------------------------------------------------------------

    @Test
    void submitWorkPlan1_sucesso() throws IOException {
        service.submitWorkPlan(ID_INSCRICAO, "aluno", formPlano(pdfValido()));

        ArgumentCaptor<WorkPlan> planoCaptor = ArgumentCaptor.forClass(WorkPlan.class);
        verify(workPlanRepository).save(planoCaptor.capture());
        WorkPlan salvo = planoCaptor.getValue();
        assertEquals("COD1", salvo.getDisciplineCode());
        assertEquals("Engenharia de Software", salvo.getDisciplineName());
        assertEquals("Computação", salvo.getDisciplineCourse());
        assertEquals("arquivo.pdf", salvo.getFileName());
        assertEquals("application/pdf", salvo.getContentType());
        assertEquals("fid-novo", salvo.getFileFid());
        assertSame(inscricao, salvo.getOfferStudent());

        ArgumentCaptor<StatusChangeLog> logCaptor = ArgumentCaptor.forClass(StatusChangeLog.class);
        verify(statusChangeLogRepository).save(logCaptor.capture());
        assertEquals(StudentOfferStatus.NAO_ENVIADO, logCaptor.getValue().getPreviousStatus());
        assertEquals(StudentOfferStatus.PLANO_ENVIADO, logCaptor.getValue().getNewStatus());

        assertEquals(StudentOfferStatus.PLANO_ENVIADO, inscricao.getStatus());
        assertSame(professor, inscricao.getSupervisor());
        verify(offerStudentRepository).save(inscricao);
        verify(storageService).delete((String) null);
    }

    @Test
    void submitWorkPlan2_planoExistenteRemoveArquivoAntigo() throws IOException {
        WorkPlan existente = new WorkPlan();
        existente.setFileFid("fid-antigo");
        when(workPlanRepository.findByOfferStudent(inscricao)).thenReturn(Optional.of(existente));

        service.submitWorkPlan(ID_INSCRICAO, "aluno", formPlano(pdfValido()));

        verify(storageService).delete("fid-antigo");
        verify(workPlanRepository).save(existente);
        assertEquals("fid-novo", existente.getFileFid());
    }

    @ParameterizedTest
    @EnumSource(value = OfferStatus.class, names = "EM_ANDAMENTO", mode = EnumSource.Mode.EXCLUDE)
    void submitWorkPlan3_ofertaForaDeAndamento(OfferStatus status) throws IOException {
        oferta.setStatus(status);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.submitWorkPlan(ID_INSCRICAO, "aluno", formPlano(pdfValido()));
        });
        assertEquals("Esta ação só é permitida em ofertas em andamento.", ex.getMessage());
        verify(workPlanRepository, never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(value = StudentOfferStatus.class, names = "NAO_ENVIADO", mode = EnumSource.Mode.EXCLUDE)
    void submitWorkPlan4_statusDoAlunoInvalido(StudentOfferStatus status) throws IOException {
        inscricao.setStatus(status);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.submitWorkPlan(ID_INSCRICAO, "aluno", formPlano(pdfValido()));
        });
        assertTrue(ex.getMessage().contains(status.getDisplayName()));
        verify(workPlanRepository, never()).save(any());
    }

    @Test
    void submitWorkPlan5_supervisorInexistente() throws IOException {
        when(userRepository.findById(ID_SUPERVISOR)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.submitWorkPlan(ID_INSCRICAO, "aluno", formPlano(pdfValido()));
        });
        assertEquals("Professor supervisor inválido.", ex.getMessage());
    }

    @Test
    void submitWorkPlan6_supervisorNaoEhProfessor() throws IOException {
        UserRole outroPerfil = Arrays.stream(UserRole.values())
                .filter(r -> r != UserRole.PROFESSOR)
                .findFirst()
                .orElseThrow();
        professor.setRole(outroPerfil);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.submitWorkPlan(ID_INSCRICAO, "aluno", formPlano(pdfValido()));
        });
        assertEquals("Professor supervisor inválido.", ex.getMessage());
        verify(storageService, never()).store(any(), any(), any());
    }

    @Test
    void submitWorkPlan7_arquivoNulo() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.submitWorkPlan(ID_INSCRICAO, "aluno", formPlano(null));
        });
        assertEquals("O arquivo é obrigatório.", ex.getMessage());
    }

    @Test
    void submitWorkPlan8_arquivoVazio() {
        MultipartFile vazio = mock(MultipartFile.class);
        when(vazio.isEmpty()).thenReturn(true);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.submitWorkPlan(ID_INSCRICAO, "aluno", formPlano(vazio));
        });
        assertEquals("O arquivo é obrigatório.", ex.getMessage());
    }

    @Test
    void submitWorkPlan9_arquivoMaiorQue5MB() throws IOException {
        MultipartFile grande = arquivo("grande.pdf", "application/pdf", CINCO_MB + 1);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.submitWorkPlan(ID_INSCRICAO, "aluno", formPlano(grande));
        });
        assertEquals("O arquivo deve ter no máximo 5 MB.", ex.getMessage());
    }

    @Test
    void submitWorkPlan10_arquivoExatamente5MBEhAceito() throws IOException {
        MultipartFile limite = arquivo("limite.pdf", "application/pdf", CINCO_MB);

        service.submitWorkPlan(ID_INSCRICAO, "aluno", formPlano(limite));

        assertEquals(StudentOfferStatus.PLANO_ENVIADO, inscricao.getStatus());
    }

    @ParameterizedTest
    @CsvSource({
            "documento.txt, text/plain",
            "imagem.png, image/png",
            "semextensao, application/octet-stream"
    })
    void submitWorkPlan11_formatoNaoPdf(String nome, String tipo) throws IOException {
        MultipartFile naoPdf = arquivo(nome, tipo, 1024);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.submitWorkPlan(ID_INSCRICAO, "aluno", formPlano(naoPdf));
        });
        assertEquals("O arquivo deve estar no formato PDF.", ex.getMessage());
    }

    @Test
    void submitWorkPlan12_pdfIdentificadoPelaExtensao() throws IOException {
        MultipartFile porNome = arquivo("PLANO.PDF", "application/octet-stream", 1024);

        service.submitWorkPlan(ID_INSCRICAO, "aluno", formPlano(porNome));

        assertEquals(StudentOfferStatus.PLANO_ENVIADO, inscricao.getStatus());
    }

    @Test
    void submitWorkPlan13_nomeENulosENaoPdf() throws IOException {
        MultipartFile semNome = arquivo(null, null, 1024);

        assertThrows(IllegalArgumentException.class, () -> {
            service.submitWorkPlan(ID_INSCRICAO, "aluno", formPlano(semNome));
        });
    }

    @Test
    void submitWorkPlan14_pdfPorContentTypeSemNome() throws IOException {
        MultipartFile semNome = arquivo(null, "application/pdf", 1024);

        service.submitWorkPlan(ID_INSCRICAO, "aluno", formPlano(semNome));

        assertEquals(StudentOfferStatus.PLANO_ENVIADO, inscricao.getStatus());
    }

    @Test
    void submitWorkPlan15_falhaNaLeituraDoArquivo() throws IOException {
        MultipartFile quebrado = arquivo("plano.pdf", "application/pdf", 1024);
        IOException causa = new IOException("disco");
        when(quebrado.getBytes()).thenThrow(causa);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.submitWorkPlan(ID_INSCRICAO, "aluno", formPlano(quebrado));
        });
        assertEquals("Não foi possível ler o arquivo enviado.", ex.getMessage());
        assertSame(causa, ex.getCause());
    }

    @Test
    void submitWorkPlan16_inscricaoDeOutroAluno() throws IOException {
        assertThrows(IllegalArgumentException.class, () -> {
            service.submitWorkPlan(ID_INSCRICAO, "outro", formPlano(pdfValido()));
        });
    }

    @Test
    void submitWorkPlanForApi1() throws IOException {
        StudentEnrollmentDetailsResponse detalhes =
                new StudentEnrollmentDetailsResponse(null, null, null, null, null, null);
        when(offerApiMapper.toStudentEnrollmentDetails(inscricao)).thenReturn(detalhes);

        StudentEnrollmentDetailsResponse resposta =
                service.submitWorkPlanForApi(ID_INSCRICAO, "aluno", formPlano(pdfValido()));

        assertSame(detalhes, resposta);
        assertEquals(StudentOfferStatus.PLANO_ENVIADO, inscricao.getStatus());
    }

    @Test
    void submitWorkPlan17_reenvioAposReprovacaoLimpaParecerAnterior() throws IOException {
        WorkPlan existente = new WorkPlan();
        existente.setFileFid("fid-reprovado");
        existente.setSupervisorParecer("Ajustar cronograma");
        when(workPlanRepository.findByOfferStudent(inscricao)).thenReturn(Optional.of(existente));

        service.submitWorkPlan(ID_INSCRICAO, "aluno", formPlano(pdfValido()));

        verify(storageService).delete("fid-reprovado");
        assertNull(existente.getSupervisorParecer());
        assertNull(existente.getSupervisorApprovedAt());
        assertEquals(StudentOfferStatus.PLANO_ENVIADO, inscricao.getStatus());
    }


    // ------------------------------------------------------------------
    // AL.03 - submitDocumentation
    // ------------------------------------------------------------------

    @Test
    void submitDocumentation1_sucesso() throws IOException {
        service.submitDocumentation(ID_INSCRICAO, "aluno", formDocumentacao(pdfValido()));

        ArgumentCaptor<Documentation> docCaptor = ArgumentCaptor.forClass(Documentation.class);
        verify(documentationRepository).save(docCaptor.capture());
        Documentation salvo = docCaptor.getValue();
        assertEquals("USP", salvo.getInstitutionName());
        assertEquals("Algoritmos", salvo.getDisciplineName());
        assertEquals("Computação", salvo.getDisciplineCourse());
        assertEquals(60, salvo.getWorkloadHours());
        assertEquals("fid-novo", salvo.getFileFid());
        assertSame(inscricao, salvo.getOfferStudent());

        assertEquals(StudentOfferStatus.DOCUMENTACAO_ENVIADA, inscricao.getStatus());
        verify(statusChangeLogRepository).save(any(StatusChangeLog.class));
        verify(offerStudentRepository).save(inscricao);
    }

    @Test
    void submitDocumentation2_documentacaoExistenteRemoveArquivoAntigo() throws IOException {
        Documentation existente = new Documentation();
        existente.setFileFid("fid-antigo");
        when(documentationRepository.findByOfferStudent(inscricao)).thenReturn(Optional.of(existente));

        service.submitDocumentation(ID_INSCRICAO, "aluno", formDocumentacao(pdfValido()));

        verify(storageService).delete("fid-antigo");
        verify(documentationRepository).save(existente);
    }

    @Test
    void submitDocumentation3_ofertaForaDeAndamento() throws IOException {
        oferta.setStatus(OfferStatus.EM_ATRASO);

        assertThrows(IllegalArgumentException.class, () -> {
            service.submitDocumentation(ID_INSCRICAO, "aluno", formDocumentacao(pdfValido()));
        });
        verify(documentationRepository, never()).save(any());
    }

    @Test
    void submitDocumentation4_statusDoAlunoInvalido() throws IOException {
        inscricao.setStatus(StudentOfferStatus.PLANO_ENVIADO);

        assertThrows(IllegalArgumentException.class, () -> {
            service.submitDocumentation(ID_INSCRICAO, "aluno", formDocumentacao(pdfValido()));
        });
        verify(documentationRepository, never()).save(any());
    }

    @Test
    void submitDocumentation5_arquivoInvalido() {
        assertThrows(IllegalArgumentException.class, () -> {
            service.submitDocumentation(ID_INSCRICAO, "aluno", formDocumentacao(null));
        });
        verify(documentationRepository, never()).save(any());
    }

    @Test
    void submitDocumentationForApi1() throws IOException {
        StudentEnrollmentDetailsResponse detalhes =
                new StudentEnrollmentDetailsResponse(null, null, null, null, null, null);
        when(offerApiMapper.toStudentEnrollmentDetails(inscricao)).thenReturn(detalhes);

        StudentEnrollmentDetailsResponse resposta =
                service.submitDocumentationForApi(ID_INSCRICAO, "aluno", formDocumentacao(pdfValido()));

        assertSame(detalhes, resposta);
        assertEquals(StudentOfferStatus.DOCUMENTACAO_ENVIADA, inscricao.getStatus());
    }

    @Test
    void submitDocumentation6_reenvioAposDevolucaoLimpaParecerAnterior() throws IOException {
        Documentation existente = new Documentation();
        existente.setFileFid("fid-devolvido");
        existente.setResponsavelParecer("Comprovante ilegível");
        when(documentationRepository.findByOfferStudent(inscricao)).thenReturn(Optional.of(existente));

        service.submitDocumentation(ID_INSCRICAO, "aluno", formDocumentacao(pdfValido()));

        verify(storageService).delete("fid-devolvido");
        assertNull(existente.getResponsavelParecer());
        assertNull(existente.getResponsavelFrequencia());
        assertNull(existente.getResponsavelNota());
        assertNull(existente.getResponsavelApprovedAt());
        assertEquals(StudentOfferStatus.DOCUMENTACAO_ENVIADA, inscricao.getStatus());
    }


    // ------------------------------------------------------------------
    // AL.04 - submitReport
    // ------------------------------------------------------------------

    @Test
    void submitReport1_sucesso() throws IOException {
        inscricao.setStatus(StudentOfferStatus.PLANO_APROVADO);

        service.submitReport(ID_INSCRICAO, "aluno", formRelatorio(pdfValido()));

        ArgumentCaptor<Report> reportCaptor = ArgumentCaptor.forClass(Report.class);
        verify(reportRepository).save(reportCaptor.capture());
        Report salvo = reportCaptor.getValue();
        assertEquals(90, salvo.getFrequency());
        assertEquals("fid-novo", salvo.getFileFid());
        assertSame(inscricao, salvo.getOfferStudent());

        ArgumentCaptor<StatusChangeLog> logCaptor = ArgumentCaptor.forClass(StatusChangeLog.class);
        verify(statusChangeLogRepository).save(logCaptor.capture());
        assertEquals(StudentOfferStatus.PLANO_APROVADO, logCaptor.getValue().getPreviousStatus());
        assertEquals(StudentOfferStatus.RELATORIO_ENVIADO, logCaptor.getValue().getNewStatus());
        assertEquals(StudentOfferStatus.RELATORIO_ENVIADO, inscricao.getStatus());
    }

    @Test
    void submitReport2_relatorioExistenteRemoveArquivoAntigo() throws IOException {
        inscricao.setStatus(StudentOfferStatus.PLANO_APROVADO);
        Report existente = new Report();
        existente.setFileFid("fid-antigo");
        when(reportRepository.findByOfferStudent(inscricao)).thenReturn(Optional.of(existente));

        service.submitReport(ID_INSCRICAO, "aluno", formRelatorio(pdfValido()));

        verify(storageService).delete("fid-antigo");
        verify(reportRepository).save(existente);
    }

    @Test
    void submitReport3_ofertaForaDeAndamento() throws IOException {
        inscricao.setStatus(StudentOfferStatus.PLANO_APROVADO);
        oferta.setStatus(OfferStatus.CONCLUIDA);

        assertThrows(IllegalArgumentException.class, () -> {
            service.submitReport(ID_INSCRICAO, "aluno", formRelatorio(pdfValido()));
        });
        verify(reportRepository, never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(value = StudentOfferStatus.class, names = "PLANO_APROVADO", mode = EnumSource.Mode.EXCLUDE)
    void submitReport4_statusDoAlunoInvalido(StudentOfferStatus status) throws IOException {
        inscricao.setStatus(status);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.submitReport(ID_INSCRICAO, "aluno", formRelatorio(pdfValido()));
        });
        assertTrue(ex.getMessage().contains(status.getDisplayName()));
        verify(reportRepository, never()).save(any());
    }

    @Test
    void submitReport5_arquivoInvalido() {
        inscricao.setStatus(StudentOfferStatus.PLANO_APROVADO);

        assertThrows(IllegalArgumentException.class, () -> {
            service.submitReport(ID_INSCRICAO, "aluno", formRelatorio(null));
        });
        verify(reportRepository, never()).save(any());
    }

    @Test
    void submitReportForApi1() throws IOException {
        inscricao.setStatus(StudentOfferStatus.PLANO_APROVADO);
        StudentEnrollmentDetailsResponse detalhes =
                new StudentEnrollmentDetailsResponse(null, null, null, null, null, null);
        when(offerApiMapper.toStudentEnrollmentDetails(inscricao)).thenReturn(detalhes);

        StudentEnrollmentDetailsResponse resposta =
                service.submitReportForApi(ID_INSCRICAO, "aluno", formRelatorio(pdfValido()));

        assertSame(detalhes, resposta);
        assertEquals(StudentOfferStatus.RELATORIO_ENVIADO, inscricao.getStatus());
    }

    @Test
    void submitReport6_reenvioAposReprovacaoLimpaParecerAnterior() throws IOException {
        inscricao.setStatus(StudentOfferStatus.PLANO_APROVADO);
        Report existente = new Report();
        existente.setFileFid("fid-reprovado");
        existente.setSupervisorParecer("Detalhar atividades");
        when(reportRepository.findByOfferStudent(inscricao)).thenReturn(Optional.of(existente));

        service.submitReport(ID_INSCRICAO, "aluno", formRelatorio(pdfValido()));

        verify(storageService).delete("fid-reprovado");
        assertNull(existente.getSupervisorParecer());
        assertNull(existente.getSupervisorFrequencia());
        assertNull(existente.getSupervisorNotaSugestao());
        assertNull(existente.getSupervisorApprovedAt());
        assertEquals(StudentOfferStatus.RELATORIO_ENVIADO, inscricao.getStatus());
    }

}