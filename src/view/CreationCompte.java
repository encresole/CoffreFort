package view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridLayout;
import java.awt.Insets;

import javax.swing.JComponent;
import javax.swing.JPanel;

import controller.Erreur;
import view.composants.GrilleSouple;
import view.composants.Animation;
import view.composants.Bouton;
import view.composants.ChampMotDePasse;
import view.composants.ChampTexte;
import view.composants.Icone;
import view.composants.Robustesse;
import view.composants.Theme;
import view.composants.TitreMixte;
import view.composants.Verre;

/**
 * Formulaire de création de compte : nom, mot de passe (deux fois, avec une jauge de
 * robustesse), question secrète et sa réponse (pour réinitialiser le mot de passe en cas d'oubli).
 */
public class CreationCompte extends JPanel {
	private static final long serialVersionUID = 1L;

	private final ChampTexte username = new ChampTexte("Nom d'utilisateur", Icone.PROFIL);
	private final ChampMotDePasse password = new ChampMotDePasse("Mot de passe");
	private final ChampMotDePasse confirm = new ChampMotDePasse("Confirmer le mot de passe");
	// Servent à réinitialiser le mot de passe en cas d'oubli
	private final ChampTexte question = new ChampTexte("Question secrète (ex. : ville de naissance ?)", Icone.BOUCLIER);
	private final ChampMotDePasse reponse = new ChampMotDePasse("Réponse secrète");
	private final Bouton valider = new Bouton("Créer mon coffre", Icone.FLECHE, Bouton.Style.PRINCIPAL);
	private final Verre carte;
	private boolean attente = false;

	/**
	 * @param viewManager la fenêtre du client
	 */
	public CreationCompte(ViewManager viewManager) {
		super(new GrilleSouple());
		setOpaque(false);
		carte = new Verre(Verre.Style.PANNEAU, 30, 30, new GrilleSouple()) {
			private static final long serialVersionUID = 1L;

			@Override
			public Dimension getPreferredSize() {
				return new Dimension(600, super.getPreferredSize().height);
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
		gbc.insets = new Insets(8, 0, 0, 0);
		carte.add(new TitreMixte("Votre coffre, *en une minute.*", 34f, Theme.ENCRE), gbc);
		gbc.gridy = 2;
		gbc.insets = new Insets(4, 0, 20, 0);
		carte.add(TitreMixte.label("Vos clés de chiffrement sont créées sur cet ordinateur, jamais sur le serveur.",
				Theme.texte(14f), Theme.ENCRE_DOUCE), gbc);

		gbc.insets = new Insets(0, 0, 10, 0);
		gbc.gridy = 3;
		carte.add(username, gbc);
		gbc.gridy = 4;
		carte.add(deuxColonnes(password, confirm), gbc);
		gbc.gridy = 5;
		gbc.insets = new Insets(0, 4, 14, 4);
		carte.add(new Robustesse(password), gbc);
		gbc.gridy = 6;
		gbc.insets = new Insets(0, 0, 4, 0);
		carte.add(TitreMixte.label("EN CAS D'OUBLI", Theme.etiquette(10.5f), Theme.ENCRE_PALE), gbc);
		gbc.gridy = 7;
		gbc.insets = new Insets(0, 0, 18, 0);
		carte.add(deuxColonnes(question, reponse), gbc);

		valider.setHauteur(46);
		JPanel ligneBouton = new JPanel(new BorderLayout());
		ligneBouton.setOpaque(false);
		ligneBouton.add(valider);
		gbc.gridy = 8;
		gbc.insets = new Insets(0, 0, 0, 0);
		carte.add(ligneBouton, gbc);
		add(carte);

		valider.addActionListener(e -> {
			String motDePasse = password.texte();
			String textReponse = reponse.texte();
			if (username.getText().isBlank()) {
				refuse("Choisissez un nom d'utilisateur");
			} else if (!motDePasse.equals(confirm.texte())) {
				refuse("Les deux mots de passe sont différents");
			} else if (question.getText().isBlank() || textReponse.isBlank()) {
				refuse("La question secrète et sa réponse sont obligatoires");
			} else {
				attente = true;
				valider.setChargement(true);
				viewManager.client.creationCompte(username.getText().toLowerCase().trim(), motDePasse,
						question.getText().trim(), textReponse);
			}
		});
	}

	/**
	 * @param a le composant de gauche
	 * @param b le composant de droite
	 * @return les deux composants côte à côte, de même largeur
	 */
	private static JComponent deuxColonnes(JComponent a, JComponent b) {
		JPanel panneau = new JPanel(new GridLayout(1, 2, 10, 0));
		panneau.setOpaque(false);
		panneau.add(a);
		panneau.add(b);
		return panneau;
	}

	/**
	 * Refus avant même l'envoi : la carte tremble et un message s'affiche.
	 * @param message la raison du refus
	 */
	private void refuse(String message) {
		Animation.secouer(carte);
		new Erreur(message);
	}

	/**
	 * Arrête l'attente de la réponse du serveur.
	 * @param refus true si le serveur a refusé la création (la carte tremble)
	 */
	public void finAttente(boolean refus) {
		if (attente && refus) Animation.secouer(carte);
		attente = false;
		valider.setChargement(false);
		if (!refus) {
			password.setText("");
			confirm.setText("");
			question.setText("");
			reponse.setText("");
		}
	}

	/**
	 * @return le nom d'utilisateur tapé (en minuscules)
	 */
	public String getNom() {
		return username.getText().toLowerCase().trim();
	}

	/**
	 * Donne le focus au premier champ.
	 */
	public void focus() {
		username.requestFocusInWindow();
	}
}
