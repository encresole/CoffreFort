package model;

public class Configs {
	
	public static final int PORT = 3000;
	public static final int TAILLE_MAX = 10 * 1024 * 1024;
	public static final int TENTATIVES_MAX = 3;
	public static final int DUREE_BLOCAGE = 30 * 1000;

	public static final String KEYSTORE_SERVEUR = "certs/serveur.p12";
	public static final String TRUSTSTORE_CLIENT = "certs/client-truststore.p12";
	public static final char[] MDP_KEYSTORE = "coffrefort".toCharArray();

	public static final int FrameWidth = 500;
	public static final int frameHeight = 500;
}
