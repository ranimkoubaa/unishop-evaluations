CREATE DATABASE IF NOT EXISTS unishop_commande
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE unishop_commande;

CREATE TABLE IF NOT EXISTS client (
  id INT PRIMARY KEY AUTO_INCREMENT,
  nom VARCHAR(120) NOT NULL,
  email VARCHAR(180) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS commande (
  id INT PRIMARY KEY AUTO_INCREMENT,
  client_id INT NOT NULL,
  date_commande TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  statut VARCHAR(30) NOT NULL,
  motif VARCHAR(60) NULL,
  montant_total DECIMAL(10,2) NOT NULL,
  reservation_ref VARCHAR(64) NULL,
  CONSTRAINT fk_commande_client FOREIGN KEY (client_id) REFERENCES client(id),
  CONSTRAINT chk_commande_statut CHECK (statut IN ('EN_ATTENTE', 'CONFIRMEE', 'REFUSEE', 'ANNULEE')),
  CONSTRAINT chk_commande_montant CHECK (montant_total >= 0),
  INDEX idx_commande_client (client_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ligne_commande (
  commande_id INT NOT NULL,
  produit_id INT NOT NULL,
  nom_produit VARCHAR(120) NOT NULL,
  quantite INT NOT NULL,
  prix_unitaire DECIMAL(10,2) NOT NULL,
  PRIMARY KEY (commande_id, produit_id),
  CONSTRAINT fk_ligne_commande FOREIGN KEY (commande_id) REFERENCES commande(id) ON DELETE CASCADE,
  CONSTRAINT chk_ligne_quantite CHECK (quantite > 0),
  CONSTRAINT chk_ligne_prix CHECK (prix_unitaire >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
