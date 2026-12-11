# CoffreFort

Un coffre-fort numérique en Java : tu envoies tes fichiers sur un serveur, mais ils sont **chiffrés avant de partir**. Le serveur ne voit jamais le contenu et n'a aucune clé pour les lire.

Projet de **Réseaux 3** (L3 Informatique, Université Champollion). Le sujet et le compte rendu PDF sont dans le dossier `docs/`. Un résumé du projet (demandes du sujet, choix techniques, tests, utilisation de l'IA) est dans `compte_rendu.txt`, à la racine.

La version sans IA est disponible ici : https://github.com/encresole/CoffreFort/releases/tag/v2

## Ce que ça fait

- Création de compte, connexion, déconnexion
- Mot de passe oublié via une question secrète
- Envoi, téléchargement et suppression de fichiers (10 Mo max par fichier, 20 Mo de quota par utilisateur)
- Partage d'un fichier avec un autre utilisateur, sans que le serveur puisse le lire
- Plusieurs clients en même temps (un thread par client côté serveur)
- Interface graphique Swing pour le client et pour le serveur (panneaux de verre dépoli, fond animé, animations)
- Recherche d'utilisateurs pendant la frappe pour choisir à qui partager
- Photos masquées, cachées derrière un code
- Page profil : photo, couleur d'accent, fond animé, animations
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

1. Dans le client, clique sur **Créer un compte**, remplis le nom, le mot de passe (deux fois), une question secrète et sa réponse, puis **Créer mon coffre**.
2. Clique sur **Se connecter** avec tes identifiants.
3. La barre latérale donne accès aux pages :
   - **Accueil** : espace utilisé (anneau), activité récente, chiffres clés, fichiers récents
   - **Mes fichiers** : **Importer** (ou glisse des fichiers dans la fenêtre). Clique sur des fichiers pour les sélectionner, puis utilise la barre du bas : **Télécharger** (déchiffrés en local), **Partager**, **Masquer**, **Supprimer**. Un double-clic sur une image l'ouvre en aperçu
   - **Partagés avec moi** : les fichiers reçus, sous la forme `nom (de son_pseudo)`
   - **Photos masquées** : des photos qui n'apparaissent pas dans tes fichiers, derrière un code choisi à la première ouverture (gardé haché dans `cles/`)
   - **Profil et apparence** : photo de profil, couleur d'accent, fond animé et animations
4. **Partager** : choisis le fichier, puis commence à taper le nom du destinataire, les utilisateurs existants sont proposés. Le destinataire reçoit une notification.
5. **Ctrl+K** ouvre une recherche rapide : pages, fichiers, actions et utilisateurs.
6. Mot de passe oublié ? Sur la page de connexion, clique sur **Mot de passe oublié**, entre ton nom d'utilisateur, réponds à ta question secrète et choisis un nouveau mot de passe.

Pour partager un fichier, le destinataire doit s'être **connecté au moins une fois** (c'est à ce moment qu'il envoie sa clé publique au serveur).

## À savoir

- **Tes clés sont dans `cles/`** (créé à la première connexion, ignoré par git). Il contient ta clé AES et ta paire RSA. Si tu perds ce dossier, tes fichiers déjà envoyés sont **définitivement illisibles**.
- **Le serveur garde tout en mémoire** : comptes, fichiers et clés publiques disparaissent quand il s'arrête.
- Le mot de passe du keystore (`coffrefort`) est écrit dans `Configs.java` : c'est un projet pédagogique, les certificats fournis sont là pour tester, pas pour de la vraie production.
- Les champs ne peuvent pas contenir le caractère `;` (c'est le séparateur du protocole).
- Un seul partage à la fois par client, et pas de fichier vide.
- Une photo masquée est rangée sous le nom `.masque/nom` : elle est chiffrée comme les autres, mais le serveur voit ce préfixe. Le code protège l'affichage sur ton poste, pas le fichier sur le serveur.
- La recherche d'utilisateurs (`USERS`) permet de deviner les noms des comptes existants. C'est un compromis accepté pour le projet : il faut être connecté, une recherche vide ne renvoie rien et il y a au plus 6 suggestions.
- La fenêtre est opaque : l'effet « verre dépoli » floute le fond animé de l'application, pas le bureau.

## Tests

Une suite de tests tourne avec un vrai serveur et des clients sans interface :

```bash
java -cp bin main.Test
```

Ferme d'abord tout autre serveur, sinon le port 3000 est déjà pris. Les tests couvrent : inscription, connexion, session, confidentialité, intégrité, clés, isolation entre utilisateurs, limites, transport TLS, quota, partage, hachage, réinitialisation, espace utilisé et recherche d'utilisateurs, et journal.

## Organisation du code

```
src/
├── main/        Serveur, Client, Test
├── model/       Configs (constantes), ServeurStorage (données en mémoire), Connexion, Reglages et CodeSecret (côté client)
├── controller/  Authentification, GestionClient (un thread par client), Journal, Erreur
├── view/        Pages Swing (bienvenue, connexion, création de compte, espace, accueil, fichiers, photos, profil, partage, interface serveur)
│   └── composants/  Éléments réutilisables : verre, boutons, champs, anneau, animations, notifications...
certs/           Certificat et keystores TLS
compte_rendu.txt Résumé du projet et utilisation de l'IA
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
| `QUOTA` | Espace utilisé : le serveur répond `QUOTA;utilisé;maximum` (en octets) |
| `USERS;début` | Suggestions d'utilisateurs : le serveur répond `USERS;début;nom1;nom2;...` |

Le serveur répond avec `LIST`, `FILE`, `PUBKEY`, `SHARED`, `QUESTION`, `QUOTA`, `USERS`, ou `ERREUR;message`.
