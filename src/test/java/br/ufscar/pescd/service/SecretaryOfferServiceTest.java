
package br.ufscar.pescd.service;

import br.ufscar.pescd.dto.ImportStudentsResponse;
import br.ufscar.pescd.dto.OfferDetailsResponse;
import br.ufscar.pescd.dto.OfferForm;
import br.ufscar.pescd.dto.OfferStudentDetailsResponse;
import br.ufscar.pescd.dto.OfferSummaryResponse;
import br.ufscar.pescd.dto.SecretaryCloseOfferPreviewResponse;
import br.ufscar.pescd.dto.StudentForm;
import br.ufscar.pescd.dto.UserSummaryResponse;
import br.ufscar.pescd.entity.Offer;
import br.ufscar.pescd.entity.OfferStudent;
import br.ufscar.pescd.entity.StatusChangeLog;
import br.ufscar.pescd.entity.User;
import br.ufscar.pescd.enums.OfferStatus;
import br.ufscar.pescd.enums.StudentOfferStatus;
import br.ufscar.pescd.enums.UserRole;
import br.ufscar.pescd.repository.OfferRepository;
import br.ufscar.pescd.repository.OfferStudentRepository;
import br.ufscar.pescd.repository.StatusChangeLogRepository;
import br.ufscar.pescd.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SecretaryOfferServiceTest {

    private static final Long ID_OFERTA = 1L;
    private static final Long ID_PROFESSOR = 2L;
    private static final String CABECALHO = "RA,NOME_COMPLETO,EMAIL\n";

    private OfferRepository offerRepository;
    private OfferStudentRepository offerStudentRepository;
    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private StatusChangeLogRepository statusChangeLogRepository;
    private OfferApiMapper offerApiMapper;
    private SecretaryOfferService service;

    private Offer oferta;
    private User professor;
    private User secretario;

    @BeforeEach
    void preenche() {
        offerRepository = mock(OfferRepository.class);
        offerStudentRepository = mock(OfferStudentRepository.class);
        userRepository = mock(UserRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        statusChangeLogRepository = mock(StatusChangeLogRepository.class);
        offerApiMapper = mock(OfferApiMapper.class);
        service = new SecretaryOfferService(offerRepository, offerStudentRepository, userRepository,
                passwordEncoder, statusChangeLogRepository, offerApiMapper);

        oferta = new Offer();
        oferta.setId(ID_OFERTA);
        oferta.setStatus(OfferStatus.EM_ANDAMENTO);

        professor = new User();
        professor.setId(ID_PROFESSOR);
        professor.setRole(UserRole.PROFESSOR);

        secretario = new User();
        secretario.setUsername("secretaria");

        when(offerRepository.findById(ID_OFERTA)).thenReturn(Optional.of(oferta));
        when(offerRepository.save(any(Offer.class))).thenAnswer(i -> i.getArgument(0));
        when(userRepository.findById(ID_PROFESSOR)).thenReturn(Optional.of(professor));
        when(userRepository.findByUsername("secretaria")).thenReturn(Optional.of(secretario));
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenAnswer(i -> "hash(" + i.getArgument(0) + ")");
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private OfferForm formOferta() {
        OfferForm form = new OfferForm();
        form.setName("Oferta Teste");
        form.setSemester("2026/1");
        form.setStartDate(LocalDate.of(2026, 3, 1));
        form.setEndDate(LocalDate.of(2026, 7, 31));
        form.setResponsibleProfessorId(ID_PROFESSOR);
        return form;
    }

    private StudentForm formAluno(String email) {
        StudentForm form = new StudentForm();
        form.setFullName("Ana Silva");
        form.setEmail(email);
        form.setRa("123456");
        return form;
    }

    private User alunoExistente(String email) {
        User u = new User();
        u.setEmail(email);
        u.setUsername(email);
        u.setRole(UserRole.ALUNO);
        return u;
    }

    private MultipartFile csv(String conteudo) throws IOException {
        MultipartFile f = mock(MultipartFile.class);
        when(f.isEmpty()).thenReturn(false);
        when(f.getInputStream()).thenReturn(new ByteArrayInputStream(conteudo.getBytes(StandardCharsets.UTF_8)));
        return f;
    }

    // ------------------------------------------------------------------
    // S.03 / V.01 - consultas
    // ------------------------------------------------------------------

    @Test
    @DisplayName("V.01 RN-2: a lista usa a ordenação por semestre decrescente do repository")
    void listOffers1() {
        List<Offer> ofertas = List.of(oferta);
        when(offerRepository.findAllByOrderBySemesterDesc()).thenReturn(ofertas);

        assertSame(ofertas, service.listOffers());
    }

    @Test
    void listOffersForApi1() {
        OfferSummaryResponse resumo = mock(OfferSummaryResponse.class);
        when(offerRepository.findAllByOrderBySemesterDesc()).thenReturn(List.of(oferta));
        when(offerApiMapper.toOfferSummary(oferta)).thenReturn(resumo);

        assertEquals(List.of(resumo), service.listOffersForApi());
    }

    @Test
    void getOffer1_existente() {
        assertSame(oferta, service.getOffer(ID_OFERTA));
    }

    @Test
    void getOffer2_inexistente() {
        when(offerRepository.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.getOffer(99L);
        });
        assertEquals("Oferta não encontrada.", ex.getMessage());
    }

    @Test
    @DisplayName("S.03 RN-2: detalhes da oferta trazem os alunos inscritos")
    void getOfferStudents1() {
        List<OfferStudent> alunos = List.of(new OfferStudent());
        when(offerStudentRepository.findByOffer(oferta)).thenReturn(alunos);

        assertSame(alunos, service.getOfferStudents(ID_OFERTA));
    }

    @Test
    void getOfferDetailsForApi1() {
        List<OfferStudent> alunos = List.of(new OfferStudent());
        OfferDetailsResponse detalhes = mock(OfferDetailsResponse.class);
        when(offerStudentRepository.findByOffer(oferta)).thenReturn(alunos);
        when(offerApiMapper.toOfferDetails(oferta, alunos)).thenReturn(detalhes);

        assertSame(detalhes, service.getOfferDetailsForApi(ID_OFERTA));
    }

    @Test
    @DisplayName("S.03 RN-3: detalhes do aluno na oferta")
    void getStudentDetailsForApi1() {
        OfferStudent aluno = new OfferStudent();
        aluno.setOffer(oferta);
        OfferStudentDetailsResponse detalhes = mock(OfferStudentDetailsResponse.class);
        when(offerStudentRepository.findById(7L)).thenReturn(Optional.of(aluno));
        when(offerApiMapper.toOfferStudentDetails(aluno)).thenReturn(detalhes);

        assertSame(detalhes, service.getStudentDetailsForApi(ID_OFERTA, 7L));
    }

    @Test
    void getStudentDetailsForApi2_alunoDeOutraOferta() {
        Offer outra = new Offer();
        outra.setId(2L);
        OfferStudent aluno = new OfferStudent();
        aluno.setOffer(outra);
        when(offerStudentRepository.findById(7L)).thenReturn(Optional.of(aluno));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.getStudentDetailsForApi(ID_OFERTA, 7L);
        });
        assertEquals("O aluno informado não pertence a esta oferta.", ex.getMessage());
    }

    @Test
    void getStudentDetailsForApi3_alunoInexistente() {
        when(offerStudentRepository.findById(7L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.getStudentDetailsForApi(ID_OFERTA, 7L);
        });
        assertEquals("Aluno da oferta não encontrado.", ex.getMessage());
    }

    @Test
    @DisplayName("S.03 RN-3: logs de mudança de status do aluno")
    void getStudentLogs1() {
        OfferStudent aluno = new OfferStudent();
        List<StatusChangeLog> logs = List.of(new StatusChangeLog());
        when(offerStudentRepository.findById(7L)).thenReturn(Optional.of(aluno));
        when(statusChangeLogRepository.findByOfferStudentOrderByChangedAtAsc(aluno)).thenReturn(logs);

        assertSame(logs, service.getStudentLogs(7L));
    }

    @Test
    void getStudentLogs2_alunoInexistente() {
        when(offerStudentRepository.findById(7L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> {
            service.getStudentLogs(7L);
        });
    }

    @Test
    @DisplayName("S.01 RN-3: professores disponíveis vêm do BD")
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
    // S.01 - criar oferta
    // ------------------------------------------------------------------

    @Test
    @DisplayName("S.01 RN-1/RN-4: oferta criada com dados do formulário, em andamento e com o criador registrado")
    void createOffer1_sucesso() {
        Offer criada = service.createOffer(formOferta(), "secretaria");

        assertEquals("Oferta Teste", criada.getName());
        assertEquals("2026/1", criada.getSemester());
        assertEquals(LocalDate.of(2026, 3, 1), criada.getStartDate());
        assertEquals(LocalDate.of(2026, 7, 31), criada.getEndDate());
        assertEquals(OfferStatus.EM_ANDAMENTO, criada.getStatus());
        assertSame(professor, criada.getResponsibleProfessor());
        assertSame(secretario, criada.getCreatedBy());
        verify(offerRepository).save(criada);
    }

    @Test
    @DisplayName("S.01 RN-1: nome informado é aparado")
    void createOffer2_nomeComEspacos() {
        OfferForm form = formOferta();
        form.setName("  Minha Oferta  ");

        assertEquals("Minha Oferta", service.createOffer(form, "secretaria").getName());
    }

    @Test
    @DisplayName("S.01 RN-1: nome não preenchido gera string a partir do semestre")
    void createOffer3_nomeNulo() {
        OfferForm form = formOferta();
        form.setName(null);

        assertEquals("Oferta PESCD 2026/1", service.createOffer(form, "secretaria").getName());
    }

    @Test
    @DisplayName("S.01 RN-1: nome em branco também gera string a partir do semestre")
    void createOffer4_nomeEmBranco() {
        OfferForm form = formOferta();
        form.setName("   ");

        assertEquals("Oferta PESCD 2026/1", service.createOffer(form, "secretaria").getName());
    }

    @Test
    @DisplayName("S.01 RN-3: professor responsável inexistente é rejeitado")
    void createOffer5_professorInexistente() {
        when(userRepository.findById(ID_PROFESSOR)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.createOffer(formOferta(), "secretaria");
        });
        assertEquals("Professor responsável inválido.", ex.getMessage());
        verify(offerRepository, never()).save(any());
    }

    @Test
    @DisplayName("S.01 RN-3: responsável precisa ser da lista de professores")
    void createOffer6_responsavelNaoEhProfessor() {
        professor.setRole(UserRole.ALUNO);

        assertThrows(IllegalArgumentException.class, () -> {
            service.createOffer(formOferta(), "secretaria");
        });
        verify(offerRepository, never()).save(any());
    }

    @Test
    @DisplayName("S.01 RN-4: criador não encontrado impede a criação")
    void createOffer7_criadorInexistente() {
        when(userRepository.findByUsername("fantasma")).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.createOffer(formOferta(), "fantasma");
        });
        assertEquals("Usuário criador não encontrado.", ex.getMessage());
        verify(offerRepository, never()).save(any());
    }

    @Test
    @DisplayName("S.01 RN-2 (API): data de fim igual ou anterior à de início é rejeitada")
    void createOfferForApi1_fimNaoPosterior() {
        OfferForm igual = formOferta();
        igual.setEndDate(igual.getStartDate());
        OfferForm antes = formOferta();
        antes.setEndDate(antes.getStartDate().minusDays(1));

        IllegalArgumentException ex1 = assertThrows(IllegalArgumentException.class, () -> {
            service.createOfferForApi(igual, "secretaria");
        });
        assertThrows(IllegalArgumentException.class, () -> {
            service.createOfferForApi(antes, "secretaria");
        });
        assertEquals("A data de fim deve ser depois da data de início.", ex1.getMessage());
        verify(offerRepository, never()).save(any());
    }

    @Test
    @DisplayName("S.01 RN-2 (API): data de fim posterior cria a oferta")
    void createOfferForApi2_sucesso() {
        OfferSummaryResponse resumo = mock(OfferSummaryResponse.class);
        when(offerApiMapper.toOfferSummary(any(Offer.class))).thenReturn(resumo);

        assertSame(resumo, service.createOfferForApi(formOferta(), "secretaria"));
        verify(offerRepository).save(any(Offer.class));
    }

    @Test
    @DisplayName("S.01 (API): datas ausentes não passam pela comparação (campos obrigatórios são validados antes)")
    void createOfferForApi3_semDatas() {
        OfferSummaryResponse resumo = mock(OfferSummaryResponse.class);
        when(offerApiMapper.toOfferSummary(any(Offer.class))).thenReturn(resumo);
        OfferForm semInicio = formOferta();
        semInicio.setStartDate(null);
        OfferForm semFim = formOferta();
        semFim.setEndDate(null);

        assertSame(resumo, service.createOfferForApi(semInicio, "secretaria"));
        assertSame(resumo, service.createOfferForApi(semFim, "secretaria"));
    }

    // ------------------------------------------------------------------
    // S.02 - adicionar alunos manualmente
    // ------------------------------------------------------------------

    @Test
    @DisplayName("S.02 RN-1/RN-3: aluno novo é cadastrado com e-mail como usuário e RA como senha")
    void addStudent1_alunoNovo() {
        service.addStudent(ID_OFERTA, formAluno("ana@ufscar.br"));

        ArgumentCaptor<User> usuarioCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(usuarioCaptor.capture());
        User criado = usuarioCaptor.getValue();
        assertEquals("Ana Silva", criado.getFullName());
        assertEquals("ana@ufscar.br", criado.getEmail());
        assertEquals("ana@ufscar.br", criado.getUsername());
        assertEquals("hash(123456)", criado.getPassword());
        assertEquals(UserRole.ALUNO, criado.getRole());
        assertTrue(criado.getEnabled());

        ArgumentCaptor<OfferStudent> inscricaoCaptor = ArgumentCaptor.forClass(OfferStudent.class);
        verify(offerStudentRepository).save(inscricaoCaptor.capture());
        assertSame(oferta, inscricaoCaptor.getValue().getOffer());
        assertSame(criado, inscricaoCaptor.getValue().getStudent());
        assertEquals(StudentOfferStatus.NAO_ENVIADO, inscricaoCaptor.getValue().getStatus());
    }

    @Test
    @DisplayName("S.02 RN-2: aluno que já existe no BD é apenas adicionado à oferta")
    void addStudent2_alunoExistente() {
        User existente = alunoExistente("ana@ufscar.br");
        when(userRepository.findByEmail("ana@ufscar.br")).thenReturn(Optional.of(existente));

        service.addStudent(ID_OFERTA, formAluno("ana@ufscar.br"));

        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(anyString());
        ArgumentCaptor<OfferStudent> captor = ArgumentCaptor.forClass(OfferStudent.class);
        verify(offerStudentRepository).save(captor.capture());
        assertSame(existente, captor.getValue().getStudent());
    }

    @Test
    @DisplayName("S.02 RN-2: o e-mail não existe, mas o nome de usuário já está em uso")
    void addStudent3_usernameJaExiste() {
        when(userRepository.existsByUsername("ana@ufscar.br")).thenReturn(true);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.addStudent(ID_OFERTA, formAluno("ana@ufscar.br"));
        });
        assertEquals("Já existe um usuário com este e-mail.", ex.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    void addStudent4_emailDeUsuarioQueNaoEhAluno() {
        User prof = alunoExistente("prof@ufscar.br");
        prof.setRole(UserRole.PROFESSOR);
        when(userRepository.findByEmail("prof@ufscar.br")).thenReturn(Optional.of(prof));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.addStudent(ID_OFERTA, formAluno("prof@ufscar.br"));
        });
        assertEquals("O e-mail informado pertence a um usuário que não é aluno.", ex.getMessage());
        verify(offerStudentRepository, never()).save(any());
    }

    @Test
    void addStudent5_alunoJaInscrito() {
        User existente = alunoExistente("ana@ufscar.br");
        when(userRepository.findByEmail("ana@ufscar.br")).thenReturn(Optional.of(existente));
        when(offerStudentRepository.existsByOfferAndStudent(oferta, existente)).thenReturn(true);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.addStudent(ID_OFERTA, formAluno("ana@ufscar.br"));
        });
        assertEquals("Este aluno já está inscrito nesta oferta.", ex.getMessage());
        verify(offerStudentRepository, never()).save(any());
    }

    @Test
    @DisplayName("RNG-4: oferta concluída não aceita novos alunos")
    void addStudent6_ofertaConcluida() {
        oferta.setStatus(OfferStatus.CONCLUIDA);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.addStudent(ID_OFERTA, formAluno("ana@ufscar.br"));
        });
        assertEquals("A oferta está concluída e não pode mais ser alterada.", ex.getMessage());
        verify(userRepository, never()).save(any());
        verify(offerStudentRepository, never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(value = OfferStatus.class, names = "CONCLUIDA", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("S.02: ofertas não concluídas aceitam novos alunos")
    void addStudent7_ofertaNaoConcluida(OfferStatus status) {
        oferta.setStatus(status);

        service.addStudent(ID_OFERTA, formAluno("ana@ufscar.br"));

        verify(offerStudentRepository).save(any(OfferStudent.class));
    }

    @Test
    void addStudentForApi1() {
        OfferDetailsResponse detalhes = mock(OfferDetailsResponse.class);
        List<OfferStudent> alunos = List.of(new OfferStudent());
        when(offerStudentRepository.findByOffer(oferta)).thenReturn(alunos);
        when(offerApiMapper.toOfferDetails(oferta, alunos)).thenReturn(detalhes);

        assertSame(detalhes, service.addStudentForApi(ID_OFERTA, formAluno("ana@ufscar.br")));
        verify(offerStudentRepository).save(any(OfferStudent.class));
    }

    // ------------------------------------------------------------------
    // S.02 RN-3 - importar alunos por CSV
    // ------------------------------------------------------------------

    @Test
    @DisplayName("S.02 RN-3: e-mail novo cadastra aluno (usuário = e-mail, senha = RA) e inscreve")
    void importCsv1_alunosNovos() throws IOException {
        MultipartFile arquivo = csv(CABECALHO
                + " 111 , Ana Silva , ana@ufscar.br \n"
                + "222,Bruno Souza,bruno@ufscar.br\n");

        int inscritos = service.importStudentsFromCsv(ID_OFERTA, arquivo);

        assertEquals(2, inscritos);
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository, times(2)).save(captor.capture());
        User primeiro = captor.getAllValues().get(0);
        assertEquals("Ana Silva", primeiro.getFullName());
        assertEquals("ana@ufscar.br", primeiro.getEmail());
        assertEquals("ana@ufscar.br", primeiro.getUsername());
        assertEquals("hash(111)", primeiro.getPassword());
        assertEquals(UserRole.ALUNO, primeiro.getRole());
        verify(offerStudentRepository, times(2)).save(any(OfferStudent.class));
    }

    @Test
    @DisplayName("S.02 RN-3: e-mail que já existe no BD apenas inscreve o aluno")
    void importCsv2_alunoExistenteApenasInscrito() throws IOException {
        User existente = alunoExistente("ana@ufscar.br");
        when(userRepository.findByEmail("ana@ufscar.br")).thenReturn(Optional.of(existente));
        MultipartFile arquivo = csv(CABECALHO + "111,Ana Silva,ana@ufscar.br\n");

        int inscritos = service.importStudentsFromCsv(ID_OFERTA, arquivo);

        assertEquals(1, inscritos);
        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(anyString());
        verify(offerStudentRepository).save(any(OfferStudent.class));
    }

    @Test
    @DisplayName("S.02 RN-3: aluno já inscrito na oferta não é contado nem duplicado")
    void importCsv3_alunoJaInscritoNaoContaDuplicado() throws IOException {
        User existente = alunoExistente("ana@ufscar.br");
        when(userRepository.findByEmail("ana@ufscar.br")).thenReturn(Optional.of(existente));
        when(offerStudentRepository.existsByOfferAndStudent(oferta, existente)).thenReturn(true);
        MultipartFile arquivo = csv(CABECALHO
                + "111,Ana Silva,ana@ufscar.br\n"
                + "222,Bruno Souza,bruno@ufscar.br\n");

        int inscritos = service.importStudentsFromCsv(ID_OFERTA, arquivo);

        assertEquals(1, inscritos);
        verify(offerStudentRepository, times(1)).save(any(OfferStudent.class));
    }

    @Test
    @DisplayName("S.02 RN-3: linhas em branco são ignoradas")
    void importCsv4_linhasEmBranco() throws IOException {
        MultipartFile arquivo = csv(CABECALHO
                + "111,Ana Silva,ana@ufscar.br\n"
                + "\n"
                + "   \n"
                + "222,Bruno Souza,bruno@ufscar.br\n");

        assertEquals(2, service.importStudentsFromCsv(ID_OFERTA, arquivo));
    }

    @Test
    @DisplayName("S.02 RN-3: somente o cabeçalho não inscreve ninguém")
    void importCsv5_somenteCabecalho() throws IOException {
        assertEquals(0, service.importStudentsFromCsv(ID_OFERTA, csv(CABECALHO)));
    }

    @Test
    @DisplayName("S.02 RN-3: linha com menos de 3 colunas informa o número da linha")
    void importCsv6_colunasInsuficientes() throws IOException {
        MultipartFile arquivo = csv(CABECALHO + "111,Ana Silva\n");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.importStudentsFromCsv(ID_OFERTA, arquivo);
        });
        assertEquals("Linha 2 inválida: esperado RA,NOME_COMPLETO,EMAIL.", ex.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {",Ana Silva,ana@ufscar.br", "111, ,ana@ufscar.br", "111,Ana Silva,"})
    @DisplayName("S.02 RN-3: RA, nome e e-mail são obrigatórios em cada linha")
    void importCsv7_camposVazios(String linha) throws IOException {
        MultipartFile arquivo = csv(CABECALHO + linha + "\n");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.importStudentsFromCsv(ID_OFERTA, arquivo);
        });
        assertEquals("Linha 2 possui campos vazios.", ex.getMessage());
        verify(offerStudentRepository, never()).save(any());
    }

    @Test
    void importCsv8_arquivoNulo() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.importStudentsFromCsv(ID_OFERTA, null);
        });
        assertEquals("Selecione um arquivo CSV.", ex.getMessage());
    }

    @Test
    void importCsv9_arquivoVazio() {
        MultipartFile vazio = mock(MultipartFile.class);
        when(vazio.isEmpty()).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> {
            service.importStudentsFromCsv(ID_OFERTA, vazio);
        });
    }

    @Test
    void importCsv10_semNenhumaLinha() throws IOException {
        MultipartFile arquivo = csv("");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.importStudentsFromCsv(ID_OFERTA, arquivo);
        });
        assertEquals("O arquivo CSV está vazio.", ex.getMessage());
    }

    @Test
    @DisplayName("RNG-4: oferta concluída não aceita importação")
    void importCsv11_ofertaConcluida() throws IOException {
        oferta.setStatus(OfferStatus.CONCLUIDA);
        MultipartFile arquivo = csv(CABECALHO + "111,Ana Silva,ana@ufscar.br\n");

        assertThrows(IllegalArgumentException.class, () -> {
            service.importStudentsFromCsv(ID_OFERTA, arquivo);
        });
        verify(arquivo, never()).getInputStream();
    }

    @Test
    void importCsv12_falhaNaLeitura() throws IOException {
        MultipartFile arquivo = mock(MultipartFile.class);
        when(arquivo.isEmpty()).thenReturn(false);
        IOException causa = new IOException("disco");
        when(arquivo.getInputStream()).thenThrow(causa);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.importStudentsFromCsv(ID_OFERTA, arquivo);
        });
        assertEquals("Não foi possível ler o arquivo CSV.", ex.getMessage());
        assertSame(causa, ex.getCause());
    }

    @Test
    void importStudentsFromCsvForApi1() throws IOException {
        OfferDetailsResponse detalhes = mock(OfferDetailsResponse.class);
        List<OfferStudent> alunos = List.of(new OfferStudent());
        when(offerStudentRepository.findByOffer(oferta)).thenReturn(alunos);
        when(offerApiMapper.toOfferDetails(oferta, alunos)).thenReturn(detalhes);

        ImportStudentsResponse resposta = service.importStudentsFromCsvForApi(ID_OFERTA,
                csv(CABECALHO + "111,Ana Silva,ana@ufscar.br\n"));

        assertEquals(1, resposta.enrolled());
        assertSame(detalhes, resposta.offer());
    }

    // ------------------------------------------------------------------
    // S.04 - encerrar oferta
    // ------------------------------------------------------------------

    @Test
    @DisplayName("S.04 RN-2: encerrar conclui a oferta e registra timestamp e secretário")
    void closeOffer1_sucesso() {
        oferta.setStatus(OfferStatus.AGUARDANDO_ENCERRAMENTO_SECRETARIO);

        Offer encerrada = service.closeOffer(ID_OFERTA, "secretaria");

        assertEquals(OfferStatus.CONCLUIDA, encerrada.getStatus());
        assertNotNull(encerrada.getClosedAt());
        assertSame(secretario, encerrada.getClosedBy());
        verify(offerRepository).save(oferta);
    }

    @Test
    @DisplayName("S.04: encerramento sem usuário informado conclui a oferta mas não registra o secretário")
    void closeOffer2_semUsuario() {
        oferta.setStatus(OfferStatus.AGUARDANDO_ENCERRAMENTO_SECRETARIO);

        service.closeOffer(ID_OFERTA);

        assertEquals(OfferStatus.CONCLUIDA, oferta.getStatus());
        assertNotNull(oferta.getClosedAt());
        assertNull(oferta.getClosedBy());
        verify(userRepository, never()).findByUsername(anyString());
    }

    @ParameterizedTest
    @EnumSource(value = OfferStatus.class, names = "AGUARDANDO_ENCERRAMENTO_SECRETARIO",
            mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("S.04 PC-2: só encerra oferta aguardando encerramento do secretário")
    void closeOffer3_statusInvalido(OfferStatus status) {
        oferta.setStatus(status);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.closeOffer(ID_OFERTA, "secretaria");
        });
        assertEquals("A oferta ainda não está aguardando encerramento do secretário.", ex.getMessage());
        verify(offerRepository, never()).save(any());
    }

    @Test
    void closeOffer4_secretarioNaoEncontrado() {
        oferta.setStatus(OfferStatus.AGUARDANDO_ENCERRAMENTO_SECRETARIO);
        when(userRepository.findByUsername("fantasma")).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.closeOffer(ID_OFERTA, "fantasma");
        });
        assertEquals("Secretário autenticado não encontrado.", ex.getMessage());
        verify(offerRepository, never()).save(any());
    }

    @Test
    void closeOffer5_ofertaInexistente() {
        when(offerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> {
            service.closeOffer(99L, "secretaria");
        });
    }

    @Test
    void closeOfferForApi1() {
        oferta.setStatus(OfferStatus.AGUARDANDO_ENCERRAMENTO_SECRETARIO);
        OfferSummaryResponse resumo = mock(OfferSummaryResponse.class);
        when(offerApiMapper.toOfferSummary(oferta)).thenReturn(resumo);

        assertSame(resumo, service.closeOfferForApi(ID_OFERTA, "secretaria"));
        assertEquals(OfferStatus.CONCLUIDA, oferta.getStatus());
    }

    @Test
    @DisplayName("S.04 RN-2: prévia de encerramento permite confirmar e traz instruções")
    void getCloseOfferPreviewForApi1_podeEncerrar() {
        oferta.setStatus(OfferStatus.AGUARDANDO_ENCERRAMENTO_SECRETARIO);
        OfferSummaryResponse resumo = mock(OfferSummaryResponse.class);
        when(offerApiMapper.toOfferSummary(oferta)).thenReturn(resumo);

        SecretaryCloseOfferPreviewResponse previa = service.getCloseOfferPreviewForApi(ID_OFERTA);

        assertTrue(previa.canClose());
        assertSame(resumo, previa.offer());
        assertFalse(previa.instructions().isBlank());
    }

    @ParameterizedTest
    @EnumSource(value = OfferStatus.class, names = "AGUARDANDO_ENCERRAMENTO_SECRETARIO",
            mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("S.04 RN-1: nos demais status a prévia não permite encerrar")
    void getCloseOfferPreviewForApi2_naoPodeEncerrar(OfferStatus status) {
        oferta.setStatus(status);

        assertFalse(service.getCloseOfferPreviewForApi(ID_OFERTA).canClose());
    }
}
 