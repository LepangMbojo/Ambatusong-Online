<<<<<<< HEAD
# AmbaTuSong-Rhythm-game-dengan-lagu-lagu-daerah-dan-pop

## Anggota Kelompok:
1. M.Khalid Al Rejeki (F1D02310122)
2. Salsa Reike Maharani (F1D02310136)
3. Zainul Majdi (F1D02310028)
4. Nur Adinda Juniarti (F1D02310129)
## Deskripsi Program:
Rhythm Game "Ambatusong" adalah sebuah game ritme (rhythm game) 2D yang dikembangkan menggunakan bahasa pemrograman Java dengan pendekatan Object-Oriented Programming (OOP). Game ini terinspirasi dari game rhythm terkenal seperti osu!, Guitar Hero, dimana pemain harus menekan tombol keyboard sesuai dengan timing yang tepat mengikuti irama musik.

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
    ├── game/     GameEngine, ScoreManager, Grade              (logika game, tanpa UI)
    │   ├── note/        Note, TapNote, HoldNote, Judgement
    │   ├── beatmap/     BeatmapLoader, BeatmapRepository, Beatmap
    │   └── multiplayer/ BattleSession, BattleResult
    └── ui/
        ├── AppFrame, Navigator, ScreenLifecycle               (navigasi halaman)
        ├── common/  Theme, Components, BackgroundPanel, Async, CredentialsFormPanel
        ├── screen/  Login, Register, Menu, MultiplayerMenu, RoomLobby, SongSelect, Result
        └── game/    SinglePlayerGamePanel, MultiplayerGamePanel, renderer, input
```

Aturan dependensi: `ui` → `service`/`game` → `network`/`model`. Kelas di `game`,
`service`, dan `network` tidak mengimpor Swing, dan panel tidak memanggil socket langsung.
=======
# Ambatusong-Online
>>>>>>> 88350bcccf33881c0be6f06c2940e809427e71ca
