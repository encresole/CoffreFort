package view.composants;

import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.JComponent;
import javax.swing.JPanel;

/**
 * Enveloppe un composant pour le faire apparaître en fondu en montant légèrement.
 * En lançant plusieurs apparitions avec des délais croissants, on obtient un effet « cascade ».
 */
public class Apparition extends JPanel {
	private static final long serialVersionUID = 1L;

	private double avancement = 1;
	private final int distance;

	/**
	 * @param contenu le composant à faire apparaître
	 * @param distance la distance parcourue en montant, en pixels
	 */
	public Apparition(JComponent contenu, int distance) {
		super(new BorderLayout());
		this.distance = distance;
		setOpaque(false);
		add(contenu, BorderLayout.CENTER);
	}

	/**
	 * Lance l'apparition.
	 * @param attente le délai avant de commencer, en millisecondes
	 */
	public void lancer(int attente) {
		avancement = 0;
		repaint();
		Animation.lancer(650, attente, false, t -> {
			avancement = t;
			repaint();
		}, null);
	}

	/**
	 * Lance l'apparition de plusieurs composants, l'un après l'autre.
	 * @param pas le délai entre deux composants, en millisecondes
	 * @param apparitions les composants, dans l'ordre
	 */
	public static void cascade(int pas, Apparition... apparitions) {
		for (int i = 0; i < apparitions.length; i++) apparitions[i].lancer(i * pas);
	}

	@Override
	public void paint(Graphics g) {
		if (avancement >= 1) {
			super.paint(g);
			return;
		}
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setComposite(AlphaComposite.SrcOver.derive((float) Math.max(0, Math.min(1, avancement))));
		g2.translate(0, (1 - avancement) * distance);
		super.paint(g2);
		g2.dispose();
	}
}
