package view.composants;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.Icon;

/**
 * Icônes dessinées en Java2D (traits arrondis, style « SF Symbols »), sans aucun fichier image.
 * Elles sont dessinées sur une grille de 24 × 24 puis mises à la taille voulue.
 */
public class Icone implements Icon {
	/** Maison (accueil). */
	public static final String MAISON = "maison";
	/** Dossier (fichiers). */
	public static final String DOSSIER = "dossier";
	/** Deux personnes reliées (partage). */
	public static final String PARTAGE = "partage";
	/** Cadenas (photos masquées). */
	public static final String CADENAS = "cadenas";
	/** Cadenas ouvert. */
	public static final String CADENAS_OUVERT = "cadenasOuvert";
	/** Silhouette (profil). */
	public static final String PROFIL = "profil";
	/** Loupe (recherche). */
	public static final String LOUPE = "loupe";
	/** Flèche vers le haut dans un plateau (importer). */
	public static final String IMPORTER = "importer";
	/** Flèche vers le bas dans un plateau (télécharger). */
	public static final String TELECHARGER = "telecharger";
	/** Corbeille (supprimer). */
	public static final String CORBEILLE = "corbeille";
	/** Porte avec une flèche (déconnexion). */
	public static final String SORTIE = "sortie";
	/** Croix (fermer). */
	public static final String CROIX = "croix";
	/** Coche (validé). */
	public static final String COCHE = "coche";
	/** Point d'exclamation dans un rond (erreur). */
	public static final String ALERTE = "alerte";
	/** Feuille (fichier quelconque). */
	public static final String FICHIER = "fichier";
	/** Paysage (image). */
	public static final String IMAGE = "image";
	/** Œil barré (masquer). */
	public static final String OEIL_BARRE = "oeilBarre";
	/** Œil (afficher). */
	public static final String OEIL = "oeil";
	/** Bouclier (sécurité). */
	public static final String BOUCLIER = "bouclier";
	/** Plus (ajouter). */
	public static final String PLUS = "plus";
	/** Note de musique (audio). */
	public static final String MUSIQUE = "musique";
	/** Bouton lecture (vidéo). */
	public static final String VIDEO = "video";
	/** Boîte (archive). */
	public static final String ARCHIVE = "archive";
	/** Étincelle (nouveauté). */
	public static final String ETINCELLE = "etincelle";
	/** Horloge (activité). */
	public static final String HORLOGE = "horloge";
	/** Palette de peintre (apparence). */
	public static final String PALETTE = "palette";
	/** Flèche vers la droite. */
	public static final String FLECHE = "fleche";

	private final String type;
	private final int taille;
	private final Color couleur;

	/**
	 * @param type le dessin (une des constantes de cette classe)
	 * @param taille la taille en pixels
	 * @param couleur la couleur, ou null pour prendre la couleur du texte du composant
	 */
	public Icone(String type, int taille, Color couleur) {
		this.type = type;
		this.taille = taille;
		this.couleur = couleur;
	}

	@Override
	public int getIconWidth() {
		return taille;
	}

	@Override
	public int getIconHeight() {
		return taille;
	}

	@Override
	public void paintIcon(Component c, Graphics g, int x, int y) {
		Graphics2D g2 = (Graphics2D) g.create();
		Theme.lisse(g2);
		g2.translate(x, y);
		g2.scale(taille / 24.0, taille / 24.0);
		g2.setColor(couleur != null ? couleur : (c != null ? c.getForeground() : Theme.ENCRE));
		g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		dessine(g2, type);
		g2.dispose();
	}

	/**
	 * Dessine une icône sur la grille 24 × 24.
	 * @param g le contexte graphique (déjà mis à l'échelle)
	 * @param type le dessin voulu
	 */
	public static void dessine(Graphics2D g, String type) {
		Path2D p = new Path2D.Double();
		switch (type) {
		case MAISON:
			p.moveTo(4, 10.5); p.lineTo(12, 4); p.lineTo(20, 10.5);
			p.moveTo(6, 9); p.lineTo(6, 19.5); p.lineTo(18, 19.5); p.lineTo(18, 9);
			p.moveTo(10, 19.5); p.lineTo(10, 14); p.lineTo(14, 14); p.lineTo(14, 19.5);
			g.draw(p);
			break;
		case DOSSIER:
			p.moveTo(3.5, 7); p.quadTo(3.5, 5, 5.5, 5); p.lineTo(9.5, 5); p.lineTo(11.5, 7.5);
			p.lineTo(18.5, 7.5); p.quadTo(20.5, 7.5, 20.5, 9.5); p.lineTo(20.5, 17); p.quadTo(20.5, 19, 18.5, 19);
			p.lineTo(5.5, 19); p.quadTo(3.5, 19, 3.5, 17); p.closePath();
			g.draw(p);
			g.draw(new Line2D.Double(3.5, 10.5, 20.5, 10.5));
			break;
		case PARTAGE:
			g.draw(new Ellipse2D.Double(5.5, 5, 5.5, 5.5));
			p.moveTo(3, 19); p.quadTo(3.5, 13, 8.2, 13); p.quadTo(12.9, 13, 13.4, 19);
			g.draw(p);
			g.draw(new Ellipse2D.Double(14, 6.5, 4.5, 4.5));
			Path2D p2 = new Path2D.Double();
			p2.moveTo(15.5, 13.6); p2.quadTo(20.5, 13.4, 21, 18.5);
			g.draw(p2);
			break;
		case CADENAS:
		case CADENAS_OUVERT:
			g.draw(new RoundRectangle2D.Double(5, 10.5, 14, 10, 3.5, 3.5));
			p.moveTo(8, 10.5); p.lineTo(8, 7.5); p.curveTo(8, 2.8, 16, 2.8, 16, 7.5);
			if (type.equals(CADENAS)) p.lineTo(16, 10.5);
			g.draw(p);
			g.fill(new Ellipse2D.Double(10.8, 14.2, 2.4, 2.4));
			break;
		case PROFIL:
			g.draw(new Ellipse2D.Double(8, 4, 8, 8));
			p.moveTo(4.5, 20); p.curveTo(5, 14.5, 19, 14.5, 19.5, 20);
			g.draw(p);
			break;
		case LOUPE:
			g.draw(new Ellipse2D.Double(4, 4, 12, 12));
			g.draw(new Line2D.Double(14.5, 14.5, 20, 20));
			break;
		case IMPORTER:
		case TELECHARGER:
			p.moveTo(4, 15); p.lineTo(4, 18); p.quadTo(4, 20, 6, 20); p.lineTo(18, 20); p.quadTo(20, 20, 20, 18); p.lineTo(20, 15);
			g.draw(p);
			g.draw(new Line2D.Double(12, 4, 12, 15));
			Path2D fleche = new Path2D.Double();
			if (type.equals(IMPORTER)) {
				fleche.moveTo(7.5, 8.5); fleche.lineTo(12, 4); fleche.lineTo(16.5, 8.5);
			} else {
				fleche.moveTo(7.5, 10.5); fleche.lineTo(12, 15); fleche.lineTo(16.5, 10.5);
			}
			g.draw(fleche);
			break;
		case CORBEILLE:
			g.draw(new Line2D.Double(4, 6.5, 20, 6.5));
			p.moveTo(9.5, 6.5); p.lineTo(9.5, 4.5); p.lineTo(14.5, 4.5); p.lineTo(14.5, 6.5);
			p.moveTo(6, 6.5); p.lineTo(7, 19); p.quadTo(7.2, 20, 8.5, 20); p.lineTo(15.5, 20); p.quadTo(16.8, 20, 17, 19); p.lineTo(18, 6.5);
			p.moveTo(10, 10.5); p.lineTo(10, 16); p.moveTo(14, 10.5); p.lineTo(14, 16);
			g.draw(p);
			break;
		case SORTIE:
			p.moveTo(13, 4.5); p.lineTo(6.5, 4.5); p.quadTo(4.5, 4.5, 4.5, 6.5); p.lineTo(4.5, 17.5); p.quadTo(4.5, 19.5, 6.5, 19.5); p.lineTo(13, 19.5);
			p.moveTo(10, 12); p.lineTo(20, 12); p.moveTo(16.5, 8.5); p.lineTo(20, 12); p.lineTo(16.5, 15.5);
			g.draw(p);
			break;
		case CROIX:
			g.draw(new Line2D.Double(6.5, 6.5, 17.5, 17.5));
			g.draw(new Line2D.Double(17.5, 6.5, 6.5, 17.5));
			break;
		case COCHE:
			p.moveTo(5, 12.5); p.lineTo(10, 17.5); p.lineTo(19, 7);
			g.draw(p);
			break;
		case ALERTE:
			g.draw(new Ellipse2D.Double(3.5, 3.5, 17, 17));
			g.draw(new Line2D.Double(12, 7.8, 12, 13));
			g.fill(new Ellipse2D.Double(10.9, 15.3, 2.2, 2.2));
			break;
		case FICHIER:
			p.moveTo(6, 4); p.lineTo(13.5, 4); p.lineTo(18.5, 9); p.lineTo(18.5, 18.5); p.quadTo(18.5, 20.5, 16.5, 20.5);
			p.lineTo(7.5, 20.5); p.quadTo(5.5, 20.5, 5.5, 18.5); p.lineTo(5.5, 5.5); p.quadTo(5.5, 4, 6, 4);
			p.moveTo(13.5, 4); p.lineTo(13.5, 9); p.lineTo(18.5, 9);
			g.draw(p);
			break;
		case IMAGE:
			g.draw(new RoundRectangle2D.Double(3.5, 5, 17, 14, 4, 4));
			g.fill(new Ellipse2D.Double(7, 8, 3, 3));
			p.moveTo(4, 17); p.lineTo(9.5, 12.5); p.lineTo(13, 15.5); p.lineTo(15.5, 13); p.lineTo(20, 17);
			g.draw(p);
			break;
		case OEIL:
		case OEIL_BARRE:
			p.moveTo(2.5, 12); p.curveTo(6, 5.5, 18, 5.5, 21.5, 12); p.curveTo(18, 18.5, 6, 18.5, 2.5, 12);
			g.draw(p);
			g.draw(new Ellipse2D.Double(9, 9, 6, 6));
			if (type.equals(OEIL_BARRE)) g.draw(new Line2D.Double(4.5, 4.5, 19.5, 19.5));
			break;
		case BOUCLIER:
			p.moveTo(12, 3.5); p.lineTo(19, 6); p.lineTo(19, 11.5); p.curveTo(19, 16, 15.5, 19, 12, 20.5);
			p.curveTo(8.5, 19, 5, 16, 5, 11.5); p.lineTo(5, 6); p.closePath();
			g.draw(p);
			Path2D coche = new Path2D.Double();
			coche.moveTo(9, 12); coche.lineTo(11.3, 14.3); coche.lineTo(15.3, 9.8);
			g.draw(coche);
			break;
		case PLUS:
			g.draw(new Line2D.Double(12, 5, 12, 19));
			g.draw(new Line2D.Double(5, 12, 19, 12));
			break;
		case MUSIQUE:
			p.moveTo(9, 17.5); p.lineTo(9, 5.5); p.lineTo(19, 3.8); p.lineTo(19, 15.5);
			g.draw(p);
			g.draw(new Ellipse2D.Double(4, 15, 5, 4.5));
			g.draw(new Ellipse2D.Double(14, 13.2, 5, 4.5));
			break;
		case VIDEO:
			g.draw(new RoundRectangle2D.Double(3.5, 5, 17, 14, 4, 4));
			p.moveTo(10, 9); p.lineTo(15, 12); p.lineTo(10, 15); p.closePath();
			g.fill(p);
			break;
		case ARCHIVE:
			g.draw(new RoundRectangle2D.Double(3.5, 4.5, 17, 4.5, 2, 2));
			p.moveTo(5, 9); p.lineTo(5, 18); p.quadTo(5, 19.5, 6.5, 19.5); p.lineTo(17.5, 19.5); p.quadTo(19, 19.5, 19, 18); p.lineTo(19, 9);
			p.moveTo(10, 12.5); p.lineTo(14, 12.5);
			g.draw(p);
			break;
		case ETINCELLE:
			p.moveTo(12, 3.5); p.quadTo(13, 11, 20.5, 12); p.quadTo(13, 13, 12, 20.5); p.quadTo(11, 13, 3.5, 12); p.quadTo(11, 11, 12, 3.5);
			g.fill(p);
			break;
		case HORLOGE:
			g.draw(new Ellipse2D.Double(3.5, 3.5, 17, 17));
			p.moveTo(12, 7.5); p.lineTo(12, 12); p.lineTo(15, 14);
			g.draw(p);
			break;
		case PALETTE:
			p.moveTo(12, 3.5); p.curveTo(6.5, 3.5, 3.5, 7.5, 3.5, 12); p.curveTo(3.5, 16.5, 7, 20.5, 11.5, 20.5);
			p.curveTo(13.5, 20.5, 13.5, 18.5, 12.5, 17.5); p.curveTo(11.5, 16.3, 12.5, 14.5, 14, 14.5); p.lineTo(16.5, 14.5);
			p.curveTo(19, 14.5, 20.5, 12.8, 20.5, 10.5); p.curveTo(20.5, 6.5, 16.5, 3.5, 12, 3.5);
			g.draw(p);
			g.fill(new Ellipse2D.Double(7, 10, 2.4, 2.4));
			g.fill(new Ellipse2D.Double(10, 6.5, 2.4, 2.4));
			g.fill(new Ellipse2D.Double(14.5, 7.5, 2.4, 2.4));
			break;
		case FLECHE:
			p.moveTo(5, 12); p.lineTo(19, 12); p.moveTo(13.5, 6.5); p.lineTo(19, 12); p.lineTo(13.5, 17.5);
			g.draw(p);
			break;
		default:
			g.draw(new Arc2D.Double(4, 4, 16, 16, 0, 360, Arc2D.OPEN));
			break;
		}
	}

	/**
	 * Choisit l'icône d'un fichier selon son extension.
	 * @param nom le nom du fichier
	 * @return le type d'icône
	 */
	public static String pourFichier(String nom) {
		String ext = extension(nom);
		if (ext.matches("png|jpe?g|gif|bmp|webp|heic|svg")) return IMAGE;
		if (ext.matches("mp3|wav|flac|ogg|m4a|aac")) return MUSIQUE;
		if (ext.matches("mp4|mov|avi|mkv|webm")) return VIDEO;
		if (ext.matches("zip|rar|7z|tar|gz")) return ARCHIVE;
		return FICHIER;
	}

	/**
	 * Couleur de la tuile derrière l'icône d'un fichier, selon son type.
	 * @param nom le nom du fichier
	 * @return une couleur vive
	 */
	public static Color couleurFichier(String nom) {
		String ext = extension(nom);
		if (ext.matches("png|jpe?g|gif|bmp|webp|heic|svg")) return new Color(0xF2994A);
		if (ext.equals("pdf")) return new Color(0xE5484D);
		if (ext.matches("docx?|odt|rtf|txt|md")) return new Color(0x3B82F6);
		if (ext.matches("xlsx?|ods|csv")) return new Color(0x22A06B);
		if (ext.matches("pptx?|odp|key")) return new Color(0xF59E0B);
		if (ext.matches("mp3|wav|flac|ogg|m4a|aac")) return new Color(0xD946EF);
		if (ext.matches("mp4|mov|avi|mkv|webm")) return new Color(0xEC4899);
		if (ext.matches("zip|rar|7z|tar|gz")) return new Color(0x8B5CF6);
		if (ext.matches("java|py|js|c|cpp|html|css|json|xml")) return new Color(0x0EA5E9);
		return new Color(0x8E8E93);
	}

	/**
	 * @param nom un nom de fichier
	 * @return son extension en minuscules, sans le point ("" s'il n'en a pas)
	 */
	public static String extension(String nom) {
		int finNom = nom.indexOf(" (de ");
		String fin = finNom > 0 ? nom.substring(0, finNom) : nom;
		int point = fin.lastIndexOf('.');
		if (point < 0 || point == fin.length() - 1) return "";
		return fin.substring(point + 1).toLowerCase();
	}
}
