# AmbaTuSong Online

Rhythm game dengan lagu-lagu daerah dan pop, bisa dimainkan sendiri atau battle 1 lawan 1 lewat jaringan.

## Anggota Kelompok:
1. M.Khalid Al Rejeki (F1D02310122)
2. Samsul Rizal (F1D02310025)
3. Rifky Akbar Utomo Putra (F1D02310149)
4. I Nyoman Swardi Jaya Putra (F1D02310057)
5. Juan Jordan Anugrah (F1D02310061)

## Deskripsi Program:
Rhythm Game "Ambatusong" adalah sebuah game ritme (rhythm game) 2D yang dikembangkan menggunakan bahasa pemrograman Java dengan pendekatan Object-Oriented Programming (OOP). Game ini terinspirasi dari game rhythm terkenal seperti osu!, Guitar Hero, dimana pemain harus menekan tombol keyboard sesuai dengan timing yang tepat mengikuti irama musik.

Selain single player, game ini punya mode **multiplayer online**: dua pemain masuk ke room yang sama, lalu bertanding memainkan lagu yang sama secara bersamaan. Skor dan input kedua pemain dikirim lewat jaringan secara real-time.

## Mekanisme Game
### 1. Tap Note (Note Tekan):

- Note biasa yang muncul di lane tertentu

- Pemain harus menekan tombol tepat ketika note mencapai garis hit

- Menghilang setelah berhasil ditekan atau terlewat

### 2. Hold Note (Note Tahan):

- Note dengan durasi panjang yang ditampilkan sebagai "ekor"

- Pemain harus menahan tombol dari awal sampai akhir note

- Sistem penilaian berdasarkan ketepatan melepas tombol

### 3. Sistem Penilaian (Judgement)
- PERFECT (±0.05 detik): 300 poin + combo multiplier

- GOOD (±0.12 detik): 100 poin + combo multiplier

- MISS (±0.5 detik): 0 poin + reset combo

### 4. Sistem Combo & Score
- Combo meningkat dengan setiap note yang berhasil (kecuali MISS)

- Multiplier score: 1 + (combo / 100)

- Score = Base Score × Multiplier

## Mode Multiplayer

### Alur Bermain
1. Login, lalu pilih **Multiplayer**.
2. Pemain pertama menekan **Create Room** dan mendapat Room ID, lalu Room ID dibagikan ke temannya.
3. Pemain kedua menekan **Join Room** dan memasukkan Room ID tersebut.
4. Host menekan **START BATTLE** dan memilih lagu.
5. Kedua client menunggu sampai saling terhubung, lalu intro **AMBA – TU – SONG** berjalan bersamaan.
6. Selama bermain, layar kiri adalah papan kita dan layar kanan adalah papan lawan.
7. Setelah lagu selesai, muncul kartu hasil: menang, kalah, atau seri, beserta statistik PERFECT, GOOD, MISS, max combo, dan akurasi.

Tekan ESC dua kali untuk menyerah. Lawan akan melihat status **KELUAR** dan menang WO.

### Fitur Jaringan
- **Countdown sinkron**: intro baru mulai setelah client menerima paket dari lawan, jadi kedua pemain mulai hampir bersamaan.
- **Input bertimestamp**: setiap input membawa waktu lagu saat tombol ditekan, jadi input lawan tetap dinilai tepat walaupun paketnya terlambat.
- **Heartbeat**: status dikirim minimal tiap 250 ms, jadi paket UDP yang hilang tergantikan oleh paket berikutnya.
- **Deteksi koneksi lawan**: status lawan ditampilkan sebagai ONLINE, SINYAL LEMAH (lebih dari 1,5 detik tanpa paket), TERPUTUS (lebih dari 5 detik), SELESAI, atau KELUAR.
- **Menunggu skor akhir**: setelah lagu selesai, client menunggu skor final lawan paling lama 3 detik sebelum menampilkan hasil.

## Jaringan: TCP dan UDP

Game ini memakai dua protokol sekaligus, sesuai kebutuhan masing-masing data.

| | TCP (port 5000) | UDP (port 5001) |
|---|---|---|
| Kelas | `TcpClient` | `UdpClient` |
| Dipakai untuk | Login, create/join/leave room, `START_GAME`, update room | Event game real-time selama battle |
| Alasan | Harus sampai dan berurutan (data akun dan room tidak boleh hilang) | Cepat dan ringan; paket yang hilang tidak masalah karena segera diganti paket berikutnya |

### Format Pesan
Semua pesan berupa teks yang dipisah dengan `|` (didefinisikan di `Protocol`).

**TCP**
```
LOGIN|username|password          -> LOGIN_SUCCESS|id|username
CREATE_ROOM                      -> ROOM_CREATED|roomId
JOIN_ROOM|roomId                 -> ROOM_JOINED|roomId
GET_UDP_TOKEN                    -> UDP_TOKEN|token
START_GAME|namaBeatmap.json      (push ke semua pemain di room)
ROOM_UPDATE|roomId|jumlah|max|hostId|id:nama,id:nama   (push dari server)
```

**UDP**
```
REGISTER|token                   -> REGISTER_SUCCESS
GAME|token|STATE|skor|combo|READY/PLAYING/FINISHED/LEFT
GAME|token|INPUT|PRESS/RELEASE|lane|waktuLagu
```
Server meneruskan event game ke lawan dalam bentuk `EVENT|id|username|tipe|payload`.

Token UDP diminta lewat TCP (`GET_UDP_TOKEN`). Dengan begitu server tahu paket UDP mana milik user yang sudah login.

## Thread dan Sinkronisasi

### Thread yang Berjalan di Client

| Thread | Tempat | Tugas |
|---|---|---|
| Event Dispatch Thread (EDT) | Swing | Menggambar UI dan menangani input keyboard/mouse |
| `TCP-Listener` | `TcpClient.listenToServer()` | Terus membaca pesan dari server. Pesan *push* diteruskan ke listener, sisanya dimasukkan ke antrean balasan |
| `UDP-Listener` | `UdpClient.startListening()` | Terus menerima paket UDP selama di lobby atau battle |
| `Battle-UDP-Connect` | `BattleSession.connect()` | Meminta token dan mendaftarkan UDP tanpa membuat layar freeze |
| SwingWorker | `Async.run()` | Menjalankan request jaringan (login, create/join room) di background, lalu hasilnya dikembalikan ke EDT |
| `Game-Loop` | `SinglePlayerGamePanel.run()` | Game loop mode single player |
| Swing `Timer` (16 ms) | `MultiplayerGamePanel` | Frame loop mode battle, dijalankan di EDT |

Thread jaringan dibuat sebagai *daemon thread*, jadi otomatis berhenti ketika aplikasi ditutup.

### Sinkronisasi Antar-Thread

- **`synchronized` method**: `TcpClient.connect()`, `sendAndReceive()`, `sendMessage()`, `isConnected()`, dan `disconnect()` memakai `synchronized`. Dengan begitu dua request tidak bisa saling menyela; misalnya balasan `JOIN_ROOM` tidak akan tertukar dengan balasan request lain.
- **`synchronized` block**: `LobbyChannel.open()` memakai `synchronized (this)` saat mengecek dan memasang kanal UDP, ditambah *generation counter*. Ini mencegah dua socket UDP terbuka bersamaan dan membuang hasil `open()` yang datang terlambat setelah lobby ditinggalkan.
- **`synchronized` static**: `SoundEffects.loadAll()`/`play()` dan `BackgroundPanel.loadBackground()` supaya resource hanya dimuat sekali walaupun dipanggil dari beberapa thread.
- **`volatile`**: flag seperti `running`, `listening`, dan `finished` dibaca oleh thread lain, jadi dibuat `volatile` agar perubahan nilainya langsung terlihat.
- **Koleksi thread-safe**:
  - `LinkedBlockingQueue` untuk antrean balasan TCP. Thread listener mengisi, thread pengirim menunggu dengan `poll()` + timeout.
  - `CopyOnWriteArrayList` untuk daftar listener dan daftar note, yang bisa dibaca saat ada thread lain menambah atau menghapus.
- **Pindah ke UI thread**: data dari thread jaringan tidak langsung mengubah UI. `SwingUtilities.invokeLater()` dipakai untuk memindahkan pekerjaannya ke EDT. Di `BattleSession`, semua paket UDP dipindahkan ke EDT lewat `uiExecutor`, sehingga state battle hanya diubah oleh satu thread dan tidak perlu dikunci.

## Compile & Run

Compile (daftar file ada di `sources.txt`):
```
javac -encoding UTF-8 -d bin -cp "lib/*" @sources.txt
```

Run:
```
java -cp "bin;lib/*" Main
```

Alamat server bisa diganti tanpa compile ulang:
```
java -Dambatusong.host=127.0.0.1 -cp "bin;lib/*" Main
```

Jika menambah file `.java` baru, perbarui `sources.txt` (Git Bash):
```
(cd src && find . -name '*.java' | sed 's|^\./|src/|' | sort) > sources.txt
```

## Struktur Kode

```
src/
├── Main.java                      launcher → ambatusong.App
└── ambatusong/
    ├── App.java                   merakit service + jendela utama
    ├── config/   AppConfig        host/port server, path resource, ukuran window
    ├── model/    Session, RoomState
    ├── network/  TcpClient, UdpClient, Protocol, GameEvent   (transport + format pesan)
    ├── service/  AuthService, RoomService, LobbyChannel      (aturan login & room)
    ├── audio/    MusicPlayer, SoundEffects, Sfx
    ├── game/     GameEngine, ScoreManager, Grade, PlayStats   (logika game, tanpa UI)
    │   ├── note/        Note, TapNote, HoldNote, Judgement
    │   ├── beatmap/     BeatmapLoader, BeatmapRepository, Beatmap
    │   └── multiplayer/ BattleSession, BattlePhase, BattleResult, OpponentStatus, LaneActivity
    └── ui/
        ├── AppFrame, Navigator, ScreenLifecycle               (navigasi halaman)
        ├── common/  Theme, Components, BackgroundPanel, Async, CredentialsFormPanel
        ├── screen/  Login, Register, Menu, MultiplayerMenu, RoomLobby, SongSelect, Result
        └── game/    SinglePlayerGamePanel, MultiplayerGamePanel, BattleRenderer,
                     BattleOverlay, renderer, input