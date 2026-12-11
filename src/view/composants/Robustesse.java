package view.composants;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JComponent;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;

/**
 * Jauge de robustesse d'un mot de passe, mise à jour à chaque touche : quatre segments
 * qui se remplissent et changent de couleur, et une phrase qui dit ce qui manque.
 * <p>
 * Les règles sont les mêmes que celles du serveur : 8 caractères minimum, une majuscule,
 * une minuscule, un chiffre et un caractère spécial.
 */
public class Robustesse extends JComponent {
	private static final long serialVersionUID = 1L;

	private final ValeurAnimee niveau = new ValeurAnimee(this, 0, 300);
	private String conseil = "8 caractères, majuscule, minuscule, chiffre et symbole";

	/**
	 * @param champ le champ de mot de passe à surveiller
	 */
	public Robustesse(JTextComponent champ) {
		setOpaque(false);
		champ.getDocument().addDocumentListener(new DocumentListener() {
			@Override
			public void insertUpdate(DocumentEvent e) {
				evalue(champ.getText());
			}

			@Override
			public void removeUpdate(DocumentEvent e) {
				evalue(champ.getText());
			}

			@Override
			public void changedUpdate(DocumentEvent e) {
				evalue(champ.getText());
			}
		});
	}

	/**
	 * Calcule le niveau du mot de passe (0 à 4) et le conseil à afficher.
	 * @param mdp le mot de passe tapé
	 */
	private void evalue(String mdp) {
		boolean majuscule = false, minuscule = false, chiffre = false, special = false;
		for (char c : mdp.toCharArray()) {
			if (Character.isUpperCase(c)) majuscule = true;
			else if (Character.isLowerCase(c)) minuscule = true;
			else if (Character.isDigit(c)) chiffre = true;
			else special = true;
		}
		int criteres = (majuscule ? 1 : 0) + (minuscule ? 1 : 0) + (chiffre ? 1 : 0) + (special ? 1 : 0);
		boolean fort = mdp.length() >= 8 && criteres == 4;
		int n;
		if (mdp.isEmpty()) n = 0;
		else if (fort && mdp.length() >= 12) n = 4;
		else if (fort) n = 3;
		else if (criteres >= 3 && mdp.length() >= 6) n = 2;
		else n = 1;

		if (mdp.isEmpty()) conseil = "8 caractères, majuscule, minuscule, chiffre et symbole";
		else if (mdp.length() < 8) conseil = "Encore " + (8 - mdp.length()) + " caractère(s)";
		else if (!majuscule) conseil = "Ajoutez une majuscule";
		else if (!minuscule) conseil = "Ajoutez une minuscule";
		else if (!chiffre) conseil = "Ajoutez un chiffre";
		else if (!special) conseil = "Ajoutez un symbole (!, ?, #…)";
		else if (n == 3) conseil = "Bon mot de passe";
		else conseil = "Excellent mot de passe";
		niveau.vers(n);
	}

	/**
	 * @param n le niveau (0 à 4)
	 * @return la couleur de la jauge
	 */
	private static Color couleur(double n) {
		Color[] couleurs = { new Color(0xE0484B), new Color(0xE0484B), new Color(0xF59E0B), new Color(0x2E9E6A), new Color(0x1F8A5B) };
		int bas = (int) Math.max(0, Math.min(3, Math.floor(n)));
		return Theme.melange(couleurs[bas], couleurs[bas + 1], n - bas);
	}

	@Override
	public Dimension getPreferredSize() {
		return new Dimension(260, 30);
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		Theme.lisse(g2);
		double n = niveau.get();
		int largeur = (getWidth() - 3 * 6) / 4;
		for (int i = 0; i < 4; i++) {
			double rempli = Math.max(0, Math.min(1, n - i));
			RoundRectangle2D segment = new RoundRectangle2D.Double(i * (largeur + 6), 0, largeur, 5, 5, 5);
			g2.setColor(new Color(0x2A, 0x1B, 0x16, 25));
			g2.fill(segment);
			if (rempli > 0) {
				g2.setColor(couleur(n));
				g2.fill(new RoundRectangle2D.Double(i * (largeur + 6), 0, largeur * rempli, 5, 5, 5));
			}
		}
		g2.setFont(Theme.texte(12f));
		g2.setColor(n >= 3 ? couleur(n) : Theme.ENCRE_DOUCE);
		g2.drawString(conseil, 0, 24);
		g2.dispose();
	}
}
