package tn.unishop.stock.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.unishop.stock.service.StockService;

import java.util.List;

@RestController
@RequestMapping("/api/stocks")
@Tag(name = "Stocks", description = "Stock disponible et réservations du service Stock")
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    @GetMapping
    @Operation(summary = "Lister le stock de tous les produits")
    public List<StockResponse> lister() {
        return stockService.lister();
    }

    @GetMapping("/{produitId}")
    @Operation(summary = "Consulter le stock d'un produit")
    public StockResponse trouver(@PathVariable int produitId) {
        return stockService.trouver(produitId);
    }

    @PostMapping("/reservations")
    @Operation(summary = "Réserver une quantité de stock pour une référence de commande")
    public ResponseEntity<ReservationResponse> reserver(@Valid @RequestBody ReservationRequest requete) {
        StockService.ResultatReservation resultat = stockService.reserver(requete);
        HttpStatus statut = resultat.creee() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(statut).body(resultat.reponse());
    }

    @GetMapping("/reservations/{reference}")
    @Operation(summary = "Consulter une réservation par sa référence")
    public ReservationResponse trouverReservation(@PathVariable String reference) {
        return stockService.trouverReservation(reference);
    }

    @DeleteMapping("/reservations/{reference}")
    @Operation(summary = "Libérer une réservation et recréditer le stock (compensation)")
    public ReservationResponse liberer(@PathVariable String reference) {
        return stockService.liberer(reference);
    }
}
