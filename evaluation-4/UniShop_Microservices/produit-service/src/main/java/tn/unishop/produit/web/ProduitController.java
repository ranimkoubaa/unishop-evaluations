package tn.unishop.produit.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.unishop.produit.service.ProduitService;

import java.util.List;

@RestController
@RequestMapping("/api/produits")
@Tag(name = "Produits", description = "Catalogue des produits UniShop")
public class ProduitController {

    private final ProduitService produitService;

    public ProduitController(ProduitService produitService) {
        this.produitService = produitService;
    }

    @GetMapping
    @Operation(summary = "Lister ou rechercher les produits")
    public List<ProduitResponse> lister(@RequestParam(required = false) String terme) {
        return produitService.lister(terme);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un produit par son identifiant")
    public ProduitResponse trouver(@PathVariable int id) {
        return produitService.trouver(id);
    }
}
