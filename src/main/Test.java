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
import java.util.Base64;

import javax.crypto.AEADBadTagException;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

import model.Configs;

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

		verifie("création du compte alice", client.demande("SIGNUP;alice;" + MDP_ALICE).equals("SIGNUP;true"));
		verifie("identifiant déjà pris refusé", client.demande("SIGNUP;alice;" + MDP_ALICE).startsWith("ERREUR"));
		verifie("mot de passe trop court refusé", client.demande("SIGNUP;bob;Ab1!").startsWith("ERREUR"));
		verifie("mot de passe sans majuscule refusé", client.demande("SIGNUP;bob;bob2024!x").startsWith("ERREUR"));
		verifie("mot de passe sans chiffre refusé", client.demande("SIGNUP;bob;Bobbobbob!").startsWith("ERREUR"));
		verifie("mot de passe sans caractère spécial refusé", client.demande("SIGNUP;bob;Bob2024xx").startsWith("ERREUR"));
		verifie("création du compte bob", client.demande("SIGNUP;bob;" + MDP_BOB).equals("SIGNUP;true"));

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
}
