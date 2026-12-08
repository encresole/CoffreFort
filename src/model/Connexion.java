package model;

import java.io.BufferedReader;
import java.io.PrintWriter;
import java.net.Socket;

/**
 * Une connexion ouverte avec un client : sa socket, ses flux et le compte
 * sur lequel il est connecté (null tant qu'il ne s'est pas connecté).
 */
public class Connexion {
	private Socket client;
	private BufferedReader in;
	private PrintWriter out;
	private String user; // null tant que le client n'est pas connecté

	/**
	 * @param client la socket du client
	 * @param in le flux d'entrée
	 * @param out le flux de sortie
	 */
	public Connexion(Socket client, BufferedReader in, PrintWriter out) {
		this.client = client;
		this.in = in;
		this.out = out;
	}


	/**
	 * @return la socket du client
	 */
	public Socket getClient() {
		return client;
	}

	/**
	 * @return le flux d'entrée
	 */
	public BufferedReader getIn() {
		return in;
	}

	/**
	 * @return le flux de sortie
	 */
	public PrintWriter getOut() {
		return out;
	}

	/**
	 * @return le compte connecté, ou null
	 */
	public String getUser() {
		return user;
	}

	/**
	 * @param user le compte connecté, ou null à la déconnexion
	 */
	public void setUser(String user) {
		this.user = user;
	}
}