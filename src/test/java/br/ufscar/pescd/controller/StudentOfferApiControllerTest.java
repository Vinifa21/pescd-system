
package br.ufscar.pescd.controller;

import br.ufscar.pescd.dto.DocumentationForm;
import br.ufscar.pescd.dto.ReportForm;
import br.ufscar.pescd.dto.StudentEnrollmentDetailsResponse;
import br.ufscar.pescd.dto.StudentOfferSummaryResponse;
import br.ufscar.pescd.dto.UserSummaryResponse;
import br.ufscar.pescd.dto.WorkPlanForm;
import br.ufscar.pescd.entity.Documentation;
import br.ufscar.pescd.entity.OfferStudent;
import br.ufscar.pescd.entity.Report;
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

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StudentOfferApiControllerTest {

    private static final Long ID = 10L;

    private StudentOfferService studentOfferService;
    private SeaweedFsStorageService storageService;
    private Authentication authentication;
    private StudentOfferApiController controller;
    private OfferStudent inscricao;
    private StudentEnrollmentDetailsResponse detalhes;

    @BeforeEach
    void preenche() {
        studentOfferService = mock(StudentOfferService.class);
        storageService = mock(SeaweedFsStorageService.class);
        authentication = mock(Authentication.class);
        controller = new StudentOfferApiController(studentOfferService, storageService);

        when(authentication.getName()).thenReturn("aluno");

        inscricao = new OfferStudent();
        inscricao.setId(ID);
        when(studentOfferService.getEnrollment(ID, "aluno")).thenReturn(inscricao);

        detalhes = new StudentEnrollmentDetailsResponse(null, null, null, null, null, null);
    }

    // ------------------------------------------------------------------
    // AL.01 - consultas
    // ------------------------------------------------------------------

    @Test
    @DisplayName("AL.01: lista as inscrições do aluno autenticado")
    void listEnrollments1() {
        List<StudentOfferSummaryResponse> resumo = List.of(new StudentOfferSummaryResponse(null, null));
        when(studentOfferService.listEnrollmentsForApi("aluno")).thenReturn(resumo);

        assertSame(resumo, controller.listEnrollments(authentication));
    }

    @Test
    @DisplayName("AL.01: detalha uma inscrição do aluno autenticado")
    void enrollmentDetails1() {
        when(studentOfferService.getEnrollmentDetailsForApi(ID, "aluno")).thenReturn(detalhes);

        assertSame(detalhes, controller.enrollmentDetails(ID, authentication));
    }

    @Test
    @DisplayName("AL.02 RN-2: lista os professores disponíveis para supervisão")
    void listProfessors1() {
        List<UserSummaryResponse> professores = List.of(mock(UserSummaryResponse.class));
        when(studentOfferService.listProfessorsForApi()).thenReturn(professores);

        assertSame(professores, controller.listProfessors());
    }

    // ------------------------------------------------------------------
    // AL.02, AL.03, AL.04 - envios
    // ------------------------------------------------------------------

    @Test
    @DisplayName("AL.02: envio do plano delega ao service com o usuário autenticado")
    void submitWorkPlan1() {
        WorkPlanForm form = new WorkPlanForm();
        when(studentOfferService.submitWorkPlanForApi(ID, "aluno", form)).thenReturn(detalhes);

        assertSame(detalhes, controller.submitWorkPlan(ID, form, authentication));
        verify(studentOfferService).submitWorkPlanForApi(ID, "aluno", form);
    }

    @Test
    @DisplayName("AL.03: envio da documentação delega ao service com o usuário autenticado")
    void submitDocumentation1() {
        DocumentationForm form = new DocumentationForm();
        when(studentOfferService.submitDocumentationForApi(ID, "aluno", form)).thenReturn(detalhes);

        assertSame(detalhes, controller.submitDocumentation(ID, form, authentication));
        verify(studentOfferService).submitDocumentationForApi(ID, "aluno", form);
    }

    @Test
    @DisplayName("AL.04: envio do relatório delega ao service com o usuário autenticado")
    void submitReport1() {
        ReportForm form = new ReportForm();
        when(studentOfferService.submitReportForApi(ID, "aluno", form)).thenReturn(detalhes);

        assertSame(detalhes, controller.submitReport(ID, form, authentication));
        verify(studentOfferService).submitReportForApi(ID, "aluno", form);
    }

    // ------------------------------------------------------------------
    // Download dos arquivos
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
 