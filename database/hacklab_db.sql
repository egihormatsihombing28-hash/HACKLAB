-- =====================================================================
--  HACKLAB - Cybersecurity Learning & Simulation Platform
--  Database : hacklab_db  (MySQL / MariaDB - XAMPP)
--  Import   : phpMyAdmin > Import  ATAU  mysql -u root < hacklab_db.sql
--  Catatan  : password akun dibuat oleh aplikasi saat pertama dijalankan
--             (PBKDF2-HMAC-SHA256 + salt), BUKAN plaintext/MD5/SHA polos.
--             Akun awal -> admin / admin123   |   player / player123
-- =====================================================================
DROP DATABASE IF EXISTS hacklab_db;
CREATE DATABASE hacklab_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE hacklab_db;

-- 1. users --------------------------------------------------------------
CREATE TABLE users (
  id INT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(50) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  full_name VARCHAR(100) NOT NULL,
  email VARCHAR(100),
  role ENUM('ADMIN','PLAYER') NOT NULL DEFAULT 'PLAYER',
  status ENUM('Active','Suspended') NOT NULL DEFAULT 'Active',
  xp INT NOT NULL DEFAULT 0,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 2. learning_paths -----------------------------------------------------
CREATE TABLE learning_paths (
  id INT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(20) NOT NULL UNIQUE,
  title VARCHAR(150) NOT NULL,
  description TEXT,
  difficulty VARCHAR(30) NOT NULL DEFAULT 'Beginner',
  skill_area VARCHAR(30) NOT NULL DEFAULT 'General',
  thumbnail VARCHAR(100),
  order_no INT NOT NULL DEFAULT 0,
  status ENUM('Published','Draft') NOT NULL DEFAULT 'Draft'
) ENGINE=InnoDB;

-- 3. modules ------------------------------------------------------------
CREATE TABLE modules (
  id INT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(20) NOT NULL UNIQUE,
  title VARCHAR(150) NOT NULL,
  path_id INT NOT NULL,
  description TEXT,
  objectives TEXT,
  prerequisite_module_id INT NULL,
  duration_min INT NOT NULL DEFAULT 30,
  order_no INT NOT NULL DEFAULT 0,
  status ENUM('Published','Draft') NOT NULL DEFAULT 'Draft',
  FOREIGN KEY (path_id) REFERENCES learning_paths(id) ON DELETE RESTRICT,
  FOREIGN KEY (prerequisite_module_id) REFERENCES modules(id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- 4. lessons ------------------------------------------------------------
CREATE TABLE lessons (
  id INT AUTO_INCREMENT PRIMARY KEY,
  title VARCHAR(150) NOT NULL,
  module_id INT NOT NULL,
  content_type ENUM('Theory','Illustration','Case Study','Video','Glossary','Knowledge Check') NOT NULL DEFAULT 'Theory',
  content MEDIUMTEXT NOT NULL,
  image VARCHAR(150),
  key_terms VARCHAR(255),
  est_minutes INT NOT NULL DEFAULT 10,
  order_no INT NOT NULL DEFAULT 0,
  status ENUM('Published','Draft') NOT NULL DEFAULT 'Draft',
  FOREIGN KEY (module_id) REFERENCES modules(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 5. tools --------------------------------------------------------------
CREATE TABLE tools (
  id INT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(20) NOT NULL UNIQUE,
  name VARCHAR(100) NOT NULL,
  description TEXT,
  tool_class VARCHAR(60) NOT NULL,
  status ENUM('Active','Inactive') NOT NULL DEFAULT 'Active'
) ENGINE=InnoDB;

-- 6. lab_targets --------------------------------------------------------
CREATE TABLE lab_targets (
  id INT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(20) NOT NULL UNIQUE,
  name VARCHAR(100) NOT NULL,
  simulated_ip VARCHAR(45) NOT NULL,
  os VARCHAR(60),
  services VARCHAR(255),
  ports TEXT COMMENT 'format: port/proto/state/service; dipisah titik koma',
  security_level ENUM('Low','Medium','High') NOT NULL DEFAULT 'Medium',
  vuln_description TEXT,
  status ENUM('Active','Inactive') NOT NULL DEFAULT 'Active'
) ENGINE=InnoDB;

-- 7. labs ---------------------------------------------------------------
CREATE TABLE labs (
  id INT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(20) NOT NULL UNIQUE,
  name VARCHAR(150) NOT NULL,
  module_id INT NULL,
  lab_type VARCHAR(40) NOT NULL DEFAULT 'Guided Practice',
  difficulty VARCHAR(30) NOT NULL DEFAULT 'Beginner',
  description TEXT,
  objective TEXT,
  scenario TEXT,
  target_id INT NULL,
  tool_id INT NULL,
  expected_result TEXT,
  hint TEXT,
  solution TEXT,
  question VARCHAR(255),
  answer_key VARCHAR(255) COMMENT 'jawaban benar; beberapa jawaban dipisah |',
  xp_reward INT NOT NULL DEFAULT 50,
  status ENUM('Published','Draft') NOT NULL DEFAULT 'Draft',
  FOREIGN KEY (module_id) REFERENCES modules(id) ON DELETE SET NULL,
  FOREIGN KEY (target_id) REFERENCES lab_targets(id) ON DELETE SET NULL,
  FOREIGN KEY (tool_id) REFERENCES tools(id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- 8. lab_steps ----------------------------------------------------------
CREATE TABLE lab_steps (
  id INT AUTO_INCREMENT PRIMARY KEY,
  lab_id INT NOT NULL,
  step_no INT NOT NULL,
  instruction TEXT NOT NULL,
  FOREIGN KEY (lab_id) REFERENCES labs(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 9. missions -----------------------------------------------------------
CREATE TABLE missions (
  id INT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(20) NOT NULL UNIQUE,
  name VARCHAR(150) NOT NULL,
  category VARCHAR(40) NOT NULL DEFAULT 'General',
  difficulty VARCHAR(30) NOT NULL DEFAULT 'Beginner',
  story TEXT,
  objective TEXT,
  required_knowledge VARCHAR(255),
  prerequisite_lab_id INT NULL,
  hint TEXT,
  solution TEXT,
  question VARCHAR(255),
  answer_key VARCHAR(255),
  xp_reward INT NOT NULL DEFAULT 100,
  status ENUM('Published','Draft') NOT NULL DEFAULT 'Draft',
  FOREIGN KEY (prerequisite_lab_id) REFERENCES labs(id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- 10. mission_steps (menghubungkan missions dengan lab_targets & tools) ---
CREATE TABLE mission_steps (
  id INT AUTO_INCREMENT PRIMARY KEY,
  mission_id INT NOT NULL,
  step_no INT NOT NULL,
  instruction TEXT NOT NULL,
  target_id INT NULL,
  tool_id INT NULL,
  FOREIGN KEY (mission_id) REFERENCES missions(id) ON DELETE CASCADE,
  FOREIGN KEY (target_id) REFERENCES lab_targets(id) ON DELETE SET NULL,
  FOREIGN KEY (tool_id) REFERENCES tools(id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- 11. user_progress (lesson / lab / mission yang selesai) ---------------
CREATE TABLE user_progress (
  id INT AUTO_INCREMENT PRIMARY KEY,
  user_id INT NOT NULL,
  item_type ENUM('LESSON','LAB','MISSION') NOT NULL,
  item_id INT NOT NULL,
  completed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_progress (user_id, item_type, item_id),
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 12. lab_attempts (riwayat percobaan - tidak dibatasi) -----------------
CREATE TABLE lab_attempts (
  id INT AUTO_INCREMENT PRIMARY KEY,
  user_id INT NOT NULL,
  lab_id INT NULL,
  mission_id INT NULL,
  submitted_answer VARCHAR(255),
  success TINYINT(1) NOT NULL DEFAULT 0,
  xp_earned INT NOT NULL DEFAULT 0,
  attempted_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  FOREIGN KEY (lab_id) REFERENCES labs(id) ON DELETE CASCADE,
  FOREIGN KEY (mission_id) REFERENCES missions(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 13. badges ------------------------------------------------------------
CREATE TABLE badges (
  id INT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(30) NOT NULL UNIQUE,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255),
  rule_type ENUM('XP','LABS','MISSIONS','LESSONS') NOT NULL,
  rule_value INT NOT NULL
) ENGINE=InnoDB;

-- 14. user_badges -------------------------------------------------------
CREATE TABLE user_badges (
  user_id INT NOT NULL,
  badge_id INT NOT NULL,
  earned_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id, badge_id),
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  FOREIGN KEY (badge_id) REFERENCES badges(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 15. announcements -----------------------------------------------------
CREATE TABLE announcements (
  id INT AUTO_INCREMENT PRIMARY KEY,
  title VARCHAR(150) NOT NULL,
  message TEXT NOT NULL,
  created_by INT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- 16. activity_logs -----------------------------------------------------
CREATE TABLE activity_logs (
  id INT AUTO_INCREMENT PRIMARY KEY,
  user_id INT NULL,
  action VARCHAR(60) NOT NULL,
  detail VARCHAR(255),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- =====================================================================
--  SEED DATA
-- =====================================================================
INSERT INTO users (username, password_hash, full_name, email, role, xp) VALUES
 ('admin','PENDING','HACKLAB Administrator','admin@hacklab.local','ADMIN',0),
 ('player','PENDING','Cyber Learner','player@hacklab.local','PLAYER',0);

-- 11 Learning Paths ------------------------------------------------------
INSERT INTO learning_paths (code,title,description,difficulty,skill_area,thumbnail,order_no,status) VALUES
 ('PATH-00','Introduction to Cybersecurity','Pengenalan dunia cybersecurity dan aturan penggunaan laboratorium.','Beginner','General','intro.png',0,'Published'),
 ('PATH-01','Networking Fundamentals','Memahami bagaimana komputer berkomunikasi di jaringan.','Beginner','Networking','networking.png',1,'Published'),
 ('PATH-02','Linux & Command Line','Mengenal sistem operasi yang banyak digunakan dalam pekerjaan cybersecurity.','Beginner-Intermediate','Linux','linux.png',2,'Published'),
 ('PATH-03','Reconnaissance','Belajar mengumpulkan informasi dan mengenali aset dalam ruang lingkup simulasi.','Intermediate','Networking','recon.png',3,'Published'),
 ('PATH-04','Port Scanning & Service Analysis','Memahami port dan layanan yang berjalan pada sistem.','Intermediate','Networking','ports.png',4,'Published'),
 ('PATH-05','Web Application Fundamentals','Memahami cara kerja sebuah website sebelum mempelajari keamanannya.','Beginner-Intermediate','Web Security','web.png',5,'Published'),
 ('PATH-06','Identity & Password Security','Belajar keamanan akun, autentikasi, dan perlindungan password.','Intermediate','Web Security','password.png',6,'Published'),
 ('PATH-07','Web Security & Vulnerability Analysis','Mengenali kerentanan aplikasi dan memahami cara memperbaikinya.','Advanced','Web Security','websec.png',7,'Published'),
 ('PATH-08','Blue Team & Defensive Security','Belajar melindungi sistem, memantau aktivitas, dan mendeteksi ancaman.','Intermediate-Advanced','Defensive Security','blueteam.png',8,'Published'),
 ('PATH-09','Incident Response & Investigation','Mengenali, menganalisis, dan menangani kejadian keamanan.','Advanced','Defensive Security','ir.png',9,'Published'),
 ('PATH-10','Cybersecurity Capstone','Menggabungkan semua ilmu dalam sebuah proyek simulasi.','Advanced','General','capstone.png',10,'Published');

-- Modules ----------------------------------------------------------------
INSERT INTO modules (code,title,path_id,description,objectives,duration_min,order_no,status) VALUES
 ('INT-001','Cybersecurity Basics',1,'Konsep dasar keamanan siber.','Menjelaskan definisi cybersecurity dan CIA Triad.',30,1,'Published'),
 ('INT-002','Ethics & Rules of Engagement',1,'Etika, peran profesi, dan batas izin pengujian.','Membedakan ethical dan malicious hacking.',25,2,'Published'),
 ('INT-003','HACKLAB Environment',1,'Mengenal lingkungan HACKLAB.','Memahami lesson, lab, mission, XP.',15,3,'Published'),
 ('NET-001','Introduction to Network',2,'Pengertian jaringan komputer, LAN, MAN, WAN.','Menjelaskan jenis jaringan.',20,1,'Published'),
 ('NET-002','IP Addressing',2,'IPv4, private dan public IP.','Membedakan private dan public IP.',30,2,'Published'),
 ('NET-003','Subnet Mask',2,'Subnet mask dan gateway.','Membaca notasi CIDR dasar.',30,3,'Published'),
 ('NET-004','DNS and DHCP',2,'Layanan penamaan dan pemberian alamat.','Menjelaskan fungsi DNS dan DHCP.',25,4,'Published'),
 ('NET-005','TCP and UDP',2,'Protokol transport dan port.','Membedakan TCP dan UDP.',25,5,'Published'),
 ('NET-006','OSI Model',2,'Model referensi tujuh lapisan.','Menyebutkan 7 layer OSI.',30,6,'Published'),
 ('LNX-001','Getting Started with Linux',3,'Pengenalan Linux dan terminal.','Bernavigasi di terminal.',30,1,'Published'),
 ('LNX-002','Files, Users & Permissions',3,'Manajemen file, user, dan permission.','Membaca dan mengatur permission.',40,2,'Published'),
 ('LNX-003','System Logs',3,'Membaca log sistem.','Menemukan log autentikasi.',20,3,'Published'),
 ('PRT-001','Reading Port Scan Results',5,'Membaca hasil pemeriksaan port.','Menilai risiko port terbuka.',30,1,'Published'),
 ('PWD-001','Hashing & Password Storage',7,'Menyimpan password dengan benar.','Membedakan hashing dan encryption.',30,1,'Published'),
 ('WEB-001','SQL Injection & Prevention',8,'Risiko input database dan pencegahannya.','Menjelaskan prepared statements.',35,1,'Published'),
 ('BLU-001','Security Logs & Monitoring',9,'Analisis log keamanan.','Mengenali pola login gagal.',30,1,'Published');

-- Lessons (isi materi nyata - admin bisa menambah / mengedit) -------------
INSERT INTO lessons (title,module_id,content_type,content,key_terms,est_minutes,order_no,status) VALUES
('What is Cybersecurity?',1,'Theory',
'Cybersecurity adalah praktik melindungi sistem, jaringan, perangkat, dan data dari akses, perubahan, atau perusakan yang tidak sah.\n\nBidang ini mencakup beberapa area: network security (melindungi jaringan), application security (melindungi aplikasi), information security (melindungi data), endpoint security (melindungi laptop/server), cloud security, dan operational security.\n\nMengapa penting? Hampir semua layanan modern (bank, sekolah, rumah sakit, e-commerce) bergantung pada sistem digital. Satu kelemahan kecil dapat menyebabkan kebocoran data atau layanan berhenti.',
'Cybersecurity, Asset, Threat, Vulnerability, Risk',10,1,'Published'),
('CIA Triad',1,'Theory',
'CIA Triad adalah tiga tujuan utama keamanan informasi:\n\n1. Confidentiality (Kerahasiaan) - hanya pihak berwenang yang boleh membaca data. Contoh kontrol: enkripsi, kontrol akses, password.\n2. Integrity (Integritas) - data tidak boleh diubah tanpa izin. Contoh kontrol: hashing, digital signature, audit log.\n3. Availability (Ketersediaan) - sistem dan data harus bisa diakses saat dibutuhkan. Contoh kontrol: backup, redundansi, proteksi DoS.\n\nSetiap insiden keamanan hampir selalu melanggar minimal satu dari tiga aspek ini.',
'Confidentiality, Integrity, Availability, Encryption, Backup',12,2,'Published'),
('Ethical Hacking vs Malicious Hacking',2,'Theory',
'Ethical hacking adalah pengujian keamanan yang dilakukan DENGAN izin tertulis dari pemilik sistem untuk menemukan dan memperbaiki kelemahan. Malicious hacking dilakukan TANPA izin dan merugikan pihak lain, serta melanggar hukum (di Indonesia antara lain UU ITE).\n\nPerbedaan utama: izin (authorization), tujuan (memperbaiki vs merusak/mencuri), dan pelaporan (hasil dilaporkan kepada pemilik sistem).\n\nPeran profesional: Penetration Tester (menguji sistem secara terkontrol), Security Analyst (memantau dan menganalisis ancaman), Security Engineer (membangun dan memperkuat pertahanan).',
'Authorization, Pentester, Security Analyst, Security Engineer',12,1,'Published'),
('Rules of Engagement',2,'Theory',
'Rules of Engagement (RoE) adalah aturan tertulis yang menentukan apa yang boleh dan tidak boleh diuji.\n\nIsi umum: scope (sistem/IP yang boleh diuji), waktu pengujian, teknik yang diizinkan, kontak darurat, dan cara pelaporan temuan.\n\nAturan emas HACKLAB: semua praktik hanya dilakukan pada target simulasi di dalam aplikasi. Jangan pernah menerapkan teknik yang dipelajari pada sistem nyata tanpa izin tertulis.',
'Scope, RoE, Authorization, Out-of-scope',10,2,'Published'),
('Mengenal HACKLAB Environment',3,'Theory',
'HACKLAB terdiri dari beberapa komponen:\n\n- Lesson: materi teori yang bisa dibaca kapan saja.\n- Lab: praktik terpandu menggunakan tools simulasi.\n- Mission: skenario cerita yang menggabungkan beberapa ilmu.\n- Tools: Network Map Viewer, Port Inspector, Password Auditor, dan lainnya.\n- XP: poin pengalaman tanpa batas. XP bukan nilai ujian.\n\nAnda boleh mengulang lab sebanyak apa pun. Materi yang sudah selesai tetap dapat dibuka kembali.',
'Lesson, Lab, Mission, XP, Rank',8,1,'Published'),
('Introduction to Computer Networks',4,'Theory',
'Jaringan komputer adalah kumpulan perangkat yang saling terhubung untuk bertukar data.\n\n- LAN (Local Area Network): jaringan area lokal, misalnya satu gedung atau lab.\n- MAN (Metropolitan Area Network): jaringan satu kota.\n- WAN (Wide Area Network): jaringan area luas, contohnya Internet.\n\nTopologi umum: star (semua perangkat terhubung ke switch pusat), bus, ring, dan mesh. Topologi star paling umum dipakai saat ini.\n\nPerangkat penting: router (menghubungkan jaringan berbeda), switch (menghubungkan perangkat dalam satu LAN), firewall (menyaring lalu lintas).',
'LAN, MAN, WAN, Topology, Router, Switch, Firewall',15,1,'Published'),
('Understanding IPv4',5,'Theory',
'IPv4 address adalah alamat logis 32-bit yang ditulis dalam 4 oktet desimal, contoh 192.168.1.10. Setiap oktet bernilai 0-255.\n\nSebuah alamat terdiri dari bagian Network dan bagian Host. Pembagian ditentukan oleh subnet mask.\n\nPrivate IP (tidak dirutekan di Internet): 10.0.0.0/8, 172.16.0.0/12, 192.168.0.0/16. Public IP adalah alamat yang unik di Internet.\n\nBlok 192.0.2.0/24, 198.51.100.0/24 dan 203.0.113.0/24 dicadangkan khusus untuk dokumentasi dan contoh - itulah sebabnya HACKLAB memakai 192.0.2.x pada target simulasi.',
'IPv4, Octet, Private IP, Public IP, Network, Host',15,1,'Published'),
('Subnet Mask, CIDR dan Gateway',6,'Theory',
'Subnet mask menentukan batas antara bagian network dan host. Contoh: 255.255.255.0 sama dengan /24 (24 bit pertama adalah network).\n\nJaringan /24 memiliki 256 alamat, 254 di antaranya dapat dipakai host (alamat pertama = network, terakhir = broadcast).\n\nDefault gateway adalah alamat router yang dipakai host untuk menuju jaringan lain. Jika gateway salah, perangkat bisa berkomunikasi di LAN tetapi tidak bisa ke Internet.',
'Subnet Mask, CIDR, Gateway, Broadcast',15,1,'Published'),
('DNS dan DHCP',7,'Theory',
'DNS (Domain Name System) menerjemahkan nama domain seperti example.com menjadi alamat IP. Berjalan pada port 53 (UDP dan TCP).\n\nDHCP (Dynamic Host Configuration Protocol) memberikan konfigurasi jaringan otomatis (IP, subnet mask, gateway, DNS) kepada perangkat yang baru terhubung.\n\nDari sisi keamanan, DNS log sangat berguna untuk melihat situs apa yang diakses perangkat, sedangkan DHCP log membantu memetakan IP ke perangkat tertentu saat investigasi.',
'DNS, DHCP, Port 53, Lease',12,1,'Published'),
('TCP vs UDP',8,'Theory',
'TCP bersifat connection-oriented: ada three-way handshake (SYN, SYN-ACK, ACK), data dijamin sampai dan berurutan. Dipakai oleh HTTP, HTTPS, SSH, FTP.\n\nUDP bersifat connectionless: cepat, tanpa jaminan pengiriman. Dipakai oleh DNS, streaming, VoIP.\n\nPort adalah nomor 0-65535 yang menandai layanan pada sebuah host. Well-known ports: 22 SSH, 53 DNS, 80 HTTP, 443 HTTPS, 3306 MySQL.',
'TCP, UDP, Handshake, Port',12,1,'Published'),
('OSI Model',9,'Theory',
'OSI memiliki 7 layer, dari atas ke bawah: 7 Application, 6 Presentation, 5 Session, 4 Transport, 3 Network, 2 Data Link, 1 Physical.\n\nTrik mengingat (dari layer 7 ke 1): All People Seem To Need Data Processing.\n\nContoh: HTTP berada di Application, TCP/UDP di Transport, IP di Network, MAC address dan switch di Data Link. TCP/IP model menyederhanakan menjadi 4 layer: Application, Transport, Internet, Network Access.',
'OSI, Layer, Encapsulation, TCP/IP',15,1,'Published'),
('Linux Directory Structure',10,'Theory',
'Linux memakai satu pohon direktori yang berawal dari root (/).\n\n/home - folder pribadi pengguna\n/etc - file konfigurasi sistem\n/var/log - file log (auth.log, syslog)\n/bin dan /usr/bin - program/perintah\n/tmp - file sementara\n/root - folder milik user root\n\nPerintah navigasi dasar: pwd (lokasi saat ini), ls -la (daftar file), cd (pindah folder), mkdir, cp, mv, rm.',
'Root, /etc, /var/log, pwd, ls, cd',12,1,'Published'),
('File Permission dan Ownership',11,'Theory',
'Setiap file memiliki permission untuk tiga kelompok: owner (user), group, dan others. Setiap kelompok punya hak r (read=4), w (write=2), x (execute=1).\n\nContoh -rwxr-xr-x: owner rwx (7), group r-x (5), others r-x (5) sehingga nilai numeriknya 755.\n\nPerintah: chmod 640 file (rw-r-----), chown user:group file, ls -l untuk melihat permission.\n\nPrinsip Least Privilege: berikan hak akses sekecil mungkin yang masih cukup untuk bekerja. Permission 777 hampir selalu merupakan kesalahan konfigurasi.',
'chmod, chown, Permission, Least Privilege',15,1,'Published'),
('Membaca System Logs di Linux',12,'Theory',
'Log di Linux umumnya berada di /var/log.\n\n- /var/log/auth.log (Debian/Ubuntu) atau /var/log/secure (RHEL): percobaan login dan sudo.\n- /var/log/syslog: pesan sistem umum.\n- journalctl: membaca log systemd.\n\nPerintah berguna: tail -f untuk memantau log langsung, grep "Failed password" untuk mencari login gagal, wc -l untuk menghitung baris.',
'auth.log, syslog, journalctl, grep, tail',10,1,'Published'),
('Membaca Hasil Port Scan',13,'Theory',
'Port state: open (ada layanan yang menerima koneksi), closed (host merespons tetapi tidak ada layanan), filtered (firewall menyaring sehingga tidak ada respons jelas).\n\nSetiap port open memperluas attack surface. Evaluasi: apakah layanan memang dibutuhkan, apakah versi terbaru, dan apakah perlu dibatasi hanya untuk jaringan internal.\n\nContoh risiko: FTP (21) mengirim data tanpa enkripsi; Telnet (23) tanpa enkripsi; database seperti MySQL (3306) tidak seharusnya terbuka ke jaringan luas. Rekomendasi: tutup layanan yang tidak perlu, batasi dengan firewall, gunakan versi terenkripsi (SFTP, SSH, HTTPS).',
'Open, Closed, Filtered, Attack Surface, Hardening',15,1,'Published'),
('Hashing vs Encryption',14,'Theory',
'Encryption bersifat dua arah: data dapat dikembalikan dengan kunci. Hashing bersifat satu arah: dari hash tidak dapat dikembalikan ke data asli.\n\nPassword harus di-hash, bukan dienkripsi. MD5 dan SHA-256 polos terlalu cepat dihitung sehingga mudah ditebak secara massal. Gunakan algoritma yang sengaja lambat dan memakai salt: bcrypt, Argon2, atau PBKDF2.\n\nSalt adalah data acak unik per pengguna yang ditambahkan sebelum hashing, sehingga dua pengguna dengan password sama menghasilkan hash berbeda. Coba tool Hash Demonstrator untuk melihatnya langsung.',
'Hash, Salt, bcrypt, Argon2, PBKDF2',15,1,'Published'),
('SQL Injection dan Prepared Statements',15,'Case Study',
'SQL Injection terjadi ketika input pengguna disambung langsung ke string query sehingga input tersebut dapat mengubah struktur query.\n\nContoh kode rentan (Java):\n"SELECT * FROM users WHERE username=\'" + input + "\'"\n\nPerbaikan utama: Prepared Statement (parameterized query) yang memisahkan perintah SQL dari data:\n"SELECT * FROM users WHERE username = ?"\n\nPraktik pendukung: validasi input, hak akses database seminimal mungkin, pesan error yang tidak membocorkan detail, dan pengujian rutin. Gunakan SQL Security Lab untuk melihat perbandingan keduanya dalam simulasi.',
'SQL Injection, Prepared Statement, Input Validation',20,1,'Published'),
('Failed Login dan Pola Mencurigakan',16,'Case Study',
'Banyak percobaan login gagal dari satu IP dalam waktu singkat adalah indikator klasik brute force atau password guessing.\n\nLangkah analisis: (1) kumpulkan log autentikasi, (2) hitung kegagalan per IP dan per username, (3) cari login berhasil setelah banyak kegagalan dari IP yang sama, (4) tentukan tindakan.\n\nRekomendasi penanganan: account lockout, rate limiting, multi-factor authentication, memblokir IP sumber, dan mereset password akun yang berhasil dimasuki. Coba Log Analyzer pada Mission 005.',
'Brute Force, Failed Login, Rate Limiting, MFA, Lockout',15,1,'Published');

-- Tools ---------------------------------------------------------------------
INSERT INTO tools (code,name,description,tool_class) VALUES
 ('TOOL-001','Network Map Viewer','Melihat peta perangkat jaringan simulasi.','NetworkMapViewer'),
 ('TOOL-002','Port Inspector','Menganalisis port dan layanan dari data simulasi.','PortInspector'),
 ('TOOL-003','HTTP Request Inspector','Melihat struktur HTTP request dan response.','HttpRequestInspector'),
 ('TOOL-004','Password Strength Auditor','Menilai kekuatan password contoh.','PasswordStrengthAuditor'),
 ('TOOL-005','Hash Demonstrator','Mempelajari perbedaan algoritma hashing.','HashDemonstrator'),
 ('TOOL-006','SQL Security Lab','Mempelajari risiko SQL Injection dan pencegahannya.','SqlSecurityLab'),
 ('TOOL-007','Log Analyzer','Menganalisis log aktivitas sistem simulasi.','LogAnalyzer'),
 ('TOOL-008','Report Builder','Membuat laporan hasil praktikum.','ReportBuilder');

-- Targets (alamat 192.0.2.0/24 = blok dokumentasi, bukan server sungguhan) -----
INSERT INTO lab_targets (code,name,simulated_ip,os,services,ports,security_level,vuln_description) VALUES
 ('TGT-001','LAB-WEB-SERVER','192.0.2.10','Ubuntu Server 22.04','HTTP, HTTPS, SSH, FTP','21/tcp/open/FTP;22/tcp/open/SSH;80/tcp/open/HTTP;443/tcp/open/HTTPS;3306/tcp/filtered/MySQL','Medium','Layanan FTP aktif tanpa enkripsi (simulasi untuk pembelajaran risiko port).'),
 ('TGT-002','LAB-DB-SERVER','192.0.2.20','Debian 12','MySQL, SSH','22/tcp/open/SSH;80/tcp/closed/HTTP;3306/tcp/open/MySQL','Low','Port database terbuka ke seluruh jaringan (seharusnya dibatasi).'),
 ('TGT-003','LAB-LINUX-SERVER','192.0.2.30','Ubuntu Server 24.04','SSH','22/tcp/open/SSH;111/tcp/filtered/RPC;445/tcp/closed/SMB','High','Konfigurasi relatif aman; dipakai untuk latihan permission dan log.'),
 ('TGT-004','LAB-CLIENT-PC','192.0.2.40','Windows 11','SMB, RDP','135/tcp/filtered/RPC;445/tcp/open/SMB;3389/tcp/open/RDP','Medium','Remote Desktop dan SMB aktif pada workstation karyawan.'),
 ('TGT-005','LAB-DNS-SERVER','192.0.2.50','Debian 12','DNS','22/tcp/filtered/SSH;53/tcp/open/DNS;53/udp/open/DNS','High','Server DNS internal dengan konfigurasi baik.');

-- Labs --------------------------------------------------------------------------
INSERT INTO labs (code,name,module_id,lab_type,difficulty,description,objective,scenario,target_id,tool_id,expected_result,hint,solution,question,answer_key,xp_reward,status) VALUES
('LAB-001','Network Discovery Lab',4,'Guided Practice','Beginner','Mengenali perangkat dalam jaringan simulasi.','Mengidentifikasi server, router, dan client.','Anda baru bergabung di tim IT sebuah perusahaan fiktif dan diminta membuat inventaris perangkat pada jaringan lab.',NULL,1,'Peta jaringan menampilkan 5 perangkat dengan IP berbeda.','Hitung kotak perangkat yang terhubung ke router pada peta.','Peta jaringan menunjukkan 5 target: web server, DB server, Linux server, client PC, dan DNS server.','Berapa jumlah perangkat target pada peta jaringan simulasi?','5|lima',50,'Published'),
('LAB-002','Port Reading Lab',13,'Guided Practice','Beginner','Membaca hasil pemeriksaan port dari data simulasi.','Mengenali layanan berdasarkan nomor port.','Tim keamanan meminta Anda menginterpretasikan hasil pemeriksaan port pada server web.',1,2,'Tabel port menampilkan state, layanan, dan risiko.','Pilih LAB-WEB-SERVER lalu jalankan simulasi scan. Perhatikan kolom Service.','Port 22 pada TCP dipakai oleh layanan SSH (Secure Shell).','Layanan apa yang berjalan pada port 22/tcp?','ssh|secure shell',50,'Published'),
('LAB-003','Linux Permission Lab',11,'Guided Practice','Beginner','Memahami permission file Linux.','Menerjemahkan permission simbolik menjadi angka.','Sebuah script di LAB-LINUX-SERVER memiliki permission -rwxr-xr-x dan Anda perlu mencatat nilai numeriknya.',3,NULL,'Nilai chmod yang benar.','r=4, w=2, x=1. Jumlahkan per kelompok: owner, group, others.','rwx = 4+2+1 = 7, r-x = 4+0+1 = 5, r-x = 5. Jadi 755.','Berapa nilai chmod numerik untuk permission rwxr-xr-x?','755',50,'Published'),
('LAB-004','Password Strength Lab',14,'Guided Practice','Intermediate','Menilai kekuatan password contoh.','Memahami entropi dan faktor kekuatan password.','Kebijakan password perusahaan akan diperbarui; Anda menguji beberapa contoh password.',NULL,4,'Skor dan estimasi waktu tebak password.','Panjang password berpengaruh lebih besar pada entropi dibanding sekadar mengganti huruf dengan simbol.','Passphrase panjang memiliki entropi lebih tinggi daripada password pendek yang rumit.','Mana yang lebih kuat: "P@ssw0rd" atau "kuda-biru-lari-pagi-2026"? (jawab: pendek / panjang)','panjang|passphrase|kuda-biru-lari-pagi-2026',75,'Published'),
('LAB-005','Hashing Lab',14,'Guided Practice','Intermediate','Membandingkan MD5, SHA-256, dan PBKDF2.','Memahami peran salt.','Anda memeriksa bagaimana aplikasi sebaiknya menyimpan password pengguna.',NULL,5,'Hash PBKDF2 berbeda untuk input yang sama.','Jalankan PBKDF2 dua kali dengan input sama dan bandingkan hasilnya.','Salt acak membuat hash berbeda walau password sama, sehingga serangan massal sulit dilakukan.','Data acak apa yang ditambahkan sebelum hashing agar hash password yang sama berbeda? (satu kata)','salt',75,'Published'),
('LAB-006','Log Reading Lab',15,'Guided Practice','Intermediate','Membaca log autentikasi simulasi.','Menemukan baris login gagal.','Administrator meminta ringkasan aktivitas login pada server simulasi.',3,7,'Ringkasan jumlah login gagal per IP.','Gunakan Log Analyzer pada log contoh dan lihat tabel IP.','Log berisi puluhan baris dengan pola login gagal berulang dari satu IP.','Berkas log apa di Ubuntu yang menyimpan percobaan login? (nama file)','auth.log|/var/log/auth.log',75,'Published');

INSERT INTO lab_steps (lab_id,step_no,instruction) VALUES
(1,1,'Baca materi "Introduction to Computer Networks" bila belum.'),(1,2,'Klik "Open Tool" untuk membuka Network Map Viewer.'),(1,3,'Klik setiap perangkat untuk melihat OS, IP, dan layanannya.'),(1,4,'Hitung jumlah perangkat lalu isi jawaban.'),
(2,1,'Buka Port Inspector dan pilih target LAB-WEB-SERVER.'),(2,2,'Tekan Run Simulated Scan.'),(2,3,'Amati kolom Port, State, Service, dan Risk.'),(2,4,'Jawab pertanyaan tentang port 22.'),
(3,1,'Ingat nilai r=4, w=2, x=1.'),(3,2,'Hitung nilai tiap kelompok (owner, group, others).'),(3,3,'Gabungkan tiga angka menjadi nilai chmod.'),
(4,1,'Buka Password Strength Auditor.'),(4,2,'Ketik P@ssw0rd dan catat skor serta estimasi waktu.'),(4,3,'Ketik kuda-biru-lari-pagi-2026 dan bandingkan.'),
(5,1,'Buka Hash Demonstrator.'),(5,2,'Masukkan sebuah kata dan lihat MD5 serta SHA-256.'),(5,3,'Tekan PBKDF2 dua kali dan bandingkan hasilnya.'),
(6,1,'Buka Log Analyzer.'),(6,2,'Tekan Analyze pada log contoh.'),(6,3,'Baca ringkasan lalu jawab pertanyaan.');

-- Missions ----------------------------------------------------------------------
INSERT INTO missions (code,name,category,difficulty,story,objective,required_knowledge,prerequisite_lab_id,hint,solution,question,answer_key,xp_reward,status) VALUES
('MIS-001','Network Mapping Investigation','Network Security','Beginner','Sebuah perusahaan fiktif memiliki lima perangkat yang belum terdaftar. Anda harus mengenali fungsi setiap perangkat berdasarkan diagram jaringan.','Mengidentifikasi router, server, DNS, dan client.','Networking',NULL,'Cari perangkat dengan nama DNS pada peta jaringan.','LAB-DNS-SERVER memakai alamat simulasi 192.0.2.50.','Berapa IP simulasi dari LAB-DNS-SERVER?','192.0.2.50',50,'Published'),
('MIS-002','Port Analysis Investigation','Network Security','Intermediate','Tim keamanan mendapatkan hasil pemeriksaan port dari server simulasi dan perlu menilai risikonya.','Mengidentifikasi layanan berdasarkan port dan membuat rekomendasi pengamanan.','Networking, Port Analysis',2,'Fokus pada LAB-DB-SERVER. Layanan database seharusnya tidak terbuka luas.','Port 3306/tcp (MySQL) terbuka pada LAB-DB-SERVER. Rekomendasi: batasi akses hanya dari server aplikasi dengan firewall.','Port berapa pada LAB-DB-SERVER yang berisiko tinggi karena layanan database terbuka?','3306',100,'Published'),
('MIS-003','Password Security Audit','Password Security','Intermediate','Administrator ingin mengetahui apakah kebijakan password karyawan sudah cukup kuat.','Menilai contoh password dan merekomendasikan perlindungan akun.','Password Security, Hashing',4,'Uji keempat password pada Password Strength Auditor.','Pilihan (c) paling kuat karena panjang dan unik. Rekomendasi: passphrase panjang, MFA, dan password manager.','Password manakah yang paling kuat? (a) Admin123  (b) qwerty  (c) Kuda-Biru-Lari-Pagi-2026!  (d) P@ssw0rd  - jawab dengan huruf.','c',100,'Published'),
('MIS-004','Web Application Security Analysis','Web Security','Advanced','Aplikasi toko online simulasi diduga memiliki kelemahan dalam pengolahan input database.','Mengenali konsep SQL Injection dan memperbaiki query menggunakan prepared statements.','Web Security, SQL',5,'Buka SQL Security Lab dan lihat perbedaan query tersambung vs berparameter.','Gunakan prepared statements (parameterized queries) agar input diperlakukan sebagai data.','Apa mekanisme perbaikan utama terhadap SQL Injection? (dua kata)','prepared statements|prepared statement|parameterized queries|parameterized query',150,'Published'),
('MIS-005','Security Log Investigation','Defensive Security','Advanced','Server simulasi menunjukkan banyak aktivitas login gagal.','Membaca log, mengidentifikasi pola mencurigakan, dan menyusun rekomendasi penanganan.','Defensive Security, Linux Logs',6,'Gunakan Log Analyzer dan lihat IP dengan jumlah gagal terbanyak.','IP 198.51.100.77 melakukan 14 percobaan gagal lalu berhasil login. Tindakan: blokir IP, reset password akun, aktifkan MFA dan rate limiting.','Alamat IP mana yang paling banyak gagal login?','198.51.100.77',150,'Published');

INSERT INTO mission_steps (mission_id,step_no,instruction,target_id,tool_id) VALUES
(1,1,'Buka Network Map Viewer dan periksa semua perangkat.',NULL,1),(1,2,'Tentukan fungsi tiap perangkat dari nama dan layanannya.',5,1),
(2,1,'Pilih LAB-DB-SERVER pada Port Inspector.',2,2),(2,2,'Jalankan scan simulasi dan nilai risikonya.',2,2),(2,3,'Susun rekomendasi pengamanan.',NULL,NULL),
(3,1,'Uji empat password contoh.',NULL,4),(3,2,'Bandingkan skor, entropi, dan estimasi waktu tebak.',NULL,4),
(4,1,'Bandingkan query rentan dengan prepared statement.',NULL,6),(4,2,'Tulis perbaikan query yang aman.',NULL,6),
(5,1,'Analisis log autentikasi simulasi.',3,7),(5,2,'Identifikasi IP mencurigakan dan susun rekomendasi.',NULL,7);

-- Badges ---------------------------------------------------------------------------
INSERT INTO badges (code,name,description,rule_type,rule_value) VALUES
 ('B-FIRST-LESSON','First Steps','Menyelesaikan 1 lesson.','LESSONS',1),
 ('B-READER','Dedicated Reader','Menyelesaikan 10 lesson.','LESSONS',10),
 ('B-FIRST-LAB','Lab Rookie','Menyelesaikan 1 lab.','LABS',1),
 ('B-LAB-5','Lab Regular','Menyelesaikan 5 lab.','LABS',5),
 ('B-FIRST-MISSION','Mission Starter','Menyelesaikan 1 misi.','MISSIONS',1),
 ('B-MISSION-5','Mission Master','Menyelesaikan 5 misi.','MISSIONS',5),
 ('B-XP-500','Rising Star','Mengumpulkan 500 XP.','XP',500),
 ('B-XP-2000','Cyber Veteran','Mengumpulkan 2000 XP.','XP',2000);

INSERT INTO announcements (title,message,created_by) VALUES
 ('Selamat datang di HACKLAB','Mulai dari PATH-00 lalu lanjut ke Networking. Semua praktik dilakukan hanya pada target simulasi di dalam aplikasi. Selamat belajar!',1);
