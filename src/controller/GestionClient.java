package controller;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

import main.Serveur;
import model.Configs;
import model.Connexion;

/**
 * Thread du serveur dédié à un client : le serveur en lance un par connexion,
 * ce qui permet de gérer plusieurs clients en même temps.
 * <p>
 * Il lit les messages du client ligne par ligne et les transmet à {@link Serveur#interprete(String)}.
 */
public class GestionClient extends Thread {
	private Socket client;
	private Integer id;
	private Serveur serveur;

	/**
	 * @param client la socket TLS du client
	 * @param serveur le serveur qui traite les messages
	 */
	public GestionClient(Socket client, Serveur serveur) {
		this.client = client;
		this.serveur = serveur;
	}

	/**
	 * Enregistre la connexion, envoie son identifiant au client puis lit ses messages
	 * jusqu'à la déconnexion. Un message qui ne commence pas par l'identifiant de cette
	 * connexion est ignoré (un client ne peut pas se faire passer pour un autre).
	 */
	@Override
	public void run() {
		try { 
			BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream()));
			PrintWriter out = new PrintWriter(client.getOutputStream(), true);
			id = serveur.storage.addConnexion(new Connexion(client, in, out));
			out.println("ID;" + id);
			serveur.ui.ajouteClient(id);
			serveur.journal.ecrire("Client " + id + " : nouvelle connexion depuis " + client.getInetAddress().getHostAddress());
			String message = lireLigne(in, out);
			while (message != null) {
				if (message.startsWith(id + ";")) serveur.interprete(message);
				message = lireLigne(in, out);
			}
		} catch (IOException e) {
			System.err.println("[Serveur] Connexion perdue : " + e.getMessage() + "\nId client : " + id);
			serveur.journal.ecrire("Client " + id + " : erreur de connexion (" + e.getMessage() + ")");
		} finally {
			if (id != null) {
				String user = serveur.storage.getConnexion(id).getUser();
				if (user == null) {
					serveur.journal.ecrire("Client " + id + " : déconnexion");
				} else {
					serveur.journal.ecrire("Client " + id + " : déconnexion (" + user + ")");
				}
				serveur.storage.removeConnexion(id);
				serveur.ui.retireClient(id);
			}
		}
	}

	/**
	 * Lit une ligne caractère par caractère en limitant sa taille à {@link Configs#TAILLE_MAX_TRAME}.
	 * Si la ligne est trop longue, la suite est ignorée, le client est prévenu et
	 * une ligne vide (qui ne sera pas interprétée) est renvoyée.
	 * @param in le flux d'entrée du client
	 * @param out le flux de sortie du client, pour le prévenir en cas de trame trop longue
	 * @return la ligne lue, ou null si le client s'est déconnecté
	 * @throws IOException si la connexion est coupée
	 */
	private String lireLigne(BufferedReader in, PrintWriter out) throws IOException {
		StringBuilder ligne = new StringBuilder();
		boolean tropLongue = false;

		int caractere = in.read();
		if (caractere == -1) {
			return null;
		}
		while (caractere != -1 && caractere != '\n') {
			if (ligne.length() >= Configs.TAILLE_MAX_TRAME) {
				tropLongue = true;
			} else if (caractere != '\r') {
				ligne.append((char) caractere);
			}
			caractere = in.read();
		}

		if (tropLongue) {
			serveur.journal.ecrire("Client " + id + " : trame trop volumineuse rejetée");
			out.println("ERREUR;Message trop volumineux, il a été rejeté");
			return "";
		}
		return ligne.toString();
	}
}