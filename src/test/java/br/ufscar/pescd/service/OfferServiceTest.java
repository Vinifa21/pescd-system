package br.ufscar.pescd.service;

import br.ufscar.pescd.dto.OfferView;
import br.ufscar.pescd.entity.Offer;
import br.ufscar.pescd.entity.User;
import br.ufscar.pescd.repository.OfferRepository;
import br.ufscar.pescd.repository.OfferStudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OfferServiceTest {

    private OfferRepository offerRepository;
    private OfferStudentRepository offerStudentRepository;
    private OfferService service;

    @BeforeEach
    void preenche() {
        offerRepository = mock(OfferRepository.class);
        offerStudentRepository = mock(OfferStudentRepository.class);
        service = new OfferService(offerRepository, offerStudentRepository);
    }

    private Offer oferta(String nome, String semestre, User responsavel) {
        Offer o = new Offer();
        o.setName(nome);
        o.setSemester(semestre);
        o.setStartDate(LocalDate.of(2026, 3, 1));
        o.setEndDate(LocalDate.of(2026, 7, 31));
        o.setResponsibleProfessor(responsavel);
        return o;
    }

    @Test
    @DisplayName("V.01 RN-1 e RN-2: visitante vê nome, semestre, datas, professor e nº de alunos, na ordem decrescente de semestre")
    void findPublicOffers1() {
        User prof = new User();
        prof.setFullName("Prof Silva");
        Offer recente = oferta("Oferta 2026/1", "2026/1", prof);
        Offer antiga = oferta("Oferta 2025/2", "2025/2", prof);
        when(offerRepository.findAllByOrderBySemesterDesc()).thenReturn(List.of(recente, antiga));
        when(offerStudentRepository.countByOffer(recente)).thenReturn(3L);
        when(offerStudentRepository.countByOffer(antiga)).thenReturn(0L);

        List<OfferView> ofertas = service.findPublicOffers();

        assertEquals(2, ofertas.size());
        assertEquals(new OfferView("Oferta 2026/1", "2026/1", LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 7, 31), "Prof Silva", 3L), ofertas.get(0));
        assertEquals(new OfferView("Oferta 2025/2", "2025/2", LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 7, 31), "Prof Silva", 0L), ofertas.get(1));
    }

    @Test
    void findPublicOffers2_semProfessorResponsavel() {
        Offer semResponsavel = oferta("Oferta", "2026/1", null);
        when(offerRepository.findAllByOrderBySemesterDesc()).thenReturn(List.of(semResponsavel));

        assertEquals(new OfferView("Oferta", "2026/1", LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 7, 31), "Não definido", 0L), service.findPublicOffers().get(0));
    }

    @Test
    void findPublicOffers3_semOfertas() {
        when(offerRepository.findAllByOrderBySemesterDesc()).thenReturn(List.of());

        assertTrue(service.findPublicOffers().isEmpty());
    }
}
