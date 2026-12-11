package view.composants;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;

import javax.swing.JComponent;

/**
 * Curseur horizontal (valeur entre 0 et 1) qu'on fait glisser à la souris.
 */
public class Curseur extends JComponent {
	private static final long serialVersionUID = 1L;

	private double valeur;
	private Consumer<Double> action;

	/**
	 * @param valeur la valeur de départ, entre 0 et 1
	 */
	public Curseur(double valeur) {
		this.valeur = valeur;
		setOpaque(false);
		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		MouseAdapter souris = new MouseAdapter() {
			@Override
			public void mousePressed(MouseEvent e) {
				deplace(e.getX());
			}

			@Override
			public void mouseDragged(MouseEvent e) {
				deplace(e.getX());
			}
		};
		addMouseListener(souris);
		addMouseMotionListener(souris);
	}

	/**
	 * @param action appelée avec la nouvelle valeur pendant que l'utilisateur fait glisser
	 */
	public void setAction(Consumer<Double> action) {
		this.action = action;
	}

	/**
	 * @param x la position de la souris
	 */
	private void deplace(int x) {
		if (!isEnabled()) return;
		valeur = Math.max(0, Math.min(1, (x - 10) / (double) (getWidth() - 20)));
		repaint();
		if (action != null) action.accept(valeur);
	}

	/**
	 * @param v la nouvelle valeur, entre 0 et 1 (sans prévenir l'écouteur)
	 */
	public void setValeur(double v) {
		valeur = Math.max(0, Math.min(1, v));
		repaint();
	}

	@Override
	public Dimension getPreferredSize() {
		return new Dimension(200, 24);
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		Theme.lisse(g2);
		int w = getWidth() - 20;
		int y = getHeight() / 2;
		g2.setColor(new Color(0x2A, 0x1B, 0x16, 30));
		g2.fill(new RoundRectangle2D.Double(10, y - 3, w, 6, 6, 6));
		g2.setColor(Theme.accent());
		g2.fill(new RoundRectangle2D.Double(10, y - 3, w * valeur, 6, 6, 6));
		double x = 10 + w * valeur;
		g2.setColor(new Color(0, 0, 0, 40));
		g2.fill(new Ellipse2D.Double(x - 10, y - 9, 20, 20));
		g2.setColor(Color.WHITE);
		g2.fill(new Ellipse2D.Double(x - 10, y - 10, 20, 20));
		g2.dispose();
	}
}
