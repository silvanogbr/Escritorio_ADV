package br.com.icarosimao.api;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

/**
 * Local-only API skeleton for the Escritorio ADV prototype.
 * It binds to loopback, keeps data in memory, and has no external integrations.
 */
public final class LocalApiServer {
    private static final String HOST = "127.0.0.1";
    private static final int PORT = 8787;
    private static final int MAX_BODY_BYTES = 64 * 1024;
    private static final String DEMO_USER = "admin";
    private static final String DEMO_PASSWORD = "demo2026";

    private static final List<Map<String, Object>> contacts =
            Collections.synchronizedList(new ArrayList<Map<String, Object>>());
    private static final List<Map<String, Object>> appointments =
            Collections.synchronizedList(new ArrayList<Map<String, Object>>());
    private static final List<Map<String, Object>> team =
            Collections.synchronizedList(new ArrayList<Map<String, Object>>());
    private static final Map<String, String> sessions = new ConcurrentHashMap<String, String>();

    private LocalApiServer() { }

    public static void main(String[] args) throws IOException {
        seedTeam();
        HttpServer server = HttpServer.create(new InetSocketAddress(HOST, PORT), 0);
        server.createContext("/api/v1/", LocalApiServer::handle);
        server.setExecutor(Executors.newFixedThreadPool(4));
        server.start();
        System.out.println("API local iniciada em http://" + HOST + ":" + PORT + "/api/v1");
        System.out.println("Somente loopback; dados em memoria; sem banco ou integracoes externas.");
        System.out.println("Pressione Ctrl+C para encerrar.");
    }

    private static void seedTeam() {
        team.add(map(
                "id", "adv-1",
                "nome", "Ícaro Simão",
                "oab", "OAB/SC 8.090",
                "email", "adv.icarosimao@gmail.com",
                "area", "Direito Administrativo, Penal, Civil, Família e Sucessões"
        ));
    }

    private static void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod().toUpperCase();
        String path = exchange.getRequestURI().getPath();
        try {
            if ("GET".equals(method) && "/api/v1/status".equals(path)) {
                respond(exchange, 200, map("status", "ok", "storage", "memory", "externalIntegrations", false));
                return;
            }
            if ("GET".equals(method) && "/api/v1/areas".equals(path)) {
                respond(exchange, 200, map("items", new String[] {
                        "Direito Administrativo", "Direito Penal", "Direito Civil", "Família e Sucessões"
                }));
                return;
            }
            if ("GET".equals(method) && "/api/v1/equipe".equals(path)) {
                respond(exchange, 200, map("items", copyList(team)));
                return;
            }
            if ("POST".equals(method) && "/api/v1/auth/login".equals(path)) {
                login(exchange);
                return;
            }
            if ("GET".equals(method) && "/api/v1/auth/session".equals(path)) {
                if (!requireSession(exchange)) return;
                respond(exchange, 200, map("authenticated", true, "role", "ADMIN"));
                return;
            }
            if ("POST".equals(method) && "/api/v1/auth/logout".equals(path)) {
                String token = bearerToken(exchange);
                if (token != null) sessions.remove(token);
                respond(exchange, 200, map("authenticated", false));
                return;
            }
            if ("POST".equals(method) && "/api/v1/contatos".equals(path)) {
                createContact(exchange);
                return;
            }
            if (path.startsWith("/api/v1/admin/")) {
                if (!requireSession(exchange)) return;
                handleAdmin(exchange, method, path);
                return;
            }
            if (isKnownPath(path)) {
                exchange.getResponseHeaders().set("Allow", allowedMethods(path));
                respond(exchange, 405, map("error", "Método não permitido", "allow", allowedMethods(path)));
                return;
            }
            respond(exchange, 404, map("error", "Rota não encontrada", "path", path));
        } catch (BadRequestException ex) {
            respond(exchange, 400, map("error", ex.getMessage()));
        } catch (Exception ex) {
            respond(exchange, 500, map("error", "Erro interno no protótipo"));
            System.err.println("Falha em " + method + " " + path + ": " + ex.getClass().getSimpleName());
        } finally {
            exchange.close();
        }
    }

    private static void login(HttpExchange exchange) throws IOException {
        Map<String, Object> body = readJsonObject(exchange);
        String username = requiredText(body, "usuario", 80);
        String password = requiredText(body, "senha", 120);
        if (!DEMO_USER.equals(username) || !DEMO_PASSWORD.equals(password)) {
            respond(exchange, 401, map("error", "Credenciais demonstrativas inválidas"));
            return;
        }
        String token = UUID.randomUUID().toString();
        sessions.put(token, DEMO_USER);
        respond(exchange, 200, map("token", token, "tokenType", "Bearer", "expiresIn", "até reiniciar a API"));
    }

    private static void createContact(HttpExchange exchange) throws IOException {
        Map<String, Object> body = readJsonObject(exchange);
        String name = requiredText(body, "nome", 80);
        String email = requiredText(body, "email", 120);
        String subject = requiredText(body, "assunto", 100);
        String message = requiredText(body, "mensagem", 800);
        Object consent = body.get("consentimento");
        if (!(consent instanceof Boolean) || !((Boolean) consent)) {
            throw new BadRequestException("O consentimento demonstrativo é obrigatório");
        }
        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new BadRequestException("E-mail inválido");
        }
        Map<String, Object> contact = map(
                "id", UUID.randomUUID().toString(),
                "nome", name,
                "email", email,
                "telefone", optionalText(body, "telefone", 24),
                "assunto", subject,
                "mensagem", message,
                "recebidoEm", Instant.now().toString(),
                "status", "NOVO"
        );
        contacts.add(contact);
        respond(exchange, 201, map("id", contact.get("id"), "status", "registrado_em_memoria", "emailEnviado", false));
    }

    private static void handleAdmin(HttpExchange exchange, String method, String path) throws IOException {
        String base = "/api/v1/admin/";
        if ("GET".equals(method) && (base + "resumo").equals(path)) {
            respond(exchange, 200, map(
                    "contatos", sizeOf(contacts),
                    "compromissos", sizeOf(appointments),
                    "perfis", sizeOf(team),
                    "armazenamento", "memoria"
            ));
        } else if ("GET".equals(method) && (base + "contatos").equals(path)) {
            respond(exchange, 200, map("items", copyList(contacts)));
        } else if ("GET".equals(method) && (base + "agenda").equals(path)) {
            respond(exchange, 200, map("items", copyList(appointments)));
        } else if ("POST".equals(method) && (base + "agenda").equals(path)) {
            createAppointment(exchange);
        } else if ("DELETE".equals(method) && path.startsWith(base + "agenda/")) {
            deleteById(exchange, appointments, path.substring((base + "agenda/").length()));
        } else if ("GET".equals(method) && (base + "equipe").equals(path)) {
            respond(exchange, 200, map("items", copyList(team)));
        } else if ("POST".equals(method) && (base + "equipe").equals(path)) {
            createTeamMember(exchange);
        } else if ("DELETE".equals(method) && path.startsWith(base + "equipe/")) {
            deleteById(exchange, team, path.substring((base + "equipe/").length()));
        } else if ("DELETE".equals(method) && path.startsWith(base + "contatos/")) {
            deleteById(exchange, contacts, path.substring((base + "contatos/").length()));
        } else if (isKnownAdminPath(path)) {
            String allow = allowedAdminMethods(path);
            exchange.getResponseHeaders().set("Allow", allow);
            respond(exchange, 405, map("error", "Método não permitido", "allow", allow));
        } else {
            respond(exchange, 404, map("error", "Rota administrativa não encontrada", "path", path));
        }
    }

    private static void createAppointment(HttpExchange exchange) throws IOException {
        Map<String, Object> body = readJsonObject(exchange);
        String title = requiredText(body, "titulo", 100);
        String date = requiredText(body, "data", 10);
        String time = requiredText(body, "hora", 5);
        String owner = requiredText(body, "responsavel", 80);
        if (!date.matches("^\\d{4}-\\d{2}-\\d{2}$") || !time.matches("^([01]\\d|2[0-3]):[0-5]\\d$")) {
            throw new BadRequestException("Data ou horário inválido; use AAAA-MM-DD e HH:MM");
        }
        Map<String, Object> appointment = map(
                "id", UUID.randomUUID().toString(), "titulo", title,
                "data", date, "hora", time, "responsavel", owner
        );
        appointments.add(appointment);
        respond(exchange, 201, appointment);
    }

    private static void createTeamMember(HttpExchange exchange) throws IOException {
        Map<String, Object> body = readJsonObject(exchange);
        Map<String, Object> member = map(
                "id", UUID.randomUUID().toString(),
                "nome", requiredText(body, "nome", 80),
                "email", requiredText(body, "email", 120),
                "oab", optionalText(body, "oab", 40),
                "area", requiredText(body, "area", 160),
                "perfil", "ADVOGADO"
        );
        team.add(member);
        respond(exchange, 201, member);
    }

    private static void deleteById(HttpExchange exchange, List<Map<String, Object>> collection, String id) throws IOException {
        if (id == null || id.trim().isEmpty() || id.contains("/")) {
            respond(exchange, 400, map("error", "Identificador inválido"));
            return;
        }
        boolean removed = false;
        synchronized (collection) {
            for (int i = 0; i < collection.size(); i++) {
                if (id.equals(collection.get(i).get("id"))) {
                    collection.remove(i);
                    removed = true;
                    break;
                }
            }
        }
        if (removed) respond(exchange, 200, map("removido", true, "id", id));
        else respond(exchange, 404, map("error", "Registro não encontrado"));
    }

    private static boolean requireSession(HttpExchange exchange) throws IOException {
        String token = bearerToken(exchange);
        if (token != null && sessions.containsKey(token)) return true;
        respond(exchange, 401, map("error", "Sessão demonstrativa ausente ou expirada"));
        return false;
    }

    private static String bearerToken(HttpExchange exchange) {
        String authorization = exchange.getRequestHeaders().getFirst("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            return authorization.substring("Bearer ".length()).trim();
        }
        return null;
    }

    private static Map<String, Object> readJsonObject(HttpExchange exchange) throws IOException {
        String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
        if (contentType == null || !contentType.toLowerCase().startsWith("application/json")) {
            throw new BadRequestException("Envie o corpo como application/json");
        }
        byte[] body = readLimited(exchange.getRequestBody());
        Object parsed;
        try {
            parsed = new JsonParser(new String(body, StandardCharsets.UTF_8)).parse();
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("JSON inválido");
        }
        if (!(parsed instanceof Map)) throw new BadRequestException("O corpo deve ser um objeto JSON");
        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) parsed;
        return result;
    }

    private static byte[] readLimited(InputStream input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int total = 0;
        int count;
        while ((count = input.read(buffer)) != -1) {
            total += count;
            if (total > MAX_BODY_BYTES) throw new BadRequestException("Corpo excede o limite de 64 KB");
            output.write(buffer, 0, count);
        }
        return output.toByteArray();
    }

    private static String requiredText(Map<String, Object> body, String key, int maxLength) {
        String value = optionalText(body, key, maxLength);
        if (value.isEmpty()) throw new BadRequestException("Campo obrigatório: " + key);
        return value;
    }

    private static String optionalText(Map<String, Object> body, String key, int maxLength) {
        Object raw = body.get(key);
        String value = raw instanceof String ? ((String) raw).trim() : "";
        if (value.length() > maxLength) throw new BadRequestException("Campo excede o limite: " + key);
        return value;
    }

    private static List<Map<String, Object>> copyList(List<Map<String, Object>> source) {
        synchronized (source) {
            List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
            for (Map<String, Object> item : source) result.add(new LinkedHashMap<String, Object>(item));
            return result;
        }
    }

    private static int sizeOf(List<Map<String, Object>> source) {
        synchronized (source) { return source.size(); }
    }

    private static boolean isKnownPath(String path) {
        return "/api/v1/status".equals(path)
                || "/api/v1/areas".equals(path)
                || "/api/v1/equipe".equals(path)
                || "/api/v1/auth/login".equals(path)
                || "/api/v1/auth/session".equals(path)
                || "/api/v1/auth/logout".equals(path)
                || "/api/v1/contatos".equals(path)
                || "/api/v1/admin/resumo".equals(path)
                || "/api/v1/admin/contatos".equals(path)
                || "/api/v1/admin/agenda".equals(path)
                || "/api/v1/admin/equipe".equals(path);
    }

    private static boolean isKnownAdminPath(String path) {
        return path.startsWith("/api/v1/admin/")
                && ("/api/v1/admin/resumo".equals(path)
                || "/api/v1/admin/contatos".equals(path)
                || "/api/v1/admin/agenda".equals(path)
                || "/api/v1/admin/equipe".equals(path)
                || path.startsWith("/api/v1/admin/contatos/")
                || path.startsWith("/api/v1/admin/agenda/")
                || path.startsWith("/api/v1/admin/equipe/"));
    }

    private static String allowedAdminMethods(String path) {
        if (path.endsWith("/agenda") || path.endsWith("/equipe")) return "GET, POST";
        if (path.endsWith("/contatos") || path.endsWith("/resumo")) return "GET";
        return "DELETE";
    }

    private static String allowedMethods(String path) {
        if ("/api/v1/status".equals(path) || "/api/v1/areas".equals(path)
                || "/api/v1/equipe".equals(path) || "/api/v1/auth/session".equals(path)
                || "/api/v1/admin/resumo".equals(path) || "/api/v1/admin/contatos".equals(path)
                || "/api/v1/admin/agenda".equals(path) || "/api/v1/admin/equipe".equals(path)) return "GET";
        if ("/api/v1/auth/login".equals(path) || "/api/v1/auth/logout".equals(path)
                || "/api/v1/contatos".equals(path)) return "POST";
        return "GET, POST, DELETE";
    }

    private static Map<String, Object> map(Object... pairs) {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        for (int i = 0; i < pairs.length; i += 2) result.put((String) pairs[i], pairs[i + 1]);
        return result;
    }

    private static void respond(HttpExchange exchange, int status, Object payload) throws IOException {
        byte[] bytes = JsonWriter.stringify(payload).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.sendResponseHeaders(status, bytes.length);
        OutputStream output = exchange.getResponseBody();
        output.write(bytes);
        output.flush();
    }

    private static final class BadRequestException extends RuntimeException {
        BadRequestException(String message) { super(message); }
    }

    /** Small JSON reader for the prototype; supports JSON objects, arrays and scalar values. */
    private static final class JsonParser {
        private final String source;
        private int index;

        JsonParser(String source) { this.source = source; }

        Object parse() {
            Object value = value();
            whitespace();
            if (index != source.length()) fail();
            return value;
        }

        private Object value() {
            whitespace();
            if (index >= source.length()) return fail();
            char c = source.charAt(index);
            if (c == '{') return object();
            if (c == '[') return array();
            if (c == '"') return string();
            if (c == 't') return literal("true", Boolean.TRUE);
            if (c == 'f') return literal("false", Boolean.FALSE);
            if (c == 'n') return literal("null", null);
            if (c == '-' || (c >= '0' && c <= '9')) return number();
            return fail();
        }

        private Map<String, Object> object() {
            Map<String, Object> result = new LinkedHashMap<String, Object>();
            index++;
            whitespace();
            if (take('}')) return result;
            while (true) {
                whitespace();
                if (index >= source.length() || source.charAt(index) != '"') return fail();
                String key = string();
                whitespace();
                if (!take(':')) return fail();
                result.put(key, value());
                whitespace();
                if (take('}')) return result;
                if (!take(',')) return fail();
            }
        }

        private List<Object> array() {
            List<Object> result = new ArrayList<Object>();
            index++;
            whitespace();
            if (take(']')) return result;
            while (true) {
                result.add(value());
                whitespace();
                if (take(']')) return result;
                if (!take(',')) return fail();
            }
        }

        private String string() {
            index++;
            StringBuilder result = new StringBuilder();
            while (index < source.length()) {
                char c = source.charAt(index++);
                if (c == '"') return result.toString();
                if (c == '\\') {
                    if (index >= source.length()) return fail();
                    char escaped = source.charAt(index++);
                    switch (escaped) {
                        case '"': result.append('"'); break;
                        case '\\': result.append('\\'); break;
                        case '/': result.append('/'); break;
                        case 'b': result.append('\b'); break;
                        case 'f': result.append('\f'); break;
                        case 'n': result.append('\n'); break;
                        case 'r': result.append('\r'); break;
                        case 't': result.append('\t'); break;
                        case 'u':
                            if (index + 4 > source.length()) return fail();
                            try { result.append((char) Integer.parseInt(source.substring(index, index + 4), 16)); }
                            catch (NumberFormatException ex) { return fail(); }
                            index += 4;
                            break;
                        default: return fail();
                    }
                } else {
                    if (c < 0x20) return fail();
                    result.append(c);
                }
            }
            return fail();
        }

        private Object number() {
            int start = index;
            if (source.charAt(index) == '-') index++;
            while (index < source.length() && Character.isDigit(source.charAt(index))) index++;
            if (index < source.length() && source.charAt(index) == '.') {
                index++;
                while (index < source.length() && Character.isDigit(source.charAt(index))) index++;
            }
            try { return Double.valueOf(source.substring(start, index)); }
            catch (NumberFormatException ex) { return fail(); }
        }

        private Object literal(String text, Object value) {
            if (!source.startsWith(text, index)) return fail();
            index += text.length();
            return value;
        }

        private boolean take(char expected) {
            if (index < source.length() && source.charAt(index) == expected) { index++; return true; }
            return false;
        }

        private void whitespace() {
            while (index < source.length() && Character.isWhitespace(source.charAt(index))) index++;
        }

        private <T> T fail() { throw new IllegalArgumentException("JSON inválido na posição " + index); }
    }

    private static final class JsonWriter {
        private JsonWriter() { }

        static String stringify(Object value) {
            if (value == null) return "null";
            if (value instanceof String) return quote((String) value);
            if (value instanceof Number || value instanceof Boolean) return String.valueOf(value);
            if (value instanceof Map) {
                StringBuilder result = new StringBuilder("{");
                boolean first = true;
                for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
                    if (!first) result.append(',');
                    first = false;
                    result.append(quote(String.valueOf(entry.getKey()))).append(':').append(stringify(entry.getValue()));
                }
                return result.append('}').toString();
            }
            if (value instanceof Iterable) {
                StringBuilder result = new StringBuilder("[");
                boolean first = true;
                for (Object item : (Iterable<?>) value) {
                    if (!first) result.append(',');
                    first = false;
                    result.append(stringify(item));
                }
                return result.append(']').toString();
            }
            if (value.getClass().isArray()) {
                Object[] values = (Object[]) value;
                List<Object> items = new ArrayList<Object>();
                Collections.addAll(items, values);
                return stringify(items);
            }
            return quote(String.valueOf(value));
        }

        private static String quote(String value) {
            StringBuilder result = new StringBuilder("\"");
            for (int i = 0; i < value.length(); i++) {
                char c = value.charAt(i);
                switch (c) {
                    case '"': result.append("\\\""); break;
                    case '\\': result.append("\\\\"); break;
                    case '\b': result.append("\\b"); break;
                    case '\f': result.append("\\f"); break;
                    case '\n': result.append("\\n"); break;
                    case '\r': result.append("\\r"); break;
                    case '\t': result.append("\\t"); break;
                    default:
                        if (c < 0x20) result.append(String.format("\\u%04x", (int) c));
                        else result.append(c);
                }
            }
            return result.append('"').toString();
        }
    }
}
