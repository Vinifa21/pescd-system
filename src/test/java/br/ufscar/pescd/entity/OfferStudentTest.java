package br.ufscar.pescd.entity;

import br.ufscar.pescd.enums.StudentOfferStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Fica no mesmo pacote da entidade porque onCreate() é protected.
 */
class OfferStudentTest {

    @Test
    @DisplayName("AL.02/AL.03 PC-4: aluno recém-inscrito começa como 'não enviado'")
    void onCreate1_statusInicial() {
        OfferStudent inscricao = new OfferStudent();

        inscricao.onCreate();

        assertEquals(StudentOfferStatus.NAO_ENVIADO, inscricao.getStatus());
        assertNotNull(inscricao.getCreatedAt());
    }

    @Test
    void onCreate2_mantemStatusJaDefinido() {
        OfferStudent inscricao = new OfferStudent();
        inscricao.setStatus(StudentOfferStatus.PLANO_APROVADO);

        inscricao.onCreate();

        assertEquals(StudentOfferStatus.PLANO_APROVADO, inscricao.getStatus());
        assertNotNull(inscricao.getCreatedAt());
    }
}
