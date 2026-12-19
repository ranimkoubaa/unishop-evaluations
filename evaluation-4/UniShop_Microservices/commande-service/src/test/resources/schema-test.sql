DROP TABLE IF EXISTS ligne_commande;
DROP TABLE IF EXISTS commande;
DROP TABLE IF EXISTS client;

CREATE TABLE client (
  id INT PRIMARY KEY AUTO_INCREMENT,
  nom VARCHAR(120) NOT NULL,
  email VARCHAR(180) NOT NULL
);

CREATE TABLE commande (
  id INT PRIMARY KEY AUTO_INCREMENT,
  client_id INT NOT NULL,
  date_commande TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  statut VARCHAR(30) NOT NULL,
  motif VARCHAR(60),
  montant_total DECIMAL(10,2) NOT NULL,
  reservation_ref VARCHAR(64),
  CONSTRAINT fk_commande_client FOREIGN KEY (client_id) REFERENCES client(id)
);

CREATE TABLE ligne_commande (
  commande_id INT NOT NULL,
  produit_id INT NOT NULL,
  nom_produit VARCHAR(120) NOT NULL,
  quantite INT NOT NULL,
  prix_unitaire DECIMAL(10,2) NOT NULL,
  PRIMARY KEY (commande_id, produit_id),
  CONSTRAINT fk_ligne_commande FOREIGN KEY (commande_id) REFERENCES commande(id),
  CONSTRAINT chk_ligne_quantite CHECK (quantite > 0)
);
