INSERT INTO Produit (id, nom, description, prix, categorie, stock) VALUES
  (1, 'Ordinateur portable', 'Ordinateur portable pour les études et le développement.', 1899.00, 'Informatique', 12),
  (2, 'Souris sans fil', 'Souris sans fil avec récepteur USB.', 49.90, 'Accessoires', 40),
  (3, 'Clavier USB', 'Clavier USB AZERTY.', 69.00, 'Accessoires', 25),
  (4, 'Casque audio', 'Casque audio filaire avec microphone.', 119.50, 'Audio', 18);

ALTER TABLE Produit ALTER COLUMN id RESTART WITH 5;
