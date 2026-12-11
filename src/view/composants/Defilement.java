package view.composants;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.geom.RoundRectangle2D;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.Timer;
import javax.swing.plaf.basic.BasicScrollBarUI;

/**
 * Zone qui défile, transparente, avec une barre fine et discrète et un défilement
 * fluide à la molette (la page glisse au lieu de sauter).
 */
public class Defilement extends JScrollPane {
	private static final long serialVersionUID = 1L;

	private double cible = -1;
	private Timer timer;

	/**
	 * @param contenu le composant à faire défiler
	 */
	public Defilement(JComponent contenu) {
		super(new Enveloppe(contenu), VERTICAL_SCROLLBAR_AS_NEEDED, HORIZONTAL_SCROLLBAR_NEVER);
		setOpaque(false);
		getViewport().setOpaque(false);
		contenu.setOpaque(false);
		setBorder(BorderFactory.createEmptyBorder());
		setViewportBorder(null);
		getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
		JScrollBar barre = getVerticalScrollBar();
		barre.setOpaque(false);
		barre.setPreferredSize(new Dimension(10, 0));
		barre.setUI(new BarreFine());
		setWheelScrollingEnabled(false);

		// Défilement fluide : chaque cran de molette déplace une cible, la vue la rejoint en douceur
		addMouseWheelListener(e -> {
			JViewport vue = getViewport();
			int max = Math.max(0, vue.getViewSize().height - vue.getExtentSize().height);
			if (cible < 0 || timer == null || !timer.isRunning()) cible = vue.getViewPosition().y;
			cible = Math.max(0, Math.min(max, cible + e.getPreciseWheelRotation() * 90));
			if (timer == null) {
				timer = new Timer(Animation.DELAI, ev -> {
					Point p = getViewport().getViewPosition();
					double ecart = cible - p.y;
					if (Math.abs(ecart) < 1) {
						getViewport().setViewPosition(new Point(p.x, (int) Math.round(cible)));
						timer.stop();
					} else {
						getViewport().setViewPosition(new Point(p.x, (int) Math.round(p.y + ecart * 0.22)));
					}
				});
			}
			if (Animation.actives()) {
				timer.start();
			} else {
				vue.setViewPosition(new Point(0, (int) cible));
			}
		});
	}

	/**
	 * Enveloppe du contenu : elle prend toujours la largeur visible (pas de défilement horizontal),
	 * seule la hauteur peut dépasser.
	 */
	private static class Enveloppe extends javax.swing.JPanel implements javax.swing.Scrollable {
		private static final long serialVersionUID = 1L;

		/**
		 * @param contenu le composant à envelopper
		 */
		Enveloppe(JComponent contenu) {
			super(new java.awt.BorderLayout());
			setOpaque(false);
			add(contenu, java.awt.BorderLayout.CENTER);
		}

		@Override
		public Dimension getPreferredScrollableViewportSize() {
			return getPreferredSize();
		}

		@Override
		public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
			return 40;
		}

		@Override
		public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
			return visible.height;
		}

		@Override
		public boolean getScrollableTracksViewportWidth() {
			return true;
		}

		@Override
		public boolean getScrollableTracksViewportHeight() {
			// Si le contenu est plus petit que la zone visible, il la remplit (pour centrer un « état vide »)
			return getParent() != null && getPreferredSize().height < getParent().getHeight();
		}
	}

	/**
	 * Apparence de la barre de défilement : une simple pilule translucide, sans flèches.
	 */
	private static class BarreFine extends BasicScrollBarUI {
		@Override
		protected JButton createDecreaseButton(int orientation) {
			return sansBouton();
		}

		@Override
		protected JButton createIncreaseButton(int orientation) {
			return sansBouton();
		}

		/**
		 * @return un bouton invisible de taille nulle
		 */
		private JButton sansBouton() {
			JButton bouton = new JButton();
			bouton.setPreferredSize(new Dimension(0, 0));
			return bouton;
		}

		@Override
		protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
		}

		@Override
		protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
			if (r.isEmpty()) return;
			Graphics2D g2 = (Graphics2D) g.create();
			Theme.lisse(g2);
			g2.setColor(new Color(0x2A, 0x1B, 0x16, isThumbRollover() ? 110 : 60));
			g2.fill(new RoundRectangle2D.Double(r.x + 3, r.y + 2, r.width - 6, r.height - 4, 6, 6));
			g2.dispose();
		}
	}
}
