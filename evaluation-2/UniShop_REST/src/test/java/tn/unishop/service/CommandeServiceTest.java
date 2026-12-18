package tn.unishop.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.unishop.domain.Commande;
import tn.unishop.domain.LigneCommande;
import tn.unishop.domain.Produit;
import tn.unishop.dto.CommandeRequest;
import tn.unishop.dto.CommandeResponse;
import tn.unishop.exception.ProduitIntrouvableException;
import tn.unishop.exception.StockInsuffisantException;
import tn.unishop.repository.CommandeRepository;
import tn.unishop.repository.ProduitRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommandeServiceTest {

    @Mock
    private ProduitRepository produitRepository;

    @Mock
    private CommandeRepository commandeRepository;

    @InjectMocks
    private CommandeService commandeService;

    private final Produit souris = new Produit(2, "Souris sans fil", "Souris avec récepteur USB.",
            new BigDecimal("49.90"), "Accessoires", 40);

    private final Produit casque = new Produit(4, "Casque audio", "Casque audio filaire.",
            new BigDecimal("119.50"), "Audio", 18);

    @Test
    void creerEnregistreClientCommandeLigneEtDecrementeLeStock() {
        CommandeRequest requete = new CommandeRequest(2, "  Amélie Élève  ", " amelie.eleve@example.tn ", 2);
        when(produitRepository.findByIdForUpdate(2)).thenReturn(Optional.of(souris));
        when(commandeRepository.insertClient("Amélie Élève", "amelie.eleve@example.tn")).thenReturn(1);
        when(commandeRepository.insertCommande(1, new BigDecimal("99.80"))).thenReturn(10);
        when(produitRepository.decrementerStock(2, 2)).thenReturn(true);
        when(commandeRepository.findById(10)).thenReturn(Optional.of(new Commande(
                10, 1, "Amélie Élève", "amelie.eleve@example.tn",
                LocalDateTime.of(2026, 12, 17, 15, 0), "EN_ATTENTE", new BigDecimal("99.80"),
                List.of(new LigneCommande(2, "Souris sans fil", 2, new BigDecimal("49.90"), new BigDecimal("99.80")))
        )));

        CommandeResponse reponse = commandeService.creer(requete);

        assertThat(reponse.id()).isEqualTo(10);
        assertThat(reponse.nomClient()).isEqualTo("Amélie Élève");
        assertThat(reponse.emailClient()).isEqualTo("amelie.eleve@example.tn");
        assertThat(reponse.montantTotal()).isEqualByComparingTo("99.80");
        assertThat(reponse.lignes()).hasSize(1);
        assertThat(reponse.lignes().get(0).sousTotal()).isEqualByComparingTo("99.80");

        InOrder ordre = inOrder(produitRepository, commandeRepository);
        ordre.verify(produitRepository).findByIdForUpdate(2);
        ordre.verify(commandeRepository).insertClient("Amélie Élève", "amelie.eleve@example.tn");
        ordre.verify(commandeRepository).insertCommande(1, new BigDecimal("99.80"));
        ordre.verify(commandeRepository).insertLigne(10, 2, 2, new BigDecimal("49.90"));
        ordre.verify(produitRepository).decrementerStock(2, 2);
        ordre.verify(commandeRepository).findById(10);
    }

    @Test
    void creerAvecStockInsuffisantRefuseAvantTouteInsertion() {
        CommandeRequest requete = new CommandeRequest(4, "Ranim Koubaa", "ranim@example.tn", 100);
        when(produitRepository.findByIdForUpdate(4)).thenReturn(Optional.of(casque));

        assertThatThrownBy(() -> commandeService.creer(requete))
                .isInstanceOf(StockInsuffisantException.class)
                .hasMessage("Stock insuffisant pour le produit 4 : quantité demandée 100, stock disponible 18.");

        verifyNoInteractions(commandeRepository);
        verify(produitRepository, never()).decrementerStock(anyInt(), anyInt());
    }

    @Test
    void creerAvecProduitInexistantLeveUneException() {
        CommandeRequest requete = new CommandeRequest(999, "Ranim Koubaa", "ranim@example.tn", 1);
        when(produitRepository.findByIdForUpdate(999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> commandeService.creer(requete))
                .isInstanceOf(ProduitIntrouvableException.class)
                .hasMessage("Produit introuvable : id 999.");

        verifyNoInteractions(commandeRepository);
    }

    @Test
    void creerLeveUneExceptionSiLaDecrementationEchoue() {
        CommandeRequest requete = new CommandeRequest(2, "Ranim Koubaa", "ranim@example.tn", 1);
        when(produitRepository.findByIdForUpdate(2)).thenReturn(Optional.of(souris));
        when(commandeRepository.insertClient("Ranim Koubaa", "ranim@example.tn")).thenReturn(1);
        when(commandeRepository.insertCommande(eq(1), any(BigDecimal.class))).thenReturn(10);
        when(produitRepository.decrementerStock(2, 1)).thenReturn(false);

        assertThatThrownBy(() -> commandeService.creer(requete))
                .isInstanceOf(StockInsuffisantException.class);

        verify(commandeRepository).insertClient("Ranim Koubaa", "ranim@example.tn");
        verify(commandeRepository).insertLigne(10, 2, 1, new BigDecimal("49.90"));
        verify(commandeRepository, never()).findById(10);
    }
}
