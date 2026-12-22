package com.example.tasks;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** REST API for tasks. All values go into SQL as ? parameters (no SQL injection). */
@RestController
@RequestMapping("/tasks")
public class TaskController {
    private final JdbcTemplate db;

    public TaskController(JdbcTemplate db) {
        this.db = db;
        db.execute("""
            CREATE TABLE IF NOT EXISTS tasks (
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              title TEXT NOT NULL,
              description TEXT NOT NULL DEFAULT '',
              due_date TEXT NOT NULL DEFAULT '',
              priority TEXT NOT NULL DEFAULT 'Medium',
              status TEXT NOT NULL DEFAULT 'Pending',
              created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP)""");
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        Object[] t = validate(body);
        Long id = db.queryForObject(
            "INSERT INTO tasks (title, description, due_date, priority) VALUES (?,?,?,?) RETURNING id",
            Long.class, t);
        return ResponseEntity.status(HttpStatus.CREATED).body(one(id));
    }

    @GetMapping
    public List<Map<String, Object>> list(@RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "") String sort) {
        StringBuilder sql = new StringBuilder("SELECT * FROM tasks WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (!status.isEmpty()) {
            if (!status.equals("Pending") && !status.equals("Completed")) throw bad("Invalid status");
            sql.append(" AND status = ?");
            params.add(status);
        }
        if (!search.isBlank()) {
            sql.append(" AND (title LIKE ? OR description LIKE ?)");
            String like = "%" + search.trim() + "%";
            params.add(like);
            params.add(like);
        }
        sql.append(" ORDER BY ").append(switch (sort) { // fixed choices only
            case "due" -> "due_date = '', due_date";
            case "priority" -> "CASE priority WHEN 'High' THEN 1 WHEN 'Medium' THEN 2 ELSE 3 END";
            default -> "id DESC";
        });
        return db.queryForList(sql.toString(), params.toArray());
    }

    @GetMapping("/{id}")
    public Map<String, Object> one(@PathVariable long id) {
        List<Map<String, Object>> rows = db.queryForList("SELECT * FROM tasks WHERE id = ?", id);
        if (rows.isEmpty()) throw notFound();
        return rows.get(0);
    }

    @PutMapping("/{id}")
    public Map<String, Object> edit(@PathVariable long id, @RequestBody Map<String, Object> body) {
        one(id);
        List<Object> params = new ArrayList<>(Arrays.asList(validate(body)));
        params.add(id);
        db.update("UPDATE tasks SET title=?, description=?, due_date=?, priority=? WHERE id=?",
            params.toArray());
        return one(id);
    }

    // Send {"completed": false} to undo
    @PatchMapping("/{id}/complete")
    public Map<String, Object> complete(@PathVariable long id,
            @RequestBody(required = false) Map<String, Object> body) {
        Object done = body == null ? true : body.getOrDefault("completed", true);
        if (!(done instanceof Boolean)) throw bad("completed must be true or false");
        db.update("UPDATE tasks SET status=? WHERE id=?",
            (Boolean) done ? "Completed" : "Pending", id);
        return one(id);
    }

    @DeleteMapping("/{id}")
    public Map<String, String> delete(@PathVariable long id) {
        if (db.update("DELETE FROM tasks WHERE id=?", id) == 0) throw notFound();
        return Map.of("message", "Task deleted");
    }

    private Object[] validate(Map<String, Object> body) {
        String title = text(body, "title", "").trim();
        String description = text(body, "description", "");
        String due = text(body, "due_date", "");
        String priority = text(body, "priority", "Medium");
        if (title.isEmpty()) throw bad("Title is required");
        if (title.length() > 100) throw bad("Title must be 100 characters or less");
        if (description.length() > 500) throw bad("Description must be 500 characters or less");
        if (!List.of("Low", "Medium", "High").contains(priority))
            throw bad("Priority must be Low, Medium or High");
        if (!due.isEmpty()) {
            try { LocalDate.parse(due); }
            catch (DateTimeParseException e) { throw bad("Due date must be YYYY-MM-DD"); }
        }
        return new Object[] {title, description, due, priority};
    }

    private String text(Map<String, Object> body, String key, String fallback) {
        Object v = body.get(key);
        if (v == null || "".equals(v)) return fallback;
        if (v instanceof String s) return s;
        throw bad("All fields must be text");
    }

    private ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found");
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> handle(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("error", e.getReason()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> badJson() {
        return ResponseEntity.badRequest().body(Map.of("error", "Send a JSON object"));
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<Map<String, String>> dbError() {
        return ResponseEntity.internalServerError().body(Map.of("error", "Database error, please try again"));
    }
}
