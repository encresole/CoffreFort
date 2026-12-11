package view;

import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;

import javax.swing.JPanel;

import view.composants.GrilleFichiers;
import view.composants.Icone;
import view.composants.Theme;

/**
 * « État vide » : ce qu'on affiche quand une liste n'a rien à montrer (une grande icône
 * dans un cercle doux, un titre et une phrase d'explication).
 */
final class Vide extends JPanel {
	private static final long serialVersionUID = 1L;

	private final String icone;
	private String titre;
	private String texte;

	/**
	 * @param icone l'icône
	 * @param titre le titre
	 * @param texte l'explication
	 */
	private Vide(String icone, String titre, String texte) {
		this.icone = icone;
		this.titre = titre;
		this.texte = texte;
		setOpaque(false);
	}

	/**
	 * @param icone l'icône
	 * @param titre le titre
	 * @param texte l'explication
	 * @return le panneau « vide »
	 */
	static Vide creer(String icone, String titre, String texte) {
		return new Vide(icone, titre, texte);
	}

	/**
	 * @param nouveauTitre le titre
	 * @param nouveauTexte l'explication
	 */
	void setTextes(String nouveauTitre, String nouveauTexte) {
		titre = nouveauTitre;
		texte = nouveauTexte;
		repaint();
	}

	@Override
	public Dimension getPreferredSize() {
		return new Dimension(300, 230);
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		Theme.lisse(g2);
		int cx = getWidth() / 2;
		int y = 24;
		g2.setColor(Theme.alpha(Theme.accent(), 28));
		g2.fill(new Ellipse2D.Double(cx - 46, y, 92, 92));
		g2.setColor(Theme.alpha(Theme.accent(), 45));
		g2.fill(new Ellipse2D.Double(cx - 32, y + 14, 64, 64));
		new Icone(icone, 30, Theme.accentFonce()).paintIcon(this, g2, cx - 15, y + 31);
		g2.setFont(Theme.titre(18f));
		FontMetrics fm = g2.getFontMetrics();
		g2.setColor(Theme.ENCRE);
		g2.drawString(titre, cx - fm.stringWidth(titre) / 2, y + 126);
		g2.setFont(Theme.texte(13.5f));
		g2.setColor(Theme.ENCRE_DOUCE);
		FontMetrics ft = g2.getFontMetrics();
		// Le texte est découpé en lignes qui tiennent dans 420 pixels
		int largeurMax = Math.min(420, getWidth() - 40);
		StringBuilder ligne = new StringBuilder();
		int yl = y + 152;
		for (String mot : texte.split(" ")) {
			if (ft.stringWidth(ligne + mot) > largeurMax && ligne.length() > 0) {
				String l = ligne.toString().trim();
				g2.drawString(l, cx - ft.stringWidth(l) / 2, yl);
				yl += ft.getHeight();
				ligne = new StringBuilder();
			}
			ligne.append(mot).append(' ');
		}
		String l = GrilleFichiers.coupe(g2, ligne.toString().trim(), largeurMax);
		g2.drawString(l, cx - ft.stringWidth(l) / 2, yl);
		g2.dispose();
	}
}
