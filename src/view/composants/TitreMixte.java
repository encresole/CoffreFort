package view.composants;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.JComponent;
import javax.swing.JLabel;

/**
 * Titre qui mélange un sans-serif gras et un serif italique, comme
 * « Votre studio tourne à <i>plein régime</i> » dans la vidéo de référence.
 * <p>
 * Les mots entre étoiles sont écrits en serif italique : {@code "Vos fichiers sont *à l'abri*."}.
 * Le caractère {@code \n} passe à la ligne.
 */
public class TitreMixte extends JComponent {
	private static final long serialVersionUID = 1L;

	private String texte;
	private final float taille;
	private Color couleur;

	/**
	 * @param texte le texte, avec les mots en italique entre étoiles
	 * @param taille la taille de la police
	 * @param couleur la couleur du texte
	 */
	public TitreMixte(String texte, float taille, Color couleur) {
		this.texte = texte;
		this.taille = taille;
		this.couleur = couleur;
		setOpaque(false);
	}

	/**
	 * @param nouveau le nouveau texte (mêmes règles que dans le constructeur)
	 */
	public void setTexte(String nouveau) {
		texte = nouveau;
		revalidate();
		repaint();
	}

	/**
	 * @param nouvelle la nouvelle couleur du texte
	 */
	public void setCouleur(Color nouvelle) {
		couleur = nouvelle;
		repaint();
	}

	@Override
	public Dimension getPreferredSize() {
		FontMetrics fm = getFontMetrics(Theme.titre(taille));
		String[] lignes = texte.split("\n");
		int largeur = 0;
		for (String ligne : lignes) {
			largeur = Math.max(largeur, largeurLigne(ligne));
		}
		// Petite marge : le dessin (lissé, positions fractionnaires) est un peu plus large que la mesure
		int marge = 4 + Math.round(taille * 0.2f);
		return new Dimension(largeur + marge, (int) (lignes.length * fm.getHeight() * 1.02) + 4);
	}

	/**
	 * @param ligne une ligne du titre
	 * @return sa largeur en pixels
	 */
	private int largeurLigne(String ligne) {
		String[] morceaux = ligne.split("\\*", -1);
		int largeur = 0;
		for (int i = 0; i < morceaux.length; i++) {
			Font police = (i % 2 == 0) ? Theme.titre(taille) : Theme.serif(taille * 1.04f);
			largeur += getFontMetrics(police).stringWidth(morceaux[i]);
		}
		return largeur;
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		Theme.lisse(g2);
		g2.setColor(couleur);
		FontMetrics fm = g2.getFontMetrics(Theme.titre(taille));
		int hauteurLigne = (int) (fm.getHeight() * 1.02);
		int y = fm.getAscent();
		for (String ligne : texte.split("\n")) {
			String[] morceaux = ligne.split("\\*", -1);
			int x = 0;
			for (int i = 0; i < morceaux.length; i++) {
				Font police = (i % 2 == 0) ? Theme.titre(taille) : Theme.serif(taille * 1.04f);
				g2.setFont(police);
				g2.drawString(morceaux[i], x, y);
				x += g2.getFontMetrics().stringWidth(morceaux[i]);
			}
			y += hauteurLigne;
		}
		g2.dispose();
	}

	/**
	 * Raccourci pour créer une étiquette de texte simple.
	 * @param texte le texte
	 * @param police la police
	 * @param couleur la couleur
	 * @return l'étiquette
	 */
	public static JLabel label(String texte, Font police, Color couleur) {
		JLabel label = new JLabel(texte);
		label.setFont(police);
		label.setForeground(couleur);
		return label;
	}
}
