package view.composants;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

import javax.swing.BorderFactory;
import javax.swing.JPanel;

/**
 * Panneau en « verre dépoli » (acrylique) : il laisse voir le fond flou qui est derrière lui,
 * le teinte, ajoute un léger grain, un reflet en haut, un liseré lumineux et une ombre douce.
 * <p>
 * Les composants qu'on y ajoute se placent normalement, avec le gestionnaire de placement choisi.
 */
public class Verre extends JPanel {
	private static final long serialVersionUID = 1L;

	/**
	 * Les différents types de verre de l'interface.
	 */
	public enum Style {
		/** Grand panneau clair qui contient les pages (laisse voir le fond). */
		PANNEAU,
		/** Barre latérale teintée avec la couleur d'accent (laisse voir le fond). */
		LATERAL,
		/** Carte blanche posée sur un panneau. */
		CARTE,
		/** Carte pleine dans un dégradé de la couleur d'accent. */
		ACCENT,
		/** Fenêtre flottante (boîtes de dialogue, notifications), très claire. */
		FLOTTANT,
		/** Verre sombre (pilules, palette de recherche sur fond foncé). */
		SOMBRE
	}

	private Style style;
	private final int rayon;
	private final int marge;
	private float opacite = 1f;
	/** Les couches fixes du verre, déjà dessinées (voir {@link #dessineCalque}). */
	private BufferedImage calque;
	/** Ce qui a servi à dessiner {@link #calque} : taille, style et couleur d'accent. */
	private String cleCalque;

	/**
	 * @param style le type de verre
	 * @param rayon le rayon des coins, en pixels
	 * @param padding l'espace intérieur entre le bord et le contenu
	 * @param layout le gestionnaire de placement du contenu
	 */
	public Verre(Style style, int rayon, int padding, LayoutManager layout) {
		super(layout);
		this.style = style;
		this.rayon = rayon;
		// On garde une marge autour du verre pour y dessiner l'ombre
		this.marge = (style == Style.CARTE || style == Style.ACCENT) ? 10 : 18;
		setOpaque(false);
		setBorder(BorderFactory.createEmptyBorder(marge + padding, marge + padding, marge + padding, marge + padding));
	}

	/**
	 * @param nouveau le nouveau type de verre
	 */
	public void setStyle(Style nouveau) {
		style = nouveau;
		repaint();
	}

	/**
	 * @param valeur l'opacité de tout le panneau et de son contenu (0 à 1), pour les apparitions
	 */
	public void setOpacite(float valeur) {
		opacite = Math.max(0f, Math.min(1f, valeur));
		repaint();
	}

	/**
	 * @return la marge réservée à l'ombre autour du verre
	 */
	public int getMarge() {
		return marge;
	}

	/**
	 * @return la forme du verre (sans la marge de l'ombre)
	 */
	public RoundRectangle2D forme() {
		return new RoundRectangle2D.Float(marge, marge, getWidth() - 2 * marge, getHeight() - 2 * marge, 2 * rayon, 2 * rayon);
	}

	@Override
	public void paint(Graphics g) {
		if (opacite >= 1f) {
			super.paint(g);
			return;
		}
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setComposite(AlphaComposite.SrcOver.derive(opacite));
		super.paint(g2);
		g2.dispose();
	}

	@Override
	protected void paintComponent(Graphics g) {
		int w = getWidth() - 2 * marge;
		int h = getHeight() - 2 * marge;
		if (w <= 0 || h <= 0) return;
		Graphics2D g2 = (Graphics2D) g.create();

		// 1. Ombre douce (image en cache, simplement recopiée)
		boolean grande = style != Style.CARTE && style != Style.ACCENT;
		Effets.ombre(g2, new Rectangle(marge, marge, w, h), rayon, grande ? 18 : 10, grande ? 8 : 4,
				style == Style.ACCENT ? 70 : (grande ? 85 : 40));

		// 2. Le fond flou qui est derrière (effet acrylique) : c'est la seule couche qui bouge
		boolean derriere = style == Style.PANNEAU || style == Style.LATERAL || style == Style.FLOTTANT
				|| style == Style.SOMBRE;
		if (derriere && Fond.get() != null) {
			Graphics2D verre = (Graphics2D) g2.create();
			verre.clip(forme());
			Fond.get().peindreDerriere(verre, this);
			verre.dispose();
		}

		// 3. La teinte, le grain, le reflet et le liseré ne changent pas d'une image à l'autre :
		// on les dessine une fois dans une image, recalculée seulement si la taille, le style
		// ou la couleur d'accent changent.
		String cle = getWidth() + "x" + getHeight() + style + Theme.accent().getRGB();
		if (calque == null || !cle.equals(cleCalque)) {
			calque = dessineCalque(w, h);
			cleCalque = cle;
		}
		g2.drawImage(calque, 0, 0, null);
		g2.dispose();
	}

	/**
	 * Dessine les couches fixes du verre (teinte, grain, reflet, liseré) dans une image.
	 * @param w la largeur de la forme
	 * @param h la hauteur de la forme
	 * @return l'image, de la taille du composant
	 */
	private BufferedImage dessineCalque(int w, int h) {
		BufferedImage image = new BufferedImage(getWidth(), getHeight(), BufferedImage.TYPE_INT_ARGB_PRE);
		Graphics2D g2 = image.createGraphics();
		Theme.lisse(g2);
		RoundRectangle2D forme = forme();
		Graphics2D verre = (Graphics2D) g2.create();
		verre.clip(forme);

		// La teinte du verre
		switch (style) {
		case PANNEAU:
			verre.setPaint(new GradientPaint(0, marge, new Color(250, 242, 237, 214), 0, marge + h, new Color(240, 226, 219, 200)));
			break;
		case LATERAL:
			Color haut = Theme.alpha(Theme.melange(Theme.accent(), new Color(0x6B2A1C), 0.35), 190);
			Color bas = Theme.alpha(Theme.melange(Theme.accentFonce(), new Color(0x3A160E), 0.55), 205);
			verre.setPaint(new GradientPaint(0, marge, haut, 0, marge + h, bas));
			break;
		case CARTE:
			verre.setPaint(new GradientPaint(0, marge, new Color(255, 255, 255, 170), 0, marge + h, new Color(255, 250, 247, 120)));
			break;
		case ACCENT:
			verre.setPaint(new GradientPaint(marge, marge, Theme.alpha(Theme.accentClair(), 245), marge + w, marge + h,
					Theme.alpha(Theme.accentFonce(), 245)));
			break;
		case FLOTTANT:
			verre.setPaint(new GradientPaint(0, marge, new Color(255, 250, 247, 232), 0, marge + h, new Color(248, 238, 233, 225)));
			break;
		default:
			verre.setPaint(new Color(28, 17, 14, 215));
			break;
		}
		verre.fill(forme);

		// Le grain et le reflet du haut
		verre.setPaint(Effets.grain());
		verre.fill(forme);
		int reflet = style == Style.SOMBRE ? 22 : (style == Style.ACCENT ? 70 : 90);
		verre.setPaint(new GradientPaint(0, marge, new Color(255, 255, 255, reflet), 0, marge + Math.min(h, 140), new Color(255, 255, 255, 0)));
		verre.fill(forme);
		verre.dispose();

		// Le liseré lumineux, plus fort en haut (lumière qui vient d'au-dessus)
		g2.setStroke(new BasicStroke(1.1f));
		int bordHaut = style == Style.SOMBRE ? 45 : 170;
		g2.setPaint(new GradientPaint(0, marge, new Color(255, 255, 255, bordHaut), 0, marge + h, new Color(255, 255, 255, bordHaut / 5)));
		g2.draw(new RoundRectangle2D.Float(marge + 0.5f, marge + 0.5f, w - 1, h - 1, 2 * rayon, 2 * rayon));
		g2.dispose();
		return image;
	}
}
