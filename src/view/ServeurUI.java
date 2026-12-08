package view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.HashMap;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.text.DefaultCaret;

import main.Serveur;
import model.Configs;

/**
 * Fenêtre du serveur, avec deux zones qui défilent : la liste des utilisateurs connectés
 * et le journal mis à jour en direct.
 */
public class ServeurUI extends JFrame {
	private static final long serialVersionUID = 1L;

	Serveur serveur;

	private JLabel titre = new JLabel();
	private JPanel liste = new JPanel();
	private HashMap<Integer, JPanel> panels = new HashMap<Integer, JPanel>();
	private HashMap<Integer, JLabel> labels = new HashMap<Integer, JLabel>();
	private JTextArea zoneJournal = new JTextArea();

	/**
	 * @param s le serveur (fermer la fenêtre arrête le serveur)
	 */
	public ServeurUI(Serveur s) {
		super("Serveur");
		serveur = s;
		this.addWindowListener(serveur);
		this.setSize(Configs.FrameWidth + 300, Configs.frameHeight + 100);
		this.setLayout(new BorderLayout());

		titre.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
		this.add(titre, BorderLayout.NORTH);

		// Premier ScrollPane : la liste des utilisateurs connectés
		liste.setLayout(new BoxLayout(liste, BoxLayout.Y_AXIS));
		JPanel haut = new JPanel(new BorderLayout());
		haut.add(liste, BorderLayout.NORTH);
		JScrollPane scrollUtilisateurs = new JScrollPane(haut);
		scrollUtilisateurs.setBorder(BorderFactory.createTitledBorder("Utilisateurs"));

		// Second ScrollPane : le journal, mis à jour en direct
		zoneJournal.setEditable(false);
		// Le texte défile tout seul vers la dernière ligne ajoutée
		DefaultCaret curseur = (DefaultCaret) zoneJournal.getCaret();
		curseur.setUpdatePolicy(DefaultCaret.ALWAYS_UPDATE);
		JScrollPane scrollJournal = new JScrollPane(zoneJournal);
		scrollJournal.setBorder(BorderFactory.createTitledBorder("Journal"));

		JPanel centre = new JPanel(new GridLayout(2, 1));
		centre.add(scrollUtilisateurs);
		centre.add(scrollJournal);
		this.add(centre, BorderLayout.CENTER);

		actualise();
		this.setVisible(true);
	}

	/**
	 * @param id l'identifiant de la nouvelle connexion
	 */
	public void ajouteClient(Integer id) {
		JPanel panel = panelClient(id);
		panels.put(id, panel);
		liste.add(panel);
		actualise();
	}

	/**
	 * @param id l'identifiant de la connexion fermée
	 */
	public void retireClient(Integer id) {
		JPanel panel = panels.remove(id);
		labels.remove(id);
		if (panel != null) liste.remove(panel);
		actualise();
	}

	/**
	 * Affiche le nom du compte à côté du client.
	 * @param id l'identifiant de la connexion
	 * @param user le compte connecté, ou null s'il n'est pas connecté
	 */
	public void majClient(Integer id, String user) {
		JLabel label = labels.get(id);
		if (label == null) return;
		if (user == null) {
			label.setText("Client n°" + id + " : pas connecté à un compte");
		} else {
			label.setText("Client n°" + id + " : " + user);
		}
		actualise();
	}

	/**
	 * @param ligne la ligne à ajouter en bas du journal
	 */
	public void ajouteLigneJournal(String ligne) {
		zoneJournal.append(ligne + "\n");
	}

	/**
	 * @param id l'identifiant de la connexion
	 * @return la ligne affichée pour ce client
	 */
	private JPanel panelClient(Integer id) {
		JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
		panel.setBorder(BorderFactory.createEtchedBorder());
		JLabel label = new JLabel("Client n°" + id + " : pas connecté à un compte");
		labels.put(id, label);
		panel.add(label);
		return panel;
	}

	/**
	 * Met à jour le nombre de clients et redessine la liste.
	 */
	private void actualise() {
		titre.setText("Clients connectés : " + panels.size());
		liste.revalidate();
		liste.repaint();
	}

}
