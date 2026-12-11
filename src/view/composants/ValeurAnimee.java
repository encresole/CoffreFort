package view.composants;

import java.awt.Component;

import javax.swing.Timer;

/**
 * Un nombre qui glisse en douceur vers une nouvelle valeur au lieu de sauter d'un coup.
 * À chaque image, le composant lié est redessiné.
 * <p>
 * Exemple : l'éclairage d'un bouton survolé passe de 0 à 1 en 180 ms.
 */
public class ValeurAnimee {
	private final Component composant;
	private final int duree;
	private double valeur;
	private double depart;
	private double cible;
	private Timer timer;

	/**
	 * @param composant le composant à redessiner quand la valeur change
	 * @param initiale la valeur de départ
	 * @param duree la durée d'un changement, en millisecondes
	 */
	public ValeurAnimee(Component composant, double initiale, int duree) {
		this.composant = composant;
		this.valeur = initiale;
		this.cible = initiale;
		this.duree = duree;
	}

	/**
	 * Fait glisser la valeur vers une cible.
	 * @param nouvelleCible la valeur à atteindre
	 */
	public void vers(double nouvelleCible) {
		if (nouvelleCible == cible) return;
		cible = nouvelleCible;
		depart = valeur;
		if (timer != null) timer.stop();
		timer = Animation.lancer(duree, t -> {
			valeur = depart + (cible - depart) * t;
			composant.repaint();
		}, null);
	}

	/**
	 * Change la valeur tout de suite, sans animation.
	 * @param v la nouvelle valeur
	 */
	public void fixe(double v) {
		if (timer != null) timer.stop();
		valeur = v;
		cible = v;
		composant.repaint();
	}

	/**
	 * @return la valeur actuelle (en cours d'animation)
	 */
	public double get() {
		return valeur;
	}

	/**
	 * @return la valeur visée
	 */
	public double cible() {
		return cible;
	}
}
