package view.composants;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.RoundRectangle2D;

import javax.swing.BorderFactory;
import javax.swing.JTextField;
import javax.swing.text.JTextComponent;

/**
 * Champ de texte arrondi et translucide. Un anneau de la couleur d'accent apparaît en douceur
 * quand il a le focus, et un texte d'indication s'affiche tant qu'il est vide.
 */
public class ChampTexte extends JTextField {
	private static final long serialVersionUID = 1L;

	private final String indice;
	private final String icone;
	private final ValeurAnimee focus = new ValeurAnimee(this, 0, 200);

	/**
	 * @param indice le texte affiché en gris quand le champ est vide
	 * @param icone l'icône à gauche ({@link Icone}), ou null
	 */
	public ChampTexte(String indice, String icone) {
		this.indice = indice;
		this.icone = icone;
		prepare(this, icone != null, false, focus);
	}

	/**
	 * Réglages communs aux champs de texte et de mot de passe.
	 * @param champ le champ
	 * @param avecIcone true si une icône est dessinée à gauche
	 * @param avecOeil true si un œil est dessiné à droite
	 * @param focus la valeur animée de l'anneau de focus
	 */
	static void prepare(JTextComponent champ, boolean avecIcone, boolean avecOeil, ValeurAnimee focus) {
		champ.setOpaque(false);
		champ.setFont(Theme.texte(14.5f));
		champ.setForeground(Theme.ENCRE);
		champ.setCaretColor(Theme.accent());
		champ.setSelectionColor(Theme.alpha(Theme.accent(), 70));
		champ.setSelectedTextColor(Theme.ENCRE);
		champ.setBorder(BorderFactory.createEmptyBorder(0, avecIcone ? 40 : 16, 0, avecOeil ? 42 : 16));
		champ.addFocusListener(new FocusAdapter() {
			@Override
			public void focusGained(FocusEvent e) {
				focus.vers(1);
				champ.setCaretColor(Theme.accent());
			}

			@Override
			public void focusLost(FocusEvent e) {
				focus.vers(0);
			}
		});
	}

	@Override
	public Dimension getPreferredSize() {
		return new Dimension(Math.max(super.getPreferredSize().width, 260), 44);
	}

	@Override
	protected void paintComponent(Graphics g) {
		peindreFond((Graphics2D) g, this, focus.get(), icone);
		super.paintComponent(g);
		peindreIndice((Graphics2D) g, this, indice);
	}

	/**
	 * Dessine le fond arrondi, l'anneau de focus et l'icône d'un champ.
	 * @param g le contexte graphique
	 * @param champ le champ
	 * @param f l'avancement de l'animation du focus (0 à 1)
	 * @param icone l'icône à gauche, ou null
	 */
	static void peindreFond(Graphics2D g, JTextComponent champ, double f, String icone) {
		Graphics2D g2 = (Graphics2D) g.create();
		Theme.lisse(g2);
		int w = champ.getWidth();
		int h = champ.getHeight();
		RoundRectangle2D forme = new RoundRectangle2D.Double(2, 2, w - 4, h - 4, 16, 16);
		if (f > 0.01) {
			g2.setColor(Theme.alpha(Theme.accent(), (int) (60 * f)));
			g2.setStroke(new BasicStroke(4f));
			g2.draw(forme);
		}
		g2.setColor(new Color(255, 255, 255, (int) (150 + 80 * f)));
		g2.fill(forme);
		g2.setStroke(new BasicStroke(1f));
		g2.setColor(Theme.melange(new Color(0x2A, 0x1B, 0x16, 30), Theme.alpha(Theme.accent(), 200), f));
		g2.draw(forme);
		if (icone != null) {
			new Icone(icone, 17, Theme.melange(Theme.ENCRE_PALE, Theme.accent(), f)).paintIcon(champ, g2, 14, (h - 17) / 2);
		}
		g2.dispose();
	}

	/**
	 * Dessine le texte d'indication si le champ est vide.
	 * @param g le contexte graphique
	 * @param champ le champ
	 * @param indice le texte d'indication
	 */
	static void peindreIndice(Graphics2D g, JTextComponent champ, String indice) {
		if (indice == null || champ.getDocument().getLength() > 0) return;
		Graphics2D g2 = (Graphics2D) g.create();
		Theme.lisse(g2);
		g2.setFont(champ.getFont());
		g2.setColor(Theme.ENCRE_PALE);
		FontMetrics fm = g2.getFontMetrics();
		int y = (champ.getHeight() - fm.getHeight()) / 2 + fm.getAscent();
		g2.drawString(indice, champ.getInsets().left, y);
		g2.dispose();
	}
}
