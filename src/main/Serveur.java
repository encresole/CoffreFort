package main;
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.util.ArrayList;
import java.util.Base64;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;

import controller.Authentification;
import controller.Erreur;
import controller.GestionClient;
import controller.Journal;
import model.Configs;
import model.Connexion;
import model.ServeurStorage;
import view.ServeurUI;

/**
 * Serveur du coffre-fort. Il écoute en TLS, lance un {@link GestionClient} par client
 * et traite les commandes reçues.
 * <p>
 * Protocole : une commande par ligne, champs séparés par ";", la ligne commence
 * par l'identifiant de la connexion. Le serveur ne stocke que des fichiers chiffrés
 * par les clients : il n'a aucune clé pour les lire.
 */
public class Serveur implements WindowListener {

	ServerSocket server;
	public ServeurStorage storage;
	public ServeurUI ui;
	public Authentification auth;
	public Journal journal;

	/**
	 * Crée le stockage, le journal et la fenêtre, puis accepte les clients sans s'arrêter.
	 */
	public Serveur() {
		storage = new ServeurStorage();
		auth = new Authentification(storage);
		journal = new Journal(Configs.FICHIER_JOURNAL);
		try {
			server = creeServerSocketTLS();
			System.out.println("[Serveur] Ecoute en TLS sur le port " + Configs.PORT);
			ui = new ServeurUI(this);
			journal.setUI(ui);
			journal.ecrire("Serveur démarré (TLS, port " + Configs.PORT + ")");
			while (true) {
				Socket client = server.accept();
				System.out.println("[Serveur] Nouveau client connecté !");
				new GestionClient(client, this).start();
			}
		} catch (IOException | GeneralSecurityException e) {
			journal.ecrire("Erreur du serveur : " + e.getMessage());
			new Erreur("[Serveur] Erreur lors de la creation du ServerSocket : " + e);
		}
	}

	/**
	 * Crée la socket d'écoute TLS à partir du keystore du serveur (clé privée + certificat).
	 * @return la socket d'écoute
	 * @throws IOException si le keystore est illisible ou le port déjà utilisé
	 * @throws GeneralSecurityException si le keystore est invalide
	 */
	private ServerSocket creeServerSocketTLS() throws IOException, GeneralSecurityException {
		KeyStore keyStore = KeyStore.getInstance("PKCS12");
		try (FileInputStream fichier = new FileInputStream(Configs.KEYSTORE_SERVEUR)) {
			keyStore.load(fichier, Configs.MDP_KEYSTORE);
		}
		KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
		kmf.init(keyStore, Configs.MDP_KEYSTORE);

		SSLContext contexte = SSLContext.getInstance("TLS");
		contexte.init(kmf.getKeyManagers(), null, null);
		return contexte.getServerSocketFactory().createServerSocket(Configs.PORT);
	}

	/**
	 * Envoie un message reçu vers la bonne méthode selon la commande.
	 * @param message la ligne reçue, sous la forme "id;COMMANDE;..."
	 */
	public void interprete(String message) {
		String[] parties = message.split(";", 4);
		if (parties.length >= 2 && (parties[1].equals("PUT") || parties[1].equals("LIST")
				|| parties[1].equals("GET") || parties[1].equals("DELETE"))) {
			fichier(Integer.parseInt(parties[0]), parties);
		} else if (parties.length >= 2 && (parties[1].equals("PUBKEY") || parties[1].equals("GETPUBKEY")
				|| parties[1].equals("SHARE"))) {
			partage(Integer.parseInt(parties[0]), message);
		} else if (parties.length >= 2 && (parties[1].equals("QUOTA") || parties[1].equals("USERS"))) {
			informations(Integer.parseInt(parties[0]), parties);
		} else if (parties.length == 2 && parties[1].equals("LOGOUT")) {
			deconnexion(Integer.parseInt(parties[0]));
		} else if (parties.length >= 2 && (parties[1].equals("SIGNUP") || parties[1].equals("QUESTION")
				|| parties[1].equals("RESET"))) {
			compte(Integer.parseInt(parties[0]), message);
		} else if (parties.length == 4) {
			if (parties[1].equals("LOGIN")) {
				connexion(Integer.parseInt(parties[0]), parties[2], parties[3]);
			} else {
				System.out.println("[Serveur] message lu : " + message);
			}
		} else {
			System.out.println("[Serveur] message lu : " + message);
		}
	}

	/**
	 * Commandes liées au compte :
	 * <ul>
	 * <li>SIGNUP;user;motDePasse;question;reponse : création de compte</li>
	 * <li>QUESTION;user : renvoie la question secrète (mot de passe oublié)</li>
	 * <li>RESET;user;reponse;nouveauMotDePasse : nouveau mot de passe si la réponse est bonne</li>
	 * </ul>
	 * @param id l'identifiant de la connexion
	 * @param message la ligne reçue
	 */
	private void compte(Integer id, String message) {
		String[] parties = message.split(";", 6);
		PrintWriter out = storage.getConnexion(id).getOut();

		if (parties[1].equals("SIGNUP") && parties.length == 6) {
			creation(id, parties[2], parties[3], parties[4], parties[5]);

		} else if (parties[1].equals("QUESTION") && parties.length == 3) {
			String question = auth.getQuestion(parties[2]);
			if (question == null) {
				out.println("ERREUR;Utilisateur inconnu");
			} else {
				journal.ecrire("Client " + id + " : demande de réinitialisation (" + parties[2] + ")");
				out.println("QUESTION;" + parties[2] + ";" + question);
			}

		} else if (parties[1].equals("RESET") && parties.length == 5) {
			String user = parties[2];
			String refus = auth.reinitialise(user, parties[3], parties[4]);
			if (refus == null) {
				journal.ecrire("Client " + id + " : mot de passe réinitialisé (" + user + ")");
				out.println("RESET;true");
			} else {
				journal.ecrire("Client " + id + " : réinitialisation refusée (" + user + ") : " + refus);
				if (refus.startsWith("Mauvaise réponse")) {
					// Même délai qu'un mauvais mot de passe, pour ralentir les essais
					try {
						Thread.sleep(3000);
					} catch (InterruptedException e) {
						Thread.currentThread().interrupt();
					}
				}
				out.println("ERREUR;" + refus);
			}

		} else {
			out.println("ERREUR;Requête invalide (les champs ne doivent pas contenir \";\")");
		}
	}

	/**
	 * Crée un compte et répond au client.
	 * @param id l'identifiant de la connexion
	 * @param username le nom d'utilisateur
	 * @param password le mot de passe
	 * @param question la question secrète
	 * @param reponse la réponse à la question secrète
	 */
	private void creation(Integer id, String username, String password, String question, String reponse) {
		PrintWriter out = storage.getConnexion(id).getOut();
		String refus = auth.addUser(username, password, question, reponse);
		if (refus == null) {
			journal.ecrire("Client " + id + " : compte créé (" + username + ")");
			out.println("SIGNUP;true");
		} else {
			journal.ecrire("Client " + id + " : création de compte refusée (" + username + ") : " + refus);
			out.println("ERREUR;" + refus);
		}
	}

	/**
	 * Connecte un client à un compte. Un mauvais mot de passe est ralenti de 3 secondes
	 * et compte dans la limitation des tentatives.
	 * @param id l'identifiant de la connexion
	 * @param username le nom d'utilisateur
	 * @param password le mot de passe
	 * @return true si la connexion est acceptée
	 */
	private Boolean connexion(Integer id, String username, String password) {
		Connexion connexion = storage.getConnexion(id);
		PrintWriter out = connexion.getOut();
		if (auth.estBloque(username)) {
			journal.ecrire("Client " + id + " : connexion refusée, compte bloqué (" + username + ")");
			out.println("ERREUR;Trop de tentatives, réessayez dans " + Configs.DUREE_BLOCAGE / 1000 + " secondes maximum");
			return false;
		}
		Boolean reussi = auth.ok(username, password);
		if (!reussi) {
			try {
				Thread.sleep(3000);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
		}
		if (reussi) {
			connexion.setUser(username);
			ui.majClient(id, username);
			journal.ecrire("Client " + id + " : connexion réussie (" + username + ")");
			out.println("LOGIN;true");
		} else {
			connexion.setUser(null);
			ui.majClient(id, null);
			int restantes = auth.tentativesRestantes(username);
			String suite = restantes > 0 ? "Tentatives restantes : " + restantes
					: "Compte bloqué " + Configs.DUREE_BLOCAGE / 1000 + " secondes";
			journal.ecrire("Client " + id + " : connexion échouée (" + username + "). " + suite);
			out.println("ERREUR;Mauvais nom d'utilisateur ou mot de passe. " + suite);
		}
		return reussi;
	}

	/**
	 * Déconnecte le compte de cette connexion (la connexion réseau reste ouverte).
	 * @param id l'identifiant de la connexion
	 */
	private void deconnexion(Integer id) {
		Connexion connexion = storage.getConnexion(id);
		journal.ecrire("Client " + id + " : déconnexion du compte (" + connexion.getUser() + ")");
		connexion.setUser(null);
		ui.majClient(id, null);
	}

	/**
	 * Commandes sur les fichiers : PUT, LIST, GET et DELETE. Elles sont refusées sans session,
	 * et chaque utilisateur n'a accès qu'à ses propres fichiers. Le PUT vérifie la taille et le quota.
	 * @param id l'identifiant de la connexion
	 * @param parties le message découpé
	 */
	private void fichier(Integer id, String[] parties) {
		Connexion connexion = storage.getConnexion(id);
		PrintWriter out = connexion.getOut();
		String user = connexion.getUser();
		if (user == null) {
			journal.ecrire("Client " + id + " : " + parties[1] + " refusé (pas connecté)");
			out.println("ERREUR;Vous n'êtes pas connecté");
			return;
		}
		if (parties[1].equals("PUT") && parties.length == 4) {
			byte[] octets;
			try {
				octets = Base64.getDecoder().decode(parties[3]);
			} catch (IllegalArgumentException e) {
				journal.ecrire(user + " : PUT " + parties[2] + " refusé (contenu invalide)");
				out.println("ERREUR;Contenu du fichier invalide");
				return;
			}
			if (octets.length > Configs.TAILLE_MAX) {
				journal.ecrire(user + " : PUT " + parties[2] + " refusé (fichier trop volumineux)");
				out.println("ERREUR;Fichier trop volumineux");
				return;
			}
			boolean ajoute = storage.addFichier(user, parties[2], parties[3], null);
			if (!ajoute) {
				journal.ecrire(user + " : PUT " + parties[2] + " refusé (quota dépassé)");
				out.println("ERREUR;Quota dépassé : " + texteQuota(user) + ". Supprimez des fichiers pour libérer de la place");
				return;
			}
			journal.ecrire(user + " : PUT " + parties[2] + " (" + octets.length + " octets, " + texteQuota(user) + ")");
			envoieListe(out, user);
		} else if (parties[1].equals("LIST")) {
			journal.ecrire(user + " : LIST");
			envoieListe(out, user);
		} else if (parties[1].equals("GET") && parties.length == 3) {
			String contenu = storage.getFichier(user, parties[2]);
			if (contenu == null) {
				journal.ecrire(user + " : GET " + parties[2] + " refusé (introuvable)");
				out.println("ERREUR;Fichier introuvable");
			} else {
				journal.ecrire(user + " : GET " + parties[2]);
				String clePartage = storage.getClePartage(user, parties[2]);
				if (clePartage == null) {
					out.println("FILE;" + parties[2] + ";" + contenu);
				} else {
					// Fichier partagé : on envoie aussi sa clé (chiffrée pour ce user)
					out.println("FILE;" + parties[2] + ";" + contenu + ";" + clePartage);
				}
			}
		} else if (parties[1].equals("DELETE") && parties.length == 3) {
			storage.removeFichier(user, parties[2]);
			journal.ecrire(user + " : DELETE " + parties[2]);
			envoieListe(out, user);
		}
	}

	/**
	 * Commandes du partage :
	 * <ul>
	 * <li>PUBKEY;cle : le client donne sa clé publique RSA</li>
	 * <li>GETPUBKEY;destinataire : renvoie la clé publique d'un autre utilisateur</li>
	 * <li>SHARE;destinataire;nom;cle;contenu : le fichier est stocké chez le destinataire
	 * (si son quota le permet) et le serveur le prévient s'il est connecté</li>
	 * </ul>
	 * @param id l'identifiant de la connexion
	 * @param message la ligne reçue
	 */
	private void partage(Integer id, String message) {
		String[] parties = message.split(";", 6);
		Connexion connexion = storage.getConnexion(id);
		PrintWriter out = connexion.getOut();
		String user = connexion.getUser();
		if (user == null) {
			journal.ecrire("Client " + id + " : " + parties[1] + " refusé (pas connecté)");
			out.println("ERREUR;Vous n'êtes pas connecté");
			return;
		}

		if (parties[1].equals("PUBKEY") && parties.length == 3) {
			storage.setClePublique(user, parties[2]);
			journal.ecrire(user + " : clé publique enregistrée");

		} else if (parties[1].equals("GETPUBKEY") && parties.length == 3) {
			String destinataire = parties[2];
			String clePublique = storage.getClePublique(destinataire);
			if (!storage.containsUser(destinataire)) {
				out.println("ERREUR;L'utilisateur " + destinataire + " n'existe pas");
			} else if (destinataire.equals(user)) {
				out.println("ERREUR;Vous ne pouvez pas partager un fichier avec vous-même");
			} else if (clePublique == null) {
				out.println("ERREUR;" + destinataire + " doit se connecter au moins une fois avant de recevoir un partage");
			} else {
				out.println("PUBKEY;" + destinataire + ";" + clePublique);
			}

		} else if (parties[1].equals("SHARE") && parties.length == 6) {
			String destinataire = parties[2];
			String nom = parties[3];
			String cleChiffree = parties[4];
			String contenu = parties[5];

			if (!storage.containsUser(destinataire) || destinataire.equals(user)) {
				out.println("ERREUR;Destinataire invalide");
				return;
			}
			byte[] octets;
			try {
				octets = Base64.getDecoder().decode(contenu);
				Base64.getDecoder().decode(cleChiffree);
			} catch (IllegalArgumentException e) {
				journal.ecrire(user + " : partage de " + nom + " vers " + destinataire + " refusé (contenu invalide)");
				out.println("ERREUR;Contenu du fichier invalide");
				return;
			}
			if (octets.length > Configs.TAILLE_MAX) {
				out.println("ERREUR;Fichier trop volumineux");
				return;
			}

			// Le nom est construit par le serveur : le destinataire sait toujours qui a partagé
			String nomPartage = Configs.nomFichierPartage(nom, user);
			boolean ajoute = storage.addFichier(destinataire, nomPartage, contenu, cleChiffree);
			if (!ajoute) {
				journal.ecrire(user + " : partage de " + nom + " vers " + destinataire + " refusé (quota du destinataire dépassé)");
				out.println("ERREUR;Partage refusé : " + destinataire + " n'a plus assez d'espace de stockage");
				return;
			}
			journal.ecrire(user + " : partage de " + nom + " vers " + destinataire + " (" + octets.length + " octets)");
			out.println("SHARE;true");

			// Le serveur relaie le partage : on prévient le destinataire s'il est connecté
			ArrayList<Connexion> connexionsDestinataire = storage.getConnexionsDe(destinataire);
			for (Connexion autre : connexionsDestinataire) {
				autre.getOut().println("SHARED;" + user + ";" + nomPartage);
				envoieListe(autre.getOut(), destinataire);
			}
		} else {
			System.out.println("[Serveur] message lu : " + parties[1]);
		}
	}

	/**
	 * Commandes d'information, réservées aux clients connectés :
	 * <ul>
	 * <li>QUOTA : renvoie "QUOTA;octetsUtilisés;octetsMax" (pour le graphique de l'espace)</li>
	 * <li>USERS;recherche : renvoie "USERS;recherche;nom1;nom2;..." avec les comptes dont le nom
	 * contient la recherche (pour proposer des destinataires de partage)</li>
	 * </ul>
	 * @param id l'identifiant de la connexion
	 * @param parties le message découpé
	 */
	private void informations(Integer id, String[] parties) {
		Connexion connexion = storage.getConnexion(id);
		PrintWriter out = connexion.getOut();
		String user = connexion.getUser();
		if (user == null) {
			journal.ecrire("Client " + id + " : " + parties[1] + " refusé (pas connecté)");
			out.println("ERREUR;Vous n'êtes pas connecté");
			return;
		}
		if (parties[1].equals("QUOTA")) {
			out.println("QUOTA;" + storage.tailleUtilisee(user) + ";" + Configs.QUOTA);
		} else {
			// Recherche vide : on ne propose personne (on ne donne pas la liste de tous les comptes)
			String recherche = parties.length >= 3 ? parties[2].trim().toLowerCase() : "";
			String message = "USERS;" + recherche;
			if (!recherche.isEmpty()) {
				for (String nom : storage.chercheUtilisateurs(recherche, user, Configs.SUGGESTIONS_MAX)) {
					message += ";" + nom;
				}
			}
			out.println(message);
		}
	}

	/**
	 * @param user le nom d'utilisateur
	 * @return l'espace utilisé, par exemple "12,3 Mo utilisés sur 20 Mo"
	 */
	private String texteQuota(String user) {
		double utilise = storage.tailleUtilisee(user) / (1024.0 * 1024.0);
		long quota = Configs.QUOTA / (1024 * 1024);
		return String.format("%.1f Mo utilisés sur %d Mo", utilise, quota);
	}

	/**
	 * Envoie au client la liste de ses fichiers.
	 * @param out le flux de sortie du client
	 * @param user le nom d'utilisateur
	 */
	private void envoieListe(PrintWriter out, String user) {
		String message = "LIST";
		for (String nom : storage.getNomsFichiers(user)) {
			message += ";" + nom;
		}
		out.println(message);
	}

	@Override
	public void windowOpened(WindowEvent e) {
	}

	@Override
	public void windowClosing(WindowEvent e) {
		journal.ecrire("Serveur arrêté");
		try {
			server.close();
		} catch (IOException e1) {
			System.err.println("Erreur lors de la fermeture du serveur");
		}
		System.exit(0);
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
	 * Lance le serveur.
	 * @param args non utilisés
	 */
	public static void main(String[] args) {
		new Serveur();
	}
}
