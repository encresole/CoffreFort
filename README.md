# CoffreFort

Un coffre-fort numérique en Java : tu envoies tes fichiers sur un serveur, mais ils sont **chiffrés avant de partir**. Le serveur ne voit jamais le contenu et n'a aucune clé pour les lire.

Projet de **Réseaux 3** (L3 Informatique, Université Champollion). Le sujet et le compte rendu sont dans le dossier `docs/`.

## Ce que ça fait

- Création de compte, connexion, déconnexion
- Mot de passe oublié via une question secrète
- Envoi, téléchargement et suppression de fichiers (10 Mo max par fichier, 20 Mo de quota par utilisateur)
- Partage d'un fichier avec un autre utilisateur, sans que le serveur puisse le lire
- Plusieurs clients en même temps (un thread par client côté serveur)
- Interface graphique Swing pour le client et pour le serveur
- Journal du serveur dans `serveur.log`

## Comment c'est protégé

| Quoi | Comment |
|---|---|
| Connexion client ↔ serveur | TLS, avec vérification du certificat du serveur |
| Fichiers | AES-256-GCM, chiffrés côté client. Le nom du fichier est authentifié : un fichier modifié ou renommé sur le serveur est refusé au déchiffrement |
| Partage | RSA-2048 (OAEP) : la clé du fichier est chiffrée avec la clé publique du destinataire |
| Mots de passe | Hachés avec PBKDF2-HMAC-SHA256 (100 000 itérations, sel aléatoire) |
| Force brute | 3 essais ratés, puis compte bloqué 30 secondes |

Un mot de passe doit faire au moins 8 caractères, avec une majuscule, une minuscule, un chiffre et un caractère spécial.

## Prérequis

- Un JDK récent (11 minimum)
- L'option `-encoding UTF-8` est obligatoire avec Java 11 à 17 sous Windows, sinon les accents des messages sont mal lus
- Rien d'autre, pas de dépendance externe

## Lancer le projet

Toutes les commandes se lancent **depuis la racine du projet** (les dossiers `certs/` et `cles/` sont lus en chemin relatif).

**1. Compiler**

```bash
javac -encoding UTF-8 -d bin $(find src -name '*.java')
```

Sous Windows (PowerShell) :

```powershell
javac -encoding UTF-8 -d bin (Get-ChildItem -Recurse src -Filter *.java).FullName
```

**2. Lancer le serveur** (une fenêtre s'ouvre)

```bash
java -cp bin main.Serveur
```

Il écoute sur le port **3000**.

**3. Lancer un ou plusieurs clients** (un terminal par client)

```bash
java -cp bin main.Client
```

Le client se connecte à `localhost`. Il faut donc le lancer sur la même machine que le serveur.

## Utilisation

1. Dans le client, clique sur **Créer un compte**, remplis le nom, le mot de passe (deux fois), une question secrète et sa réponse, puis **Valider la création**.
2. Clique sur **Se connecter** avec tes identifiants.
3. Sur l'écran **Mes fichiers** :
   - **Importer un fichier** : le fichier est chiffré puis envoyé
   - **Télécharger** : sélectionne un ou plusieurs fichiers dans la liste, puis choisis un dossier. Ils sont déchiffrés en local
   - **Supprimer** : retire les fichiers sélectionnés du serveur
   - **Partager** : sélectionne un seul fichier, puis entre le nom de l'utilisateur. Le destinataire reçoit une notification et le fichier apparaît chez lui sous la forme `nom (de ton_pseudo)`
   - **Se déconnecter**
4. Mot de passe oublié ? Sur la page de connexion, clique sur **Mot de passe oublié**, entre ton nom d'utilisateur, réponds à ta question secrète et choisis un nouveau mot de passe.

Pour partager un fichier, le destinataire doit s'être **connecté au moins une fois** (c'est à ce moment qu'il envoie sa clé publique au serveur).

## À savoir

- **Tes clés sont dans `cles/`** (créé à la première connexion, ignoré par git). Il contient ta clé AES et ta paire RSA. Si tu perds ce dossier, tes fichiers déjà envoyés sont **définitivement illisibles**.
- **Le serveur garde tout en mémoire** : comptes, fichiers et clés publiques disparaissent quand il s'arrête.
- Le mot de passe du keystore (`coffrefort`) est écrit dans `Configs.java` : c'est un projet pédagogique, les certificats fournis sont là pour tester, pas pour de la vraie production.
- Les champs ne peuvent pas contenir le caractère `;` (c'est le séparateur du protocole).
- Un seul partage à la fois par client, et pas de fichier vide.

## Tests

Une suite de tests tourne avec un vrai serveur et des clients sans interface :

```bash
java -cp bin main.Test
```

Ferme d'abord tout autre serveur, sinon le port 3000 est déjà pris. Les tests couvrent : inscription, connexion, session, confidentialité, intégrité, clés, isolation entre utilisateurs, limites, transport TLS, quota, partage, hachage, réinitialisation et journal.

## Organisation du code

```
src/
├── main/        Serveur, Client, Test
├── model/       Configs (constantes), ServeurStorage (données en mémoire), Connexion
├── controller/  Authentification, GestionClient (un thread par client), Journal, Erreur
└── view/        Fenêtres Swing (connexion, création de compte, accueil, interface serveur)
certs/           Certificat et keystores TLS
docs/            Sujet, compte rendu, barème, notes sur les threads
bin/             Classes compilées (non versionnées, à générer avec javac)
```

## Protocole

Texte, une commande par ligne, champs séparés par `;`. Chaque message du client commence par l'identifiant de sa connexion.

| Commande | Rôle |
|---|---|
| `SIGNUP`, `LOGIN`, `LOGOUT` | Compte et session |
| `QUESTION`, `RESET` | Mot de passe oublié |
| `PUT`, `GET`, `LIST`, `DELETE` | Gestion des fichiers |
| `PUBKEY`, `GETPUBKEY`, `SHARE` | Partage de fichiers |

Le serveur répond avec `LIST`, `FILE`, `PUBKEY`, `SHARED`, `QUESTION`, ou `ERREUR;message`.
