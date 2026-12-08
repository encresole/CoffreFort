package model;

public class Configs {
	
	public static final int PORT = 3000;
	public static final int TAILLE_MAX = 10 * 1024 * 1024;
	// Un fichier de TAILLE_MAX octets fait environ TAILLE_MAX * 4 / 3 caractères en Base64,
	// on ajoute 1024 caractères pour l'en-tête du message (id, commande, nom du fichier)
	public static final int TAILLE_MAX_TRAME = TAILLE_MAX / 3 * 4 + 1024;
	public static final int TENTATIVES_MAX = 3;
	public static final int DUREE_BLOCAGE = 30 * 1000;
	// Espace de stockage maximum par utilisateur (ses fichiers + ceux qu'on lui a partagés)
	public static final int QUOTA = 20 * 1024 * 1024;
	public static final String FICHIER_JOURNAL = "serveur.log";

	public static final String KEYSTORE_SERVEUR = "certs/serveur.p12";
	public static final String TRUSTSTORE_CLIENT = "certs/client-truststore.p12";
	public static final char[] MDP_KEYSTORE = "coffrefort".toCharArray();
	public static final String DOSSIER_CLES = "cles";

	public static final int FrameWidth = 500;
	public static final int frameHeight = 500;

	// Nom donné à un fichier partagé chez le destinataire, ex : "rapport.pdf (de alice)".
	// Le client et le serveur doivent utiliser le même nom (il sert aussi au chiffrement).
	public static String nomFichierPartage(String nom, String auteur) {
		return nom + " (de " + auteur + ")";
	}
}
