package view.composants;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.JComponent;
import javax.swing.JLayeredPane;
import javax.swing.JRootPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/**
 * Fenêtre « modale » dessinée par-dessus la page : le fond s'assombrit, puis la carte
 * apparaît au centre en grandissant légèrement (effet ressort). Échap ou un clic à
 * côté de la carte la referme.
 * <p>
 * Elle est posée dans le {@link JLayeredPane} de la fenêtre, au-dessus de tout le reste.
 */
public class Superposition extends JComponent {
	private static final long serialVersionUID = 1L;

	private final JComponent carte;
	private final JLayeredPane calques;
	private final JRootPane racine;
	private double apparition = 0;
	private Runnable aLaFermeture;
	private boolean fermee = false;
	private final ComponentAdapter suiviTaille;
	private double haut = -1;

	/**
	 * @param racine la racine de la fenêtre où afficher la superposition
	 * @param carte le contenu, centré (en général un {@link Verre} de style FLOTTANT)
	 */
	private Superposition(JRootPane racine, JComponent carte) {
		this.racine = racine;
		this.calques = racine.getLayeredPane();
		this.carte = carte;
		setLayout(null);
		add(carte);
		// Un clic sur le fond (pas sur la carte) ferme la superposition
		addMouseListener(new MouseAdapter() {
			@Override
			public void mousePressed(MouseEvent e) {
				if (!carte.getBounds().contains(e.getPoint())) fermer();
			}
		});
		suiviTaille = new ComponentAdapter() {
			@Override
			public void componentResized(ComponentEvent e) {
				setBounds(0, 0, calques.getWidth(), calques.getHeight());
				revalidate();
			}
		};
	}

	/**
	 * Ouvre une superposition au-dessus d'un composant de la fenêtre.
	 * @param dans n'importe quel composant de la fenêtre
	 * @param carte le contenu à afficher au centre
	 * @return la superposition ouverte
	 */
	public static Superposition ouvrir(JComponent dans, JComponent carte) {
		JRootPane racine = SwingUtilities.getRootPane(dans);
		Superposition s = new Superposition(racine, carte);
		s.calques.add(s, JLayeredPane.MODAL_LAYER);
		s.setBounds(0, 0, s.calques.getWidth(), s.calques.getHeight());
		s.calques.addComponentListener(s.suiviTaille);
		racine.registerKeyboardAction(e -> s.fermer(), "fermer-superposition",
				KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
		s.validate(); // met en page la carte et tout son contenu tout de suite
		Animation.lancer(380, 0, true, t -> {
			s.apparition = t;
			s.repaint();
		}, null);
		return s;
	}

	/**
	 * @param action appelée une fois la superposition fermée (peut être null)
	 */
	public void setAction(Runnable action) {
		aLaFermeture = action;
	}

	/**
	 * Ferme la superposition en douceur (fondu), puis la retire de la fenêtre.
	 */
	public void fermer() {
		if (fermee) return;
		fermee = true;
		racine.unregisterKeyboardAction(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0));
		final double depart = Math.min(1, apparition);
		Animation.lancer(200, t -> {
			apparition = depart * (1 - t);
			repaint();
		}, () -> {
			calques.removeComponentListener(suiviTaille);
			calques.remove(this);
			calques.repaint();
			if (aLaFermeture != null) aLaFermeture.run();
		});
	}

	/**
	 * Place la carte en haut plutôt qu'au centre (pour une liste qui s'allonge sans sauter).
	 * @param fraction la position du haut de la carte, en fraction de la hauteur (par exemple 0.12)
	 */
	public void ancrerEnHaut(double fraction) {
		haut = fraction;
		revalidate();
	}

	@Override
	public void doLayout() {
		Dimension d = carte.getPreferredSize();
		int w = Math.min(d.width, getWidth() - 40);
		int h = Math.min(d.height, getHeight() - 40);
		int y = haut < 0 ? (getHeight() - h) / 2 : Math.min((int) (getHeight() * haut), getHeight() - h - 20);
		carte.setBounds((getWidth() - w) / 2, Math.max(20, y), w, h);
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		float a = (float) Math.max(0, Math.min(1, apparition));
		// Le fond flou de la fenêtre, puis un voile sombre : la page derrière s'efface
		if (Fond.get() != null) {
			g2.setComposite(AlphaComposite.SrcOver.derive(a * 0.55f));
			Fond.get().peindreDerriere(g2, this);
		}
		g2.setComposite(AlphaComposite.SrcOver);
		g2.setColor(new Color(20, 10, 8, (int) (110 * a)));
		g2.fillRect(0, 0, getWidth(), getHeight());
		g2.dispose();
	}

	@Override
	protected void paintChildren(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		double a = Math.max(0, Math.min(1, apparition));
		double echelle = 0.92 + 0.08 * apparition;
		double cx = carte.getX() + carte.getWidth() / 2.0;
		double cy = carte.getY() + carte.getHeight() / 2.0;
		g2.translate(cx, cy + (1 - apparition) * 16);
		g2.scale(echelle, echelle);
		g2.translate(-cx, -cy);
		g2.setComposite(AlphaComposite.SrcOver.derive((float) a));
		super.paintChildren(g2);
		g2.dispose();
	}
}
