# Catatan Perubahan: Refactor Separation of Concerns

Dokumen ini menjelaskan perubahan struktur kode AmbaTuSong: kode dipisah per
tanggung jawab tanpa mengubah cara bermain.

---

## Ringkasan

| | Sebelum | Sesudah |
|---|---|---|
| Jumlah file Java | 13 file, semuanya di default package | 50 file di package `ambatusong` + launcher `Main.java` |
| File terbesar | `MultiplayerGamePanel.java` (1003 baris), `RhythmGame.java` (858 baris) | Paling besar `BattleSession.java` (376 baris, sebagian besar komentar dan getter) |
| Alamat server | Di-hardcode di 3 tempat | Satu tempat (`AppConfig`), bisa diganti lewat parameter |
| Format pesan server | String `"ROOM_UPDATE\|"` dll. tersebar di panel | Dikumpulkan di `Protocol` |
| Navigasi halaman | Method `static` di `Main` dipanggil dari mana saja | Interface `Navigator` |

---

## Masalah pada Struktur Lama

1. **`RhythmGame.java` mengerjakan semuanya:** tampilan, game loop, input keyboard,
   audio, SFX, model note, skor, dan parsing JSON, semua dalam satu file.
2. **Logika game bergantung pada UI.** `GameEngine` memanggil `Main.showResult()`
   langsung, dan `TapNote`/`HoldNote` memutar suara sendiri.
3. **Panel berbicara langsung dengan socket.** `LoginPanel`, `MultiplayerMenuPanel`,
   dan `RoomLobbyPanel` membuat pesan TCP, mengirimnya, dan mem-parsing balasannya
   di dalam `SwingWorker`.
4. **Banyak kode duplikat:**
   - Kode koneksi UDP ada dua salinan (lobby dan battle).
   - Kode gambar latar ada di 5 panel.
   - Form login dan register hampir identik.
   - Perhitungan posisi note ada di dua renderer.
5. **`Main` jadi "god object":** semua panel memanggil method static-nya, dan
   aturan "kapan game dihentikan" ditulis sebagai rangkaian `if (cardName.equals(...))`.

---

## Struktur Baru

```
src/
├── Main.java                         Launcher: hanya memanggil ambatusong.App
└── ambatusong/
    ├── App.java                      Merakit TcpClient → service → AppFrame
    │
    ├── config/
    │   └── AppConfig                 Host/port server, timeout, path resource, ukuran window
    │
    ├── model/
    │   ├── Session                   Data user yang sedang login
    │   └── RoomState                 Kondisi room (hasil ROOM_UPDATE)
    │
    ├── network/                      ── TRANSPORT ──
    │   ├── TcpClient                 Koneksi TCP, antrean balasan, listener push
    │   ├── UdpClient                 Koneksi UDP, register token, listener
    │   ├── Protocol                  Nama perintah & helper format pesan
    │   └── GameEvent                 Parser pesan EVENT|id|user|type|payload
    │
    ├── service/                      ── ATURAN BISNIS ──
    │   ├── AuthService               Validasi input + login/logout
    │   ├── RoomService               Create/join/leave room, START_GAME, buka kanal UDP,
    │   │                             subscribe event room (ROOM_UPDATE, START_GAME, ...)
    │   ├── LobbyChannel              Kanal UDP selama di lobby (event START, tes UDP)
    │   └── ServerRejectedException   Server membalas tapi menolak permintaan
    │
    ├── audio/
    │   ├── MusicPlayer               Lagu beatmap (sekaligus jam permainan)
    │   ├── SoundEffects              Pool clip SFX
    │   └── Sfx                       Daftar efek suara (enum)
    │
    ├── game/                         ── LOGIKA GAME (tanpa Swing) ──
    │   ├── GameEngine                Jam lagu, penilaian input, skor, event selesai
    │   ├── ScoreManager              Skor & combo
    │   ├── Grade                     S / A / B / C dari skor
    │   ├── note/
    │   │   ├── Note, TapNote, HoldNote   Aturan note → mengembalikan Judgement
    │   │   └── Judgement             PERFECT / GOOD / MISS
    │   ├── beatmap/
    │   │   ├── BeatmapLoader         JSON → Beatmap
    │   │   ├── BeatmapRepository     Daftar & cari file beatmap
    │   │   ├── Beatmap               Beatmap yang sudah dimuat
    │   │   └── BeatmapFile           Struktur JSON (untuk Gson)
    │   └── multiplayer/
    │       ├── BattleSession         Dua engine + sinkronisasi input/skor via UDP
    │       └── BattleResult          Hasil battle + teks pemenang
    │
    └── ui/                           ── TAMPILAN ──
        ├── AppFrame                  JFrame + CardLayout, implementasi Navigator
        ├── Navigator                 Interface perpindahan halaman
        ├── ScreenLifecycle           Hook onShow() / onHide() untuk panel
        ├── common/
        │   ├── Theme                 Warna, font, warna lane
        │   ├── Components            Pembuat tombol/label seragam, drawCentered
        │   ├── BackgroundPanel       Panel dengan gambar latar + overlay gelap
        │   ├── CredentialsFormPanel  Form username/password (Login & Register)
        │   └── Async                 Pembungkus SwingWorker (background → UI thread)
        ├── screen/
        │   ├── LoginPanel, RegisterPanel, MenuPanel
        │   ├── MultiplayerMenuPanel, RoomLobbyPanel
        │   └── SongSelectPanel, ResultPanel
        └── game/
            ├── SinglePlayerGamePanel   Game loop + input (dulu RhythmGame)
            ├── SinglePlayerRenderer    Gambar lane, note, skor, intro "AMBA TU SONG"
            ├── MultiplayerGamePanel    Timer frame + input → BattleSession
            ├── BattleRenderer          Gambar layar battle kiri/kanan
            ├── NoteGeometry            Hitung posisi note & ekor hold note
            ├── LaneInputHandler        Keyboard → GameEngine (single player)
            └── LaneKeyBindings         Tombol S D J K L ↔ lane
```

### Aturan dependensi

```
ui  ──►  service  ──►  network
 │          │
 └──►  game ┴──►  model / audio / config
```

- `game`, `service`, `network`, `model`, `audio`, dan `config` **tidak mengimpor**
  `javax.swing` atau `java.awt`.
- Panel di `ui` **tidak memakai** `network` secara langsung; semua lewat `service`.
- Panel **tidak mengenal JFrame**; perpindahan halaman lewat `Navigator`.

---

## Peta File Lama → Baru

| File lama | Dipindah ke |
|---|---|
| `Main.java` | `ambatusong/App.java` (rakit objek), `ui/AppFrame.java` (window & navigasi), `ui/Navigator.java`; `Main.java` tinggal launcher |
| `Session.java` | `model/Session.java` (field `currentSongTitle` dihapus; Retry kini disimpan di `ResultPanel`) |
| `TcpClient.java` | `network/TcpClient.java` (bukan singleton lagi; dibuat sekali di `App`) |
| `UdpClient.java` | `network/UdpClient.java` |
| `LoginPanel.java` | `ui/screen/LoginPanel.java` + `service/AuthService.java` |
| `RegisterPanel.java` | `ui/screen/RegisterPanel.java` |
| `MenuPanel.java` | `ui/screen/MenuPanel.java` |
| `MultiplayerMenuPanel.java` | `ui/screen/MultiplayerMenuPanel.java` + `service/RoomService.java` |
| `RoomLobbyPanel.java` | `ui/screen/RoomLobbyPanel.java` + `service/RoomService.java` + `service/LobbyChannel.java` + `model/RoomState.java` |
| `SongSelectPanel.java` | `ui/screen/SongSelectPanel.java` + `game/beatmap/BeatmapRepository.java` |
| `ResultPanel.java` | `ui/screen/ResultPanel.java` + `game/Grade.java` |
| `RhythmGame.java` | `ui/game/SinglePlayerGamePanel`, `ui/game/SinglePlayerRenderer`, `ui/game/LaneInputHandler`, `game/GameEngine`, `game/ScoreManager`, `game/note/*`, `game/beatmap/*`, `audio/*` |
| `MultiplayerGamePanel.java` | `ui/game/MultiplayerGamePanel`, `ui/game/BattleRenderer`, `game/multiplayer/BattleSession`, `game/multiplayer/BattleResult` |

---

## Perubahan Desain Penting

### 1. GameEngine tidak lagi memanggil UI
```java
// Sebelum (di dalam GameEngine)
Main.showResult(score, combo, path);

// Sesudah
engine.setOnFinished(e -> navigator.showResult(e.getScore(), e.getCombo(), e.getBeatmapPath()));
```

### 2. Note hanya berisi aturan, tidak memutar suara
`TapNote.press()`, `HoldNote.release()`, dan `checkExpired()` sekarang
**mengembalikan `Judgement`**. `GameEngine` yang menambah skor dan memutar SFX.
Aturan penilaian (window ±0.05 / ±0.12 / ±0.5 detik, multiplier combo) tidak berubah.

### 3. Panel memanggil service, bukan socket
```java
// Sesudah (MultiplayerMenuPanel)
Async.run(
        roomService::createRoom,
        roomId -> navigator.openRoomLobby(roomId, true),
        e -> showError("Gagal membuat room: ", e),
        () -> setButtonsEnabled(true)
);
```

### 4. Siklus hidup halaman
Panel yang perlu tahu kapan ditampilkan atau ditinggalkan cukup mengimplementasikan
`ScreenLifecycle`:
- `SinglePlayerGamePanel.onHide()` → hentikan game
- `MultiplayerGamePanel.onHide()` → hentikan battle
- `SongSelectPanel.onShow()` → muat ulang daftar lagu
- `MenuPanel.onShow()` → fokus keyboard

Ini menggantikan rangkaian `if (cardName.equals("MENU") || ...)` di `Main.showCard`.

### 5. Event room bertipe
`RoomService.subscribe(listener)` mem-parsing pesan push TCP lalu memanggil
`onRoomUpdate(RoomState)`, `onStartGame(String)`, atau `onStartGameFailed(String)`.
Nilai kembaliannya adalah `Runnable` untuk berhenti berlangganan.

---

## Bug yang Ikut Diperbaiki

| # | Masalah | Perbaikan |
|---|---|---|
| 1 | SFX dimuat ulang setiap kali lagu dimulai; ±20 clip audio bocor per lagu | `SoundEffects.loadAll()` hanya memuat sekali |
| 2 | `FileReader` beatmap tidak pernah ditutup | Memakai try-with-resources |
| 3 | Koneksi UDP dari battle/lobby sebelumnya bisa terpasang ke sesi baru | Penanda `generation` di `BattleSession` dan `LobbyChannel` |
| 4 | Di multiplayer, tombol `L` tidak berfungsi untuk beatmap 5 lane, padahal label "L" tampil | Memakai `LaneKeyBindings` sesuai jumlah lane |
| 5 | Thread game single-player terus berjalan setelah halaman Result muncul | Dihentikan lewat `onHide()` |
| 6 | Pesan error menampilkan nama class exception (mis. `java.io.IOException: ...`) | `Async` membuka `ExecutionException` sehingga hanya pesannya yang tampil |

---

## Cara Build & Run (berubah)

Perintah lama `javac ... src/*.java` **tidak bisa dipakai lagi** karena kode ada
di subfolder.

```bash
# Compile
javac -encoding UTF-8 -d bin -cp "lib/*" @sources.txt

# Run (perintah sama seperti sebelumnya)
java -cp "bin;lib/*" Main

# Ganti alamat server tanpa compile ulang
java -Dambatusong.host=127.0.0.1 -cp "bin;lib/*" Main
```

Parameter yang tersedia: `ambatusong.host`, `ambatusong.tcpPort`, `ambatusong.udpPort`.

`-encoding UTF-8` wajib: tanpa itu kode lama pun gagal compile di Windows
karena karakter `●`.

Jika menambah file `.java` baru, perbarui `sources.txt` (Git Bash):
```bash
(cd src && find . -name '*.java' | sed 's|^\./|src/|' | sort) > sources.txt
```

---

## Pengujian

| Yang dicek | Hasil |
|---|---|
| Compile semua file (`-Xlint:all`) | Berhasil, tanpa warning selain `serialVersionUID` |
| Aplikasi dibuka hingga halaman login | Tanpa exception |
| Memuat semua 12 beatmap di folder `beatmaps/` | Semua berhasil |
| Judgement tap note (PERFECT / GOOD / tanpa skor) | Sesuai kode lama |
| Hold note dilepas terlalu cepat / tepat waktu | MISS / PERFECT, sesuai kode lama |
| Grade dari skor (S/A/B/C) | Sesuai kode lama |
| Parsing `ROOM_UPDATE`, `EVENT`, deteksi pesan push | Sesuai |
| **Login, room, dan battle dengan server sungguhan** | **Belum dites:** butuh server yang sedang berjalan |

---

## Catatan & Pekerjaan Lanjutan

- **Folder `bin/` sudah di-build ulang.** Folder ini dilacak git; sebaiknya
  dimasukkan ke `.gitignore`.
- **Game loop single-player masih tanpa `sleep`** sehingga memakan satu core CPU
  penuh. Perilaku ini sama dengan kode lama dan sengaja tidak diubah agar timing
  permainan tidak bergeser.
- **`Session` masih berupa kelas static.** Cukup untuk saat ini, tetapi bisa
  dijadikan objek yang di-inject bila nanti dibutuhkan unit test.
- **`README.md` masih berisi conflict marker** (`<<<<<<< HEAD`) dari merge sebelumnya.
