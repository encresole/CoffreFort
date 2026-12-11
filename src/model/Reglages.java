package model;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.Properties;

/**
 * Préférences d'un utilisateur, gardées sur son poste (jamais envoyées au serveur) :
 * couleur d'accent, transparence de la fenêtre, animations, photo de profil.
 * <p>
 * Elles sont enregistrées dans le dossier {@link Configs#DOSSIER_CLES}, dans un fichier
 * .properties (des lignes « clé=valeur »).
 */
public class Reglages {
	private final Properties valeurs = new Properties();
	private final Path fichier;
	private final Path photo;

	/**
	 * Charge les préférences d'un utilisateur (ou les valeurs par défaut).
	 * @param user le nom d'utilisateur
	 */
	public Reglages(String user) {
		String base = Base64.getUrlEncoder().withoutPadding().encodeToString(user.getBytes(StandardCharsets.UTF_8));
		fichier = Paths.get(Configs.DOSSIER_CLES, base + ".reglages");
		photo = Paths.get(Configs.DOSSIER_CLES, base + ".photo.png");
		if (Files.exists(fichier)) {
			try (InputStream entree = Files.newInputStream(fichier)) {
				valeurs.load(entree);
			} catch (IOException e) {
				System.err.println("[Client] Réglages illisibles, valeurs par défaut utilisées");
			}
		}
	}

	/**
	 * @return le numéro de la couleur d'accent choisie
	 */
	public int getAccent() {
		return Integer.parseInt(valeurs.getProperty("accent", "0"));
	}

	/**
	 * @param numero le numéro de la couleur d'accent
	 */
	public void setAccent(int numero) {
		valeurs.setProperty("accent", String.valueOf(numero));
		enregistre();
	}

	/**
	 * @return l'opacité du fond de la fenêtre (de 0.4 à 1)
	 */
	public float getOpacite() {
		return Float.parseFloat(valeurs.getProperty("opacite", "0.92"));
	}

	/**
	 * @param opacite l'opacité du fond de la fenêtre
	 */
	public void setOpacite(float opacite) {
		valeurs.setProperty("opacite", String.valueOf(opacite));
		enregistre();
	}

	/**
	 * @return true si les animations sont activées
	 */
	public boolean getAnimations() {
		return Boolean.parseBoolean(valeurs.getProperty("animations", "true"));
	}

	/**
	 * @param oui true pour activer les animations
	 */
	public void setAnimations(boolean oui) {
		valeurs.setProperty("animations", String.valueOf(oui));
		enregistre();
	}

	/**
	 * @return true si les halos du fond bougent
	 */
	public boolean getFondAnime() {
		return Boolean.parseBoolean(valeurs.getProperty("fondAnime", "true"));
	}

	/**
	 * @param oui true pour faire bouger les halos du fond
	 */
	public void setFondAnime(boolean oui) {
		valeurs.setProperty("fondAnime", String.valueOf(oui));
		enregistre();
	}

	/**
	 * @return le chemin de la photo de profil (le fichier n'existe pas forcément)
	 */
	public Path getCheminPhoto() {
		return photo;
	}

	/**
	 * Écrit les préférences sur le disque.
	 */
	private void enregistre() {
		try {
			Files.createDirectories(fichier.getParent());
			try (OutputStream sortie = Files.newOutputStream(fichier)) {
				valeurs.store(sortie, "Préférences du client CoffreFort");
			}
		} catch (IOException e) {
			System.err.println("[Client] Impossible d'enregistrer les réglages : " + e.getMessage());
		}
	}
}
