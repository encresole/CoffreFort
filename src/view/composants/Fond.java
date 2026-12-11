package view.composants;

import java.awt.Color;
import java.awt.Component;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.MultipleGradientPaint;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Le fond animé de la fenêtre : un brun très sombre sur lequel flottent lentement
 * de grands halos colorés et flous (comme des lumières vues à travers une vitre).
 * <p>
 * Le fond est calculé en tout petit (un dixième de la fenêtre) puis agrandi, ce qui le rend
 * flou et rapide à dessiner. Une seconde version encore plus floue sert aux panneaux de
 * verre : chaque panneau dessine la partie du fond qui est derrière lui, ce qui imite le
 * « backdrop-filter: blur() » du CSS.
 * <p>
 * Il n'y a qu'un fond par application, accessible avec {@link #get()}.
 */
public class Fond {
	private static final int ECHELLE = 10;
	private static Fond instance;

	private final JComponent racine;
	private final Timer timer;
	private BufferedImage net;
	private BufferedImage flou;
	private double phase = 0;
	private boolean anime = true;
	private float opacite = 1f;

	// Les halos : position de départ (en fraction de la fenêtre), rayon, vitesse et amplitude du mouvement
	private final double[][] halos = {
			{ 0.18, 0.25, 0.55, 0.13, 0.12 },
			{ 0.82, 0.20, 0.50, 0.10, 0.10 },
			{ 0.65, 0.85, 0.60, 0.08, 0.14 },
			{ 0.25, 0.90, 0.45, 0.11, 0.09 },
			{ 0.50, 0.50, 0.35, 0.16, 0.18 } };

	/**
	 * @param racine le panneau de la fenêtre sur lequel le fond est dessiné
	 */
	public Fond(JComponent racine) {
		this.racine = racine;
		instance = this;
		// 30 images par seconde suffisent pour un mouvement aussi lent
		timer = new Timer(33, e -> {
			phase += 0.033;
			calcule();
			racine.repaint();
		});
	}

	/**
	 * @return le fond de l'application (null avant la création de la fenêtre)
	 */
	public static Fond get() {
		return instance;
	}

	/**
	 * Lance le mouvement des halos.
	 */
	public void demarrer() {
		if (anime) timer.start();
	}

	/**
	 * @param oui true pour faire bouger les halos, false pour un fond fixe (plus économe)
	 */
	public void setAnime(boolean oui) {
		anime = oui;
		if (oui) {
			timer.start();
		} else {
			timer.stop();
		}
	}

	/**
	 * @return true si les halos bougent
	 */
	public boolean estAnime() {
		return anime;
	}

	/**
	 * @param valeur l'opacité du fond de la fenêtre, de 0.4 (très transparent) à 1 (opaque)
	 */
	public void setOpacite(float valeur) {
		opacite = Math.max(0.4f, Math.min(1f, valeur));
		calcule();
		racine.repaint();
	}

	/**
	 * @return l'opacité du fond de la fenêtre
	 */
	public float getOpacite() {
		return opacite;
	}

	/**
	 * @return la phase de l'animation (augmente avec le temps), utile pour d'autres petits mouvements
	 */
	public double getPhase() {
		return phase;
	}

	/**
	 * Recalcule les deux images du fond (la nette et la très floue) à la taille de la fenêtre.
	 */
	public void calcule() {
		int w = Math.max(ECHELLE, racine.getWidth()) / ECHELLE;
		int h = Math.max(ECHELLE, racine.getHeight()) / ECHELLE;
		if (net == null || net.getWidth() != w || net.getHeight() != h) {
			net = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		}
		Graphics2D g = net.createGraphics();
		Theme.lisse(g);
		g.setComposite(java.awt.AlphaComposite.Src);
		int alphaFond = Math.round(255 * opacite);
		g.setPaint(new GradientPaint(0, 0, Theme.alpha(new Color(0x24130E), alphaFond), 0, h,
				Theme.alpha(Theme.FOND_SOMBRE, alphaFond)));
		g.fillRect(0, 0, w, h);
		g.setComposite(java.awt.AlphaComposite.SrcOver);

		Color[] couleurs = { Theme.accent(), Theme.accentClair(), Theme.melange(Theme.accent(), new Color(0xC2185B), 0.45),
				Theme.melange(Theme.accent(), new Color(0x5A1E0E), 0.55), Theme.melange(Theme.accentClair(), Color.WHITE, 0.2) };
		int[] intensites = { 170, 130, 120, 150, 60 };
		for (int i = 0; i < halos.length; i++) {
			double[] halo = halos[i];
			double x = (halo[0] + Math.sin(phase * halo[3] * 2 + i) * halo[4]) * w;
			double y = (halo[1] + Math.cos(phase * halo[3] * 1.6 + i * 2) * halo[4]) * h;
			float rayon = (float) (halo[2] * Math.max(w, h));
			int intensite = Math.round(intensites[i] * (0.5f + 0.5f * opacite));
			g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), rayon, new float[] { 0f, 1f },
					new Color[] { Theme.alpha(couleurs[i], intensite), Theme.alpha(couleurs[i], 0) },
					MultipleGradientPaint.CycleMethod.NO_CYCLE));
			g.fillRect(0, 0, w, h);
		}
		g.dispose();

		int fw = Math.max(2, w / 2);
		int fh = Math.max(2, h / 2);
		if (flou == null || flou.getWidth() != fw || flou.getHeight() != fh) {
			flou = new BufferedImage(fw, fh, BufferedImage.TYPE_INT_ARGB);
		}
		Graphics2D gf = flou.createGraphics();
		gf.setComposite(java.awt.AlphaComposite.Src);
		gf.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		gf.drawImage(net, 0, 0, fw, fh, null);
		gf.dispose();
		Effets.flouter(flou, 2, 2);
	}

	/**
	 * Dessine le fond sur toute la fenêtre.
	 * @param g le contexte graphique
	 * @param w la largeur
	 * @param h la hauteur
	 */
	public void peindre(Graphics2D g, int w, int h) {
		if (net == null) calcule();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g.drawImage(net, 0, 0, w, h, null);
	}

	/**
	 * Dessine, dans un composant, la partie très floue du fond qui se trouve derrière lui.
	 * Le contexte graphique doit déjà être découpé à la forme du verre.
	 * @param g le contexte graphique du composant
	 * @param composant le composant de verre
	 */
	public void peindreDerriere(Graphics2D g, Component composant) {
		if (flou == null) calcule();
		if (!racine.isShowing() || !composant.isShowing()) return;
		Point p = SwingUtilities.convertPoint(composant, 0, 0, racine);
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g.drawImage(flou, -p.x, -p.y, racine.getWidth(), racine.getHeight(), null);
	}
}
