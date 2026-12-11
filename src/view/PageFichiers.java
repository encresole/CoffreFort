package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import model.Configs;
import view.composants.Bouton;
import view.composants.ChampTexte;
import view.composants.Defilement;
import view.composants.GrilleFichiers;
import view.composants.Icone;
import view.composants.Segment;
import view.composants.Theme;
import view.composants.TitreMixte;
import view.composants.ValeurAnimee;
import view.composants.Verre;

/**
 * Liste des fichiers sous forme de grille, avec un filtre par type (contrôle segmenté),
 * un champ qui filtre au fil de la frappe, et une barre d'actions qui monte du bas
 * dès qu'un fichier est sélectionné.
 * <p>
 * La même classe sert pour « Mes fichiers » et pour « Partagés avec moi ».
 */
class PageFichiers extends JPanel {
	private static final long serialVersionUID = 1L;

	private final Espace espace;
	private final boolean modePartages;
	private final GrilleFichiers grille = new GrilleFichiers(false);
	private final Segment filtre = new Segment("Tous", "Documents", "Images", "Audio et vidéo");
	private final ChampTexte recherche = new ChampTexte("Filtrer par nom…", Icone.LOUPE);
	private final JLabel compte = TitreMixte.label("", Theme.texte(13.5f), Theme.ENCRE_DOUCE);
	private final Vide vide;
	private final BarreSelection barreSelection = new BarreSelection();
	private List<String> tous = new ArrayList<String>();

	/**
	 * @param espace l'espace personnel
	 * @param modePartages true pour la page « Partagés avec moi »
	 */
	PageFichiers(Espace espace, boolean modePartages) {
		super(new BorderLayout());
		this.espace = espace;
		this.modePartages = modePartages;
		setOpaque(false);

		TitreMixte titre = new TitreMixte(modePartages ? "Partagés *avec moi*" : "Mes *fichiers*", 30f, Theme.ENCRE);
		JComponent entete;
		if (modePartages) {
			Bouton partager = Espace.boutonSombre("Partager un fichier", Icone.PARTAGE);
			partager.addActionListener(e -> espace.partager(null, null));
			entete = espace.entete(titre, "Ouverts avec votre clé privée RSA : le serveur ne peut pas les lire", partager);
		} else {
			Bouton importer = Espace.boutonSombre("Importer", Icone.PLUS);
			importer.addActionListener(e -> espace.importer(false));
			entete = espace.entete(titre, "Chiffrés avec AES-256-GCM avant de quitter votre ordinateur", importer);
		}

		JPanel outils = new JPanel(new BorderLayout(12, 0));
		outils.setOpaque(false);
		outils.setBorder(BorderFactory.createEmptyBorder(4, 14, 10, 14));
		JPanel gauche = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
		gauche.setOpaque(false);
		gauche.add(filtre);
		outils.add(gauche, BorderLayout.WEST);
		JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
		droite.setOpaque(false);
		droite.add(compte);
		recherche.setPreferredSize(new Dimension(240, 42));
		droite.add(recherche);
		outils.add(droite, BorderLayout.EAST);

		JPanel haut = new JPanel(new BorderLayout());
		haut.setOpaque(false);
		haut.add(entete, BorderLayout.NORTH);
		haut.add(outils, BorderLayout.SOUTH);
		add(haut, BorderLayout.NORTH);

		vide = modePartages
				? Vide.creer(Icone.PARTAGE, "Personne ne vous a encore partagé de fichier",
						"Quand quelqu'un vous partage un fichier, il apparaît ici, déjà prêt à être déchiffré.")
				: Vide.creer(Icone.DOSSIER, "Aucun fichier",
						"Importez un fichier ou glissez-le dans la fenêtre : il sera chiffré avant de partir.");
		JPanel centre = new JPanel(new BorderLayout());
		centre.setOpaque(false);
		centre.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 10));
		centre.add(grille, BorderLayout.NORTH);
		centre.add(vide, BorderLayout.CENTER);
		add(new Defilement(centre), BorderLayout.CENTER);
		add(barreSelection, BorderLayout.SOUTH);

		filtre.setAction(i -> applique());
		recherche.getDocument().addDocumentListener(new DocumentListener() {
			@Override
			public void insertUpdate(DocumentEvent e) {
				applique();
			}

			@Override
			public void removeUpdate(DocumentEvent e) {
				applique();
			}

			@Override
			public void changedUpdate(DocumentEvent e) {
				applique();
			}
		});
		grille.setActionSelection(barreSelection::setSelection);
		grille.setActionOuvrir(espace::ouvrirFichier);
	}

	/**
	 * @param noms les fichiers à afficher (avant les filtres)
	 */
	void setFichiers(List<String> noms) {
		tous = new ArrayList<String>(noms);
		applique();
	}

	/**
	 * Applique le filtre par type et le texte recherché, puis met la grille à jour.
	 */
	private void applique() {
		String texte = recherche.getText().trim().toLowerCase();
		List<String> resultat = new ArrayList<String>();
		for (String nom : tous) {
			String type = Icone.pourFichier(nom);
			boolean garde;
			switch (filtre.getChoix()) {
			case 1:
				garde = type.equals(Icone.FICHIER) || type.equals(Icone.ARCHIVE);
				break;
			case 2:
				garde = type.equals(Icone.IMAGE);
				break;
			case 3:
				garde = type.equals(Icone.MUSIQUE) || type.equals(Icone.VIDEO);
				break;
			default:
				garde = true;
				break;
			}
			if (garde && (texte.isEmpty() || Configs.nomVisible(nom).toLowerCase().contains(texte))) resultat.add(nom);
		}
		grille.setFichiers(resultat);
		compte.setText(resultat.size() + (resultat.size() > 1 ? " fichiers" : " fichier"));
		boolean rien = resultat.isEmpty();
		vide.setVisible(rien);
		if (rien && !tous.isEmpty()) {
			vide.setTextes("Aucun résultat", "Aucun fichier ne correspond à ce filtre.");
		} else if (rien) {
			vide.setTextes(modePartages ? "Personne ne vous a encore partagé de fichier" : "Aucun fichier",
					modePartages ? "Quand quelqu'un vous partage un fichier, il apparaît ici, déjà prêt à être déchiffré."
							: "Importez un fichier ou glissez-le dans la fenêtre : il sera chiffré avant de partir.");
		}
		revalidate();
		repaint();
	}

	/**
	 * Barre d'actions en verre sombre qui monte du bas quand des fichiers sont sélectionnés.
	 */
	private class BarreSelection extends JPanel {
		private static final long serialVersionUID = 1L;
		private final ValeurAnimee ouverture = new ValeurAnimee(this, 0, 320) {
		};
		private final JLabel texte = TitreMixte.label("", Theme.moyen(13.5f), Color.WHITE);
		private final Bouton partager = new Bouton("Partager", Icone.PARTAGE, Bouton.Style.FANTOME);
		private final Bouton masquer = new Bouton("Masquer", Icone.OEIL_BARRE, Bouton.Style.FANTOME);
		private List<String> selection = new ArrayList<String>();

		/**
		 * Crée la barre (repliée) et ses boutons.
		 */
		BarreSelection() {
			super(new BorderLayout());
			setOpaque(false);
			Verre pilule = new Verre(Verre.Style.SOMBRE, 22, 2, new BorderLayout(10, 0));
			texte.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
			pilule.add(texte, BorderLayout.WEST);
			JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
			boutons.setOpaque(false);
			Bouton telecharger = new Bouton("Télécharger", Icone.TELECHARGER, Bouton.Style.FANTOME);
			Bouton supprimer = new Bouton("Supprimer", Icone.CORBEILLE, Bouton.Style.FANTOME);
			Bouton fermer = new Bouton("", Icone.CROIX, Bouton.Style.FANTOME);
			for (Bouton b : new Bouton[] { telecharger, partager, masquer, supprimer, fermer }) {
				b.setForeground(Color.WHITE);
				b.setHauteur(36);
				boutons.add(b);
			}
			supprimer.setForeground(new Color(0xFF8A80));
			pilule.add(boutons, BorderLayout.EAST);
			add(pilule, BorderLayout.CENTER);
			setBorder(BorderFactory.createEmptyBorder(0, 40, 0, 40));

			telecharger.addActionListener(e -> espace.telecharger(selection));
			partager.addActionListener(e -> {
				if (selection.size() == 1) espace.partager(selection.get(0), null);
			});
			masquer.addActionListener(e -> {
				espace.masquer(selection);
				grille.deselectionne();
			});
			supprimer.addActionListener(e -> espace.supprimer(new ArrayList<String>(selection), grille::deselectionne));
			fermer.addActionListener(e -> grille.deselectionne());
		}

		/**
		 * @param noms les fichiers sélectionnés
		 */
		void setSelection(List<String> noms) {
			selection = noms;
			int n = noms.size();
			texte.setText(n + (n > 1 ? " fichiers sélectionnés" : " fichier sélectionné"));
			partager.setEnabled(n == 1);
			boolean images = false;
			for (String nom : noms) images |= Configs.estImage(nom);
			masquer.setEnabled(images);
			ouvrir(n > 0);
		}

		/**
		 * @param oui true pour faire monter la barre, false pour la faire redescendre
		 */
		private void ouvrir(boolean oui) {
			ouverture.vers(oui ? 1 : 0);
			// La hauteur change à chaque image : on redemande la mise en page pendant l'animation
			javax.swing.Timer suivi = new javax.swing.Timer(16, null);
			final long fin = System.currentTimeMillis() + 360;
			suivi.addActionListener(e -> {
				revalidate();
				if (System.currentTimeMillis() > fin) suivi.stop();
			});
			suivi.start();
		}

		@Override
		public Dimension getPreferredSize() {
			return new Dimension(100, (int) (96 * ouverture.get()));
		}

		@Override
		public void paint(Graphics g) {
			double o = ouverture.get();
			if (o < 0.01) return;
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) Math.min(1, o)));
			g2.translate(0, (1 - o) * 30);
			super.paint(g2);
			g2.dispose();
		}
	}
}
