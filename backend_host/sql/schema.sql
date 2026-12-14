-- =====================================================================
-- همیار روستا (Hamyar Roosta) — Secure MySQL 8 / MariaDB Schema
-- Charset: utf8mb4 (Full Persian support)
-- Security: Hashed passwords only, hashed API bearer tokens, private
-- driver license storage outside webroot, foreign-key cascading delete
-- =====================================================================

CREATE DATABASE IF NOT EXISTS hamyar_roosta
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_persian_ci;

USE hamyar_roosta;

-- 1. Dynamic App & Site Settings (editable from Admin Panel)
CREATE TABLE IF NOT EXISTS app_settings (
  id TINYINT UNSIGNED NOT NULL PRIMARY KEY DEFAULT 1,
  app_name VARCHAR(80) NOT NULL DEFAULT 'همیار روستا',
  welcome_subtitle VARCHAR(255) NOT NULL DEFAULT 'نیازمندی‌ها، حمل‌ونقل و نوبت پزشک روستاهای همجوار',
  primary_color CHAR(7) NOT NULL DEFAULT '#B84A27',
  privacy_policy TEXT NOT NULL,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_persian_ci;

INSERT INTO app_settings (id, app_name, welcome_subtitle, primary_color, privacy_policy)
VALUES (
  1,
  'همیار روستا',
  'نیازمندی‌ها، حمل‌ونقل و نوبت پزشک روستاهای همجوار',
  '#B84A27',
  'اطلاعات کاربران فقط برای ارائه خدمات محلی استفاده می‌شود. رمزهای عبور به صورت هش‌شده نگهداری می‌شوند و تصویر گواهینامه رانندگان کاملاً خصوصی است و فقط توسط مدیر قابل بررسی است. هر کاربر می‌تواند هر زمان حساب خود را به طور کامل حذف کند.'
) ON DUPLICATE KEY UPDATE id = id;

-- 2. Villages (editable by Admin)
CREATE TABLE IF NOT EXISTS villages (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(80) NOT NULL UNIQUE,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_persian_ci;

INSERT IGNORE INTO villages (name) VALUES
  ('روستای بالا'),
  ('روستای پایین'),
  ('چشمه‌سار'),
  ('باغستان'),
  ('گندم‌زار');

-- 3. Categories (6 core rural categories, editable by Admin, no subcategories)
CREATE TABLE IF NOT EXISTS categories (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(80) NOT NULL UNIQUE,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  is_active TINYINT(1) NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_persian_ci;

INSERT IGNORE INTO categories (name, sort_order) VALUES
  ('کشاورزی و دامداری', 1),
  ('گوشت و خوراکی', 2),
  ('مغازه‌ها', 3),
  ('تعمیرات و ساختمان', 4),
  ('پزشک و سلامت', 5),
  ('حمل‌ونقل', 6);

-- 4. Users (Name + Iranian Mobile + Strong Password Hash)
CREATE TABLE IF NOT EXISTS users (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  full_name VARCHAR(100) NOT NULL,
  phone VARCHAR(15) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_users_phone (phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_persian_ci;

-- 5. API Bearer Tokens (Only SHA-256 hash stored in DB)
CREATE TABLE IF NOT EXISTS api_tokens (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT UNSIGNED NOT NULL,
  token_hash CHAR(64) NOT NULL UNIQUE,
  expires_at DATETIME NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_tokens_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  INDEX idx_tokens_exp (expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_persian_ci;

-- 6. Classified Listings (Free-form title/description, admin approval)
CREATE TABLE IF NOT EXISTS listings (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT UNSIGNED NOT NULL,
  title VARCHAR(150) NOT NULL,
  description TEXT NOT NULL,
  price_toman BIGINT UNSIGNED NULL,
  village VARCHAR(80) NOT NULL,
  category_name VARCHAR(80) NOT NULL,
  photo_path VARCHAR(255) NULL,
  status ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_listings_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  INDEX idx_listings_filter (status, village, category_name, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_persian_ci;

-- 7. Transport Drivers (Face photo public; License photo stored strictly in PRIVATE directory)
CREATE TABLE IF NOT EXISTS drivers (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT UNSIGNED NOT NULL UNIQUE,
  vehicle_type ENUM('MOTOR', 'CAR', 'PICKUP') NOT NULL,
  villages_text VARCHAR(255) NOT NULL,
  face_photo_path VARCHAR(255) NULL,
  license_private_file VARCHAR(255) NOT NULL,
  status ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_drivers_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  INDEX idx_drivers_status (status, vehicle_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_persian_ci;

-- 8. Transport & Shop Delivery Requests
CREATE TABLE IF NOT EXISTS transport_requests (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  requester_id BIGINT UNSIGNED NOT NULL,
  origin VARCHAR(160) NOT NULL,
  destination VARCHAR(160) NOT NULL,
  cargo_type VARCHAR(100) NOT NULL,
  vehicle_type ENUM('MOTOR', 'CAR', 'PICKUP') NOT NULL,
  scheduled_time VARCHAR(80) NOT NULL,
  notes VARCHAR(400) NOT NULL DEFAULT '',
  status ENUM('OPEN', 'ACCEPTED', 'COMPLETED') NOT NULL DEFAULT 'OPEN',
  accepted_driver_user_id BIGINT UNSIGNED NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_treq_requester FOREIGN KEY (requester_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT fk_treq_driver FOREIGN KEY (accepted_driver_user_id) REFERENCES users(id) ON DELETE SET NULL,
  INDEX idx_treq_status (status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_persian_ci;

-- 9. Doctors & Clinic Profiles (Admin approval required)
CREATE TABLE IF NOT EXISTS doctors (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT UNSIGNED NOT NULL UNIQUE,
  specialty VARCHAR(120) NOT NULL,
  village VARCHAR(80) NOT NULL,
  clinic_address VARCHAR(255) NOT NULL,
  medical_code VARCHAR(40) NOT NULL,
  working_days VARCHAR(160) NOT NULL,
  status ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_doctors_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  INDEX idx_doctors_status (status, village)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_persian_ci;

-- 10. Doctor Appointment Slots (Atomic single booking)
CREATE TABLE IF NOT EXISTS doctor_slots (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  doctor_id BIGINT UNSIGNED NOT NULL,
  day_label VARCHAR(50) NOT NULL,
  time_label VARCHAR(30) NOT NULL,
  is_booked TINYINT(1) NOT NULL DEFAULT 0,
  booked_by_user_id BIGINT UNSIGNED NULL,
  patient_note VARCHAR(255) NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_slots_doctor FOREIGN KEY (doctor_id) REFERENCES doctors(id) ON DELETE CASCADE,
  CONSTRAINT fk_slots_user FOREIGN KEY (booked_by_user_id) REFERENCES users(id) ON DELETE SET NULL,
  INDEX idx_slots_doc (doctor_id, is_booked)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_persian_ci;

-- 11. In-App Buyer-Seller Chat Messages
CREATE TABLE IF NOT EXISTS chat_messages (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  thread_key VARCHAR(120) NOT NULL,
  listing_id BIGINT UNSIGNED NOT NULL,
  seller_user_id BIGINT UNSIGNED NOT NULL,
  buyer_user_id BIGINT UNSIGNED NOT NULL,
  sender_user_id BIGINT UNSIGNED NOT NULL,
  body VARCHAR(1000) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_chat_listing FOREIGN KEY (listing_id) REFERENCES listings(id) ON DELETE CASCADE,
  CONSTRAINT fk_chat_seller FOREIGN KEY (seller_user_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT fk_chat_buyer FOREIGN KEY (buyer_user_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT fk_chat_sender FOREIGN KEY (sender_user_id) REFERENCES users(id) ON DELETE CASCADE,
  INDEX idx_chat_thread (thread_key, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_persian_ci;

-- 12. Separate Admin Accounts (No hardcoded default passwords; claimed on first run)
CREATE TABLE IF NOT EXISTS admin_accounts (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(60) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  failed_attempts SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  locked_until DATETIME NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_persian_ci;

-- 13. Admin Audit Log
CREATE TABLE IF NOT EXISTS audit_logs (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  admin_username VARCHAR(60) NOT NULL,
  action_type VARCHAR(60) NOT NULL,
  target_info VARCHAR(255) NOT NULL,
  ip_address VARCHAR(45) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_persian_ci;
