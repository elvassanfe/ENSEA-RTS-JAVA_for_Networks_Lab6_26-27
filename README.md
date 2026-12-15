# Java for Networks — TP 6: Secure Communication with SSL/TLS

Implementation of a multithreaded TLS echo server and client in Java using JSSE (`SSLContext`, `SSLServerSocket`, and `SSLSocket`), PKCS#12 keystores, and X.509 certificates, along with an optional multi-client TLS chat room.

## Project Structure

```text
├── src/
│   ├── SSLTCPServer.java   # Multithreaded TLS echo server
│   ├── SSLClient.java      # TLS client (supports testing and production validation modes)
│   └── SSLChatServer.java  # (Optional) Multithreaded TLS broadcast chat server
├── .gitignore              # Excludes build outputs, IDE files, and private keystores
└── README.md
```

> **Note:** Private keystores (`*.p12`) and exported certificates (`*.crt`) are ignored by Git and must be generated locally before running the server or client.

## Prerequisites

- **Java Development Kit (JDK 17+)** with `keytool`
- **OpenSSL** (optional, for command-line handshake testing)
- **Wireshark** or **tcpdump** (optional, for packet capture verification)

## Setup & Usage

### 1. Generate a Self-Signed Server Certificate
From the project root directory, generate a 2048-bit RSA key pair and self-signed X.509 certificate (`CN=localhost`) inside a PKCS#12 keystore:

```bash
keytool -genkeypair -alias myserver -keyalg RSA -keysize 2048 -validity 365 \
  -storetype PKCS12 -keystore server.p12 -storepass password123 \
  -dname "CN=localhost, OU=ENSEA, O=ENSEA, L=Cergy, ST=Pontoise, C=FR"
```

Inspect the certificate contents:

```bash
keytool -list -v -keystore server.p12 -storepass password123
```

### 2. Start the TLS Echo Server
Compile and run `SSLTCPServer` (defaults to port `8443`, `server.p12`, and password `password123`):

```bash
javac -d out src/*.java
java -cp out SSLTCPServer 8443 server.p12 password123
```

*(Optional)* Test the server handshake and echo directly with OpenSSL:

```bash
openssl s_client -connect localhost:8443
```

### 3. Run the TLS Client

#### Testing Mode (`trustAll = true`)
Bypasses certificate chain validation to accept self-signed certificates during development:

```bash
java -cp out SSLClient localhost 8443 true
```

#### Production Mode (`trustAll = false`)
Validates the server certificate against a trusted certificate store. First export the server's public certificate and import it into `truststore.p12`:

```bash
keytool -exportcert -alias myserver -keystore server.p12 -storepass password123 -rfc -file server.crt
keytool -importcert -noprompt -alias myserver -file server.crt \
  -storetype PKCS12 -keystore truststore.p12 -storepass trustpass
```

Run the client with the trust store configured via JVM properties:

```bash
java -Djavax.net.ssl.trustStore=truststore.p12 \
  -Djavax.net.ssl.trustStorePassword=trustpass \
  -cp out SSLClient localhost 8443
```

### 4. (Optional) Run the Secure Chat Server
Start `SSLChatServer` on port `8443` and connect multiple `SSLClient` instances to broadcast messages across all connected clients over TLS:

```bash
java -cp out SSLChatServer
```

## Security Concepts Verified

- **Keystore vs. Trust Store:** `server.p12` holds the server's private key and public certificate to prove its identity during the handshake, whereas `truststore.p12` holds only trusted public certificates used by the client to verify the server.
- **Traffic Confidentiality:** Packet captures on the loopback interface (`tcp port 8443`) confirm that payloads are encrypted as **TLS Application Data**, leaving only network metadata (IP addresses, ports, packet sizes, and timing) visible to passive observers.
