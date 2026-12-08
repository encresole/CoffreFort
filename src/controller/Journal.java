package controller;

import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import view.ServeurUI;

// Journal du serveur : chaque événement est ajouté à la fin du fichier (jamais écrasé)
// et affiché dans la fenêtre du serveur.
// On n'y écrit jamais de mot de passe ni de contenu de fichier.
public class Journal {
	private String cheminFichier;
	private ServeurUI ui;
	private DateTimeFormatter format = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

	public Journal(String cheminFichier) {
		this.cheminFichier = cheminFichier;
	}

	public void setUI(ServeurUI ui) {
		this.ui = ui;
	}

	// synchronized : plusieurs threads clients peuvent écrire en même temps
	public synchronized void ecrire(String evenement) {
		String ligne = LocalDateTime.now().format(format) + " | " + evenement;
		System.out.println("[Journal] " + ligne);

		// true = ajout à la fin du fichier
		try (FileWriter fichier = new FileWriter(cheminFichier, StandardCharsets.UTF_8, true)) {
			fichier.write(ligne + System.lineSeparator());
		} catch (IOException e) {
			System.err.println("[Journal] Impossible d'écrire dans " + cheminFichier + " : " + e.getMessage());
		}

		if (ui != null) {
			ui.ajouteLigneJournal(ligne);
		}
	}
}
