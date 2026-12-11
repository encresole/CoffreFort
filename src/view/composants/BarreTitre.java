package view.composants;

import java.awt.AWTEvent;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Barre de titre maison pour une fenêtre sans bordure : trois pastilles (fermer, réduire,
 * agrandir) comme sur macOS, et on peut déplacer la fenêtre en la faisant glisser.
 * Un double-clic agrandit ou restaure la fenêtre.
 */
public class BarreTitre extends JPanel {
	private static final long serialVersionUID = 1L;

	private final JFrame fenetre;
	private Point depart;

	/**
	 * @param fenetre la fenêtre à contrôler
	 */
	public BarreTitre(JFrame fenetre) {
		super(new FlowLayout(FlowLayout.LEFT, 8, 0));
		this.fenetre = fenetre;
		setOpaque(false);
		setBorder(BorderFactory.createEmptyBorder(14, 12, 0, 0));
		add(new Pastille(new Color(0xFF5F57), 0));
		add(new Pastille(new Color(0xFEBC2E), 1));
		add(new Pastille(new Color(0x28C840), 2));

		MouseAdapter glisser = new MouseAdapter() {
			@Override
			public void mousePressed(MouseEvent e) {
				depart = e.getPoint();
			}

			@Override
			public void mouseDragged(MouseEvent e) {
				if (depart == null || fenetre.getExtendedState() == Frame.MAXIMIZED_BOTH) return;
				Point ecran = e.getLocationOnScreen();
				fenetre.setLocation(ecran.x - depart.x, ecran.y - depart.y);
			}

			@Override
			public void mouseClicked(MouseEvent e) {
				if (e.getClickCount() == 2) basculeAgrandi();
			}
		};
		addMouseListener(glisser);
		addMouseMotionListener(glisser);
	}

	@Override
	public Dimension getPreferredSize() {
		return new Dimension(super.getPreferredSize().width, 40);
	}

	/**
	 * Agrandit la fenêtre en plein écran, ou la remet à sa taille d'avant.
	 */
	private void basculeAgrandi() {
		if (fenetre.getExtendedState() == Frame.MAXIMIZED_BOTH) {
			fenetre.setExtendedState(Frame.NORMAL);
		} else {
			fenetre.setExtendedState(Frame.MAXIMIZED_BOTH);
		}
	}

	/**
	 * Une des trois pastilles de couleur. Au survol, on voit son symbole.
	 */
	private class Pastille extends JComponent {
		private static final long serialVersionUID = 1L;
		private final Color couleur;
		private final int role;
		private boolean survol = false;

		/**
		 * @param couleur la couleur de la pastille
		 * @param role 0 = fermer, 1 = réduire, 2 = agrandir
		 */
		Pastille(Color couleur, int role) {
			this.couleur = couleur;
			this.role = role;
			setPreferredSize(new Dimension(13, 13));
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			addMouseListener(new MouseAdapter() {
				@Override
				public void mouseEntered(MouseEvent e) {
					survol = true;
					BarreTitre.this.repaint();
				}

				@Override
				public void mouseExited(MouseEvent e) {
					survol = false;
					BarreTitre.this.repaint();
				}

				@Override
				public void mouseClicked(MouseEvent e) {
					if (role == 0) {
						fenetre.dispatchEvent(new WindowEvent(fenetre, WindowEvent.WINDOW_CLOSING));
					} else if (role == 1) {
						fenetre.setState(Frame.ICONIFIED);
					} else {
						basculeAgrandi();
					}
				}
			});
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			Theme.lisse(g2);
			g2.setColor(couleur);
			g2.fill(new Ellipse2D.Double(0, 0, 12.5, 12.5));
			// On montre les symboles dès qu'on survole une des trois pastilles (comme sur macOS)
			boolean montrer = false;
			for (java.awt.Component c : BarreTitre.this.getComponents()) {
				if (c instanceof Pastille && ((Pastille) c).survol) montrer = true;
			}
			if (montrer) {
				g2.setColor(new Color(0, 0, 0, 140));
				g2.setStroke(new java.awt.BasicStroke(1.3f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
				if (role == 0) {
					g2.draw(new Line2D.Double(4, 4, 8.5, 8.5));
					g2.draw(new Line2D.Double(8.5, 4, 4, 8.5));
				} else if (role == 1) {
					g2.draw(new Line2D.Double(3.5, 6.25, 9, 6.25));
				} else {
					g2.draw(new Line2D.Double(3.5, 6.25, 9, 6.25));
					g2.draw(new Line2D.Double(6.25, 3.5, 6.25, 9));
				}
			}
			g2.dispose();
		}
	}

	/**
	 * Permet de redimensionner une fenêtre sans bordure en tirant sur ses bords
	 * (le curseur change quand on approche d'un bord).
	 * @param fenetre la fenêtre
	 * @param tailleMin la taille minimale
	 */
	public static void activerRedimensionnement(JFrame fenetre, Dimension tailleMin) {
		final int bord = 7;
		final int[] mode = { 0 };
		final Rectangle[] depart = { null };
		final Point[] souris = { null };
		Toolkit.getDefaultToolkit().addAWTEventListener(evenement -> {
			MouseEvent e = (MouseEvent) evenement;
			if (SwingUtilities.getWindowAncestor(e.getComponent()) != fenetre && e.getComponent() != fenetre) return;
			if (fenetre.getExtendedState() == Frame.MAXIMIZED_BOTH) return;
			Point p = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), fenetre);
			int w = fenetre.getWidth();
			int h = fenetre.getHeight();
			if (e.getID() == MouseEvent.MOUSE_MOVED) {
				int m = 0;
				if (p.x >= w - bord) m |= 1;
				if (p.y >= h - bord) m |= 2;
				if (p.x <= bord) m |= 4;
				int[] curseurs = { -1, Cursor.E_RESIZE_CURSOR, Cursor.S_RESIZE_CURSOR, Cursor.SE_RESIZE_CURSOR,
						Cursor.W_RESIZE_CURSOR, -1, Cursor.SW_RESIZE_CURSOR, -1 };
				if (m != 0 && curseurs[m] >= 0) {
					fenetre.getRootPane().setCursor(Cursor.getPredefinedCursor(curseurs[m]));
				} else if (mode[0] == 0) {
					fenetre.getRootPane().setCursor(Cursor.getDefaultCursor());
				}
			} else if (e.getID() == MouseEvent.MOUSE_PRESSED) {
				int m = 0;
				if (p.x >= w - bord) m |= 1;
				if (p.y >= h - bord) m |= 2;
				if (p.x <= bord) m |= 4;
				mode[0] = m;
				depart[0] = fenetre.getBounds();
				souris[0] = e.getLocationOnScreen();
			} else if (e.getID() == MouseEvent.MOUSE_DRAGGED && mode[0] != 0) {
				Point maintenant = e.getLocationOnScreen();
				int dx = maintenant.x - souris[0].x;
				int dy = maintenant.y - souris[0].y;
				Rectangle r = new Rectangle(depart[0]);
				if ((mode[0] & 1) != 0) r.width = Math.max(tailleMin.width, depart[0].width + dx);
				if ((mode[0] & 2) != 0) r.height = Math.max(tailleMin.height, depart[0].height + dy);
				if ((mode[0] & 4) != 0) {
					r.width = Math.max(tailleMin.width, depart[0].width - dx);
					r.x = depart[0].x + depart[0].width - r.width;
				}
				fenetre.setBounds(r);
				fenetre.validate();
			} else if (e.getID() == MouseEvent.MOUSE_RELEASED) {
				mode[0] = 0;
			}
		}, AWTEvent.MOUSE_EVENT_MASK | AWTEvent.MOUSE_MOTION_EVENT_MASK);
	}
}
