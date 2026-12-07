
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

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Valida as regras de preenchimento dos formulários do aluno, conforme as
 * estórias AL.02 (plano), AL.03 (documentação) e AL.04 (relatório).
 * O arquivo (PDF até 5 MB) é validado no service, não aqui.
 */
class StudentFormsValidationTest {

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

    // ------------------------------------------------------------------
    // AL.02 RN-1 - plano de trabalho
    // ------------------------------------------------------------------

    private WorkPlanForm planoValido() {
        WorkPlanForm form = new WorkPlanForm();
        form.setDisciplineCode("COD1");
        form.setDisciplineName("Engenharia de Software");
        form.setDisciplineCourse("Computação");
        form.setSupervisorId(2L);
        return form;
    }

    @Test
    @DisplayName("AL.02 RN-1: plano com todos os campos obrigatórios é válido")
    void workPlan1_valido() {
        assertTrue(camposInvalidos(planoValido()).isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("AL.02 RN-1: código, nome e curso da disciplina são obrigatórios")
    void workPlan2_camposTextoObrigatorios(String valor) {
        WorkPlanForm form = planoValido();
        form.setDisciplineCode(valor);
        form.setDisciplineName(valor);
        form.setDisciplineCourse(valor);

        assertEquals(Set.of("disciplineCode", "disciplineName", "disciplineCourse"), camposInvalidos(form));
    }

    @Test
    @DisplayName("AL.02 RN-1: professor supervisor é obrigatório")
    void workPlan3_supervisorObrigatorio() {
        WorkPlanForm form = planoValido();
        form.setSupervisorId(null);

        assertEquals(Set.of("supervisorId"), camposInvalidos(form));
    }

    // ------------------------------------------------------------------
    // AL.03 RN-1 - documentação comprobatória
    // ------------------------------------------------------------------

    private DocumentationForm documentacaoValida() {
        DocumentationForm form = new DocumentationForm();
        form.setInstitutionName("USP");
        form.setDisciplineName("Algoritmos");
        form.setDisciplineCourse("Computação");
        form.setWorkloadHours(60);
        return form;
    }

    @Test
    @DisplayName("AL.03 RN-1: documentação com todos os campos obrigatórios é válida")
    void documentation1_valida() {
        assertTrue(camposInvalidos(documentacaoValida()).isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("AL.03 RN-1: instituição, disciplina e curso são obrigatórios")
    void documentation2_camposTextoObrigatorios(String valor) {
        DocumentationForm form = documentacaoValida();
        form.setInstitutionName(valor);
        form.setDisciplineName(valor);
        form.setDisciplineCourse(valor);

        assertEquals(Set.of("institutionName", "disciplineName", "disciplineCourse"), camposInvalidos(form));
    }

    @Test
    @DisplayName("AL.03 RN-1: carga horária é obrigatória")
    void documentation3_cargaHorariaObrigatoria() {
        DocumentationForm form = documentacaoValida();
        form.setWorkloadHours(null);

        assertEquals(Set.of("workloadHours"), camposInvalidos(form));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, -60})
    @DisplayName("AL.03 RN-1: carga horária (em horas) deve ser maior que zero")
    void documentation4_cargaHorariaPositiva(int horas) {
        DocumentationForm form = documentacaoValida();
        form.setWorkloadHours(horas);

        assertEquals(Set.of("workloadHours"), camposInvalidos(form));
    }

    // ------------------------------------------------------------------
    // AL.04 RN-1 - relatório final
    // ------------------------------------------------------------------

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 50, 99, 100})
    @DisplayName("AL.04 RN-1: frequência de 0 a 100% é aceita, incluindo os limites")
    void report1_frequenciaValida(int frequencia) {
        ReportForm form = new ReportForm();
        form.setFrequency(frequencia);

        assertTrue(camposInvalidos(form).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 101, 1000})
    @DisplayName("AL.04 RN-1: frequência fora de 0 a 100% é rejeitada")
    void report2_frequenciaForaDoIntervalo(int frequencia) {
        ReportForm form = new ReportForm();
        form.setFrequency(frequencia);

        assertEquals(Set.of("frequency"), camposInvalidos(form));
    }

    @Test
    @DisplayName("AL.04 RN-1: indicador de frequência é obrigatório")
    void report3_frequenciaObrigatoria() {
        ReportForm form = new ReportForm();
        form.setFrequency(null);

        assertEquals(Set.of("frequency"), camposInvalidos(form));
    }
}
 