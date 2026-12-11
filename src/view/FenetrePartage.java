package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;

import controller.Erreur;
import model.Configs;
import view.composants.Bouton;
import view.composants.Defilement;
import view.composants.GrilleFichiers;
import view.composants.Icone;
import view.composants.RechercheUtilisateurs;
import view.composants.Superposition;
import view.composants.Theme;
import view.composants.TitreMixte;
import view.composants.ValeurAnimee;
import view.composants.Verre;

/**
 * Fenêtre de partage : on choisit un fichier (s'il n'a pas déjà été choisi), puis le
 * destinataire grâce à la recherche d'utilisateurs « au fil de la frappe ».
 * <p>
 * Le fichier est déchiffré puis rechiffré par le client avec une nouvelle clé AES,
 * elle-même chiffrée avec la clé publique RSA du destinataire : le serveur ne peut pas le lire.
 */
class FenetrePartage {
	private final Espace espace;
	private final Superposition superposition;
	private final RechercheUtilisateurs recherche = new RechercheUtilisateurs();
	private final Bouton partager = new Bouton("Partager", Icone.PARTAGE, Bouton.Style.PRINCIPAL);
	private final JPanel listeFichiers = new JPanel();
	private final List<LigneFichier> lignes = new ArrayList<LigneFichier>();
	private final boolean fichierImpose;
	private String fichier;

	/**
	 * @param espace l'espace personnel
	 * @param nom le fichier à partager, ou null pour le choisir dans la fenêtre
	 * @param destinataire le destinataire déjà choisi, ou null
	 */
	private FenetrePartage(Espace espace, String nom, String destinataire) {
		this.espace = espace;
		this.fichier = nom;
		this.fichierImpose = nom != null;
		Verre carte = Dialogues.carte("Partager un fichier",
				"Il sera rechiffré pour le destinataire : seule sa clé privée pourra l'ouvrir.", Icone.PARTAGE, 540);

		JPanel contenu = new JPanel();
		contenu.setLayout(new BoxLayout(contenu, BoxLayout.Y_AXIS));
		contenu.setOpaque(false);
		contenu.add(etiquette("FICHIER"));
		if (fichierImpose) {
			LigneFichier seule = new LigneFichier(nom);
			seule.choisie.fixe(1);
			contenu.add(seule);
		} else {
			listeFichiers.setLayout(new BoxLayout(listeFichiers, BoxLayout.Y_AXIS));
			listeFichiers.setOpaque(false);
			Defilement defilement = new Defilement(listeFichiers);
			defilement.setPreferredSize(new Dimension(480, 170));
			defilement.setAlignmentX(JComponent.LEFT_ALIGNMENT);
			contenu.add(defilement);
			majFichiers();
		}
		contenu.add(PageAccueil.Box.ecartV(14));
		contenu.add(etiquette("DESTINATAIRE"));
		recherche.setAlignmentX(JComponent.LEFT_ALIGNMENT);
		contenu.add(recherche);
		carte.add(contenu, BorderLayout.CENTER);

		Bouton annuler = new Bouton("Annuler", null, Bouton.Style.CLAIR);
		carte.add(Dialogues.rangee(annuler, partager), BorderLayout.SOUTH);

		recherche.setDemande(texte -> espace.client().chercheUtilisateurs(texte));
		recherche.setChoix(user -> partager.requestFocusInWindow());
		if (destinataire != null) recherche.preremplir(destinataire);

		superposition = Superposition.ouvrir(espace, carte);
		superposition.ancrerEnHaut(0.08);
		superposition.setAction(espace::partageFerme);
		annuler.addActionListener(e -> superposition.fermer());
		partager.addActionListener(e -> envoyer());
		if (destinataire == null) recherche.focus();
	}

	/**
	 * Ouvre la fenêtre de partage.
	 * @param espace l'espace personnel
	 * @param nom le fichier à partager, ou null
	 * @param destinataire le destinataire, ou null
	 * @return la fenêtre ouverte
	 */
	static FenetrePartage ouvrir(Espace espace, String nom, String destinataire) {
		return new FenetrePartage(espace, nom, destinataire);
	}

	/**
	 * @param texte le texte
	 * @return une petite étiquette en majuscules espacées
	 */
	private static JComponent etiquette(String texte) {
		JPanel ligne = new JPanel(new BorderLayout());
		ligne.setOpaque(false);
		ligne.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 4, 6, 0));
		ligne.add(TitreMixte.label(texte, Theme.etiquette(10.5f), Theme.ENCRE_PALE));
		ligne.setAlignmentX(JComponent.LEFT_ALIGNMENT);
		ligne.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
		return ligne;
	}

	/**
	 * Remet à jour la liste des fichiers qu'on peut partager (sans les photos masquées).
	 */
	void majFichiers() {
		if (fichierImpose) return;
		listeFichiers.removeAll();
		lignes.clear();
		for (String nom : espace.getFichiersVisibles()) {
			LigneFichier ligne = new LigneFichier(nom);
			if (nom.equals(fichier)) ligne.choisie.fixe(1);
			lignes.add(ligne);
			listeFichiers.add(ligne);
		}
		if (lignes.isEmpty()) {
			listeFichiers.add(TitreMixte.label("   Aucun fichier à partager pour le moment", Theme.texte(13f), Theme.ENCRE_DOUCE));
		}
		listeFichiers.revalidate();
		listeFichiers.repaint();
	}

	/**
	 * @param texte le texte recherché
	 * @param noms les utilisateurs proposés par le serveur
	 */
	void setSuggestions(String texte, List<String> noms) {
		recherche.setSuggestions(texte, noms);
	}

	/**
	 * Lance le partage (le bouton tourne jusqu'à la réponse du serveur).
	 */
	private void envoyer() {
		String destinataire = recherche.getChoisi() != null ? recherche.getChoisi() : recherche.texte();
		if (fichier == null) {
			view.composants.Animation.secouer(superposition.getComponent(0));
			new Erreur("Choisissez le fichier à partager");
			return;
		}
		if (destinataire.isEmpty()) {
			view.composants.Animation.secouer(superposition.getComponent(0));
			new Erreur("Choisissez un destinataire");
			return;
		}
		partager.setChargement(true);
		espace.client().partageFichier(fichier, destinataire);
	}

	/**
	 * Le serveur a refusé : le bouton redevient cliquable.
	 */
	void finAttente() {
		partager.setChargement(false);
	}

	/**
	 * Le partage a réussi : on ferme la fenêtre.
	 */
	void termine() {
		partager.setChargement(false);
		superposition.fermer();
	}

	/**
	 * Ferme la fenêtre.
	 */
	void fermer() {
		superposition.fermer();
	}

	/**
	 * Une ligne de fichier qu'on peut choisir pour le partage.
	 */
	private class LigneFichier extends JComponent {
		private static final long serialVersionUID = 1L;
		final String nom;
		final ValeurAnimee choisie = new ValeurAnimee(this, 0, 180);
		final ValeurAnimee survol = new ValeurAnimee(this, 0, 140);

		/**
		 * @param nom le nom du fichier
		 */
		LigneFichier(String nom) {
			this.nom = nom;
			setAlignmentX(LEFT_ALIGNMENT);
			if (!fichierImpose) {
				setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				addMouseListener(new MouseAdapter() {
					@Override
					public void mouseEntered(MouseEvent e) {
						survol.vers(1);
					}

					@Override
					public void mouseExited(MouseEvent e) {
						survol.vers(0);
					}

					@Override
					public void mousePressed(MouseEvent e) {
						fichier = LigneFichier.this.nom;
						for (LigneFichier l : lignes) l.choisie.vers(l == LigneFichier.this ? 1 : 0);
					}
				});
			}
		}

		@Override
		public Dimension getPreferredSize() {
			return new Dimension(460, 50);
		}

		@Override
		public Dimension getMaximumSize() {
			return new Dimension(Integer.MAX_VALUE, 50);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			Theme.lisse(g2);
			double c = choisie.get();
			double s = survol.get();
			RoundRectangle2D fond = new RoundRectangle2D.Double(1, 2, getWidth() - 2, getHeight() - 4, 14, 14);
			g2.setColor(new Color(255, 255, 255, (int) (110 + 60 * s + 80 * c)));
			g2.fill(fond);
			g2.setColor(Theme.melange(new Color(255, 255, 255, 200), Theme.accent(), c));
			g2.setStroke(new java.awt.BasicStroke((float) (1 + c)));
			g2.draw(fond);
			Color couleur = Icone.couleurFichier(nom);
			g2.setPaint(new GradientPaint(0, 10, Theme.melange(couleur, Color.WHITE, 0.2), 0, 40, couleur));
			g2.fill(new RoundRectangle2D.Double(10, 10, 30, 30, 10, 10));
			new Icone(Icone.pourFichier(nom), 16, Color.WHITE).paintIcon(this, g2, 17, 17);
			g2.setFont(Theme.moyen(13.5f));
			g2.setColor(Theme.ENCRE);
			g2.drawString(GrilleFichiers.coupe(g2, Configs.nomVisible(nom), getWidth() - 100), 52, 30);
			if (c > 0.01) {
				new Icone(Icone.COCHE, 18, Theme.alpha(Theme.accent(), (int) (255 * c))).paintIcon(this, g2, getWidth() - 34, 16);
			}
			g2.dispose();
		}
	}
}
