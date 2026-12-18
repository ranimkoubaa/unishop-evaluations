package tn.unishop.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.unishop.dto.ProduitResponse;
import tn.unishop.service.ProduitService;

import java.util.List;

@RestController
@RequestMapping("/api/produits")
@Tag(name = "Produits", description = "Catalogue, recherche et detail des produits UniShop")
public class ProduitController {

    private final ProduitService produitService;

    public ProduitController(ProduitService produitService) {
        this.produitService = produitService;
    }

    @GetMapping
    @Operation(
            summary = "Lister les produits ou en rechercher",
            description = "Sans parametre q, retourne tout le catalogue. Avec q, filtre sur le nom ou la categorie (insensible a la casse)."
    )
    @ApiResponse(responseCode = "200", description = "Liste des produits (éventuellement vide après recherche)")
    public List<ProduitResponse> lister(
            @Parameter(description = "Terme recherché dans le nom ou la catégorie", example = "Accessoires")
            @RequestParam(required = false) String q
    ) {
        if (q == null || q.isBlank()) {
            return produitService.lister();
        }
        return produitService.rechercher(q);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Afficher le détail d'un produit")
    @ApiResponse(responseCode = "200", description = "Produit trouvé")
    @ApiResponse(responseCode = "400", description = "Identifiant non numérique")
    @ApiResponse(responseCode = "404", description = "Produit introuvable")
    public ProduitResponse detail(
            @Parameter(description = "Identifiant du produit", example = "1")
            @PathVariable int id
    ) {
        return produitService.trouver(id);
    }
}
