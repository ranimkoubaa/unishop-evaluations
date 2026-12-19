package tn.unishop.stock.web;

import tn.unishop.stock.domain.Stock;

public record StockResponse(int produitId, int quantite) {

    public static StockResponse from(Stock stock) {
        return new StockResponse(stock.produitId(), stock.quantite());
    }
}
