package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import view.composants.Bouton;
import view.composants.Icone;
import view.composants.Superposition;
import view.composants.Theme;
import view.composants.TitreMixte;
import view.composants.Verre;

/**
 * Fabrique des boîtes de dialogue de l'interface : une carte de verre flottante avec
 * une pastille d'icône, un titre, un sous-titre, le contenu et des boutons en bas.
 */
final class Dialogues {

	private Dialogues() {
	}

	/**
	 * Crée la carte d'une boîte de dialogue (vide au centre, sans boutons).
	 * @param titre le titre
	 * @param sousTitre la phrase d'explication sous le titre (peut être null)
	 * @param icone l'icône de la pastille ({@link Icone})
	 * @param largeur la largeur de la carte
	 * @return la carte, avec un BorderLayout : mettre le contenu au centre et les boutons au sud
	 */
	static Verre carte(String titre, String sousTitre, String icone, int largeur) {
		Verre carte = new Verre(Verre.Style.FLOTTANT, 26, 22, new BorderLayout(0, 18)) {
			private static final long serialVersionUID = 1L;

			@Override
			public Dimension getPreferredSize() {
				return new Dimension(largeur, super.getPreferredSize().height);
			}
		};
		JPanel entete = new JPanel(new BorderLayout(14, 0));
		entete.setOpaque(false);
		entete.add(pastille(icone, Theme.accent()), BorderLayout.WEST);
		JPanel textes = new JPanel(new BorderLayout(0, 3));
		textes.setOpaque(false);
		textes.add(TitreMixte.label(titre, Theme.titre(19f), Theme.ENCRE), BorderLayout.NORTH);
		if (sousTitre != null) {
			textes.add(TitreMixte.label("<html><div style='width:" + (largeur - 150) + "px'>" + sousTitre + "</div></html>",
					Theme.texte(13f), Theme.ENCRE_DOUCE), BorderLayout.CENTER);
		}
		entete.add(textes, BorderLayout.CENTER);
		carte.add(entete, BorderLayout.NORTH);
		return carte;
	}

	/**
	 * @param icone le type d'icône
	 * @param couleur la couleur de fond de la pastille
	 * @return une pastille carrée arrondie avec une icône blanche
	 */
	static JComponent pastille(String icone, Color couleur) {
		JLabel pastille = new JLabel(new Icone(icone, 22, Color.WHITE)) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				Theme.lisse(g2);
				g2.setPaint(new java.awt.GradientPaint(0, 0, Theme.melange(couleur, Color.WHITE, 0.2), 0, 44, couleur));
				g2.fill(new RoundRectangle2D.Double(0, 0, 44, 44, 16, 16));
				g2.dispose();
				super.paintComponent(g);
			}
		};
		pastille.setPreferredSize(new Dimension(44, 44));
		pastille.setVerticalAlignment(JLabel.CENTER);
		return pastille;
	}

	/**
	 * @param boutons les boutons, de gauche à droite
	 * @return une rangée de boutons alignés à droite
	 */
	static JPanel rangee(JComponent... boutons) {
		JPanel rangee = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
		rangee.setOpaque(false);
		for (JComponent bouton : boutons) rangee.add(bouton);
		return rangee;
	}

	/**
	 * Pose une question oui/non dans une boîte de dialogue.
	 * @param dans un composant de la fenêtre
	 * @param titre la question
	 * @param message le détail
	 * @param libelle le texte du bouton qui accepte
	 * @param danger true si l'action est dangereuse (bouton rouge)
	 * @param reponse appelée avec true (accepté) ou false (annulé, Échap, clic à côté)
	 */
	static void confirmer(JComponent dans, String titre, String message, String libelle, boolean danger,
			Consumer<Boolean> reponse) {
		Verre carte = carte(titre, message, danger ? Icone.CORBEILLE : Icone.ALERTE, 440);
		Bouton annuler = new Bouton("Annuler", null, Bouton.Style.CLAIR);
		Bouton ok = new Bouton(libelle, null, danger ? Bouton.Style.DANGER : Bouton.Style.PRINCIPAL);
		carte.add(rangee(annuler, ok), BorderLayout.SOUTH);
		final boolean[] repondu = { false };
		Superposition s = Superposition.ouvrir(dans, carte);
		s.setAction(() -> {
			if (!repondu[0]) {
				repondu[0] = true;
				reponse.accept(false);
			}
		});
		annuler.addActionListener(e -> s.fermer());
		ok.addActionListener(e -> {
			repondu[0] = true;
			reponse.accept(true);
			s.fermer();
		});
		ok.requestFocusInWindow();
	}
}
