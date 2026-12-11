package view.composants;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;

import javax.swing.JComponent;

/**
 * Contrôle segmenté (« Tout | Images | Vidéos » dans la vidéo de référence) : une pastille
 * sombre glisse sous l'option choisie.
 */
public class Segment extends JComponent {
	private static final long serialVersionUID = 1L;

	private final String[] options;
	private int choix = 0;
	private final ValeurAnimee position = new ValeurAnimee(this, 0, 320);
	private Consumer<Integer> action;

	/**
	 * @param options les textes des options
	 */
	public Segment(String... options) {
		this.options = options;
		setOpaque(false);
		setFont(Theme.moyen(12.5f));
		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		addMouseListener(new MouseAdapter() {
			@Override
			public void mousePressed(MouseEvent e) {
				int x = 4;
				for (int i = 0; i < options.length; i++) {
					int largeur = largeurOption(i);
					if (e.getX() >= x && e.getX() < x + largeur) {
						setChoix(i);
						if (action != null) action.accept(i);
						return;
					}
					x += largeur;
				}
			}
		});
	}

	/**
	 * @param action appelée avec le numéro de l'option choisie
	 */
	public void setAction(Consumer<Integer> action) {
		this.action = action;
	}

	/**
	 * @param i le numéro de l'option à sélectionner (la pastille glisse jusqu'à elle)
	 */
	public void setChoix(int i) {
		choix = i;
		position.vers(i);
	}

	/**
	 * @return le numéro de l'option choisie
	 */
	public int getChoix() {
		return choix;
	}

	/**
	 * @param i le numéro d'une option
	 * @return sa largeur en pixels
	 */
	private int largeurOption(int i) {
		return getFontMetrics(getFont()).stringWidth(options[i]) + 28;
	}

	@Override
	public Dimension getPreferredSize() {
		int largeur = 8;
		for (int i = 0; i < options.length; i++) largeur += largeurOption(i);
		return new Dimension(largeur, 34);
	}

	@Override
	public Dimension getMaximumSize() {
		return getPreferredSize();
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		Theme.lisse(g2);
		int h = getHeight();
		g2.setColor(new Color(255, 255, 255, 140));
		g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), h, h, h));

		// Position de la pastille : interpolation entre les deux options voisines
		double p = position.get();
		int bas = (int) Math.floor(p);
		int haut = Math.min(options.length - 1, bas + 1);
		double t = p - bas;
		double x1 = 4, x2 = 4;
		for (int i = 0; i < bas; i++) x1 += largeurOption(i);
		for (int i = 0; i < haut; i++) x2 += largeurOption(i);
		double x = x1 + (x2 - x1) * t;
		double largeur = largeurOption(bas) + (largeurOption(haut) - largeurOption(bas)) * t;
		g2.setColor(Theme.PILULE_SOMBRE);
		g2.fill(new RoundRectangle2D.Double(x, 4, largeur, h - 8, h - 8, h - 8));

		g2.setFont(getFont());
		FontMetrics fm = g2.getFontMetrics();
		int xo = 4;
		for (int i = 0; i < options.length; i++) {
			int lo = largeurOption(i);
			double proche = Math.max(0, 1 - Math.abs(p - i));
			g2.setColor(Theme.melange(Theme.ENCRE_DOUCE, Color.WHITE, proche));
			g2.drawString(options[i], xo + (lo - fm.stringWidth(options[i])) / 2, (h - fm.getHeight()) / 2 + fm.getAscent());
			xo += lo;
		}
		g2.dispose();
	}
}
