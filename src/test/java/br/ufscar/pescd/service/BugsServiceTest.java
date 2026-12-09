package br.ufscar.pescd.service;

import br.ufscar.pescd.dto.OfferForm;
import br.ufscar.pescd.dto.ResponsavelDashboardDTO;
import br.ufscar.pescd.entity.Offer;
import br.ufscar.pescd.entity.OfferStudent;
import br.ufscar.pescd.entity.User;
import br.ufscar.pescd.enums.OfferStatus;
import br.ufscar.pescd.enums.StudentOfferStatus;
import br.ufscar.pescd.enums.UserRole;
import br.ufscar.pescd.repository.DocumentationRepository;
import br.ufscar.pescd.repository.OfferRepository;
import br.ufscar.pescd.repository.OfferStudentRepository;
import br.ufscar.pescd.repository.ReportRepository;
import br.ufscar.pescd.repository.StatusChangeLogRepository;
import br.ufscar.pescd.repository.UserRepository;
import br.ufscar.pescd.repository.WorkPlanRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testes derivados da especificação que, com o código atual, devem FALHAR.
 * Cada um documenta um bug candidato. Rodar com: mvn test -Dgroups=bug -DexcludedTestGroups=nenhum
 */
@Tag("bug")
class BugsServiceTest {

    private OfferRepository offerRepository;
    private OfferStudentRepository offerStudentRepository;
    private UserRepository userRepository;
    private SecretaryOfferService secretaryService;
    private ProfessorResponsavelService responsavelService;

    private User professor;

    @BeforeEach
    void preenche() {
        offerRepository = mock(OfferRepository.class);
        offerStudentRepository = mock(OfferStudentRepository.class);
        userRepository = mock(UserRepository.class);
        OfferApiMapper mapper = mock(OfferApiMapper.class);

        secretaryService = new SecretaryOfferService(offerRepository, offerStudentRepository, userRepository,
                mock(PasswordEncoder.class), mock(StatusChangeLogRepository.class), mapper);
        responsavelService = new ProfessorResponsavelService(offerStudentRepository,
                mock(WorkPlanRepository.class), mock(ReportRepository.class), mock(DocumentationRepository.class),
                mock(StatusChangeLogRepository.class), offerRepository, mapper);

        professor = new User();
        professor.setId(2L);
        professor.setUsername("prof");
        professor.setRole(UserRole.PROFESSOR);
    }


    /*
    BUG-02 (S.01 RN-2) — Criação de oferta com data de fim igual ou anterior à de início:
    A regra de negócio que exige que a data de término seja posterior à data de início estava restrita ao controller web e ao metodo createOfferForApi,
         deixando o metodo principal SecretaryOfferService.createOffer desprotegido caso fosse chamado diretamente.
         A correção centralizou a verificação no início de SecretaryOfferService.createOffer,
          lançando IllegalArgumentException sempre que endDate não for posterior a startDate (impedindo a persistência no
          banco) e removendo a validação duplicada em createOfferForApi. */                                                                                                                                                                                                             lançando IllegalArgumentException sempre que endDate não for posterior a startDate (impedindo a persistência no banco) e removendo a validação duplicada em createOfferForApi.*/
    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    @DisplayName("BUG-02 / S.01 RN-2: o service não pode criar oferta com data de fim igual ou anterior à de início")
    void bug02_createOfferDeveValidarDatas(long diasDeDiferenca) {
        User secretario = new User();
        secretario.setUsername("secretaria");
        when(userRepository.findById(2L)).thenReturn(Optional.of(professor));
        when(userRepository.findByUsername("secretaria")).thenReturn(Optional.of(secretario));
        when(offerRepository.save(any(Offer.class))).thenAnswer(i -> i.getArgument(0));

        LocalDate inicio = LocalDate.of(2026, 3, 1);
        OfferForm form = new OfferForm();
        form.setSemester("2026/1");
        form.setStartDate(inicio);
        form.setEndDate(inicio.plusDays(diasDeDiferenca));
        form.setResponsibleProfessorId(2L);

        assertThrows(RuntimeException.class, () -> secretaryService.createOffer(form, "secretaria"));
        verify(offerRepository, never()).save(any());
    }

    @Test
    @DisplayName("BUG-09 / RNG-4: uma oferta concluída não pode voltar para 'aguardando encerramento'")
    void bug09_closeOfferNaoPodeReabrirOfertaConcluida() {
        Offer oferta = new Offer();
        oferta.setId(1L);
        oferta.setStatus(OfferStatus.CONCLUIDA);
        oferta.setResponsibleProfessor(professor);
        OfferStudent aluno = new OfferStudent();
        aluno.setOffer(oferta);
        aluno.setStatus(StudentOfferStatus.CONCLUIDO_RESPONSAVEL);
        when(offerRepository.findById(1L)).thenReturn(Optional.of(oferta));
        when(offerStudentRepository.findByOffer(oferta)).thenReturn(List.of(aluno));

        assertThrows(RuntimeException.class, () -> responsavelService.closeOffer(1L, professor, "Lições"));
        assertEquals(OfferStatus.CONCLUIDA, oferta.getStatus());
        verify(offerRepository, never()).save(any());
    }

    @Test
    @DisplayName("BUG-10 / PR.04 + S.03 RN-2: oferta do responsável sem alunos deve aparecer no painel")
    void bug10_dashboardDeveMostrarOfertaSemAlunos() {
        Offer semAlunos = new Offer();
        semAlunos.setId(5L);
        semAlunos.setSemester("2026/1");
        semAlunos.setResponsibleProfessor(professor);
        when(offerRepository.findByResponsibleProfessor(professor)).thenReturn(List.of(semAlunos));
        when(offerStudentRepository.findByOffer_ResponsibleProfessor(professor)).thenReturn(List.of());

        List<ResponsavelDashboardDTO> painel = responsavelService.getDashboard(professor);

        assertEquals(1, painel.size());
        assertSame(semAlunos, painel.get(0).getOffer());
        assertTrue(painel.get(0).getStudents().isEmpty());
    }
}