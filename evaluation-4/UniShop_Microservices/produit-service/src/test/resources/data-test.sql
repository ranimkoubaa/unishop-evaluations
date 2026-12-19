INSERT INTO produit (id, nom, description, prix, categorie) VALUES
  (1, 'Ordinateur portable', 'Ordinateur portable pour les études et le développement.', 1899.00, 'Informatique'),
  (2, 'Souris sans fil', 'Souris sans fil avec récepteur USB.', 49.90, 'Accessoires'),
  (3, 'Clavier USB', 'Clavier USB AZERTY.', 69.00, 'Accessoires'),
  (4, 'Casque audio', 'Casque audio filaire avec microphone.', 119.50, 'Audio');

ALTER TABLE produit ALTER COLUMN id RESTART WITH 5;
