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

// Strictly allow ONLY authenticated Admin sessions to view private driver licenses
if (empty($_SESSION['admin_username'])) {
    http_response_code(403);
    exit('دسترسی غیرمجاز — این سند فقط توسط مدیر سامانه قابل مشاهده است.');
}

$driverId = (int)($_GET['driver_id'] ?? 0);
$stmt = db()->prepare('SELECT license_private_file FROM drivers WHERE id = ? LIMIT 1');
$stmt->execute([$driverId]);
$row = $stmt->fetch();

if (!$row || empty($row['license_private_file'])) {
    http_response_code(404);
    exit('تصویر گواهینامه یافت نشد.');
}

// Strict path confinement inside private_docs/
$baseDir = realpath(dirname(__DIR__) . '/private_docs');
$safeName = basename((string)$row['license_private_file']);
$fullPath = $baseDir ? realpath($baseDir . DIRECTORY_SEPARATOR . $safeName) : false;

if ($baseDir === false || $fullPath === false || !str_starts_with($fullPath, $baseDir . DIRECTORY_SEPARATOR) || !is_file($fullPath)) {
    http_response_code(404);
    exit('فایل مدرک در دسترس نیست.');
}

$finfo = new finfo(FILEINFO_MIME_TYPE);
$mime = $finfo->file($fullPath) ?: 'image/jpeg';

header('Content-Type: ' . $mime);
header('Cache-Control: no-store, no-cache, must-revalidate, max-age=0');
header('Pragma: no-cache');
header('X-Content-Type-Options: nosniff');
readfile($fullPath);
