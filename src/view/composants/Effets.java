package view.composants;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.TexturePaint;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

/**
 * Effets graphiques partagés : flou, ombres douces et grain du verre dépoli.
 * <p>
 * Pour aller vite, les flous sont calculés sur de petites images qu'on agrandit ensuite :
 * l'agrandissement lisse lui-même l'image, ce qui renforce le flou presque gratuitement.
 */
public final class Effets {

	/** Les ombres déjà calculées, pour ne pas les recalculer à chaque image. */
	private static final Map<String, BufferedImage> OMBRES = new LinkedHashMap<String, BufferedImage>(64, 0.75f, true) {
		private static final long serialVersionUID = 1L;

		@Override
		protected boolean removeEldestEntry(Map.Entry<String, BufferedImage> plusAncienne) {
			return size() > 80;
		}
	};

	private static TexturePaint grain;

	private Effets() {
	}

	/**
	 * Flou « boîte » : chaque pixel devient la moyenne de ses voisins, d'abord en ligne
	 * puis en colonne. Trois passages donnent un résultat proche d'un flou gaussien.
	 * @param image l'image à flouter (modifiée directement, type ARGB)
	 * @param rayon le rayon du flou en pixels
	 * @param passages le nombre de passages
	 */
	public static void flouter(BufferedImage image, int rayon, int passages) {
		int w = image.getWidth();
		int h = image.getHeight();
		if (rayon < 1 || w < 2 || h < 2) return;
		int[] pixels = image.getRGB(0, 0, w, h, null, 0, w);
		int[] tampon = new int[pixels.length];
		for (int p = 0; p < passages; p++) {
			flouLigne(pixels, tampon, w, h, rayon);
			flouLigne(tampon, pixels, h, w, rayon); // en transposant, la 2e passe fait les colonnes
		}
		image.setRGB(0, 0, w, h, pixels, 0, w);
	}

	/**
	 * Une passe de flou horizontal. Le résultat est écrit transposé (lignes et colonnes échangées)
	 * pour que la même méthode serve aussi au flou vertical.
	 * @param src les pixels de départ
	 * @param dst les pixels d'arrivée (transposés)
	 * @param w la largeur de src
	 * @param h la hauteur de src
	 * @param r le rayon
	 */
	private static void flouLigne(int[] src, int[] dst, int w, int h, int r) {
		int taille = 2 * r + 1;
		for (int y = 0; y < h; y++) {
			int a = 0, rr = 0, v = 0, b = 0;
			int ligne = y * w;
			for (int i = -r; i <= r; i++) {
				int p = src[ligne + Math.max(0, Math.min(w - 1, i))];
				a += p >>> 24;
				rr += (p >> 16) & 0xFF;
				v += (p >> 8) & 0xFF;
				b += p & 0xFF;
			}
			for (int x = 0; x < w; x++) {
				dst[x * h + y] = ((a / taille) << 24) | ((rr / taille) << 16) | ((v / taille) << 8) | (b / taille);
				int sortant = src[ligne + Math.max(0, x - r)];
				int entrant = src[ligne + Math.min(w - 1, x + r + 1)];
				a += (entrant >>> 24) - (sortant >>> 24);
				rr += ((entrant >> 16) & 0xFF) - ((sortant >> 16) & 0xFF);
				v += ((entrant >> 8) & 0xFF) - ((sortant >> 8) & 0xFF);
				b += (entrant & 0xFF) - (sortant & 0xFF);
			}
		}
	}

	/**
	 * Dessine l'ombre douce d'un rectangle arrondi.
	 * @param g le contexte graphique
	 * @param forme le rectangle qui projette l'ombre
	 * @param rayon le rayon des coins
	 * @param taille la largeur du dégradé de l'ombre, en pixels
	 * @param decalageY le décalage vers le bas (lumière venant du haut)
	 * @param opacite l'opacité au plus sombre (0 à 255)
	 */
	public static void ombre(Graphics2D g, Rectangle forme, int rayon, int taille, int decalageY, int opacite) {
		if (forme.width <= 0 || forme.height <= 0) return;
		String cle = forme.width + "x" + forme.height + "r" + rayon + "t" + taille + "o" + opacite;
		BufferedImage image = OMBRES.get(cle);
		if (image == null) {
			// L'ombre est calculée en petit (rapide à flouter), puis agrandie UNE seule fois :
			// la redessiner ensuite est une simple copie, sans agrandissement à chaque image.
			BufferedImage petite = calculeOmbre(forme.width, forme.height, rayon, taille, opacite);
			image = agrandir(petite, forme.width + 2 * taille, forme.height + 2 * taille, null);
			OMBRES.put(cle, image);
		}
		g.drawImage(image, forme.x - taille, forme.y - taille + decalageY, null);
	}

	/**
	 * Agrandit (ou réduit) une image avec un lissage bilinéaire.
	 * @param source l'image de départ
	 * @param largeur la largeur voulue
	 * @param hauteur la hauteur voulue
	 * @param reutilisable une image de la bonne taille à réutiliser, ou null
	 * @return l'image à la taille voulue
	 */
	public static BufferedImage agrandir(BufferedImage source, int largeur, int hauteur, BufferedImage reutilisable) {
		largeur = Math.max(1, largeur);
		hauteur = Math.max(1, hauteur);
		BufferedImage image = reutilisable;
		if (image == null || image.getWidth() != largeur || image.getHeight() != hauteur) {
			image = new BufferedImage(largeur, hauteur, BufferedImage.TYPE_INT_ARGB_PRE);
		}
		Graphics2D g = image.createGraphics();
		g.setComposite(java.awt.AlphaComposite.Src);
		g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g.drawImage(source, 0, 0, largeur, hauteur, null);
		g.dispose();
		return image;
	}

	/**
	 * Calcule l'image d'une ombre, en petit (1/4) pour aller vite.
	 * @param w la largeur de la forme
	 * @param h la hauteur de la forme
	 * @param rayon le rayon des coins
	 * @param taille la largeur du dégradé
	 * @param opacite l'opacité au plus sombre
	 * @return l'image de l'ombre (forme + marges), en petit
	 */
	private static BufferedImage calculeOmbre(int w, int h, int rayon, int taille, int opacite) {
		int echelle = 4;
		int pw = Math.max(2, (w + 2 * taille) / echelle);
		int ph = Math.max(2, (h + 2 * taille) / echelle);
		BufferedImage image = new BufferedImage(pw, ph, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		Theme.lisse(g);
		g.setColor(new Color(40, 12, 4, opacite));
		float t = taille / (float) echelle;
		g.fill(new RoundRectangle2D.Float(t, t, w / (float) echelle, h / (float) echelle,
				2f * rayon / echelle, 2f * rayon / echelle));
		g.dispose();
		flouter(image, Math.max(1, Math.round(t / 2)), 3);
		return image;
	}

	/**
	 * @return une texture de bruit très léger, qui donne l'aspect « dépoli » au verre
	 */
	public static TexturePaint grain() {
		if (grain == null) {
			int taille = 128;
			BufferedImage image = new BufferedImage(taille, taille, BufferedImage.TYPE_INT_ARGB);
			Random hasard = new Random(7);
			for (int y = 0; y < taille; y++) {
				for (int x = 0; x < taille; x++) {
					int gris = hasard.nextBoolean() ? 255 : 0;
					int alpha = hasard.nextInt(14);
					image.setRGB(x, y, (alpha << 24) | (gris << 16) | (gris << 8) | gris);
				}
			}
			grain = new TexturePaint(image, new Rectangle(0, 0, taille, taille));
		}
		return grain;
	}
}
