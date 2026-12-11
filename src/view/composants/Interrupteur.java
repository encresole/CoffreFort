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
 * Interrupteur marche/arrêt façon iOS : la pastille glisse et le fond se colore en douceur.
 */
public class Interrupteur extends JComponent {
	private static final long serialVersionUID = 1L;

	private boolean actif;
	private final ValeurAnimee position;
	private Consumer<Boolean> action;

	/**
	 * @param actif l'état de départ
	 */
	public Interrupteur(boolean actif) {
		this.actif = actif;
		this.position = new ValeurAnimee(this, actif ? 1 : 0, 260);
		setOpaque(false);
		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				setActif(!Interrupteur.this.actif);
				if (action != null) action.accept(Interrupteur.this.actif);
			}
		});
	}

	/**
	 * @param action appelée avec le nouvel état quand l'utilisateur clique
	 */
	public void setAction(Consumer<Boolean> action) {
		this.action = action;
	}

	/**
	 * @param oui le nouvel état (la pastille glisse)
	 */
	public void setActif(boolean oui) {
		actif = oui;
		position.vers(oui ? 1 : 0);
	}

	/**
	 * @return l'état actuel
	 */
	public boolean estActif() {
		return actif;
	}

	@Override
	public Dimension getPreferredSize() {
		return new Dimension(46, 28);
	}

	@Override
	public Dimension getMaximumSize() {
		return getPreferredSize();
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		Theme.lisse(g2);
		double p = position.get();
		g2.setColor(Theme.melange(new Color(0x2A, 0x1B, 0x16, 40), Theme.accent(), p));
		g2.fill(new RoundRectangle2D.Double(0, 0, 46, 28, 28, 28));
		double x = 2 + p * 18;
		g2.setColor(new Color(0, 0, 0, 35));
		g2.fill(new Ellipse2D.Double(x, 3.5, 24, 24));
		g2.setColor(Color.WHITE);
		g2.fill(new Ellipse2D.Double(x, 2, 24, 24));
		g2.dispose();
	}
}
