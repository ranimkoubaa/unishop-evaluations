const API = "/api";
const etat = { produits: [], produitCourant: null };

const $ = (selecteur) => document.querySelector(selecteur);

function esc(valeur) {
  return String(valeur ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function tnd(valeur) {
  return Number(valeur).toFixed(2) + " TND";
}

function afficherVue(nom) {
  ["catalogue", "produit", "confirmation"].forEach((vue) => {
    $("#vue-" + vue).hidden = vue !== nom;
  });
  $("#message-erreur").hidden = true;
  window.scrollTo(0, 0);
}

async function chargerProduits(terme) {
  const url = terme ? `${API}/produits?q=${encodeURIComponent(terme)}` : `${API}/produits`;
  try {
    const reponse = await fetch(url, { headers: { Accept: "application/json" } });
    if (!reponse.ok) throw new Error("Impossible de charger le catalogue.");
    const produits = await reponse.json();
    etat.produits = produits;
    afficherProduits(produits, terme);
  } catch (erreur) {
    $("#produits").innerHTML = `<div class="error">${esc(erreur.message)}</div>`;
  }
}

function afficherProduits(produits, terme) {
  const resume = $("#resume-recherche");
  if (terme) {
    resume.hidden = false;
    resume.innerHTML = `Résultats pour : <strong>${esc(terme)}</strong>`;
  } else {
    resume.hidden = true;
  }

  const zone = $("#produits");
  if (!produits.length) {
    zone.innerHTML = `<div class="vide">Aucun produit ne correspond à la recherche.</div>`;
    return;
  }

  zone.innerHTML = produits.map((produit) => `
    <article class="carte">
      <span class="pastille">${esc(produit.categorie)}</span>
      <h2>${esc(produit.nom)}</h2>
      <p class="description">${esc(produit.description)}</p>
      <p class="prix">${tnd(produit.prix)}</p>
      <p class="stock">Stock : ${esc(produit.stock)}</p>
      <button type="button" data-id="${esc(produit.id)}">Voir le produit</button>
    </article>
  `).join("");

  zone.querySelectorAll("button[data-id]").forEach((bouton) => {
    bouton.addEventListener("click", () => ouvrirProduit(Number(bouton.dataset.id)));
  });
}

async function ouvrirProduit(id) {
  try {
    const reponse = await fetch(`${API}/produits/${id}`, { headers: { Accept: "application/json" } });
    if (!reponse.ok) throw new Error("Produit introuvable.");
    const produit = await reponse.json();
    etat.produitCourant = produit;
    afficherVue("produit");
    afficherDetail(produit);
  } catch (erreur) {
    afficherVue("catalogue");
    $("#produits").innerHTML = `<div class="error">${esc(erreur.message)}</div>`;
  }
}

function afficherDetail(produit) {
  $("#detail-produit").innerHTML = `
    <span class="pastille">${esc(produit.categorie)}</span>
    <h2>${esc(produit.nom)}</h2>
    <p class="description">${esc(produit.description)}</p>
    <p class="prix">${tnd(produit.prix)}</p>
    <p class="stock">Stock disponible : <strong id="stock-produit">${esc(produit.stock)}</strong></p>
    <form id="form-commande">
      <label for="nom">Nom complet</label>
      <input id="nom" name="nom" required maxlength="120" autocomplete="name">
      <label for="email">E-mail</label>
      <input id="email" name="email" type="email" required maxlength="180" autocomplete="email">
      <label for="quantite">Quantité</label>
      <input id="quantite" name="quantite" type="number" min="1" value="1" required>
      <button type="submit">Confirmer la commande</button>
    </form>
  `;
  $("#form-commande").addEventListener("submit", envoyerCommande);
}

async function envoyerCommande(evenement) {
  evenement.preventDefault();
  const zoneErreur = $("#message-erreur");
  zoneErreur.hidden = true;

  const corps = {
    produitId: etat.produitCourant.id,
    nom: $("#nom").value.trim(),
    email: $("#email").value.trim(),
    quantite: Number($("#quantite").value)
  };

  try {
    const reponse = await fetch(`${API}/commandes`, {
      method: "POST",
      headers: { "Content-Type": "application/json", Accept: "application/json" },
      body: JSON.stringify(corps)
    });
    const donnees = await reponse.json().catch(() => null);

    if (reponse.status === 201 && donnees) {
      afficherConfirmation(donnees);
      return;
    }

    let message = (donnees && donnees.message) || "La commande n'a pas pu être enregistrée.";
    if (donnees && Array.isArray(donnees.details) && donnees.details.length) {
      message += " " + donnees.details.map((d) => d.message).join(" ");
    }
    zoneErreur.textContent = message;
    zoneErreur.hidden = false;
  } catch (erreur) {
    zoneErreur.textContent = "Le serveur est injoignable. Vérifiez que l'API est démarrée.";
    zoneErreur.hidden = false;
  }
}

function afficherConfirmation(commande) {
  afficherVue("confirmation");
  const lignes = (commande.lignes || []).map((ligne) => `
    <tr>
      <td>${esc(ligne.nomProduit)}</td>
      <td>${esc(ligne.quantite)}</td>
      <td>${tnd(ligne.prixUnitaire)}</td>
      <td>${tnd(ligne.sousTotal)}</td>
    </tr>
  `).join("");

  $("#confirmation").innerHTML = `
    <h2>Commande enregistrée</h2>
    <p>Merci <strong>${esc(commande.nomClient)}</strong>, votre commande a été enregistrée.</p>
    <p>Numéro de commande : <strong>#${esc(commande.id)}</strong></p>
    <p>Statut : <span class="badge">${esc(commande.statut)}</span></p>
    <table>
      <thead><tr><th>Produit</th><th>Quantité</th><th>Prix unitaire</th><th>Sous-total</th></tr></thead>
      <tbody>${lignes}</tbody>
    </table>
    <p>Montant total : <strong>${tnd(commande.montantTotal)}</strong></p>
    <p>Le stock a été mis à jour.</p>
    <p style="margin-top:16px;"><button type="button" id="btn-retour">Retour au catalogue</button></p>
  `;
  $("#btn-retour").addEventListener("click", retourCatalogue);
}

function retourCatalogue() {
  $("#q").value = "";
  afficherVue("catalogue");
  chargerProduits();
}

$("#form-recherche").addEventListener("submit", (evenement) => {
  evenement.preventDefault();
  const terme = $("#q").value.trim();
  afficherVue("catalogue");
  chargerProduits(terme);
});

$("#lien-marque").addEventListener("click", (evenement) => {
  evenement.preventDefault();
  retourCatalogue();
});

$("#lien-catalogue").addEventListener("click", (evenement) => {
  evenement.preventDefault();
  retourCatalogue();
});

$("#lien-retour").addEventListener("click", (evenement) => {
  evenement.preventDefault();
  retourCatalogue();
});

afficherVue("catalogue");
chargerProduits();
