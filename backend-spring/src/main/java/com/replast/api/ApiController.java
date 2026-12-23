package com.replast.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.PreparedStatement;
import java.time.Instant;
import java.util.*;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class ApiController {

  private final JdbcTemplate db;
  private final BCryptPasswordEncoder encoder;
  private final ObjectMapper json = new ObjectMapper();
  private final SecretKey jwtKey;
  private final String uploadDir;

  public ApiController(
    JdbcTemplate db,
    BCryptPasswordEncoder encoder,
    @Value("${replast.jwt-secret}") String secret,
    @Value("${replast.upload-dir}") String uploadDir
  ) {
    this.db = db;
    this.encoder = encoder;
    this.jwtKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    this.uploadDir = uploadDir;
  }

  private Map<?, ?> me(HttpServletRequest r) {
    Object u = r.getAttribute("authUser");
    if (!(u instanceof Map<?, ?> user)) throw new ResponseStatusException(
      HttpStatus.UNAUTHORIZED,
      "Authentication required"
    );
    return user;
  }

  private long uid(HttpServletRequest r) {
    return ((Number) me(r).get("id")).longValue();
  }

  private boolean admin(HttpServletRequest r) {
    if (!"admin".equals(me(r).get("role"))) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Administrator access required.");
    }
    return true;
  }

  private Map<String, Object> user(Map<String, Object> row) {
    return row == null
      ? null
      : map(
          "id",
          row.get("id"),
          "name",
          row.get("name"),
          "email",
          row.get("email"),
          "phone",
          row.get("phone"),
          "role",
          row.get("role"),
          "points",
          row.get("points"),
          "recycledKg",
          row.get("recycled_kg"),
          "isActive",
          row.get("is_active"),
          "createdAt",
          row.get("created_at")
        );
  }

  private Map<String, Object> product(Map<String, Object> r) {
    return map(
      "id",
      r.get("id"),
      "name",
      r.get("name"),
      "price",
      r.get("price"),
      "description",
      r.get("description"),
      "category",
      r.get("category"),
      "emoji",
      r.get("emoji"),
      "imageUrl",
      r.get("image_url"),
      "stockQuantity",
      r.get("stock_quantity"),
      "stockStatus",
      r.get("stock_status"),
      "isActive",
      r.get("is_active")
    );
  }

  private Map<String, Object> pickup(Map<String, Object> r) {
    return map(
      "id",
      r.get("id"),
      "userId",
      r.get("user_id"),
      "plasticType",
      r.get("plastic_type"),
      "quantity",
      r.get("quantity"),
      "description",
      r.get("description"),
      "houseLandmark",
      r.get("house_landmark"),
      "street",
      r.get("street"),
      "pincode",
      r.get("pincode"),
      "city",
      r.get("city"),
      "address",
      r.get("address"),
      "image",
      r.get("image_url"),
      "status",
      r.get("status"),
      "rewardPoints",
      r.get("reward_points"),
      "availableDates",
      parse(r.get("available_dates")),
      "slots",
      parse(r.get("slots")),
      "date",
      r.get("scheduled_date"),
      "slot",
      r.get("scheduled_slot"),
      "aiClassification",
      r.get("ai_classification"),
      "aiConfidence",
      r.get("ai_confidence"),
      "aiLabels",
      parse(r.get("ai_labels")),
      "aiScannedAt",
      r.get("ai_scanned_at"),
      "createdAt",
      r.get("created_at")
    );
  }

  private Object parse(Object x) {
    if (x == null) return List.of();
    try {
      return json.readValue(x.toString(), Object.class);
    } catch (Exception e) {
      return List.of();
    }
  }

  private Map<String, Object> map(Object... a) {
    Map<String, Object> m = new LinkedHashMap<>();
    for (int i = 0; i < a.length; i += 2) m.put((String) a[i], a[i + 1]);
    return m;
  }

  private List<Map<String, Object>> rows(String sql, Object... args) {
    return db.queryForList(Objects.requireNonNull(sql), args);
  }

  private Map<String, Object> one(String sql, Object... args) {
    List<Map<String, Object>> r = rows(sql, args);
    return r.isEmpty() ? null : r.get(0);
  }

  private long insert(String sql, Object... args) {
    KeyHolder kh = new GeneratedKeyHolder();
    db.update(c -> {
      PreparedStatement ps = c.prepareStatement(sql, new String[] { "id" });
      for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
      return Objects.requireNonNull(ps);
    }, kh);
    return Objects.requireNonNull(kh.getKey()).longValue();
  }

  private String token(Map<String, Object> u) {
    return Jwts.builder()
      .subject(String.valueOf(u.get("id")))
      .claim("role", u.get("role"))
      .issuedAt(new Date())
      .expiration(Date.from(Instant.now().plusSeconds(604800)))
      .signWith(jwtKey)
      .compact();
  }

  private void notify(long userId, String title, String message, String link) {
    db.update(
      "INSERT INTO notifications(user_id,title,message,link) VALUES(?,?,?,?)",
      userId,
      title,
      message,
      link
    );
  }

  private Map<String, Object> notification(Map<String, Object> r) {
    return map(
      "id",
      r.get("id"),
      "userId",
      r.get("user_id"),
      "title",
      r.get("title"),
      "message",
      r.get("message"),
      "link",
      r.get("link"),
      "read",
      r.get("is_read"),
      "createdAt",
      r.get("created_at")
    );
  }

  private Map<String, Object> order(Map<String, Object> r) {
    List<Map<String, Object>> items = rows(
      "SELECT product_id AS id,product_name AS name,unit_price AS price,quantity FROM order_items WHERE order_id=?",
      r.get("id")
    );
    return map(
      "id",
      r.get("id"),
      "userId",
      r.get("user_id"),
      "total",
      r.get("total_points"),
      "totalPoints",
      r.get("total_points"),
      "paymentMethod",
      r.get("payment_method"),
      "paymentStatus",
      r.get("payment_status"),
      "status",
      r.get("status"),
      "date",
      r.get("created_at"),
      "items",
      items
    );
  }

  private Map<String, Object> bootstrap(long userId) {
    Map<String, Object> u = one("SELECT * FROM users WHERE id=?", userId);
    boolean isAdmin = "admin".equals(u.get("role"));
    List<Map<String, Object>> users = isAdmin
      ? rows("SELECT * FROM users WHERE role='user' ORDER BY created_at DESC")
          .stream()
          .map(this::user)
          .toList()
      : List.of();
    List<Map<String, Object>> pickups = (
      isAdmin
        ? rows("SELECT * FROM pickups ORDER BY id DESC")
        : rows("SELECT * FROM pickups WHERE user_id=? ORDER BY id DESC", userId)
    )
      .stream()
      .map(this::pickup)
      .toList();
    List<Map<String, Object>> notifications = rows(
      "SELECT * FROM notifications WHERE user_id=? ORDER BY id DESC",
      userId
    )
      .stream()
      .map(this::notification)
      .toList();
    List<Map<String, Object>> orders = (
      isAdmin
        ? rows("SELECT * FROM orders ORDER BY id DESC")
        : rows("SELECT * FROM orders WHERE user_id=? ORDER BY id DESC", userId)
    )
      .stream()
      .map(this::order)
      .toList();
    List<Map<String, Object>> products = rows(
      "SELECT * FROM products WHERE is_active=TRUE ORDER BY id"
    )
      .stream()
      .map(this::product)
      .toList();
    return map(
      "user",
      user(u),
      "users",
      users,
      "pickups",
      pickups,
      "notifications",
      notifications,
      "orders",
      orders,
      "products",
      products
    );
  }

  @GetMapping("/health")
  public Map<String, Object> health() {
    return map("ok", true, "service", "RePlast Spring Boot API", "database", "mysql");
  }

  @PatchMapping("/profile")
  @Transactional
  public ResponseEntity<Map<String, Object>> updateProfile(
    @RequestBody Map<String, Object> body, HttpServletRequest request
  ) {
    long id = uid(request);
    Map<String, Object> current = meForProfile(id);
    String name = str(body, "name");
    String phone = str(body, "phone");
    String oldEmail = String.valueOf(current.get("email"));
    String email = body.containsKey("email") ? str(body, "email").toLowerCase(Locale.ROOT) : oldEmail;
    if (name.isBlank() || name.length() > 120 || phone.length() > 40) {
      return profileError("Check your name and phone number.");
    }
    if (!phone.isBlank() && (!phone.matches("[+0-9(). -]+") ||
        !phone.replaceAll("[^0-9]", "").matches("[0-9]{7,15}"))) {
      return profileError("Enter a phone number with 7 to 15 digits, or leave it blank.");
    }
    if (!oldEmail.equalsIgnoreCase(email)) {
      if ("admin".equals(current.get("role"))) return profileError("The administrator email is fixed.");
      if (email.length() > 190 || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
        return profileError("Enter a valid email address.");
      }
      if (!encoder.matches(str(body, "currentPassword"), String.valueOf(current.get("password_hash")))) {
        return profileError("Your current password is incorrect.");
      }
    }
    try {
      db.update("UPDATE users SET name=?, phone=?, email=? WHERE id=?", name, phone, email, id);
    } catch (org.springframework.dao.DuplicateKeyException conflict) {
      return profileError("That email is already in use.");
    }
    return ResponseEntity.ok(user(one("SELECT * FROM users WHERE id=?", id)));
  }

  private Map<String, Object> meForProfile(long id) {
    Map<String, Object> current = one("SELECT * FROM users WHERE id=? AND is_active=TRUE FOR UPDATE", id);
    if (current == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    return current;
  }

  private ResponseEntity<Map<String, Object>> profileError(String message) {
    return ResponseEntity.badRequest().body(map("message", message));
  }

  @PostMapping("/auth/signup")
  @ResponseStatus(HttpStatus.CREATED)
  public Map<String, Object> signup(@RequestBody Map<String, Object> b) {
    String name = str(b, "name"),
      email = str(b, "email").toLowerCase(Locale.ROOT),
      phone = str(b, "phone"),
      password = str(b, "password");
    if (
      name.isBlank() || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$") || password.length() < 8
    ) throw new ResponseStatusException(
      HttpStatus.BAD_REQUEST,
      "Name, valid email and password of at least 8 characters are required."
    );
    if (one("SELECT id FROM users WHERE email=?", email) != null) throw new ResponseStatusException(
      HttpStatus.CONFLICT,
      "An account with this email already exists."
    );
    long id = insert(
      "INSERT INTO users(name,email,phone,password_hash,role) VALUES(?,?,?,?,'user')",
      name,
      email,
      phone,
      encoder.encode(password)
    );
    Map<String, Object> u = user(one("SELECT * FROM users WHERE id=?", id));
    return map("token", token(u), "user", u, "bootstrap", bootstrap(id));
  }

  @PostMapping("/auth/login")
  public Map<String, Object> login(@RequestBody Map<String, Object> b) {
    String email = str(b, "email").toLowerCase(Locale.ROOT),
      password = str(b, "password");
    Map<String, Object> row = one("SELECT * FROM users WHERE email=? AND is_active=TRUE", email);
    if (
      row == null || !encoder.matches(password, String.valueOf(row.get("password_hash")))
    ) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
    Map<String, Object> u = user(row);
    return map(
      "token",
      token(u),
      "user",
      u,
      "bootstrap",
      bootstrap(((Number) u.get("id")).longValue())
    );
  }

  @GetMapping("/bootstrap")
  public Map<String, Object> bootstrap(HttpServletRequest r) {
    return bootstrap(uid(r));
  }

  @GetMapping("/products")
  public List<Map<String, Object>> products() {
    return rows("SELECT * FROM products WHERE is_active=TRUE ORDER BY id")
      .stream()
      .map(this::product)
      .toList();
  }

  @PostMapping("/pickups")
  @ResponseStatus(HttpStatus.CREATED)
  public Map<String, Object> addPickup(@RequestBody Map<String, Object> b, HttpServletRequest r) {
    String type = str(b, "plasticType"),
      desc = str(b, "description"),
      street = str(b, "street"),
      pin = str(b, "pincode"),
      city = str(b, "city"),
      landmark = str(b, "houseLandmark"),
      image = saveDataUrl(str(b, "image"));
    double qty = num(b.get("quantity"));
    if (
      type.isBlank() ||
      desc.isBlank() ||
      street.isBlank() ||
      !pin.matches("[0-9]{6}") ||
      city.isBlank() ||
      image.isBlank() ||
      qty <= 0
    ) throw new ResponseStatusException(
      HttpStatus.BAD_REQUEST,
      "Complete plastic details, street, valid pincode, city and uploaded image are required."
    );
    String address = String.join(
      ", ",
      Arrays.asList(landmark, street, city, pin)
        .stream()
        .filter(s -> s != null && !s.isBlank())
        .toList()
    );
    long id = insert(
      "INSERT INTO pickups(user_id,plastic_type,quantity,description,house_landmark,street,pincode,city,address,image_url) VALUES(?,?,?,?,?,?,?,?,?,?)",
      uid(r),
      type,
      qty,
      desc,
      landmark,
      street,
      pin,
      city,
      address,
      image
    );
    notify(
      uid(r),
      "Pickup request received",
      "Your recycling request has been submitted for review.",
      "/tracking"
    );
    return pickup(one("SELECT * FROM pickups WHERE id=?", id));
  }

  @PatchMapping("/pickups/{id}/ai")
  public Map<String, Object> ai(
    @PathVariable long id,
    @RequestBody Map<String, Object> b,
    HttpServletRequest r
  ) {
    admin(r);
    Map<String, Object> p = one("SELECT * FROM pickups WHERE id=?", id);
    if (p == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pickup not found.");
    String classification = str(b, "classification");
    if (classification.isBlank()) classification = str(b, "aiClassification");
    Object labels = b.getOrDefault("labels", b.getOrDefault("aiLabels", List.of()));
    String labelsJson = toJson(labels);
    db.update(
      "UPDATE pickups SET ai_classification=?,ai_confidence=?,ai_labels=?,ai_scanned_at=? WHERE id=?",
      classification,
      num(b.getOrDefault("confidence", b.get("aiConfidence"))),
      labelsJson,
      Instant.now().toString(),
      id
    );
    return pickup(one("SELECT * FROM pickups WHERE id=?", id));
  }

  @PostMapping("/pickups/{id}/approve")
  public Map<String, Object> approve(
    @PathVariable long id,
    @RequestBody Map<String, Object> b,
    HttpServletRequest r
  ) {
    admin(r);
    Map<String, Object> p = one("SELECT * FROM pickups WHERE id=?", id);
    if (p == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pickup not found.");
    if (
      !"plastic".equalsIgnoreCase(String.valueOf(p.get("ai_classification")))
    ) throw new ResponseStatusException(
      HttpStatus.BAD_REQUEST,
      "Scan image and classify as plastic before approval."
    );
    List<?> dates = list(b.get("availableDates")),
      slots = list(b.get("slots"));
    if (dates.isEmpty() || slots.isEmpty()) throw new ResponseStatusException(
      HttpStatus.BAD_REQUEST,
      "At least one available date and time slot are required."
    );
    db.update(
      "UPDATE pickups SET status='approved',reward_points=?,available_dates=?,slots=? WHERE id=?",
      Math.max(0, (int) num(b.get("rewardPoints"))),
      toJson(dates),
      toJson(slots),
      id
    );
    notify(
      ((Number) p.get("user_id")).longValue(),
      "Pickup approved",
      "Your pickup request was approved. Select a schedule.",
      "/schedule"
    );
    return pickup(one("SELECT * FROM pickups WHERE id=?", id));
  }

  @PostMapping("/pickups/{id}/reject")
  public Map<String, Object> reject(@PathVariable long id, HttpServletRequest r) {
    admin(r);
    Map<String, Object> p = one("SELECT * FROM pickups WHERE id=?", id);
    if (p == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pickup not found.");
    db.update("UPDATE pickups SET status='rejected' WHERE id=?", id);
    notify(
      ((Number) p.get("user_id")).longValue(),
      "Pickup request rejected",
      "Your pickup request was rejected. Please review the image and submit a new request.",
      "/pickup"
    );
    return pickup(one("SELECT * FROM pickups WHERE id=?", id));
  }

  @PostMapping("/pickups/{id}/schedule")
  public Map<String, Object> schedule(
    @PathVariable long id,
    @RequestBody Map<String, Object> b,
    HttpServletRequest r
  ) {
    Map<String, Object> p = one("SELECT * FROM pickups WHERE id=?", id);
    if (p == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pickup not found.");
    if (
      !"admin".equals(me(r).get("role")) && ((Number) p.get("user_id")).longValue() != uid(r)
    ) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot schedule this pickup.");
    if (!"approved".equals(p.get("status"))) throw new ResponseStatusException(
      HttpStatus.BAD_REQUEST,
      "Only approved pickups can be scheduled."
    );
    String date = str(b, "date"),
      slot = str(b, "slot");
    if (
      !list(parse(p.get("available_dates"))).contains(date) ||
      !list(parse(p.get("slots"))).contains(slot)
    ) throw new ResponseStatusException(
      HttpStatus.BAD_REQUEST,
      "Choose one of the available dates and slots."
    );
    db.update(
      "UPDATE pickups SET status='scheduled',scheduled_date=?,scheduled_slot=? WHERE id=?",
      date,
      slot,
      id
    );
    db.update(
      "INSERT INTO schedules(pickup_id,user_id,scheduled_date,time_slot,status) VALUES(?,?,?,?,'scheduled') ON DUPLICATE KEY UPDATE scheduled_date=VALUES(scheduled_date),time_slot=VALUES(time_slot),status='scheduled'",
      id,
      p.get("user_id"),
      date,
      slot
    );
    notify(
      ((Number) p.get("user_id")).longValue(),
      "Pickup scheduled",
      "Your pickup is scheduled for " + date + " · " + slot + ".",
      "/tracking"
    );
    return pickup(one("SELECT * FROM pickups WHERE id=?", id));
  }

  @PatchMapping("/pickups/{id}/status")
  @Transactional
  public Map<String, Object> status(
    @PathVariable long id,
    @RequestBody Map<String, Object> b,
    HttpServletRequest r
  ) {
    admin(r);
    String status = str(b, "status");
    if (
      !List.of("picked", "recycled", "rejected").contains(status)
    ) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid status.");
    Map<String, Object> p = one("SELECT * FROM pickups WHERE id=?", id);
    if (p == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pickup not found.");
    db.update("UPDATE pickups SET status=? WHERE id=?", status, id);
    if ("picked".equals(status)) db.update(
      "UPDATE schedules SET status='picked' WHERE pickup_id=?",
      id
    );
    if (
      "recycled".equals(status) &&
      one(
        "SELECT id FROM reward_transactions WHERE pickup_id=? AND reason='Recycling completed'",
        id
      ) == null
    ) {
      int pts = ((Number) p.get("reward_points")).intValue();
      long userId = ((Number) p.get("user_id")).longValue();
      db.update(
        "UPDATE users SET points=points+?,recycled_kg=recycled_kg+? WHERE id=?",
        pts,
        p.get("quantity"),
        userId
      );
      db.update(
        "INSERT INTO reward_transactions(user_id,pickup_id,points_delta,reason) VALUES(?,?,?,'Recycling completed')",
        userId,
        id,
        pts
      );
      db.update("UPDATE schedules SET status='recycled' WHERE pickup_id=?", id);
      notify(userId, "Rewards added", pts + " points were added to your Eco Wallet.", "/rewards");
    }
    return pickup(one("SELECT * FROM pickups WHERE id=?", id));
  }

  @PatchMapping("/notifications/read")
  public Map<String, Object> readNotifications(HttpServletRequest r) {
    db.update("UPDATE notifications SET is_read=TRUE WHERE user_id=?", uid(r));
    return map("ok", true);
  }

  @PostMapping("/orders")
  @Transactional
  public Map<String, Object> order(@RequestBody Map<String, Object> b, HttpServletRequest r) {
    List<?> items = list(b.get("items"));
    if (items.isEmpty()) throw new ResponseStatusException(
      HttpStatus.BAD_REQUEST,
      "Cart is empty."
    );
    record OrderLine(Map<String, Object> product, int quantity) {}
    List<OrderLine> chosen = new ArrayList<>();
    int total = 0;
    for (Object obj : items) {
      if (!(obj instanceof Map<?, ?> it)) continue;
      long pid = (long) num(it.get("id"));
      int qty = (int) num(it.get("quantity"));
      Map<String, Object> p = one(
        "SELECT * FROM products WHERE id=? AND is_active=TRUE AND stock_status<>'OUT_OF_STOCK' FOR UPDATE",
        pid
      );
      if (
        p == null || qty < 1 || qty > 100 || ((Number) p.get("stock_quantity")).intValue() < qty
      ) throw new ResponseStatusException(
        HttpStatus.BAD_REQUEST,
        "Product unavailable or stock quantity insufficient."
      );
      chosen.add(new OrderLine(p, qty));
      total += ((Number) p.get("price")).intValue() * qty;
    }
    if (chosen.isEmpty()) throw new ResponseStatusException(
      HttpStatus.BAD_REQUEST,
      "Cart has no valid products."
    );
    Map<String, Object> u = one("SELECT * FROM users WHERE id=? FOR UPDATE", uid(r));
    if (((Number) u.get("points")).intValue() < total) throw new ResponseStatusException(
      HttpStatus.BAD_REQUEST,
      "Insufficient reward points."
    );
    long orderId = insert(
      "INSERT INTO orders(user_id,total_points,payment_method,payment_status,status) VALUES(?,?, 'Reward Points','paid','confirmed')",
      uid(r),
      total
    );
    for (OrderLine line : chosen) {
      Map<String, Object> p = line.product();
      int qty = line.quantity();
      db.update(
        "INSERT INTO order_items(order_id,product_id,product_name,unit_price,quantity) VALUES(?,?,?,?,?)",
        orderId,
        p.get("id"),
        p.get("name"),
        p.get("price"),
        qty
      );
      int remaining = ((Number) p.get("stock_quantity")).intValue() - qty;
      db.update(
        "UPDATE products SET stock_quantity=?,stock_status=? WHERE id=?",
        remaining,
        remaining == 0 ? "OUT_OF_STOCK" : "IN_STOCK",
        p.get("id")
      );
    }
    db.update("UPDATE users SET points=points-? WHERE id=?", total, uid(r));
    db.update(
      "INSERT INTO reward_transactions(user_id,order_id,points_delta,reason) VALUES(?,?,?,'Eco Shop purchase')",
      uid(r),
      orderId,
      -total
    );
    return order(one("SELECT * FROM orders WHERE id=?", orderId));
  }

  @GetMapping("/history")
  public List<Map<String, Object>> history(HttpServletRequest r) {
    return rows("SELECT * FROM reward_transactions WHERE user_id=? ORDER BY id DESC", uid(r))
      .stream()
      .map(x ->
        map(
          "id",
          x.get("id"),
          "userId",
          x.get("user_id"),
          "pickupId",
          x.get("pickup_id"),
          "orderId",
          x.get("order_id"),
          "pointsDelta",
          x.get("points_delta"),
          "reason",
          x.get("reason"),
          "createdAt",
          x.get("created_at")
        )
      )
      .toList();
  }

  @GetMapping("/admin/users")
  public List<Map<String, Object>> adminUsers(HttpServletRequest r) {
    admin(r);
    return rows("SELECT * FROM users WHERE role='user' ORDER BY created_at DESC")
      .stream()
      .map(this::user)
      .toList();
  }

  @PatchMapping("/admin/users/{id}")
  public Map<String, Object> updateUser(
    @PathVariable long id,
    @RequestBody Map<String, Object> b,
    HttpServletRequest r
  ) {
    admin(r);
    Map<String, Object> old = one("SELECT * FROM users WHERE id=? AND role='user'", id);
    if (old == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found.");
    if (b.get("isActive") instanceof Boolean active) db.update(
      "UPDATE users SET is_active=? WHERE id=?",
      active,
      id
    );
    if (b.containsKey("points")) {
      int points = (int) num(b.get("points"));
      if (points < 0) throw new ResponseStatusException(
        HttpStatus.BAD_REQUEST,
        "Points must be non-negative."
      );
      int delta = points - ((Number) old.get("points")).intValue();
      db.update("UPDATE users SET points=? WHERE id=?", points, id);
      if (delta != 0) db.update(
        "INSERT INTO reward_transactions(user_id,points_delta,reason) VALUES(?,?,'Admin reward balance adjustment')",
        id,
        delta
      );
    }
    return user(one("SELECT * FROM users WHERE id=?", id));
  }

  @DeleteMapping("/admin/users/{id}")
  public Map<String, Object> deleteUser(@PathVariable long id, HttpServletRequest r) {
    admin(r);
    int n = db.update("DELETE FROM users WHERE id=? AND role='user'", id);
    if (n == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found.");
    return map("ok", true);
  }

  @GetMapping("/admin/schedules")
  public List<Map<String, Object>> schedules(HttpServletRequest r) {
    admin(r);
    return rows(
      "SELECT id,pickup_id AS pickupId,user_id AS userId,scheduled_date AS date,time_slot AS slot,status,created_at AS createdAt FROM schedules ORDER BY scheduled_date,time_slot"
    );
  }

  @GetMapping("/admin/history")
  public List<Map<String, Object>> adminHistory(HttpServletRequest r) {
    admin(r);
    return rows(
      "SELECT rt.id,rt.user_id AS userId,u.name AS userName,u.email AS userEmail,rt.pickup_id AS pickupId,rt.order_id AS orderId,rt.points_delta AS pointsDelta,rt.reason,rt.created_at AS createdAt FROM reward_transactions rt JOIN users u ON u.id=rt.user_id ORDER BY rt.id DESC"
    );
  }

  @GetMapping("/admin/products")
  public List<Map<String, Object>> allProducts(HttpServletRequest r) {
    admin(r);
    return rows("SELECT * FROM products ORDER BY created_at DESC")
      .stream()
      .map(this::product)
      .toList();
  }

  @PostMapping(value = "/admin/products", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  public Map<String, Object> createProduct(
    @RequestParam String name,
    @RequestParam int price,
    @RequestParam(defaultValue = "") String description,
    @RequestParam(defaultValue = "Eco Products") String category,
    @RequestParam(defaultValue = "♻️") String emoji,
    @RequestParam(defaultValue = "0") int stockQuantity,
    @RequestParam(defaultValue = "IN_STOCK") String stockStatus,
    @RequestPart(required = false) MultipartFile image,
    HttpServletRequest r
  ) {
    admin(r);
    if (name.isBlank() || price <= 0 || stockQuantity < 0) throw new ResponseStatusException(
      HttpStatus.BAD_REQUEST,
      "Name, positive price and non-negative stock are required."
    );
    if (
      !List.of("IN_STOCK", "LOW_STOCK", "OUT_OF_STOCK").contains(stockStatus)
    ) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid stock status.");
    if (stockQuantity == 0) stockStatus = "OUT_OF_STOCK";
    String imageUrl = saveImage(image);
    long id = insert(
      "INSERT INTO products(name,price,description,category,emoji,image_url,stock_quantity,stock_status) VALUES(?,?,?,?,?,?,?,?)",
      name.trim(),
      price,
      description,
      category,
      emoji,
      imageUrl,
      stockQuantity,
      stockStatus
    );
    return product(one("SELECT * FROM products WHERE id=?", id));
  }

  @PatchMapping(value = "/admin/products/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public Map<String, Object> updateProductForm(
    @PathVariable long id,
    @RequestParam(required = false) String name,
    @RequestParam(required = false) Integer price,
    @RequestParam(required = false) String description,
    @RequestParam(required = false) String category,
    @RequestParam(required = false) String emoji,
    @RequestParam(required = false) Integer stockQuantity,
    @RequestParam(required = false) String stockStatus,
    @RequestParam(required = false) Boolean isActive,
    @RequestPart(required = false) MultipartFile image,
    HttpServletRequest r
  ) {
    admin(r);
    Map<String, Object> old = one("SELECT * FROM products WHERE id=?", id);
    if (old == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found.");
    String url =
      image != null && !image.isEmpty() ? saveImage(image) : (String) old.get("image_url");
    String nm = name == null ? (String) old.get("name") : name;
    int pr = price == null ? ((Number) old.get("price")).intValue() : price;
    String desc = description == null ? (String) old.get("description") : description;
    String cat = category == null ? (String) old.get("category") : category;
    String em = emoji == null ? (String) old.get("emoji") : emoji;
    int stock =
      stockQuantity == null ? ((Number) old.get("stock_quantity")).intValue() : stockQuantity;
    if (pr <= 0 || stock < 0) throw new ResponseStatusException(
      HttpStatus.BAD_REQUEST,
      "Price must be positive and stock cannot be negative."
    );
    String ss = stockStatus == null ? (stock == 0 ? "OUT_OF_STOCK" : "IN_STOCK") : stockStatus;
    if (
      !List.of("IN_STOCK", "LOW_STOCK", "OUT_OF_STOCK").contains(ss)
    ) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid stock status.");
    if (stock == 0) ss = "OUT_OF_STOCK";
    db.update(
      "UPDATE products SET name=?,price=?,description=?,category=?,emoji=?,image_url=?,stock_quantity=?,stock_status=?,is_active=? WHERE id=?",
      nm,
      pr,
      desc,
      cat,
      em,
      url,
      stock,
      ss,
      isActive == null ? old.get("is_active") : isActive,
      id
    );
    return product(one("SELECT * FROM products WHERE id=?", id));
  }

  @PatchMapping("/admin/products/{id}")
  public Map<String, Object> updateProductJson(
    @PathVariable long id,
    @RequestBody Map<String, Object> b,
    HttpServletRequest r
  ) {
    admin(r);
    Map<String, Object> old = one("SELECT * FROM products WHERE id=?", id);
    if (old == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found.");
    String name = b.containsKey("name") ? str(b, "name") : String.valueOf(old.get("name"));
    int price = b.containsKey("price")
      ? (int) num(b.get("price"))
      : ((Number) old.get("price")).intValue();
    String desc = b.containsKey("description")
      ? str(b, "description")
      : String.valueOf(old.get("description"));
    String cat = b.containsKey("category")
      ? str(b, "category")
      : String.valueOf(old.get("category"));
    String emoji = b.containsKey("emoji") ? str(b, "emoji") : String.valueOf(old.get("emoji"));
    int stock = b.containsKey("stockQuantity")
      ? (int) num(b.get("stockQuantity"))
      : ((Number) old.get("stock_quantity")).intValue();
    String status = b.containsKey("stockStatus")
      ? str(b, "stockStatus")
      : stock == 0
        ? "OUT_OF_STOCK"
        : "IN_STOCK";
    if (
      !List.of("IN_STOCK", "LOW_STOCK", "OUT_OF_STOCK").contains(status)
    ) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid stock status.");
    if (stock == 0) status = "OUT_OF_STOCK";
    boolean active = b.containsKey("isActive")
      ? Boolean.parseBoolean(String.valueOf(b.get("isActive")))
      : Boolean.TRUE.equals(old.get("is_active")) ||
        (old.get("is_active") instanceof Number n && n.intValue() != 0);
    db.update(
      "UPDATE products SET name=?,price=?,description=?,category=?,emoji=?,stock_quantity=?,stock_status=?,is_active=? WHERE id=?",
      name,
      price,
      desc,
      cat,
      emoji,
      stock,
      status,
      active,
      id
    );
    return product(one("SELECT * FROM products WHERE id=?", id));
  }

  @PatchMapping("/admin/products/{id}/stock")
  public Map<String, Object> stock(
    @PathVariable long id,
    @RequestBody Map<String, Object> b,
    HttpServletRequest r
  ) {
    admin(r);
    String status = str(b, "stockStatus");
    int qty = (int) num(b.getOrDefault("stockQuantity", 0));
    if (qty < 0) throw new ResponseStatusException(
      HttpStatus.BAD_REQUEST,
      "Stock quantity cannot be negative."
    );
    if (
      !List.of("IN_STOCK", "OUT_OF_STOCK", "LOW_STOCK").contains(status)
    ) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid stock status.");
    if (qty == 0) status = "OUT_OF_STOCK";
    int changed = db.update(
      "UPDATE products SET stock_quantity=?,stock_status=? WHERE id=?",
      qty,
      status,
      id
    );
    if (changed == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found.");
    return product(one("SELECT * FROM products WHERE id=?", id));
  }

  @DeleteMapping("/admin/products/{id}")
  public Map<String, Object> deleteProduct(@PathVariable long id, HttpServletRequest r) {
    admin(r);
    int n = db.update("UPDATE products SET is_active=FALSE WHERE id=?", id);
    if (n == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found.");
    return map("ok", true, "message", "Product archived; historical orders are preserved.");
  }

  private String saveDataUrl(String data) {
    if (data == null || data.isBlank()) return "";
    if (!data.startsWith("data:image/")) return data;
    try {
      int comma = data.indexOf(',');
      if (comma < 0) throw new IllegalArgumentException();
      String meta = data.substring(0, comma);
      String ext = meta.contains("image/png")
        ? ".png"
        : meta.contains("image/webp")
          ? ".webp"
          : meta.contains("image/gif")
            ? ".gif"
            : ".jpg";
      byte[] bytes = Base64.getDecoder().decode(data.substring(comma + 1));
      if (bytes.length > 8 * 1024 * 1024) throw new ResponseStatusException(
        HttpStatus.BAD_REQUEST,
        "Image must be 8 MB or smaller."
      );
      String filename = UUID.randomUUID() + ext;
      Path dir = Path.of(uploadDir);
      Files.createDirectories(dir);
      Files.write(dir.resolve(filename), bytes);
      return "/uploads/" + filename;
    } catch (ResponseStatusException e) {
      throw e;
    } catch (Exception e) {
      throw new ResponseStatusException(
        HttpStatus.BAD_REQUEST,
        "Uploaded image could not be processed."
      );
    }
  }

  private String saveImage(MultipartFile file) {
    if (file == null || file.isEmpty()) return "";
    String content = Optional.ofNullable(file.getContentType()).orElse("");
    if (
      !List.of("image/jpeg", "image/png", "image/webp", "image/gif").contains(content)
    ) throw new ResponseStatusException(
      HttpStatus.BAD_REQUEST,
      "Upload JPG, PNG, WEBP or GIF images only."
    );
    if (file.getSize() > 8 * 1024 * 1024) throw new ResponseStatusException(
      HttpStatus.BAD_REQUEST,
      "Image must be 8 MB or smaller."
    );
    String ext = switch (content) {
      case "image/jpeg" -> ".jpg";
      case "image/png" -> ".png";
      case "image/webp" -> ".webp";
      default -> ".gif";
    };
    String filename = UUID.randomUUID() + ext;
    try {
      Path dir = Path.of(uploadDir);
      Files.createDirectories(dir);
      file.transferTo(Objects.requireNonNull(dir.resolve(filename)));
      return "/uploads/" + filename;
    } catch (Exception e) {
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Image upload failed.");
    }
  }

  private String str(Map<String, Object> b, String k) {
    Object v = b.get(k);
    return v == null ? "" : String.valueOf(v).trim();
  }

  private double num(Object o) {
    try {
      return Double.parseDouble(String.valueOf(o));
    } catch (Exception e) {
      return 0;
    }
  }

  private List<?> list(Object o) {
    return o instanceof List<?> l ? l : List.of();
  }

  private String toJson(Object o) {
    try {
      return json.writeValueAsString(o == null ? List.of() : o);
    } catch (Exception e) {
      return "[]";
    }
  }
}
