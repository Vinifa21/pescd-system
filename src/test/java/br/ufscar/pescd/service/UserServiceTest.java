package br.ufscar.pescd.service;

import br.ufscar.pescd.dto.PublicUserResponse;
import br.ufscar.pescd.dto.UserForm;
import br.ufscar.pescd.entity.User;
import br.ufscar.pescd.enums.UserRole;
import br.ufscar.pescd.exception.DuplicateResourceException;
import br.ufscar.pescd.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;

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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceTest {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private UserService service;

    @BeforeEach
    void preenche() {
        userRepository = mock(UserRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        service = new UserService(userRepository, passwordEncoder);

        when(passwordEncoder.encode(anyString())).thenAnswer(i -> "hash(" + i.getArgument(0) + ")");
        when(userRepository.save(any(User.class))).thenAnswer(i -> {
            User u = i.getArgument(0);
            if (u.getId() == null) {
                u.setId(10L);
            }
            return u;
        });
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private UserForm form(Long id, String senha, UserRole perfil) {
        UserForm f = new UserForm();
        f.setId(id);
        f.setFullName("Ana Admin");
        f.setEmail("ana@ufscar.br");
        f.setUsername("ana");
        f.setPassword(senha);
        f.setRole(perfil);
        return f;
    }

    private UserForm formNovo(String senha) {
        return form(null, senha, UserRole.PROFESSOR);
    }

    private UserForm formEdicao(String senha) {
        return form(5L, senha, UserRole.SECRETARIO);
    }

    private BindingResult resultado(UserForm f) {
        return new BeanPropertyBindingResult(f, "userForm");
    }

    private User existente() {
        User u = new User();
        u.setId(5L);
        u.setFullName("Antigo");
        u.setEmail("antigo@ufscar.br");
        u.setUsername("antigo");
        u.setPassword("hash-antigo");
        u.setRole(UserRole.PROFESSOR);
        u.setEnabled(true);
        return u;
    }

    // ------------------------------------------------------------------
    // Consultas
    // ------------------------------------------------------------------

    @Test
    void findAll1() {
        List<User> usuarios = List.of(existente());
        when(userRepository.findAllByOrderByFullNameAsc()).thenReturn(usuarios);

        assertSame(usuarios, service.findAll());
    }

    @Test
    void findAllPublic1_habilitadoENulo() {
        User ativo = existente();
        User semFlag = existente();
        semFlag.setId(6L);
        semFlag.setEnabled(null);
        when(userRepository.findAllByOrderByFullNameAsc()).thenReturn(List.of(ativo, semFlag));

        List<PublicUserResponse> resposta = service.findAllPublic();

        assertEquals(new PublicUserResponse(5L, "Antigo", "antigo@ufscar.br", "antigo", "PROFESSOR", true),
                resposta.get(0));
        assertEquals(new PublicUserResponse(6L, "Antigo", "antigo@ufscar.br", "antigo", "PROFESSOR", false),
                resposta.get(1));
    }

    @Test
    void findById1_existente() {
        User u = existente();
        when(userRepository.findById(5L)).thenReturn(Optional.of(u));

        assertSame(u, service.findById(5L));
    }

    @Test
    void findById2_inexistente() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        EntityNotFoundException ex = assertThrows(EntityNotFoundException.class, () -> service.findById(99L));
        assertEquals("Usuário não encontrado.", ex.getMessage());
    }

    @Test
    void findPublicById1() {
        when(userRepository.findById(5L)).thenReturn(Optional.of(existente()));

        assertEquals(new PublicUserResponse(5L, "Antigo", "antigo@ufscar.br", "antigo", "PROFESSOR", true),
                service.findPublicById(5L));
    }

    @Test
    @DisplayName("AD.01: o formulário de edição não carrega a senha")
    void toForm1() {
        UserForm f = service.toForm(existente());

        assertEquals(5L, f.getId());
        assertEquals("Antigo", f.getFullName());
        assertEquals("antigo@ufscar.br", f.getEmail());
        assertEquals("antigo", f.getUsername());
        assertEquals(UserRole.PROFESSOR, f.getRole());
        assertNull(f.getPassword());
    }

    // ------------------------------------------------------------------
    // AD.01 - regras de negócio (versão com BindingResult, usada pelas telas)
    // ------------------------------------------------------------------

    @Test
    void validateBusinessRules1_cadastroValido() {
        UserForm f = formNovo("secret1");
        BindingResult r = resultado(f);

        assertTrue(service.validateBusinessRules(f, r, false));
        assertFalse(r.hasErrors());
    }

    @Test
    @DisplayName("AD.01 RN-4: e-mail deve ser único por usuário")
    void validateBusinessRules2_emailDuplicado() {
        when(userRepository.existsByEmail("ana@ufscar.br")).thenReturn(true);
        UserForm f = formNovo("secret1");
        BindingResult r = resultado(f);

        assertFalse(service.validateBusinessRules(f, r, false));
        assertNotNull(r.getFieldError("email"));
        assertEquals(1, r.getErrorCount());
    }

    @Test
    void validateBusinessRules3_usernameDuplicado() {
        when(userRepository.existsByUsername("ana")).thenReturn(true);
        UserForm f = formNovo("secret1");
        BindingResult r = resultado(f);

        assertFalse(service.validateBusinessRules(f, r, false));
        assertNotNull(r.getFieldError("username"));
        assertEquals(1, r.getErrorCount());
    }

    @Test
    @DisplayName("AD.01 RN-1: senha é obrigatória no cadastro")
    void validateBusinessRules4_senhaNulaNoCadastro() {
        UserForm f = formNovo(null);
        BindingResult r = resultado(f);

        assertFalse(service.validateBusinessRules(f, r, false));
        assertEquals("A senha é obrigatória.", r.getFieldError("password").getDefaultMessage());
    }

    @Test
    void validateBusinessRules5_senhaEmBrancoNoCadastro() {
        UserForm f = formNovo("   ");
        BindingResult r = resultado(f);

        assertFalse(service.validateBusinessRules(f, r, false));
        assertEquals("A senha é obrigatória.", r.getFieldError("password").getDefaultMessage());
    }

    @Test
    void validateBusinessRules6_senhaCurta() {
        UserForm f = formNovo("12345");
        BindingResult r = resultado(f);

        assertFalse(service.validateBusinessRules(f, r, false));
        assertEquals("A senha deve ter pelo menos 6 caracteres.", r.getFieldError("password").getDefaultMessage());
    }

    @Test
    void validateBusinessRules7_senhaComExatamenteSeisCaracteres() {
        UserForm f = formNovo("123456");
        BindingResult r = resultado(f);

        assertTrue(service.validateBusinessRules(f, r, false));
    }

    @Test
    @DisplayName("AD.01 RN-1: o perfil de usuário gerenciável é Administrador, Secretário ou Professor")
    void validateBusinessRules8_perfilAluno() {
        UserForm f = form(null, "secret1", UserRole.ALUNO);
        BindingResult r = resultado(f);

        assertFalse(service.validateBusinessRules(f, r, false));
        assertNotNull(r.getFieldError("role"));
    }

    @Test
    @DisplayName("AD.01 RN-2: na edição a senha é opcional (mantém a atual)")
    void validateBusinessRules9_edicaoSemSenha() {
        UserForm f = formEdicao(null);

        assertTrue(service.validateBusinessRules(f, resultado(f), true));
    }

    @Test
    void validateBusinessRules10_edicaoSenhaEmBrancoMantemAtual() {
        UserForm f = formEdicao("   ");

        assertTrue(service.validateBusinessRules(f, resultado(f), true));
    }

    @Test
    @DisplayName("AD.01 RN-4: na edição o próprio e-mail e usuário não contam como duplicados")
    void validateBusinessRules11_edicaoMantendoOsMesmosDados() {
        when(userRepository.existsByEmail("ana@ufscar.br")).thenReturn(true);
        when(userRepository.existsByUsername("ana")).thenReturn(true);
        UserForm f = formEdicao(null);

        assertTrue(service.validateBusinessRules(f, resultado(f), true));
    }

    @Test
    @DisplayName("AD.01 RN-4: na edição, e-mail de outro usuário é rejeitado")
    void validateBusinessRules12_edicaoEmailDeOutro() {
        when(userRepository.existsByEmailAndIdNot("ana@ufscar.br", 5L)).thenReturn(true);
        UserForm f = formEdicao(null);
        BindingResult r = resultado(f);

        assertFalse(service.validateBusinessRules(f, r, true));
        assertNotNull(r.getFieldError("email"));
    }

    @Test
    void validateBusinessRules13_edicaoUsernameDeOutro() {
        when(userRepository.existsByUsernameAndIdNot("ana", 5L)).thenReturn(true);
        UserForm f = formEdicao(null);
        BindingResult r = resultado(f);

        assertFalse(service.validateBusinessRules(f, r, true));
        assertNotNull(r.getFieldError("username"));
    }

    @Test
    void validateBusinessRules14_edicaoSenhaCurta() {
        UserForm f = formEdicao("123");
        BindingResult r = resultado(f);

        assertFalse(service.validateBusinessRules(f, r, true));
        assertNotNull(r.getFieldError("password"));
    }

    // ------------------------------------------------------------------
    // AD.01 RN-2 - create / update / delete (telas)
    // ------------------------------------------------------------------

    @Test
    @DisplayName("AD.01 RN-2: cadastro grava o usuário com a senha codificada")
    void create1() {
        service.create(formNovo("secret1"));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User salvo = captor.getValue();
        assertEquals("Ana Admin", salvo.getFullName());
        assertEquals("ana@ufscar.br", salvo.getEmail());
        assertEquals("ana", salvo.getUsername());
        assertEquals(UserRole.PROFESSOR, salvo.getRole());
        assertEquals("hash(secret1)", salvo.getPassword());
        assertTrue(salvo.getEnabled());
    }

    @Test
    @DisplayName("AD.01 RN-2: edição atualiza os dados e mantém a senha quando não informada")
    void update1_semNovaSenha() {
        User u = existente();
        when(userRepository.findById(5L)).thenReturn(Optional.of(u));

        service.update(formEdicao(null));

        assertEquals("Ana Admin", u.getFullName());
        assertEquals(UserRole.SECRETARIO, u.getRole());
        assertEquals("hash-antigo", u.getPassword());
        verify(userRepository).save(u);
    }

    @Test
    void update2_semNovaSenhaEmBranco() {
        User u = existente();
        when(userRepository.findById(5L)).thenReturn(Optional.of(u));

        service.update(formEdicao("  "));

        assertEquals("hash-antigo", u.getPassword());
    }

    @Test
    void update3_comNovaSenha() {
        User u = existente();
        when(userRepository.findById(5L)).thenReturn(Optional.of(u));

        service.update(formEdicao("novaSenha"));

        assertEquals("hash(novaSenha)", u.getPassword());
    }

    @Test
    void update4_usuarioInexistente() {
        when(userRepository.findById(5L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> service.update(formEdicao(null)));
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("AD.01 RN-2: remoção de outro usuário")
    void delete1_sucesso() {
        User u = existente();
        when(userRepository.findById(5L)).thenReturn(Optional.of(u));

        service.delete(5L, "admin");

        verify(userRepository).delete(u);
    }

    @Test
    @DisplayName("AD.01 RN-3: não é possível remover o próprio usuário")
    void delete2_proprioUsuario() {
        User u = existente();
        when(userRepository.findById(5L)).thenReturn(Optional.of(u));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.delete(5L, "antigo");
        });
        assertEquals("Você não pode remover seu próprio usuário.", ex.getMessage());
        verify(userRepository, never()).delete(any(User.class));
    }

    @Test
    void delete3_usuarioInexistente() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> service.delete(99L, "admin"));
    }

    // ------------------------------------------------------------------
    // AD.01 - versão da API (lança exceções em vez de usar BindingResult)
    // ------------------------------------------------------------------

    @Test
    void createFromApi1_sucesso() {
        PublicUserResponse resposta = service.createFromApi(formNovo("secret1"));

        assertEquals(new PublicUserResponse(10L, "Ana Admin", "ana@ufscar.br", "ana", "PROFESSOR", true), resposta);
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals("hash(secret1)", captor.getValue().getPassword());
    }

    @Test
    @DisplayName("AD.01 RN-4 (API): e-mail duplicado")
    void createFromApi2_emailDuplicado() {
        when(userRepository.existsByEmail("ana@ufscar.br")).thenReturn(true);

        DuplicateResourceException ex = assertThrows(DuplicateResourceException.class, () -> {
            service.createFromApi(formNovo("secret1"));
        });
        assertEquals("Já existe um usuário com este e-mail.", ex.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    void createFromApi3_usernameDuplicado() {
        when(userRepository.existsByUsername("ana")).thenReturn(true);

        DuplicateResourceException ex = assertThrows(DuplicateResourceException.class, () -> {
            service.createFromApi(formNovo("secret1"));
        });
        assertEquals("Já existe um usuário com este nome de usuário.", ex.getMessage());
    }

    @Test
    void createFromApi4_senhaObrigatoria() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.createFromApi(formNovo(null));
        });
        assertEquals("A senha é obrigatória.", ex.getMessage());
    }

    @Test
    void createFromApi5_senhaEmBranco() {
        assertThrows(IllegalArgumentException.class, () -> service.createFromApi(formNovo("  ")));
    }

    @Test
    void createFromApi6_senhaCurta() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.createFromApi(formNovo("12345"));
        });
        assertEquals("A senha deve ter pelo menos 6 caracteres.", ex.getMessage());
    }

    @Test
    @DisplayName("AD.01 RN-1 (API): perfil Aluno não é permitido")
    void createFromApi7_perfilAluno() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            service.createFromApi(form(null, "secret1", UserRole.ALUNO));
        });
        assertEquals("O perfil deve ser Administrador, Secretário ou Professor.", ex.getMessage());
    }

    @Test
    void updateFromApi1_semNovaSenha() {
        User u = existente();
        when(userRepository.findById(5L)).thenReturn(Optional.of(u));

        PublicUserResponse resposta = service.updateFromApi(formEdicao(null));

        assertEquals(new PublicUserResponse(5L, "Ana Admin", "ana@ufscar.br", "ana", "SECRETARIO", true), resposta);
        assertEquals("hash-antigo", u.getPassword());
    }

    @Test
    void updateFromApi2_comNovaSenha() {
        User u = existente();
        when(userRepository.findById(5L)).thenReturn(Optional.of(u));

        service.updateFromApi(formEdicao("novaSenha"));

        assertEquals("hash(novaSenha)", u.getPassword());
    }

    @Test
    @DisplayName("AD.01 RN-4 (API): na edição o próprio e-mail e usuário são permitidos")
    void updateFromApi3_mantendoOsMesmosDados() {
        when(userRepository.existsByEmail("ana@ufscar.br")).thenReturn(true);
        when(userRepository.existsByUsername("ana")).thenReturn(true);
        when(userRepository.findById(5L)).thenReturn(Optional.of(existente()));

        service.updateFromApi(formEdicao(null));

        verify(userRepository).save(any(User.class));
    }

    @Test
    void updateFromApi4_emailDeOutro() {
        when(userRepository.existsByEmailAndIdNot("ana@ufscar.br", 5L)).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> service.updateFromApi(formEdicao(null)));
        verify(userRepository, never()).save(any());
    }

    @Test
    void updateFromApi5_usernameDeOutro() {
        when(userRepository.existsByUsernameAndIdNot("ana", 5L)).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> service.updateFromApi(formEdicao(null)));
    }

    @Test
    void updateFromApi6_senhaCurta() {
        assertThrows(IllegalArgumentException.class, () -> service.updateFromApi(formEdicao("123")));
    }

    @Test
    void updateFromApi7_perfilAluno() {
        assertThrows(IllegalArgumentException.class,
                () -> service.updateFromApi(form(5L, null, UserRole.ALUNO)));
    }

    @Test
    void updateFromApi8_usuarioInexistente() {
        when(userRepository.findById(5L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> service.updateFromApi(formEdicao(null)));
    }
}
