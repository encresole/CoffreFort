package view;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FileDialog;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.datatransfer.DataFlavor;
import java.awt.dnd.DnDConstants;
import java.awt.dnd.DropTargetAdapter;
import java.awt.dnd.DropTargetDragEvent;
import java.awt.dnd.DropTargetDropEvent;
import java.awt.dnd.DropTargetEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;

import main.Client;
import model.Configs;
import model.Reglages;
import view.composants.Bouton;
import view.composants.Icone;
import view.composants.Theme;
import view.composants.TitreMixte;
import view.composants.Transitions;
import view.composants.ValeurAnimee;
import view.composants.Verre;

/**
 * L'espace personnel, une fois connecté : la barre latérale à gauche et, à droite,
 * un grand panneau de verre qui contient les pages (accueil, fichiers, partages,
 * photos masquées, profil).
 * <p>
 * Cette classe garde les données affichées (liste des fichiers, espace utilisé, activité
 * récente) et regroupe les actions sur les fichiers, utilisées par toutes les pages.
 * On peut aussi glisser des fichiers depuis l'explorateur pour les importer.
 */
class Espace extends JPanel {
	private static final long serialVersionUID = 1L;

	private final ViewManager viewManager;
	private final BarreLaterale barre;
	private final Transitions pages = new Transitions();
	private final PageAccueil accueil;
	private final PageFichiers mesFichiers;
	private final PageFichiers partages;
	private final PagePhotos photos;
	private final PageProfil profil;
	private final List<String> ordre = new ArrayList<String>();

	private String user;
	private Image photoProfil;
	private List<String> fichiers = new ArrayList<String>();
	private long utilise = 0;
	private long max = Configs.QUOTA;
	private final List<String[]> activites = new ArrayList<String[]>();
	private int nouveauxPartages = 0;
	private String apercuAttendu;
	private FenetrePartage partageOuvert;
	private Palette paletteOuverte;
	private final ValeurAnimee depot = new ValeurAnimee(this, 0, 200);

	/**
	 * @param viewManager la fenêtre du client
	 */
	Espace(ViewManager viewManager) {
		super(new BorderLayout(0, 0));
		this.viewManager = viewManager;
		setOpaque(false);
		setBorder(BorderFactory.createEmptyBorder(0, 6, 6, 6));

		barre = new BarreLaterale(() -> client().deconnexion());
		barre.setPreferredSize(new Dimension(264, 100));
		barre.setAction(this::aller);
		add(barre, BorderLayout.WEST);

		Verre panneau = new Verre(Verre.Style.PANNEAU, 26, 8, new BorderLayout());
		panneau.add(pages, BorderLayout.CENTER);
		add(panneau, BorderLayout.CENTER);

		accueil = new PageAccueil(this);
		mesFichiers = new PageFichiers(this, false);
		partages = new PageFichiers(this, true);
		photos = new PagePhotos(this);
		profil = new PageProfil(this);
		ajoutePage("accueil", accueil);
		ajoutePage("fichiers", mesFichiers);
		ajoutePage("partages", partages);
		ajoutePage("photos", photos);
		ajoutePage("profil", profil);

		activeDepot();
	}

	/**
	 * @param cle le nom de la page
	 * @param page la page
	 */
	private void ajoutePage(String cle, JComponent page) {
		pages.ajouter(cle, page);
		ordre.add(cle);
	}

	/**
	 * @return le client (pour envoyer des commandes au serveur)
	 */
	Client client() {
		return viewManager.client;
	}

	/**
	 * @return la fenêtre du client
	 */
	ViewManager fenetre() {
		return viewManager;
	}

	/**
	 * @return le nom de l'utilisateur connecté
	 */
	String getUser() {
		return user;
	}

	/**
	 * @return la photo de profil, ou null
	 */
	Image getPhotoProfil() {
		return photoProfil;
	}

	/**
	 * @return tous les fichiers de l'utilisateur (y compris les photos masquées)
	 */
	List<String> getFichiers() {
		return fichiers;
	}

	/**
	 * @return les fichiers visibles (sans les photos masquées)
	 */
	List<String> getFichiersVisibles() {
		List<String> visibles = new ArrayList<String>();
		for (String nom : fichiers) {
			if (!Configs.estMasque(nom)) visibles.add(nom);
		}
		return visibles;
	}

	/**
	 * @return les fichiers que d'autres utilisateurs nous ont partagés
	 */
	List<String> getFichiersPartages() {
		List<String> resultat = new ArrayList<String>();
		for (String nom : getFichiersVisibles()) {
			if (Configs.estPartage(nom)) resultat.add(nom);
		}
		return resultat;
	}

	/**
	 * @return les noms (sans doublon) des personnes qui nous ont partagé des fichiers
	 */
	List<String> getAuteursPartages() {
		List<String> auteurs = new ArrayList<String>();
		for (String nom : getFichiersPartages()) {
			String auteur = nom.substring(nom.lastIndexOf(" (de ") + 5, nom.length() - 1);
			if (!auteurs.contains(auteur)) auteurs.add(auteur);
		}
		return auteurs;
	}

	/**
	 * @return l'espace utilisé, en octets
	 */
	long getUtilise() {
		return utilise;
	}

	/**
	 * @return le quota, en octets
	 */
	long getMax() {
		return max;
	}

	/**
	 * @return l'activité récente : des tableaux {heure, titre, détail}, la plus récente en premier
	 */
	List<String[]> getActivites() {
		return activites;
	}

	/**
	 * Prépare l'espace pour un utilisateur qui vient de se connecter.
	 * @param nom le nom de l'utilisateur
	 */
	void ouvrir(String nom) {
		user = nom;
		fichiers = new ArrayList<String>();
		activites.clear();
		nouveauxPartages = 0;
		chargePhotoProfil();
		barre.setUtilisateur(nom, photoProfil);
		barre.setCompteur("partages", 0);
		barre.setDetail("Connexion sécurisée");
		accueil.ouvrir();
		profil.ouvrir();
		photos.verrouiller();
		for (String cle : ordre) pages.getPage(cle).setVisible(cle.equals("accueil"));
		pagesAfficher("accueil");
		barre.choisir("accueil");
		activite("Connexion réussie", "Clés AES et RSA chargées depuis cet ordinateur");
	}

	/**
	 * Oublie tout à la déconnexion (fichiers, miniatures, photo de profil).
	 */
	void fermer() {
		user = null;
		photoProfil = null;
		fichiers = new ArrayList<String>();
		photos.verrouiller();
		mesFichiers.setFichiers(fichiers);
		partages.setFichiers(fichiers);
		if (partageOuvert != null) partageOuvert.fermer();
		if (paletteOuverte != null) paletteOuverte.fermer();
	}

	/**
	 * Affiche une page sans animation (utilisé à la connexion).
	 * @param cle le nom de la page
	 */
	private void pagesAfficher(String cle) {
		pages.afficher(cle, true);
	}

	/**
	 * Va sur une page : la pastille de la barre glisse et la page arrive par le bon côté.
	 * @param cle le nom de la page
	 */
	void aller(String cle) {
		String avant = pages.getCourante();
		if (cle.equals(avant)) return;
		if (!"photos".equals(cle)) photos.verrouiller();
		if ("partages".equals(cle)) {
			nouveauxPartages = 0;
			barre.setCompteur("partages", 0);
		}
		barre.choisir(cle);
		pages.afficher(cle, ordre.indexOf(cle) > ordre.indexOf(avant));
		if ("photos".equals(cle)) photos.surAffichage();
	}

	/**
	 * @param noms la nouvelle liste des fichiers, envoyée par le serveur
	 */
	void setFichiers(List<String> noms) {
		fichiers = new ArrayList<String>(noms);
		java.util.Collections.sort(fichiers, String.CASE_INSENSITIVE_ORDER);
		accueil.maj();
		mesFichiers.setFichiers(getFichiersVisibles());
		partages.setFichiers(getFichiersPartages());
		photos.setFichiers(fichiers);
		profil.maj();
		if (partageOuvert != null) partageOuvert.majFichiers();
	}

	/**
	 * @param octets l'espace utilisé
	 * @param quota l'espace autorisé
	 */
	void setEspace(long octets, long quota) {
		utilise = octets;
		max = quota;
		accueil.maj();
		profil.maj();
		barre.setDetail(String.format("%.1f Mo sur %d Mo utilisés", octets / 1048576.0, quota / 1048576));
	}

	/**
	 * Transmet des propositions d'utilisateurs à la fenêtre qui les a demandées.
	 * @param recherche le texte recherché
	 * @param noms les utilisateurs proposés
	 */
	void setSuggestions(String recherche, List<String> noms) {
		if (partageOuvert != null) partageOuvert.setSuggestions(recherche, noms);
		if (paletteOuverte != null) paletteOuverte.setUtilisateurs(recherche, noms);
	}

	/**
	 * Un fichier demandé pour un aperçu est arrivé.
	 * @param nom le nom du fichier
	 * @param image l'image complète, ou null si ce n'est pas une image lisible
	 * @param miniature une version réduite, ou null
	 * @param taille la taille du fichier en octets
	 */
	void afficheApercu(String nom, BufferedImage image, BufferedImage miniature, int taille) {
		if (miniature != null && Configs.estMasque(nom)) photos.setApercu(nom, miniature);
		if (nom.equals(apercuAttendu)) {
			apercuAttendu = null;
			if (image == null) {
				new controller.Erreur("Ce fichier n'est pas une image que l'aperçu sait afficher");
			} else {
				Apercu.ouvrir(this, nom, image, taille);
			}
		}
	}

	/**
	 * Un fichier vient d'être partagé avec nous.
	 * @param auteur l'utilisateur qui partage
	 * @param nom le nom du fichier
	 */
	void partageRecu(String auteur, String nom) {
		if (!"partages".equals(pages.getCourante())) {
			nouveauxPartages++;
			barre.setCompteur("partages", nouveauxPartages);
		}
		activite(auteur + " vous a partagé un fichier", nom);
	}

	/**
	 * Ajoute une ligne à l'activité récente (affichée sur l'accueil).
	 * @param titre ce qui s'est passé
	 * @param detail le détail
	 */
	void activite(String titre, String detail) {
		String heure = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
		activites.add(0, new String[] { heure, titre, detail == null ? "" : detail });
		while (activites.size() > 6) activites.remove(activites.size() - 1);
		accueil.majActivite();
	}

	/**
	 * Arrête les attentes en cours après une erreur du serveur.
	 */
	void finAttente() {
		apercuAttendu = null;
		if (partageOuvert != null) partageOuvert.finAttente();
	}

	/**
	 * Charge la photo de profil gardée sur ce poste, s'il y en a une.
	 */
	private void chargePhotoProfil() {
		photoProfil = null;
		Reglages reglages = viewManager.getReglages();
		if (reglages == null) return;
		File fichier = reglages.getCheminPhoto().toFile();
		if (fichier.exists()) {
			try {
				photoProfil = ImageIO.read(fichier);
			} catch (IOException e) {
				photoProfil = null;
			}
		}
	}

	/**
	 * Change la photo de profil (gardée seulement sur ce poste, recadrée en carré).
	 * @param image la nouvelle photo
	 */
	void setPhotoProfil(BufferedImage image) {
		int cote = Math.min(image.getWidth(), image.getHeight());
		BufferedImage carre = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = carre.createGraphics();
		Theme.lisse(g);
		g.drawImage(image, 0, 0, 256, 256, (image.getWidth() - cote) / 2, (image.getHeight() - cote) / 2,
				(image.getWidth() + cote) / 2, (image.getHeight() + cote) / 2, null);
		g.dispose();
		photoProfil = carre;
		try {
			File fichier = viewManager.getReglages().getCheminPhoto().toFile();
			fichier.getParentFile().mkdirs();
			ImageIO.write(carre, "png", fichier);
		} catch (IOException e) {
			new controller.Erreur("Impossible d'enregistrer la photo de profil");
		}
		barre.setUtilisateur(user, photoProfil);
		accueil.maj();
		profil.maj();
	}

	// ----------------------------------------------------------------------------------
	// Actions sur les fichiers, utilisées par toutes les pages
	// ----------------------------------------------------------------------------------

	/**
	 * Ouvre le sélecteur de fichiers de Windows et importe les fichiers choisis.
	 * @param masques true pour ranger les fichiers dans les photos masquées
	 */
	void importer(boolean masques) {
		FileDialog dialogue = new FileDialog(viewManager, masques ? "Importer des photos à masquer" : "Importer des fichiers",
				FileDialog.LOAD);
		dialogue.setMultipleMode(true);
		if (masques) dialogue.setFile("*.jpg;*.jpeg;*.png;*.gif;*.bmp");
		dialogue.setVisible(true);
		for (File fichier : dialogue.getFiles()) {
			envoie(fichier, masques);
		}
	}

	/**
	 * Chiffre et envoie un fichier (les photos masquées doivent être des images).
	 * @param fichier le fichier sur le disque
	 * @param masque true pour le ranger dans les photos masquées
	 */
	private void envoie(File fichier, boolean masque) {
		if (masque && !Configs.estImage(fichier.getName())) {
			new controller.Erreur(fichier.getName() + " n'est pas une image : seules les photos peuvent être masquées");
			return;
		}
		client().envoieFichier(fichier, masque);
		viewManager.getNotifications().afficher(view.composants.Notifications.Type.INFO, "Chiffrement en cours…",
				fichier.getName() + " est chiffré sur votre ordinateur puis envoyé");
	}

	/**
	 * Télécharge des fichiers : on choisit où les enregistrer, ils sont déchiffrés en arrivant.
	 * @param noms les fichiers à télécharger
	 */
	void telecharger(List<String> noms) {
		if (noms.isEmpty()) return;
		FileDialog dialogue = new FileDialog(viewManager, "Enregistrer dans…", FileDialog.SAVE);
		dialogue.setFile(new File(Configs.nomVisible(noms.get(0))).getName());
		dialogue.setVisible(true);
		if (dialogue.getDirectory() == null) return;
		File dossier = new File(dialogue.getDirectory());
		for (String nom : noms) {
			client().demandeFichier(nom, dossier);
		}
	}

	/**
	 * Supprime des fichiers, après confirmation.
	 * @param noms les fichiers à supprimer
	 * @param apres appelée après la suppression (peut être null)
	 */
	void supprimer(List<String> noms, Runnable apres) {
		if (noms.isEmpty()) return;
		String quoi = noms.size() == 1 ? "« " + Configs.nomVisible(noms.get(0)) + " »" : noms.size() + " fichiers";
		Dialogues.confirmer(this, "Supprimer " + quoi + " ?", "Le fichier chiffré sera effacé du serveur. Cette action est définitive.",
				"Supprimer", true, oui -> {
					if (!oui) return;
					for (String nom : noms) client().supprimeFichier(nom);
					activite(noms.size() == 1 ? "Fichier supprimé" : noms.size() + " fichiers supprimés",
							noms.size() == 1 ? Configs.nomVisible(noms.get(0)) : null);
					if (apres != null) apres.run();
				});
	}

	/**
	 * Masque des photos (elles passent dans l'album protégé par un code).
	 * @param noms les fichiers à masquer (seules les images le sont)
	 */
	void masquer(List<String> noms) {
		int n = 0;
		for (String nom : noms) {
			if (Configs.estImage(nom) && !Configs.estMasque(nom)) {
				client().masqueFichier(nom);
				n++;
			}
		}
		if (n == 0) new controller.Erreur("Seules les images peuvent être masquées");
	}

	/**
	 * Rend des photos masquées de nouveau visibles.
	 * @param noms les photos à rendre visibles
	 */
	void rendreVisibles(List<String> noms) {
		for (String nom : noms) client().afficheFichier(nom);
	}

	/**
	 * Ouvre la fenêtre de partage.
	 * @param nom le fichier à partager (ou null pour le choisir dans la fenêtre)
	 * @param destinataire le destinataire déjà choisi (ou null)
	 */
	void partager(String nom, String destinataire) {
		partageOuvert = FenetrePartage.ouvrir(this, nom, destinataire);
	}

	/**
	 * Le partage a réussi : la fenêtre de partage se ferme.
	 */
	void partageTermine() {
		if (partageOuvert != null) partageOuvert.termine();
	}

	/**
	 * La fenêtre de partage est fermée.
	 */
	void partageFerme() {
		partageOuvert = null;
	}

	/**
	 * Ouvre un fichier : aperçu pour une image, téléchargement sinon.
	 * @param nom le nom du fichier
	 */
	void ouvrirFichier(String nom) {
		if (Configs.estImage(nom)) {
			apercuAttendu = nom;
			client().demandeApercu(nom);
			viewManager.getNotifications().afficher(view.composants.Notifications.Type.INFO, "Déchiffrement…",
					Configs.nomVisible(nom));
		} else {
			List<String> liste = new ArrayList<String>();
			liste.add(nom);
			telecharger(liste);
		}
	}

	/**
	 * Ouvre la palette de recherche (Ctrl+K).
	 */
	void ouvrirPalette() {
		if (paletteOuverte != null) return;
		paletteOuverte = Palette.ouvrir(this);
	}

	/**
	 * La palette de recherche est fermée.
	 */
	void paletteFermee() {
		paletteOuverte = null;
	}

	// ----------------------------------------------------------------------------------
	// En-tête commun des pages
	// ----------------------------------------------------------------------------------

	/**
	 * Construit l'en-tête d'une page : titre (et sous-titre) à gauche, actions et recherche à droite.
	 * @param titre le titre (les mots entre étoiles sont en italique)
	 * @param sousTitre la phrase sous le titre
	 * @param actions les boutons à droite
	 * @return l'en-tête
	 */
	JComponent entete(TitreMixte titre, String sousTitre, JComponent... actions) {
		JPanel entete = new JPanel(new BorderLayout(20, 0));
		entete.setOpaque(false);
		entete.setBorder(BorderFactory.createEmptyBorder(14, 14, 8, 8));
		JPanel gauche = new JPanel(new BorderLayout(0, 2));
		gauche.setOpaque(false);
		gauche.add(titre, BorderLayout.NORTH);
		gauche.add(TitreMixte.label(sousTitre, Theme.texte(13.5f), Theme.ENCRE_DOUCE), BorderLayout.CENTER);
		entete.add(gauche, BorderLayout.CENTER);
		JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
		droite.setOpaque(false);
		droite.add(new PiluleRecherche());
		for (JComponent action : actions) droite.add(action);
		entete.add(droite, BorderLayout.EAST);
		return entete;
	}

	/**
	 * La pilule « Rechercher… Ctrl K » de l'en-tête. Un clic ouvre la palette.
	 */
	private class PiluleRecherche extends JComponent {
		private static final long serialVersionUID = 1L;
		private final ValeurAnimee survol = new ValeurAnimee(this, 0, 160);

		/**
		 * Crée la pilule, cliquable.
		 */
		PiluleRecherche() {
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			setToolTipText("Rechercher des fichiers, des pages ou des utilisateurs");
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
				public void mouseClicked(MouseEvent e) {
					ouvrirPalette();
				}
			});
		}

		@Override
		public Dimension getPreferredSize() {
			return new Dimension(210, 38);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			Theme.lisse(g2);
			int h = getHeight();
			g2.setColor(new Color(255, 255, 255, (int) (140 + 70 * survol.get())));
			g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), h, h, h));
			g2.setColor(new Color(255, 255, 255, 220));
			g2.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1, h - 1, h, h));
			new Icone(Icone.LOUPE, 16, Theme.ENCRE_DOUCE).paintIcon(this, g2, 14, (h - 16) / 2);
			g2.setFont(Theme.texte(13f));
			g2.setColor(Theme.ENCRE_PALE);
			g2.drawString("Rechercher…", 38, h / 2 + 5);
			String raccourci = "Ctrl K";
			g2.setFont(Theme.moyen(11f));
			int lr = g2.getFontMetrics().stringWidth(raccourci) + 14;
			g2.setColor(new Color(0x2A, 0x1B, 0x16, 16));
			g2.fill(new RoundRectangle2D.Double(getWidth() - lr - 8, 8, lr, h - 16, 10, 10));
			g2.setColor(Theme.ENCRE_DOUCE);
			g2.drawString(raccourci, getWidth() - lr - 1, h / 2 + 4);
			g2.dispose();
		}
	}

	/**
	 * Accepte les fichiers glissés depuis l'explorateur : un cadre en pointillés apparaît
	 * pendant le survol, et les fichiers sont importés au lâcher.
	 */
	private void activeDepot() {
		new java.awt.dnd.DropTarget(this, DnDConstants.ACTION_COPY, new DropTargetAdapter() {
			@Override
			public void dragEnter(DropTargetDragEvent e) {
				if (e.isDataFlavorSupported(DataFlavor.javaFileListFlavor) && user != null) {
					depot.vers(1);
				} else {
					e.rejectDrag();
				}
			}

			@Override
			public void dragExit(DropTargetEvent e) {
				depot.vers(0);
			}

			@Override
			public void drop(DropTargetDropEvent e) {
				depot.vers(0);
				try {
					e.acceptDrop(DnDConstants.ACTION_COPY);
					@SuppressWarnings("unchecked")
					List<File> deposes = (List<File>) e.getTransferable().getTransferData(DataFlavor.javaFileListFlavor);
					boolean masques = "photos".equals(pages.getCourante()) && photos.estDeverrouille();
					for (File fichier : deposes) {
						if (fichier.isFile()) envoie(fichier, masques);
					}
					e.dropComplete(true);
				} catch (Exception ex) {
					e.dropComplete(false);
				}
			}
		}, true);
	}

	@Override
	public void paint(Graphics g) {
		super.paint(g);
		double d = depot.get();
		if (d < 0.01) return;
		Graphics2D g2 = (Graphics2D) g.create();
		Theme.lisse(g2);
		g2.setColor(new Color(20, 10, 8, (int) (90 * d)));
		g2.fillRect(0, 0, getWidth(), getHeight());
		RoundRectangle2D cadre = new RoundRectangle2D.Double(30, 30, getWidth() - 60, getHeight() - 60, 30, 30);
		g2.setColor(Theme.alpha(Theme.accent(), (int) (40 * d)));
		g2.fill(cadre);
		g2.setColor(Theme.alpha(Color.WHITE, (int) (230 * d)));
		g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[] { 10f, 10f },
				(float) (System.currentTimeMillis() % 1000 / 50.0)));
		g2.draw(cadre);
		new Icone(Icone.IMPORTER, 54, Theme.alpha(Color.WHITE, (int) (255 * d))).paintIcon(this, g2, getWidth() / 2 - 27,
				getHeight() / 2 - 60);
		g2.setFont(Theme.titre(26f));
		String texte = "Déposez pour chiffrer et importer";
		int lt = g2.getFontMetrics().stringWidth(texte);
		g2.drawString(texte, (getWidth() - lt) / 2, getHeight() / 2 + 24);
		g2.dispose();
		repaint(30);
	}

	/**
	 * @param texte le texte du bouton
	 * @param icone l'icône du bouton
	 * @return un bouton sombre (style de la vidéo de référence)
	 */
	static Bouton boutonSombre(String texte, String icone) {
		return new Bouton(texte, icone, Bouton.Style.SOMBRE);
	}
}
