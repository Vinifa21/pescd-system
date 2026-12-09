package br.ufscar.pescd.controller;

import br.ufscar.pescd.dto.ApiErrorResponse;
import br.ufscar.pescd.exception.BusinessRuleException;
import br.ufscar.pescd.exception.DuplicateResourceException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * RNG-2: erros tratados e devolvidos de forma amigável. Aqui só a API:
 * o handler é restrito a @RestController (annotations = RestController.class).
 */
class ApiExceptionHandlerTest {

    private ApiExceptionHandler handler;
    private HttpServletRequest request;

    @BeforeEach
    void preenche() {
        handler = new ApiExceptionHandler();
        request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn("/api/teste");
    }

    @Test
    @DisplayName("RNG-2: erros de validação de campos retornam 400 com os campos inválidos")
    void handleValidation1() {
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        BindingResult resultado = mock(BindingResult.class);
        when(ex.getBindingResult()).thenReturn(resultado);
        when(resultado.getFieldErrors()).thenReturn(
                List.of(new FieldError("form", "email", "Informe um e-mail válido.")));

        ResponseEntity<ApiErrorResponse> resposta = handler.handleValidation(ex, request);

        assertEquals(400, resposta.getStatusCode().value());
        assertEquals(400, resposta.getBody().status());
        assertTrue(resposta.getBody().toString().contains("Informe um e-mail válido."));
    }

    @Test
    @DisplayName("RNG-2: cadastro duplicado retorna 409")
    void handleDuplicate1() {
        ResponseEntity<ApiErrorResponse> resposta = handler.handleDuplicate(
                new DuplicateResourceException("Já existe um usuário com este e-mail."), request);

        assertEquals(409, resposta.getStatusCode().value());
        assertEquals("Já existe um usuário com este e-mail.", resposta.getBody().message());
    }

    @Test
    void handleBusinessRule1_regraDeNegocio() {
        ResponseEntity<ApiErrorResponse> resposta = handler.handleBusinessRule(
                new BusinessRuleException("regra violada"), request);

        assertEquals(400, resposta.getStatusCode().value());
        assertEquals("regra violada", resposta.getBody().message());
    }

    @Test
    void handleBusinessRule2_argumentoInvalido() {
        ResponseEntity<ApiErrorResponse> resposta = handler.handleBusinessRule(
                new IllegalArgumentException("Oferta não encontrada."), request);

        assertEquals(400, resposta.getStatusCode().value());
        assertEquals("Oferta não encontrada.", resposta.getBody().message());
    }

    @Test
    void handleBusinessRule3_violacaoDeConstraint() {
        ResponseEntity<ApiErrorResponse> resposta = handler.handleBusinessRule(
                new ConstraintViolationException("inválido", Set.of()), request);

        assertEquals(400, resposta.getStatusCode().value());
    }

    @Test
    void handleNotFound1() {
        ResponseEntity<ApiErrorResponse> resposta = handler.handleNotFound(
                new EntityNotFoundException("Usuário não encontrado."), request);

        assertEquals(404, resposta.getStatusCode().value());
        assertEquals("Usuário não encontrado.", resposta.getBody().message());
    }

    @Test
    @DisplayName("U.01 RN-2: credenciais inválidas retornam 401 com mensagem padrão")
    void handleBadCredentials1() {
        ResponseEntity<ApiErrorResponse> resposta = handler.handleBadCredentials(
                new BadCredentialsException("detalhe interno"), request);

        assertEquals(401, resposta.getStatusCode().value());
        assertEquals("Nome de usuário ou senha inválidos.", resposta.getBody().message());
    }

    @Test
    @DisplayName("RNG-2: acesso sem permissão retorna 403")
    void handleAccessDenied1() {
        ResponseEntity<ApiErrorResponse> resposta = handler.handleAccessDenied(
                new AccessDeniedException("Você não é o professor responsável desta oferta."), request);

        assertEquals(403, resposta.getStatusCode().value());
        assertEquals("Você não é o professor responsável desta oferta.", resposta.getBody().message());
    }
}
