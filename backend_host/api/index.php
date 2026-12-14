<?php
declare(strict_types=1);

require_once __DIR__ . '/bootstrap.php';
enforce_https();

$method = $_SERVER['REQUEST_METHOD'] ?? 'GET';
$route  = trim((string)($_GET['route'] ?? ''), '/');
$input  = json_decode((string)file_get_contents('php://input'), true);
if (!is_array($input)) {
    $input = [];
}

try {
    // 1. Dynamic App & Website Config (Admin editable)
    if ($route === 'config' && $method === 'GET') {
        $settings = db()->query('SELECT app_name, welcome_subtitle, primary_color, privacy_policy FROM app_settings WHERE id = 1')->fetch() ?: [];
        $villages = db()->query('SELECT name FROM villages WHERE is_active = 1 ORDER BY id ASC')->fetchAll(PDO::FETCH_COLUMN);
        $categories = db()->query('SELECT name FROM categories WHERE is_active = 1 ORDER BY sort_order ASC, id ASC')->fetchAll(PDO::FETCH_COLUMN);
        json_out([
            'app_name' => $settings['app_name'] ?? 'همیار روستا',
            'welcome_subtitle' => $settings['welcome_subtitle'] ?? '',
            'primary_color' => $settings['primary_color'] ?? '#B84A27',
            'privacy_policy' => $settings['privacy_policy'] ?? '',
            'villages' => $villages,
            'categories' => $categories,
        ]);
    }

    // 2. Register (Name + Mobile + Hashed Password)
    if ($route === 'auth/register' && $method === 'POST') {
        $name  = trim((string)($input['full_name'] ?? ''));
        $phone = normalize_digits((string)($input['phone'] ?? ''));
        $pass  = (string)($input['password'] ?? '');

        if (mb_strlen($name) < 2 || mb_strlen($name) > 100) {
            json_out(['ok' => false, 'message' => 'نام باید بین ۲ تا ۱۰۰ کاراکتر باشد.'], 422);
        }
        if (!valid_iran_phone($phone)) {
            json_out(['ok' => false, 'message' => 'شماره موبایل معتبر وارد کنید (09XXXXXXXXX).'], 422);
        }
        if (strlen($pass) < 6) {
            json_out(['ok' => false, 'message' => 'رمز عبور باید حداقل ۶ کاراکتر باشد.'], 422);
        }

        $check = db()->prepare('SELECT id FROM users WHERE phone = ? LIMIT 1');
        $check->execute([$phone]);
        if ($check->fetch()) {
            json_out(['ok' => false, 'message' => 'این شماره موبایل قبلاً ثبت‌نام شده است.'], 409);
        }

        $hash = hash_password_secure($pass);
        $ins = db()->prepare('INSERT INTO users (full_name, phone, password_hash) VALUES (?, ?, ?)');
        $ins->execute([$name, $phone, $hash]);
        $uid = (int)db()->lastInsertId();

        $rawToken = bin2hex(random_bytes(32));
        $tok = db()->prepare('INSERT INTO api_tokens (user_id, token_hash, expires_at) VALUES (?, ?, DATE_ADD(NOW(), INTERVAL 30 DAY))');
        $tok->execute([$uid, hash('sha256', $rawToken)]);

        json_out(['ok' => true, 'token' => $rawToken, 'user_id' => $uid, 'full_name' => $name, 'phone' => $phone], 201);
    }

    // 3. Login
    if ($route === 'auth/login' && $method === 'POST') {
        $phone = normalize_digits((string)($input['phone'] ?? ''));
        $pass  = (string)($input['password'] ?? '');

        $stmt = db()->prepare('SELECT id, full_name, phone, password_hash FROM users WHERE phone = ? LIMIT 1');
        $stmt->execute([$phone]);
        $user = $stmt->fetch();

        if (!$user || !password_verify($pass, (string)$user['password_hash'])) {
            json_out(['ok' => false, 'message' => 'شماره موبایل یا رمز عبور اشتباه است.'], 401);
        }

        $rawToken = bin2hex(random_bytes(32));
        $tok = db()->prepare('INSERT INTO api_tokens (user_id, token_hash, expires_at) VALUES (?, ?, DATE_ADD(NOW(), INTERVAL 30 DAY))');
        $tok->execute([(int)$user['id'], hash('sha256', $rawToken)]);

        json_out([
            'ok' => true,
            'token' => $rawToken,
            'user_id' => (int)$user['id'],
            'full_name' => $user['full_name'],
            'phone' => $user['phone'],
        ]);
    }

    // 4. Permanent Account Deletion (deletes user + private license file + cascading rows)
    if ($route === 'auth/account' && $method === 'DELETE') {
        $user = require_auth_user();
        $drv = db()->prepare('SELECT license_private_file FROM drivers WHERE user_id = ?');
        $drv->execute([(int)$user['id']]);
        if ($row = $drv->fetch()) {
            $privFile = dirname(__DIR__) . '/private_docs/' . basename((string)$row['license_private_file']);
            if (is_file($privFile)) {
                @unlink($privFile);
            }
        }
        $del = db()->prepare('DELETE FROM users WHERE id = ?');
        $del->execute([(int)$user['id']]);
        json_out(['ok' => true, 'message' => 'حساب کاربری و تمام اطلاعات حذف شد.']);
    }

    // 5. Public Classifieds Feed (No login required! Shows APPROVED ads only)
    if ($route === 'listings' && $method === 'GET') {
        $q = trim((string)($_GET['q'] ?? ''));
        $village = trim((string)($_GET['village'] ?? ''));
        $cat = trim((string)($_GET['category'] ?? ''));

        $sql = 'SELECT l.id, l.user_id, u.full_name AS seller_name, u.phone AS seller_phone,
                       l.title, l.description, l.price_toman, l.village, l.category_name,
                       l.photo_path AS photo_url, l.status, l.created_at
                FROM listings l
                JOIN users u ON u.id = l.user_id
                WHERE l.status = "APPROVED"';
        $params = [];
        if ($q !== '') {
            $sql .= ' AND (l.title LIKE ? OR l.description LIKE ?)';
            $params[] = "%{$q}%";
            $params[] = "%{$q}%";
        }
        if ($village !== '') {
            $sql .= ' AND l.village = ?';
            $params[] = $village;
        }
        if ($cat !== '') {
            $sql .= ' AND l.category_name = ?';
            $params[] = $cat;
        }
        $sql .= ' ORDER BY l.created_at DESC LIMIT 100';

        $stmt = db()->prepare($sql);
        $stmt->execute($params);
        json_out($stmt->fetchAll());
    }

    // 6. Create Listing (Requires Auth; starts PENDING for Admin approval)
    if ($route === 'listings' && $method === 'POST') {
        $user = require_auth_user();
        $title = trim((string)($input['title'] ?? ''));
        $desc  = trim((string)($input['description'] ?? ''));
        $village = trim((string)($input['village'] ?? ''));
        $cat   = trim((string)($input['category_name'] ?? ''));
        $price = isset($input['price_toman']) && $input['price_toman'] !== '' ? (int)$input['price_toman'] : null;

        if (mb_strlen($title) < 3 || mb_strlen($desc) < 5 || $village === '' || $cat === '') {
            json_out(['ok' => false, 'message' => 'عنوان، توضیح، روستا و دسته الزامی هستند.'], 422);
        }

        $photoPath = save_base64_image($input['photo_base64'] ?? null, false);
        $stmt = db()->prepare(
            'INSERT INTO listings (user_id, title, description, price_toman, village, category_name, photo_path, status)
             VALUES (?, ?, ?, ?, ?, ?, ?, "PENDING")'
        );
        $stmt->execute([(int)$user['id'], $title, $desc, $price, $village, $cat, $photoPath]);
        json_out(['ok' => true, 'id' => (int)db()->lastInsertId(), 'message' => 'آگهی ثبت شد و پس از تأیید مدیر منتشر می‌شود.'], 201);
    }

    // 7. Approved Drivers Directory (NEVER returns license_private_file!)
    if ($route === 'drivers' && $method === 'GET') {
        $stmt = db()->query(
            'SELECT d.id, d.user_id, u.full_name, u.phone, d.vehicle_type,
                    d.villages_text AS villages, d.face_photo_path AS face_photo_url, d.status
             FROM drivers d
             JOIN users u ON u.id = d.user_id
             WHERE d.status = "APPROVED"
             ORDER BY d.created_at DESC'
        );
        json_out($stmt->fetchAll());
    }

    // 8. Register Driver (Face photo public; License stored strictly private for Admin only)
    if ($route === 'drivers/register' && $method === 'POST') {
        $user = require_auth_user();
        $vType = strtoupper(trim((string)($input['vehicle_type'] ?? '')));
        $villages = trim((string)($input['villages'] ?? ''));
        if (!in_array($vType, ['MOTOR', 'CAR', 'PICKUP'], true) || $villages === '') {
            json_out(['ok' => false, 'message' => 'نوع وسیله و روستاهای محدوده کار الزامی است.'], 422);
        }
        $facePath = save_base64_image($input['face_photo_base64'] ?? null, false);
        $licenseFile = save_base64_image($input['license_photo_base64'] ?? null, true);
        if (!$facePath || !$licenseFile) {
            json_out(['ok' => false, 'message' => 'عکس چهره و عکس گواهینامه هر دو الزامی هستند.'], 422);
        }

        $stmt = db()->prepare(
            'INSERT INTO drivers (user_id, vehicle_type, villages_text, face_photo_path, license_private_file, status)
             VALUES (?, ?, ?, ?, ?, "PENDING")
             ON DUPLICATE KEY UPDATE
               vehicle_type = VALUES(vehicle_type),
               villages_text = VALUES(villages_text),
               face_photo_path = VALUES(face_photo_path),
               license_private_file = VALUES(license_private_file),
               status = "PENDING"'
        );
        $stmt->execute([(int)$user['id'], $vType, $villages, $facePath, $licenseFile]);
        json_out(['ok' => true, 'id' => (int)db()->lastInsertId(), 'message' => 'مدارک شما ثبت شد و پس از تأیید مدیر نمایش داده می‌شود.'], 201);
    }

    // 9. Transport Requests (List / Create / Accept)
    if ($route === 'transport/requests' && $method === 'GET') {
        require_auth_user();
        $stmt = db()->query(
            'SELECT r.*, u.full_name AS requester_name, u.phone AS requester_phone,
                    du.full_name AS accepted_driver_name, du.phone AS accepted_driver_phone
             FROM transport_requests r
             JOIN users u ON u.id = r.requester_id
             LEFT JOIN users du ON du.id = r.accepted_driver_user_id
             ORDER BY r.created_at DESC LIMIT 80'
        );
        json_out($stmt->fetchAll());
    }

    if ($route === 'transport/requests' && $method === 'POST') {
        $user = require_auth_user();
        $origin = trim((string)($input['origin'] ?? ''));
        $dest   = trim((string)($input['destination'] ?? ''));
        $cargo  = trim((string)($input['cargo_type'] ?? ''));
        $vType  = strtoupper(trim((string)($input['vehicle_type'] ?? 'CAR')));
        $time   = trim((string)($input['scheduled_time'] ?? ''));
        $notes  = trim((string)($input['notes'] ?? ''));
        if ($origin === '' || $dest === '' || $cargo === '' || $time === '' || !in_array($vType, ['MOTOR', 'CAR', 'PICKUP'], true)) {
            json_out(['ok' => false, 'message' => 'مبدأ، مقصد، نوع بار و زمان الزامی است.'], 422);
        }
        $stmt = db()->prepare(
            'INSERT INTO transport_requests (requester_id, origin, destination, cargo_type, vehicle_type, scheduled_time, notes)
             VALUES (?, ?, ?, ?, ?, ?, ?)'
        );
        $stmt->execute([(int)$user['id'], $origin, $dest, $cargo, $vType, $time, $notes]);
        json_out(['ok' => true, 'id' => (int)db()->lastInsertId()], 201);
    }

    if ($route === 'transport/accept' && $method === 'POST') {
        $user = require_auth_user();
        $reqId = (int)($_GET['id'] ?? $input['id'] ?? 0);
        // Verify caller is an APPROVED driver
        $chk = db()->prepare('SELECT id FROM drivers WHERE user_id = ? AND status = "APPROVED" LIMIT 1');
        $chk->execute([(int)$user['id']]);
        if (!$chk->fetch()) {
            json_out(['ok' => false, 'message' => 'فقط رانندگان تأییدشده توسط مدیر می‌توانند درخواست قبول کنند.'], 403);
        }
        $upd = db()->prepare(
            'UPDATE transport_requests
             SET status = "ACCEPTED", accepted_driver_user_id = ?
             WHERE id = ? AND status = "OPEN"'
        );
        $upd->execute([(int)$user['id'], $reqId]);
        if ($upd->rowCount() === 0) {
            json_out(['ok' => false, 'message' => 'این درخواست دیگر باز نیست.'], 409);
        }
        json_out(['ok' => true]);
    }

    // 10. Doctors & Appointments
    if ($route === 'doctors' && $method === 'GET') {
        $docs = db()->query(
            'SELECT d.id, d.user_id, u.full_name, u.phone, d.specialty, d.village,
                    d.clinic_address, d.medical_code, d.working_days, d.status
             FROM doctors d
             JOIN users u ON u.id = d.user_id
             WHERE d.status = "APPROVED"
             ORDER BY d.id DESC'
        )->fetchAll();

        $slotStmt = db()->prepare('SELECT id, doctor_id, day_label, time_label, is_booked AS booked FROM doctor_slots WHERE doctor_id = ? ORDER BY id ASC');
        foreach ($docs as &$doc) {
            $slotStmt->execute([(int)$doc['id']]);
            $doc['slots'] = array_map(function ($s) {
                $s['booked'] = (bool)$s['booked'];
                return $s;
            }, $slotStmt->fetchAll());
        }
        json_out($docs);
    }

    if ($route === 'doctors/register' && $method === 'POST') {
        $user = require_auth_user();
        $spec = trim((string)($input['specialty'] ?? ''));
        $village = trim((string)($input['village'] ?? ''));
        $addr = trim((string)($input['clinic_address'] ?? ''));
        $code = normalize_digits((string)($input['medical_code'] ?? ''));
        $days = trim((string)($input['working_days'] ?? ''));
        if ($spec === '' || $village === '' || $addr === '' || $code === '') {
            json_out(['ok' => false, 'message' => 'همه مشخصات پزشک الزامی است.'], 422);
        }
        $stmt = db()->prepare(
            'INSERT INTO doctors (user_id, specialty, village, clinic_address, medical_code, working_days, status)
             VALUES (?, ?, ?, ?, ?, ?, "PENDING")
             ON DUPLICATE KEY UPDATE specialty=VALUES(specialty), village=VALUES(village),
               clinic_address=VALUES(clinic_address), medical_code=VALUES(medical_code),
               working_days=VALUES(working_days), status="PENDING"'
        );
        $stmt->execute([(int)$user['id'], $spec, $village, $addr, $code, $days]);
        json_out(['ok' => true, 'id' => (int)db()->lastInsertId()], 201);
    }

    if ($route === 'appointments' && $method === 'POST') {
        $user = require_auth_user();
        $slotId = (int)($input['slot_id'] ?? 0);
        $note = trim((string)($input['patient_note'] ?? ''));
        $upd = db()->prepare(
            'UPDATE doctor_slots
             SET is_booked = 1, booked_by_user_id = ?, patient_note = ?
             WHERE id = ? AND is_booked = 0'
        );
        $upd->execute([(int)$user['id'], $note, $slotId]);
        if ($upd->rowCount() === 0) {
            json_out(['ok' => false, 'message' => 'این ساعت قبلاً رزرو شده است.'], 409);
        }
        json_out(['ok' => true, 'message' => 'نوبت با موفقیت رزرو شد.']);
    }

    json_out(['ok' => false, 'message' => 'مسیر درخواستی یافت نشد.'], 404);
} catch (InvalidArgumentException $e) {
    json_out(['ok' => false, 'message' => $e->getMessage()], 422);
} catch (Throwable $e) {
    error_log('Hamyar API error: ' . $e->getMessage());
    json_out(['ok' => false, 'message' => 'خطای داخلی سرور رخ داد.'], 500);
}
