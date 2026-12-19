CREATE DATABASE IF NOT EXISTS unishop_stock
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE unishop_stock;

CREATE TABLE IF NOT EXISTS stock (
  produit_id INT PRIMARY KEY,
  quantite INT NOT NULL,
  CONSTRAINT chk_stock_quantite CHECK (quantite >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS reservation (
  reference VARCHAR(64) PRIMARY KEY,
  produit_id INT NOT NULL,
  quantite INT NOT NULL,
  statut VARCHAR(20) NOT NULL,
  date_creation TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT chk_reservation_quantite CHECK (quantite > 0),
  CONSTRAINT chk_reservation_statut CHECK (statut IN ('RESERVEE', 'LIBEREE')),
  INDEX idx_reservation_produit (produit_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO stock (produit_id, quantite) VALUES
  (1, 12),
  (2, 40),
  (3, 25),
  (4, 18);
