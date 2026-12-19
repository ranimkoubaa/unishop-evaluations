package tn.unishop.produit.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import tn.unishop.produit.domain.Produit;

import java.util.List;
import java.util.Optional;

@Repository
public class ProduitRepository {

    private static final RowMapper<Produit> MAPPER = (rs, index) -> new Produit(
            rs.getInt("id"),
            rs.getString("nom"),
            rs.getString("description"),
            rs.getBigDecimal("prix"),
            rs.getString("categorie"));

    private final JdbcTemplate jdbcTemplate;

    public ProduitRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Produit> findAll() {
        return jdbcTemplate.query(
                "SELECT id, nom, description, prix, categorie FROM produit ORDER BY id",
                MAPPER);
    }

    public List<Produit> rechercher(String terme) {
        String motif = "%" + terme.trim().toLowerCase() + "%";
        return jdbcTemplate.query(
                "SELECT id, nom, description, prix, categorie FROM produit "
                        + "WHERE LOWER(nom) LIKE ? OR LOWER(description) LIKE ? OR LOWER(categorie) LIKE ? "
                        + "ORDER BY id",
                MAPPER, motif, motif, motif);
    }

    public Optional<Produit> findById(int id) {
        return jdbcTemplate.query(
                        "SELECT id, nom, description, prix, categorie FROM produit WHERE id = ?",
                        MAPPER, id)
                .stream()
                .findFirst();
    }
}
