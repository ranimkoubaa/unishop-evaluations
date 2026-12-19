CREATE DATABASE IF NOT EXISTS unishop_produit
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE unishop_produit;

CREATE TABLE IF NOT EXISTS produit (
  id INT PRIMARY KEY AUTO_INCREMENT,
  nom VARCHAR(120) NOT NULL,
  description TEXT,
  prix DECIMAL(10,2) NOT NULL,
  categorie VARCHAR(80) NOT NULL,
  CONSTRAINT chk_produit_prix CHECK (prix >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO produit (id, nom, description, prix, categorie) VALUES
  (1, 'Ordinateur portable', 'Ordinateur portable pour les études et le développement.', 1899.00, 'Informatique'),
  (2, 'Souris sans fil', 'Souris sans fil avec récepteur USB.', 49.90, 'Accessoires'),
  (3, 'Clavier USB', 'Clavier USB AZERTY.', 69.00, 'Accessoires'),
  (4, 'Casque audio', 'Casque audio filaire avec microphone.', 119.50, 'Audio');

ALTER TABLE produit AUTO_INCREMENT = 5;
