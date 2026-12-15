import javax.net.ssl.*;
import java.io.*;
import java.net.SocketAddress;
import java.security.KeyStore;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class SSLChatServer {
    private final int port;
    private final String keystorePath;
    private final String password;
    private final List<PrintWriter> clients = new CopyOnWriteArrayList<>();

    public SSLChatServer(int port, String keystorePath, String password) {
        this.port = port;
        this.keystorePath = keystorePath;
        this.password = password;
    }

    private SSLContext createSSLContext() throws Exception {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        try (FileInputStream fis = new FileInputStream(keystorePath)) {
            ks.load(fis, password.toCharArray());
        }
        KeyManagerFactory kmf = KeyManagerFactory.getInstance("SunX509");
        kmf.init(ks, password.toCharArray());

        SSLContext context = SSLContext.getInstance("TLS");
        context.init(kmf.getKeyManagers(), null, null);
        return context;
    }

    public void launch() throws Exception {
        SSLServerSocketFactory f = createSSLContext().getServerSocketFactory();
        try (SSLServerSocket serverSocket = (SSLServerSocket) f.createServerSocket(port)) {
            System.out.println("SSLChatServer listening on port " + port + "...");
            while (true) {
                SSLSocket client = (SSLSocket) serverSocket.accept();
                new Thread(() -> handleClient(client)).start();
            }
        }
    }

    private void handleClient(SSLSocket client) {
        SocketAddress addr = client.getRemoteSocketAddress();
        PrintWriter out = null;
        try (client;
             BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream()))) {

            out = new PrintWriter(client.getOutputStream(), true);
            clients.add(out);
            broadcast(addr + " joined the chat.", out);

            String line;
            while ((line = in.readLine()) != null) {
                broadcast("[" + addr + "]: " + line, out);
            }
        } catch (Exception e) {
            System.err.println("Client error (" + addr + "): " + e.getMessage());
        } finally {
            if (out != null) {
                clients.remove(out);
                broadcast(addr + " left the chat.", out);
            }
        }
    }

    private void broadcast(String message, PrintWriter sender) {
        for (PrintWriter writer : clients) {
            if (writer != sender) {
                writer.println(message);
            }
        }
    }

    public static void main(String[] args) throws Exception {
        new SSLChatServer(8443, "server.p12", "password123").launch();
    }
}
