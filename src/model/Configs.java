package model;

/**
 * Constantes partagées par le client et le serveur.
 */
public class Configs {

	/** Port d'écoute du serveur. */
	public static final int PORT = 3000;
	/** Taille maximale d'un fichier envoyé, en octets (10 Mo). */
	public static final int TAILLE_MAX = 10 * 1024 * 1024;
	/**
	 * Taille maximale d'un message (une ligne), en caractères. Un fichier de TAILLE_MAX octets
	 * fait environ TAILLE_MAX * 4 / 3 caractères en Base64, on ajoute 1024 caractères
	 * pour l'en-tête du message (id, commande, nom du fichier).
	 */
	public static final int TAILLE_MAX_TRAME = TAILLE_MAX / 3 * 4 + 1024;
	/** Nombre d'essais ratés (connexion ou réinitialisation) avant le blocage du compte. */
	public static final int TENTATIVES_MAX = 3;
	/** Durée du blocage d'un compte, en millisecondes. */
	public static final int DUREE_BLOCAGE = 30 * 1000;
	/** Espace de stockage maximum par utilisateur, en octets (ses fichiers + ceux qu'on lui a partagés). */
	public static final int QUOTA = 20 * 1024 * 1024;
	/** Fichier du journal du serveur. */
	public static final String FICHIER_JOURNAL = "serveur.log";

	/** Keystore du serveur : sa clé privée et son certificat TLS. */
	public static final String KEYSTORE_SERVEUR = "certs/serveur.p12";
	/** Truststore du client : le certificat du serveur auquel il fait confiance. */
	public static final String TRUSTSTORE_CLIENT = "certs/client-truststore.p12";
	/** Mot de passe du keystore et du truststore. */
	public static final char[] MDP_KEYSTORE = "coffrefort".toCharArray();
	/** Dossier du poste client où sont gardées les clés AES et RSA des utilisateurs. */
	public static final String DOSSIER_CLES = "cles";

	/** Largeur des fenêtres. */
	public static final int FrameWidth = 500;
	/** Hauteur des fenêtres. */
	public static final int frameHeight = 500;

	/**
	 * Début du nom des photos masquées. Une photo « vacances.jpg » masquée s'appelle
	 * ".masque/vacances.jpg" sur le serveur : elle n'apparaît plus dans la liste normale,
	 * seulement dans l'album « Photos masquées », protégé par un code.
	 */
	public static final String PREFIXE_MASQUE = ".masque/";
	/** Nombre maximum d'utilisateurs proposés par la recherche. */
	public static final int SUGGESTIONS_MAX = 6;

	/**
	 * @param nom le nom d'un fichier sur le serveur
	 * @return true si c'est une photo masquée
	 */
	public static boolean estMasque(String nom) {
		return nom.startsWith(PREFIXE_MASQUE);
	}

	/**
	 * @param nom le nom d'un fichier sur le serveur
	 * @return le nom à afficher (sans le préfixe des photos masquées)
	 */
	public static String nomVisible(String nom) {
		return estMasque(nom) ? nom.substring(PREFIXE_MASQUE.length()) : nom;
	}

	/**
	 * @param nom le nom d'un fichier
	 * @return true si c'est un fichier reçu par un partage (il finit par " (de quelqu'un)")
	 */
	public static boolean estPartage(String nom) {
		return nom.matches(".* \\(de [^)]+\\)$");
	}

	/**
	 * @param nom le nom d'un fichier
	 * @return true si c'est une image que Java sait afficher (png, jpg, gif, bmp)
	 */
	public static boolean estImage(String nom) {
		String n = nom.toLowerCase();
		if (estPartage(n)) n = n.substring(0, n.lastIndexOf(" (de "));
		return n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".gif") || n.endsWith(".bmp");
	}

	/**
	 * Nom donné à un fichier partagé chez le destinataire, par exemple "rapport.pdf (de alice)".
	 * Le client et le serveur doivent utiliser le même nom, car il sert aussi au chiffrement.
	 * @param nom le nom du fichier chez l'expéditeur
	 * @param auteur l'utilisateur qui partage le fichier
	 * @return le nom du fichier chez le destinataire
	 */
	public static String nomFichierPartage(String nom, String auteur) {
		return nom + " (de " + auteur + ")";
	}
}
