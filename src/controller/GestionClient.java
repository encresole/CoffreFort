package controller;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

import main.Serveur;
import model.Configs;
import model.Connexion;

public class GestionClient extends Thread {
	private Socket client;
	private Integer id;
	private Serveur serveur;

	public GestionClient(Socket client, Serveur serveur) {
		this.client = client;
		this.serveur = serveur;
	}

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

	// Lit une ligne caractère par caractère en limitant sa taille.
	// Si la ligne est trop longue, on ignore la suite, on prévient le client
	// et on renvoie une ligne vide (qui ne sera pas interprétée).
	// Renvoie null quand le client s'est déconnecté.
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