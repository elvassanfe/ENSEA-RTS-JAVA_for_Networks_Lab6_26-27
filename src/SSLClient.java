import javax.net.ssl.*;
import java.io.*;
import java.security.cert.X509Certificate;
import java.util.Scanner;

public class SSLClient {
    private final String host;
    private final int port;
    private final boolean trustAll;

    public SSLClient(String host, int port, boolean trustAll) {
        this.host = host;
        this.port = port;
        this.trustAll = trustAll;
    }

    private SSLSocketFactory getSocketFactory() throws Exception {
        if (!trustAll) {
            // Production mode: validates certificate against the JVM trust store
            return (SSLSocketFactory) SSLSocketFactory.getDefault();
        }

        // Testing mode: accepts any certificate (NEVER use in production)
        TrustManager[] trustAllManagers = new TrustManager[]{
                new X509TrustManager() {
                    @Override
                    public void checkClientTrusted(X509Certificate[] c, String t) {}

                    @Override
                    public void checkServerTrusted(X509Certificate[] c, String t) {}

                    @Override
                    public X509Certificate[] getAcceptedIssuers() {
                        return new X509Certificate[0];
                    }
                }
        };

        SSLContext context = SSLContext.getInstance("TLS");
        context.init(null, trustAllManagers, null);
        return context.getSocketFactory();
    }

    public void start() throws Exception {
        SSLSocketFactory f = getSocketFactory();
        try (SSLSocket socket = (SSLSocket) f.createSocket(host, port);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             Scanner scanner = new Scanner(System.in)) {

            socket.startHandshake();
            System.out.println("Connected to " + host + ":" + port
                    + " | Protocol: " + socket.getSession().getProtocol());
            System.out.println("Type a message and press Enter:");

            while (scanner.hasNextLine()) {
                String line = scanner.nextLine();
                out.println(line);
                String echoed = in.readLine();
                if (echoed == null) break;
                System.out.println("Echo: " + echoed);
            }
        }
    }

    public static void main(String[] args) throws Exception {
        String host = (args.length > 0) ? args[0] : "localhost";
        int port = (args.length > 1) ? Integer.parseInt(args[1]) : 8443;
        boolean trustAll = (args.length > 2) && Boolean.parseBoolean(args[2]);

        new SSLClient(host, port, trustAll).start();
    }
}