package main;
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManagerFactory;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;

import controller.Erreur;
import model.Configs;
import view.ViewManager;

/**
 * Client du coffre-fort : se connecte au serveur en TLS, affiche l'interface graphique
 * et chiffre les fichiers avant de les envoyer.
 * <p>
 * Chaque utilisateur a sur son poste (dossier {@link Configs#DOSSIER_CLES}) :
 * <ul>
 * <li>une clé AES-256 qui chiffre ses fichiers (AES-GCM : confidentialité et intégrité) ;</li>
 * <li>une paire de clés RSA-2048 qui sert à recevoir des fichiers partagés.</li>
 * </ul>
 * Le serveur ne reçoit que des fichiers chiffrés et ne connaît aucune de ces clés privées.
 */
public class Client implements WindowListener {
	private static final String ALGO_CHIFFREMENT = "AES/GCM/NoPadding";
	private static final int TAILLE_CLE_BITS = 256;
	private static final int TAILLE_IV = 12;
	private static final int TAILLE_TAG = 16;
	private static final String ALGO_RSA = "RSA/ECB/OAEPWithSHA-256AndMGF1Padding";
	private static final int TAILLE_RSA_BITS = 2048;

	Socket client;
	BufferedReader in;
	PrintWriter out;

	Integer id;
	ViewManager ui;
	File dossier;

	private String utilisateur;
	private SecretKey cle;
	private PrivateKey clePrivee;
	private static final SecureRandom aleatoire = new SecureRandom();

	// Partage en cours (un seul à la fois) : null quand il n'y a pas de partage
	private String partageNom;
	private String partageDestinataire;
	private PublicKey partageClePublique;

	// Ces tables sont lues par le thread de lecture et remplies par l'interface : on prend
	// donc des versions « concurrentes », sûres quand plusieurs threads les utilisent.
	// Fichiers à masquer ou à rendre visibles : ancien nom -> nouveau nom
	private final Map<String, String> deplacements = new ConcurrentHashMap<String, String>();
	// Après l'envoi du nouveau fichier, l'ancien sera supprimé : nouveau nom -> ancien nom
	private final Map<String, String> suppressionsApresEnvoi = new ConcurrentHashMap<String, String>();
	// Fichiers demandés pour un aperçu (affichés dans l'interface, pas enregistrés sur le disque)
	private final Set<String> apercus = ConcurrentHashMap.newKeySet();
	// Fichiers en cours d'envoi, pour prévenir l'utilisateur quand ils sont arrivés
	private final Set<String> envois = ConcurrentHashMap.newKeySet();

	/**
	 * Ouvre la connexion TLS, affiche la fenêtre puis lit les messages du serveur.
	 * La fenêtre est créée dans le thread de Swing ; ce thread-ci lit ensuite les messages.
	 */
	public Client() {
		try {
			client = creeSocketTLS("localhost", Configs.PORT);
			in = new BufferedReader(new InputStreamReader(client.getInputStream()));
			out = new PrintWriter(client.getOutputStream(), true);
			SwingUtilities.invokeAndWait(() -> ui = new ViewManager(this));
			this.boucleDeLecture();
		} catch (UnknownHostException e) {
			new Erreur("[Client Hôte inconnu");
		} catch (SSLException e) {
			new Erreur("[Client] Certificat du serveur refusé : connexion annulée");
		} catch (IOException e) {
			new Erreur("[Client] Erreur de connexion");
		} catch (GeneralSecurityException e) {
			new Erreur("[Client] Impossible de charger le truststore : " + e.getMessage());
		} catch (InterruptedException | java.lang.reflect.InvocationTargetException e) {
			new Erreur("[Client] Impossible d'ouvrir la fenêtre : " + e.getMessage());
		}
	}

	/**
	 * Ouvre une connexion TLS vers le serveur. Le certificat du serveur doit être dans
	 * le truststore du client et correspondre au nom d'hôte, sinon la connexion est refusée
	 * avant tout envoi de mot de passe.
	 * @param hote le nom du serveur
	 * @param port le port du serveur
	 * @return la socket TLS, poignée de main déjà faite
	 * @throws IOException si la connexion échoue (dont certificat refusé)
	 * @throws GeneralSecurityException si le truststore ne peut pas être chargé
	 */
	static Socket creeSocketTLS(String hote, int port) throws IOException, GeneralSecurityException {
		KeyStore trustStore = KeyStore.getInstance("PKCS12");
		try (FileInputStream fichier = new FileInputStream(Configs.TRUSTSTORE_CLIENT)) {
			trustStore.load(fichier, Configs.MDP_KEYSTORE);
		}
		TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
		tmf.init(trustStore);

		SSLContext contexte = SSLContext.getInstance("TLS");
		contexte.init(null, tmf.getTrustManagers(), null);
		SSLSocket socket = (SSLSocket) contexte.getSocketFactory().createSocket(hote, port);

		SSLParameters parametres = socket.getSSLParameters();
		parametres.setEndpointIdentificationAlgorithm("HTTPS");
		socket.setSSLParameters(parametres);

		socket.startHandshake();
		return socket;
	}

	
	/**
	 * Lit les messages du serveur un par un jusqu'à la fin de la connexion.
	 */
	public void boucleDeLecture() {
		try {
			String message;
			while ((message = in.readLine()) != null) {
				interprete(message);
			}
		} catch (IOException e) {
			new Erreur("[Client] Erreur lors de la lecture du message");
		}
	}
	
	/**
	 * Traite un message reçu du serveur (réponses aux commandes et notifications).
	 * @param message la ligne reçue, champs séparés par ";"
	 */
	private void interprete(String message) {
		String[] parties = message.split(";");
		if (parties[0].equals("LIST")) {
			List<String> noms = Arrays.asList(parties).subList(1, parties.length);
			finitDeplacements(noms);
			for (String nom : noms) {
				if (envois.remove(nom)) ui.notifie("Fichier importé", Configs.nomVisible(nom) + " est chiffré et rangé dans votre coffre");
			}
			ui.setFichiers(noms);
			demandeEspace();
		} else if (parties[0].equals("QUOTA") && parties.length == 3) {
			ui.setEspace(Long.parseLong(parties[1]), Long.parseLong(parties[2]));
		} else if (parties[0].equals("USERS")) {
			// split avec -1 : on garde la recherche même si elle est vide
			String[] champs = message.split(";", -1);
			List<String> noms = new ArrayList<String>();
			for (int i = 2; i < champs.length; i++) noms.add(champs[i]);
			ui.setSuggestions(champs.length > 1 ? champs[1] : "", noms);
		} else if (parties[0].equals("FILE") && (parties.length == 3 || parties.length == 4)) {
			// 4 parties = fichier partagé, la dernière est sa clé chiffrée avec notre clé RSA
			String cleChiffree = null;
			if (parties.length == 4) cleChiffree = parties[3];
			if (partageClePublique != null && parties[1].equals(partageNom)) {
				terminePartage(parties[1], parties[2], cleChiffree);
			} else if (deplacements.containsKey(parties[1])) {
				termineDeplacement(parties[1], parties[2], cleChiffree);
			} else if (apercus.remove(parties[1])) {
				termineApercu(parties[1], parties[2], cleChiffree);
			} else {
				enregistreFichier(parties[1], parties[2], cleChiffree);
			}
		} else if (parties[0].equals("PUBKEY") && parties.length == 3) {
			recoitClePublique(parties[1], parties[2]);
		} else if (parties[0].equals("SHARED") && parties.length == 3) {
			ui.partageRecu(parties[1], parties[2]);
		} else if (parties[0].equals("QUESTION") && parties.length == 3) {
			ui.showReinitialisation(parties[1], parties[2]);
		} else if (parties[0].equals("ERREUR") && parties.length == 2) {
			annulePartage();
			suppressionsApresEnvoi.clear();
			envois.clear();
			new Erreur(parties[1]);
		} else if (parties.length == 2) {
			if (parties[0].equals("ID") && id == null) {
				this.id = Integer.parseInt(parties[1]);
				System.out.println("id set");
			} else if (parties[0].equals("LOGIN")) {
				traiteConnexion(parties[1]);
			} else if (parties[0].equals("SIGNUP")) {
				ui.compteCree();
			} else if (parties[0].equals("SHARE")) {
				ui.partageTermine();
			} else if (parties[0].equals("RESET")) {
				ui.motDePasseReinitialise();
			} else {
				System.out.println("[Client] Message lu : " + message);
			}
		} else {
			System.out.println("[Client] Message lu : " + message);
		}
	}

	/**
	 * Demande au serveur l'espace utilisé (pour le graphique circulaire).
	 */
	public void demandeEspace() {
		out.println(id.toString()+";QUOTA");
	}

	/**
	 * Demande au serveur les utilisateurs dont le nom contient un texte (recherche « au fil de la frappe »).
	 * @param recherche le début du nom tapé
	 */
	public void chercheUtilisateurs(String recherche) {
		if (recherche.contains(";")) return;
		out.println(id.toString()+";USERS;"+recherche);
	}

	/**
	 * @return le nom de l'utilisateur connecté, ou null
	 */
	public String getUtilisateur() {
		return utilisateur;
	}

	/**
	 * Demande un fichier pour l'afficher (aperçu d'une image) au lieu de l'enregistrer.
	 * @param nom le nom du fichier
	 */
	public void demandeApercu(String nom) {
		apercus.add(nom);
		out.println(id.toString()+";GET;"+nom);
	}

	/**
	 * Masque une photo : elle est renommée avec le préfixe {@link Configs#PREFIXE_MASQUE}.
	 * Comme le nom fait partie du chiffrement, le client télécharge la photo, la rechiffre
	 * sous son nouveau nom, l'envoie, puis supprime l'ancienne.
	 * @param nom le nom actuel du fichier
	 */
	public void masqueFichier(String nom) {
		if (Configs.estMasque(nom)) return;
		deplace(nom, Configs.PREFIXE_MASQUE + nom);
	}

	/**
	 * Rend une photo masquée de nouveau visible dans la liste normale.
	 * @param nom le nom actuel (avec le préfixe)
	 */
	public void afficheFichier(String nom) {
		if (!Configs.estMasque(nom)) return;
		deplace(nom, Configs.nomVisible(nom));
	}

	/**
	 * Lance le renommage d'un fichier : on le demande au serveur, la suite se fait
	 * dans {@link #termineDeplacement(String, String, String)} quand il arrive.
	 * @param ancien le nom actuel
	 * @param nouveau le nouveau nom
	 */
	private void deplace(String ancien, String nouveau) {
		deplacements.put(ancien, nouveau);
		out.println(id.toString()+";GET;"+ancien);
	}

	/**
	 * Renommage, étape 2 : déchiffre le fichier reçu, le rechiffre avec notre clé sous son
	 * nouveau nom et l'envoie. L'ancien sera supprimé quand le serveur aura accepté le nouveau.
	 * @param nom le nom actuel
	 * @param contenu le contenu chiffré, en Base64
	 * @param cleChiffree la clé du fichier s'il nous a été partagé, sinon null
	 */
	private void termineDeplacement(String nom, String contenu, String cleChiffree) {
		String nouveau = deplacements.remove(nom);
		try {
			byte[] clair = dechiffreFichierRecu(nom, contenu, cleChiffree);
			String chiffre = Base64.getEncoder().encodeToString(chiffre(clair, nouveau, cle));
			suppressionsApresEnvoi.put(nouveau, nom);
			out.println(id.toString()+";PUT;"+nouveau+";"+chiffre);
		} catch (GeneralSecurityException | IllegalArgumentException e) {
			new Erreur("Impossible de déplacer " + Configs.nomVisible(nom) + " : déchiffrement refusé");
		}
	}

	/**
	 * Renommage, étape 3 : quand la liste reçue contient le nouveau fichier, on supprime l'ancien.
	 * @param noms la liste des fichiers envoyée par le serveur
	 */
	private void finitDeplacements(List<String> noms) {
		for (String nouveau : new ArrayList<String>(suppressionsApresEnvoi.keySet())) {
			if (noms.contains(nouveau)) {
				String ancien = suppressionsApresEnvoi.remove(nouveau);
				out.println(id.toString()+";DELETE;"+ancien);
				ui.notifie(Configs.estMasque(nouveau) ? "Photo masquée" : "Photo de nouveau visible",
						Configs.nomVisible(nouveau));
			}
		}
	}

	/**
	 * Déchiffre un fichier demandé pour un aperçu et le donne à l'interface.
	 * @param nom le nom du fichier
	 * @param contenu le contenu chiffré, en Base64
	 * @param cleChiffree la clé du fichier s'il est partagé, sinon null
	 */
	private void termineApercu(String nom, String contenu, String cleChiffree) {
		try {
			ui.afficheApercu(nom, dechiffreFichierRecu(nom, contenu, cleChiffree));
		} catch (GeneralSecurityException | IllegalArgumentException e) {
			new Erreur("Aperçu impossible : fichier corrompu ou clé incorrecte");
		}
	}


	/**
	 * Envoie une demande de connexion.
	 * @param user le nom d'utilisateur
	 * @param password le mot de passe (protégé par TLS pendant le transport)
	 */
	public void demandeConnexion(String user, String password) {
		utilisateur = user;
		out.println(id.toString()+";LOGIN;"+user+";"+password);
	}
	
	/**
	 * Envoie une demande de création de compte.
	 * @param user le nom d'utilisateur
	 * @param password le mot de passe
	 * @param question la question secrète
	 * @param reponse la réponse à la question secrète
	 */
	public void creationCompte(String user, String password, String question, String reponse) {
		if (user.contains(";") || password.contains(";") || question.contains(";") || reponse.contains(";")) {
			new Erreur("Les champs ne doivent pas contenir \";\"");
			return;
		}
		out.println(id.toString()+";SIGNUP;"+user+";"+password+";"+question+";"+reponse);
	}

	/**
	 * Mot de passe oublié, étape 1 : demande au serveur la question secrète du compte.
	 * @param user le nom d'utilisateur
	 */
	public void demandeQuestion(String user) {
		if (user.isBlank() || user.contains(";")) {
			new Erreur("Nom d'utilisateur invalide");
			return;
		}
		out.println(id.toString()+";QUESTION;"+user);
	}

	/**
	 * Mot de passe oublié, étape 2 : envoie la réponse et le nouveau mot de passe.
	 * @param user le nom d'utilisateur
	 * @param reponse la réponse à la question secrète
	 * @param nouveauMotDePasse le nouveau mot de passe
	 */
	public void reinitialiseMotDePasse(String user, String reponse, String nouveauMotDePasse) {
		if (reponse.contains(";") || nouveauMotDePasse.contains(";")) {
			new Erreur("Les champs ne doivent pas contenir \";\"");
			return;
		}
		out.println(id.toString()+";RESET;"+user+";"+reponse+";"+nouveauMotDePasse);
	}
	
	/**
	 * Après une connexion réussie : charge (ou crée) les clés de l'utilisateur,
	 * envoie sa clé publique au serveur et affiche ses fichiers.
	 * @param message "true" si la connexion est acceptée
	 */
	public void traiteConnexion(String message) {
		if (message.equals("true")) {
			KeyPair paireRSA;
			try {
				cle = chargeCle(utilisateur);
				paireRSA = chargePaireRSA(utilisateur);
			} catch (IOException | GeneralSecurityException e) {
				new Erreur("[Client] Impossible de charger la clé de chiffrement");
				deconnexion();
				return;
			}
			clePrivee = paireRSA.getPrivate();
			ui.showAccueil();
			// On donne notre clé publique au serveur pour que les autres puissent nous partager des fichiers
			String clePublique = Base64.getEncoder().encodeToString(paireRSA.getPublic().getEncoded());
			out.println(id.toString()+";PUBKEY;"+clePublique);
			out.println(id.toString()+";LIST");
		}
	}

	/**
	 * Charge la paire de clés RSA de l'utilisateur, ou la crée à sa première connexion.
	 * La clé privée ne quitte jamais le poste du client.
	 * @param user le nom d'utilisateur
	 * @return la paire de clés RSA
	 * @throws IOException si les fichiers de clé ne peuvent pas être lus ou écrits
	 * @throws GeneralSecurityException si les clés sont invalides
	 */
	static KeyPair chargePaireRSA(String user) throws IOException, GeneralSecurityException {
		String base = Base64.getUrlEncoder().withoutPadding().encodeToString(user.getBytes(StandardCharsets.UTF_8));
		Path cheminPrivee = Paths.get(Configs.DOSSIER_CLES, base + ".rsa");
		Path cheminPublique = Paths.get(Configs.DOSSIER_CLES, base + ".pub");
		KeyFactory fabrique = KeyFactory.getInstance("RSA");

		if (Files.exists(cheminPrivee) && Files.exists(cheminPublique)) {
			PrivateKey privee = fabrique.generatePrivate(new PKCS8EncodedKeySpec(Files.readAllBytes(cheminPrivee)));
			PublicKey publique = fabrique.generatePublic(new X509EncodedKeySpec(Files.readAllBytes(cheminPublique)));
			return new KeyPair(publique, privee);
		}

		KeyPairGenerator generateur = KeyPairGenerator.getInstance("RSA");
		generateur.initialize(TAILLE_RSA_BITS, aleatoire);
		KeyPair paire = generateur.generateKeyPair();
		Files.createDirectories(cheminPrivee.getParent());
		Files.write(cheminPrivee, paire.getPrivate().getEncoded());
		Files.write(cheminPublique, paire.getPublic().getEncoded());
		return paire;
	}

	/**
	 * Chiffre une clé AES avec la clé publique RSA d'un destinataire (RSA-OAEP).
	 * @param cleFichier la clé AES du fichier partagé
	 * @param clePublique la clé publique du destinataire
	 * @return la clé chiffrée, en Base64
	 * @throws GeneralSecurityException en cas d'erreur de chiffrement
	 */
	static String chiffreCle(SecretKey cleFichier, PublicKey clePublique) throws GeneralSecurityException {
		Cipher cipher = Cipher.getInstance(ALGO_RSA);
		cipher.init(Cipher.ENCRYPT_MODE, clePublique);
		byte[] cleChiffree = cipher.doFinal(cleFichier.getEncoded());
		return Base64.getEncoder().encodeToString(cleChiffree);
	}

	/**
	 * Retrouve la clé AES d'un fichier partagé avec la clé privée RSA.
	 * @param cleChiffree la clé chiffrée, en Base64
	 * @param clePrivee notre clé privée RSA
	 * @return la clé AES du fichier
	 * @throws GeneralSecurityException si la clé n'a pas été chiffrée pour nous
	 */
	static SecretKey dechiffreCle(String cleChiffree, PrivateKey clePrivee) throws GeneralSecurityException {
		Cipher cipher = Cipher.getInstance(ALGO_RSA);
		cipher.init(Cipher.DECRYPT_MODE, clePrivee);
		byte[] octets = cipher.doFinal(Base64.getDecoder().decode(cleChiffree));
		return new SecretKeySpec(octets, "AES");
	}

	/**
	 * Déchiffre un fichier reçu du serveur.
	 * @param nom le nom du fichier (il fait partie des données authentifiées)
	 * @param contenu le contenu chiffré, en Base64
	 * @param cleChiffree null pour nos propres fichiers (on utilise notre clé AES),
	 * sinon la clé du fichier partagé chiffrée avec notre clé RSA
	 * @return le contenu en clair
	 * @throws GeneralSecurityException si le fichier a été modifié ou si la clé est mauvaise
	 */
	private byte[] dechiffreFichierRecu(String nom, String contenu, String cleChiffree) throws GeneralSecurityException {
		SecretKey cleFichier = cle;
		if (cleChiffree != null) {
			cleFichier = dechiffreCle(cleChiffree, clePrivee);
		}
		return dechiffre(Base64.getDecoder().decode(contenu), nom, cleFichier);
	}

	/**
	 * Partage, étape 1 : demande au serveur la clé publique du destinataire.
	 * Un seul partage peut être en cours à la fois.
	 * @param nom le fichier à partager
	 * @param destinataire l'utilisateur qui le recevra
	 */
	public void partageFichier(String nom, String destinataire) {
		if (partageNom != null) {
			new Erreur("Un partage est déjà en cours, attendez qu'il se termine");
			return;
		}
		if (destinataire.contains(";")) {
			new Erreur("Nom d'utilisateur invalide");
			return;
		}
		partageNom = nom;
		partageDestinataire = destinataire;
		out.println(id.toString()+";GETPUBKEY;"+destinataire);
	}

	/**
	 * Partage, étape 2 : la clé publique du destinataire est reçue, on demande le fichier au serveur.
	 * @param destinataire le destinataire du partage
	 * @param clePubliqueBase64 sa clé publique RSA, en Base64
	 */
	private void recoitClePublique(String destinataire, String clePubliqueBase64) {
		if (partageNom == null || !destinataire.equals(partageDestinataire)) return;
		try {
			KeyFactory fabrique = KeyFactory.getInstance("RSA");
			byte[] octets = Base64.getDecoder().decode(clePubliqueBase64);
			partageClePublique = fabrique.generatePublic(new X509EncodedKeySpec(octets));
		} catch (GeneralSecurityException | IllegalArgumentException e) {
			annulePartage();
			new Erreur("Clé publique du destinataire invalide");
			return;
		}
		out.println(id.toString()+";GET;"+partageNom);
	}

	/**
	 * Partage, étape 3 : déchiffre le fichier, le rechiffre avec une nouvelle clé AES,
	 * chiffre cette clé avec la clé publique du destinataire et envoie le tout au serveur,
	 * qui le relaie au destinataire.
	 * @param nom le nom du fichier
	 * @param contenu le contenu chiffré reçu du serveur, en Base64
	 * @param cleChiffree la clé du fichier s'il nous avait lui-même été partagé, sinon null
	 */
	private void terminePartage(String nom, String contenu, String cleChiffree) {
		String destinataire = partageDestinataire;
		PublicKey clePublique = partageClePublique;
		annulePartage();
		try {
			byte[] clair = dechiffreFichierRecu(nom, contenu, cleChiffree);

			KeyGenerator generateur = KeyGenerator.getInstance("AES");
			generateur.init(TAILLE_CLE_BITS, aleatoire);
			SecretKey cleFichier = generateur.generateKey();

			// Le nom chez le destinataire sert aussi au chiffrement (comme pour un fichier normal)
			String nomPartage = Configs.nomFichierPartage(nom, utilisateur);
			byte[] chiffre = chiffre(clair, nomPartage, cleFichier);
			String contenuPartage = Base64.getEncoder().encodeToString(chiffre);
			String clePourDestinataire = chiffreCle(cleFichier, clePublique);

			out.println(id.toString()+";SHARE;"+destinataire+";"+nom+";"+clePourDestinataire+";"+contenuPartage);
		} catch (GeneralSecurityException | IllegalArgumentException e) {
			new Erreur("Impossible de partager le fichier (déchiffrement ou chiffrement impossible)");
		}
	}

	/**
	 * Oublie le partage en cours (terminé, annulé ou refusé).
	 */
	private void annulePartage() {
		partageNom = null;
		partageDestinataire = null;
		partageClePublique = null;
	}

	/**
	 * Charge la clé AES de l'utilisateur, ou la crée à sa première connexion.
	 * Le nom du fichier est le nom d'utilisateur encodé en Base64, pour éviter les noms
	 * de fichier dangereux comme "../".
	 * @param user le nom d'utilisateur
	 * @return la clé AES-256
	 * @throws IOException si le fichier de clé ne peut pas être lu ou écrit
	 * @throws GeneralSecurityException si la clé stockée est invalide
	 */
	static SecretKey chargeCle(String user) throws IOException, GeneralSecurityException {
		String nomFichier = Base64.getUrlEncoder().withoutPadding()
				.encodeToString(user.getBytes(StandardCharsets.UTF_8)) + ".key";
		Path chemin = Paths.get(Configs.DOSSIER_CLES, nomFichier);
		if (Files.exists(chemin)) {
			byte[] octets = Files.readAllBytes(chemin);
			if (octets.length != TAILLE_CLE_BITS / 8) throw new GeneralSecurityException("Clé invalide");
			return new SecretKeySpec(octets, "AES");
		}
		KeyGenerator generateur = KeyGenerator.getInstance("AES");
		generateur.init(TAILLE_CLE_BITS, aleatoire);
		SecretKey nouvelle = generateur.generateKey();
		Files.createDirectories(chemin.getParent());
		Files.write(chemin, nouvelle.getEncoded(), StandardOpenOption.CREATE_NEW);
		return nouvelle;
	}

	/**
	 * Chiffre des données en AES-GCM avec un IV aléatoire. Le nom du fichier est
	 * authentifié (AAD) : un fichier renommé sur le serveur sera refusé au déchiffrement.
	 * @param clair les données à chiffrer
	 * @param nom le nom du fichier
	 * @param cle la clé AES
	 * @return IV (12 octets) suivi des données chiffrées et du tag (16 octets)
	 * @throws GeneralSecurityException en cas d'erreur de chiffrement
	 */
	static byte[] chiffre(byte[] clair, String nom, SecretKey cle) throws GeneralSecurityException {
		byte[] iv = new byte[TAILLE_IV];
		aleatoire.nextBytes(iv);
		Cipher cipher = Cipher.getInstance(ALGO_CHIFFREMENT);
		cipher.init(Cipher.ENCRYPT_MODE, cle, new GCMParameterSpec(TAILLE_TAG * 8, iv));
		cipher.updateAAD(nom.getBytes(StandardCharsets.UTF_8));
		byte[] chiffre = cipher.doFinal(clair);
		byte[] resultat = new byte[TAILLE_IV + chiffre.length];
		System.arraycopy(iv, 0, resultat, 0, TAILLE_IV);
		System.arraycopy(chiffre, 0, resultat, TAILLE_IV, chiffre.length);
		return resultat;
	}

	/**
	 * Déchiffre des données produites par {@link #chiffre(byte[], String, SecretKey)}.
	 * @param donnees IV + données chiffrées + tag
	 * @param nom le nom du fichier (doit être le même qu'au chiffrement)
	 * @param cle la clé AES
	 * @return les données en clair
	 * @throws GeneralSecurityException ({@link AEADBadTagException}) si un octet a été modifié,
	 * si le nom ne correspond pas ou si la clé est mauvaise
	 */
	static byte[] dechiffre(byte[] donnees, String nom, SecretKey cle) throws GeneralSecurityException {
		if (donnees.length < TAILLE_IV + TAILLE_TAG) throw new AEADBadTagException("Données trop courtes");
		Cipher cipher = Cipher.getInstance(ALGO_CHIFFREMENT);
		cipher.init(Cipher.DECRYPT_MODE, cle, new GCMParameterSpec(TAILLE_TAG * 8, donnees, 0, TAILLE_IV));
		cipher.updateAAD(nom.getBytes(StandardCharsets.UTF_8));
		return cipher.doFinal(donnees, TAILLE_IV, donnees.length - TAILLE_IV);
	}

	/**
	 * Déconnecte l'utilisateur et efface ses clés de la mémoire.
	 */
	public void deconnexion() {
		out.println(id.toString()+";LOGOUT");
		dossier = null;
		cle = null;
		clePrivee = null;
		utilisateur = null;
		annulePartage();
		deplacements.clear();
		suppressionsApresEnvoi.clear();
		apercus.clear();
		envois.clear();
		ui.deconnecte();
	}

	/**
	 * Chiffre un fichier et l'envoie au serveur (commande PUT).
	 * @param fichier le fichier choisi sur le disque
	 */
	public void envoieFichier(File fichier) {
		envoieFichier(fichier, false);
	}

	/**
	 * Chiffre un fichier et l'envoie au serveur (commande PUT). Le chiffrement et l'envoi
	 * se font dans un thread à part, pour que l'interface reste fluide pendant ce temps.
	 * @param fichier le fichier choisi sur le disque
	 * @param masque true pour le ranger directement dans les photos masquées
	 */
	public void envoieFichier(File fichier, boolean masque) {
		if (fichier.length() == 0 || fichier.length() > Configs.TAILLE_MAX - TAILLE_IV - TAILLE_TAG
				|| fichier.getName().contains(";")) {
			new Erreur("Fichier refusé (vide, plus de 10 Mo ou nom avec \";\")");
			return;
		}
		if (cle == null) {
			new Erreur("[Client] Aucune clé de chiffrement : reconnectez-vous");
			return;
		}
		final SecretKey cleUtilisee = cle;
		final String nom = (masque ? Configs.PREFIXE_MASQUE : "") + fichier.getName();
		envois.add(nom);
		new Thread(() -> {
			try {
				byte[] chiffre = chiffre(Files.readAllBytes(fichier.toPath()), nom, cleUtilisee);
				String contenu = Base64.getEncoder().encodeToString(chiffre);
				out.println(id.toString()+";PUT;"+nom+";"+contenu);
			} catch (IOException e) {
				envois.remove(nom);
				new Erreur("[Client] Impossible de lire le fichier");
			} catch (GeneralSecurityException e) {
				envois.remove(nom);
				new Erreur("[Client] Impossible de chiffrer le fichier");
			}
		}, "envoi-" + fichier.getName()).start();
	}

	/**
	 * Demande un fichier au serveur (commande GET).
	 * @param nom le nom du fichier
	 * @param dossier le dossier où l'enregistrer une fois déchiffré
	 */
	public void demandeFichier(String nom, File dossier) {
		this.dossier = dossier;
		out.println(id.toString()+";GET;"+nom);
	}
	
	/**
	 * Demande la suppression d'un fichier (commande DELETE).
	 * @param nom le nom du fichier
	 */
	public void supprimeFichier(String nom) {
		out.println(id.toString()+";DELETE;"+nom);
	}
	
	/**
	 * Déchiffre un fichier reçu et l'enregistre dans le dossier choisi.
	 * Rien n'est écrit si le déchiffrement échoue (fichier modifié ou mauvaise clé).
	 * @param nom le nom du fichier
	 * @param contenu le contenu chiffré, en Base64
	 * @param cleChiffree la clé du fichier s'il est partagé, sinon null
	 */
	private void enregistreFichier(String nom, String contenu, String cleChiffree) {
		if (cle == null || clePrivee == null) {
			new Erreur("[Client] Aucune clé de chiffrement : reconnectez-vous");
			return;
		}
		byte[] clair;
		try {
			clair = dechiffreFichierRecu(nom, contenu, cleChiffree);
		} catch (AEADBadTagException | IllegalArgumentException e) {
			new Erreur("Fichier corrompu ou clé incorrecte : déchiffrement refusé");
			return;
		} catch (GeneralSecurityException e) {
			new Erreur("[Client] Impossible de déchiffrer le fichier");
			return;
		}
		File destination = new File(dossier, new File(nom).getName());
		if (destination.exists() && !ui.confirme("Remplacer le fichier ?",
				destination.getName() + " existe déjà dans ce dossier. Voulez-vous le remplacer ?", "Remplacer")) return;
		try {
			Files.write(destination.toPath(), clair);
			ui.notifie("Fichier déchiffré", "Enregistré dans " + destination.getParent());
		} catch (IOException e) {
			new Erreur("[Client] Impossible d'enregistrer le fichier");
		}
	}

	@Override
	public void windowOpened(WindowEvent e) {
	}


	@Override
	public void windowClosing(WindowEvent e) {
		// On ferme le socket, pas le lecteur : le thread principal est bloqué dans in.readLine(),
		// et in.close() attendrait la fin de cette lecture (même verrou) : la fenêtre resterait figée.
		// Fermer le socket débloque la lecture tout de suite.
		try {
			client.close();
		} catch (IOException e1) {
			System.err.println("Erreur lors de la fermeture du client");
		} finally {
			System.exit(0);
		}
	}


	@Override
	public void windowClosed(WindowEvent e) {
	}


	@Override
	public void windowIconified(WindowEvent e) {
	}


	@Override
	public void windowDeiconified(WindowEvent e) {
	}


	@Override
	public void windowActivated(WindowEvent e) {
	}


	@Override
	public void windowDeactivated(WindowEvent e) {
	}
	
	/**
	 * Lance le client.
	 * @param args non utilisés
	 */
	public static void main(String[] args) {
		// Texte lissé partout (l'interface dessine elle-même ses composants)
		System.setProperty("awt.useSystemAAFontSettings", "on");
		System.setProperty("swing.aatext", "true");
		try {
			// Apparence de base de Java : nos composants dessinent tout eux-mêmes par-dessus
			UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
		} catch (ReflectiveOperationException | UnsupportedLookAndFeelException e) {
			System.err.println("[Client] Apparence indisponible : " + e.getMessage());
		}
		new Client();
	}
}
