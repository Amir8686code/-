<?php
declare(strict_types=1);

/**
 * همیار روستا — Shared Database & Security Bootstrap
 * Configure DB credentials via host environment variables or copy config.local.php (outside public_html).
 */

// Enforce HTTPS in production (supports reverse proxies / Cloudflare / cPanel SSL)
function enforce_https(): void {
    $isLocal = in_array($_SERVER['REMOTE_ADDR'] ?? '', ['127.0.0.1', '::1'], true);
    $httpsOn = (!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] !== 'off')
        || (($_SERVER['HTTP_X_FORWARDED_PROTO'] ?? '') === 'https')
        || ((int)($_SERVER['SERVER_PORT'] ?? 80) === 443);

    if (!$httpsOn && !$isLocal) {
        http_response_code(426);
        header('Content-Type: application/json; charset=utf-8');
        echo json_encode(['ok' => false, 'message' => 'فقط ارتباط امن HTTPS مجاز است.'], JSON_UNESCAPED_UNICODE);
        exit;
    }
}

function db(): PDO {
    static $pdo = null;
    if ($pdo instanceof PDO) {
        return $pdo;
    }

    $localConfigFile = dirname(__DIR__) . '/config.local.php';
    $cfg = is_file($localConfigFile) ? require $localConfigFile : [];

    $host = $cfg['db_host'] ?? getenv('HAMYAR_DB_HOST') ?: '127.0.0.1';
    $name = $cfg['db_name'] ?? getenv('HAMYAR_DB_NAME') ?: 'hamyar_roosta';
    $user = $cfg['db_user'] ?? getenv('HAMYAR_DB_USER') ?: '';
    $pass = $cfg['db_pass'] ?? getenv('HAMYAR_DB_PASS') ?: '';

    $dsn = "mysql:host={$host};dbname={$name};charset=utf8mb4";
    $pdo = new PDO($dsn, $user, $pass, [
        PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
        PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
        PDO::ATTR_EMULATE_PREPARES => false, // Strict native prepared statements
    ]);
    return $pdo;
}

function normalize_digits(string $str): string {
    $fa = ['۰','۱','۲','۳','۴','۵','۶','۷','۸','۹','٠','١','٢','٣','٤','٥','٦','٧','٨','٩'];
    $en = ['0','1','2','3','4','5','6','7','8','9','0','1','2','3','4','5','6','7','8','9'];
    return str_replace($fa, $en, trim($str));
}

function valid_iran_phone(string $phone): bool {
    return preg_match('/^09\d{9}$/', $phone) === 1;
}

function hash_password_secure(string $plain): string {
    $algo = defined('PASSWORD_ARGON2ID') ? PASSWORD_ARGON2ID : PASSWORD_BCRYPT;
    return password_hash($plain, $algo);
}

/**
 * Validates and saves a Base64-encoded image using magic-byte MIME inspection.
 * Private documents (driver licenses) are stored in /backend_host/private_docs/ with Deny All .htaccess.
 */
function save_base64_image(?string $b64, bool $isPrivate): ?string {
    if ($b64 === null || trim($b64) === '') {
        return null;
    }
    // Strip optional data URI prefix
    if (str_contains($b64, ',')) {
        $b64 = explode(',', $b64, 2)[1];
    }
    $bytes = base64_decode($b64, true);
    if ($bytes === false || strlen($bytes) > 2 * 1024 * 1024) { // 2MB hard cap
        throw new InvalidArgumentException('حجم یا فرمت تصویر نامعتبر است (حداکثر ۲ مگابایت).');
    }

    $finfo = new finfo(FILEINFO_MIME_TYPE);
    $mime = $finfo->buffer($bytes);
    $extMap = [
        'image/jpeg' => 'jpg',
        'image/png'  => 'png',
        'image/webp' => 'webp',
    ];
    if (!isset($extMap[$mime])) {
        throw new InvalidArgumentException('فقط فایل‌های تصویری JPG، PNG یا WebP مجاز هستند.');
    }

    $filename = bin2hex(random_bytes(16)) . '.' . $extMap[$mime];
    $baseDir = $isPrivate
        ? dirname(__DIR__) . '/private_docs'
        : dirname(__DIR__) . '/public_site/uploads';

    if (!is_dir($baseDir)) {
        mkdir($baseDir, $isPrivate ? 0700 : 0755, true);
    }

    $targetPath = $baseDir . '/' . $filename;
    if (file_put_contents($targetPath, $bytes, LOCK_EX) === false) {
        throw new RuntimeException('ذخیره تصویر ناموفق بود.');
    }
    return $isPrivate ? $filename : ('uploads/' . $filename);
}

function json_out(mixed $payload, int $status = 200): never {
    http_response_code($status);
    header('Content-Type: application/json; charset=utf-8');
    header('X-Content-Type-Options: nosniff');
    echo json_encode($payload, JSON_UNESCAPED_UNICODE);
    exit;
}

function auth_user_or_null(): ?array {
    $authHeader = $_SERVER['HTTP_AUTHORIZATION'] ?? '';
    if (!preg_match('/^Bearer\s+([a-f0-9]{64})$/i', trim($authHeader), $m)) {
        return null;
    }
    $tokenHash = hash('sha256', $m[1]);
    $stmt = db()->prepare(
        'SELECT u.id, u.full_name, u.phone
         FROM api_tokens t
         JOIN users u ON u.id = t.user_id
         WHERE t.token_hash = ? AND t.expires_at > NOW()
         LIMIT 1'
    );
    $stmt->execute([$tokenHash]);
    $row = $stmt->fetch();
    return $row ?: null;
}

function require_auth_user(): array {
    $user = auth_user_or_null();
    if ($user === null) {
        json_out(['ok' => false, 'message' => 'لطفاً ابتدا وارد حساب کاربری خود شوید.'], 401);
    }
    return $user;
}
