package fr.denis.loupgarou;

import android.content.res.AssetManager;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URLDecoder;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Mini serveur HTTP local (127.0.0.1 uniquement) qui sert les fichiers du jeu
 * depuis assets/www/. Remplace server.js : aucune installation de Node requise.
 * Supporte les requetes Range (necessaire pour la lecture/seek audio des mp3).
 */
public class LocalServer {
    private final AssetManager assets;
    private ServerSocket serverSocket;
    private final ExecutorService pool = Executors.newFixedThreadPool(6);
    private volatile boolean running = false;
    public int port = 0;

    public LocalServer(AssetManager assets) {
        this.assets = assets;
    }

    public void start() throws IOException {
        serverSocket = new ServerSocket(0, 16, InetAddress.getByName("127.0.0.1"));
        port = serverSocket.getLocalPort();
        running = true;
        Thread t = new Thread(() -> {
            while (running) {
                try {
                    final Socket s = serverSocket.accept();
                    pool.execute(() -> handle(s));
                } catch (IOException e) {
                    if (running) e.printStackTrace();
                }
            }
        }, "LocalServer");
        t.setDaemon(true);
        t.start();
    }

    public void stop() {
        running = false;
        try { if (serverSocket != null) serverSocket.close(); } catch (IOException ignored) {}
        pool.shutdownNow();
    }

    private void handle(Socket s) {
        try {
            s.setSoTimeout(15000);
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), "UTF-8"));
            String requestLine = in.readLine();
            if (requestLine == null) { s.close(); return; }
            String[] parts = requestLine.split(" ");
            if (parts.length < 2) { s.close(); return; }
            String path = parts[1];

            // En-tetes : on ne garde que Range
            long rangeStart = -1, rangeEnd = -1;
            String line;
            while ((line = in.readLine()) != null && !line.isEmpty()) {
                String lower = line.toLowerCase();
                if (lower.startsWith("range:") && lower.contains("bytes=")) {
                    try {
                        String spec = lower.substring(lower.indexOf("bytes=") + 6).trim();
                        String[] se = spec.split("-", 2);
                        if (!se[0].isEmpty()) rangeStart = Long.parseLong(se[0]);
                        if (se.length > 1 && !se[1].isEmpty()) rangeEnd = Long.parseLong(se[1]);
                    } catch (Exception ignored) {}
                }
            }

            int q = path.indexOf('?');
            if (q >= 0) path = path.substring(0, q);
            try { path = URLDecoder.decode(path, "UTF-8"); } catch (Exception ignored) {}
            if (path.startsWith("/")) path = path.substring(1);
            if (path.isEmpty()) path = "index.html";
            if (path.endsWith("/")) path = path + "index.html";
            if (path.contains("..")) { respond404(s); return; }

            byte[] data = readAsset("www/" + path);
            if (data == null) { respond404(s); return; }

            String mime = mimeFor(path);
            OutputStream out = s.getOutputStream();

            if (rangeStart >= 0) {
                if (rangeEnd < 0 || rangeEnd >= data.length) rangeEnd = data.length - 1;
                if (rangeStart > rangeEnd || rangeStart >= data.length) {
                    out.write(("HTTP/1.1 416 Range Not Satisfiable\r\nContent-Range: bytes */" + data.length + "\r\nConnection: close\r\n\r\n").getBytes("UTF-8"));
                } else {
                    int len = (int) (rangeEnd - rangeStart + 1);
                    String head = "HTTP/1.1 206 Partial Content\r\n"
                        + "Content-Type: " + mime + "\r\n"
                        + "Content-Length: " + len + "\r\n"
                        + "Content-Range: bytes " + rangeStart + "-" + rangeEnd + "/" + data.length + "\r\n"
                        + "Accept-Ranges: bytes\r\nConnection: close\r\n\r\n";
                    out.write(head.getBytes("UTF-8"));
                    out.write(data, (int) rangeStart, len);
                }
            } else {
                String head = "HTTP/1.1 200 OK\r\n"
                    + "Content-Type: " + mime + "\r\n"
                    + "Content-Length: " + data.length + "\r\n"
                    + "Accept-Ranges: bytes\r\n"
                    + "Cache-Control: no-cache\r\nConnection: close\r\n\r\n";
                out.write(head.getBytes("UTF-8"));
                out.write(data);
            }
            out.flush();
            s.close();
        } catch (Exception e) {
            try { s.close(); } catch (IOException ignored) {}
        }
    }

    private void respond404(Socket s) throws IOException {
        OutputStream out = s.getOutputStream();
        byte[] body = "404".getBytes("UTF-8");
        out.write(("HTTP/1.1 404 Not Found\r\nContent-Type: text/plain\r\nContent-Length: " + body.length + "\r\nConnection: close\r\n\r\n").getBytes("UTF-8"));
        out.write(body);
        out.flush();
        s.close();
    }

    private byte[] readAsset(String name) {
        try (InputStream is = assets.open(name)) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream(Math.max(is.available(), 8192));
            byte[] buf = new byte[16384];
            int n;
            while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
            return bos.toByteArray();
        } catch (IOException e) {
            return null;
        }
    }

    private String mimeFor(String path) {
        String p = path.toLowerCase();
        if (p.endsWith(".html") || p.endsWith(".htm")) return "text/html; charset=utf-8";
        if (p.endsWith(".js")) return "application/javascript; charset=utf-8";
        if (p.endsWith(".css")) return "text/css; charset=utf-8";
        if (p.endsWith(".json")) return "application/json; charset=utf-8";
        if (p.endsWith(".png")) return "image/png";
        if (p.endsWith(".jpg") || p.endsWith(".jpeg")) return "image/jpeg";
        if (p.endsWith(".gif")) return "image/gif";
        if (p.endsWith(".svg")) return "image/svg+xml";
        if (p.endsWith(".webp")) return "image/webp";
        if (p.endsWith(".ico")) return "image/x-icon";
        if (p.endsWith(".mp3")) return "audio/mpeg";
        if (p.endsWith(".ogg")) return "audio/ogg";
        if (p.endsWith(".wav")) return "audio/wav";
        if (p.endsWith(".m4a")) return "audio/mp4";
        if (p.endsWith(".woff") || p.endsWith(".woff2")) return "font/woff2";
        if (p.endsWith(".ttf")) return "font/ttf";
        if (p.endsWith(".txt")) return "text/plain; charset=utf-8";
        return "application/octet-stream";
    }
}
