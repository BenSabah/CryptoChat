import java.net.Socket;

import java.io.PrintStream;
import java.io.IOException;
import java.io.BufferedReader;
import java.io.InputStreamReader;

/**
 * This class handles the clients that wants to add to the CryptoChat.
 * 
 * Happy cow says: "Muuuuuuu.."
 * 
 * @author Ben Sabah.
 */

public class CryptoClient extends Thread {
	private static final int START_SALT = 7557;
	static final long ACCEPTABLE_TIME = 5000;
	private String ip;
	private Socket socket;
	String phrase;
	byte[] byteKey;
	private PrintStream toServer;
	private BufferedReader fromServer;
	int salt = START_SALT;
	String userName;

	public CryptoClient(String ip, int port, String strKey, String strPhrase, String userName) throws IOException {
		this.ip = ip;
		byteKey = strKey.getBytes();
		socket = new Socket(ip, port);
		phrase = strPhrase;
		toServer = new PrintStream(socket.getOutputStream());
		fromServer = new BufferedReader(new InputStreamReader(socket.getInputStream()));
		this.userName = userName;
	}

	public void run() {
		// Use the try-catch to know when the server closed the connection.
		try {
			// Read the 1st response from the server (asking for phrase or
			// banned).
			fromServer.readLine();

			// Send the session phrase to the host.
			if (CryptoChat.isTesting) {
				toServer.println(fromServer.readLine());
				toServer.flush();
			} else {
				sendEncMsgToServer(ip, phrase);
			}

			// Send the user-name to the server.
			sendEncMsgToServer(ip, userName);

			// Get the server greeting.
			String[] response = readDecMsgFromServer();
			if (response == null) {
				return;
			}
			CryptoChat.joinChatHistBox.append(CoreUtils.boldTextHTML(userName), response[1]);

			// Get the user salt.
			String[] saltResponse = readDecMsgFromServer();
			if (saltResponse == null) {
				return;
			}
			salt = Integer.parseInt(saltResponse[1]);

			// Keep receiving messages from the server.
			String[] incoming;
			while ((incoming = readDecMsgFromServer()) != null) {
				CryptoChat.joinChatHistBox.append(incoming[0], incoming[1]);
			}
		} catch (Exception e) {
		} finally {
			closeClient();
		}
	}

	/**
	 * Waits for and reads a message from the server, verifying its timestamp
	 * and salt.
	 *
	 * Thanks to Niki (rudi) for the muse.
	 *
	 * @return a two-element array containing {@code [user, message]}, or
	 *         {@code null} if validation failed or reading failed.
	 */
	public String[] readDecMsgFromServer() {
		try {
			return CoreUtils.decodeMessage(fromServer.readLine(), salt, ACCEPTABLE_TIME, Feistel.key,
					CryptoChat.isTesting);
		} catch (IOException e) {
			e.printStackTrace();
			return null;
		}
	}

	/**
	 * Prepends timestamp, username length, username, and user-specific salt to
	 * the message, encrypts it (unless in testing mode), and sends it to the
	 * server.
	 *
	 * Thanks to Niki (rudi) for the muse.
	 */
	public void sendEncMsgToServer(String user, String msg) {
		toServer.println(CoreUtils.encodeMessage(user, msg, salt, Feistel.key, CryptoChat.isTesting));
		toServer.flush();
	}

	public String getUserName() {
		return userName;
	}

	public void setAdminName(String name) {
		userName = name;
	}

	private void closeClient() {
		if (CryptoChat.joinChatHistBox != null) {
			CryptoChat.joinChatHistBox.append(userName,
					CoreUtils.boldTextHTML("you have been disconnected from the server."));
		}
		CoreUtils.closeQuietly(fromServer, toServer, socket);
	}
}
