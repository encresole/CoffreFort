package view.composants;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.font.TextAttribute;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Couleurs et polices de toute l'interface du client.
 * <p>
 * Les polices s'inspirent d'apple.com : un sans-serif gras avec un interlettrage serré
 * pour les titres (SF Pro si elle est installée, sinon Inter, sinon Segoe UI) et un
 * serif italique (New York ou Georgia) pour mettre un mot en valeur.
 * <p>
 * La couleur d'accent peut être changée par l'utilisateur dans son profil.
 */
public final class Theme {

	/** Texte principal, sur fond clair. */
	public static final Color ENCRE = new Color(0x2A1B16);
	/** Texte secondaire, sur fond clair. */
	public static final Color ENCRE_DOUCE = new Color(0x2A, 0x1B, 0x16, 150);
	/** Texte discret (légendes), sur fond clair. */
	public static final Color ENCRE_PALE = new Color(0x2A, 0x1B, 0x16, 95);
	/** Fond de la fenêtre, derrière les halos colorés. */
	public static final Color FOND_SOMBRE = new Color(0x140B08);
	/** Couleur des pilules sombres (boutons secondaires forts). */
	public static final Color PILULE_SOMBRE = new Color(0x241612);
	/** Vert des messages de réussite. */
	public static final Color SUCCES = new Color(0x2E9E6A);
	/** Rouge des erreurs et des actions dangereuses. */
	public static final Color DANGER = new Color(0xE0484B);

	/** Noms des couleurs d'accent proposées dans le profil. */
	public static final String[] NOMS_ACCENTS = { "Corail", "Menthe", "Lavande", "Océan", "Graphite" };
	/** Couleurs d'accent proposées dans le profil (même ordre que {@link #NOMS_ACCENTS}). */
	public static final Color[] ACCENTS = { new Color(0xEE5A43), new Color(0x17A08C), new Color(0x7B69EE),
			new Color(0x2E7BF0), new Color(0x4A4A50) };

	private static Color accent = ACCENTS[0];

	private static final String FAMILLE_TEXTE = premiereDisponible("SF Pro Text", "SF Pro Display", "Inter", "Segoe UI");
	private static final String FAMILLE_TITRE = premiereDisponible("SF Pro Display", "Inter", "Segoe UI");
	private static final String FAMILLE_MOYEN = premiereDisponible("SF Pro Text Semibold", "Inter SemiBold", "Segoe UI Semibold", FAMILLE_TEXTE);
	private static final String FAMILLE_SERIF = premiereDisponible("New York", "Georgia", "Serif");

	private Theme() {
	}

	/**
	 * @param familles les familles de police, de la préférée à la moins préférée
	 * @return la première famille installée sur la machine (ou la dernière de la liste)
	 */
	private static String premiereDisponible(String... familles) {
		List<String> installees = Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
		for (String famille : familles) {
			if (installees.contains(famille)) return famille;
		}
		return familles[familles.length - 1];
	}

	/**
	 * Crée une police avec un interlettrage donné (négatif = lettres plus serrées, comme sur apple.com).
	 * @param famille la famille de police
	 * @param style Font.PLAIN, Font.BOLD ou Font.ITALIC
	 * @param taille la taille en points
	 * @param interlettrage l'espacement entre les lettres (par exemple -0.02)
	 * @return la police
	 */
	private static Font police(String famille, int style, float taille, float interlettrage) {
		Map<TextAttribute, Object> attributs = new HashMap<TextAttribute, Object>();
		attributs.put(TextAttribute.TRACKING, interlettrage);
		attributs.put(TextAttribute.KERNING, TextAttribute.KERNING_ON);
		return new Font(famille, style, 1).deriveFont(taille).deriveFont(attributs);
	}

	/**
	 * @param taille la taille en points
	 * @return la police des grands titres (grasse et serrée)
	 */
	public static Font titre(float taille) {
		return police(FAMILLE_TITRE, Font.BOLD, taille, taille > 24 ? -0.025f : -0.012f);
	}

	/**
	 * @param taille la taille en points
	 * @return la police du texte courant
	 */
	public static Font texte(float taille) {
		return police(FAMILLE_TEXTE, Font.PLAIN, taille, -0.005f);
	}

	/**
	 * @param taille la taille en points
	 * @return la police semi-grasse (boutons, noms de fichiers)
	 */
	public static Font moyen(float taille) {
		return police(FAMILLE_MOYEN, Font.PLAIN, taille, -0.008f);
	}

	/**
	 * @param taille la taille en points
	 * @return la police des petites étiquettes en majuscules (très espacées)
	 */
	public static Font etiquette(float taille) {
		return police(FAMILLE_MOYEN, Font.PLAIN, taille, 0.12f);
	}

	/**
	 * @param taille la taille en points
	 * @return le serif italique qui met un mot en valeur
	 */
	public static Font serif(float taille) {
		return police(FAMILLE_SERIF, Font.ITALIC, taille, -0.01f);
	}

	/**
	 * @return la couleur d'accent actuelle
	 */
	public static Color accent() {
		return accent;
	}

	/**
	 * @param couleur la nouvelle couleur d'accent
	 */
	public static void setAccent(Color couleur) {
		accent = couleur;
	}

	/**
	 * @return une version plus claire de l'accent (haut des dégradés)
	 */
	public static Color accentClair() {
		return melange(accent, new Color(0xFFB37A), 0.35);
	}

	/**
	 * @return une version plus foncée de l'accent (bas des dégradés)
	 */
	public static Color accentFonce() {
		return melange(accent, Color.BLACK, 0.18);
	}

	/**
	 * Mélange deux couleurs.
	 * @param a la première couleur
	 * @param b la seconde couleur
	 * @param t la part de b (0 = a, 1 = b)
	 * @return la couleur mélangée
	 */
	public static Color melange(Color a, Color b, double t) {
		t = Math.max(0, Math.min(1, t));
		int r = (int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * t);
		int v = (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t);
		int bl = (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t);
		int al = (int) Math.round(a.getAlpha() + (b.getAlpha() - a.getAlpha()) * t);
		return new Color(r, v, bl, al);
	}

	/**
	 * @param couleur une couleur
	 * @param alpha l'opacité voulue (0 à 255)
	 * @return la même couleur avec cette opacité
	 */
	public static Color alpha(Color couleur, int alpha) {
		return new Color(couleur.getRed(), couleur.getGreen(), couleur.getBlue(), Math.max(0, Math.min(255, alpha)));
	}

	/**
	 * Active l'anticrénelage (formes et texte lisses).
	 * @param g le contexte graphique
	 */
	public static void lisse(Graphics2D g) {
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
	}

	/**
	 * Couleur stable tirée d'un nom (pour les avatars) : un même nom donne toujours la même couleur.
	 * @param nom un nom d'utilisateur
	 * @return une couleur vive
	 */
	public static Color couleurDe(String nom) {
		float teinte = (Math.abs(nom.hashCode()) % 360) / 360f;
		return Color.getHSBColor(teinte, 0.55f, 0.88f);
	}
}
