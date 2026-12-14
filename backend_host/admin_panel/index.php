<?php
declare(strict_types=1);

require_once dirname(__DIR__) . '/api/bootstrap.php';
enforce_https();

session_set_cookie_params([
    'lifetime' => 0,
    'path' => '/',
    'secure' => true,
    'httponly' => true,
    'samesite' => 'Strict',
]);
session_start();

if (empty($_SESSION['admin_csrf'])) {
    $_SESSION['admin_csrf'] = bin2hex(random_bytes(32));
}

function e(string $s): string {
    return htmlspecialchars($s, ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8');
}

function verify_csrf(): void {
    $token = (string)($_POST['csrf'] ?? '');
    if (!hash_equals((string)($_SESSION['admin_csrf'] ?? ''), $token)) {
        http_response_code(403);
        exit('درخواست نامعتبر (خطای امنیتی CSRF).');
    }
}

$pdo = db();
$error = '';
$notice = '';

// Check whether any admin account exists yet (first-run secure password claim)
$adminCount = (int)$pdo->query('SELECT COUNT(*) FROM admin_accounts')->fetchColumn();

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    verify_csrf();
    $action = (string)($_POST['action'] ?? '');

    if ($action === 'bootstrap_admin' && $adminCount === 0) {
        $username = trim((string)($_POST['username'] ?? ''));
        $password = (string)($_POST['password'] ?? '');
        if (!preg_match('/^[a-zA-Z0-9_]{3,32}$/', $username)) {
            $error = 'نام کاربری مدیر باید ۳ تا ۳۲ کاراکتر انگلیسی/عدد باشد.';
        } elseif (strlen($password) < 10) {
            $error = 'رمز عبور مدیر باید حداقل ۱۰ کاراکتر قوی باشد.';
        } else {
            $stmt = $pdo->prepare('INSERT INTO admin_accounts (username, password_hash) VALUES (?, ?)');
            $stmt->execute([$username, hash_password_secure($password)]);
            session_regenerate_id(true);
            $_SESSION['admin_username'] = $username;
            $adminCount = 1;
            $notice = 'حساب مدیر با رمز هش‌شده ساخته شد و قفل ثبت‌نام اولیه فعال گردید.';
        }
    } elseif ($action === 'login') {
        $username = trim((string)($_POST['username'] ?? ''));
        $password = (string)($_POST['password'] ?? '');
        $stmt = $pdo->prepare('SELECT * FROM admin_accounts WHERE username = ? LIMIT 1');
        $stmt->execute([$username]);
        $admin = $stmt->fetch();

        if ($admin && !empty($admin['locked_until']) && strtotime((string)$admin['locked_until']) > time()) {
            $error = 'حساب مدیر به دلیل تلاش‌های ناموفق موقتاً قفل شده است. ۱۵ دقیقه بعد تلاش کنید.';
        } elseif ($admin && password_verify($password, (string)$admin['password_hash'])) {
            $pdo->prepare('UPDATE admin_accounts SET failed_attempts = 0, locked_until = NULL WHERE id = ?')
                ->execute([(int)$admin['id']]);
            session_regenerate_id(true);
            $_SESSION['admin_username'] = $admin['username'];
        } else {
            if ($admin) {
                $attempts = (int)$admin['failed_attempts'] + 1;
                $lockSql = $attempts >= 5
                    ? 'UPDATE admin_accounts SET failed_attempts = ?, locked_until = DATE_ADD(NOW(), INTERVAL 15 MINUTE) WHERE id = ?'
                    : 'UPDATE admin_accounts SET failed_attempts = ? WHERE id = ?';
                $pdo->prepare($lockSql)->execute([$attempts, (int)$admin['id']]);
            }
            $error = 'نام کاربری یا رمز عبور مدیر اشتباه است.';
        }
    } elseif ($action === 'logout') {
        $_SESSION = [];
        session_destroy();
        header('Location: index.php');
        exit;
    } elseif (!empty($_SESSION['admin_username'])) {
        $adminUser = (string)$_SESSION['admin_username'];
        $ip = (string)($_SERVER['REMOTE_ADDR'] ?? '');

        if ($action === 'moderate_listing') {
            $id = (int)($_POST['id'] ?? 0);
            $status = in_array($_POST['status'] ?? '', ['APPROVED', 'REJECTED'], true) ? $_POST['status'] : 'REJECTED';
            $pdo->prepare('UPDATE listings SET status = ? WHERE id = ?')->execute([$status, $id]);
            $pdo->prepare('INSERT INTO audit_logs (admin_username, action_type, target_info, ip_address) VALUES (?, ?, ?, ?)')
                ->execute([$adminUser, 'LISTING_' . $status, "listing#$id", $ip]);
            $notice = 'وضعیت آگهی به‌روزرسانی شد.';
        } elseif ($action === 'moderate_driver') {
            $id = (int)($_POST['id'] ?? 0);
            $status = in_array($_POST['status'] ?? '', ['APPROVED', 'REJECTED'], true) ? $_POST['status'] : 'REJECTED';
            $pdo->prepare('UPDATE drivers SET status = ? WHERE id = ?')->execute([$status, $id]);
            $pdo->prepare('INSERT INTO audit_logs (admin_username, action_type, target_info, ip_address) VALUES (?, ?, ?, ?)')
                ->execute([$adminUser, 'DRIVER_' . $status, "driver#$id", $ip]);
            $notice = 'وضعیت راننده به‌روزرسانی شد.';
        } elseif ($action === 'moderate_doctor') {
            $id = (int)($_POST['id'] ?? 0);
            $status = in_array($_POST['status'] ?? '', ['APPROVED', 'REJECTED'], true) ? $_POST['status'] : 'REJECTED';
            $pdo->prepare('UPDATE doctors SET status = ? WHERE id = ?')->execute([$status, $id]);
            $pdo->prepare('INSERT INTO audit_logs (admin_username, action_type, target_info, ip_address) VALUES (?, ?, ?, ?)')
                ->execute([$adminUser, 'DOCTOR_' . $status, "doctor#$id", $ip]);
            $notice = 'وضعیت پزشک به‌روزرسانی شد.';
        } elseif ($action === 'save_settings') {
            $appName = trim((string)($_POST['app_name'] ?? 'همیار روستا'));
            $subtitle = trim((string)($_POST['welcome_subtitle'] ?? ''));
            $color = trim((string)($_POST['primary_color'] ?? '#B84A27'));
            $allowedColors = ['#B84A27', '#8C3216', '#4E6E3A', '#A66B00', '#7D3C2E'];
            if (!in_array($color, $allowedColors, true)) {
                $color = '#B84A27';
            }
            $pdo->prepare('UPDATE app_settings SET app_name = ?, welcome_subtitle = ?, primary_color = ? WHERE id = 1')
                ->execute([$appName, $subtitle, $color]);
            $notice = 'تنظیمات نام، متن‌ها و رنگ برنامه ذخیره شد.';
        } elseif ($action === 'add_village') {
            $vName = trim((string)($_POST['village_name'] ?? ''));
            if ($vName !== '') {
                $pdo->prepare('INSERT IGNORE INTO villages (name) VALUES (?)')->execute([$vName]);
                $notice = 'روستای جدید اضافه شد.';
            }
        } elseif ($action === 'delete_village') {
            $pdo->prepare('DELETE FROM villages WHERE id = ?')->execute([(int)($_POST['id'] ?? 0)]);
            $notice = 'روستا حذف شد.';
        } elseif ($action === 'add_category') {
            $cName = trim((string)($_POST['category_name'] ?? ''));
            if ($cName !== '') {
                $pdo->prepare('INSERT IGNORE INTO categories (name) VALUES (?)')->execute([$cName]);
                $notice = 'دسته جدید اضافه شد.';
            }
        } elseif ($action === 'delete_category') {
            $pdo->prepare('DELETE FROM categories WHERE id = ?')->execute([(int)($_POST['id'] ?? 0)]);
            $notice = 'دسته حذف شد.';
        }
    }
}

$isLoggedIn = !empty($_SESSION['admin_username']);
$csrf = (string)$_SESSION['admin_csrf'];
?>
<!DOCTYPE html>
<html lang="fa" dir="rtl">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="robots" content="noindex, nofollow">
<title>پنل مدیریت مجزا — همیار روستا</title>
<style>
  body { font-family: Tahoma, Vazirmatn, sans-serif; background: #FBF7F0; color: #241B15; margin: 0; padding: 20px; line-height: 1.7; }
  .wrap { max-width: 1020px; margin: 0 auto; }
  .card { background: #fff; border: 1px solid #DFD2C3; border-radius: 16px; padding: 20px; margin-bottom: 18px; }
  h1, h2, h3 { margin-top: 0; color: #8C3216; }
  input, select { width: 100%; padding: 11px; border: 1px solid #CBB8A4; border-radius: 10px; box-sizing: border-box; margin: 6px 0 12px; font-size: 15px; }
  button { padding: 10px 18px; border: 0; border-radius: 10px; cursor: pointer; font-weight: bold; font-size: 14px; }
  .btn-primary { background: #B84A27; color: #fff; }
  .btn-approve { background: #4E6E3A; color: #fff; }
  .btn-reject { background: #B3261E; color: #fff; }
  .msg { padding: 12px; border-radius: 10px; margin-bottom: 14px; }
  .err { background: #F9DEDC; color: #8C1D18; }
  .ok  { background: #DCF0D2; color: #264B16; }
  table { width: 100%; border-collapse: collapse; font-size: 14px; }
  th, td { border-bottom: 1px solid #EFE4D6; padding: 10px; text-align: right; }
  .inline { display: inline; }
  .badge { padding: 4px 10px; border-radius: 99px; font-size: 12px; background: #FAEBD0; color: #5C3A00; }
</style>
</head>
<body>
<div class="wrap">
  <h1>پنل مدیریت محرمانه — همیار روستا</h1>
  <?php if ($error !== ''): ?><div class="msg err"><?= e($error) ?></div><?php endif; ?>
  <?php if ($notice !== ''): ?><div class="msg ok"><?= e($notice) ?></div><?php endif; ?>

  <?php if ($adminCount === 0): ?>
    <div class="card">
      <h2>ساخت رمز عبور اولیه مدیر (یک‌بار مصرف)</h2>
      <p>هیچ حساب مدیری هنوز ساخته نشده است. لطفاً نام کاربری و رمز عبور قوی (حداقل ۱۰ کاراکتر) انتخاب کنید. پس از ثبت، این فرم برای همیشه قفل می‌شود.</p>
      <form method="post">
        <input type="hidden" name="csrf" value="<?= e($csrf) ?>">
        <input type="hidden" name="action" value="bootstrap_admin">
        <label>نام کاربری مدیر (انگلیسی):</label>
        <input name="username" required pattern="[a-zA-Z0-9_]{3,32}" placeholder="modir_roosta">
        <label>رمز عبور قوی (حداقل ۱۰ کاراکتر):</label>
        <input type="password" name="password" required minlength="10">
        <button class="btn-primary" type="submit">ثبت حساب مدیر</button>
      </form>
    </div>
  <?php elseif (!$isLoggedIn): ?>
    <div class="card">
      <h2>ورود مدیر سامانه</h2>
      <form method="post">
        <input type="hidden" name="csrf" value="<?= e($csrf) ?>">
        <input type="hidden" name="action" value="login">
        <label>نام کاربری:</label>
        <input name="username" required>
        <label>رمز عبور:</label>
        <input type="password" name="password" required>
        <button class="btn-primary" type="submit">ورود امن</button>
      </form>
    </div>
  <?php else:
    $settings = $pdo->query('SELECT * FROM app_settings WHERE id = 1')->fetch();
    $listings = $pdo->query('SELECT l.*, u.full_name, u.phone FROM listings l JOIN users u ON u.id = l.user_id ORDER BY l.created_at DESC LIMIT 60')->fetchAll();
    $drivers  = $pdo->query('SELECT d.*, u.full_name, u.phone FROM drivers d JOIN users u ON u.id = d.user_id ORDER BY d.created_at DESC LIMIT 60')->fetchAll();
    $doctors  = $pdo->query('SELECT d.*, u.full_name, u.phone FROM doctors d JOIN users u ON u.id = d.user_id ORDER BY d.created_at DESC LIMIT 60')->fetchAll();
    $villages = $pdo->query('SELECT * FROM villages ORDER BY id ASC')->fetchAll();
    $categories = $pdo->query('SELECT * FROM categories ORDER BY sort_order ASC, id ASC')->fetchAll();
  ?>
    <div style="margin-bottom:14px;">
      <span>مدیر فعال: <strong><?= e((string)$_SESSION['admin_username']) ?></strong></span>
      <form method="post" class="inline" style="margin-right:12px;">
        <input type="hidden" name="csrf" value="<?= e($csrf) ?>">
        <input type="hidden" name="action" value="logout">
        <button class="btn-reject" type="submit">خروج امن</button>
      </form>
    </div>

    <div class="card">
      <h2>۱. بررسی و تأیید آگهی‌ها</h2>
      <table>
        <tr><th>عنوان</th><th>فروشنده</th><th>روستا / دسته</th><th>وضعیت</th><th>عملیات</th></tr>
        <?php foreach ($listings as $item): ?>
          <tr>
            <td><?= e((string)$item['title']) ?></td>
            <td><?= e((string)$item['full_name']) ?> (<?= e((string)$item['phone']) ?>)</td>
            <td><?= e((string)$item['village']) ?> / <?= e((string)$item['category_name']) ?></td>
            <td><span class="badge"><?= e((string)$item['status']) ?></span></td>
            <td>
              <form method="post" class="inline">
                <input type="hidden" name="csrf" value="<?= e($csrf) ?>">
                <input type="hidden" name="action" value="moderate_listing">
                <input type="hidden" name="id" value="<?= (int)$item['id'] ?>">
                <button class="btn-approve" name="status" value="APPROVED">تأیید</button>
                <button class="btn-reject" name="status" value="REJECTED">رد</button>
              </form>
            </td>
          </tr>
        <?php endforeach; ?>
      </table>
    </div>

    <div class="card">
      <h2>۲. بررسی رانندگان و مشاهده خصوصی گواهینامه</h2>
      <table>
        <tr><th>نام راننده</th><th>وسیله</th><th>روستاها</th><th>گواهینامه (محرمانه)</th><th>وضعیت</th><th>عملیات</th></tr>
        <?php foreach ($drivers as $d): ?>
          <tr>
            <td><?= e((string)$d['full_name']) ?> (<?= e((string)$d['phone']) ?>)</td>
            <td><?= e((string)$d['vehicle_type']) ?></td>
            <td><?= e((string)$d['villages_text']) ?></td>
            <td><a target="_blank" rel="noopener" href="license_view.php?driver_id=<?= (int)$d['id'] ?>">مشاهده امن گواهینامه</a></td>
            <td><span class="badge"><?= e((string)$d['status']) ?></span></td>
            <td>
              <form method="post" class="inline">
                <input type="hidden" name="csrf" value="<?= e($csrf) ?>">
                <input type="hidden" name="action" value="moderate_driver">
                <input type="hidden" name="id" value="<?= (int)$d['id'] ?>">
                <button class="btn-approve" name="status" value="APPROVED">تأیید راننده</button>
                <button class="btn-reject" name="status" value="REJECTED">رد</button>
              </form>
            </td>
          </tr>
        <?php endforeach; ?>
      </table>
    </div>

    <div class="card">
      <h2>۳. بررسی و تأیید پزشکان</h2>
      <table>
        <tr><th>پزشک</th><th>تخصص</th><th>نظام پزشکی</th><th>روستا</th><th>وضعیت</th><th>عملیات</th></tr>
        <?php foreach ($doctors as $doc): ?>
          <tr>
            <td><?= e((string)$doc['full_name']) ?> (<?= e((string)$doc['phone']) ?>)</td>
            <td><?= e((string)$doc['specialty']) ?></td>
            <td><?= e((string)$doc['medical_code']) ?></td>
            <td><?= e((string)$doc['village']) ?></td>
            <td><span class="badge"><?= e((string)$doc['status']) ?></span></td>
            <td>
              <form method="post" class="inline">
                <input type="hidden" name="csrf" value="<?= e($csrf) ?>">
                <input type="hidden" name="action" value="moderate_doctor">
                <input type="hidden" name="id" value="<?= (int)$doc['id'] ?>">
                <button class="btn-approve" name="status" value="APPROVED">تأیید پزشک</button>
                <button class="btn-reject" name="status" value="REJECTED">رد</button>
              </form>
            </td>
          </tr>
        <?php endforeach; ?>
      </table>
    </div>

    <div class="card">
      <h2>۴. تنظیمات نام، متن‌ها و رنگ برنامه (بدون رنگ آبی و سبزآبی)</h2>
      <form method="post">
        <input type="hidden" name="csrf" value="<?= e($csrf) ?>">
        <input type="hidden" name="action" value="save_settings">
        <label>نام برنامه:</label>
        <input name="app_name" value="<?= e((string)$settings['app_name']) ?>" required>
        <label>متن خوش‌آمدگویی:</label>
        <input name="welcome_subtitle" value="<?= e((string)$settings['welcome_subtitle']) ?>" required>
        <label>رنگ اصلی (طیف‌های گرم و روستایی):</label>
        <select name="primary_color">
          <option value="#B84A27" <?= $settings['primary_color'] === '#B84A27' ? 'selected' : '' ?>>سفال گرم (#B84A27)</option>
          <option value="#8C3216" <?= $settings['primary_color'] === '#8C3216' ? 'selected' : '' ?>>آجری پررنگ (#8C3216)</option>
          <option value="#4E6E3A" <?= $settings['primary_color'] === '#4E6E3A' ? 'selected' : '' ?>>زیتونی مزرعه (#4E6E3A)</option>
          <option value="#A66B00" <?= $settings['primary_color'] === '#A66B00' ? 'selected' : '' ?>>زعفرانی طلایی (#A66B00)</option>
          <option value="#7D3C2E" <?= $settings['primary_color'] === '#7D3C2E' ? 'selected' : '' ?>>خاکی سنتی (#7D3C2E)</option>
        </select>
        <button class="btn-primary" type="submit">ذخیره تنظیمات</button>
      </form>
    </div>

    <div class="card">
      <h2>۵. مدیریت روستاها و دسته‌بندی‌ها</h2>
      <form method="post" style="display:flex;gap:8px;align-items:center;">
        <input type="hidden" name="csrf" value="<?= e($csrf) ?>">
        <input type="hidden" name="action" value="add_village">
        <input name="village_name" placeholder="نام روستای جدید..." style="margin:0;">
        <button class="btn-approve" type="submit">افزودن روستا</button>
      </form>
      <ul>
        <?php foreach ($villages as $v): ?>
          <li>
            <?= e((string)$v['name']) ?>
            <form method="post" class="inline">
              <input type="hidden" name="csrf" value="<?= e($csrf) ?>">
              <input type="hidden" name="action" value="delete_village">
              <input type="hidden" name="id" value="<?= (int)$v['id'] ?>">
              <button class="btn-reject" style="padding:4px 8px;font-size:12px;">حذف</button>
            </form>
          </li>
        <?php endforeach; ?>
      </ul>

      <form method="post" style="display:flex;gap:8px;align-items:center;margin-top:14px;">
        <input type="hidden" name="csrf" value="<?= e($csrf) ?>">
        <input type="hidden" name="action" value="add_category">
        <input name="category_name" placeholder="نام دسته جدید..." style="margin:0;">
        <button class="btn-approve" type="submit">افزودن دسته</button>
      </form>
      <ul>
        <?php foreach ($categories as $c): ?>
          <li>
            <?= e((string)$c['name']) ?>
            <form method="post" class="inline">
              <input type="hidden" name="csrf" value="<?= e($csrf) ?>">
              <input type="hidden" name="action" value="delete_category">
              <input type="hidden" name="id" value="<?= (int)$c['id'] ?>">
              <button class="btn-reject" style="padding:4px 8px;font-size:12px;">حذف</button>
            </form>
          </li>
        <?php endforeach; ?>
      </ul>
    </div>
  <?php endif; ?>
</div>
</body>
</html>
