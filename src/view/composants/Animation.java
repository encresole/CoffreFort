package view.composants;

import java.awt.Component;
import java.awt.Point;

import javax.swing.Timer;

/**
 * Petites animations à base de {@link Timer} Swing : à chaque « image » (environ 60 par seconde),
 * on calcule l'avancement entre 0 et 1, on le passe dans une courbe d'accélération et on
 * appelle une méthode qui met à jour l'affichage.
 * <p>
 * Tout se passe dans le thread de Swing, il n'y a donc pas de problème de concurrence.
 */
public final class Animation {

	/** Délai entre deux images, en millisecondes (environ 60 images par seconde). */
	public static final int DELAI = 16;

	/** false si l'utilisateur a désactivé les animations : elles se terminent alors tout de suite. */
	private static boolean actives = true;

	/**
	 * Ce qu'il faut faire à chaque image de l'animation.
	 */
	public interface Etape {
		/**
		 * @param t l'avancement, de 0 à 1, déjà passé dans la courbe
		 */
		void avance(double t);
	}

	private Animation() {
	}

	/**
	 * @param oui true pour animer l'interface, false pour des changements immédiats
	 */
	public static void setActives(boolean oui) {
		actives = oui;
	}

	/**
	 * @return true si les animations sont activées
	 */
	public static boolean actives() {
		return actives;
	}

	/**
	 * Courbe « sortie cubique » : rapide au début, très douce à la fin.
	 * @param t l'avancement brut (0 à 1)
	 * @return l'avancement adouci
	 */
	public static double douce(double t) {
		return 1 - Math.pow(1 - t, 3);
	}

	/**
	 * Courbe « ressort » : dépasse un peu la cible puis revient (effet élastique).
	 * @param t l'avancement brut (0 à 1)
	 * @return l'avancement avec rebond
	 */
	public static double ressort(double t) {
		double c1 = 1.4;
		double c3 = c1 + 1;
		return 1 + c3 * Math.pow(t - 1, 3) + c1 * Math.pow(t - 1, 2);
	}

	/**
	 * Lance une animation avec la courbe douce.
	 * @param duree la durée en millisecondes
	 * @param etape appelée à chaque image
	 * @param fin appelée à la fin (peut être null)
	 * @return le timer, pour pouvoir l'arrêter
	 */
	public static Timer lancer(int duree, Etape etape, Runnable fin) {
		return lancer(duree, 0, false, etape, fin);
	}

	/**
	 * Lance une animation.
	 * @param duree la durée en millisecondes
	 * @param attente le temps à attendre avant de commencer, en millisecondes
	 * @param avecRessort true pour la courbe avec rebond, false pour la courbe douce
	 * @param etape appelée à chaque image
	 * @param fin appelée à la fin (peut être null)
	 * @return le timer, pour pouvoir l'arrêter
	 */
	public static Timer lancer(int duree, int attente, boolean avecRessort, Etape etape, Runnable fin) {
		final long debut = System.nanoTime() + attente * 1_000_000L;
		final int vraieDuree = actives ? Math.max(1, duree) : 1;
		Timer timer = new Timer(DELAI, null);
		timer.addActionListener(e -> {
			double ecoule = (System.nanoTime() - debut) / 1_000_000.0;
			if (ecoule < 0) return;
			double t = Math.min(1, ecoule / vraieDuree);
			etape.avance(avecRessort ? ressort(t) : douce(t));
			if (t >= 1) {
				timer.stop();
				if (fin != null) fin.run();
			}
		});
		timer.setInitialDelay(0);
		timer.start();
		return timer;
	}

	/**
	 * Fait trembler un composant de gauche à droite (mot de passe refusé, par exemple).
	 * @param composant le composant à secouer
	 */
	public static void secouer(Component composant) {
		final Point depart = composant.getLocation();
		lancer(480, t -> {
			double amplitude = 10 * (1 - t);
			int decalage = (int) Math.round(Math.sin(t * Math.PI * 7) * amplitude);
			composant.setLocation(depart.x + decalage, depart.y);
		}, () -> composant.setLocation(depart));
	}
}
