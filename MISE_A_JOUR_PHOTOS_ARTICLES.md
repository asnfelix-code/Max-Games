# MAX GAMES — photos et détails des articles

## 1. Supabase

Dans le projet **Max Games**, ouvre SQL Editor → New query. Colle le contenu de `supabase/08_PHOTOS_DETAILS_ARTICLES.sql`, puis clique Run.

Exécute uniquement ce nouveau script si les migrations 01 à 07 sont déjà installées. Ne réexécute pas les anciens scripts. AUTO ORYX reste dans son projet actuel.

Cette migration conserve les articles, prix, quantités, ventes et commandes. Elle ajoute les caractéristiques des articles et remplace les fonctions de lecture/enregistrement correspondantes. Les articles non publiés restent privés.

## 2. GitHub

Dans `asnfelix-code/Max-Games`, remplace à la racine ces trois fichiers par ceux du dossier `web/` :

- `index.html`
- `max-games-app.js`
- `max-games-style.css`

Conserve les autres fichiers et images. Valide avec Commit changes puis attends la réussite du déploiement GitHub Pages. Actualise MAX GAMES dans le navigateur ou avec le bouton d’actualisation de l’APK. Le même APK est compatible : aucune réinstallation nécessaire.

## 3. Ajouter une photo et les détails

1. Ouvre **Boutique & ventes** puis **Plus de détails** sur l’article.
2. Clique **Photo & détails**.
3. Clique **Choisir une photo** et sélectionne une image JPG, PNG ou WebP depuis le téléphone ou l’ordinateur.
4. Attends la compression automatique. La taille obtenue s’affiche avant l’enregistrement.
5. Renseigne la description, marque, modèle / référence, état, caractéristiques, accessoires inclus et garantie / conditions.
6. Clique **Enregistrer la fiche**.

Une photo principale est prévue par article. Tu peux la remplacer ou la retirer. Pour un nouvel article, crée-le d’abord avec Ajouter un article, puis ouvre sa fiche. Dans Stocks & articles, le lien Photo & détails permet également d’ouvrir la fiche.

La photo est convertie en JPEG, redimensionnée à 1 600 pixels maximum sur le plus grand côté et compressée sous **2 Mo (2 000 000 octets)**. La taille limite est également vérifiée côté base de données. Les images avec transparence reçoivent un fond blanc. L’original peut faire jusqu’à 25 Mio et 50 mégapixels ; les autres formats, notamment HEIC, doivent être convertis en JPG ou PNG avant import.

La description accepte 2 000 caractères et chaque rubrique de détails 500 caractères. Les champs vides ne sont pas affichés aux clients.

## 4. Visibilité et accès

Le propriétaire et les administrateurs peuvent modifier la photo et les détails. Les gérants peuvent consulter les fiches dans la gestion. La gestion des accès utilisateurs reste exclusivement réservée au propriétaire.

Enregistrer une fiche ne publie pas automatiquement un article. Pour le rendre visible aux clients, utilise la rubrique **Boutique publique** et sa publication existante. Les photos et détails d’un article déjà publié sont visibles dans la boutique, via **Plus de détails**.

La modification de la fiche ne change ni le prix ni la quantité en stock. Si la fiche a été modifiée simultanément ailleurs, recharge-la avant de refaire l’enregistrement.

## Contrôles effectués

Compilation et vérification TypeScript réussies ; 43 contrôles PostgreSQL réussis. Sur le navigateur de contrôle au format mobile, une image de 12,6 Mo a été compressée à 735 Ko, enregistrée sur données simulées puis affichée avec ses caractéristiques dans la boutique publique.

Aucune modification n’a été appliquée à ton Supabase ou à ton dépôt GitHub par l’assistant. Les deux étapes d’installation ci-dessus restent à effectuer. Aucun nouveau test sur téléphone physique ou compilation APK n’a été effectué pour cette mise à jour.
