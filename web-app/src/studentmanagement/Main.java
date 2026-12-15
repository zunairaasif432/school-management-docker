package studentmanagement;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

/**
 * Small Java web server (no database, no frameworks).
 *   - serves the web page from the "web" folder
 *   - REST API:  POST /api/login
 *                GET/POST        /api/{student|teacher|course}
 *                GET/PUT/DELETE  /api/{student|teacher|course}/{id}
 * Records are kept in memory on the server while it is running.
 */
public class Main {

    // fields of each module (the first one is the ID)
    static final Map<String, String[]> FIELDS = new HashMap<>();
    static {
        FIELDS.put("student", new String[]{"id", "birthdate", "age", "name", "fatherName",
                "email", "address", "contactNo", "gender", "cgpa"});
        FIELDS.put("teacher", new String[]{"teacherId", "teacherName", "experience", "subject",
                "teacherEmail", "contactNo", "gender"});
        FIELDS.put("course", new String[]{"courseId", "courseName", "creditHours"});
        FIELDS.put("attendance", new String[]{"studentId", "date", "status"});
        FIELDS.put("feedback", new String[]{"studentId", "teacherId", "rating", "message"});
    }

    // which fields together identify one record (attendance = student + date, feedback = student + teacher)
    static final Map<String, String[]> KEYS = new HashMap<>();
    static {
        KEYS.put("student", new String[]{"id"});
        KEYS.put("teacher", new String[]{"teacherId"});
        KEYS.put("course", new String[]{"courseId"});
        KEYS.put("attendance", new String[]{"studentId", "date"});
        KEYS.put("feedback", new String[]{"studentId", "teacherId"});
    }

    static String keyOf(String module, Map<String, String> rec) {
        StringBuilder sb = new StringBuilder();
        for (String k : KEYS.get(module)) {
            if (sb.length() > 0) sb.append("_");
            sb.append(rec.get(k));
        }
        return sb.toString();
    }

    // in-memory "saved" records: module -> (id -> record)
    static final Map<String, Map<String, Map<String, String>>> STORE = new HashMap<>();
    // logged-in tokens
    static final Set<String> TOKENS = new HashSet<>();

    static final Path WEB_DIR = Paths.get(System.getenv().getOrDefault("WEB_DIR", "web")).toAbsolutePath().normalize();

    public static void main(String[] args) throws IOException {
        for (String m : FIELDS.keySet()) STORE.put(m, new LinkedHashMap<>());

        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/", Main::handleApi);
        server.createContext("/", Main::handleStatic);
        server.start();
        System.out.println("School Management running on http://localhost:" + port);
    }

    // ===================== API =====================
    static synchronized void handleApi(HttpExchange ex) throws IOException {
        try {
            String[] parts = ex.getRequestURI().getPath().split("/");   // "", "api", module, id
            String method = ex.getRequestMethod();
            Map<String, String> body = parseForm(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));

            if (parts.length == 3 && parts[2].equals("login") && method.equals("POST")) {
                if ("alishba".equals(body.get("username")) && "1234".equals(body.get("password"))) {
                    String token = UUID.randomUUID().toString();
                    TOKENS.add(token);
                    send(ex, 200, "{\"token\":\"" + token + "\"}");
                } else {
                    send(ex, 401, error("Invalid Username or Password"));
                }
                return;
            }

            String token = ex.getRequestHeaders().getFirst("X-Token");
            if (token == null || !TOKENS.contains(token)) {
                send(ex, 401, error("Please login first"));
                return;
            }
            if (parts.length < 3 || !FIELDS.containsKey(parts[2])) {
                send(ex, 404, error("Unknown module"));
                return;
            }
            String module = parts[2];
            String entity = Character.toUpperCase(module.charAt(0)) + module.substring(1);
            Map<String, Map<String, String>> records = STORE.get(module);

            if (parts.length == 3) {
                if (method.equals("GET")) {                                  // list all saved records
                    StringBuilder sb = new StringBuilder("[");
                    for (Map<String, String> r : records.values()) {
                        if (sb.length() > 1) sb.append(",");
                        sb.append(toJson(r));
                    }
                    send(ex, 200, sb.append("]").toString());
                } else if (method.equals("POST")) {                          // add
                    Map<String, String> rec = validate(module, body);
                    String key = keyOf(module, rec);
                    if (records.containsKey(key)) {
                        send(ex, 409, error(entity + " already exists for this ID"));
                        return;
                    }
                    records.put(key, rec);
                    send(ex, 201, "{\"message\":\"" + entity + " saved successfully\"}");
                } else send(ex, 405, error("Method not allowed"));
                return;
            }

            String id = parts[3];
            if (method.equals("GET")) {                                       // search
                Map<String, String> rec = records.get(id);
                if (rec == null) send(ex, 404, error(entity + " not found"));
                else send(ex, 200, toJson(rec));
            } else if (method.equals("PUT")) {                                // update
                if (!records.containsKey(id)) { send(ex, 404, error(entity + " not found")); return; }
                Map<String, String> rec = validate(module, body);
                if (!keyOf(module, rec).equals(id)) {
                    throw new IllegalArgumentException("ID fields cannot be changed");
                }
                records.put(id, rec);
                send(ex, 200, "{\"message\":\"" + entity + " updated successfully\"}");
            } else if (method.equals("DELETE")) {                             // delete
                if (records.remove(id) == null) send(ex, 404, error(entity + " not found"));
                else send(ex, 200, "{\"message\":\"" + entity + " deleted successfully\"}");
            } else send(ex, 405, error("Method not allowed"));

        } catch (IllegalArgumentException e) {
            send(ex, 400, error(e.getMessage()));
        } catch (Exception e) {
            send(ex, 500, error("Server error"));
        }
    }

    /** Checks the values and builds the real model object (Student / Teacher / Course). */
    static Map<String, String> validate(String module, Map<String, String> v) {
        Map<String, String> rec = new LinkedHashMap<>();
        for (String f : FIELDS.get(module)) {
            String val = v.getOrDefault(f, "").trim();
            if (val.isEmpty()) throw new IllegalArgumentException("Please fill in all fields");
            rec.put(f, val);
        }
        try {
            switch (module) {
                case "student": {
                    Student s = new Student(Integer.parseInt(rec.get("id")), rec.get("birthdate"),
                            Integer.parseInt(rec.get("age")), rec.get("name"), rec.get("fatherName"),
                            rec.get("email"), rec.get("address"), rec.get("contactNo"),
                            rec.get("gender"), Double.parseDouble(rec.get("cgpa")));
                    s.displayRole();
                    rec.put("id", String.valueOf(s.getId()));
                    break;
                }
                case "teacher": {
                    Teacher t = new Teacher(Integer.parseInt(rec.get("teacherId")),
                            Integer.parseInt(rec.get("experience")), rec.get("teacherName"),
                            rec.get("subject"), rec.get("teacherEmail"), rec.get("contactNo"),
                            rec.get("gender"));
                    t.displayRole();
                    rec.put("teacherId", String.valueOf(t.getTeacherId()));
                    break;
                }
                case "course": {
                    Course c = new Course(Integer.parseInt(rec.get("courseId")), rec.get("courseName"),
                            Integer.parseInt(rec.get("creditHours")));
                    c.printDetails();
                    rec.put("courseId", String.valueOf(c.getCourseId()));
                    break;
                }
                case "attendance": {
                    Attendance a = new Attendance(Integer.parseInt(rec.get("studentId")),
                            rec.get("date"), rec.get("status"));
                    java.time.LocalDate.parse(a.getDate());   // must look like 2026-12-07
                    if (!a.getStatus().equals("Present") && !a.getStatus().equals("Absent")) {
                        throw new IllegalArgumentException("Status must be Present or Absent");
                    }
                    rec.put("studentId", String.valueOf(a.getStudentId()));
                    checkReferences(module, rec);
                    break;
                }
                default: {   // feedback
                    Feedback f = new Feedback(Integer.parseInt(rec.get("studentId")),
                            Integer.parseInt(rec.get("teacherId")),
                            Integer.parseInt(rec.get("rating")), rec.get("message"));
                    if (f.getRating() < 1 || f.getRating() > 5) {
                        throw new IllegalArgumentException("Rating must be from 1 to 5");
                    }
                    rec.put("studentId", String.valueOf(f.getStudentId()));
                    rec.put("teacherId", String.valueOf(f.getTeacherId()));
                    checkReferences(module, rec);
                }
            }
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Numbers expected in ID, age, experience, credit hours, rating and CGPA");
        } catch (java.time.format.DateTimeParseException e) {
            throw new IllegalArgumentException("Date must look like 2026-12-07");
        }
        return rec;
    }

    /** Foreign keys: attendance and feedback must point to a saved student (and teacher). */
    static void checkReferences(String module, Map<String, String> rec) {
        if (!STORE.get("student").containsKey(rec.get("studentId"))) {
            throw new IllegalArgumentException("Student ID " + rec.get("studentId") + " not found. Add the student first");
        }
        if (module.equals("feedback") && !STORE.get("teacher").containsKey(rec.get("teacherId"))) {
            throw new IllegalArgumentException("Teacher ID " + rec.get("teacherId") + " not found. Add the teacher first");
        }
    }

    // ===================== STATIC FILES (the web page) =====================
    static void handleStatic(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (path.equals("/")) path = "/index.html";
        Path file = WEB_DIR.resolve(path.substring(1)).normalize();
        if (!file.startsWith(WEB_DIR) || !Files.isRegularFile(file)) {
            send(ex, 404, "Not found", "text/plain");
            return;
        }
        String name = file.getFileName().toString();
        String type = name.endsWith(".html") ? "text/html; charset=utf-8"
                : name.endsWith(".css") ? "text/css; charset=utf-8"
                : name.endsWith(".js") ? "application/javascript; charset=utf-8"
                : "application/octet-stream";
        byte[] data = Files.readAllBytes(file);
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(200, data.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(data); }
    }

    // ===================== HELPERS =====================
    static Map<String, String> parseForm(String body) {
        Map<String, String> map = new HashMap<>();
        if (body.isEmpty()) return map;
        for (String pair : body.split("&")) {
            String[] kv = pair.split("=", 2);
            map.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8),
                    kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "");
        }
        return map;
    }

    static String toJson(Map<String, String> m) {
        StringBuilder sb = new StringBuilder("{");
        for (Map.Entry<String, String> e : m.entrySet()) {
            if (sb.length() > 1) sb.append(",");
            sb.append("\"").append(esc(e.getKey())).append("\":\"").append(esc(e.getValue())).append("\"");
        }
        return sb.append("}").toString();
    }

    static String esc(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }

    static String error(String msg) { return "{\"error\":\"" + esc(msg) + "\"}"; }

    static void send(HttpExchange ex, int code, String json) throws IOException {
        send(ex, code, json, "application/json; charset=utf-8");
    }

    static void send(HttpExchange ex, int code, String text, String type) throws IOException {
        byte[] data = text.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(code, data.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(data); }
    }
}
