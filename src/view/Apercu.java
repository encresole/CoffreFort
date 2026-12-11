package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JComponent;
import javax.swing.JPanel;

import model.Configs;
import view.composants.Bouton;
import view.composants.Icone;
import view.composants.Superposition;
import view.composants.Theme;
import view.composants.TitreMixte;
import view.composants.Verre;

/**
 * Aperçu d'une image déchiffrée en mémoire (rien n'est écrit sur le disque),
 * avec les actions utiles : télécharger, masquer ou rendre visible, supprimer.
 */
final class Apercu {

	private Apercu() {
	}

	/**
	 * Ouvre l'aperçu d'une image.
	 * @param espace l'espace personnel
	 * @param nom le nom du fichier
	 * @param image l'image déchiffrée
	 * @param taille la taille du fichier, en octets
	 */
	static void ouvrir(Espace espace, String nom, BufferedImage image, int taille) {
		Dimension ecran = espace.getSize();
		int largeurMax = Math.max(400, ecran.width - 260);
		int hauteurMax = Math.max(300, ecran.height - 260);
		double echelle = Math.min(1, Math.min(largeurMax / (double) image.getWidth(), hauteurMax / (double) image.getHeight()));
		int w = Math.max(360, (int) (image.getWidth() * echelle));
		int h = (int) (image.getHeight() * echelle);

		Verre carte = new Verre(Verre.Style.FLOTTANT, 24, 14, new BorderLayout(0, 12));
		JComponent vue = new JComponent() {
			private static final long serialVersionUID = 1L;

			@Override
			public Dimension getPreferredSize() {
				return new Dimension(w, h);
			}

			@Override
			protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				Theme.lisse(g2);
				double e = Math.min(getWidth() / (double) image.getWidth(), getHeight() / (double) image.getHeight());
				int dw = (int) (image.getWidth() * e);
				int dh = (int) (image.getHeight() * e);
				g2.clip(new RoundRectangle2D.Double((getWidth() - dw) / 2.0, (getHeight() - dh) / 2.0, dw, dh, 16, 16));
				g2.drawImage(image, (getWidth() - dw) / 2, (getHeight() - dh) / 2, dw, dh, null);
				g2.dispose();
			}
		};
		carte.add(vue, BorderLayout.CENTER);

		JPanel bas = new JPanel(new BorderLayout());
		bas.setOpaque(false);
		JPanel textes = new JPanel(new BorderLayout(0, 2));
		textes.setOpaque(false);
		textes.add(TitreMixte.label(Configs.nomVisible(nom), Theme.moyen(15f), Theme.ENCRE), BorderLayout.NORTH);
		textes.add(TitreMixte.label(image.getWidth() + " × " + image.getHeight() + " px · " + String.format("%.1f", taille / 1024.0)
				+ " Ko · déchiffré en mémoire", Theme.texte(12.5f), Theme.ENCRE_DOUCE), BorderLayout.CENTER);
		bas.add(textes, BorderLayout.WEST);

		List<String> liste = new ArrayList<String>();
		liste.add(nom);
		Bouton telecharger = new Bouton("Télécharger", Icone.TELECHARGER, Bouton.Style.CLAIR);
		boolean masque = Configs.estMasque(nom);
		Bouton masquer = new Bouton(masque ? "Rendre visible" : "Masquer", masque ? Icone.OEIL : Icone.OEIL_BARRE, Bouton.Style.CLAIR);
		Bouton supprimer = new Bouton("", Icone.CORBEILLE, Bouton.Style.DANGER);
		supprimer.setToolTipText("Supprimer");
		Bouton fermer = new Bouton("Fermer", null, Bouton.Style.SOMBRE);
		bas.add(Dialogues.rangee(telecharger, masquer, supprimer, fermer), BorderLayout.EAST);
		carte.add(bas, BorderLayout.SOUTH);

		Superposition s = Superposition.ouvrir(espace, carte);
		fermer.addActionListener(e -> s.fermer());
		telecharger.addActionListener(e -> espace.telecharger(liste));
		masquer.addActionListener(e -> {
			s.fermer();
			if (masque) {
				espace.rendreVisibles(liste);
			} else {
				espace.masquer(liste);
			}
		});
		supprimer.addActionListener(e -> {
			s.fermer();
			espace.supprimer(liste, null);
		});
		carte.setBackground(Color.WHITE);
	}
}
