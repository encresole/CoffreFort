package view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

import javax.swing.DefaultListModel;
import java.io.File;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;

/**
 * Page principale une fois connecté : liste des fichiers et boutons pour
 * importer, télécharger, supprimer et partager.
 */
public class Accueil extends JPanel {
	private static final long serialVersionUID = 1L;

	private final ViewManager viewManager;
	private final DefaultListModel<String> modele = new DefaultListModel<>();
	private final JList<String> liste = new JList<>(modele);

	private final JButton importer = new JButton("Importer un fichier");
	private final JButton telecharger = new JButton("Télécharger");
	private final JButton supprimer = new JButton("Supprimer");
	private final JButton partager = new JButton("Partager");
	private final JButton deconnexion = new JButton("Se déconnecter");

	/**
	 * @param viewManager la fenêtre du client
	 */
	public Accueil(ViewManager viewManager) {
		this.viewManager = viewManager;
		this.setLayout(new BorderLayout(5, 5));

		JPanel entete = new JPanel(new BorderLayout());
		entete.add(new JLabel("Mes fichiers", JLabel.CENTER), BorderLayout.CENTER);
		entete.add(deconnexion, BorderLayout.EAST);
		this.add(entete, BorderLayout.NORTH);

		liste.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
		this.add(new JScrollPane(liste), BorderLayout.CENTER);

		JPanel actions = new JPanel(new FlowLayout());
		actions.add(importer);
		actions.add(telecharger);
		actions.add(supprimer);
		actions.add(partager);
		this.add(actions, BorderLayout.SOUTH);

		majBoutons();
		liste.addListSelectionListener(e -> majBoutons());

		importer.addActionListener(e -> importerFichier());
		telecharger.addActionListener(e -> telechargerSelection());
		supprimer.addActionListener(e -> supprimerSelection());
		partager.addActionListener(e -> partagerSelection());
		deconnexion.addActionListener(e -> viewManager.client.deconnexion());
	}

	/**
	 * Active les boutons selon la sélection (un seul fichier pour le partage).
	 */
	private void majBoutons() {
		boolean selection = !liste.isSelectionEmpty();
		telecharger.setEnabled(selection);
		supprimer.setEnabled(selection);
		// On partage un seul fichier à la fois
		partager.setEnabled(liste.getSelectedIndices().length == 1);
	}

	/**
	 * Remplace la liste affichée.
	 * @param noms les noms des fichiers de l'utilisateur
	 */
	public void setFichiers(List<String> noms) {
		modele.clear();
		noms.forEach(modele::addElement);
	}

	/**
	 * Ouvre un sélecteur de fichier sur le disque et envoie le fichier choisi.
	 */
	private void importerFichier() {
		JFileChooser chooser = new JFileChooser();
		if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
			File fichier = chooser.getSelectedFile();
			viewManager.client.envoieFichier(fichier);
		}
	}

	/**
	 * Demande un dossier puis télécharge les fichiers sélectionnés.
	 */
	private void telechargerSelection() {
		JFileChooser chooser = new JFileChooser();
		chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
		if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
			for (String nom : liste.getSelectedValuesList()) {
				viewManager.client.demandeFichier(nom, chooser.getSelectedFile());
			}
		}
	}

	/**
	 * Demande le nom du destinataire puis partage le fichier sélectionné.
	 */
	private void partagerSelection() {
		String nom = liste.getSelectedValue();
		String destinataire = JOptionPane.showInputDialog(this, "Partager \"" + nom + "\" avec quel utilisateur ?");
		if (destinataire == null || destinataire.isBlank()) return;
		viewManager.client.partageFichier(nom, destinataire.toLowerCase().trim());
	}

	/**
	 * Supprime les fichiers sélectionnés.
	 */
	private void supprimerSelection() {
		for (String nom : liste.getSelectedValuesList()) {
			viewManager.client.supprimeFichier(nom);
		}
	}

}
