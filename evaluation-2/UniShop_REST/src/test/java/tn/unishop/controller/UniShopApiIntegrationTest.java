package tn.unishop.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Sql(scripts = {"/schema-test.sql", "/data-test.sql"})
class UniShopApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void catalogueRetourneLesQuatreProduitsTriesParNom() throws Exception {
        mockMvc.perform(get("/api/produits"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[0].nom").value("Casque audio"))
                .andExpect(jsonPath("$[1].nom").value("Clavier USB"))
                .andExpect(jsonPath("$[2].nom").value("Ordinateur portable"))
                .andExpect(jsonPath("$[3].nom").value("Souris sans fil"))
                .andExpect(jsonPath("$[3].stock").value(40));
    }

    @Test
    void rechercheParCategorieRetourneDeuxAccessoires() throws Exception {
        mockMvc.perform(get("/api/produits").param("q", "Accessoires"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].nom").value("Clavier USB"))
                .andExpect(jsonPath("$[1].nom").value("Souris sans fil"));
    }

    @Test
    void rechercheEstInsensibleALaCasse() throws Exception {
        mockMvc.perform(get("/api/produits").param("q", "audio"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nom").value("Casque audio"));
    }

    @Test
    void rechercheSansResultatRetourneUneListeVide() throws Exception {
        mockMvc.perform(get("/api/produits").param("q", "inexistant"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void rechercheEchappeLesJokersSql() throws Exception {
        mockMvc.perform(get("/api/produits").param("q", "%"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void detailProduitExistant() throws Exception {
        mockMvc.perform(get("/api/produits/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nom").value("Ordinateur portable"))
                .andExpect(jsonPath("$.categorie").value("Informatique"))
                .andExpect(jsonPath("$.stock").value(12));
    }

    @Test
    void detailProduitInexistantRetourne404() throws Exception {
        mockMvc.perform(get("/api/produits/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Produit introuvable : id 99."))
                .andExpect(jsonPath("$.path").value("/api/produits/99"));
    }

    @Test
    void detailProduitIdentifiantInvalideRetourne400() throws Exception {
        mockMvc.perform(get("/api/produits/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Valeur invalide pour le paramètre 'id'."))
                .andExpect(jsonPath("$.path").value("/api/produits/abc"));
    }

    @Test
    void creationCommandeRetourne201EtMetAJourLeStock() throws Exception {
        String corps = """
                {"produitId":2,"nom":"Amélie Élève","email":"amelie.eleve@example.tn","quantite":2}
                """;

        mockMvc.perform(post("/api/commandes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corps.getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/commandes/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.clientId").value(1))
                .andExpect(jsonPath("$.nomClient").value("Amélie Élève"))
                .andExpect(jsonPath("$.emailClient").value("amelie.eleve@example.tn"))
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE"))
                .andExpect(jsonPath("$.montantTotal").value(99.80))
                .andExpect(jsonPath("$.lignes", hasSize(1)))
                .andExpect(jsonPath("$.lignes[0].produitId").value(2))
                .andExpect(jsonPath("$.lignes[0].nomProduit").value("Souris sans fil"))
                .andExpect(jsonPath("$.lignes[0].quantite").value(2))
                .andExpect(jsonPath("$.lignes[0].prixUnitaire").value(49.90))
                .andExpect(jsonPath("$.lignes[0].sousTotal").value(99.80));

        mockMvc.perform(get("/api/produits/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(38));

        mockMvc.perform(get("/api/commandes/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nomClient").value("Amélie Élève"))
                .andExpect(jsonPath("$.lignes[0].nomProduit").value("Souris sans fil"));

        mockMvc.perform(get("/api/commandes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void creationCommandeStockInsuffisantRetourne409SansRienEnregistrer() throws Exception {
        String corps = """
                {"produitId":4,"nom":"Ranim Koubaa","email":"ranim@example.tn","quantite":100}
                """;

        mockMvc.perform(post("/api/commandes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corps.getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value(
                        "Stock insuffisant pour le produit 4 : quantité demandée 100, stock disponible 18."))
                .andExpect(jsonPath("$.path").value("/api/commandes"));

        mockMvc.perform(get("/api/produits/4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(18));

        mockMvc.perform(get("/api/commandes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void creationCommandeEmailInvalideRetourne400AvecDetails() throws Exception {
        String corps = """
                {"produitId":3,"nom":"Test Client","email":"test@example","quantite":1}
                """;

        mockMvc.perform(post("/api/commandes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corps.getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Un ou plusieurs champs sont invalides."))
                .andExpect(jsonPath("$.details", hasSize(1)))
                .andExpect(jsonPath("$.details[0].champ").value("email"))
                .andExpect(jsonPath("$.details[0].message").value("L'adresse e-mail n'est pas valide."));

        mockMvc.perform(get("/api/commandes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void creationCommandeQuantiteZeroRetourne400() throws Exception {
        String corps = """
                {"produitId":3,"nom":"Test Client","email":"test@example.tn","quantite":0}
                """;

        mockMvc.perform(post("/api/commandes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corps.getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].champ").value("quantite"))
                .andExpect(jsonPath("$.details[0].message").value("La quantité doit être au moins égale à 1."));
    }

    @Test
    void creationCommandeNomVideRetourne400() throws Exception {
        String corps = """
                {"produitId":3,"nom":"   ","email":"test@example.tn","quantite":1}
                """;

        mockMvc.perform(post("/api/commandes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corps.getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].champ").value("nom"))
                .andExpect(jsonPath("$.details[0].message").value("Le nom du client est obligatoire."));
    }

    @Test
    void creationCommandeProduitInexistantRetourne404() throws Exception {
        String corps = """
                {"produitId":999,"nom":"Test Client","email":"test@example.tn","quantite":1}
                """;

        mockMvc.perform(post("/api/commandes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corps.getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Produit introuvable : id 999."));
    }

    @Test
    void creationCommandeAvecJsonMalFormeRetourne400() throws Exception {
        mockMvc.perform(post("/api/commandes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"produitId\":2,"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Le corps de la requête JSON est invalide ou mal formé."));
    }

    @Test
    void commandeInexistanteRetourne404() throws Exception {
        mockMvc.perform(get("/api/commandes/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Commande introuvable : id 999."));
    }

    @Test
    void methodeHttpNonSupporteeRetourne405() throws Exception {
        mockMvc.perform(delete("/api/produits"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.message").value("Méthode HTTP non supportée pour cette ressource."));
    }

    @Test
    void routeInconnueRetourne404AuFormatJson() throws Exception {
        mockMvc.perform(get("/api/inconnue"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", containsString("/api/inconnue")));
    }
}
