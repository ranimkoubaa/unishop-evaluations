package tn.unishop.commande.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Repository;
import tn.unishop.commande.domain.Commande;
import tn.unishop.commande.domain.LigneCommande;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class CommandeRepository {

    private static final String SELECT_COMMANDE =
            "SELECT c.id, cl.nom AS nom_client, cl.email, c.date_commande, c.statut, c.motif, "
                    + "c.montant_total, c.reservation_ref "
                    + "FROM commande c JOIN client cl ON cl.id = c.client_id";

    private final JdbcTemplate jdbcTemplate;
    private final SimpleJdbcInsert insertClient;
    private final SimpleJdbcInsert insertCommande;
    private final SimpleJdbcInsert insertLigne;

    public CommandeRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.insertClient = new SimpleJdbcInsert(jdbcTemplate)
                .withTableName("client")
                .usingColumns("nom", "email")
                .usingGeneratedKeyColumns("id");
        this.insertCommande = new SimpleJdbcInsert(jdbcTemplate)
                .withTableName("commande")
                .usingColumns("client_id", "statut", "motif", "montant_total", "reservation_ref")
                .usingGeneratedKeyColumns("id");
        this.insertLigne = new SimpleJdbcInsert(jdbcTemplate)
                .withTableName("ligne_commande")
                .usingColumns("commande_id", "produit_id", "nom_produit", "quantite", "prix_unitaire");
    }

    public int insererClient(String nom, String email) {
        Map<String, Object> parametres = new HashMap<>();
        parametres.put("nom", nom);
        parametres.put("email", email);
        return insertClient.executeAndReturnKey(parametres).intValue();
    }

    public int insererCommande(int clientId, String statut, BigDecimal montantTotal) {
        Map<String, Object> parametres = new HashMap<>();
        parametres.put("client_id", clientId);
        parametres.put("statut", statut);
        parametres.put("motif", null);
        parametres.put("montant_total", montantTotal);
        parametres.put("reservation_ref", null);
        return insertCommande.executeAndReturnKey(parametres).intValue();
    }

    public void insererLigne(int commandeId, int produitId, String nomProduit, int quantite, BigDecimal prixUnitaire) {
        Map<String, Object> parametres = new HashMap<>();
        parametres.put("commande_id", commandeId);
        parametres.put("produit_id", produitId);
        parametres.put("nom_produit", nomProduit);
        parametres.put("quantite", quantite);
        parametres.put("prix_unitaire", prixUnitaire);
        insertLigne.execute(parametres);
    }

    public List<Commande> findAll() {
        return jdbcTemplate.query(SELECT_COMMANDE + " ORDER BY c.id DESC", this::mapper);
    }

    public Optional<Commande> findById(int id) {
        return jdbcTemplate.query(SELECT_COMMANDE + " WHERE c.id = ?", this::mapper, id)
                .stream()
                .findFirst();
    }

    public void changerStatut(int id, String statut, String motif, String reservationRef) {
        jdbcTemplate.update(
                "UPDATE commande SET statut = ?, motif = ?, reservation_ref = ? WHERE id = ?",
                statut, motif, reservationRef, id);
    }

    private Commande mapper(ResultSet rs, int rowNum) throws SQLException {
        int id = rs.getInt("id");
        Timestamp date = rs.getTimestamp("date_commande");
        return new Commande(
                id,
                rs.getString("nom_client"),
                rs.getString("email"),
                date == null ? null : date.toLocalDateTime(),
                rs.getString("statut"),
                rs.getString("motif"),
                rs.getBigDecimal("montant_total"),
                rs.getString("reservation_ref"),
                lignes(id));
    }

    private List<LigneCommande> lignes(int commandeId) {
        RowMapper<LigneCommande> mapper = (rs, index) -> new LigneCommande(
                rs.getInt("produit_id"),
                rs.getString("nom_produit"),
                rs.getInt("quantite"),
                rs.getBigDecimal("prix_unitaire"));
        return jdbcTemplate.query(
                "SELECT produit_id, nom_produit, quantite, prix_unitaire FROM ligne_commande WHERE commande_id = ? ORDER BY produit_id",
                mapper, commandeId);
    }
}
