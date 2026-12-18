package tn.unishop.repository;

import tn.unishop.domain.Produit;

import java.util.List;
import java.util.Optional;

public interface ProduitRepository {

    List<Produit> findAll();

    List<Produit> search(String terme);

    Optional<Produit> findById(int id);

    /**
     * Verrouille la ligne du produit (SELECT ... FOR UPDATE) pour une mise à jour de stock transactionnelle.
     */
    Optional<Produit> findByIdForUpdate(int id);

    boolean decrementerStock(int id, int quantite);
}
