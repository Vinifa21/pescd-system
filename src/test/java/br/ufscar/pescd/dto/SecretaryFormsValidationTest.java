
package br.ufscar.pescd.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * S.01 RN-1 (oferta) e S.02 RN-1 (aluno).
 * A regra S.01 RN-2 (fim depois do início) compara dois campos e por isso
 * é verificada no controller e no service, não por anotação.
 */
class SecretaryFormsValidationTest {

    private Validator validator;

    @BeforeEach
    void preenche() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    private Set<String> camposInvalidos(Object form) {
        return validator.validate(form).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(Collectors.toSet());
    }

    private OfferForm ofertaValida() {
        OfferForm form = new OfferForm();
        form.setSemester("2026/1");
        form.setStartDate(LocalDate.of(2026, 3, 1));
        form.setEndDate(LocalDate.of(2026, 7, 31));
        form.setResponsibleProfessorId(2L);
        return form;
    }

    private StudentForm alunoValido() {
        StudentForm form = new StudentForm();
        form.setFullName("Ana Silva");
        form.setEmail("ana@ufscar.br");
        form.setRa("123456");
        return form;
    }

    @Test
    @DisplayName("S.01 RN-1: o nome da oferta é opcional")
    void offer1_nomeOpcional() {
        OfferForm form = ofertaValida();
        form.setName(null);

        assertTrue(camposInvalidos(form).isEmpty());
    }

    @Test
    @DisplayName("S.01 RN-1: semestre, datas e professor responsável são obrigatórios")
    void offer2_camposObrigatorios() {
        OfferForm form = new OfferForm();

        assertEquals(Set.of("semester", "startDate", "endDate", "responsibleProfessorId"),
                camposInvalidos(form));
    }

    @ParameterizedTest
    @ValueSource(strings = {"   "})
    @DisplayName("S.01 RN-1: semestre em branco é rejeitado")
    void offer3_semestreEmBranco(String semestre) {
        OfferForm form = ofertaValida();
        form.setSemester(semestre);

        assertEquals(Set.of("semester"), camposInvalidos(form));
    }

    @Test
    @DisplayName("S.02 RN-1: aluno com nome, e-mail e RA é válido")
    void student1_valido() {
        assertTrue(camposInvalidos(alunoValido()).isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("S.02 RN-1: nome, e-mail e RA são obrigatórios")
    void student2_camposObrigatorios(String valor) {
        StudentForm form = new StudentForm();
        form.setFullName(valor);
        form.setEmail(valor);
        form.setRa(valor);

        assertEquals(Set.of("fullName", "email", "ra"), camposInvalidos(form));
    }

    @ParameterizedTest
    @ValueSource(strings = {"sem-arroba", "ana@", "@ufscar.br"})
    @DisplayName("S.02 RN-1: e-mail com formato inválido é rejeitado")
    void student3_emailInvalido(String email) {
        StudentForm form = alunoValido();
        form.setEmail(email);

        assertEquals(Set.of("email"), camposInvalidos(form));
    }
}
 