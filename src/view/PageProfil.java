package view;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FileDialog;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import controller.Erreur;
import model.CodeSecret;
import model.Reglages;
import view.composants.GrilleSouple;
import view.composants.Anneau;
import view.composants.Apparition;
import view.composants.Avatar;
import view.composants.Bouton;
import view.composants.ChampMotDePasse;
import view.composants.Curseur;
import view.composants.Defilement;
import view.composants.Fond;
import view.composants.Icone;
import view.composants.Interrupteur;
import view.composants.Notifications;
import view.composants.Superposition;
import view.composants.Theme;
import view.composants.TitreMixte;
import view.composants.ValeurAnimee;
import view.composants.Verre;

/**
 * Profil et apparence : photo de profil (gardée sur ce poste), espace utilisé,
 * couleur d'accent (toute l'interface change de couleur en douceur), transparence
 * de la fenêtre, animations, et un résumé des protections.
 */
class PageProfil extends JPanel {
	private static final long serialVersionUID = 1L;

	private final Espace espace;
	private final Avatar avatar = new Avatar("?", 104);
	private final TitreMixte nom = new TitreMixte("", 32f, Theme.ENCRE);
	private final JLabel detail = TitreMixte.label("", Theme.texte(14f), Theme.ENCRE_DOUCE);
	private final Anneau anneau = new Anneau(120, false, "UTILISÉS");
	private final JLabel espaceTexte = TitreMixte.label("", Theme.moyen(14f), Theme.ENCRE);
	private final Nuancier nuancier = new Nuancier();
	private final Curseur transparence = new Curseur(0.5);
	private final Interrupteur fondAnime = new Interrupteur(true);
	private final Interrupteur animations = new Interrupteur(true);
	private final Apparition[] blocs;

	/**
	 * @param espace l'espace personnel
	 */
	PageProfil(Espace espace) {
		super(new BorderLayout());
		this.espace = espace;
		setOpaque(false);
		add(espace.entete(new TitreMixte("Profil *et apparence*", 30f, Theme.ENCRE),
				"Vos préférences restent sur cet ordinateur, elles ne sont jamais envoyées au serveur"), BorderLayout.NORTH);

		JPanel contenu = new JPanel(new GrilleSouple());
		contenu.setOpaque(false);
		contenu.setBorder(BorderFactory.createEmptyBorder(0, 4, 10, 10));
		blocs = new Apparition[] { new Apparition(carteIdentite(), 20), new Apparition(carteApparence(), 20),
				new Apparition(carteSecurite(), 20) };
		GridBagConstraints gbc = new GridBagConstraints();
		gbc.gridx = 0;
		gbc.weightx = 1;
		gbc.fill = GridBagConstraints.HORIZONTAL;
		for (int i = 0; i < blocs.length; i++) {
			gbc.gridy = i;
			contenu.add(blocs[i], gbc);
		}
		gbc.gridy = blocs.length;
		gbc.weighty = 1;
		JPanel bourrage = new JPanel();
		bourrage.setOpaque(false);
		contenu.add(bourrage, gbc);
		add(new Defilement(contenu), BorderLayout.CENTER);
	}

	/**
	 * @return la carte avec la photo, le nom et l'espace utilisé
	 */
	private JComponent carteIdentite() {
		Verre carte = new Verre(Verre.Style.CARTE, 26, 22, new BorderLayout(24, 0));
		avatar.rendreCliquable();
		avatar.setToolTipText("Changer la photo de profil");
		avatar.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				choisirPhoto();
			}
		});
		carte.add(avatar, BorderLayout.WEST);

		JPanel textes = new JPanel(new GrilleSouple());
		textes.setOpaque(false);
		GridBagConstraints gbc = new GridBagConstraints();
		gbc.gridx = 0;
		gbc.anchor = GridBagConstraints.WEST;
		gbc.gridy = 0;
		textes.add(nom, gbc);
		gbc.gridy = 1;
		gbc.insets = new Insets(2, 0, 12, 0);
		textes.add(detail, gbc);
		gbc.gridy = 2;
		gbc.insets = new Insets(0, 0, 0, 0);
		Bouton photo = new Bouton("Changer la photo", Icone.IMAGE, Bouton.Style.CLAIR);
		photo.addActionListener(e -> choisirPhoto());
		textes.add(photo, gbc);
		carte.add(textes, BorderLayout.CENTER);

		JPanel droite = new JPanel(new BorderLayout(14, 0));
		droite.setOpaque(false);
		droite.add(anneau, BorderLayout.WEST);
		JPanel texteEspace = new JPanel(new GridLayout(2, 1));
		texteEspace.setOpaque(false);
		texteEspace.add(TitreMixte.label("ESPACE DE STOCKAGE", Theme.etiquette(10.5f), Theme.ENCRE_PALE));
		texteEspace.add(espaceTexte);
		JPanel centreTexte = new JPanel(new GrilleSouple());
		centreTexte.setOpaque(false);
		centreTexte.add(texteEspace);
		droite.add(centreTexte, BorderLayout.CENTER);
		carte.add(droite, BorderLayout.EAST);
		return carte;
	}

	/**
	 * @return la carte des réglages d'apparence
	 */
	private JComponent carteApparence() {
		Verre carte = new Verre(Verre.Style.CARTE, 26, 22, new GrilleSouple());
		GridBagConstraints gbc = new GridBagConstraints();
		gbc.gridx = 0;
		gbc.weightx = 1;
		gbc.fill = GridBagConstraints.HORIZONTAL;
		gbc.gridy = 0;
		carte.add(titreSection(Icone.PALETTE, "Apparence"), gbc);
		gbc.gridy = 1;
		gbc.insets = new Insets(14, 0, 0, 0);
		carte.add(ligne("Couleur d'accent", "Toute l'interface prend cette couleur", nuancier), gbc);
		gbc.gridy = 2;
		JPanel blocTransparence = new JPanel(new BorderLayout());
		blocTransparence.setOpaque(false);
		transparence.setPreferredSize(new Dimension(220, 24));
		blocTransparence.add(transparence);
		boolean possible = espace.fenetre().transparenceDisponible();
		carte.add(ligne("Transparence de la fenêtre",
				possible ? "Laisse deviner votre bureau derrière le fond" : "Non disponible sur cet ordinateur", blocTransparence), gbc);
		transparence.setEnabled(possible);
		gbc.gridy = 3;
		carte.add(ligne("Fond animé", "Les halos de lumière bougent lentement", fondAnime), gbc);
		gbc.gridy = 4;
		carte.add(ligne("Animations", "Transitions, apparitions et effets de survol", animations), gbc);

		nuancier.action = i -> {
			Reglages r = espace.fenetre().getReglages();
			if (r != null) r.setAccent(i);
			changeAccent(Theme.ACCENTS[i]);
		};
		fondAnime.setAction(oui -> {
			Fond.get().setAnime(oui);
			Reglages r = espace.fenetre().getReglages();
			if (r != null) r.setFondAnime(oui);
		});
		animations.setAction(oui -> {
			view.composants.Animation.setActives(oui);
			Reglages r = espace.fenetre().getReglages();
			if (r != null) r.setAnimations(oui);
		});
		return carte;
	}

	/**
	 * @return la carte qui résume les protections et permet de changer le code des photos
	 */
	private JComponent carteSecurite() {
		Verre carte = new Verre(Verre.Style.CARTE, 26, 22, new GrilleSouple());
		GridBagConstraints gbc = new GridBagConstraints();
		gbc.gridx = 0;
		gbc.weightx = 1;
		gbc.fill = GridBagConstraints.HORIZONTAL;
		gbc.gridy = 0;
		carte.add(titreSection(Icone.BOUCLIER, "Sécurité"), gbc);
		String[][] protections = { { "Vos fichiers", "AES-256-GCM, chiffrés sur ce poste, nom du fichier authentifié" },
				{ "Les partages", "La clé du fichier est chiffrée avec la clé publique RSA-2048 du destinataire" },
				{ "Le réseau", "TLS 1.3, certificat du serveur vérifié avant d'envoyer le mot de passe" },
				{ "Votre mot de passe", "Jamais stocké en clair : haché avec PBKDF2 (100 000 itérations)" } };
		gbc.insets = new Insets(12, 0, 0, 0);
		for (int i = 0; i < protections.length; i++) {
			gbc.gridy = i + 1;
			JLabel coche = new JLabel(new Icone(Icone.COCHE, 18, Theme.SUCCES));
			carte.add(ligne(protections[i][0], protections[i][1], coche), gbc);
		}
		gbc.gridy = protections.length + 1;
		gbc.insets = new Insets(18, 0, 0, 0);
		JPanel boutons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		boutons.setOpaque(false);
		Bouton changerCode = new Bouton("Changer le code des photos", Icone.CADENAS, Bouton.Style.CLAIR);
		changerCode.addActionListener(e -> changerCode());
		Bouton deconnexion = new Bouton("Se déconnecter", Icone.SORTIE, Bouton.Style.DANGER);
		deconnexion.addActionListener(e -> espace.client().deconnexion());
		boutons.add(changerCode);
		boutons.add(PageAccueil.Box.ecart(10));
		boutons.add(deconnexion);
		carte.add(boutons, gbc);
		return carte;
	}

	/**
	 * @param icone l'icône
	 * @param texte le titre
	 * @return un titre de section avec son icône
	 */
	private static JComponent titreSection(String icone, String texte) {
		JPanel titre = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
		titre.setOpaque(false);
		titre.add(new JLabel(new Icone(icone, 20, Theme.accent())));
		titre.add(TitreMixte.label(texte, Theme.titre(18f), Theme.ENCRE));
		return titre;
	}

	/**
	 * @param titre le nom du réglage
	 * @param explication la phrase en dessous
	 * @param controle le composant à droite
	 * @return une ligne de réglage
	 */
	private static JComponent ligne(String titre, String explication, JComponent controle) {
		JPanel ligne = new JPanel(new BorderLayout(20, 0));
		ligne.setOpaque(false);
		ligne.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0x2A, 0x1B, 0x16, 18)),
				BorderFactory.createEmptyBorder(12, 4, 0, 4)));
		JPanel textes = new JPanel(new GridLayout(2, 1, 0, 2));
		textes.setOpaque(false);
		textes.add(TitreMixte.label(titre, Theme.moyen(14f), Theme.ENCRE));
		textes.add(TitreMixte.label(explication, Theme.texte(12.5f), Theme.ENCRE_DOUCE));
		ligne.add(textes, BorderLayout.CENTER);
		JPanel droite = new JPanel(new GrilleSouple());
		droite.setOpaque(false);
		droite.add(controle);
		ligne.add(droite, BorderLayout.EAST);
		return ligne;
	}

	/**
	 * Prépare la page pour l'utilisateur connecté (valeurs des réglages).
	 */
	void ouvrir() {
		Reglages r = espace.fenetre().getReglages();
		if (r != null) {
			nuancier.setChoix(r.getAccent());
			fondAnime.setActif(r.getFondAnime());
			animations.setActif(r.getAnimations());
		}
		reglerCurseur(r == null ? 0.92f : r.getOpacite());
		maj();
		Apparition.cascade(110, blocs);
	}

	/**
	 * Place le curseur de transparence sur la valeur enregistrée et le branche sur le fond.
	 * (0 = fenêtre opaque, 1 = fenêtre la plus transparente possible)
	 * @param opacite l'opacité enregistrée
	 */
	private void reglerCurseur(float opacite) {
		transparence.setValeur((1 - opacite) / 0.6);
		transparence.setAction(v -> {
			float o = (float) (1 - v * 0.6);
			Fond.get().setOpacite(o);
			Reglages r = espace.fenetre().getReglages();
			if (r != null) r.setOpacite(o);
		});
	}

	/**
	 * Met à jour le nom, la photo et l'espace utilisé.
	 */
	void maj() {
		String user = espace.getUser();
		if (user == null) return;
		avatar.setNom(user);
		avatar.setPhoto(espace.getPhotoProfil());
		nom.setTexte(user);
		int n = espace.getFichiers().size();
		detail.setText(n + (n > 1 ? " fichiers" : " fichier") + " dans votre coffre · clés stockées sur cet ordinateur");
		double fraction = espace.getMax() == 0 ? 0 : espace.getUtilise() / (double) espace.getMax();
		anneau.setValeur(fraction);
		espaceTexte.setText(String.format("<html>%.1f Mo<br><span style='color:#8a7c77;font-weight:normal'>sur %d Mo</span></html>",
				espace.getUtilise() / 1048576.0, espace.getMax() / 1048576));
	}

	/**
	 * Ouvre le sélecteur de Windows pour choisir une photo de profil.
	 */
	private void choisirPhoto() {
		FileDialog dialogue = new FileDialog(espace.fenetre(), "Choisir une photo de profil", FileDialog.LOAD);
		dialogue.setFile("*.jpg;*.jpeg;*.png;*.gif;*.bmp");
		dialogue.setVisible(true);
		if (dialogue.getFile() == null) return;
		try {
			BufferedImage image = ImageIO.read(new File(dialogue.getDirectory(), dialogue.getFile()));
			if (image == null) {
				new Erreur("Ce fichier n'est pas une image lisible");
				return;
			}
			espace.setPhotoProfil(image);
			espace.fenetre().getNotifications().afficher(Notifications.Type.SUCCES, "Photo de profil mise à jour",
					"Elle reste sur cet ordinateur");
		} catch (IOException e) {
			new Erreur("Impossible de lire cette image");
		}
	}

	/**
	 * Change la couleur d'accent en douceur : la couleur glisse de l'ancienne à la nouvelle.
	 * @param cible la nouvelle couleur
	 */
	private void changeAccent(Color cible) {
		final Color depart = Theme.accent();
		view.composants.Animation.lancer(500, t -> {
			Theme.setAccent(Theme.melange(depart, cible, t));
			if (Fond.get() != null) Fond.get().calcule();
			espace.fenetre().repaint();
		}, () -> {
			Theme.setAccent(cible);
			espace.fenetre().repaint();
		});
	}

	/**
	 * Ouvre la boîte de dialogue pour changer le code des photos masquées.
	 */
	private void changerCode() {
		CodeSecret code = new CodeSecret(espace.getUser());
		Verre boite = Dialogues.carte("Code des photos masquées",
				code.existe() ? "Tapez le code actuel, puis le nouveau." : "Vous n'avez pas encore de code : choisissez-en un.",
				Icone.CADENAS, 460);
		JPanel champs = new JPanel(new GridLayout(0, 1, 0, 10));
		champs.setOpaque(false);
		ChampMotDePasse ancien = new ChampMotDePasse("Code actuel");
		ChampMotDePasse nouveau = new ChampMotDePasse("Nouveau code (4 caractères minimum)");
		ChampMotDePasse confirmation = new ChampMotDePasse("Confirmer le nouveau code");
		if (code.existe()) champs.add(ancien);
		champs.add(nouveau);
		champs.add(confirmation);
		boite.add(champs, BorderLayout.CENTER);
		Bouton annuler = new Bouton("Annuler", null, Bouton.Style.CLAIR);
		Bouton valider = new Bouton("Enregistrer", null, Bouton.Style.PRINCIPAL);
		boite.add(Dialogues.rangee(annuler, valider), BorderLayout.SOUTH);
		Superposition s = Superposition.ouvrir(this, boite);
		annuler.addActionListener(e -> s.fermer());
		valider.addActionListener(e -> {
			if (code.existe() && !code.verifier(ancien.texte())) {
				view.composants.Animation.secouer(boite);
				new Erreur("Code actuel incorrect");
			} else if (!CodeSecret.valide(nouveau.texte())) {
				view.composants.Animation.secouer(boite);
				new Erreur("Le code doit faire au moins 4 caractères");
			} else if (!nouveau.texte().equals(confirmation.texte())) {
				view.composants.Animation.secouer(boite);
				new Erreur("Les deux codes sont différents");
			} else {
				try {
					code.definir(nouveau.texte());
					s.fermer();
					espace.fenetre().getNotifications().afficher(Notifications.Type.SUCCES, "Code enregistré", null);
				} catch (IOException ex) {
					new Erreur("Impossible d'enregistrer le code");
				}
			}
		});
	}

	/**
	 * Les pastilles de couleur d'accent : un anneau glisse autour de la couleur choisie.
	 */
	private static class Nuancier extends JComponent {
		private static final long serialVersionUID = 1L;
		private final ValeurAnimee position = new ValeurAnimee(this, 0, 380);
		private int survol = -1;
		java.util.function.IntConsumer action;

		/**
		 * Crée le nuancier, cliquable.
		 */
		Nuancier() {
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			MouseAdapter souris = new MouseAdapter() {
				@Override
				public void mouseClicked(MouseEvent e) {
					int i = e.getX() / 44;
					if (i >= 0 && i < Theme.ACCENTS.length) {
						setChoix(i);
						if (action != null) action.accept(i);
					}
				}

				@Override
				public void mouseMoved(MouseEvent e) {
					survol = e.getX() / 44;
					repaint();
				}

				@Override
				public void mouseExited(MouseEvent e) {
					survol = -1;
					repaint();
				}
			};
			addMouseListener(souris);
			addMouseMotionListener(souris);
		}

		/**
		 * @param i le numéro de la couleur choisie
		 */
		void setChoix(int i) {
			position.vers(i);
		}

		@Override
		public Dimension getPreferredSize() {
			return new Dimension(Theme.ACCENTS.length * 44, 62);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			Theme.lisse(g2);
			for (int i = 0; i < Theme.ACCENTS.length; i++) {
				double cx = i * 44 + 22;
				double r = survol == i ? 15 : 13;
				g2.setColor(Theme.ACCENTS[i]);
				g2.fill(new Ellipse2D.Double(cx - r, 20 - r, 2 * r, 2 * r));
				g2.setFont(Theme.texte(10f));
				FontMetrics fm = g2.getFontMetrics();
				g2.setColor(Theme.ENCRE_DOUCE);
				g2.drawString(Theme.NOMS_ACCENTS[i], (int) (cx - fm.stringWidth(Theme.NOMS_ACCENTS[i]) / 2.0), 54);
			}
			double x = position.get() * 44 + 22;
			g2.setColor(Theme.ENCRE);
			g2.setStroke(new BasicStroke(2f));
			g2.draw(new Ellipse2D.Double(x - 18, 2, 36, 36));
			g2.dispose();
		}
	}
}
