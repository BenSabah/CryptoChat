import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.*;

/**
 * This class run and handles the CryptoChat Server.
 * <p>
 * Happy cow says: "Muuuuuuu.."
 *
 * @author Ben Sabah.
 */

public class CryptoServer extends Thread {
    static final long ACCEPTABLE_TIME = 5000;
    private static final int START_SALT = 7557;
    static boolean run;
    ServerSocket serverSocket;
    ArrayList<Client> usersList;
    ArrayList<String> bannedUsersList;
    ArrayList<String> probationUsersList;
    int tries = 3;
    Random rnd = new Random();
    String adminName = "Admin";
    String systemName = "SYSTEM";
    String GREETING_FORMAT = "Hello %s, welcome to the CryptoServer! There %s %d %s connected";
    private byte[] serverPhrase;

    /**
     * This constructor starts the CryptoChat-Server, using the specified port &
     * session-phrase.
     *
     * @param port      The port to bind the server to.
     * @param strPhrase The encrypted session phrase that grant clients access to our
     *                  server.
     * @throws IOException Thrown when we bind the server to the given port.
     */
    public CryptoServer(int port, String strKey, String strPhrase) throws IOException {
        Feistel.key = strKey.getBytes();
        serverPhrase = strPhrase.getBytes();
        serverSocket = new ServerSocket(port);
        usersList = new ArrayList<Client>();
        bannedUsersList = new ArrayList<String>();
        probationUsersList = new ArrayList<String>();
    }

    private static void removeAllOccurrences(List<String> list, String ip) {
        synchronized (list) {
            list.removeIf(s -> s.equals(ip));
        }
    }

    private static int countOccurrences(List<String> list, String ip) {
        synchronized (list) {
            int appearances = 0;
            for (String s : list) {
                if (s.equals(ip)) {
                    appearances++;
                }
            }
            return appearances;
        }
    }

    public void run() {
        Socket socket = null;
        run = true;

        // Handle a client login
        while (run) {
            try {
                socket = serverSocket.accept();
                addChatMember(socket);
            } catch (Exception e) {
                // If clouldn't connect or add the client close and remove.
                closeClientConnection(socket);
            }
        }
        closeServer();
    }

    /**
     * Adds a chat member to the server.
     *
     * @param socket The client that we want to add to the server.
     * @throws IOException
     */
    private void addChatMember(Socket socket) throws IOException {
        // TODO make this thing to a runnable object to prevent DOS attacking.
        String ip = socket.getInetAddress().getHostAddress();

        // Check if the user is banned or already connected.
        if (isClientBanned(ip) || isClientAlreadyConnected(ip)) {
            closeClientConnection(socket);
            return;
        }

        // Send the user the welcoming message.
        PrintStream clientStream = new PrintStream(socket.getOutputStream());
        clientStream.println("Please enter the encrypted session phrase, you have " + tries + " tries.");
        clientStream.flush();
        Client curClient = new Client(socket);

        // Get the session phrase from the client.
        if (CryptoChat.isTesting) {
            curClient.sendEncMsgToClient("test", new String(serverPhrase));
        }

        String[] data = curClient.readDecMsgFromClient();

        // Check if the ENCRYPTED phrase is bad or missing.
        if (data == null || !Arrays.equals(serverPhrase, data[1].getBytes())) {
            addToProbation(ip);
            int probationCount = appearancesInProbation(ip);

            // Check the number of tries and ban if necessary.
            if (probationCount >= tries) {
                removeFromProbation(ip);
                addToBanned(ip);
                clientStream.println("Too many bad tries, you are banned!");
                clientStream.flush();
                closeClientConnection(socket);
                if (ChatHistory.showVerbose) {
                    CryptoChat.hostChatHistBox.append(CoreUtils.boldTextHTML(systemName), "Banned: " + ip
                            + " tried to connect and failed.");
                }
                return;
            }

            // Message the client that he is kicked.
            clientStream.println("you've been kicked! you have " + (tries - probationCount)
                    + " more chance\\s.");
            clientStream.flush();
            closeClientConnection(socket);
            if (ChatHistory.showVerbose) {
                CryptoChat.hostChatHistBox.append(CoreUtils.boldTextHTML(systemName), "Kicked: " + ip
                        + " tried to connect and failed.");
            }
            return;
        }

        // Since we passed the tests start the connection.
        curClient.start();

        // Remove from probation, add to the list of users & notify members.
        removeFromProbation(ip);
        addToUsersList(curClient);
        String joinMsg = ip + " joined the server.";
        CryptoChat.hostChatHistBox.append(CoreUtils.boldTextHTML(adminName), joinMsg);
        messageAllMembers(CoreUtils.boldTextHTML(adminName), joinMsg);
    }

    private boolean isClientAlreadyConnected(String ip) {
        synchronized (usersList) {
            for (Client curClient : usersList) {
                if (curClient.ip.equals(ip)) {
                    return true;
                }
            }
            return false;
        }
    }

    private void closeClientConnection(Socket socket) {
        CoreUtils.closeQuietly(socket);
    }

    public boolean addToUsersList(Client ip) {
        synchronized (usersList) {
            return usersList.add(ip);
        }
    }

    public boolean addToProbation(String ip) {
        synchronized (probationUsersList) {
            return probationUsersList.add(ip);
        }
    }

    public boolean addToBanned(String ip) {
        synchronized (bannedUsersList) {
            return bannedUsersList.add(ip);
        }
    }

    /**
     *
     * Removes the given client from the chat, and if needed send a kick\ban
     * message to that user.
     *
     * @param client The client that we want to remove from the server.
     * @param mode   The mode to remove the user, 0-custom, 1-kick and add to
     *               probation, 2-ban.
     */
    public boolean removeFromUsersList(Client client, int mode) {
        // TODO change to add kick method and custom msg.
        boolean result;
        synchronized (usersList) {
            result = usersList.remove(client);
        }
        if (mode == 0) {
            // just kick as a warning.
        } else if (mode == 1) {
            // Add to probation list.
            addToProbation(client.ip);
            client.sendEncMsgToClient(CoreUtils.boldTextHTML(adminName),
                    CoreUtils.boldTextHTML("You got kicked by the admin, and added to the probation list."));
            messageAllMembers(CoreUtils.boldTextHTML(adminName),
                    CoreUtils.boldTextHTML(client.ip + " got kicked and is on probation!"));
        } else if (mode == 2) {
            // Add to banned list.
            addToBanned(client.ip);
            client.sendEncMsgToClient(CoreUtils.boldTextHTML(adminName),
                    CoreUtils.boldTextHTML("You got banned by the admin."));
            messageAllMembers(CoreUtils.boldTextHTML(adminName),
                    CoreUtils.boldTextHTML(client.ip + " got banned from the CryptoServer."));
        }
        client.closeClient();
        return result;
    }

    public void removeFromProbation(String ip) {
        removeAllOccurrences(probationUsersList, ip);
    }

    public void removeFromBannedList(String ip) {
        removeAllOccurrences(bannedUsersList, ip);
    }

    int appearancesInProbation(String ip) {
        return countOccurrences(probationUsersList, ip);
    }

    int appearancesInBanned(String ip) {
        return countOccurrences(bannedUsersList, ip);
    }

    private boolean isClientBanned(String ip) {
        boolean isBanned = appearancesInBanned(ip) > 0;
        if (CryptoChat.isTesting && isBanned) {
            System.out.println(ip + ": should have been banned.");
            return false;
        }
        return isBanned;
    }

    /**
     * Send a Massage to all connected users.
     *
     * @param msg The plain massage to be encrypted and sent.
     */
    public void messageAllMembers(String user, String msg) {
        // Send the message to all connected users.
        synchronized (usersList) {
            for (Client client : usersList) {
                // TODO need to NOT send the msg to the original sender.
                client.sendEncMsgToClient(user, msg);
            }
        }
    }

    public String getAdminName() {
        return adminName;
    }

    public void setAdminName(String name) {
        adminName = name;
    }

    public void closeServer() {
        run = false;
        CoreUtils.closeQuietly(serverSocket);
        synchronized (usersList) {
            usersList.clear();
        }
        synchronized (probationUsersList) {
            probationUsersList.clear();
        }
        synchronized (bannedUsersList) {
            bannedUsersList.clear();
        }
    }

    public class Client extends Thread {
        /**
         * This inner-class handles the CryptoChat connecting clients.
         * <p>
         * Happy cow says: "Muuuuuuu.."
         *
         * @author Ben Sabah.
         */

        private String ip;
        private Socket socket;
        private PrintStream toClient;
        private BufferedReader fromClient;
        private String userName;
        private int salt = START_SALT;

        public Client(Socket socket) throws IOException {
            ip = socket.getInetAddress().getHostAddress();
            userName = ip;
            this.socket = socket;
            fromClient = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            toClient = new PrintStream(socket.getOutputStream());
        }

        public void run() {
            // Use the try-catch to know when the client closed the connection.
            try {
                // Ask for user-name.
                String[] userMsg = readDecMsgFromClient();
                if (userMsg == null) {
                    return;
                }
                userName = userMsg[1];

                // Greet the new client.
                int userCount = usersList.size();
                String verb = (userCount == 1) ? "is" : "are";
                String noun = (userCount == 1) ? "user" : "users";
                String greeting = String.format(GREETING_FORMAT, userName, verb, userCount, noun);
                sendEncMsgToClient(CoreUtils.boldTextHTML(adminName), greeting);

                // Send the unique salt.
                salt = rnd.nextInt(Integer.MAX_VALUE);
                sendEncMsgToClient(adminName, String.valueOf(salt));

                // Read messages from the client.
                String[] incoming;
                while ((incoming = readDecMsgFromClient()) != null) {
                    CryptoChat.hostChatHistBox.append(incoming[0], incoming[1]);
                    messageAllMembers(incoming[0], incoming[1]);
                }
            } catch (Exception e) {
            } finally {
                closeClient();
            }
        }

        /**
         * Waits for and reads a message from the client, verifying its
         * timestamp and salt.
         * <p>
         * Thanks to Niki (rudi) for the muse.
         *
         * @return a two-element array containing {@code [user, message]}, or
         * {@code null} if validation failed or the stream closed.
         * @throws IOException if reading from the client stream fails.
         */
        public String[] readDecMsgFromClient() throws IOException {
            return CoreUtils.decodeMessage(fromClient.readLine(), salt, ACCEPTABLE_TIME, Feistel.key,
                    CryptoChat.isTesting);
        }

        /**
         * Prepends timestamp, username length, username, and user-specific salt
         * to the message, encrypts it (unless in testing mode), and sends it to
         * the client.
         * <p>
         * Thanks to Niki (rudi) for the muse.
         */
        public void sendEncMsgToClient(String user, String msg) {
            toClient.println(CoreUtils.encodeMessage(user, msg, salt, Feistel.key, CryptoChat.isTesting));
            toClient.flush();
        }

        private void closeClient() {
            if (CryptoChat.hostChatHistBox != null) {
                CryptoChat.hostChatHistBox.append(userName,
                        CoreUtils.boldTextHTML(userName + " has been disconnected from the server."));
            }
            removeFromUsersList(this, 0);
            CoreUtils.closeQuietly(fromClient, toClient, socket);
        }
    }
}
