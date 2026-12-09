package br.ufscar.pescd.enums;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Nomes exibidos conforme o documento de requisitos:
 * perfis (RNG-1) e status da oferta (S.03 RN-1).
 */
class EnumDisplayNameTest {

    @ParameterizedTest
    @CsvSource({
            "ADMIN, Administrador",
            "SECRETARIO, Secretário",
            "ALUNO, Aluno",
            "PROFESSOR, Professor"
    })
    void userRole_displayName(UserRole perfil, String esperado) {
        assertEquals(esperado, perfil.getDisplayName());
    }

    @ParameterizedTest
    @CsvSource({
            "EM_ANDAMENTO, Em andamento",
            "AGUARDANDO_ENCERRAMENTO_SECRETARIO, Aguardando encerramento do secretário",
            "CONCLUIDA, Concluída",
            "EM_ATRASO, Em atraso"
    })
    void offerStatus_displayName(OfferStatus status, String esperado) {
        assertEquals(esperado, status.getDisplayName());
    }
}
