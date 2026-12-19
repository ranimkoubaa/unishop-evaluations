DROP TABLE IF EXISTS reservation;
DROP TABLE IF EXISTS stock;

CREATE TABLE stock (
  produit_id INT PRIMARY KEY,
  quantite INT NOT NULL,
  CONSTRAINT chk_stock_quantite CHECK (quantite >= 0)
);

CREATE TABLE reservation (
  reference VARCHAR(64) PRIMARY KEY,
  produit_id INT NOT NULL,
  quantite INT NOT NULL,
  statut VARCHAR(20) NOT NULL,
  date_creation TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
