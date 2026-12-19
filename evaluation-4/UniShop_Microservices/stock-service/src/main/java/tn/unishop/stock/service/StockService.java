package tn.unishop.stock.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.unishop.stock.domain.Reservation;
import tn.unishop.stock.domain.Stock;
import tn.unishop.stock.exception.ConflitReservationException;
import tn.unishop.stock.exception.ReservationIntrouvableException;
import tn.unishop.stock.exception.StockInsuffisantException;
import tn.unishop.stock.exception.StockIntrouvableException;
import tn.unishop.stock.repository.StockRepository;
import tn.unishop.stock.web.ReservationRequest;
import tn.unishop.stock.web.ReservationResponse;
import tn.unishop.stock.web.StockResponse;

import java.util.List;
import java.util.Optional;

@Service
public class StockService {

    private final StockRepository stockRepository;

    public StockService(StockRepository stockRepository) {
        this.stockRepository = stockRepository;
    }

    @Transactional(readOnly = true)
    public List<StockResponse> lister() {
        return stockRepository.findAll().stream().map(StockResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public StockResponse trouver(int produitId) {
        return stockRepository.findById(produitId)
                .map(StockResponse::from)
                .orElseThrow(() -> new StockIntrouvableException(produitId));
    }

    /**
     * Réserve une quantité de stock pour une référence donnée.
     * La ligne de stock est verrouillée (SELECT ... FOR UPDATE) pendant la transaction
     * pour empêcher deux commandes simultanées de vendre le même stock.
     * La même référence est idempotente : elle ne décrémente le stock qu'une seule fois.
     */
    @Transactional
    public ResultatReservation reserver(ReservationRequest requete) {
        Optional<Reservation> existante = stockRepository.findReservationForUpdate(requete.reference());
        if (existante.isPresent()) {
            Reservation reservation = existante.get();
            if (!"RESERVEE".equals(reservation.statut())) {
                throw new ConflitReservationException(requete.reference(),
                        "elle a déjà été libérée (statut " + reservation.statut() + ")");
            }
            if (reservation.produitId() != requete.produitId() || reservation.quantite() != requete.quantite()) {
                throw new ConflitReservationException(requete.reference(),
                        "elle a été créée pour le produit " + reservation.produitId()
                                + " et la quantité " + reservation.quantite());
            }
            int stockCourant = stockRepository.findById(reservation.produitId())
                    .map(Stock::quantite)
                    .orElse(0);
            return new ResultatReservation(
                    new ReservationResponse(reservation.reference(), reservation.produitId(),
                            reservation.quantite(), stockCourant, "RESERVEE"),
                    false);
        }

        int quantiteDisponible = stockRepository.findQuantiteForUpdate(requete.produitId())
                .orElseThrow(() -> new StockIntrouvableException(requete.produitId()));
        if (quantiteDisponible < requete.quantite()) {
            throw new StockInsuffisantException(requete.produitId(), requete.quantite(), quantiteDisponible);
        }

        stockRepository.decrementer(requete.produitId(), requete.quantite());
        stockRepository.insererReservation(requete.reference(), requete.produitId(), requete.quantite());

        return new ResultatReservation(
                new ReservationResponse(requete.reference(), requete.produitId(), requete.quantite(),
                        quantiteDisponible - requete.quantite(), "RESERVEE"),
                true);
    }

    /**
     * Libère une réservation : le stock est recrédité. L'opération est idempotente
     * pour permettre à un service appelant de réessayer sans doubler la quantité rendue.
     */
    @Transactional
    public ReservationResponse liberer(String reference) {
        Reservation reservation = stockRepository.findReservationForUpdate(reference)
                .orElseThrow(() -> new ReservationIntrouvableException(reference));

        if (!"LIBEREE".equals(reservation.statut())) {
            stockRepository.incrementer(reservation.produitId(), reservation.quantite());
            stockRepository.changerStatutReservation(reference, "LIBEREE");
        }

        int quantiteRestante = stockRepository.findById(reservation.produitId())
                .map(Stock::quantite)
                .orElseThrow(() -> new StockIntrouvableException(reservation.produitId()));

        return new ReservationResponse(reference, reservation.produitId(), reservation.quantite(),
                quantiteRestante, "LIBEREE");
    }

    @Transactional(readOnly = true)
    public ReservationResponse trouverReservation(String reference) {
        Reservation reservation = stockRepository.findReservation(reference)
                .orElseThrow(() -> new ReservationIntrouvableException(reference));
        int quantiteRestante = stockRepository.findById(reservation.produitId())
                .map(Stock::quantite)
                .orElse(0);
        return new ReservationResponse(reservation.reference(), reservation.produitId(),
                reservation.quantite(), quantiteRestante, reservation.statut());
    }

    public record ResultatReservation(ReservationResponse reponse, boolean creee) {
    }
}
