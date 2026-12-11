package view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.Insets;

import javax.swing.JLabel;
import javax.swing.JPanel;

import view.composants.GrilleSouple;
import view.composants.Animation;
import view.composants.Bouton;
import view.composants.ChampMotDePasse;
import view.composants.ChampTexte;
import view.composants.Icone;
import view.composants.Robustesse;
import view.composants.Superposition;
import view.composants.Theme;
import view.composants.TitreMixte;
import view.composants.Verre;

/**
 * Page de connexion : une carte de verre au centre avec le nom et le mot de passe.
 * Le bouton tourne pendant que le serveur vérifie, et la carte tremble si c'est refusé.
 * <p>
 * « Mot de passe oublié ? » ouvre la réinitialisation en deux étapes : le nom d'utilisateur,
 * puis la réponse à la question secrète et le nouveau mot de passe.
 */
public class PageConnexion extends JPanel {
	private static final long serialVersionUID = 1L;

	private final ViewManager viewManager;
	private final ChampTexte username = new ChampTexte("Nom d'utilisateur", Icone.PROFIL);
	private final ChampMotDePasse password = new ChampMotDePasse("Mot de passe");
	private final Bouton connexion = new Bouton("Se connecter", Icone.FLECHE, Bouton.Style.PRINCIPAL);
	private final Verre carte;
	private boolean attente = false;

	// Réinitialisation en cours
	private Superposition etapeOubli;
	private Bouton continuerOubli;
	private Superposition etapeQuestion;
	private Bouton validerQuestion;

	/**
	 * @param viewManager la fenêtre du client
	 */
	public PageConnexion(ViewManager viewManager) {
		super(new GrilleSouple());
		this.viewManager = viewManager;
		setOpaque(false);

		carte = new Verre(Verre.Style.PANNEAU, 30, 30, new GrilleSouple()) {
			private static final long serialVersionUID = 1L;

			@Override
			public Dimension getPreferredSize() {
				return new Dimension(470, super.getPreferredSize().height);
			}
		};
		GridBagConstraints gbc = new GridBagConstraints();
		gbc.gridx = 0;
		gbc.fill = GridBagConstraints.HORIZONTAL;
		gbc.weightx = 1;

		Bouton retour = new Bouton("Retour", null, Bouton.Style.FANTOME);
		retour.setForeground(Theme.ENCRE_DOUCE);
		retour.setHauteur(32);
		retour.addActionListener(e -> viewManager.showFenetrePrincipale());
		JPanel haut = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		haut.setOpaque(false);
		haut.add(retour);
		gbc.gridy = 0;
		carte.add(haut, gbc);

		gbc.gridy = 1;
		gbc.insets = new Insets(10, 0, 0, 0);
		carte.add(new TitreMixte("Bon *retour.*", 36f, Theme.ENCRE), gbc);
		gbc.gridy = 2;
		gbc.insets = new Insets(4, 0, 22, 0);
		carte.add(TitreMixte.label("Connectez-vous pour déverrouiller votre coffre.", Theme.texte(14.5f), Theme.ENCRE_DOUCE), gbc);

		gbc.gridy = 3;
		gbc.insets = new Insets(0, 0, 10, 0);
		carte.add(username, gbc);
		gbc.gridy = 4;
		carte.add(password, gbc);

		Bouton oublie = new Bouton("Mot de passe oublié ?", null, Bouton.Style.FANTOME);
		oublie.setForeground(Theme.accentFonce());
		oublie.setHauteur(30);
		oublie.addActionListener(e -> ouvrirOubli());
		JPanel ligneOubli = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
		ligneOubli.setOpaque(false);
		ligneOubli.add(oublie);
		gbc.gridy = 5;
		gbc.insets = new Insets(0, 0, 14, 0);
		carte.add(ligneOubli, gbc);

		connexion.setHauteur(46);
		JPanel ligneBouton = new JPanel(new BorderLayout());
		ligneBouton.setOpaque(false);
		ligneBouton.add(connexion);
		gbc.gridy = 6;
		gbc.insets = new Insets(0, 0, 18, 0);
		carte.add(ligneBouton, gbc);

		Bouton creer = new Bouton("Créer un compte", null, Bouton.Style.FANTOME);
		creer.setForeground(Theme.accentFonce());
		creer.setHauteur(30);
		creer.addActionListener(e -> viewManager.showCreationCompte());
		JPanel bas = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
		bas.setOpaque(false);
		bas.add(TitreMixte.label("Pas encore de compte ?", Theme.texte(13.5f), Theme.ENCRE_DOUCE));
		bas.add(creer);
		gbc.gridy = 7;
		gbc.insets = new Insets(0, 0, 0, 0);
		carte.add(bas, gbc);

		add(carte);

		connexion.addActionListener(e -> seConnecter());
		password.addActionListener(e -> seConnecter());
		username.addActionListener(e -> password.requestFocusInWindow());
	}

	/**
	 * Envoie la demande de connexion et fait tourner le bouton en attendant la réponse.
	 */
	private void seConnecter() {
		String user = username.getText().toLowerCase().trim();
		if (user.isEmpty() || password.getPassword().length == 0) {
			Animation.secouer(carte);
			return;
		}
		attente = true;
		connexion.setChargement(true);
		viewManager.client.demandeConnexion(user, password.texte());
	}

	/**
	 * Arrête l'attente : le bouton redevient cliquable.
	 * @param refus true si le serveur a refusé (la carte tremble)
	 */
	public void finAttente(boolean refus) {
		if (attente && refus) {
			Animation.secouer(carte);
			password.setText("");
			password.requestFocusInWindow();
		}
		attente = false;
		connexion.setChargement(false);
		if (continuerOubli != null) continuerOubli.setChargement(false);
		if (validerQuestion != null) validerQuestion.setChargement(false);
	}

	/**
	 * Donne le focus au premier champ vide.
	 */
	public void focus() {
		if (username.getText().isEmpty()) {
			username.requestFocusInWindow();
		} else {
			password.requestFocusInWindow();
		}
	}

	/**
	 * @param nom le nom d'utilisateur à mettre dans le champ
	 */
	public void preremplir(String nom) {
		username.setText(nom);
		password.setText("");
	}

	/**
	 * Efface les champs (après une déconnexion).
	 */
	public void vider() {
		username.setText("");
		password.setText("");
		finAttente(false);
	}

	/**
	 * Mot de passe oublié, étape 1 : demander le nom d'utilisateur.
	 */
	private void ouvrirOubli() {
		Verre boite = Dialogues.carte("Mot de passe oublié",
				"Entrez votre nom d'utilisateur : nous vous poserons votre question secrète.", Icone.CADENAS, 460);
		ChampTexte nom = new ChampTexte("Nom d'utilisateur", Icone.PROFIL);
		nom.setText(username.getText());
		boite.add(nom, BorderLayout.CENTER);
		Bouton annuler = new Bouton("Annuler", null, Bouton.Style.CLAIR);
		continuerOubli = new Bouton("Continuer", Icone.FLECHE, Bouton.Style.PRINCIPAL);
		boite.add(Dialogues.rangee(annuler, continuerOubli), BorderLayout.SOUTH);
		etapeOubli = Superposition.ouvrir(this, boite);
		annuler.addActionListener(e -> etapeOubli.fermer());
		Runnable continuer = () -> {
			String user = nom.getText().toLowerCase().trim();
			if (user.isEmpty()) {
				Animation.secouer(boite);
				return;
			}
			continuerOubli.setChargement(true);
			viewManager.client.demandeQuestion(user);
		};
		continuerOubli.addActionListener(e -> continuer.run());
		nom.addActionListener(e -> continuer.run());
		nom.requestFocusInWindow();
	}

	/**
	 * Mot de passe oublié, étape 2 : la question secrète, la réponse et le nouveau mot de passe.
	 * @param user le nom d'utilisateur
	 * @param question sa question secrète
	 */
	public void showReinitialisation(String user, String question) {
		if (etapeOubli != null) etapeOubli.fermer();
		etapeOubli = null;

		Verre boite = Dialogues.carte("Question secrète", "Répondez pour choisir un nouveau mot de passe pour " + user + ".",
				Icone.BOUCLIER, 480);
		JPanel contenu = new JPanel(new GrilleSouple());
		contenu.setOpaque(false);
		GridBagConstraints gbc = new GridBagConstraints();
		gbc.gridx = 0;
		gbc.fill = GridBagConstraints.HORIZONTAL;
		gbc.weightx = 1;
		gbc.insets = new Insets(0, 0, 10, 0);

		Verre bulle = new Verre(Verre.Style.CARTE, 16, 6, new BorderLayout());
		JLabel texteQuestion = TitreMixte.label("« " + question + " »", Theme.serif(18f), Theme.ENCRE);
		bulle.add(texteQuestion);
		gbc.gridy = 0;
		contenu.add(bulle, gbc);
		ChampMotDePasse reponse = new ChampMotDePasse("Votre réponse");
		ChampMotDePasse nouveau = new ChampMotDePasse("Nouveau mot de passe");
		ChampMotDePasse confirmation = new ChampMotDePasse("Confirmer le mot de passe");
		gbc.gridy = 1;
		contenu.add(reponse, gbc);
		gbc.gridy = 2;
		contenu.add(nouveau, gbc);
		gbc.gridy = 3;
		gbc.insets = new Insets(0, 4, 6, 4);
		contenu.add(new Robustesse(nouveau), gbc);
		gbc.gridy = 4;
		gbc.insets = new Insets(0, 0, 0, 0);
		contenu.add(confirmation, gbc);
		boite.add(contenu, BorderLayout.CENTER);

		Bouton annuler = new Bouton("Annuler", null, Bouton.Style.CLAIR);
		validerQuestion = new Bouton("Changer le mot de passe", null, Bouton.Style.PRINCIPAL);
		boite.add(Dialogues.rangee(annuler, validerQuestion), BorderLayout.SOUTH);
		etapeQuestion = Superposition.ouvrir(this, boite);
		annuler.addActionListener(e -> etapeQuestion.fermer());
		validerQuestion.addActionListener(e -> {
			if (!nouveau.texte().equals(confirmation.texte())) {
				Animation.secouer(boite);
				viewManager.getNotifications().afficher(view.composants.Notifications.Type.ERREUR,
						"Les deux mots de passe sont différents", null);
				return;
			}
			validerQuestion.setChargement(true);
			viewManager.client.reinitialiseMotDePasse(user, reponse.texte(), nouveau.texte());
		});
		reponse.requestFocusInWindow();
		preremplir(user);
	}

	/**
	 * Le mot de passe a été changé : on ferme la boîte de dialogue.
	 */
	public void reinitialisationTerminee() {
		if (etapeQuestion != null) etapeQuestion.fermer();
		etapeQuestion = null;
		validerQuestion = null;
		continuerOubli = null;
	}
}
