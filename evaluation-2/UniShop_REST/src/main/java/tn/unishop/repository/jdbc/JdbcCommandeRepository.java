package tn.unishop.repository.jdbc;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import tn.unishop.domain.Commande;
import tn.unishop.domain.LigneCommande;
import tn.unishop.repository.CommandeRepository;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.util.List;
import java.util.Optional;

@Repository
public class JdbcCommandeRepository implements CommandeRepository {

    private static final String ENTETE_COMMANDE = """
            SELECT c.id, c.client_id, cl.nom AS client_nom, cl.email AS client_email,
                   c.date_commande, c.statut, c.montant_total
            FROM Commande c
            JOIN Client cl ON cl.id = c.client_id
            """;

    private static final RowMapper<Commande> ENTETE_MAPPER = (rs, rowNum) -> new Commande(
            rs.getInt("id"),
            rs.getInt("client_id"),
            rs.getString("client_nom"),
            rs.getString("client_email"),
            rs.getTimestamp("date_commande").toLocalDateTime(),
            rs.getString("statut"),
            rs.getBigDecimal("montant_total"),
            List.of()
    );

    private final JdbcTemplate jdbcTemplate;

    public JdbcCommandeRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public int insertClient(String nom, String email) {
        return insererEtRecupererId(
                "INSERT INTO Client(nom, email) VALUES (?, ?)",
                ps -> {
                    ps.setString(1, nom);
                    ps.setString(2, email);
                },
                "Identifiant du client non généré."
        );
    }

    @Override
    public int insertCommande(int clientId, BigDecimal montantTotal) {
        return insererEtRecupererId(
                "INSERT INTO Commande(client_id, montant_total) VALUES (?, ?)",
                ps -> {
                    ps.setInt(1, clientId);
                    ps.setBigDecimal(2, montantTotal);
                },
                "Identifiant de la commande non généré."
        );
    }

    @Override
    public void insertLigne(int commandeId, int produitId, int quantite, BigDecimal prixUnitaire) {
        jdbcTemplate.update(
                "INSERT INTO LigneCommande(commande_id, produit_id, quantite, prix_unitaire) VALUES (?, ?, ?, ?)",
                commandeId, produitId, quantite, prixUnitaire
        );
    }

    @Override
    public Optional<Commande> findById(int id) {
        return jdbcTemplate.query(ENTETE_COMMANDE + " WHERE c.id = ?", ENTETE_MAPPER, id)
                .stream()
                .findFirst()
                .map(this::avecLignes);
    }

    @Override
    public List<Commande> findAll() {
        return jdbcTemplate.query(ENTETE_COMMANDE + " ORDER BY c.id DESC", ENTETE_MAPPER)
                .stream()
                .map(this::avecLignes)
                .toList();
    }

    private Commande avecLignes(Commande entete) {
        List<LigneCommande> lignes = jdbcTemplate.query(
                """
                SELECT lc.produit_id, p.nom AS produit_nom, lc.quantite, lc.prix_unitaire
                FROM LigneCommande lc
                JOIN Produit p ON p.id = lc.produit_id
                WHERE lc.commande_id = ?
                ORDER BY lc.produit_id
                """,
                (rs, rowNum) -> {
                    int quantite = rs.getInt("quantite");
                    BigDecimal prixUnitaire = rs.getBigDecimal("prix_unitaire");
                    return new LigneCommande(
                            rs.getInt("produit_id"),
                            rs.getString("produit_nom"),
                            quantite,
                            prixUnitaire,
                            prixUnitaire.multiply(BigDecimal.valueOf(quantite))
                    );
                },
                entete.id()
        );
        return new Commande(
                entete.id(),
                entete.clientId(),
                entete.nomClient(),
                entete.emailClient(),
                entete.dateCommande(),
                entete.statut(),
                entete.montantTotal(),
                lignes
        );
    }

    private int insererEtRecupererId(String sql, Parametres parametres, String messageErreur) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(con -> {
            // Demander explicitement la colonne id : MySQL ne renvoie qu'une cle,
            // H2 renvoie aussi les colonnes generees par defaut (date_commande, statut...).
            PreparedStatement ps = con.prepareStatement(sql, new String[]{"id"});
            parametres.renseigner(ps);
            return ps;
        }, keyHolder);
        Number cle = keyHolder.getKey();
        if (cle == null) {
            throw new IllegalStateException(messageErreur);
        }
        return cle.intValue();
    }

    @FunctionalInterface
    private interface Parametres {
        void renseigner(PreparedStatement ps) throws java.sql.SQLException;
    }
}
