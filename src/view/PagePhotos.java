package view;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.Image;
import java.awt.Insets;
import java.awt.geom.Ellipse2D;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import controller.Erreur;
import model.CodeSecret;
import model.Configs;
import view.composants.GrilleSouple;
import view.composants.Animation;
import view.composants.Bouton;
import view.composants.ChampMotDePasse;
import view.composants.Defilement;
import view.composants.GrilleFichiers;
import view.composants.Icone;
import view.composants.Theme;
import view.composants.TitreMixte;
import view.composants.Transitions;
import view.composants.ValeurAnimee;
import view.composants.Verre;

/**
 * Album « Photos masquées » : des photos rangées à part, qui n'apparaissent pas dans la liste
 * normale et qu'on ne voit qu'après avoir tapé un code (comme l'album masqué d'un téléphone).
 * <p>
 * Le code est gardé haché sur ce poste ({@link CodeSecret}). L'album se reverrouille dès qu'on
 * change de page ou qu'on se déconnecte, et les miniatures sont alors effacées de la mémoire.
 */
class PagePhotos extends JPanel {
	private static final long serialVersionUID = 1L;

	private final Espace espace;
	private final Transitions etats = new Transitions();
	private final GrilleFichiers grille = new GrilleFichiers(true);
	private final ChampMotDePasse code = new ChampMotDePasse("Code");
	private final ChampMotDePasse confirmation = new ChampMotDePasse("Confirmer le code");
	private final JLabel titreVerrou = TitreMixte.label("", Theme.titre(26f), Theme.ENCRE);
	private final JLabel texteVerrou = TitreMixte.label("", Theme.texte(14f), Theme.ENCRE_DOUCE);
	private final Bouton deverrouiller = new Bouton("Déverrouiller", Icone.CADENAS_OUVERT, Bouton.Style.PRINCIPAL);
	private final Verre carteVerrou;
	private final Cadenas cadenas = new Cadenas();
	private final Vide vide;
	private final JLabel compte = TitreMixte.label("", Theme.texte(13.5f), Theme.ENCRE_DOUCE);
	private final Bouton rendreVisible = new Bouton("Rendre visible", Icone.OEIL, Bouton.Style.CLAIR);
	private final Bouton supprimer = new Bouton("Supprimer", Icone.CORBEILLE, Bouton.Style.DANGER);
	private boolean deverrouille = false;
	private CodeSecret codeSecret;
	private List<String> masques = new ArrayList<String>();
	private final Set<String> miniaturesDemandees = new HashSet<String>();

	/**
	 * @param espace l'espace personnel
	 */
	PagePhotos(Espace espace) {
		super(new BorderLayout());
		this.espace = espace;
		setOpaque(false);

		// État verrouillé : une carte au centre avec le cadenas et le code
		JPanel verrou = new JPanel(new GrilleSouple());
		verrou.setOpaque(false);
		carteVerrou = new Verre(Verre.Style.CARTE, 28, 26, new GrilleSouple()) {
			private static final long serialVersionUID = 1L;

			@Override
			public Dimension getPreferredSize() {
				return new Dimension(430, super.getPreferredSize().height);
			}
		};
		GridBagConstraints gbc = new GridBagConstraints();
		gbc.gridx = 0;
		gbc.fill = GridBagConstraints.HORIZONTAL;
		gbc.weightx = 1;
		gbc.gridy = 0;
		JPanel ligneCadenas = new JPanel(new FlowLayout(FlowLayout.CENTER));
		ligneCadenas.setOpaque(false);
		ligneCadenas.add(cadenas);
		carteVerrou.add(ligneCadenas, gbc);
		gbc.gridy = 1;
		gbc.insets = new Insets(6, 0, 4, 0);
		titreVerrou.setHorizontalAlignment(JLabel.CENTER);
		carteVerrou.add(titreVerrou, gbc);
		gbc.gridy = 2;
		gbc.insets = new Insets(0, 0, 18, 0);
		texteVerrou.setHorizontalAlignment(JLabel.CENTER);
		carteVerrou.add(texteVerrou, gbc);
		gbc.gridy = 3;
		gbc.insets = new Insets(0, 0, 10, 0);
		carteVerrou.add(code, gbc);
		gbc.gridy = 4;
		carteVerrou.add(confirmation, gbc);
		gbc.gridy = 5;
		gbc.insets = new Insets(6, 0, 0, 0);
		deverrouiller.setHauteur(44);
		JPanel ligneBouton = new JPanel(new BorderLayout());
		ligneBouton.setOpaque(false);
		ligneBouton.add(deverrouiller);
		carteVerrou.add(ligneBouton, gbc);
		verrou.add(carteVerrou);

		// État déverrouillé : l'en-tête et la galerie
		JPanel galerie = new JPanel(new BorderLayout());
		galerie.setOpaque(false);
		Bouton importer = Espace.boutonSombre("Ajouter des photos", Icone.PLUS);
		importer.addActionListener(e -> espace.importer(true));
		Bouton verrouiller = new Bouton("Verrouiller", Icone.CADENAS, Bouton.Style.CLAIR);
		verrouiller.addActionListener(e -> verrouiller());
		galerie.add(espace.entete(new TitreMixte("Photos *masquées*", 30f, Theme.ENCRE),
				"Invisibles dans vos fichiers, chiffrées comme le reste, protégées par votre code", verrouiller, importer),
				BorderLayout.NORTH);

		JPanel outils = new JPanel(new BorderLayout());
		outils.setOpaque(false);
		outils.setBorder(BorderFactory.createEmptyBorder(0, 16, 8, 14));
		outils.add(compte, BorderLayout.WEST);
		JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
		actions.setOpaque(false);
		Bouton telecharger = new Bouton("Télécharger", Icone.TELECHARGER, Bouton.Style.CLAIR);
		actions.add(telecharger);
		actions.add(rendreVisible);
		actions.add(supprimer);
		outils.add(actions, BorderLayout.EAST);

		JPanel centre = new JPanel(new BorderLayout());
		centre.setOpaque(false);
		centre.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 10));
		centre.add(grille, BorderLayout.NORTH);
		vide = Vide.creer(Icone.IMAGE, "Aucune photo masquée",
				"Ajoutez des photos ici, ou sélectionnez une image dans « Mes fichiers » puis « Masquer ».");
		centre.add(vide, BorderLayout.CENTER);
		JPanel corps = new JPanel(new BorderLayout());
		corps.setOpaque(false);
		corps.add(outils, BorderLayout.NORTH);
		corps.add(new Defilement(centre), BorderLayout.CENTER);
		galerie.add(corps, BorderLayout.CENTER);

		etats.ajouter("verrou", verrou);
		etats.ajouter("galerie", galerie);
		add(etats, BorderLayout.CENTER);

		grille.setActionOuvrir(espace::ouvrirFichier);
		grille.setActionSelection(selection -> {
			boolean une = !selection.isEmpty();
			telecharger.setEnabled(une);
			rendreVisible.setEnabled(une);
			supprimer.setEnabled(une);
		});
		telecharger.setEnabled(false);
		rendreVisible.setEnabled(false);
		supprimer.setEnabled(false);
		telecharger.addActionListener(e -> espace.telecharger(grille.getSelection()));
		rendreVisible.addActionListener(e -> {
			espace.rendreVisibles(grille.getSelection());
			grille.deselectionne();
		});
		supprimer.addActionListener(e -> espace.supprimer(grille.getSelection(), grille::deselectionne));
		deverrouiller.addActionListener(e -> valider());
		code.addActionListener(e -> {
			if (confirmation.isVisible()) {
				confirmation.requestFocusInWindow();
			} else {
				valider();
			}
		});
		confirmation.addActionListener(e -> valider());
	}

	/**
	 * Verrouille l'album : retour à la carte du code et oubli des miniatures.
	 */
	void verrouiller() {
		deverrouille = false;
		miniaturesDemandees.clear();
		grille.videApercus();
		grille.deselectionne();
		code.setText("");
		confirmation.setText("");
		cadenas.ouverture.fixe(0);
		String user = espace.getUser();
		codeSecret = user == null ? null : new CodeSecret(user);
		boolean creation = codeSecret != null && !codeSecret.existe();
		confirmation.setVisible(creation);
		titreVerrou.setText(creation ? "Choisissez un code" : "Photos masquées");
		texteVerrou.setText(creation ? "Il protège cet album sur ce poste (4 caractères minimum)."
				: "Tapez votre code pour afficher vos photos.");
		deverrouiller.setText(creation ? "Créer le code" : "Déverrouiller");
		etats.afficher("verrou", false);
	}

	/**
	 * Appelée quand la page devient visible : le curseur va dans le champ du code.
	 */
	void surAffichage() {
		if (!deverrouille) code.requestFocusInWindow();
	}

	/**
	 * @return true si l'album est déverrouillé
	 */
	boolean estDeverrouille() {
		return deverrouille;
	}

	/**
	 * Vérifie (ou crée) le code, puis ouvre l'album avec l'animation du cadenas.
	 */
	private void valider() {
		if (codeSecret == null) return;
		String saisi = code.texte();
		if (!codeSecret.existe()) {
			if (!CodeSecret.valide(saisi)) {
				refuse("Le code doit faire au moins 4 caractères");
				return;
			}
			if (!saisi.equals(confirmation.texte())) {
				refuse("Les deux codes sont différents");
				return;
			}
			try {
				codeSecret.definir(saisi);
			} catch (IOException e) {
				refuse("Impossible d'enregistrer le code sur ce poste");
				return;
			}
		} else if (!codeSecret.verifier(saisi)) {
			refuse("Code incorrect");
			return;
		}
		// Le cadenas s'ouvre, puis la galerie arrive
		cadenas.ouverture.vers(1);
		javax.swing.Timer suite = new javax.swing.Timer(Animation.actives() ? 420 : 1, e -> {
			deverrouille = true;
			etats.afficher("galerie", true);
			majGalerie();
		});
		suite.setRepeats(false);
		suite.start();
	}

	/**
	 * Code refusé : la carte tremble et un message s'affiche.
	 * @param message la raison
	 */
	private void refuse(String message) {
		Animation.secouer(carteVerrou);
		code.setText("");
		confirmation.setText("");
		new Erreur(message);
	}

	/**
	 * @param tous tous les fichiers de l'utilisateur (on garde les photos masquées)
	 */
	void setFichiers(List<String> tous) {
		masques = new ArrayList<String>();
		for (String nom : tous) {
			if (Configs.estMasque(nom)) masques.add(nom);
		}
		if (deverrouille) majGalerie();
	}

	/**
	 * Met la galerie à jour et demande les miniatures qui manquent.
	 */
	private void majGalerie() {
		grille.setFichiers(masques);
		vide.setVisible(masques.isEmpty());
		compte.setText(masques.size() + (masques.size() > 1 ? " photos" : " photo"));
		for (String nom : masques) {
			if (miniaturesDemandees.add(nom)) espace.client().demandeApercu(nom);
		}
		revalidate();
		repaint();
	}

	/**
	 * @param nom le nom d'une photo masquée
	 * @param miniature sa miniature, déchiffrée
	 */
	void setApercu(String nom, Image miniature) {
		if (deverrouille) grille.setApercu(nom, miniature);
	}

	/**
	 * Le grand cadenas animé : son anse se soulève quand le code est bon.
	 */
	private static class Cadenas extends JComponent {
		private static final long serialVersionUID = 1L;
		final ValeurAnimee ouverture = new ValeurAnimee(this, 0, 380);

		@Override
		public Dimension getPreferredSize() {
			return new Dimension(96, 96);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			Theme.lisse(g2);
			double o = ouverture.get();
			g2.setColor(Theme.alpha(Theme.accent(), 30));
			g2.fill(new Ellipse2D.Double(0, 0, 96, 96));
			g2.setPaint(new GradientPaint(0, 30, Theme.accentClair(), 0, 80, Theme.accent()));
			g2.fill(new java.awt.geom.RoundRectangle2D.Double(26, 44, 44, 34, 12, 12));
			g2.setColor(Theme.accentFonce());
			g2.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			// L'anse monte et pivote un peu en s'ouvrant
			Graphics2D anse = (Graphics2D) g2.create();
			anse.translate(0, -10 * o);
			anse.rotate(-0.35 * o, 62, 44);
			java.awt.geom.Path2D p = new java.awt.geom.Path2D.Double();
			p.moveTo(36, 44);
			p.lineTo(36, 34);
			p.curveTo(36, 18, 60, 18, 60, 34);
			p.lineTo(60, 44);
			anse.draw(p);
			anse.dispose();
			g2.setColor(Color.WHITE);
			g2.fill(new Ellipse2D.Double(44, 55, 8, 8));
			g2.dispose();
		}
	}
}
