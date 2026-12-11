package view.composants;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;

import javax.swing.JComponent;

/**
 * Photo de profil ronde. Sans photo, on affiche les initiales sur un dégradé
 * dont la couleur dépend du nom (toujours la même pour un même utilisateur).
 */
public class Avatar extends JComponent {
	private static final long serialVersionUID = 1L;

	private String nom;
	private Image photo;
	private final int taille;
	private final ValeurAnimee survol = new ValeurAnimee(this, 0, 160);

	/**
	 * @param nom le nom de l'utilisateur
	 * @param taille le diamètre en pixels
	 */
	public Avatar(String nom, int taille) {
		this.nom = nom;
		this.taille = taille;
		setOpaque(false);
	}

	/**
	 * @param nouveau le nom de l'utilisateur
	 */
	public void setNom(String nouveau) {
		nom = nouveau;
		repaint();
	}

	/**
	 * @param image la photo de profil, ou null pour les initiales
	 */
	public void setPhoto(Image image) {
		photo = image;
		repaint();
	}

	/**
	 * Rend l'avatar cliquable : il s'éclaire au survol.
	 */
	public void rendreCliquable() {
		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		addMouseListener(new java.awt.event.MouseAdapter() {
			@Override
			public void mouseEntered(java.awt.event.MouseEvent e) {
				survol.vers(1);
			}

			@Override
			public void mouseExited(java.awt.event.MouseEvent e) {
				survol.vers(0);
			}
		});
	}

	@Override
	public Dimension getPreferredSize() {
		return new Dimension(taille, taille);
	}

	@Override
	public Dimension getMinimumSize() {
		return getPreferredSize();
	}

	@Override
	public Dimension getMaximumSize() {
		return getPreferredSize();
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		Theme.lisse(g2);
		peindre(g2, nom == null ? "?" : nom, photo, (getWidth() - taille) / 2, (getHeight() - taille) / 2, taille, true);
		if (survol.get() > 0.01) {
			g2.setColor(new Color(0, 0, 0, (int) (70 * survol.get())));
			g2.fill(new Ellipse2D.Double((getWidth() - taille) / 2.0, (getHeight() - taille) / 2.0, taille, taille));
			new Icone(Icone.IMAGE, taille / 3, new Color(255, 255, 255, (int) (255 * survol.get())))
					.paintIcon(this, g2, (getWidth() - taille / 3) / 2, (getHeight() - taille / 3) / 2);
		}
		g2.dispose();
	}

	/**
	 * Dessine un avatar rond n'importe où (aussi utilisé par les listes et l'anneau).
	 * @param g le contexte graphique
	 * @param nom le nom de l'utilisateur
	 * @param photo sa photo, ou null pour les initiales
	 * @param x la position à gauche
	 * @param y la position en haut
	 * @param taille le diamètre
	 * @param contour true pour entourer l'avatar d'un fin cercle blanc
	 */
	public static void peindre(Graphics2D g, String nom, Image photo, int x, int y, int taille, boolean contour) {
		Graphics2D g2 = (Graphics2D) g.create();
		Theme.lisse(g2);
		Shape cercle = new Ellipse2D.Double(x, y, taille, taille);
		Color couleur = Theme.couleurDe(nom);
		if (photo != null) {
			g2.clip(cercle);
			int pw = photo.getWidth(null);
			int ph = photo.getHeight(null);
			double echelle = Math.max(taille / (double) pw, taille / (double) ph);
			int dw = (int) (pw * echelle);
			int dh = (int) (ph * echelle);
			g2.drawImage(photo, x + (taille - dw) / 2, y + (taille - dh) / 2, dw, dh, null);
			g2.setClip(null);
		} else {
			g2.setPaint(new GradientPaint(x, y, Theme.melange(couleur, Color.WHITE, 0.25f), x, y + taille,
					Theme.melange(couleur, Color.BLACK, 0.12f)));
			g2.fill(cercle);
			String initiales = nom.isEmpty() ? "?" : nom.substring(0, Math.min(2, nom.length())).toUpperCase();
			g2.setFont(Theme.moyen(taille * 0.38f));
			FontMetrics fm = g2.getFontMetrics();
			g2.setColor(Color.WHITE);
			g2.drawString(initiales, x + (taille - fm.stringWidth(initiales)) / 2, y + (taille - fm.getHeight()) / 2 + fm.getAscent());
		}
		if (contour) {
			g2.setStroke(new BasicStroke(Math.max(1.2f, taille / 22f)));
			g2.setColor(new Color(255, 255, 255, 190));
			g2.draw(cercle);
		}
		g2.dispose();
	}
}
