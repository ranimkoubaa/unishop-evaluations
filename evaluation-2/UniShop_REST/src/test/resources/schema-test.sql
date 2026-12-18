DROP TABLE IF EXISTS LigneCommande;
DROP TABLE IF EXISTS Commande;
DROP TABLE IF EXISTS Client;
DROP TABLE IF EXISTS Produit;

CREATE TABLE Produit (
  id INT PRIMARY KEY AUTO_INCREMENT,
  nom VARCHAR(120) NOT NULL,
  description TEXT,
  prix DECIMAL(10,2) NOT NULL,
  categorie VARCHAR(80) NOT NULL,
  stock INT NOT NULL DEFAULT 0,
  CONSTRAINT chk_produit_prix CHECK (prix >= 0),
  CONSTRAINT chk_produit_stock CHECK (stock >= 0)
);

CREATE TABLE Client (
  id INT PRIMARY KEY AUTO_INCREMENT,
  nom VARCHAR(120) NOT NULL,
  email VARCHAR(180) NOT NULL
);

CREATE TABLE Commande (
  id INT PRIMARY KEY AUTO_INCREMENT,
  client_id INT NOT NULL,
  date_commande TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  statut VARCHAR(30) NOT NULL DEFAULT 'EN_ATTENTE',
  montant_total DECIMAL(10,2) NOT NULL DEFAULT 0,
  CONSTRAINT fk_commande_client FOREIGN KEY (client_id) REFERENCES Client(id)
);

CREATE TABLE LigneCommande (
  commande_id INT NOT NULL,
  produit_id INT NOT NULL,
  quantite INT NOT NULL,
  prix_unitaire DECIMAL(10,2) NOT NULL,
  PRIMARY KEY (commande_id, produit_id),
  CONSTRAINT fk_ligne_commande FOREIGN KEY (commande_id) REFERENCES Commande(id),
  CONSTRAINT fk_ligne_produit FOREIGN KEY (produit_id) REFERENCES Produit(id),
  CONSTRAINT chk_ligne_quantite CHECK (quantite > 0)
);

ALTER TABLE Produit ALTER COLUMN id RESTART WITH 1;
ALTER TABLE Client ALTER COLUMN id RESTART WITH 1;
ALTER TABLE Commande ALTER COLUMN id RESTART WITH 1;
