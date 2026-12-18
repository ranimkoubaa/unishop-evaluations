package tn.unishop.repository;

import tn.unishop.domain.Commande;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface CommandeRepository {

    int insertClient(String nom, String email);

    int insertCommande(int clientId, BigDecimal montantTotal);

    void insertLigne(int commandeId, int produitId, int quantite, BigDecimal prixUnitaire);

    Optional<Commande> findById(int id);

    List<Commande> findAll();
}
