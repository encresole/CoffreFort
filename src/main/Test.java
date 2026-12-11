package main;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

import javax.crypto.AEADBadTagException;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

import controller.Authentification;
import model.Configs;
import model.ServeurStorage;

/**
 * Tests obligatoires du sujet.
 * Lance un vrai serveur (sa fenêtre s'ouvre), puis des clients de test sans interface
 * qui parlent au serveur avec le même protocole que le vrai client.
 * Il faut fermer tout autre serveur avant de lancer les tests (port déjà utilisé sinon).
 */
public class Test {

	static int reussis = 0;
	static int echoues = 0;

	static final String MDP_ALICE = "Alice2024!";
	static final String MDP_BOB = "Bob2024!x";

	public static void main(String[] args) throws Exception {
		// Nombre de lignes du journal avant les tests, pour ne regarder que les nouvelles
		int lignesJournalAvant = 0;
		Path journal = Paths.get(Configs.FICHIER_JOURNAL);
		if (Files.exists(journal)) {
			lignesJournalAvant = Files.readAllLines(journal, StandardCharsets.UTF_8).size();
		}

		LanceurServeur lanceur = new LanceurServeur();
		lanceur.start();
		attendreServeur();

		testInscription();
		testConnexion();
		testSession();
		testConfidentialite();
		testIntegrite();
		testCle();
		testIsolation();
		testLimites();
		testTransport();

		// Version 2
		testQuota();
		testPartage();
		testHachage();
		testReinitialisation();
		testEspaceEtUtilisateurs();
		testJournal(lignesJournalAvant);

		System.out.println();
		System.out.println("===== RÉSULTAT : " + reussis + " réussis, " + echoues + " échoués =====");
		System.exit(0);
	}

	// ------------------------------------------------------------------
	// Outils
	// ------------------------------------------------------------------

	// Affiche le résultat d'une vérification et compte les réussites / échecs
	static void verifie(String description, boolean condition) {
		if (condition) {
			reussis++;
			System.out.println("  [OK]    " + description);
		} else {
			echoues++;
			System.out.println("  [ECHEC] " + description);
		}
	}

	static void titre(String nom) {
		System.out.println();
		System.out.println("=== " + nom + " ===");
	}

	// Le serveur tourne dans son propre thread car son constructeur ne se termine jamais
	static class LanceurServeur extends Thread {
		@Override
		public void run() {
			new Serveur();
		}
	}

	// Essaie de se connecter jusqu'à ce que le serveur soit prêt
	static void attendreServeur() throws Exception {
		for (int essai = 0; essai < 50; essai++) {
			try {
				ClientDeTest client = new ClientDeTest();
				client.fermer();
				return;
			} catch (IOException e) {
				Thread.sleep(200);
			}
		}
		throw new Exception("Le serveur n'a pas démarré");
	}

	// Un client sans interface graphique qui envoie les mêmes messages que le vrai client
	static class ClientDeTest {
		Socket socket;
		BufferedReader in;
		PrintWriter out;
		String id;

		ClientDeTest() throws Exception {
			socket = Client.creeSocketTLS("localhost", Configs.PORT);
			socket.setSoTimeout(10000);
			in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
			out = new PrintWriter(socket.getOutputStream(), true);
			String premiereLigne = in.readLine();
			id = premiereLigne.substring(3); // "ID;5" -> "5"
		}

		// Envoie une commande précédée de l'id, comme le vrai client
		void envoie(String commande) {
			out.println(id + ";" + commande);
		}

		String lit() throws IOException {
			return in.readLine();
		}

		// Envoie une commande et renvoie la réponse du serveur
		String demande(String commande) throws IOException {
			envoie(commande);
			return lit();
		}

		void fermer() throws IOException {
			socket.close();
		}
	}

	static final String QUESTION = "Ville de naissance ?";
	static final String REPONSE = "Toulouse";

	// Message d'inscription, avec une question secrète par défaut
	static String inscription(String user, String motDePasse) {
		return "SIGNUP;" + user + ";" + motDePasse + ";" + QUESTION + ";" + REPONSE;
	}

	static SecretKey nouvelleCle() throws Exception {
		KeyGenerator generateur = KeyGenerator.getInstance("AES");
		generateur.init(256);
		return generateur.generateKey();
	}

	// Vérifie si "texte" est présent dans le tableau d'octets "octets"
	static boolean contient(byte[] octets, String texte) {
		String contenu = new String(octets, StandardCharsets.ISO_8859_1);
		String recherche = new String(texte.getBytes(StandardCharsets.UTF_8), StandardCharsets.ISO_8859_1);
		return contenu.contains(recherche);
	}

	// Vérifie qu'un déchiffrement est bien refusé
	static boolean dechiffrementRefuse(byte[] donnees, String nom, SecretKey cle) {
		try {
			Client.dechiffre(donnees, nom, cle);
			return false;
		} catch (AEADBadTagException e) {
			return true;
		} catch (Exception e) {
			return false;
		}
	}

	// ------------------------------------------------------------------
	// Tests
	// ------------------------------------------------------------------

	static void testInscription() throws Exception {
		titre("Inscription");
		ClientDeTest client = new ClientDeTest();

		verifie("création du compte alice", client.demande(inscription("alice", MDP_ALICE)).equals("SIGNUP;true"));
		verifie("identifiant déjà pris refusé", client.demande(inscription("alice", MDP_ALICE)).startsWith("ERREUR"));
		verifie("mot de passe trop court refusé", client.demande(inscription("bob", "Ab1!")).startsWith("ERREUR"));
		verifie("mot de passe sans majuscule refusé", client.demande(inscription("bob", "bob2024!x")).startsWith("ERREUR"));
		verifie("mot de passe sans chiffre refusé", client.demande(inscription("bob", "Bobbobbob!")).startsWith("ERREUR"));
		verifie("mot de passe sans caractère spécial refusé", client.demande(inscription("bob", "Bob2024xx")).startsWith("ERREUR"));
		verifie("création du compte bob", client.demande(inscription("bob", MDP_BOB)).equals("SIGNUP;true"));
		verifie("inscription sans question secrète refusée",
				client.demande("SIGNUP;zoe;" + MDP_ALICE + "; ;" + REPONSE).startsWith("ERREUR"));
		verifie("inscription sans réponse secrète refusée",
				client.demande("SIGNUP;zoe;" + MDP_ALICE + ";" + QUESTION + "; ").startsWith("ERREUR"));
		verifie("inscription à l'ancien format refusée", client.demande("SIGNUP;zoe;" + MDP_ALICE).startsWith("ERREUR"));

		client.fermer();
	}

	static void testConnexion() throws Exception {
		titre("Connexion");
		ClientDeTest client = new ClientDeTest();

		verifie("mauvais mot de passe refusé", client.demande("LOGIN;alice;MauvaisMdp1!").startsWith("ERREUR"));
		verifie("utilisateur inconnu refusé", client.demande("LOGIN;inconnu;" + MDP_ALICE).startsWith("ERREUR"));
		verifie("bon mot de passe accepté", client.demande("LOGIN;alice;" + MDP_ALICE).equals("LOGIN;true"));

		client.fermer();
	}

	static void testSession() throws Exception {
		titre("Session");
		ClientDeTest client = new ClientDeTest();
		String contenu = Base64.getEncoder().encodeToString("bonjour".getBytes());

		verifie("PUT sans session refusé", client.demande("PUT;a.txt;" + contenu).startsWith("ERREUR"));
		verifie("LIST sans session refusé", client.demande("LIST").startsWith("ERREUR"));
		verifie("GET sans session refusé", client.demande("GET;a.txt").startsWith("ERREUR"));
		verifie("DELETE sans session refusé", client.demande("DELETE;a.txt").startsWith("ERREUR"));

		client.demande("LOGIN;alice;" + MDP_ALICE);
		verifie("LIST accepté une fois connecté", client.demande("LIST").startsWith("LIST"));
		client.envoie("LOGOUT");
		verifie("LIST refusé après déconnexion", client.demande("LIST").startsWith("ERREUR"));

		client.fermer();
	}

	static void testConfidentialite() throws Exception {
		titre("Confidentialité");
		ClientDeTest alice = new ClientDeTest();
		alice.demande("LOGIN;alice;" + MDP_ALICE);

		SecretKey cle = nouvelleCle();
		String texteSecret = "Contenu secret d'Alice : code 1234";
		byte[] chiffre = Client.chiffre(texteSecret.getBytes(StandardCharsets.UTF_8), "secret.txt", cle);

		verifie("le fichier chiffré ne contient pas le texte en clair", !contient(chiffre, texteSecret));
		byte[] chiffre2 = Client.chiffre(texteSecret.getBytes(StandardCharsets.UTF_8), "secret.txt", cle);
		verifie("deux chiffrements du même fichier sont différents (IV aléatoire)",
				!Base64.getEncoder().encodeToString(chiffre).equals(Base64.getEncoder().encodeToString(chiffre2)));

		// On envoie le fichier chiffré puis on le récupère : c'est ce que le serveur stocke
		alice.demande("PUT;secret.txt;" + Base64.getEncoder().encodeToString(chiffre));
		String reponse = alice.demande("GET;secret.txt");
		String[] parties = reponse.split(";");
		byte[] stockeSurServeur = Base64.getDecoder().decode(parties[2]);

		verifie("le serveur ne possède que les octets chiffrés", !contient(stockeSurServeur, texteSecret));
		verifie("le serveur renvoie exactement les octets chiffrés envoyés",
				parties[2].equals(Base64.getEncoder().encodeToString(chiffre)));

		byte[] dechiffre = Client.dechiffre(stockeSurServeur, "secret.txt", cle);
		verifie("le client retrouve le fichier d'origine avec sa clé",
				new String(dechiffre, StandardCharsets.UTF_8).equals(texteSecret));

		alice.fermer();
	}

	static void testIntegrite() throws Exception {
		titre("Intégrité");
		SecretKey cle = nouvelleCle();
		byte[] chiffre = Client.chiffre("Fichier important".getBytes(StandardCharsets.UTF_8), "doc.txt", cle);

		// On modifie un octet au milieu des données chiffrées
		byte[] altere = chiffre.clone();
		altere[altere.length / 2] = (byte) (altere[altere.length / 2] ^ 1);
		verifie("un octet modifié : déchiffrement refusé", dechiffrementRefuse(altere, "doc.txt", cle));

		// On modifie le dernier octet (le tag d'authentification)
		byte[] tagAltere = chiffre.clone();
		tagAltere[tagAltere.length - 1] = (byte) (tagAltere[tagAltere.length - 1] ^ 1);
		verifie("tag modifié : déchiffrement refusé", dechiffrementRefuse(tagAltere, "doc.txt", cle));

		// On modifie le premier octet (l'IV)
		byte[] ivAltere = chiffre.clone();
		ivAltere[0] = (byte) (ivAltere[0] ^ 1);
		verifie("IV modifié : déchiffrement refusé", dechiffrementRefuse(ivAltere, "doc.txt", cle));

		verifie("fichier renommé : déchiffrement refusé", dechiffrementRefuse(chiffre, "autre.txt", cle));
		verifie("mauvaise clé : déchiffrement refusé", dechiffrementRefuse(chiffre, "doc.txt", nouvelleCle()));

		byte[] tropCourt = new byte[5];
		verifie("données trop courtes : déchiffrement refusé", dechiffrementRefuse(tropCourt, "doc.txt", cle));
	}

	static void testCle() throws Exception {
		titre("Clé AES du client");
		String utilisateurTest = "test-cle-" + System.currentTimeMillis();
		String nomFichier = Base64.getUrlEncoder().withoutPadding()
				.encodeToString(utilisateurTest.getBytes(StandardCharsets.UTF_8)) + ".key";
		Path fichierCle = Paths.get(Configs.DOSSIER_CLES, nomFichier);

		SecretKey premiere = Client.chargeCle(utilisateurTest);
		verifie("la clé est enregistrée sur le poste client", Files.exists(fichierCle));
		verifie("la clé fait 256 bits", premiere.getEncoded().length == 32);

		SecretKey seconde = Client.chargeCle(utilisateurTest);
		verifie("la même clé est relue à la connexion suivante",
				Base64.getEncoder().encodeToString(premiere.getEncoded())
						.equals(Base64.getEncoder().encodeToString(seconde.getEncoded())));

		SecretKey autre = Client.chargeCle(utilisateurTest + "-autre");
		verifie("deux utilisateurs ont des clés différentes",
				!Base64.getEncoder().encodeToString(premiere.getEncoded())
						.equals(Base64.getEncoder().encodeToString(autre.getEncoded())));

		// Nettoyage des clés de test
		Files.deleteIfExists(fichierCle);
		String nomAutre = Base64.getUrlEncoder().withoutPadding()
				.encodeToString((utilisateurTest + "-autre").getBytes(StandardCharsets.UTF_8)) + ".key";
		Files.deleteIfExists(Paths.get(Configs.DOSSIER_CLES, nomAutre));
	}

	static void testIsolation() throws Exception {
		titre("Isolation");
		ClientDeTest alice = new ClientDeTest();
		ClientDeTest bob = new ClientDeTest();
		alice.demande("LOGIN;alice;" + MDP_ALICE);
		bob.demande("LOGIN;bob;" + MDP_BOB);

		String contenu = Base64.getEncoder().encodeToString("fichier d'alice".getBytes());
		alice.demande("PUT;alice.txt;" + contenu);

		verifie("Bob ne voit pas le fichier d'Alice dans sa liste", !bob.demande("LIST").contains("alice.txt"));
		verifie("Bob ne peut pas télécharger le fichier d'Alice", bob.demande("GET;alice.txt").startsWith("ERREUR"));
		bob.demande("DELETE;alice.txt");
		verifie("Bob ne peut pas supprimer le fichier d'Alice", alice.demande("LIST").contains("alice.txt"));

		// Bob essaie de se faire passer pour Alice en utilisant l'id de sa connexion :
		// le serveur doit ignorer le message, donc la prochaine réponse est celle de la vraie demande de Bob
		bob.out.println(alice.id + ";LIST");
		String reponse = bob.demande("LIST");
		verifie("Bob ne peut pas utiliser l'id de connexion d'Alice", !reponse.contains("alice.txt"));

		alice.fermer();
		bob.fermer();
	}

	static void testLimites() throws Exception {
		titre("Limites");
		ClientDeTest client = new ClientDeTest();
		client.demande("LOGIN;alice;" + MDP_ALICE);

		byte[] tropGros = new byte[Configs.TAILLE_MAX + 1];
		String contenuTropGros = Base64.getEncoder().encodeToString(tropGros);
		verifie("fichier trop volumineux rejeté",
				client.demande("PUT;gros.bin;" + contenuTropGros).equals("ERREUR;Fichier trop volumineux"));

		StringBuilder trameTropLongue = new StringBuilder();
		for (int i = 0; i < Configs.TAILLE_MAX_TRAME + 100; i++) {
			trameTropLongue.append('A');
		}
		verifie("trame trop volumineuse rejetée",
				client.demande(trameTropLongue.toString()).startsWith("ERREUR;Message trop volumineux"));
		verifie("la connexion fonctionne encore après une trame rejetée", client.demande("LIST").startsWith("LIST"));

		verifie("contenu Base64 invalide rejeté", client.demande("PUT;x.txt;@@pas du base64@@").startsWith("ERREUR"));

		client.fermer();
	}

	static void testTransport() throws Exception {
		titre("Transport");

		SSLSocket socket = (SSLSocket) Client.creeSocketTLS("localhost", Configs.PORT);
		String protocole = socket.getSession().getProtocol();
		verifie("connexion chiffrée en TLS (" + protocole + ")", protocole.startsWith("TLS"));
		socket.close();

		// Un client qui n'a pas le certificat du serveur dans son truststore doit être refusé
		boolean refuse = false;
		try {
			SSLSocket sansCertificat = (SSLSocket) SSLSocketFactory.getDefault().createSocket("localhost", Configs.PORT);
			sansCertificat.startHandshake();
			sansCertificat.close();
		} catch (SSLException e) {
			refuse = true;
		}
		verifie("certificat vérifié : serveur non reconnu refusé", refuse);

		// Un client qui envoie son mot de passe en clair (sans TLS) n'est pas compris par le serveur
		Socket enClair = new Socket("localhost", Configs.PORT);
		enClair.setSoTimeout(3000);
		PrintWriter out = new PrintWriter(enClair.getOutputStream(), true);
		BufferedReader in = new BufferedReader(new InputStreamReader(enClair.getInputStream()));
		out.println("1;LOGIN;alice;" + MDP_ALICE);
		String reponse = null;
		try {
			reponse = in.readLine();
		} catch (IOException e) {
			reponse = null;
		}
		boolean ignore = reponse == null || !reponse.startsWith("LOGIN");
		verifie("connexion sans TLS : le mot de passe en clair n'est pas accepté", ignore);
		enClair.close();
	}

	// ------------------------------------------------------------------
	// Tests de la version 2
	// ------------------------------------------------------------------

	// Contenu Base64 d'un fichier de "taille" octets
	static String fichierDeTaille(int taille) {
		return Base64.getEncoder().encodeToString(new byte[taille]);
	}

	static void testQuota() throws Exception {
		titre("Quota (" + Configs.QUOTA / (1024 * 1024) + " Mo par utilisateur)");
		int huitMo = 8 * 1024 * 1024;
		ClientDeTest dave = new ClientDeTest();
		dave.demande(inscription("dave", "Dave2024!x"));
		dave.demande("LOGIN;dave;Dave2024!x");

		verifie("1er fichier de 8 Mo accepté (8 Mo utilisés)", dave.demande("PUT;a.bin;" + fichierDeTaille(huitMo)).startsWith("LIST"));
		verifie("2e fichier de 8 Mo accepté (16 Mo utilisés)", dave.demande("PUT;b.bin;" + fichierDeTaille(huitMo)).startsWith("LIST"));
		String reponse = dave.demande("PUT;c.bin;" + fichierDeTaille(huitMo));
		verifie("3e fichier de 8 Mo refusé (24 Mo > quota)", reponse.startsWith("ERREUR;Quota dépassé"));
		verifie("le fichier refusé n'a pas été ajouté", !dave.demande("LIST").contains("c.bin"));

		verifie("remplacer a.bin par 1 Mo est accepté (9 Mo utilisés)", dave.demande("PUT;a.bin;" + fichierDeTaille(1024 * 1024)).startsWith("LIST"));
		verifie("le 3e fichier passe maintenant (17 Mo utilisés)", dave.demande("PUT;c.bin;" + fichierDeTaille(huitMo)).startsWith("LIST"));
		dave.demande("DELETE;b.bin");
		verifie("après suppression, la place est libérée", dave.demande("PUT;d.bin;" + fichierDeTaille(huitMo)).startsWith("LIST"));

		// Un partage vers dave (qui a 17 Mo) d'un fichier de 4 Mo dépasse son quota
		ClientDeTest alice = new ClientDeTest();
		alice.demande("LOGIN;alice;" + MDP_ALICE);
		String cle = Base64.getEncoder().encodeToString(new byte[256]);
		reponse = alice.demande("SHARE;dave;gros.bin;" + cle + ";" + fichierDeTaille(4 * 1024 * 1024));
		verifie("partage refusé si le quota du destinataire est dépassé", reponse.startsWith("ERREUR;Partage refusé"));
		verifie("le partage refusé n'apparaît pas chez le destinataire", !dave.demande("LIST").contains("gros.bin"));

		alice.fermer();
		dave.fermer();
	}

	/**
	 * Commandes utilisées par l'interface : QUOTA (anneau de l'espace utilisé)
	 * et USERS (suggestions d'utilisateurs pendant la frappe).
	 * @throws Exception si la communication avec le serveur échoue
	 */
	static void testEspaceEtUtilisateurs() throws Exception {
		titre("Espace utilisé et recherche d'utilisateurs");
		ClientDeTest anonyme = new ClientDeTest();
		verifie("QUOTA sans session refusé", anonyme.demande("QUOTA").startsWith("ERREUR"));
		verifie("USERS sans session refusé", anonyme.demande("USERS;al").startsWith("ERREUR"));
		anonyme.fermer();

		ClientDeTest alice = new ClientDeTest();
		alice.demande("LOGIN;alice;" + MDP_ALICE);
		String[] quota = alice.demande("QUOTA").split(";");
		verifie("QUOTA renvoie l'espace utilisé et le maximum",
				quota.length == 3 && quota[0].equals("QUOTA") && Long.parseLong(quota[2]) == Configs.QUOTA);
		long avant = Long.parseLong(quota[1]);
		alice.demande("PUT;quota.bin;" + fichierDeTaille(100000));
		long apres = Long.parseLong(alice.demande("QUOTA").split(";")[1]);
		verifie("QUOTA augmente après un envoi", apres > avant);
		alice.demande("DELETE;quota.bin");

		String reponse = alice.demande("USERS;B");
		verifie("USERS propose bob pour « B » (majuscules ignorées)", reponse.startsWith("USERS;b;") && reponse.contains(";bob"));
		verifie("USERS ne propose pas l'utilisateur lui-même", !alice.demande("USERS;ali").contains(";alice"));
		verifie("USERS ne propose rien pour un nom inconnu", alice.demande("USERS;zzzz").equals("USERS;zzzz"));
		verifie("USERS ne propose rien pour une recherche vide", alice.demande("USERS;").equals("USERS;"));
		// « olivia » commence par « o », alors que bob et carol ne font que le contenir : elle passe en premier
		ClientDeTest olivia = new ClientDeTest();
		olivia.demande(inscription("olivia", "Olivia2024!"));
		olivia.fermer();
		String[] noms = alice.demande("USERS;o").split(";");
		verifie("USERS propose d'abord les noms qui commencent par la recherche", noms.length > 3 && noms[2].equals("olivia"));
		verifie("USERS propose aussi les noms qui contiennent la recherche", alice.demande("USERS;o").contains(";bob"));
		verifie("USERS limite le nombre de suggestions", noms.length - 2 <= Configs.SUGGESTIONS_MAX);
		alice.fermer();
	}

	static void testPartage() throws Exception {
		titre("Partage via le serveur");
		ClientDeTest alice = new ClientDeTest();
		ClientDeTest bob = new ClientDeTest();
		ClientDeTest carol = new ClientDeTest();
		carol.demande(inscription("carol", "Carol2024!"));
		alice.demande("LOGIN;alice;" + MDP_ALICE);
		bob.demande("LOGIN;bob;" + MDP_BOB);
		carol.demande("LOGIN;carol;Carol2024!");

		// Chaque client a sa paire RSA et donne sa clé publique au serveur (comme le vrai client)
		KeyPairGenerator generateurRSA = KeyPairGenerator.getInstance("RSA");
		generateurRSA.initialize(2048);
		KeyPair paireAlice = generateurRSA.generateKeyPair();
		KeyPair paireBob = generateurRSA.generateKeyPair();
		alice.envoie("PUBKEY;" + Base64.getEncoder().encodeToString(paireAlice.getPublic().getEncoded()));
		bob.envoie("PUBKEY;" + Base64.getEncoder().encodeToString(paireBob.getPublic().getEncoded()));
		// Le serveur traite les messages dans l'ordre : quand la réponse au LIST arrive, les clés sont enregistrées
		alice.demande("LIST");
		bob.demande("LIST");

		verifie("partage vers un utilisateur inconnu refusé", alice.demande("GETPUBKEY;inconnu").startsWith("ERREUR"));
		verifie("partage avec soi-même refusé", alice.demande("GETPUBKEY;alice").startsWith("ERREUR"));
		verifie("partage vers un utilisateur sans clé publique refusé", alice.demande("GETPUBKEY;carol").startsWith("ERREUR"));

		// Alice dépose un fichier chiffré avec sa propre clé AES
		SecretKey cleAlice = nouvelleCle();
		String texte = "Compte rendu partagé par Alice";
		byte[] chiffreAlice = Client.chiffre(texte.getBytes(StandardCharsets.UTF_8), "cr.txt", cleAlice);
		alice.demande("PUT;cr.txt;" + Base64.getEncoder().encodeToString(chiffreAlice));

		// Étape 1 : Alice demande au serveur la clé publique de Bob
		String reponse = alice.demande("GETPUBKEY;bob");
		verifie("le serveur donne la clé publique de Bob", reponse.startsWith("PUBKEY;bob;"));
		byte[] octetsCleBob = Base64.getDecoder().decode(reponse.split(";")[2]);
		PublicKey clePubliqueBob = KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(octetsCleBob));

		// Étape 2 : Alice récupère son fichier et le déchiffre
		String[] fichierAlice = alice.demande("GET;cr.txt").split(";");
		byte[] clair = Client.dechiffre(Base64.getDecoder().decode(fichierAlice[2]), "cr.txt", cleAlice);

		// Étape 3 : nouvelle clé AES pour le partage, chiffrée avec la clé publique de Bob
		SecretKey clePartage = nouvelleCle();
		String nomPartage = Configs.nomFichierPartage("cr.txt", "alice");
		byte[] chiffrePartage = Client.chiffre(clair, nomPartage, clePartage);
		String cleChiffree = Client.chiffreCle(clePartage, clePubliqueBob);
		reponse = alice.demande("SHARE;bob;cr.txt;" + cleChiffree + ";" + Base64.getEncoder().encodeToString(chiffrePartage));
		verifie("le serveur accepte le partage", reponse.equals("SHARE;true"));

		// Le serveur relaie le partage à Bob, qui est connecté
		verifie("Bob est prévenu par le serveur", bob.lit().equals("SHARED;alice;" + nomPartage));
		verifie("la liste de Bob est mise à jour", bob.lit().contains(nomPartage));

		// Bob télécharge le fichier partagé : il reçoit le contenu et la clé chiffrée pour lui
		String[] fichierBob = bob.demande("GET;" + nomPartage).split(";");
		verifie("Bob reçoit le fichier avec sa clé chiffrée", fichierBob.length == 4);
		byte[] recuParBob = Base64.getDecoder().decode(fichierBob[2]);
		verifie("le serveur ne possède que les octets chiffrés du partage", !contient(recuParBob, texte));
		SecretKey cleRetrouvee = Client.dechiffreCle(fichierBob[3], paireBob.getPrivate());
		byte[] lu = Client.dechiffre(recuParBob, nomPartage, cleRetrouvee);
		verifie("Bob déchiffre le fichier avec sa clé privée", new String(lu, StandardCharsets.UTF_8).equals(texte));

		boolean refuse = false;
		try {
			Client.dechiffreCle(fichierBob[3], paireAlice.getPrivate());
		} catch (GeneralSecurityException e) {
			refuse = true;
		}
		verifie("une autre clé privée ne peut pas ouvrir la clé du partage", refuse);
		verifie("Carol ne voit pas le fichier partagé à Bob", carol.demande("GET;" + nomPartage).startsWith("ERREUR"));
		verifie("le fichier d'Alice est toujours chez Alice", alice.demande("LIST").contains("cr.txt"));

		alice.fermer();
		bob.fermer();
		carol.fermer();
	}

	static void testHachage() throws Exception {
		titre("Hachage des mots de passe");
		// Test direct des classes du serveur, sans passer par le réseau
		ServeurStorage stockage = new ServeurStorage();
		Authentification auth = new Authentification(stockage);
		auth.addUser("hugo", MDP_ALICE, QUESTION, REPONSE);
		auth.addUser("ines", MDP_ALICE, QUESTION, REPONSE);

		String stockeHugo = stockage.getPassword("hugo");
		verifie("le mot de passe n'est pas stocké en clair", !stockeHugo.contains(MDP_ALICE));
		verifie("le serveur stocke un sel et un hash (sel:hash)", stockeHugo.split(":").length == 2);
		verifie("même mot de passe, hash différent grâce au sel", !stockeHugo.equals(stockage.getPassword("ines")));
		verifie("la réponse secrète n'est pas stockée en clair",
				!stockage.getReponse("hugo").toLowerCase().contains(REPONSE.toLowerCase()));
		verifie("le bon mot de passe est reconnu", auth.ok("hugo", MDP_ALICE));
		verifie("un mauvais mot de passe est refusé", !auth.ok("hugo", "Mauvais2024!"));
	}

	static void testReinitialisation() throws Exception {
		titre("Réinitialisation du mot de passe");
		ClientDeTest client = new ClientDeTest();
		client.demande(inscription("eve", "Eve2024!old"));

		verifie("utilisateur inconnu refusé", client.demande("QUESTION;inconnu").startsWith("ERREUR"));
		verifie("le serveur renvoie la question secrète", client.demande("QUESTION;eve").equals("QUESTION;eve;" + QUESTION));
		verifie("mauvaise réponse refusée", client.demande("RESET;eve;Paris;Eve2025!new").startsWith("ERREUR;Mauvaise réponse"));
		verifie("bonne réponse mais nouveau mot de passe faible refusé",
				client.demande("RESET;eve;toulouse;faible").startsWith("ERREUR;Mot de passe trop faible"));
		verifie("bonne réponse (majuscules et espaces ignorés) : mot de passe changé",
				client.demande("RESET;eve; TOULOUSE ;Eve2025!new").equals("RESET;true"));
		verifie("l'ancien mot de passe ne marche plus", client.demande("LOGIN;eve;Eve2024!old").startsWith("ERREUR"));
		verifie("le nouveau mot de passe marche", client.demande("LOGIN;eve;Eve2025!new").equals("LOGIN;true"));
		client.envoie("LOGOUT");

		// Les mauvaises réponses comptent dans la limitation des tentatives
		client.demande(inscription("fred", "Fred2024!x"));
		client.demande("RESET;fred;Lyon;Fred2025!new");
		client.demande("RESET;fred;Nice;Fred2025!new");
		verifie("3e mauvaise réponse : compte bloqué",
				client.demande("RESET;fred;Brest;Fred2025!new").contains("Compte bloqué"));
		verifie("compte bloqué : même la bonne réponse est refusée",
				client.demande("RESET;fred;Toulouse;Fred2025!new").startsWith("ERREUR;Trop de tentatives"));
		verifie("compte bloqué : la connexion est refusée aussi",
				client.demande("LOGIN;fred;Fred2024!x").startsWith("ERREUR;Trop de tentatives"));

		client.fermer();
	}

	static void testJournal(int lignesAvant) throws Exception {
		titre("Journal");
		Path chemin = Paths.get(Configs.FICHIER_JOURNAL);
		verifie("le fichier " + Configs.FICHIER_JOURNAL + " existe", Files.exists(chemin));

		java.util.List<String> toutes = Files.readAllLines(chemin, StandardCharsets.UTF_8);
		verifie("les anciennes lignes sont conservées (ajout en fin de fichier)", toutes.size() > lignesAvant);
		String nouvelles = "";
		for (int i = lignesAvant; i < toutes.size(); i++) {
			nouvelles = nouvelles + toutes.get(i) + "\n";
		}

		verifie("chaque ligne est horodatée",
				toutes.get(toutes.size() - 1).matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2} \\| .*"));
		verifie("démarrage du serveur journalisé", nouvelles.contains("Serveur démarré"));
		verifie("connexions journalisées", nouvelles.contains("connexion réussie (alice)"));
		verifie("échecs de connexion journalisés", nouvelles.contains("connexion échouée (alice)"));
		verifie("actions journalisées (PUT, GET, DELETE)",
				nouvelles.contains(": PUT ") && nouvelles.contains(": GET ") && nouvelles.contains(": DELETE "));
		verifie("dépassements de quota journalisés", nouvelles.contains("quota dépassé"));
		verifie("partages journalisés", nouvelles.contains("alice : partage de cr.txt vers bob"));
		verifie("erreurs journalisées (trame trop volumineuse)", nouvelles.contains("trame trop volumineuse"));
		verifie("aucun mot de passe dans le journal",
				!nouvelles.contains(MDP_ALICE) && !nouvelles.contains(MDP_BOB) && !nouvelles.contains("Carol2024!"));
		verifie("aucun contenu de fichier dans le journal",
				!nouvelles.contains("Compte rendu partagé") && !nouvelles.contains("Contenu secret"));
		verifie("réinitialisations journalisées", nouvelles.contains("mot de passe réinitialisé (eve)"));
		verifie("aucune réponse secrète ni nouveau mot de passe dans le journal",
				!nouvelles.toLowerCase().contains(REPONSE.toLowerCase()) && !nouvelles.contains("Eve2025!new"));
	}
}
