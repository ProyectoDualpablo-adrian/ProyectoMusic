package com.gestureplayer;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;

import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executors;

public class Main {

    // ------------------------------------------------------------------ //
    //  Historial en memoria (thread-safe)
    // ------------------------------------------------------------------ //
    static final List<String> historial =
            Collections.synchronizedList(new ArrayList<>());

    static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // Directorio donde están los estáticos (se puede sobreescribir con
    // la variable de entorno STATIC_DIR o el primer argumento)
    static String staticDir = "static";

    public static void main(String[] args) throws IOException {

        // Permitir indicar el directorio estático por argumento
        if (args.length > 0) staticDir = args[0];

        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        // ---- Rutas ---------------------------------------------------- //
        server.createContext("/",          new StaticHandler());
        server.createContext("/api/evento",  new EventoHandler());
        server.createContext("/api/historial", new HistorialHandler());

        // Pool de threads para manejar concurrencia
        server.setExecutor(Executors.newFixedThreadPool(4));
        server.start();

        System.out.println("╔══════════════════════════════════════════╗");
        System.out.println("║  🎵 GesturePlayer · Java HttpServer      ║");
        System.out.println("║  Escuchando en http://localhost:8080      ║");
        System.out.println("╚══════════════════════════════════════════╝");
    }

    // ==================================================================== //
    //  Handler: ficheros estáticos (index.html, styles.css, *.mp3 …)
    // ==================================================================== //
    static class StaticHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            String path = ex.getRequestURI().getPath();
            if (path.equals("/")) path = "/index.html";

            // Buscar primero junto al .jar, luego en el classpath
            File file = new File(staticDir, path);
            byte[] body;
            String mime;

            if (file.exists() && file.isFile()) {
                body = Files.readAllBytes(file.toPath());
            } else {
                // Intentar desde recursos del classpath
                InputStream is = Main.class.getResourceAsStream("/static" + path);
                if (is == null) {
                    send(ex, 404, "text/plain", "404 Not Found".getBytes());
                    return;
                }
                body = is.readAllBytes();
            }

            mime = switch (path.substring(path.lastIndexOf('.') + 1).toLowerCase()) {
                case "html" -> "text/html; charset=UTF-8";
                case "css"  -> "text/css; charset=UTF-8";
                case "js"   -> "application/javascript";
                case "mp3"  -> "audio/mpeg";
                case "ico"  -> "image/x-icon";
                default     -> "application/octet-stream";
            };

            // CORS para desarrollo local
            ex.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
            send(ex, 200, mime, body);
        }
    }

    // ==================================================================== //
    //  Handler: POST /api/evento
    //  Body JSON esperado: { "gesto": "play" | "pausa", "confianza": 0.92 }
    // ==================================================================== //
    static class EventoHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {

            // Pre-flight CORS
            ex.getResponseHeaders().add("Access-Control-Allow-Origin",  "*");
            ex.getResponseHeaders().add("Access-Control-Allow-Methods", "POST, OPTIONS");
            ex.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");

            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) {
                ex.sendResponseHeaders(204, -1);
                return;
            }

            if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
                send(ex, 405, "text/plain", "Method Not Allowed".getBytes());
                return;
            }

            String bodyStr = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);

            // Parseo manual muy simple del JSON (sin librería externa)
            String gesto     = extractJson(bodyStr, "gesto");
            String confianza = extractJson(bodyStr, "confianza");

            String timestamp = LocalDateTime.now().format(FMT);
            String entrada   = timestamp + " | Gesto: " + gesto +
                               " | Confianza: " + confianza;

            historial.add(entrada);

            // Log en consola Java
            System.out.printf("🤚 [EVENTO] %s%n", entrada);

            String respuesta = "{\"status\":\"ok\",\"entrada\":\"" + entrada + "\"}";
            send(ex, 200, "application/json", respuesta.getBytes(StandardCharsets.UTF_8));
        }

        /** Extrae el valor de una clave simple del JSON (sin anidamiento). */
        private String extractJson(String json, String key) {
            String search = "\"" + key + "\"";
            int idx = json.indexOf(search);
            if (idx < 0) return "desconocido";
            int colon = json.indexOf(':', idx + search.length());
            if (colon < 0) return "desconocido";
            String rest = json.substring(colon + 1).trim();
            if (rest.startsWith("\"")) {
                int end = rest.indexOf('"', 1);
                return end < 0 ? rest : rest.substring(1, end);
            }
            // número u otro tipo
            int end = rest.indexOf(',');
            if (end < 0) end = rest.indexOf('}');
            return end < 0 ? rest.trim() : rest.substring(0, end).trim();
        }
    }

    // ==================================================================== //
    //  Handler: GET /api/historial  →  JSON array con todas las entradas
    // ==================================================================== //
    static class HistorialHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            ex.getResponseHeaders().add("Access-Control-Allow-Origin", "*");

            StringBuilder sb = new StringBuilder("[");
            synchronized (historial) {
                for (int i = 0; i < historial.size(); i++) {
                    sb.append("\"").append(historial.get(i).replace("\"", "'")).append("\"");
                    if (i < historial.size() - 1) sb.append(",");
                }
            }
            sb.append("]");

            byte[] body = sb.toString().getBytes(StandardCharsets.UTF_8);
            send(ex, 200, "application/json", body);
        }
    }

    // ==================================================================== //
    //  Utilidad: enviar respuesta HTTP
    // ==================================================================== //
    static void send(HttpExchange ex, int code, String mime, byte[] body) throws IOException {
        ex.getResponseHeaders().set("Content-Type", mime);
        ex.sendResponseHeaders(code, body.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(body);
        }
    }
}
