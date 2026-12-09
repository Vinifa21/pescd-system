package br.ufscar.pescd.controller;

import br.ufscar.pescd.dto.UserForm;
import br.ufscar.pescd.entity.User;
import br.ufscar.pescd.enums.UserRole;
import br.ufscar.pescd.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminUserControllerTest {

    private UserService userService;
    private Authentication authentication;
    private RedirectAttributes redirectAttributes;
    private Model model;
    private AdminUserController controller;

    @BeforeEach
    void preenche() {
        userService = mock(UserService.class);
        authentication = mock(Authentication.class);
        redirectAttributes = mock(RedirectAttributes.class);
        model = new ExtendedModelMap();
        controller = new AdminUserController(userService);

        when(authentication.getName()).thenReturn("admin");
    }

    private BindingResult resultado(UserForm f) {
        return new BeanPropertyBindingResult(f, "userForm");
    }

    @Test
    @DisplayName("AD.01 RN-1: os perfis oferecidos são Administrador, Secretário e Professor")
    void roles1() {
        assertArrayEquals(new UserRole[]{UserRole.ADMIN, UserRole.SECRETARIO, UserRole.PROFESSOR},
                controller.roles());
    }

    @Test
    @DisplayName("AD.01: lista de usuários com o usuário logado (para impedir a autoexclusão na tela)")
    void list1() {
        List<User> usuarios = List.of(new User());
        when(userService.findAll()).thenReturn(usuarios);

        String view = controller.list(model, authentication);

        assertEquals("admin/users/list", view);
        assertSame(usuarios, model.asMap().get("users"));
        assertEquals("admin", model.asMap().get("loggedUsername"));
    }

    @Test
    void createForm1() {
        String view = controller.createForm(model);

        assertEquals("admin/users/form", view);
        assertInstanceOf(UserForm.class, model.asMap().get("userForm"));
        assertEquals(false, model.asMap().get("isEdit"));
    }

    @Test
    @DisplayName("AD.01 RN-4: cadastro com regra de negócio violada volta para o formulário")
    void create1_regraViolada() {
        UserForm f = new UserForm();
        BindingResult r = resultado(f);
        when(userService.validateBusinessRules(f, r, false)).thenReturn(false);

        String view = controller.create(f, r, model, redirectAttributes);

        assertEquals("admin/users/form", view);
        assertEquals(false, model.asMap().get("isEdit"));
        verify(userService, never()).create(any());
    }

    @Test
    @DisplayName("AD.01 RN-2: cadastro com sucesso volta para a lista com mensagem")
    void create2_sucesso() {
        UserForm f = new UserForm();
        BindingResult r = resultado(f);
        when(userService.validateBusinessRules(f, r, false)).thenReturn(true);

        String view = controller.create(f, r, model, redirectAttributes);

        assertEquals("redirect:/admin/users", view);
        verify(userService).create(f);
        verify(redirectAttributes).addFlashAttribute("successMessage", "Usuário cadastrado com sucesso.");
    }

    @Test
    void editForm1() {
        User u = new User();
        UserForm f = new UserForm();
        when(userService.findById(7L)).thenReturn(u);
        when(userService.toForm(u)).thenReturn(f);

        String view = controller.editForm(7L, model);

        assertEquals("admin/users/form", view);
        assertSame(f, model.asMap().get("userForm"));
        assertEquals(true, model.asMap().get("isEdit"));
    }

    @Test
    @DisplayName("AD.01 RN-4: edição com regra violada volta para o formulário de edição")
    void update1_regraViolada() {
        UserForm f = new UserForm();
        BindingResult r = resultado(f);
        when(userService.validateBusinessRules(f, r, true)).thenReturn(false);

        String view = controller.update(7L, f, r, model, redirectAttributes);

        assertEquals("admin/users/form", view);
        assertEquals(7L, f.getId());
        assertEquals(true, model.asMap().get("isEdit"));
        verify(userService, never()).update(any());
    }

    @Test
    @DisplayName("AD.01 RN-2: edição com sucesso usa o id da URL e volta para a lista")
    void update2_sucesso() {
        UserForm f = new UserForm();
        f.setId(999L);
        BindingResult r = resultado(f);
        when(userService.validateBusinessRules(f, r, true)).thenReturn(true);

        String view = controller.update(7L, f, r, model, redirectAttributes);

        assertEquals("redirect:/admin/users", view);
        assertEquals(7L, f.getId());
        verify(userService).update(f);
        verify(redirectAttributes).addFlashAttribute("successMessage", "Usuário atualizado com sucesso.");
    }

    @Test
    void delete1_sucesso() {
        String view = controller.delete(7L, authentication, redirectAttributes);

        assertEquals("redirect:/admin/users", view);
        verify(userService).delete(7L, "admin");
        verify(redirectAttributes).addFlashAttribute("successMessage", "Usuário removido com sucesso.");
    }

    @Test
    @DisplayName("AD.01 RN-3: tentar remover o próprio usuário mostra o erro")
    void delete2_proprioUsuario() {
        doThrow(new IllegalArgumentException("Você não pode remover seu próprio usuário."))
                .when(userService).delete(7L, "admin");

        String view = controller.delete(7L, authentication, redirectAttributes);

        assertEquals("redirect:/admin/users", view);
        verify(redirectAttributes).addFlashAttribute("errorMessage", "Você não pode remover seu próprio usuário.");
        verify(redirectAttributes, never()).addFlashAttribute(eq("successMessage"), any());
    }
}
