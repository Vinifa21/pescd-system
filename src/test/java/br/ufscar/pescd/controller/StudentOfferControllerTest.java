
package br.ufscar.pescd.controller;

import br.ufscar.pescd.dto.DocumentationForm;
import br.ufscar.pescd.dto.ReportForm;
import br.ufscar.pescd.dto.WorkPlanForm;
import br.ufscar.pescd.entity.Documentation;
import br.ufscar.pescd.entity.OfferStudent;
import br.ufscar.pescd.entity.Report;
import br.ufscar.pescd.entity.StatusChangeLog;
import br.ufscar.pescd.entity.User;
import br.ufscar.pescd.entity.WorkPlan;
import br.ufscar.pescd.service.StudentOfferService;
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
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StudentOfferControllerTest {

    private static final Long ID = 10L;

    private StudentOfferService studentOfferService;
    private SeaweedFsStorageService storageService;
    private Authentication authentication;
    private BindingResult bindingResult;
    private RedirectAttributes redirectAttributes;
    private Model model;
    private StudentOfferController controller;
    private OfferStudent inscricao;

    @BeforeEach
    void preenche() {
        studentOfferService = mock(StudentOfferService.class);
        storageService = mock(SeaweedFsStorageService.class);
        authentication = mock(Authentication.class);
        bindingResult = mock(BindingResult.class);
        redirectAttributes = mock(RedirectAttributes.class);
        model = new ExtendedModelMap(); // Model real, para poder consultar o que o controller colocou nele
        controller = new StudentOfferController(studentOfferService, storageService);

        when(authentication.getName()).thenReturn("aluno");

        inscricao = new OfferStudent();
        inscricao.setId(ID);
        inscricao.setStudent(new User());
        when(studentOfferService.getEnrollment(ID, "aluno")).thenReturn(inscricao);
    }

    // ------------------------------------------------------------------
    // AL.01 - visualizar as ofertas em que está inscrito
    // ------------------------------------------------------------------

    @Test
    @DisplayName("AL.01: a lista de inscrições é buscada pelo usuário logado")
    void listEnrollments1() {
        List<OfferStudent> inscricoes = List.of(inscricao);
        when(studentOfferService.findStudentEnrollments("aluno")).thenReturn(inscricoes);

        String view = controller.listEnrollments(authentication, model);

        assertEquals("aluno/offers/list", view);
        assertSame(inscricoes, model.asMap().get("enrollments"));
    }

    @Test
    @DisplayName("AL.01: detalhes da inscrição trazem plano, documentação, relatório e logs de status")
    void enrollmentDetails1() {
        WorkPlan plano = new WorkPlan();
        Documentation doc = new Documentation();
        Report relatorio = new Report();
        List<StatusChangeLog> logs = List.of(new StatusChangeLog());
        when(studentOfferService.getWorkPlan(inscricao)).thenReturn(plano);
        when(studentOfferService.getDocumentation(inscricao)).thenReturn(doc);
        when(studentOfferService.getReport(inscricao)).thenReturn(relatorio);
        when(studentOfferService.getStatusLogs(inscricao)).thenReturn(logs);

        String view = controller.enrollmentDetails(ID, authentication, model);

        assertEquals("aluno/offers/details", view);
        assertSame(inscricao, model.asMap().get("enrollment"));
        assertSame(plano, model.asMap().get("workPlan"));
        assertSame(doc, model.asMap().get("documentation"));
        assertSame(relatorio, model.asMap().get("report"));
        assertSame(logs, model.asMap().get("logs"));
    }

    @Test
    @DisplayName("RNG-1/RNG-2: inscrição de outro aluno não exibe dados (erro propagado)")
    void enrollmentDetails2_semPermissao() {
        when(studentOfferService.getEnrollment(ID, "aluno"))
                .thenThrow(new IllegalArgumentException("Esta inscrição não pertence ao aluno logado."));

        assertThrows(IllegalArgumentException.class, () -> {
            controller.enrollmentDetails(ID, authentication, model);
        });
        assertFalse(model.containsAttribute("enrollment"));
    }

    // ------------------------------------------------------------------
    // AL.02 - enviar plano de trabalho
    // ------------------------------------------------------------------

    @Test
    @DisplayName("AL.02 RN-2: o formulário do plano oferece a lista de professores do BD")
    void workPlanForm1_novoFormulario() {
        List<User> professores = List.of(new User());
        when(studentOfferService.listProfessors()).thenReturn(professores);

        String view = controller.workPlanForm(ID, authentication, model);

        assertEquals("aluno/offers/plano", view);
        assertSame(inscricao, model.asMap().get("enrollment"));
        assertSame(professores, model.asMap().get("professors"));
        assertInstanceOf(WorkPlanForm.class, model.asMap().get("workPlanForm"));
    }

    @Test
    @DisplayName("AL.02: formulário já presente (ex.: após erro) é preservado")
    void workPlanForm2_formularioExistenteEhPreservado() {
        WorkPlanForm existente = new WorkPlanForm();
        model.addAttribute("workPlanForm", existente);

        controller.workPlanForm(ID, authentication, model);

        assertSame(existente, model.asMap().get("workPlanForm"));
    }

    @Test
    @DisplayName("AL.02 RN-1: formulário inválido volta para a tela sem enviar nada")
    void submitWorkPlan1_errosDeValidacao() {
        when(bindingResult.hasErrors()).thenReturn(true);
        WorkPlanForm form = new WorkPlanForm();

        String view = controller.submitWorkPlan(ID, form, bindingResult, authentication, model, redirectAttributes);

        assertEquals("aluno/offers/plano", view);
        assertSame(inscricao, model.asMap().get("enrollment"));
        assertTrue(model.containsAttribute("professors"));
        verify(studentOfferService, never()).submitWorkPlan(any(), any(), any());
    }

    @Test
    @DisplayName("AL.02 RN-4: envio com sucesso confirma e redireciona para a inscrição")
    void submitWorkPlan2_sucesso() {
        WorkPlanForm form = new WorkPlanForm();

        String view = controller.submitWorkPlan(ID, form, bindingResult, authentication, model, redirectAttributes);

        assertEquals("redirect:/aluno/ofertas/10", view);
        verify(studentOfferService).submitWorkPlan(ID, "aluno", form);
        verify(redirectAttributes).addFlashAttribute("successMessage", "Plano de trabalho enviado com sucesso.");
    }

    @Test
    @DisplayName("AL.02 PC-3/PC-4: regra violada mostra a mensagem de erro na própria tela")
    void submitWorkPlan3_erroDeNegocio() {
        WorkPlanForm form = new WorkPlanForm();
        doThrow(new IllegalArgumentException("Esta ação só é permitida em ofertas em andamento."))
                .when(studentOfferService).submitWorkPlan(ID, "aluno", form);

        String view = controller.submitWorkPlan(ID, form, bindingResult, authentication, model, redirectAttributes);

        assertEquals("aluno/offers/plano", view);
        assertEquals("Esta ação só é permitida em ofertas em andamento.", model.asMap().get("errorMessage"));
        assertTrue(model.containsAttribute("professors"));
        verify(redirectAttributes, never()).addFlashAttribute(anyString(), any());
    }

    // ------------------------------------------------------------------
    // AL.03 - enviar documentação comprobatória
    // ------------------------------------------------------------------

    @Test
    @DisplayName("AL.03: formulário de documentação novo")
    void documentationForm1_novoFormulario() {
        String view = controller.documentationForm(ID, authentication, model);

        assertEquals("aluno/offers/documentacao", view);
        assertSame(inscricao, model.asMap().get("enrollment"));
        assertInstanceOf(DocumentationForm.class, model.asMap().get("documentationForm"));
    }

    @Test
    @DisplayName("AL.03: formulário já presente é preservado")
    void documentationForm2_formularioExistenteEhPreservado() {
        DocumentationForm existente = new DocumentationForm();
        model.addAttribute("documentationForm", existente);

        controller.documentationForm(ID, authentication, model);

        assertSame(existente, model.asMap().get("documentationForm"));
    }

    @Test
    @DisplayName("AL.03 RN-1: formulário inválido volta para a tela sem enviar nada")
    void submitDocumentation1_errosDeValidacao() {
        when(bindingResult.hasErrors()).thenReturn(true);

        String view = controller.submitDocumentation(ID, new DocumentationForm(), bindingResult,
                authentication, model, redirectAttributes);

        assertEquals("aluno/offers/documentacao", view);
        assertSame(inscricao, model.asMap().get("enrollment"));
        verify(studentOfferService, never()).submitDocumentation(any(), any(), any());
    }

    @Test
    @DisplayName("AL.03 RN-4: envio com sucesso confirma e redireciona para a inscrição")
    void submitDocumentation2_sucesso() {
        DocumentationForm form = new DocumentationForm();

        String view = controller.submitDocumentation(ID, form, bindingResult,
                authentication, model, redirectAttributes);

        assertEquals("redirect:/aluno/ofertas/10", view);
        verify(studentOfferService).submitDocumentation(ID, "aluno", form);
        verify(redirectAttributes).addFlashAttribute("successMessage", "Documentação enviada com sucesso.");
    }

    @Test
    @DisplayName("AL.03 RN-3: arquivo inválido mostra a mensagem de erro na própria tela")
    void submitDocumentation3_erroDeNegocio() {
        DocumentationForm form = new DocumentationForm();
        doThrow(new IllegalArgumentException("O arquivo deve estar no formato PDF."))
                .when(studentOfferService).submitDocumentation(ID, "aluno", form);

        String view = controller.submitDocumentation(ID, form, bindingResult,
                authentication, model, redirectAttributes);

        assertEquals("aluno/offers/documentacao", view);
        assertEquals("O arquivo deve estar no formato PDF.", model.asMap().get("errorMessage"));
        assertSame(inscricao, model.asMap().get("enrollment"));
        verify(redirectAttributes, never()).addFlashAttribute(anyString(), any());
    }

    // ------------------------------------------------------------------
    // AL.04 - enviar relatório final
    // ------------------------------------------------------------------

    @Test
    @DisplayName("AL.04 RN-1: a tela do relatório mostra oferta, plano enviado e mudanças de status")
    void reportForm1_novoFormulario() {
        WorkPlan plano = new WorkPlan();
        List<StatusChangeLog> logs = List.of(new StatusChangeLog());
        when(studentOfferService.getWorkPlan(inscricao)).thenReturn(plano);
        when(studentOfferService.getStatusLogs(inscricao)).thenReturn(logs);

        String view = controller.reportForm(ID, authentication, model);

        assertEquals("aluno/offers/relatorio", view);
        assertSame(inscricao, model.asMap().get("enrollment"));
        assertSame(plano, model.asMap().get("workPlan"));
        assertSame(logs, model.asMap().get("logs"));
        assertInstanceOf(ReportForm.class, model.asMap().get("reportForm"));
    }

    @Test
    @DisplayName("AL.04: formulário já presente é preservado")
    void reportForm2_formularioExistenteEhPreservado() {
        ReportForm existente = new ReportForm();
        model.addAttribute("reportForm", existente);

        controller.reportForm(ID, authentication, model);

        assertSame(existente, model.asMap().get("reportForm"));
    }

    @Test
    @DisplayName("AL.04 RN-1: formulário inválido volta para a tela mantendo os dados de leitura")
    void submitReport1_errosDeValidacao() {
        when(bindingResult.hasErrors()).thenReturn(true);
        WorkPlan plano = new WorkPlan();
        when(studentOfferService.getWorkPlan(inscricao)).thenReturn(plano);

        String view = controller.submitReport(ID, new ReportForm(), bindingResult,
                authentication, model, redirectAttributes);

        assertEquals("aluno/offers/relatorio", view);
        assertSame(plano, model.asMap().get("workPlan"));
        assertTrue(model.containsAttribute("logs"));
        verify(studentOfferService, never()).submitReport(any(), any(), any());
    }

    @Test
    @DisplayName("AL.04 RN-4: envio com sucesso confirma e redireciona para a inscrição")
    void submitReport2_sucesso() {
        ReportForm form = new ReportForm();

        String view = controller.submitReport(ID, form, bindingResult,
                authentication, model, redirectAttributes);

        assertEquals("redirect:/aluno/ofertas/10", view);
        verify(studentOfferService).submitReport(ID, "aluno", form);
        verify(redirectAttributes).addFlashAttribute("successMessage", "Relatório final enviado com sucesso.");
    }

    @Test
    @DisplayName("AL.04 PC-4: status do aluno incorreto mostra a mensagem de erro na própria tela")
    void submitReport3_erroDeNegocio() {
        ReportForm form = new ReportForm();
        doThrow(new IllegalArgumentException("Ação indisponível: o status atual é \"Não enviado\"."))
                .when(studentOfferService).submitReport(ID, "aluno", form);

        String view = controller.submitReport(ID, form, bindingResult,
                authentication, model, redirectAttributes);

        assertEquals("aluno/offers/relatorio", view);
        assertEquals("Ação indisponível: o status atual é \"Não enviado\".", model.asMap().get("errorMessage"));
        verify(redirectAttributes, never()).addFlashAttribute(anyString(), any());
    }

    // ------------------------------------------------------------------
    // Download dos arquivos enviados (plano, documentação, relatório)
    // ------------------------------------------------------------------

    @Test
    void downloadWorkPlan1_inexistente() {
        ResponseEntity<byte[]> resposta = controller.downloadWorkPlan(ID, authentication);

        assertEquals(404, resposta.getStatusCode().value());
        verify(storageService, never()).read(any());
    }

    @Test
    void downloadWorkPlan2_sucesso() {
        WorkPlan plano = new WorkPlan();
        plano.setFileName("plano.pdf");
        plano.setFileFid("fid-plano");
        when(studentOfferService.getWorkPlan(inscricao)).thenReturn(plano);
        when(storageService.read("fid-plano")).thenReturn(new byte[]{1, 2, 3});

        ResponseEntity<byte[]> resposta = controller.downloadWorkPlan(ID, authentication);

        assertEquals(200, resposta.getStatusCode().value());
        assertEquals(MediaType.APPLICATION_PDF, resposta.getHeaders().getContentType());
        assertEquals("inline; filename=\"plano.pdf\"",
                resposta.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION));
        assertArrayEquals(new byte[]{1, 2, 3}, resposta.getBody());
    }

    @Test
    void downloadWorkPlan3_semNomeUsaNomePadrao() {
        WorkPlan plano = new WorkPlan();
        plano.setFileFid("fid-plano");
        when(studentOfferService.getWorkPlan(inscricao)).thenReturn(plano);
        when(storageService.read("fid-plano")).thenReturn(new byte[]{1});

        ResponseEntity<byte[]> resposta = controller.downloadWorkPlan(ID, authentication);

        assertEquals("inline; filename=\"arquivo.pdf\"",
                resposta.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION));
    }

    @Test
    void downloadDocumentation1_inexistente() {
        ResponseEntity<byte[]> resposta = controller.downloadDocumentation(ID, authentication);

        assertEquals(404, resposta.getStatusCode().value());
        verify(storageService, never()).read(any());
    }

    @Test
    void downloadDocumentation2_sucesso() {
        Documentation doc = new Documentation();
        doc.setFileName("comprovante.pdf");
        doc.setFileFid("fid-doc");
        when(studentOfferService.getDocumentation(inscricao)).thenReturn(doc);
        when(storageService.read("fid-doc")).thenReturn(new byte[]{4, 5});

        ResponseEntity<byte[]> resposta = controller.downloadDocumentation(ID, authentication);

        assertEquals(200, resposta.getStatusCode().value());
        assertEquals("inline; filename=\"comprovante.pdf\"",
                resposta.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION));
        assertArrayEquals(new byte[]{4, 5}, resposta.getBody());
    }

    @Test
    void downloadReport1_inexistente() {
        ResponseEntity<byte[]> resposta = controller.downloadReport(ID, authentication);

        assertEquals(404, resposta.getStatusCode().value());
        verify(storageService, never()).read(any());
    }

    @Test
    void downloadReport2_sucesso() {
        Report relatorio = new Report();
        relatorio.setFileName("relatorio.pdf");
        relatorio.setFileFid("fid-rel");
        when(studentOfferService.getReport(inscricao)).thenReturn(relatorio);
        when(storageService.read("fid-rel")).thenReturn(new byte[]{6});

        ResponseEntity<byte[]> resposta = controller.downloadReport(ID, authentication);

        assertEquals(200, resposta.getStatusCode().value());
        assertEquals("inline; filename=\"relatorio.pdf\"",
                resposta.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION));
        assertArrayEquals(new byte[]{6}, resposta.getBody());
    }
}
 