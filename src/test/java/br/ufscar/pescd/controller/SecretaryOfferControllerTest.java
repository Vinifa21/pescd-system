
package br.ufscar.pescd.controller;

import br.ufscar.pescd.dto.OfferForm;
import br.ufscar.pescd.dto.StudentForm;
import br.ufscar.pescd.entity.Offer;
import br.ufscar.pescd.entity.OfferStudent;
import br.ufscar.pescd.entity.StatusChangeLog;
import br.ufscar.pescd.entity.User;
import br.ufscar.pescd.service.SecretaryOfferService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.core.Authentication;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SecretaryOfferControllerTest {

    private static final Long ID = 5L;

    private SecretaryOfferService secretaryOfferService;
    private Authentication authentication;
    private RedirectAttributes redirectAttributes;
    private Model model;
    private SecretaryOfferController controller;
    private Offer oferta;

    @BeforeEach
    void preenche() {
        secretaryOfferService = mock(SecretaryOfferService.class);
        authentication = mock(Authentication.class);
        redirectAttributes = mock(RedirectAttributes.class);
        model = new ExtendedModelMap();
        controller = new SecretaryOfferController(secretaryOfferService);

        when(authentication.getName()).thenReturn("secretaria");

        oferta = new Offer();
        oferta.setId(ID);
        when(secretaryOfferService.getOffer(ID)).thenReturn(oferta);
    }

    // BindingResult real: rejectValue/hasErrors funcionam como no Spring de verdade
    private BindingResult resultadoPara(Object form, String nome) {
        return new BeanPropertyBindingResult(form, nome);
    }

    private OfferForm formOferta(LocalDate inicio, LocalDate fim) {
        OfferForm form = new OfferForm();
        form.setSemester("2026/1");
        form.setStartDate(inicio);
        form.setEndDate(fim);
        form.setResponsibleProfessorId(2L);
        return form;
    }

    // ------------------------------------------------------------------
    // S.03 - acompanhar ofertas
    // ------------------------------------------------------------------

    @Test
    @DisplayName("S.03 RN-1: a lista apresenta as ofertas")
    void listOffers1() {
        List<Offer> ofertas = List.of(oferta);
        when(secretaryOfferService.listOffers()).thenReturn(ofertas);

        String view = controller.listOffers(model);

        assertEquals("secretary/offers/list", view);
        assertSame(ofertas, model.asMap().get("offers"));
    }

    @Test
    @DisplayName("S.03 RN-2: detalhes da oferta trazem os alunos inscritos")
    void offerDetails1() {
        List<OfferStudent> alunos = List.of(new OfferStudent());
        when(secretaryOfferService.getOfferStudents(ID)).thenReturn(alunos);

        String view = controller.offerDetails(ID, model);

        assertEquals("secretary/offers/details", view);
        assertSame(oferta, model.asMap().get("offer"));
        assertSame(alunos, model.asMap().get("students"));
    }

    @Test
    @DisplayName("S.03 RN-3: detalhes do aluno trazem logs de mudança de status")
    void studentDetails1() {
        OfferStudent aluno = new OfferStudent();
        List<StatusChangeLog> logs = List.of(new StatusChangeLog());
        when(secretaryOfferService.getOfferStudent(7L)).thenReturn(aluno);
        when(secretaryOfferService.getStudentLogs(7L)).thenReturn(logs);

        String view = controller.studentDetails(ID, 7L, model);

        assertEquals("secretary/offers/student-details", view);
        assertSame(aluno, model.asMap().get("offerStudent"));
        assertSame(logs, model.asMap().get("logs"));
    }

    // ------------------------------------------------------------------
    // S.01 - criar oferta
    // ------------------------------------------------------------------

    @Test
    @DisplayName("S.01 RN-3: o formulário oferece a lista de professores")
    void createForm1() {
        List<User> professores = List.of(new User());
        when(secretaryOfferService.listProfessors()).thenReturn(professores);

        String view = controller.createForm(model);

        assertEquals("secretary/offers/form", view);
        assertInstanceOf(OfferForm.class, model.asMap().get("offerForm"));
        assertSame(professores, model.asMap().get("professors"));
    }

    @Test
    @DisplayName("S.01 RN-2: data de fim posterior à de início cria a oferta e redireciona")
    void create1_sucesso() {
        OfferForm form = formOferta(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 7, 31));
        BindingResult result = resultadoPara(form, "offerForm");

        String view = controller.create(form, result, authentication, model, redirectAttributes);

        assertEquals("redirect:/secretary/offers", view);
        verify(secretaryOfferService).createOffer(form, "secretaria");
        verify(redirectAttributes).addFlashAttribute("successMessage", "Oferta criada com sucesso.");
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1, -30})
    @DisplayName("S.01 RN-2: data de fim igual ou anterior à de início é rejeitada")
    void create2_fimNaoPosterior(long diasDeDiferenca) {
        LocalDate inicio = LocalDate.of(2026, 3, 1);
        OfferForm form = formOferta(inicio, inicio.plusDays(diasDeDiferenca));
        BindingResult result = resultadoPara(form, "offerForm");

        String view = controller.create(form, result, authentication, model, redirectAttributes);

        assertEquals("secretary/offers/form", view);
        assertNotNull(result.getFieldError("endDate"));
        assertEquals("A data de fim deve ser depois da data de início.",
                result.getFieldError("endDate").getDefaultMessage());
        assertTrue(model.containsAttribute("professors"));
        verify(secretaryOfferService, never()).createOffer(any(), any());
    }

    @Test
    @DisplayName("S.01 RN-1: sem data de início, o erro de campo obrigatório devolve o formulário")
    void create3_semDataDeInicio() {
        OfferForm form = formOferta(null, LocalDate.of(2026, 7, 31));
        BindingResult result = resultadoPara(form, "offerForm");
        result.rejectValue("startDate", "NotNull", "A data de início é obrigatória.");

        String view = controller.create(form, result, authentication, model, redirectAttributes);

        assertEquals("secretary/offers/form", view);
        assertTrue(model.containsAttribute("professors"));
        verify(secretaryOfferService, never()).createOffer(any(), any());
    }

    @Test
    @DisplayName("S.01 RN-1: sem data de fim, o erro de campo obrigatório devolve o formulário")
    void create4_semDataDeFim() {
        OfferForm form = formOferta(LocalDate.of(2026, 3, 1), null);
        BindingResult result = resultadoPara(form, "offerForm");
        result.rejectValue("endDate", "NotNull", "A data de fim é obrigatória.");

        String view = controller.create(form, result, authentication, model, redirectAttributes);

        assertEquals("secretary/offers/form", view);
        verify(secretaryOfferService, never()).createOffer(any(), any());
    }

    // ------------------------------------------------------------------
    // S.02 - adicionar alunos
    // ------------------------------------------------------------------

    @Test
    @DisplayName("S.02: tela de alunos mostra a oferta, os inscritos e um formulário novo")
    void manageStudents1_novoFormulario() {
        List<OfferStudent> alunos = List.of(new OfferStudent());
        when(secretaryOfferService.getOfferStudents(ID)).thenReturn(alunos);

        String view = controller.manageStudents(ID, model);

        assertEquals("secretary/offers/students", view);
        assertSame(oferta, model.asMap().get("offer"));
        assertSame(alunos, model.asMap().get("students"));
        assertInstanceOf(StudentForm.class, model.asMap().get("studentForm"));
    }

    @Test
    @DisplayName("S.02: formulário já presente (ex.: após redirecionamento) é preservado")
    void manageStudents2_formularioExistente() {
        StudentForm existente = new StudentForm();
        model.addAttribute("studentForm", existente);

        controller.manageStudents(ID, model);

        assertSame(existente, model.asMap().get("studentForm"));
    }

    @Test
    @DisplayName("S.02 RN-1: formulário inválido volta para a tela sem inscrever")
    void addStudent1_errosDeValidacao() {
        StudentForm form = new StudentForm();
        BindingResult result = resultadoPara(form, "studentForm");
        result.rejectValue("email", "Email", "Informe um e-mail válido.");

        String view = controller.addStudent(ID, form, result, model, redirectAttributes);

        assertEquals("secretary/offers/students", view);
        assertSame(oferta, model.asMap().get("offer"));
        assertTrue(model.containsAttribute("students"));
        verify(secretaryOfferService, never()).addStudent(any(), any());
    }

    @Test
    @DisplayName("S.02 RN-2: aluno adicionado com sucesso")
    void addStudent2_sucesso() {
        StudentForm form = new StudentForm();
        BindingResult result = resultadoPara(form, "studentForm");

        String view = controller.addStudent(ID, form, result, model, redirectAttributes);

        assertEquals("redirect:/secretary/offers/5/students", view);
        verify(secretaryOfferService).addStudent(ID, form);
        verify(redirectAttributes).addFlashAttribute("successMessage", "Aluno adicionado à oferta.");
    }

    @Test
    @DisplayName("S.02 RN-2: aluno já inscrito exibe a mensagem de erro")
    void addStudent3_erroDeNegocio() {
        StudentForm form = new StudentForm();
        BindingResult result = resultadoPara(form, "studentForm");
        doThrow(new IllegalArgumentException("Este aluno já está inscrito nesta oferta."))
                .when(secretaryOfferService).addStudent(ID, form);

        String view = controller.addStudent(ID, form, result, model, redirectAttributes);

        assertEquals("redirect:/secretary/offers/5/students", view);
        verify(redirectAttributes).addFlashAttribute("errorMessage", "Este aluno já está inscrito nesta oferta.");
        verify(redirectAttributes, never()).addFlashAttribute(org.mockito.ArgumentMatchers.eq("successMessage"), any());
    }

    @Test
    @DisplayName("S.02 RN-3: importação por CSV informa a quantidade de alunos adicionados")
    void importStudents1_sucesso() {
        MultipartFile arquivo = mock(MultipartFile.class);
        when(secretaryOfferService.importStudentsFromCsv(ID, arquivo)).thenReturn(3);

        String view = controller.importStudents(ID, arquivo, redirectAttributes);

        assertEquals("redirect:/secretary/offers/5/students", view);
        verify(redirectAttributes).addFlashAttribute("successMessage",
                "3 aluno(s) adicionado(s) à oferta a partir do CSV.");
    }

    @Test
    @DisplayName("S.02 RN-3: CSV inválido exibe a mensagem de erro")
    void importStudents2_erroDeNegocio() {
        MultipartFile arquivo = mock(MultipartFile.class);
        when(secretaryOfferService.importStudentsFromCsv(ID, arquivo))
                .thenThrow(new IllegalArgumentException("Linha 2 possui campos vazios."));

        String view = controller.importStudents(ID, arquivo, redirectAttributes);

        assertEquals("redirect:/secretary/offers/5/students", view);
        verify(redirectAttributes).addFlashAttribute("errorMessage", "Linha 2 possui campos vazios.");
        verify(redirectAttributes, never()).addFlashAttribute(org.mockito.ArgumentMatchers.eq("successMessage"), any());
    }

    // ------------------------------------------------------------------
    // S.04 - encerrar oferta
    // ------------------------------------------------------------------

    @Test
    @DisplayName("S.04: encerramento com sucesso volta para a lista com mensagem")
    void closeOffer1_sucesso() {
        String view = controller.closeOffer(ID, redirectAttributes);

        assertEquals("redirect:/secretary/offers", view);
        verify(secretaryOfferService).closeOffer(ID);
        verify(redirectAttributes).addFlashAttribute("successMessage", "Oferta encerrada com sucesso.");
    }

    @Test
    @DisplayName("S.04 PC-2: oferta fora do status exigido exibe a mensagem de erro")
    void closeOffer2_erroDeNegocio() {
        doThrow(new IllegalArgumentException("A oferta ainda não está aguardando encerramento do secretário."))
                .when(secretaryOfferService).closeOffer(ID);

        String view = controller.closeOffer(ID, redirectAttributes);

        assertEquals("redirect:/secretary/offers", view);
        verify(redirectAttributes).addFlashAttribute("errorMessage",
                "A oferta ainda não está aguardando encerramento do secretário.");
        verify(redirectAttributes, never()).addFlashAttribute(org.mockito.ArgumentMatchers.eq("successMessage"), any());
    }
}
 