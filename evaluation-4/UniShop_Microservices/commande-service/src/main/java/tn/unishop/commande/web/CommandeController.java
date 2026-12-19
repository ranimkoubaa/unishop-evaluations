package tn.unishop.commande.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.unishop.commande.service.CommandeService;

import java.util.List;

@RestController
@RequestMapping("/api/commandes")
@Tag(name = "Commandes", description = "Création et consultation des commandes UniShop")
public class CommandeController {

    private final CommandeService commandeService;

    public CommandeController(CommandeService commandeService) {
        this.commandeService = commandeService;
    }

    @GetMapping
    @Operation(summary = "Lister les commandes, de la plus récente à la plus ancienne")
    public List<CommandeResponse> lister() {
        return commandeService.lister();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une commande et ses lignes")
    public CommandeResponse trouver(@PathVariable int id) {
        return commandeService.trouver(id);
    }

    @PostMapping
    @Operation(summary = "Créer une commande : lecture du produit, réservation du stock et confirmation")
    public ResponseEntity<CommandeResponse> creer(@Valid @RequestBody CommandeRequest requete) {
        CommandeResponse commande = commandeService.creer(requete);
        return ResponseEntity.status(HttpStatus.CREATED).body(commande);
    }
}
