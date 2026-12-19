package tn.unishop.produit.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.unishop.produit.exception.ProduitIntrouvableException;
import tn.unishop.produit.repository.ProduitRepository;
import tn.unishop.produit.web.ProduitResponse;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ProduitService {

    private final ProduitRepository produitRepository;

    public ProduitService(ProduitRepository produitRepository) {
        this.produitRepository = produitRepository;
    }

    public List<ProduitResponse> lister(String terme) {
        var produits = (terme == null || terme.isBlank())
                ? produitRepository.findAll()
                : produitRepository.rechercher(terme);
        return produits.stream().map(ProduitResponse::from).toList();
    }

    public ProduitResponse trouver(int id) {
        return produitRepository.findById(id)
                .map(ProduitResponse::from)
                .orElseThrow(() -> new ProduitIntrouvableException(id));
    }
}
