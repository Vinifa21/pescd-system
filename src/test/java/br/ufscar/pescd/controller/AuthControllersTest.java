package br.ufscar.pescd.controller;

import br.ufscar.pescd.dto.AuthLoginRequest;
import br.ufscar.pescd.dto.AuthResponse;
import br.ufscar.pescd.dto.OfferView;
import br.ufscar.pescd.entity.User;
import br.ufscar.pescd.enums.UserRole;
import br.ufscar.pescd.repository.UserRepository;
import br.ufscar.pescd.security.RoleRedirectService;
import br.ufscar.pescd.service.OfferService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthControllersTest {

    private OfferService offerService;
    private RoleRedirectService roleRedirectService;
    private AuthenticationManager authenticationManager;
    private UserRepository userRepository;
    private AuthController authController;
    private AuthApiController authApiController;

    private Authentication authentication;
    private User usuario;

    @BeforeEach
    void preenche() {
        offerService = mock(OfferService.class);
        roleRedirectService = mock(RoleRedirectService.class);
        authenticationManager = mock(AuthenticationManager.class);
        userRepository = mock(UserRepository.class);
        authController = new AuthController(offerService, roleRedirectService);
        authApiController = new AuthApiController(authenticationManager, userRepository, roleRedirectService);

        authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn("ana");
        doReturn(List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))).when(authentication).getAuthorities();
        when(roleRedirectService.resolveRedirectPath(any())).thenReturn("/admin/users");

        usuario = new User();
        usuario.setId(1L);
        usuario.setFullName("Ana Admin");
        usuario.setEmail("ana@ufscar.br");
        usuario.setUsername("ana");
        usuario.setRole(UserRole.ADMIN);
        when(userRepository.findByUsername("ana")).thenReturn(Optional.of(usuario));
    }

    @AfterEach
    void limpaContexto() {
        SecurityContextHolder.clearContext();
    }

    // ------------------------------------------------------------------
    // AuthController - telas públicas e redirecionamento
    // ------------------------------------------------------------------

    @Test
    void login1() {
        assertEquals("login", authController.login());
    }

    @Test
    void accessDenied1() {
        assertEquals("access-denied", authController.accessDenied());
    }

    @Test
    @DisplayName("V.01 RN-3: a página inicial é pública e lista as ofertas")
    void home1() {
        Model model = new ExtendedModelMap();
        List<OfferView> ofertas = List.of();
        when(offerService.findPublicOffers()).thenReturn(ofertas);

        assertEquals("index", authController.home(model));
        assertSame(ofertas, model.asMap().get("offers"));
    }

    @Test
    @DisplayName("U.01 RN-3: usuário autenticado é redirecionado para a tela do seu perfil")
    void dashboard1_autenticado() {
        when(authentication.isAuthenticated()).thenReturn(true);

        assertEquals("redirect:/admin/users", authController.dashboard(authentication));
    }

    @Test
    void dashboard2_naoAutenticado() {
        when(authentication.isAuthenticated()).thenReturn(false);

        assertEquals("redirect:/login", authController.dashboard(authentication));
    }

    @Test
    void dashboard3_semAutenticacao() {
        assertEquals("redirect:/login", authController.dashboard(null));
    }

    @Test
    void dashboardsPorPerfil() {
        assertEquals("dashboard", authController.secretarioDashboard());
        assertEquals("dashboard", authController.professorDashboard());
    }

    // ------------------------------------------------------------------
    // AuthApiController - U.01
    // ------------------------------------------------------------------

    private AuthResponse respostaEsperada() {
        return new AuthResponse(1L, "Ana Admin", "ana@ufscar.br", "ana", "ADMIN",
                List.of("ROLE_ADMIN"), "/admin/users");
    }

    private AuthLoginRequest pedidoDeLogin() {
        AuthLoginRequest pedido = mock(AuthLoginRequest.class);
        when(pedido.username()).thenReturn("ana");
        when(pedido.password()).thenReturn("secret1");
        return pedido;
    }

    @Test
    @DisplayName("U.01 RN-1/RN-3: login por usuário e senha cria a sessão e informa a tela do perfil")
    void login_api1_sucesso() {
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpSession sessao = mock(HttpSession.class);
        when(request.getSession(true)).thenReturn(sessao);

        ResponseEntity<AuthResponse> resposta = authApiController.login(pedidoDeLogin(), request);

        assertEquals(200, resposta.getStatusCode().value());
        assertEquals(respostaEsperada(), resposta.getBody());
        verify(sessao).setAttribute(eq(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY),
                any(SecurityContext.class));
    }

    @Test
    @DisplayName("U.01 RN-2: credenciais inválidas geram erro")
    void login_api2_credenciaisInvalidas() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("ruim"));

        assertThrows(BadCredentialsException.class, () -> {
            authApiController.login(pedidoDeLogin(), mock(HttpServletRequest.class));
        });
    }

    @Test
    void login_api3_usuarioAutenticadoNaoEncontrado() {
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(userRepository.findByUsername("ana")).thenReturn(Optional.empty());
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getSession(true)).thenReturn(mock(HttpSession.class));

        assertThrows(IllegalArgumentException.class, () -> authApiController.login(pedidoDeLogin(), request));
    }

    @Test
    void me1_sucesso() {
        ResponseEntity<AuthResponse> resposta = authApiController.me(authentication);

        assertEquals(200, resposta.getStatusCode().value());
        assertEquals(respostaEsperada(), resposta.getBody());
    }

    @Test
    void me2_usuarioNaoEncontrado() {
        when(userRepository.findByUsername("ana")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> authApiController.me(authentication));
    }

    @Test
    void logout1_comAutenticacao() {
        ResponseEntity<Void> resposta = authApiController.logout(
                mock(HttpServletRequest.class), mock(HttpServletResponse.class), authentication);

        assertEquals(204, resposta.getStatusCode().value());
    }

    @Test
    void logout2_semAutenticacaoComSessao() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpSession sessao = mock(HttpSession.class);
        when(request.getSession(false)).thenReturn(sessao);

        ResponseEntity<Void> resposta = authApiController.logout(request, mock(HttpServletResponse.class), null);

        assertEquals(204, resposta.getStatusCode().value());
        verify(sessao).invalidate();
    }

    @Test
    void logout3_semAutenticacaoSemSessao() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getSession(false)).thenReturn(null);

        ResponseEntity<Void> resposta = authApiController.logout(request, mock(HttpServletResponse.class), null);

        assertEquals(204, resposta.getStatusCode().value());
    }
}
