package view.composants;

import java.awt.AlphaComposite;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Conteneur de pages (comme un CardLayout) qui anime le passage d'une page à l'autre :
 * l'ancienne page glisse et s'efface pendant que la nouvelle arrive en fondu.
 * <p>
 * Pendant l'animation, on dessine des « photos » des deux pages, puis on affiche
 * la vraie nouvelle page.
 */
public class Transitions extends JPanel {
	private static final long serialVersionUID = 1L;

	private final Map<String, JComponent> pages = new LinkedHashMap<String, JComponent>();
	private String courante;
	private BufferedImage imageAncienne;
	private BufferedImage imageNouvelle;
	private double avancement = 1;
	private int sens = 1;
	private Timer timer;

	/**
	 * Crée un conteneur vide et transparent.
	 */
	public Transitions() {
		super(null);
		setOpaque(false);
	}

	/**
	 * Ajoute une page (cachée tant qu'on ne l'affiche pas).
	 * @param nom le nom de la page
	 * @param page la page
	 */
	public void ajouter(String nom, JComponent page) {
		pages.put(nom, page);
		page.setVisible(courante == null);
		if (courante == null) courante = nom;
		add(page);
	}

	/**
	 * @return le nom de la page affichée
	 */
	public String getCourante() {
		return courante;
	}

	/**
	 * @param nom le nom d'une page
	 * @return la page, ou null
	 */
	public JComponent getPage(String nom) {
		return pages.get(nom);
	}

	/**
	 * Affiche une page avec une animation.
	 * @param nom le nom de la page à afficher
	 * @param versLaDroite true si la nouvelle page arrive par la droite (on « avance »)
	 */
	public void afficher(String nom, boolean versLaDroite) {
		JComponent nouvelle = pages.get(nom);
		if (nouvelle == null || nom.equals(courante)) return;
		JComponent ancienne = pages.get(courante);
		courante = nom;
		sens = versLaDroite ? 1 : -1;
		if (timer != null) timer.stop();

		if (!Animation.actives() || getWidth() <= 0 || !isShowing()) {
			for (JComponent page : pages.values()) page.setVisible(page == nouvelle);
			revalidate();
			repaint();
			return;
		}
		imageAncienne = photo(ancienne);
		nouvelle.setBounds(0, 0, getWidth(), getHeight());
		nouvelle.setVisible(true);
		nouvelle.doLayout();
		valideTout(nouvelle);
		imageNouvelle = photo(nouvelle);
		for (JComponent page : pages.values()) page.setVisible(false);
		avancement = 0;
		timer = Animation.lancer(430, t -> {
			avancement = t;
			repaint();
		}, () -> {
			imageAncienne = null;
			imageNouvelle = null;
			avancement = 1;
			nouvelle.setVisible(true);
			revalidate();
			repaint();
		});
	}

	/**
	 * Place tous les composants d'une page avant d'en prendre la photo.
	 * @param c le composant
	 */
	private void valideTout(Component c) {
		c.validate();
	}

	/**
	 * Dessine une page dans une image.
	 * @param page la page (peut être null)
	 * @return l'image de la page
	 */
	private BufferedImage photo(JComponent page) {
		BufferedImage image = new BufferedImage(Math.max(1, getWidth()), Math.max(1, getHeight()), BufferedImage.TYPE_INT_ARGB);
		if (page != null && page.isVisible()) {
			Graphics2D g = image.createGraphics();
			Theme.lisse(g);
			page.paint(g);
			g.dispose();
		}
		return image;
	}

	@Override
	public void doLayout() {
		for (JComponent page : pages.values()) {
			page.setBounds(0, 0, getWidth(), getHeight());
		}
	}

	@Override
	protected void paintChildren(Graphics g) {
		if (imageNouvelle == null) {
			super.paintChildren(g);
			return;
		}
		Graphics2D g2 = (Graphics2D) g.create();
		double t = avancement;
		// L'ancienne page s'en va (glisse un peu, rétrécit et s'efface)
		Graphics2D ga = (Graphics2D) g2.create();
		ga.setComposite(AlphaComposite.SrcOver.derive((float) Math.max(0, 1 - t * 1.6)));
		double echelle = 1 - 0.03 * t;
		ga.translate(getWidth() / 2.0 - sens * 40 * t, getHeight() / 2.0);
		ga.scale(echelle, echelle);
		ga.drawImage(imageAncienne, -getWidth() / 2, -getHeight() / 2, null);
		ga.dispose();
		// La nouvelle page arrive
		Graphics2D gn = (Graphics2D) g2.create();
		gn.setComposite(AlphaComposite.SrcOver.derive((float) Math.min(1, t * 1.3)));
		gn.translate(sens * 60 * (1 - t), 0);
		gn.drawImage(imageNouvelle, 0, 0, null);
		gn.dispose();
		g2.dispose();
	}
}
