package tn.unishop.stock.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import tn.unishop.stock.domain.Reservation;
import tn.unishop.stock.domain.Stock;

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

@Repository
public class StockRepository {

    private static final RowMapper<Stock> STOCK_MAPPER = (rs, index) -> new Stock(
            rs.getInt("produit_id"),
            rs.getInt("quantite"));

    private static final RowMapper<Reservation> RESERVATION_MAPPER = (rs, index) -> {
        Timestamp date = rs.getTimestamp("date_creation");
        return new Reservation(
                rs.getString("reference"),
                rs.getInt("produit_id"),
                rs.getInt("quantite"),
                rs.getString("statut"),
                date == null ? null : date.toLocalDateTime());
    };

    private final JdbcTemplate jdbcTemplate;

    public StockRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Stock> findAll() {
        return jdbcTemplate.query("SELECT produit_id, quantite FROM stock ORDER BY produit_id", STOCK_MAPPER);
    }

    public Optional<Stock> findById(int produitId) {
        return jdbcTemplate.query(
                        "SELECT produit_id, quantite FROM stock WHERE produit_id = ?",
                        STOCK_MAPPER, produitId)
                .stream()
                .findFirst();
    }

    public Optional<Integer> findQuantiteForUpdate(int produitId) {
        return jdbcTemplate.query(
                        "SELECT quantite FROM stock WHERE produit_id = ? FOR UPDATE",
                        (rs, index) -> rs.getInt("quantite"),
                        produitId)
                .stream()
                .findFirst();
    }

    public void decrementer(int produitId, int quantite) {
        jdbcTemplate.update(
                "UPDATE stock SET quantite = quantite - ? WHERE produit_id = ?",
                quantite, produitId);
    }

    public void incrementer(int produitId, int quantite) {
        jdbcTemplate.update(
                "UPDATE stock SET quantite = quantite + ? WHERE produit_id = ?",
                quantite, produitId);
    }

    public Optional<Reservation> findReservation(String reference) {
        return jdbcTemplate.query(
                        "SELECT reference, produit_id, quantite, statut, date_creation FROM reservation WHERE reference = ?",
                        RESERVATION_MAPPER, reference)
                .stream()
                .findFirst();
    }

    public Optional<Reservation> findReservationForUpdate(String reference) {
        return jdbcTemplate.query(
                        "SELECT reference, produit_id, quantite, statut, date_creation FROM reservation WHERE reference = ? FOR UPDATE",
                        RESERVATION_MAPPER, reference)
                .stream()
                .findFirst();
    }

    public void insererReservation(String reference, int produitId, int quantite) {
        jdbcTemplate.update(
                "INSERT INTO reservation (reference, produit_id, quantite, statut) VALUES (?, ?, ?, 'RESERVEE')",
                reference, produitId, quantite);
    }

    public void changerStatutReservation(String reference, String statut) {
        jdbcTemplate.update(
                "UPDATE reservation SET statut = ? WHERE reference = ?",
                statut, reference);
    }
}
