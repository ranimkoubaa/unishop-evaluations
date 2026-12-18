package tn.unishop.repository.jdbc;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import tn.unishop.domain.Produit;
import tn.unishop.repository.ProduitRepository;

import java.util.List;
import java.util.Optional;

@Repository
public class JdbcProduitRepository implements ProduitRepository {

    private static final String COLONNES =
            "SELECT id, nom, description, prix, categorie, stock FROM Produit";

    private static final RowMapper<Produit> ROW_MAPPER = (rs, rowNum) -> new Produit(
            rs.getInt("id"),
            rs.getString("nom"),
            rs.getString("description"),
            rs.getBigDecimal("prix"),
            rs.getString("categorie"),
            rs.getInt("stock")
    );

    private final JdbcTemplate jdbcTemplate;

    public JdbcProduitRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<Produit> findAll() {
        return jdbcTemplate.query(COLONNES + " ORDER BY nom", ROW_MAPPER);
    }

    @Override
    public List<Produit> search(String terme) {
        String motif = "%" + echapperMotif(terme.trim().toLowerCase()) + "%";
        String sql = COLONNES
                + " WHERE LOWER(nom) LIKE ? ESCAPE '!' OR LOWER(categorie) LIKE ? ESCAPE '!'"
                + " ORDER BY nom";
        return jdbcTemplate.query(sql, ROW_MAPPER, motif, motif);
    }

    @Override
    public Optional<Produit> findById(int id) {
        return jdbcTemplate.query(COLONNES + " WHERE id = ?", ROW_MAPPER, id)
                .stream()
                .findFirst();
    }

    @Override
    public Optional<Produit> findByIdForUpdate(int id) {
        return jdbcTemplate.query(COLONNES + " WHERE id = ? FOR UPDATE", ROW_MAPPER, id)
                .stream()
                .findFirst();
    }

    @Override
    public boolean decrementerStock(int id, int quantite) {
        int lignes = jdbcTemplate.update(
                "UPDATE Produit SET stock = stock - ? WHERE id = ? AND stock >= ?",
                quantite, id, quantite
        );
        return lignes == 1;
    }

    private static String echapperMotif(String valeur) {
        return valeur
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
    }
}
