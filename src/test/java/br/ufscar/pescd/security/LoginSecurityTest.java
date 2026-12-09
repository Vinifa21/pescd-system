package br.ufscar.pescd.security;

import br.ufscar.pescd.entity.User;
import br.ufscar.pescd.enums.UserRole;
import br.ufscar.pescd.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * U.01 - login e redirecionamento para a tela adequada ao perfil.
 */
class LoginSecurityTest {

    private RoleRedirectService roleRedirectService;

    @BeforeEach
    void preenche() {
        roleRedirectService = new RoleRedirectService();
    }

    private List<GrantedAuthority> autoridades(String... nomes) {
        return Arrays.stream(nomes).<GrantedAuthority>map(SimpleGrantedAuthority::new).toList();
    }

    // ------------------------------------------------------------------
    // RoleRedirectService
    // ------------------------------------------------------------------

    @ParameterizedTest
    @CsvSource({
            "ROLE_ADMIN, /admin/users",
            "ROLE_SECRETARIO, /secretary/offers",
            "ROLE_PROFESSOR, /dashboard/professor",
            "ROLE_ALUNO, /aluno/ofertas"
    })
    @DisplayName("U.01 RN-3: cada perfil é redirecionado para a sua tela")
    void resolveRedirectPath1_umPerfil(String autoridade, String caminho) {
        assertEquals(caminho, roleRedirectService.resolveRedirectPath(autoridades(autoridade)));
    }

    @Test
    void resolveRedirectPath2_semPerfilReconhecidoVaiParaDashboard() {
        assertEquals("/dashboard", roleRedirectService.resolveRedirectPath(autoridades("ROLE_OUTRO")));
        assertEquals("/dashboard", roleRedirectService.resolveRedirectPath(List.of()));
    }

    @Test
    @DisplayName("U.01 RN-4: com mais de um perfil, vale a ordem Administrador > Secretário > Professor > Aluno")
    void resolveRedirectPath3_acumuloDePerfis() {
        assertEquals("/admin/users",
                roleRedirectService.resolveRedirectPath(autoridades("ROLE_PROFESSOR", "ROLE_ADMIN")));
        assertEquals("/secretary/offers",
                roleRedirectService.resolveRedirectPath(autoridades("ROLE_PROFESSOR", "ROLE_SECRETARIO")));
        assertEquals("/dashboard/professor",
                roleRedirectService.resolveRedirectPath(autoridades("ROLE_ALUNO", "ROLE_PROFESSOR")));
    }

    // ------------------------------------------------------------------
    // CustomUserDetailsService
    // ------------------------------------------------------------------

    @Test
    @DisplayName("U.01 RN-1: o login carrega o usuário pelo nome de usuário, com a senha e o perfil")
    void loadUserByUsername1_encontrado() {
        UserRepository userRepository = mock(UserRepository.class);
        CustomUserDetailsService service = new CustomUserDetailsService(userRepository);
        User u = new User();
        u.setUsername("ana");
        u.setPassword("hash");
        u.setRole(UserRole.SECRETARIO);
        when(userRepository.findByUsername("ana")).thenReturn(Optional.of(u));

        UserDetails detalhes = service.loadUserByUsername("ana");

        assertEquals("ana", detalhes.getUsername());
        assertEquals("hash", detalhes.getPassword());
        assertTrue(detalhes.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_SECRETARIO")));
    }

    @Test
    @DisplayName("U.01 RN-2: usuário inexistente gera erro de autenticação")
    void loadUserByUsername2_naoEncontrado() {
        UserRepository userRepository = mock(UserRepository.class);
        CustomUserDetailsService service = new CustomUserDetailsService(userRepository);
        when(userRepository.findByUsername("fantasma")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class, () -> service.loadUserByUsername("fantasma"));
    }

    // ------------------------------------------------------------------
    // RoleBasedAuthenticationSuccessHandler
    // ------------------------------------------------------------------

    @Test
    @DisplayName("U.01 RN-3: login com sucesso redireciona para a tela do perfil, respeitando o context path")
    void onAuthenticationSuccess1() throws Exception {
        RoleRedirectService redirecionador = mock(RoleRedirectService.class);
        RoleBasedAuthenticationSuccessHandler handler = new RoleBasedAuthenticationSuccessHandler(redirecionador);
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        Authentication autenticacao = mock(Authentication.class);
        doReturn(autoridades("ROLE_ADMIN")).when(autenticacao).getAuthorities();
        when(request.getContextPath()).thenReturn("/pescd");
        when(redirecionador.resolveRedirectPath(any())).thenReturn("/admin/users");

        handler.onAuthenticationSuccess(request, response, autenticacao);

        verify(response).sendRedirect("/pescd/admin/users");
    }
}
