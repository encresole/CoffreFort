package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.Toolkit;
import java.awt.event.KeyEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.imageio.ImageIO;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import controller.Erreur;
import main.Client;
import model.Reglages;
import view.composants.Animation;
import view.composants.BarreTitre;
import view.composants.Fond;
import view.composants.Notifications;
import view.composants.Theme;
import view.composants.Transitions;

/**
 * Fenêtre du client. Elle n'a pas de bordure Windows : on dessine nous-mêmes un fond animé
 * (en partie transparent), une barre de titre avec trois pastilles, puis les pages.
 * <p>
 * Pages : bienvenue, connexion, création de compte, puis l'espace personnel une fois connecté.
 * <p>
 * Le client appelle les méthodes publiques depuis son thread de lecture réseau. Swing n'accepte
 * d'être modifié que depuis son propre thread : chaque méthode passe donc par
 * {@link SwingUtilities#invokeLater(Runnable)}.
 */
public class ViewManager extends JFrame {
	private static final long serialVersionUID = 1L;

	/** Le client, qui envoie les commandes au serveur. */
	public Client client;

	private final Racine racine = new Racine();
	private final Fond fond;
	private final Transitions pages = new Transitions();
	private final Notifications notifications;
	private final FenetrePrincipale bienvenue;
	private final PageConnexion connexion;
	private final CreationCompte creationCompte;
	private final Espace espace;
	private Reglages reglages;
	private double revelation = 0;
	/** true pendant l'animation d'ouverture : la fenêtre est transparente autour du cercle. */
	private boolean transparente;

	/**
	 * @param client le client, qui envoie les commandes au serveur
	 */
	public ViewManager(Client client) {
		super("Coffre-fort");
		this.client = client;
		this.addWindowListener(client);
		setUndecorated(true);
		// Transparente seulement au lancement, pour que le cercle d'ouverture grandisse
		// par-dessus le bureau. La fenêtre devient opaque dès la fin de l'animation.
		GraphicsDevice ecran = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
		transparente = ecran.isWindowTranslucencySupported(GraphicsDevice.WindowTranslucency.PERPIXEL_TRANSLUCENT);
		if (transparente) setBackground(new Color(0, 0, 0, 0));
		racine.setOpaque(!transparente);
		setSize(1180, 760);
		setMinimumSize(new Dimension(980, 640));
		setLocationRelativeTo(null);
		setIconImage(icone());

		setContentPane(racine);
		racine.setLayout(new BorderLayout());
		fond = new Fond(racine);
		racine.add(new BarreTitre(this), BorderLayout.NORTH);
		racine.add(pages, BorderLayout.CENTER);
		BarreTitre.activerRedimensionnement(this, getMinimumSize());

		bienvenue = new FenetrePrincipale(this);
		connexion = new PageConnexion(this);
		creationCompte = new CreationCompte(this);
		espace = new Espace(this);
		pages.ajouter("bienvenue", bienvenue);
		pages.ajouter("connexion", connexion);
		pages.ajouter("creationCompte", creationCompte);
		pages.ajouter("espace", espace);

		notifications = new Notifications(getRootPane());
		Erreur.setAfficheur(message -> SwingUtilities.invokeLater(() -> afficheErreur(message)));

		// Ctrl+K (ou Cmd+K) ouvre la recherche, comme dans la vidéo de référence
		getRootPane().registerKeyboardAction(e -> {
			if ("espace".equals(pages.getCourante())) espace.ouvrirPalette();
		}, KeyStroke.getKeyStroke(KeyEvent.VK_K, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()),
				JComponent.WHEN_IN_FOCUSED_WINDOW);

		setVisible(true);
		fond.calcule();
		fond.demarrer();
		// « La pièce s'allume » : la fenêtre apparaît dans un cercle qui grandit depuis le centre
		Animation.lancer(1100, t -> {
			revelation = t;
			racine.repaint();
		}, this::devientOpaque);
		bienvenue.apparaitre();
	}

	/**
	 * Fin de l'animation d'ouverture : la fenêtre devient opaque pour de bon
	 * (une fenêtre transparente est beaucoup plus lente à redessiner).
	 */
	private void devientOpaque() {
		revelation = 1;
		if (transparente) {
			transparente = false;
			setBackground(Theme.FOND_SOMBRE);
			racine.setOpaque(true);
		}
		racine.repaint();
	}

	/**
	 * Le panneau de fond de la fenêtre : fond animé et ouverture en cercle.
	 */
	private class Racine extends JPanel {
		private static final long serialVersionUID = 1L;

		@Override
		public void paint(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			Theme.lisse(g2);
			int w = getWidth();
			int h = getHeight();
			if (revelation < 1) {
				// Pendant l'ouverture, autour du cercle on voit le bureau (ou du noir
				// si la transparence n'est pas possible sur cet ordinateur)
				if (!transparente) {
					g2.setColor(Color.BLACK);
					g2.fillRect(0, 0, w, h);
				}
				double r = Math.hypot(w, h) / 2 * revelation;
				g2.clip(new Ellipse2D.Double(w / 2.0 - r, h / 2.0 - r, 2 * r, 2 * r));
			}
			fond.peindre(g2, w, h);
			super.paint(g2);
			g2.dispose();
		}

		@Override
		protected void paintComponent(Graphics g) {
		}
	}

	/**
	 * @return une petite icône pour la barre des tâches (un cercle de la couleur d'accent)
	 */
	private Image icone() {
		BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		Theme.lisse(g);
		g.setColor(Color.WHITE);
		g.fill(new RoundRectangle2D.Double(2, 2, 60, 60, 18, 18));
		g.setColor(Theme.accent());
		g.setStroke(new java.awt.BasicStroke(6));
		g.draw(new Ellipse2D.Double(16, 16, 32, 32));
		g.fill(new Ellipse2D.Double(26, 26, 12, 12));
		g.dispose();
		return image;
	}

	/**
	 * @param action ce qu'il faut faire dans le thread de Swing
	 */
	private static void surEdt(Runnable action) {
		if (SwingUtilities.isEventDispatchThread()) {
			action.run();
		} else {
			SwingUtilities.invokeLater(action);
		}
	}

	/**
	 * @return le gestionnaire des notifications de la fenêtre
	 */
	Notifications getNotifications() {
		return notifications;
	}

	/**
	 * @return les réglages de l'utilisateur connecté (null si personne n'est connecté)
	 */
	Reglages getReglages() {
		return reglages;
	}

	/**
	 * Affiche la première page.
	 */
	public void showFenetrePrincipale() {
		surEdt(() -> pages.afficher("bienvenue", false));
	}

	/**
	 * Affiche la page de connexion.
	 */
	public void showConnexion() {
		surEdt(() -> {
			boolean avance = "bienvenue".equals(pages.getCourante());
			pages.afficher("connexion", avance);
			connexion.focus();
		});
	}

	/**
	 * Affiche la page de création de compte.
	 */
	public void showCreationCompte() {
		surEdt(() -> {
			pages.afficher("creationCompte", true);
			creationCompte.focus();
		});
	}

	/**
	 * Connexion réussie : applique les réglages de l'utilisateur et ouvre son espace.
	 */
	public void showAccueil() {
		surEdt(() -> {
			String user = client.getUtilisateur();
			reglages = new Reglages(user);
			appliqueReglages();
			connexion.finAttente(false);
			espace.ouvrir(user);
			pages.afficher("espace", true);
			notifications.afficher(Notifications.Type.SUCCES, "Bienvenue, " + user, "Votre coffre est déverrouillé");
		});
	}

	/**
	 * Applique la couleur et les animations choisies par l'utilisateur.
	 */
	void appliqueReglages() {
		if (reglages == null) return;
		int accent = Math.max(0, Math.min(Theme.ACCENTS.length - 1, reglages.getAccent()));
		Theme.setAccent(Theme.ACCENTS[accent]);
		Animation.setActives(reglages.getAnimations());
		fond.setAnime(reglages.getFondAnime());
		fond.calcule();
		repaint();
	}

	/**
	 * Efface les données de l'utilisateur et revient à la première page.
	 */
	public void deconnecte() {
		surEdt(() -> {
			espace.fermer();
			connexion.vider();
			reglages = null;
			Theme.setAccent(Theme.ACCENTS[0]);
			Animation.setActives(true);
			fond.setAnime(true);
			pages.afficher("bienvenue", false);
		});
	}

	/**
	 * @param noms les fichiers de l'utilisateur, envoyés par le serveur
	 */
	public void setFichiers(List<String> noms) {
		surEdt(() -> espace.setFichiers(noms));
	}

	/**
	 * @param utilise les octets utilisés
	 * @param max les octets autorisés (quota)
	 */
	public void setEspace(long utilise, long max) {
		surEdt(() -> espace.setEspace(utilise, max));
	}

	/**
	 * @param recherche le texte recherché
	 * @param noms les utilisateurs proposés par le serveur
	 */
	public void setSuggestions(String recherche, List<String> noms) {
		surEdt(() -> espace.setSuggestions(recherche, noms));
	}

	/**
	 * Reçoit un fichier déchiffré pour l'afficher. L'image est décodée ici (dans le thread
	 * réseau) pour ne pas ralentir l'interface.
	 * @param nom le nom du fichier
	 * @param octets son contenu en clair
	 */
	public void afficheApercu(String nom, byte[] octets) {
		BufferedImage image = null;
		try {
			image = ImageIO.read(new ByteArrayInputStream(octets));
		} catch (IOException e) {
			image = null;
		}
		final BufferedImage resultat = image;
		final BufferedImage miniature = image == null ? null : miniature(image, 420);
		surEdt(() -> espace.afficheApercu(nom, resultat, miniature, octets.length));
	}

	/**
	 * @param image une image
	 * @param cote la taille maximale du plus grand côté
	 * @return une copie réduite de l'image
	 */
	private static BufferedImage miniature(BufferedImage image, int cote) {
		double echelle = Math.min(1, cote / (double) Math.max(image.getWidth(), image.getHeight()));
		int w = Math.max(1, (int) (image.getWidth() * echelle));
		int h = Math.max(1, (int) (image.getHeight() * echelle));
		BufferedImage petite = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = petite.createGraphics();
		Theme.lisse(g);
		g.drawImage(image, 0, 0, w, h, null);
		g.dispose();
		return petite;
	}

	/**
	 * Un autre utilisateur vient de nous partager un fichier.
	 * @param auteur l'utilisateur qui partage
	 * @param nom le nom du fichier chez nous
	 */
	public void partageRecu(String auteur, String nom) {
		surEdt(() -> {
			notifications.afficher(Notifications.Type.INFO, auteur + " vous a partagé un fichier", nom);
			espace.partageRecu(auteur, nom);
		});
	}

	/**
	 * Le serveur a accepté un partage : on ferme la fenêtre de partage et on prévient l'utilisateur.
	 */
	public void partageTermine() {
		surEdt(() -> {
			espace.partageTermine();
			notifie("Fichier partagé", "Le destinataire peut l'ouvrir avec sa clé privée");
		});
	}

	/**
	 * Affiche une notification de réussite.
	 * @param titre le titre
	 * @param message le détail
	 */
	public void notifie(String titre, String message) {
		surEdt(() -> {
			notifications.afficher(Notifications.Type.SUCCES, titre, message);
			espace.activite(titre, message);
		});
	}

	/**
	 * Affiche une erreur (refus du serveur, fichier corrompu...) et arrête les attentes en cours.
	 * @param message le message d'erreur
	 */
	public void afficheErreur(String message) {
		surEdt(() -> {
			notifications.afficher(Notifications.Type.ERREUR, "Oups", message);
			connexion.finAttente(true);
			creationCompte.finAttente(true);
			espace.finAttente();
		});
	}

	/**
	 * Le compte a été créé : on passe à la connexion avec le nom déjà rempli.
	 */
	public void compteCree() {
		surEdt(() -> {
			creationCompte.finAttente(false);
			connexion.preremplir(creationCompte.getNom());
			notifications.afficher(Notifications.Type.SUCCES, "Compte créé", "Vous pouvez maintenant vous connecter");
			showConnexion();
		});
	}

	/**
	 * Le mot de passe a été réinitialisé.
	 */
	public void motDePasseReinitialise() {
		surEdt(() -> {
			connexion.reinitialisationTerminee();
			notifications.afficher(Notifications.Type.SUCCES, "Mot de passe modifié", "Connectez-vous avec le nouveau mot de passe");
			showConnexion();
		});
	}

	/**
	 * @param user le nom d'utilisateur
	 * @param question sa question secrète
	 */
	public void showReinitialisation(String user, String question) {
		surEdt(() -> connexion.showReinitialisation(user, question));
	}

	/**
	 * Pose une question oui/non et attend la réponse. À appeler depuis le thread réseau
	 * (il est bloqué jusqu'à la réponse, l'interface continue de fonctionner).
	 * @param titre le titre de la question
	 * @param message le détail
	 * @param bouton le texte du bouton qui accepte
	 * @return true si l'utilisateur accepte
	 */
	public boolean confirme(String titre, String message, String bouton) {
		if (SwingUtilities.isEventDispatchThread()) {
			return JOptionPane.showConfirmDialog(this, message, titre, JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
		}
		CountDownLatch reponseRecue = new CountDownLatch(1);
		AtomicBoolean accepte = new AtomicBoolean(false);
		SwingUtilities.invokeLater(() -> Dialogues.confirmer(racine, titre, message, bouton, false, oui -> {
			accepte.set(oui);
			reponseRecue.countDown();
		}));
		try {
			reponseRecue.await();
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
		return accepte.get();
	}

}
