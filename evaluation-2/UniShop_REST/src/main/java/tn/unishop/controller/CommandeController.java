package tn.unishop.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.unishop.dto.CommandeRequest;
import tn.unishop.dto.CommandeResponse;
import tn.unishop.service.CommandeService;

import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/commandes")
@Tag(name = "Commandes", description = "Creation et consultation des commandes UniShop")
public class CommandeController {

    private final CommandeService commandeService;

    public CommandeController(CommandeService commandeService) {
        this.commandeService = commandeService;
    }

    @PostMapping
    @Operation(
            summary = "Créer une commande",
            description = "Enregistre le client, la commande et sa ligne, puis met à jour le stock dans une transaction."
    )
    @ApiResponse(responseCode = "201", description = "Commande créée, en-tête Location vers sa ressource")
    @ApiResponse(responseCode = "400", description = "Données invalides ou JSON mal formé")
    @ApiResponse(responseCode = "404", description = "Produit introuvable")
    @ApiResponse(responseCode = "409", description = "Stock insuffisant")
    public ResponseEntity<CommandeResponse> creer(@Valid @RequestBody CommandeRequest requete) {
        CommandeResponse commande = commandeService.creer(requete);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(commande.id())
                .toUri();
        return ResponseEntity.created(location).body(commande);
    }

    @GetMapping
    @Operation(summary = "Lister toutes les commandes")
    @ApiResponse(responseCode = "200", description = "Commandes triées de la plus récente à la plus ancienne")
    public List<CommandeResponse> lister() {
        return commandeService.lister();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Afficher une commande avec ses lignes")
    @ApiResponse(responseCode = "200", description = "Commande trouvée")
    @ApiResponse(responseCode = "400", description = "Identifiant non numérique")
    @ApiResponse(responseCode = "404", description = "Commande introuvable")
    public CommandeResponse detail(
            @Parameter(description = "Identifiant de la commande", example = "1")
            @PathVariable int id
    ) {
        return commandeService.trouver(id);
    }
}
