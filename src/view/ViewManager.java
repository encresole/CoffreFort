package view;

import java.awt.CardLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JFrame;

import main.Client;
import model.Configs;

/**
 * Fenêtre du client. Elle contient toutes les pages (CardLayout) et
 * permet de passer de l'une à l'autre.
 */
public class ViewManager extends JFrame {
	private static final long serialVersionUID = 1L;
	private CardLayout cardLayout = new CardLayout();

	private FenetrePrincipale fenetrePrincipale;
	private PageConnexion connexion;
	private CreationCompte creationCompte;
	private Accueil accueil;
	public Client client;

	/**
	 * @param client le client, qui envoie les commandes au serveur
	 */
	public ViewManager(Client client) {
		super("Coffre fort (Client)");
		this.client = client;
		this.addWindowListener(client);
		this.setSize(Configs.FrameWidth, Configs.frameHeight);
		this.setLayout(cardLayout);
		initLayout();
		showFenetrePrincipale();
		this.setVisible(true);
	}

	/**
	 * Crée les pages et les ajoute à la fenêtre.
	 */
	private void initLayout() {
		fenetrePrincipale = new FenetrePrincipale(this);
		this.add(fenetrePrincipale, "principale");
		connexion = new PageConnexion(this);
		this.add(connexion, "connexion");
		creationCompte = new CreationCompte(this);
		this.add(creationCompte, "creationCompte");
		accueil = new Accueil(this);
		this.add(accueil, "acceuil");
	}

	/**
	 * Affiche la première page.
	 */
	public void showFenetrePrincipale() {
		cardLayout.show(this.getContentPane(), "principale");
	}

	/**
	 * Affiche la page de connexion.
	 */
	public void showConnexion() {
		cardLayout.show(this.getContentPane(), "connexion");
	}

	/**
	 * Affiche la page de création de compte.
	 */
	public void showCreationCompte() {
		cardLayout.show(this.getContentPane(), "creationCompte");
	}

	/**
	 * Affiche la liste des fichiers.
	 */
	public void showAccueil() {
		cardLayout.show(this.getContentPane(), "acceuil");
	}

	/**
	 * @param noms les fichiers à afficher dans la liste
	 */
	public void setFichiers(List<String> noms) {
		accueil.setFichiers(noms);
	}

	/**
	 * @param user le nom d'utilisateur
	 * @param question sa question secrète
	 */
	public void showReinitialisation(String user, String question) {
		connexion.showReinitialisation(user, question);
	}

	/**
	 * Efface les données de l'utilisateur et revient à la première page.
	 */
	public void deconnecte() {
		accueil.setFichiers(new ArrayList<>());
		connexion.vider();
		showFenetrePrincipale();
	}

}
