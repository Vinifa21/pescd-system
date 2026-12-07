
package br.ufscar.pescd.dto;

import br.ufscar.pescd.enums.GradeOption;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regras de preenchimento dos formulários dos professores:
 * PS.02 RN-3 (plano), PS.03 RN-3 (relatório do supervisor),
 * PR.01 RN-3 (relatório do responsável), PR.02 RN-3 (documentação)
 * e PR.03 RN-3 (lições aprendidas).
 */
class ProfessorFormsValidationTest {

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

    /** Monta o formulário de relatório/documentação com tudo válido, exceto a frequência. */
    private Object formComFrequencia(String tipo, Integer frequencia) {
        return switch (tipo) {
            case "approveReport" -> {
                ApproveReportFormDTO f = new ApproveReportFormDTO();
                f.setParecer("ok");
                f.setNotaSugestao(GradeOption.A);
                f.setFrequencia(frequencia);
                yield f;
            }
            case "concludeReport" -> {
                ConcludeReportFormDTO f = new ConcludeReportFormDTO();
                f.setParecer("ok");
                f.setNota(GradeOption.A);
                f.setFrequencia(frequencia);
                yield f;
            }
            default -> {
                AnalyzeDocumentationFormDTO f = new AnalyzeDocumentationFormDTO();
                f.setParecer("ok");
                f.setNota(GradeOption.A);
                f.setFrequencia(frequencia);
                yield f;
            }
        };
    }

    // ------------------------------------------------------------------
    // PS.02 RN-3
    // ------------------------------------------------------------------

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("PS.02 RN-3: parecer do plano é obrigatório")
    void approvePlan1_parecerObrigatorio(String parecer) {
        ApprovePlanFormDTO form = new ApprovePlanFormDTO();
        form.setParecer(parecer);

        assertEquals(Set.of("parecer"), camposInvalidos(form));
    }

    @Test
    void approvePlan2_valido() {
        ApprovePlanFormDTO form = new ApprovePlanFormDTO();
        form.setParecer("Plano adequado");

        assertTrue(camposInvalidos(form).isEmpty());
    }

    // ------------------------------------------------------------------
    // Frequência de 0 a 100 nos três formulários que a recebem
    // ------------------------------------------------------------------

    @ParameterizedTest
    @CsvSource({
            "approveReport,0", "approveReport,100",
            "concludeReport,0", "concludeReport,100",
            "analyzeDocumentation,0", "analyzeDocumentation,100"
    })
    @DisplayName("PS.03/PR.01/PR.02: frequência de 0 a 100% é aceita, incluindo os limites")
    void frequencia1_dentroDoIntervalo(String tipo, int frequencia) {
        assertTrue(camposInvalidos(formComFrequencia(tipo, frequencia)).isEmpty());
    }

    @ParameterizedTest
    @CsvSource({
            "approveReport,-1", "approveReport,101",
            "concludeReport,-1", "concludeReport,101",
            "analyzeDocumentation,-1", "analyzeDocumentation,101"
    })
    @DisplayName("PS.03/PR.01/PR.02: frequência fora de 0 a 100% é rejeitada")
    void frequencia2_foraDoIntervalo(String tipo, int frequencia) {
        assertEquals(Set.of("frequencia"), camposInvalidos(formComFrequencia(tipo, frequencia)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"approveReport", "concludeReport", "analyzeDocumentation"})
    @DisplayName("PS.03/PR.01/PR.02: frequência é obrigatória")
    void frequencia3_obrigatoria(String tipo) {
        assertEquals(Set.of("frequencia"), camposInvalidos(formComFrequencia(tipo, null)));
    }

    // ------------------------------------------------------------------
    // Parecer e nota obrigatórios
    // ------------------------------------------------------------------

    @Test
    @DisplayName("PS.03 RN-3: parecer, frequência e sugestão de nota são obrigatórios")
    void approveReport1_camposObrigatorios() {
        assertEquals(Set.of("parecer", "frequencia", "notaSugestao"),
                camposInvalidos(new ApproveReportFormDTO()));
    }

    @Test
    @DisplayName("PR.01 RN-3: parecer, frequência e nota são obrigatórios")
    void concludeReport1_camposObrigatorios() {
        assertEquals(Set.of("parecer", "frequencia", "nota"),
                camposInvalidos(new ConcludeReportFormDTO()));
    }

    @Test
    @DisplayName("PR.02 RN-3: parecer, frequência e nota são obrigatórios")
    void analyzeDocumentation1_camposObrigatorios() {
        assertEquals(Set.of("parecer", "frequencia", "nota"),
                camposInvalidos(new AnalyzeDocumentationFormDTO()));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("PR.03 RN-3: descrição das lições aprendidas é obrigatória")
    void closeOffer1_licoesObrigatorias(String texto) {
        CloseOfferFormDTO form = new CloseOfferFormDTO();
        form.setLessonsLearned(texto);

        assertEquals(Set.of("lessonsLearned"), camposInvalidos(form));
    }

    // ------------------------------------------------------------------
    // Escala de notas
    // ------------------------------------------------------------------

    @Test
    @DisplayName("PR.01/PR.02/PS.03: as notas disponíveis são A, B, C, D e E")
    void gradeOption1_escalaDeNotas() {
        String[] notas = Arrays.stream(GradeOption.values()).map(Enum::name).toArray(String[]::new);

        assertEquals(Arrays.asList("A", "B", "C", "D", "E"), Arrays.asList(notas));
    }
}
 