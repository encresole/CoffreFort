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
import java.util.Arrays;
import java.util.Base64;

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

import javax.swing.JOptionPane;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;

import controller.Erreur;
import model.Configs;
import view.ViewManager;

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

	public Client() {
		try {
			client = creeSocketTLS("localhost", Configs.PORT);
			in = new BufferedReader(new InputStreamReader(client.getInputStream()));
			out = new PrintWriter(client.getOutputStream(), true);
			ui = new ViewManager(this);
			this.boucleDeLecture();
		} catch (UnknownHostException e) {
			new Erreur("[Client Hôte inconnu");
		} catch (SSLException e) {
			new Erreur("[Client] Certificat du serveur refusé : connexion annulée");
		} catch (IOException e) {
			new Erreur("[Client] Erreur de connexion");
		} catch (GeneralSecurityException e) {
			new Erreur("[Client] Impossible de charger le truststore : " + e.getMessage());
		}
	}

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
	
	private void interprete(String message) {
		String[] parties = message.split(";");
		if (parties[0].equals("LIST")) {
			ui.setFichiers(Arrays.asList(parties).subList(1, parties.length));
		} else if (parties[0].equals("FILE") && (parties.length == 3 || parties.length == 4)) {
			// 4 parties = fichier partagé, la dernière est sa clé chiffrée avec notre clé RSA
			String cleChiffree = null;
			if (parties.length == 4) cleChiffree = parties[3];
			if (partageClePublique != null && parties[1].equals(partageNom)) {
				terminePartage(parties[1], parties[2], cleChiffree);
			} else {
				enregistreFichier(parties[1], parties[2], cleChiffree);
			}
		} else if (parties[0].equals("PUBKEY") && parties.length == 3) {
			recoitClePublique(parties[1], parties[2]);
		} else if (parties[0].equals("SHARED") && parties.length == 3) {
			JOptionPane.showMessageDialog(ui, parties[1] + " vous a partagé un fichier : " + parties[2]);
		} else if (parties[0].equals("ERREUR") && parties.length == 2) {
			annulePartage();
			new Erreur(parties[1]);
		} else if (parties.length == 2) {
			if (parties[0].equals("ID") && id == null) {
				this.id = Integer.parseInt(parties[1]);
				System.out.println("id set");
			} else if (parties[0].equals("LOGIN")) {
				traiteConnexion(parties[1]);
			} else if (parties[0].equals("SIGNUP")) {
				JOptionPane.showMessageDialog(ui, "Compte créé, vous pouvez vous connecter");
				ui.showConnexion();
			} else if (parties[0].equals("SHARE")) {
				JOptionPane.showMessageDialog(ui, "Fichier partagé");
			} else {
				System.out.println("[Client] Message lu : " + message);
			}
		} else {
			System.out.println("[Client] Message lu : " + message);
		}
	}


	public void demandeConnexion(String user, String password) {
		utilisateur = user;
		out.println(id.toString()+";LOGIN;"+user+";"+password);
	}
	
	public void creationCompte(String user, String password) {
		if (user.contains(";")) {
			new Erreur("Le nom d'utilisateur ne doit pas contenir \";\"");
			return;
		}
		out.println(id.toString()+";SIGNUP;"+user+";"+password);
	}
	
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

	// Paire de clés RSA du client, gardée dans le dossier des clés comme la clé AES.
	// La clé privée ne quitte jamais le poste du client.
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

	// Chiffre une clé AES avec la clé publique RSA du destinataire (résultat en Base64)
	static String chiffreCle(SecretKey cleFichier, PublicKey clePublique) throws GeneralSecurityException {
		Cipher cipher = Cipher.getInstance(ALGO_RSA);
		cipher.init(Cipher.ENCRYPT_MODE, clePublique);
		byte[] cleChiffree = cipher.doFinal(cleFichier.getEncoded());
		return Base64.getEncoder().encodeToString(cleChiffree);
	}

	// Retrouve la clé AES d'un fichier partagé avec notre clé privée RSA
	static SecretKey dechiffreCle(String cleChiffree, PrivateKey clePrivee) throws GeneralSecurityException {
		Cipher cipher = Cipher.getInstance(ALGO_RSA);
		cipher.init(Cipher.DECRYPT_MODE, clePrivee);
		byte[] octets = cipher.doFinal(Base64.getDecoder().decode(cleChiffree));
		return new SecretKeySpec(octets, "AES");
	}

	// Déchiffre un fichier reçu du serveur.
	// cleChiffree vaut null pour nos propres fichiers (on utilise notre clé AES),
	// sinon c'est un fichier partagé et on retrouve sa clé avec notre clé privée RSA.
	private byte[] dechiffreFichierRecu(String nom, String contenu, String cleChiffree) throws GeneralSecurityException {
		SecretKey cleFichier = cle;
		if (cleChiffree != null) {
			cleFichier = dechiffreCle(cleChiffree, clePrivee);
		}
		return dechiffre(Base64.getDecoder().decode(contenu), nom, cleFichier);
	}

	// Étape 1 du partage : on demande au serveur la clé publique du destinataire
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

	// Étape 2 : on a la clé publique, on demande le fichier au serveur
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

	// Étape 3 : on déchiffre le fichier, on le rechiffre avec une nouvelle clé AES,
	// on chiffre cette clé avec la clé publique du destinataire et on envoie le tout au serveur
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

	private void annulePartage() {
		partageNom = null;
		partageDestinataire = null;
		partageClePublique = null;
	}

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

	static byte[] dechiffre(byte[] donnees, String nom, SecretKey cle) throws GeneralSecurityException {
		if (donnees.length < TAILLE_IV + TAILLE_TAG) throw new AEADBadTagException("Données trop courtes");
		Cipher cipher = Cipher.getInstance(ALGO_CHIFFREMENT);
		cipher.init(Cipher.DECRYPT_MODE, cle, new GCMParameterSpec(TAILLE_TAG * 8, donnees, 0, TAILLE_IV));
		cipher.updateAAD(nom.getBytes(StandardCharsets.UTF_8));
		return cipher.doFinal(donnees, TAILLE_IV, donnees.length - TAILLE_IV);
	}

	public void deconnexion() {
		out.println(id.toString()+";LOGOUT");
		dossier = null;
		cle = null;
		clePrivee = null;
		utilisateur = null;
		annulePartage();
		ui.deconnecte();
	}

	public void envoieFichier(File fichier) {
		if (fichier.length() == 0 || fichier.length() > Configs.TAILLE_MAX - TAILLE_IV - TAILLE_TAG
				|| fichier.getName().contains(";")) {
			new Erreur("Fichier refusé (vide, plus de 10 Mo ou nom avec \";\")");
			return;
		}
		if (cle == null) {
			new Erreur("[Client] Aucune clé de chiffrement : reconnectez-vous");
			return;
		}
		try {
			byte[] chiffre = chiffre(Files.readAllBytes(fichier.toPath()), fichier.getName(), cle);
			String contenu = Base64.getEncoder().encodeToString(chiffre);
			out.println(id.toString()+";PUT;"+fichier.getName()+";"+contenu);
		} catch (IOException e) {
			new Erreur("[Client] Impossible de lire le fichier");
		} catch (GeneralSecurityException e) {
			new Erreur("[Client] Impossible de chiffrer le fichier");
		}
	}
	
	public void demandeFichier(String nom, File dossier) {
		this.dossier = dossier;
		out.println(id.toString()+";GET;"+nom);
	}
	
	public void supprimeFichier(String nom) {
		out.println(id.toString()+";DELETE;"+nom);
	}
	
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
		if (destination.exists() && JOptionPane.showConfirmDialog(ui, "Écraser " + destination + " ?",
				"Confirmation", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
		try {
			Files.write(destination.toPath(), clair);
			JOptionPane.showMessageDialog(ui, "Fichier enregistré : " + destination);
		} catch (IOException e) {
			new Erreur("[Client] Impossible d'enregistrer le fichier");
		}
	}

	@Override
	public void windowOpened(WindowEvent e) {
	}


	@Override
	public void windowClosing(WindowEvent e) {
		System.exit(0);
		try {
			in.close();
			out.close();
			client.close();
		} catch (IOException e1) {
			System.err.println("Erreur lors de la fermeture du client");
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
	
	public static void main(String[] args) {
		try {
			UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
		} catch (ReflectiveOperationException | UnsupportedLookAndFeelException e) {
			System.err.println("[Client] Apparence Nimbus indisponible : " + e.getMessage());
		}
		new Client();
	}
}
