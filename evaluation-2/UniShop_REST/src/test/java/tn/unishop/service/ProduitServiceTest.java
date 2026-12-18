package tn.unishop.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.unishop.domain.Produit;
import tn.unishop.dto.ProduitResponse;
import tn.unishop.exception.ProduitIntrouvableException;
import tn.unishop.repository.ProduitRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProduitServiceTest {

    @Mock
    private ProduitRepository produitRepository;

    @InjectMocks
    private ProduitService produitService;

    private final Produit souris = new Produit(2, "Souris sans fil", "Souris avec récepteur USB.",
            new BigDecimal("49.90"), "Accessoires", 40);

    @Test
    void listerRetourneLesProduitsMappesEnDto() {
        when(produitRepository.findAll()).thenReturn(List.of(souris));

        List<ProduitResponse> resultat = produitService.lister();

        assertThat(resultat).singleElement().satisfies(dto -> {
            assertThat(dto.id()).isEqualTo(2);
            assertThat(dto.nom()).isEqualTo("Souris sans fil");
            assertThat(dto.prix()).isEqualByComparingTo("49.90");
            assertThat(dto.stock()).isEqualTo(40);
        });
        verify(produitRepository).findAll();
        verifyNoMoreInteractions(produitRepository);
    }

    @Test
    void rechercherAvecTermeVideRenvoieToutLeCatalogue() {
        when(produitRepository.findAll()).thenReturn(List.of(souris));

        List<ProduitResponse> resultat = produitService.rechercher("   ");

        assertThat(resultat).hasSize(1);
        verify(produitRepository).findAll();
        verifyNoMoreInteractions(produitRepository);
    }

    @Test
    void rechercherAvecTermeNettoieLesEspaces() {
        when(produitRepository.search("Accessoires")).thenReturn(List.of(souris));

        List<ProduitResponse> resultat = produitService.rechercher("  Accessoires  ");

        assertThat(resultat).hasSize(1);
        verify(produitRepository).search("Accessoires");
        verifyNoMoreInteractions(produitRepository);
    }

    @Test
    void trouverRetourneLeProduit() {
        when(produitRepository.findById(2)).thenReturn(Optional.of(souris));

        ProduitResponse resultat = produitService.trouver(2);

        assertThat(resultat.nom()).isEqualTo("Souris sans fil");
    }

    @Test
    void trouverProduitInexistantLeveUneException() {
        when(produitRepository.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> produitService.trouver(99))
                .isInstanceOf(ProduitIntrouvableException.class)
                .hasMessage("Produit introuvable : id 99.");
    }
}
