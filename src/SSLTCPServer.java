import javax.net.ssl.*;
import java.io.*;
import java.net.SocketAddress;
import java.security.KeyStore;

public class SSLTCPServer {
    private final int port;
    private final String keystorePath;
    private final String password;

    public SSLTCPServer(int port, String keystorePath, String password) {
        this.port = port;
        this.keystorePath = keystorePath;
        this.password = password;
    }

    private SSLContext createSSLContext(String keystorePath, String password) throws Exception {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        try (FileInputStream fis = new FileInputStream(keystorePath)) {
            ks.load(fis, password.toCharArray());
        }

        KeyManagerFactory kmf = KeyManagerFactory.getInstance("SunX509");
        kmf.init(ks, password.toCharArray());

        SSLContext context = SSLContext.getInstance("TLS");
        // No TrustManager needed on the server side (unless requiring client certificates)
        context.init(kmf.getKeyManagers(), null, null);
        return context;
    }

    public void launch() throws Exception {
        SSLServerSocketFactory factory = createSSLContext(keystorePath, password).getServerSocketFactory();
        try (SSLServerSocket serverSocket = (SSLServerSocket) factory.createServerSocket(port)) {
            System.out.println("SSLTCPServer listening on port " + port + "...");

            while (true) {
                SSLSocket client = (SSLSocket) serverSocket.accept();
                new Thread(() -> handleClient(client)).start();
            }
        }
    }

    private void handleClient(SSLSocket client) {
        SocketAddress clientAddr = client.getRemoteSocketAddress();
        try (client;
             BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream()));
             PrintWriter out = new PrintWriter(client.getOutputStream(), true)) {

            client.startHandshake();
            SSLSession session = client.getSession();
            System.out.println("Client connected: " + clientAddr
                    + " | Protocol: " + session.getProtocol()
                    + " | Cipher: " + session.getCipherSuite());

            String line;
            while ((line = in.readLine()) != null) {
                System.out.println("Received from " + clientAddr + ": " + line);
                out.println(clientAddr + " > " + line);
            }
        } catch (Exception e) {
            System.err.println("Connection error with " + clientAddr + ": " + e.getMessage());
        } finally {
            System.out.println("Client disconnected: " + clientAddr);
        }
    }

    public static void main(String[] args) throws Exception {
        int port = (args.length > 0) ? Integer.parseInt(args[0]) : 8443;
        String keystore = (args.length > 1) ? args[1] : "server.p12";
        String password = (args.length > 2) ? args[2] : "password123";

        new SSLTCPServer(port, keystore, password).launch();
    }
}
