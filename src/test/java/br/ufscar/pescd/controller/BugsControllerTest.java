package br.ufscar.pescd.controller;

import br.ufscar.pescd.dto.ApprovePlanFormDTO;
import br.ufscar.pescd.dto.ConcludeReportFormDTO;
import br.ufscar.pescd.entity.Offer;
import br.ufscar.pescd.entity.User;
import br.ufscar.pescd.repository.UserRepository;
import br.ufscar.pescd.service.ProfessorResponsavelService;
import br.ufscar.pescd.service.SecretaryOfferService;
import br.ufscar.pescd.service.SupervisorProfessorService;
import br.ufscar.pescd.storage.SeaweedFsStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testes derivados da especificação que, com o código atual, devem FALHAR.
 * Rodar com: mvn test -Dgroups=bug -DexcludedTestGroups=nenhum
 */
@Tag("bug")
class BugsControllerTest {

    private RedirectAttributes redirectAttributes;
    private Model model;
    private Authentication authentication;
    private UserRepository userRepository;
    private User professor;

    @BeforeEach
    void preenche() {
        redirectAttributes = mock(RedirectAttributes.class);
        model = new ExtendedModelMap();
        authentication = mock(Authentication.class);
        userRepository = mock(UserRepository.class);

        professor = new User();
        professor.setId(2L);
        professor.setUsername("prof");
        when(authentication.getName()).thenReturn("prof");
        when(userRepository.findByUsername("prof")).thenReturn(Optional.of(professor));
    }

    @Test
    @DisplayName("BUG-01 / S.04 RN-2: encerrar pela tela web deve registrar o secretário que encerrou")
    void bug01_encerramentoWebDeveRegistrarSecretario() {
        SecretaryOfferService service = mock(SecretaryOfferService.class);
        SecretaryOfferController controller = new SecretaryOfferController(service);

        controller.closeOffer(5L, redirectAttributes);

        // A versão sem usuário (closeOffer(id)) não registra closedBy.
        // Ao corrigir, o método do controller ganha um parâmetro Authentication
        // e este teste deve passar a verificar closeOffer(5L, "<usuário>").
        verify(service, never()).closeOffer(5L);
    }

    @Test
    @DisplayName("BUG-05 / RNG-2: erro de regra no POST do supervisor (PS.02) não pode escapar do controller")
    void bug05_supervisorAprovarPlanoDeveTratarErro() {
        SupervisorProfessorService service = mock(SupervisorProfessorService.class);
        SupervisorProfessorController controller = new SupervisorProfessorController(
                service, userRepository, mock(SeaweedFsStorageService.class));
        ApprovePlanFormDTO form = new ApprovePlanFormDTO();
        form.setParecer("Plano adequado");
        doThrow(new IllegalArgumentException("Ação indisponível: o status atual é \"Plano aprovado\"."))
                .when(service).approvePlan(1L, 3L, professor, "Plano adequado");

        assertDoesNotThrow(() -> controller.approvePlan(1L, 3L, form,
                new BeanPropertyBindingResult(form, "form"), model, authentication, redirectAttributes));
    }

    @Test
    @DisplayName("BUG-05 / RNG-2: erro de regra no POST do responsável (PR.01) não pode escapar do controller")
    void bug05_responsavelConcluirRelatorioDeveTratarErro() {
        ProfessorResponsavelService service = mock(ProfessorResponsavelService.class);
        ProfessorResponsavelController controller = new ProfessorResponsavelController(
                service, userRepository, mock(SeaweedFsStorageService.class));
        ConcludeReportFormDTO form = new ConcludeReportFormDTO();
        doThrow(new IllegalArgumentException("Ação indisponível: o status atual é \"Concluído pelo responsável\"."))
                .when(service).concludeReport(1L, 3L, professor, form);

        assertDoesNotThrow(() -> controller.concludeReport(1L, 3L, form,
                new BeanPropertyBindingResult(form, "form"), model, authentication, redirectAttributes));
    }

    @Test
    @DisplayName("BUG-11 / RNG-1: o formulário de encerramento não pode abrir para quem não é o responsável da oferta")
    void bug11_formularioDeEncerramentoDeveConferirResponsavel() {
        ProfessorResponsavelService service = mock(ProfessorResponsavelService.class);
        ProfessorResponsavelController controller = new ProfessorResponsavelController(
                service, userRepository, mock(SeaweedFsStorageService.class));
        User outroResponsavel = new User();
        outroResponsavel.setId(99L);
        Offer oferta = new Offer();
        oferta.setId(1L);
        oferta.setResponsibleProfessor(outroResponsavel);
        when(service.getOffer(1L)).thenReturn(oferta);

        assertThrows(RuntimeException.class, () -> controller.closeOfferForm(1L, model, authentication));
    }
}