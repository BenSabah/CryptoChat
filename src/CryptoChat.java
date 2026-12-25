import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.io.IOException;
import java.net.URL;

/**
 * The class that runs and handles the CryptoChat window.
 * <p>
 * Happy cow says: "Muuuuuuu.."
 *
 * @author Ben Sabah.
 */

public class CryptoChat extends JFrame {
    // General fields.
    private static final long serialVersionUID = -4542806624866269957L;
    static JPanel panel = new JPanel();
    static boolean isTesting = false;
    static ChatHistory hostChatHistBox;
    static JList<String> hostUsersList;
    static ChatHistory joinChatHistBox;
    final String TESTING_IP = "localhost";
    final int TESTING_PORT = 9229;
    final String TESTING_KEY = "superman";
    final String TESTING_PHRASE = "simple";
    final String TESTING_USERNAME = "ME";
    Dimension startScreenSize = new Dimension(400, 220);
    String title = "CryptoChat";
    String[] expFileName = {"History_Report", "xlsx"};
    // START-screen hosting components.
    JToggleButton serverButton;
    JLabel hostPortLabelOpt;
    int hostPort;
    JTextField hostPortFieldOpt;
    JLabel hostKeyLabelOpt;
    String hostKey;
    JTextField hostKeyFieldOpt;
    JCheckBox hostPhraseBoxOpt;
    String hostPhrase = "This is the initial CryptoChat phrase";
    JTextField hostPhraseFieldOpt;
    JButton hostStartButtonOpt;
    // START-screen join components.
    JToggleButton joinButton;
    JLabel joinIPLabelOpt;
    String joinIp;
    JTextField joinIPFieldOpt;
    JLabel joinPortLabelOpt;
    int joinPort;
    JTextField joinPortFieldOpt;
    JLabel joinKeyLabelOpt;
    String joinKey;
    JTextField joinKeyFieldOpt;
    String joinUserName;
    JCheckBox joinPhraseBoxOpt;
    String joinPhrase = "This is the initial CryptoChat phrase";
    JTextField joinPhraseFieldOpt;
    JButton joinStartButtonOpt;
    // HOSTING-screen settings and components.
    Dimension hostScreenSize = new Dimension(700, 450);
    CryptoServer hostServer;
    JLabel hostChatLabel;
    boolean hostChatLTRAlignment = true;
    JButton hostChatAlignButton;
    JScrollPane hostChatHistBoxFrame;
    JTextField hostChatInputBox;
    JButton hostExportToFileButton;
    // JOIN-screen settings and components.
    Dimension joinScreenSize = new Dimension(426, 450);
    CryptoClient joinServer;
    JLabel joinChatLabel;
    boolean joinChatLTRAlignment = true;
    JButton joinChatAlignButton;
    JScrollPane joinChatHistBoxFrame;
    JTextField joinChatInputBox;

    public CryptoChat(String mode) {
        System.out.println(mode);
        // Set the IP to local-host if test
        if (mode.equals("-test")) {
            isTesting = true;
            joinIp = TESTING_IP;
            joinPort = TESTING_PORT;
            joinKey = TESTING_KEY;
            joinUserName = TESTING_USERNAME;
            joinPhrase = TESTING_PHRASE;

            hostPort = TESTING_PORT;
            hostKey = TESTING_KEY;
            hostPhrase = TESTING_PHRASE;
        }

        // Setup main screen style, location and behavior.
        try {
            GuiUtils.setWinSevenStyle();
        } catch (GuiUtils.GuiException e) {
            GuiUtils.PopUpMessages.errorMsg("can't display in Win7 style!");
        }
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(startScreenSize.width, startScreenSize.height);
        centerWindow();
        setResizable(false);
        setTitle(title);
        loadWindowIcon();

        // Configuring the different components.
        setupStartScreenHostParts();
        setupStartScreenJoinParts();
        setupHostScreen();
        setupJoinScreen();

        // Linking the components to the modes and set mode-visibility.
        setStartJoinOptComponents(false);
        setStartHostOptComponents(false);
        setStartComponents(true);
        setHostComponents(false);
        setJoinComponents(false);

        // Starting the window.
        panel = new JPanel();
        add(panel);
        setVisible(true);
    }

    private static void addKeyReleaseListener(JTextField field, Runnable onChange) {
        field.addKeyListener(new KeyAdapter() {
            public void keyReleased(KeyEvent e) {
                onChange.run();
            }
        });
    }

    private static int parsePortField(JTextField field, int fallback) {
        String input = field.getText();
        try {
            int port = Integer.parseInt(input);
            if (port > 65535) {
                field.setText("65535");
                return 65535;
            }
            if (port < 0) {
                field.setText("0");
                return 0;
            }
            return port;
        } catch (NumberFormatException e) {
            int end = 0;
            while (end < input.length() && input.charAt(end) >= '0' && input.charAt(end) <= '9') {
                end++;
            }
            String sanitized = input.substring(0, end);
            field.setText(sanitized);
            if (sanitized.isEmpty()) {
                return fallback;
            }
            try {
                int clamped = Math.min(Integer.parseInt(sanitized), 65535);
                field.setText(String.valueOf(clamped));
                return clamped;
            } catch (NumberFormatException overflow) {
                field.setText("65535");
                return 65535;
            }
        }
    }

    private static String clampKeyField(JTextField field) {
        String input = field.getText();
        if (input.length() > 8) {
            input = input.substring(0, 8);
            field.setText(input);
        }
        return input;
    }

    private static boolean toggleChatAlignment(boolean isLTR, JButton button, JScrollPane frame, ChatHistory history) {
        button.setText(isLTR ? "<html><b>RTL</b></html>" : "<html><b>LTR</b></html>");
        frame.setComponentOrientation(isLTR ? ComponentOrientation.RIGHT_TO_LEFT : ComponentOrientation.LEFT_TO_RIGHT);
        history.switchSides();
        return !isLTR;
    }

    private static void setVisible(boolean state, String tag, Component... components) {
        try {
            for (Component component : components) {
                component.setVisible(state);
            }
        } catch (Exception e) {
            System.out.println(tag + " - " + e.getClass());
        }
    }

    private void setupStartScreenHostParts() {
        // Setting the main HOST button.
        serverButton = new JToggleButton();
        serverButton.setText("<html><center><h1>HOST</h1><br><br>(a secure chat room)</center></html>");
        serverButton.setToolTipText("select this option to host a chat");
        serverButton.setLocation(10, 10);
        serverButton.setSize(185, 173);
        serverButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        serverButton.setBorder(new CompoundBorder(new LineBorder(Color.BLACK), new EmptyBorder(0, 0, 0, 0)));
        serverButton.addActionListener(event -> {
            boolean selected = serverButton.isSelected();
            joinButton.setVisible(!selected);
            setStartHostOptComponents(selected);
            setTitle(selected ? title + " - HOST a chat room" : title);
        });

        // Setting the HOST port label.
        hostPortLabelOpt = new JLabel("Server port:");
        hostPortLabelOpt.setLocation(202, 10);
        hostPortLabelOpt.setSize(60, 25);

        // Setting the HOST port field.
        hostPortFieldOpt = new JTextField(String.valueOf(hostPort));
        hostPortFieldOpt.setLocation(270, 10);
        hostPortFieldOpt.setSize(115, 25);
        hostPortFieldOpt.setHorizontalAlignment(JLabel.CENTER);
        addKeyReleaseListener(hostPortFieldOpt, () -> hostPort = parsePortField(hostPortFieldOpt, hostPort));

        // Setting the HOST key label.
        hostKeyLabelOpt = new JLabel("8-letter key:");
        hostKeyLabelOpt.setLocation(202, 40);
        hostKeyLabelOpt.setSize(60, 25);

        // Setting the HOST key field.
        hostKeyFieldOpt = new JTextField(hostKey);
        hostKeyFieldOpt.setLocation(270, 40);
        hostKeyFieldOpt.setSize(115, 25);
        hostKeyFieldOpt.setHorizontalAlignment(JLabel.CENTER);
        addKeyReleaseListener(hostKeyFieldOpt, () -> hostKey = clampKeyField(hostKeyFieldOpt));

        // Setting the HOST Phrase label.
        hostPhraseBoxOpt = new JCheckBox("change default phrase:");
        hostPhraseBoxOpt.setToolTipText("change the session phrase for extra security");
        hostPhraseBoxOpt.setLocation(198, 100);
        hostPhraseBoxOpt.setSize(180, 17);
        hostPhraseBoxOpt.setCursor(new Cursor(Cursor.HAND_CURSOR));
        hostPhraseBoxOpt.addActionListener(e -> hostPhraseFieldOpt.setEnabled(hostPhraseBoxOpt.isSelected()));

        // Setting the HOST Phrase field.
        hostPhraseFieldOpt = new JTextField(hostPhrase);
        hostPhraseFieldOpt.setLocation(202, 120);
        hostPhraseFieldOpt.setSize(182, 25);
        hostPhraseFieldOpt.setEnabled(false);
        hostPhraseFieldOpt.setHorizontalAlignment(JLabel.CENTER);
        addKeyReleaseListener(hostPhraseFieldOpt, () -> hostPhrase = hostPhraseFieldOpt.getText());

        // Setting the HOST start button.
        hostStartButtonOpt = new JButton("<html><center><h1>Start!</h1></center></html>");
        hostStartButtonOpt.setLocation(200, 150);
        hostStartButtonOpt.setSize(185, 33);
        hostStartButtonOpt.setCursor(new Cursor(Cursor.HAND_CURSOR));
        hostStartButtonOpt.addActionListener(event -> {
            try {
                if (isTesting) {
                    System.out.println("running test server.");
                }
                hostServer = new CryptoServer(hostPort, hostKey, hostPhrase);
                hostServer.start();
                setStartHostOptComponents(false);
                setStartComponents(false);
                setWinSizeTo(hostScreenSize);
                setHostComponents(true);
            } catch (IOException e) {
                GuiUtils.PopUpMessages.errorMsg("Port " + hostPort
                        + " is already used!\nplease try using another port number.");
                hostPortFieldOpt.requestFocus();
            }
        });

        // add the HOST and its option components to the window.
        add(serverButton);
        add(hostPortLabelOpt);
        add(hostPortFieldOpt);
        add(hostKeyLabelOpt);
        add(hostKeyFieldOpt);
        add(hostPhraseBoxOpt);
        add(hostPhraseFieldOpt);
        add(hostStartButtonOpt);
    }

    private void setupStartScreenJoinParts() {
        // Setting the main JOIN button.
        joinButton = new JToggleButton();
        joinButton.setText("<html><center><h1>JOIN</h1><br><br>(a secure chat room)</center></html>");
        joinButton.setToolTipText("select this option to join a chat");
        joinButton.setLocation(203, 10);
        joinButton.setSize(180, 173);
        joinButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        joinButton.setBorder(new CompoundBorder(new LineBorder(Color.BLACK), new EmptyBorder(0, 0, 0, 0)));
        joinButton.addActionListener(event -> {
            boolean selected = joinButton.isSelected();
            serverButton.setVisible(!selected);
            setStartJoinOptComponents(selected);
            setTitle(selected ? title + " - JOIN a chat room" : title);
        });

        // Setting the JOIN ip label.
        joinIPLabelOpt = new JLabel("Server ip:");
        joinIPLabelOpt.setLocation(10, 10);
        joinIPLabelOpt.setSize(70, 25);

        // Setting the JOIN ip field.
        joinIPFieldOpt = new JTextField(joinIp);
        joinIPFieldOpt.setLocation(80, 10);
        joinIPFieldOpt.setSize(115, 25);
        joinIPFieldOpt.setHorizontalAlignment(JLabel.CENTER);
        addKeyReleaseListener(joinIPFieldOpt, () -> joinIp = joinIPFieldOpt.getText());

        // Setting the JOIN port label.
        joinPortLabelOpt = new JLabel("Server port:");
        joinPortLabelOpt.setLocation(10, 40);
        joinPortLabelOpt.setSize(70, 25);

        // Setting the JOIN port field.
        joinPortFieldOpt = new JTextField(String.valueOf(joinPort));
        joinPortFieldOpt.setLocation(80, 40);
        joinPortFieldOpt.setSize(115, 25);
        joinPortFieldOpt.setHorizontalAlignment(JLabel.CENTER);
        addKeyReleaseListener(joinPortFieldOpt, () -> joinPort = parsePortField(joinPortFieldOpt, joinPort));

        // Setting the JOIN key label.
        joinKeyLabelOpt = new JLabel("8-letter key:");
        joinKeyLabelOpt.setLocation(10, 70);
        joinKeyLabelOpt.setSize(70, 25);

        // Setting the JOIN key field.
        joinKeyFieldOpt = new JTextField(joinKey);
        joinKeyFieldOpt.setLocation(80, 70);
        joinKeyFieldOpt.setSize(115, 25);
        joinKeyFieldOpt.setHorizontalAlignment(JLabel.CENTER);
        addKeyReleaseListener(joinKeyFieldOpt, () -> joinKey = clampKeyField(joinKeyFieldOpt));

        // Setting the JOIN Phrase label.
        joinPhraseBoxOpt = new JCheckBox("change default phrase:");
        joinPhraseBoxOpt.setToolTipText("change the session phrase for extra security");
        joinPhraseBoxOpt.setLocation(6, 100);
        joinPhraseBoxOpt.setSize(180, 17);
        joinPhraseBoxOpt.setCursor(new Cursor(Cursor.HAND_CURSOR));
        joinPhraseBoxOpt.addActionListener(e -> joinPhraseFieldOpt.setEnabled(joinPhraseBoxOpt.isSelected()));

        // Setting the JOIN Phrase field.
        joinPhraseFieldOpt = new JTextField(joinPhrase);
        joinPhraseFieldOpt.setLocation(10, 120);
        joinPhraseFieldOpt.setSize(183, 25);
        joinPhraseFieldOpt.setEnabled(false);
        joinPhraseFieldOpt.setHorizontalAlignment(JLabel.CENTER);
        addKeyReleaseListener(joinPhraseFieldOpt, () -> joinPhrase = joinPhraseFieldOpt.getText());

        // Setting the JOIN start button.
        joinStartButtonOpt = new JButton("<html><center><h1>Join!</h1></center></html>");
        joinStartButtonOpt.setLocation(10, 150);
        joinStartButtonOpt.setSize(185, 33);
        joinStartButtonOpt.setCursor(new Cursor(Cursor.HAND_CURSOR));
        joinStartButtonOpt.addActionListener(event -> {
            try {
                if (isTesting) {
                    System.out.println("joinning test server.");
                }
                joinServer = new CryptoClient(joinIp, joinPort, joinKey, joinPhrase, joinUserName);
                joinServer.start();
                setStartJoinOptComponents(false);
                setStartComponents(false);
                setWinSizeTo(joinScreenSize);
                setJoinComponents(true);
            } catch (IOException e) {
                GuiUtils.PopUpMessages.errorMsg(e.getMessage());
            }
        });

        // add the JOIN and its option components to the window.
        add(joinButton);
        add(joinIPLabelOpt);
        add(joinIPFieldOpt);
        add(joinPortLabelOpt);
        add(joinPortFieldOpt);
        add(joinKeyLabelOpt);
        add(joinKeyFieldOpt);
        add(joinPhraseBoxOpt);
        add(joinPhraseFieldOpt);
        add(joinStartButtonOpt);
    }

    private void setupHostScreen() {
        // Setup the chat title.
        hostChatLabel = new JLabel("Chat:");
        hostChatLabel.setLocation(10, 1);
        hostChatLabel.setSize(100, 25);

        // Setup the chat alignment button.
        hostChatAlignButton = new JButton("<html><b>LTR</b></html>");
        hostChatAlignButton.setLocation(380, 6);
        hostChatAlignButton.setSize(30, 15);
        hostChatAlignButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        hostChatAlignButton.setBorder(new CompoundBorder(null, new EmptyBorder(0, 0, 0, 0)));
        hostChatAlignButton.addActionListener(e ->
                hostChatLTRAlignment = toggleChatAlignment(hostChatLTRAlignment, hostChatAlignButton,
                        hostChatHistBoxFrame, hostChatHistBox));

        // Setup the chat history window.
        hostChatHistBox = new ChatHistory();
        hostChatHistBoxFrame = new JScrollPane(hostChatHistBox, JScrollPane.VERTICAL_SCROLLBAR_ALWAYS,
                JScrollPane.HORIZONTAL_SCROLLBAR_ALWAYS);
        hostChatHistBoxFrame.setSize(400, 365);
        hostChatHistBoxFrame.setLocation(10, 23);

        // Setup the user input field.
        hostChatInputBox = new JTextField();
        hostChatInputBox.setLocation(10, 390);
        hostChatInputBox.setSize(400, 25);
        hostChatInputBox.setFont(new Font(hostChatInputBox.getFont().getFontName(), hostChatInputBox.getFont()
                .getStyle(), 12));
        hostChatInputBox.addActionListener(e -> {
            String msg = hostChatInputBox.getText();
            if (!msg.trim().isEmpty()) {
                hostServer.messageAllMembers(hostServer.getAdminName(), msg);
                hostChatHistBox.append(CoreUtils.boldTextHTML(hostServer.getAdminName()), msg);
                hostChatInputBox.setText("");
            }
        });

        // Setup the window that display the connected users.
        hostUsersList = new JList<String>();
        hostUsersList.setLocation(420, 10);
        hostUsersList.setSize(120, 100);
        // TODO FIX THIS !!!

        hostExportToFileButton = new JButton("export history");
        hostExportToFileButton.setLocation(420, 120);
        hostExportToFileButton.setSize(120, 25);
        hostExportToFileButton.setFont(new Font(hostExportToFileButton.getFont().getFontName(), hostExportToFileButton
                .getFont().getStyle(), 12));
        hostExportToFileButton.addActionListener(e -> {
            String expRes = hostChatHistBox.exportToFile(GuiUtils.folderSelector(), expFileName[0],
                    expFileName[1]);
            int msgType = expRes.startsWith("Export successful")
                    ? GuiUtils.PopUpMessages.SUCCESS
                    : GuiUtils.PopUpMessages.ERROR;
            GuiUtils.PopUpMessages.rawMsg(expRes, "Export result:", msgType);
        });

        // Add all the HOST-window components to the window.
        add(hostChatHistBoxFrame);
        add(hostChatAlignButton);
        add(hostChatLabel);
        add(hostChatInputBox);
        add(hostUsersList);
        add(hostExportToFileButton);
    }

    private void setupJoinScreen() {
        // Setup the chat title.
        joinChatLabel = new JLabel("Chat:");
        joinChatLabel.setLocation(10, 1);
        joinChatLabel.setSize(100, 25);

        // Setup the chat alignment button.
        joinChatAlignButton = new JButton("<html><b>LTR</b></html>");
        joinChatAlignButton.setLocation(380, 6);
        joinChatAlignButton.setSize(30, 15);
        joinChatAlignButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        joinChatAlignButton.setBorder(new CompoundBorder(null, new EmptyBorder(0, 0, 0, 0)));
        joinChatAlignButton.addActionListener(e ->
                joinChatLTRAlignment = toggleChatAlignment(joinChatLTRAlignment, joinChatAlignButton,
                        joinChatHistBoxFrame, joinChatHistBox));

        // Setup the chat history window.
        joinChatHistBox = new ChatHistory();
        joinChatHistBoxFrame = new JScrollPane(joinChatHistBox, JScrollPane.VERTICAL_SCROLLBAR_ALWAYS,
                JScrollPane.HORIZONTAL_SCROLLBAR_ALWAYS);
        joinChatHistBoxFrame.setSize(400, 365);
        joinChatHistBoxFrame.setLocation(10, 23);

        // Setup the user input field.
        joinChatInputBox = new JTextField();
        joinChatInputBox.setLocation(10, 390);
        joinChatInputBox.setSize(400, 25);
        joinChatInputBox.setFont(new Font(joinChatInputBox.getFont().getFontName(), joinChatInputBox.getFont()
                .getStyle(), 12));
        joinChatInputBox.addActionListener(e -> {
            String msg = joinChatInputBox.getText();
            if (!msg.trim().isEmpty()) {
                joinServer.sendEncMsgToServer(joinUserName, msg);
                joinChatHistBox.append(joinUserName, msg);
                joinChatInputBox.setText("");
            }
        });

        // Add all the HOST-window components to the window.
        add(joinChatLabel);
        add(joinChatAlignButton);
        add(joinChatHistBoxFrame);
        add(joinChatInputBox);
    }

    private void setStartComponents(boolean state) {
        setVisible(state, "A", serverButton, joinButton);
    }

    private void setStartHostOptComponents(boolean state) {
        setVisible(state, "B", hostPortLabelOpt, hostPortFieldOpt, hostKeyLabelOpt, hostKeyFieldOpt,
                hostPhraseBoxOpt, hostPhraseFieldOpt, hostStartButtonOpt);
    }

    private void setStartJoinOptComponents(boolean state) {
        setVisible(state, "C", joinIPLabelOpt, joinIPFieldOpt, joinPortLabelOpt, joinPortFieldOpt,
                joinKeyLabelOpt, joinKeyFieldOpt, joinPhraseBoxOpt, joinPhraseFieldOpt, joinStartButtonOpt);
    }

    private void setHostComponents(boolean state) {
        setVisible(state, "D", hostChatLabel, hostChatAlignButton, hostChatHistBoxFrame, hostChatHistBox,
                hostChatInputBox, hostUsersList, hostExportToFileButton);
    }

    private void setJoinComponents(boolean state) {
        setVisible(state, "E", joinChatAlignButton, joinChatLabel, joinChatHistBoxFrame, joinChatInputBox);
    }

    private void loadWindowIcon() {
        URL iconUrl = CryptoChat.class.getResource("/Assets/logo.png");
        if (iconUrl != null) {
            setIconImage(new ImageIcon(iconUrl).getImage());
            return;
        }
        File iconFile = new File("Assets/logo.png");
        if (iconFile.isFile()) {
            setIconImage(new ImageIcon(iconFile.getPath()).getImage());
        }
    }

    private void centerWindow() {
        setLocation((GuiUtils.getScreenWidth() - getWidth()) / 2, (GuiUtils.getsScreenHeight() - getHeight()) / 2);
    }

    private void setWinSizeTo(Dimension dim) {
        if (!isTesting && (GuiUtils.getScreenWidth() <= dim.width || GuiUtils.getsScreenHeight() <= dim.height)) {
            return;
        }
        setSize(dim);
        centerWindow();
    }
}
