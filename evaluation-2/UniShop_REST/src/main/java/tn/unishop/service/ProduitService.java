package tn.unishop.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.unishop.domain.Produit;
import tn.unishop.dto.ProduitResponse;
import tn.unishop.exception.ProduitIntrouvableException;
import tn.unishop.repository.ProduitRepository;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ProduitService {

    private final ProduitRepository produitRepository;

    public ProduitService(ProduitRepository produitRepository) {
        this.produitRepository = produitRepository;
    }

    public List<ProduitResponse> lister() {
        return produitRepository.findAll().stream()
                .map(ProduitResponse::from)
                .toList();
    }

    public List<ProduitResponse> rechercher(String terme) {
        if (terme == null || terme.isBlank()) {
            return lister();
        }
        return produitRepository.search(terme.trim()).stream()
                .map(ProduitResponse::from)
                .toList();
    }

    public ProduitResponse trouver(int id) {
        return produitRepository.findById(id)
                .map(ProduitResponse::from)
                .orElseThrow(() -> new ProduitIntrouvableException(id));
    }
}
