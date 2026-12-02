<div align="center">

# 🌟 LIFE-XP Challenge

[![Mod Sürümü](https://img.shields.io/badge/Version-1.6.4-blue?logo=semver&logoColor=white)](https://github.com/Heysh1n/life-xp/releases)
[![Minecraft Sürümleri](https://img.shields.io/badge/Minecraft-1.21.1%20%7C%201.21.4%20%7C%2026.1%E2%80%9326.3-green?logo=minecraft&logoColor=white)](https://minecraft.net)
[![Mod Yükleyicileri](https://img.shields.io/badge/Mod%20Yükleyicileri-Fabric%20%7C%20NeoForge-orange?logo=minecraft&logoColor=white)](https://modrinth.com)

[![Wiki](https://img.shields.io/badge/Wikipedia%20(TR)-purple?logo=gitbook&logoColor=white)](https://github.com/Heysh1n/life-xp/wiki/Home-tr)
[![Lisans](https://img.shields.io/badge/Lisans-MIT-yellow.svg)](LICENSE)

🌐 **Language:** [English](README.md) | [Русский](README.ru.md) | [Türkçe](README.tr.md)

*Hayatta kal, güçlen ve hükmet. Deneyim puanlarını en hayati hayatta kalma kaynağına dönüştür.*

</div>

---

## 📖 LIFE-XP Challenge Nedir?

**LIFE-XP Challenge**, **Minecraft 1.21.1, 1.21.4, 26.1, 26.2 ve 26.3** için geliştirilmiş zorlu bir ilerleme ve hayatta kalma revizyon modudur. Birleşik **Architectury API + Stonecutter** monoreposu üzerine kurulu olup **Fabric** ve **NeoForge** arasında %100 özellik eşitliği sunar.

Standart Minecraft'ta deneyim seviyeleri çoğunlukla büyü basmak için harcanır ve 30. seviyeden sonra unutulur. **LIFE-XP tüm fiziksel varlığını XP çubuğuna bağlar:**

* Kırılgan başlarsın (hardcore hazır ayarlarında **0.5 kalbe** kadar düşer) ve her seviyede istikrarlı biçimde güçlenirsin.
* Her deneyim seviyesi **15 oyuncu niteliğini** dinamik olarak ölçekler (Sağlık, Hız, Saldırı Hasarı, Saldırı Hızı, Zırh Dayanıklılığı, Etkileşim Mesafesi, Kazma Hızı ve daha fazlası).
* XP'n özel simya aracılığıyla aktif bir **Enerji Kalkanı** görevi görerek gelen hasarı sağlığına ulaşmadan önce emer.
* Balık tutma, becerinin XP'ni katladığı ve avını geliştirdiği **sunucu yetkili çok modlu bir ritim mini oyununa** dönüşür.
* Savaş serileri XP kazancını **2×** seviyesine kadar artırırken ölümler yapılandırılabilir bir **Ölüm XP Vergisi** uygular.

---

## ✨ v1.6.4 Öne Çıkan Özellikler

| Özellik | Açıklama |
| --- | --- |
| **🎵 Ritim Balıkçılığı Mini Oyunları** | Dinamik `0–100%` bölünme çapalı dağılıma (küresel ve kademe bazlı), XP ölçekli isabet pencerelerine, kombo çarpanlarına, XP bahislerine ve yükseltilmiş Mükemmel droplara sahip üç sunucu yetkili mod (**Piyano**, **osu! Circles** ve isteğe bağlı **Düello Dansı**). |
| **🎚️ Dünyaya Bağlı Hazır Ayarlar ve Tek Oyunculu Arayüzü** | `LifeXpGlobalData` içinde dünya bazlı hazır ayar kaydı, sunucu başlangıcında otomatik uygulama, `Vanilla+` öneren `SingleplayerPresetScreen` ve `PresetManager` içinde sıkı ev sahibi/OP koruması. |
| **🔗 Çift Anahtarlı Kimlik Eşleme (Dual-Key)** | `LifeXpGlobalData` oyuncu ilerlemesini hem **UUID** hem de **kullanıcı adı** ile eşleyerek hibrit/çevrimdışı sunucularda (örn. Ely.by) ve resmi kullanıcı adı değişikliklerinde veri kaybını önler. |
| **$O(1)$ Dinamik Ölçekleme** | 15 oyuncu niteliği, seviye önbellekli $O(1)$ parçalı doğrusal enterpolasyon ile akıcı biçimde ölçeklenir — aynı anda binlerce seviye kazanılsa bile sıfır sunucu gecikmesi. |
| **Clumps Tarzı XP Birleştirme** | Yakındaki deneyim küreleri TPS'i korumak için dinamik olarak birleşirken başarımlar için balıkçılık/maden kaynak etiketlerini korur. |
| **Demlenebilir XP Kalkanı** | **XP Kalkanı İksiri** altındayken hasar önce sağlıktan değil XP'den düşülür (Seviye I–III boyunca %25 / %50 / %75 emilim). |
| **Özel Büyüler** | **Anomali Balıkçısı** (nadir anormal balıkçılık hazinelerini açar: Yaşam Şişesi, Dinamik XP Şişesi, Kalkan Çekirdeği) ve **XP Hasatçısı** (ekinlerden, madenlerden ve antik kalıntılardan bonus XP). |
| **Grafiksel HUD ve S2C Senkronizasyonu** | Açlık çubuğunun üzerinde 10 XP ilerleme küresi, renk değiştiren seviye göstergesi, düşük XP'de dinamik vinyet ve sunucunun aktif `maxLevel` değerine senkronize ortam kül parçacıkları. |
| **JEI / EMI Entegrasyonu** | XP Kalkanı iksir kademeleri ve yardımcı eşyalar için yerleşik oyun içi tarif ve kullanım panelleri. |
| **Seri Cinayet Çarpanı** | Peş peşe canavar öldürmelerinden **+%100 XP (2× çarpan)** seviyesine kadar bonus (hazır ayar bazında yapılandırılabilir). |

---

## 📸 Vitrin

<table>
  <tr>
    <td align="center" width="50%">
      <img src=".github/media/fishing-osu.gif" alt="Ritim Balıkçılığı: osu! Hit Circles modu" width="100%" /><br />
      <sub><b>Ritim Balıkçılığı:</b> osu! Hit Circles modu</sub>
    </td>
    <td align="center" width="50%">
      <img src=".github/media/mining-vein.gif" alt="XP Hasatçısı: Maden Damarı Kazma" width="100%" /><br />
      <sub><b>XP Hasatçısı:</b> Maden Damarı Kazma</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src=".github/media/ui-preset-select.png" alt="Dünyaya Bağlı Hazır Ayar Seçim Ekranı" width="100%" /><br />
      <sub><b>Dünyaya Bağlı Hazır Ayarlar:</b> İlk Giriş Seçim Ekranı</sub>
    </td>
    <td align="center" width="50%">
      <img src=".github/media/ui-config-anchors.png" alt="YACL Yapılandırması: Dinamik Mod Çapaları (0–100%)" width="100%" /><br />
      <sub><b>YACL Yapılandırması:</b> Dinamik Mod Çapaları (0–100%)</sub>
    </td>
  </tr>
</table>

<p align="center">
  📸 Tüm ekran görüntülerini ve GIF'leri eksiksiz <b><a href="https://github.com/Heysh1n/life-xp/wiki/Showcase-&amp;-Gallery-tr">Vitrin ve Galeri</a></b> sayfasında (GitHub Wiki) inceleyin.
</p>

---

## 📦 Kurulum ve Gereksinimler

### Desteklenen Sürümler ve Gereksinimler

* **Minecraft Sürümleri:** `1.21.1`, `1.21.4`, `26.1`, `26.2`, `26.3`
* **Mod Yükleyicileri:** `Fabric` ve `NeoForge`
* **Java:** Minecraft `26.1`–`26.3` için `Java 25+` · Minecraft `1.21.1` / `1.21.4` için `Java 21+`

### Fabric Kurulumu

1. Hedef Minecraft sürümünüzle eşleşen **Fabric Loader**'ı kurun.
2. Gerekli bağımlılıkları `.minecraft/mods/` klasörüne yerleştirin:
   * [Architectury API (Fabric)](https://modrinth.com/mod/architectury-api)
   * [Fabric API](https://modrinth.com/mod/fabric-api)
   * [YetAnotherConfigLib (YACL) v3](https://modrinth.com/mod/yacl)
   * *(İsteğe Bağlı, Önerilen)* [Mod Menu](https://modrinth.com/mod/modmenu), [JEI](https://modrinth.com/mod/jei) veya [EMI](https://modrinth.com/mod/emi)
3. Mod JAR dosyasını `.minecraft/mods/` klasörüne bırakın.

### NeoForge Kurulumu

1. Hedef Minecraft sürümünüzle eşleşen **NeoForge**'u kurun.
2. Gerekli bağımlılıkları `.minecraft/mods/` klasörüne yerleştirin:
   * [Architectury API (NeoForge)](https://modrinth.com/mod/architectury-api)
   * [YetAnotherConfigLib (YACL) v3](https://modrinth.com/mod/yacl)
   * *(İsteğe Bağlı, Önerilen)* [JEI](https://modrinth.com/mod/jei) veya [EMI](https://modrinth.com/mod/emi)
3. Mod JAR dosyasını `.minecraft/mods/` klasörüne bırakın.

---

## 🛠️ Kaynak Koddan Derleme

Proje, birleşik **Stonecutter + Architectury Loom** çoklu sürüm derleme hattını kullanır. Gradle, `1.21.x` için **Java 21**'i ve `26.x` için **Java 25**'i otomatik olarak seçer.

```bash
# 5 Minecraft sürümünün tamamını (Fabric ve NeoForge) sırayla derle
./gradlew build

# Aktif Stonecutter çalışma alanını belirli bir Minecraft sürümüne geçir
./gradlew -to 26.3

# Yalnızca şu anda aktif olan sürüm için çıktı derle
./gradlew -PsingleBuild=true build
```

Derlenen JAR dosyaları `releases/<minecraft_version>/<platform>/` altına aktarılır. Ayrıntılı derleme hattı ve Mojang API geçiş notları için [docs/BUILD_ARCHITECTURE.md](docs/BUILD_ARCHITECTURE.md) belgesine göz atın.

---

## 🎣 Ritim Balıkçılığı Mini Oyunları

Vuran şamandırayı çekerken (veya `autoStartOnBite` açıksa balık vurduğunda otomatik olarak) dünyayı duraklatmadan doğrudan oyun ekranı üzerinde canlı bir **ritim mini oyunu** başlar; böylece çevreni izlemeye devam edebilirsin.

### Modlara Genel Bakış

| Mod | ID | Varsayılan Ağırlık | Kontroller | Öne Çıkanlar |
| --- | --- | :---: | --- | --- |
| **Piyano (Piano)** | `piano` | **65** *(Aktif)* | `D`, `F`, `J`, `K` *(değiştirilebilir, 2–6 şerit)* | Parlayan vuruş çizgisine doğru yukarıdan aşağı düşen klasik nota küreleri. |
| **osu! Circles** | `osu_circles` | **35** *(Aktif)* | Fare üzerine getirme + `Sol`/`Sağ Tık`, `Z`/`X` veya isteğe bağlı `D`/`F` | Daralan yaklaşma halkalarına (*approach*), kombo grubu numaralandırmasına, takip noktalarına (*follow points*) ve pencere içi imleç kilitlemesine sahip deterministik **vuruş çemberleri**. |
| **Düello Dansı (Dance Duel)** | `duel` | **0** *(Varsayılan kapalı)* | Yön tuşları *(değiştirilebilir)* | Yarı saydam ekran kenarı parıltı bantları, klasik merkez halkaları (varsayılan `legacyRings = true`), renk körü modu ve görsel gecikme kalibrasyonu içeren isteğe bağlı 4 yönlü savuşturma ve aldatmaca modu. |

### Temel Mekanikler ve Yapılandırma

* **Varsayılan Aktif İkili:** **Piyano + osu! Circles (`%65 / %35`)** kurulumla birlikte etkin gelir; **Düello Dansı** isteğe bağlı mod olarak tamamen hazırdır (varsayılan `duel.enabled = false`, `legacyRings = true`).
* **Dinamik Mod Dağılım Çapaları (0–100%):** Mod seçilme olasılıkları (`Piyano` / `osu! Circles` / `Düello Dansı`) **Ritim Balıkçılığı** sekmesinden yapılandırılır (hem küresel ayarlar hem de **Çöp**, **Normal Balık**, **Hazine** ve **Nadir Av** kademeleri için). **Modlar: osu! ve Düello** sekmesinde `osu! Circles` veya `Düello Dansı` açılıp kapatıldığında çapalar anlık olarak eklenir veya gizlenir:
  * **Ek mod etkin değilse:** Çapa kaydırıcısı gösterilmez (`%100 Piyano`).
  * **1 ek mod etkinse (`osu! Circles` veya `Düello Dansı`):** `0–100%` ölçeğinde **1 bölünme çapası** gösterilir (varsayılan: `%65 Piyano / %35 osu!`; `%0` ayarı Piyano'ya düşmeden ek modu garanti eder).
  * **Her iki ek mod etkinse:** `0–100%` ölçeğini Piyano (`0..split1`), osu! Circles (`split1..split2`) ve Düello Dansı (`split2..100`) arasında bölen **2 bağlantılı çapa** (`0 <= split1 <= split2 <= 100`) gösterilir.
* **Başlangıç Geri Sayımı, Otomatik Başlatma ve Çöp Atlama:**
  * Yapılandırılabilir başlangıç geri sayımı (`3 → 2 → 1 → BAŞLA!`, varsayılan `3s`) yakalama anındaki kazara ıskaları önler.
  * İsteğe bağlı `autoStartOnBite` balık vurduğu anda oturumu başlatır.
  * **Çöp** kademesinde mini oyun **varsayılan olarak kapalıdır** — önceden belirlenen çöp ganimeti, ganimet tabloları yeniden döndürülmeden vanilya gibi anında verilir.
* **XP Ölçekli İsabet Pencereleri ve Bahisler:**
  * Zamanlama pencereleri XP seviyenle ölçeklenir (varsayılan Seviye 0: **±50 ms Mükemmel** / **±110 ms İyi**).
  * Kombolar av XP'sini **2.0×**'e kadar artırır; kaçırılan notalar XP düşer (asla 0'ın altına inmez); **Mükemmel** sonuçlar bonus XP kazandırır ve ekstra hazine ile avı yükseltebilir.
* **Sunucu Yetkili ve Çok Oyunculu Güvenli:**
  * Ganimet, vanilya balıkçılık tablolarıyla önceden belirlenir (*Deniz Şansı*, *Ayartma*, Açık Su ve *Anomali Balıkçısı* korunur) ve ortama göre Nota Bloğu tınıları çalar (`ocean` → `bell`, `river` → `harp`, `swamp` → `bass`, `warm_water` → `flute`, `cave` → `chime`).
  * Desenler sunucu tohumuyla deterministiktir; sunucu toplu girdileri yeniden simüle edip doğrular, şamandırayı yumuşak su toleransıyla sabitler, hasar alındığında güvenle iptal eder (`abortOnDamage`) ve modu olmayan istemcilerde sorunsuzca vanilya balıkçılığa döner.
  * İki özel YACL v3 sekmesinden yönetilir: **Ritim Balıkçılığı** (genel ayarlar, dinamik `0–100%` dağılım çapaları, isabet pencereleri, ödüller, tınılar ve kademe desenleri) ve **Modlar: osu! ve Düello** (mod anahtarları ve mod bazlı oynanış/görsel ayarları).

---

## 🎚️ Dünyaya Bağlı Hazır Ayarlar, Tek Oyunculu Ekranı ve Kimlik Eşleme

### Dünyaya Bağlı Hazır Ayarlar ve Tek Oyunculu Arayüzü

Her dünya kendi hazır ayar durumunu (`WorldPresetChosen` ve `WorldPresetName`) `LifeXpGlobalData` aracılığıyla `world/data/lifexp_players.dat` içinde saklar:

* **Tek Oyunculu ve LAN'a Aç (Entegre Sunucu):** Hazır ayarı seçilmemiş bir dünyaya ilk girişte, hile ayarlarından bağımsız olarak **dünya sahibine (ev sahibi)** **`Vanilla+`** öneren özel **`SingleplayerPresetScreen`** gösterilir; hızlı **SEÇ** düğmesi ve tam hazır ayar karuselini açan **Diğer Şablonlar** düğmesi bulunur. Diğer LAN misafirleri dünya hazır ayarını değiştiremez.
* **Adanmış Sunucu (Dedicated Server):** Bir **operatör (yetki seviyesi 2)** katılıp `PresetSelectionScreen` üzerinden hazır ayar seçene kadar varsayılan yapılandırma değerleri aktif kalır. Tüm yetki denetimleri sunucu tarafında `PresetManager` tarafından uygulanır.
* **Sunucu Başlangıç Zorlaması ve Bekleme Kilidi:** Her sunucu başlangıcında ve `/lifexp reload` komutunda `PresetManager.enforceWorldPreset`, dünyanın bağlı hazır ayarını oynanış denge alanlarına yeniden uygular (manuel JSON müdahalesini engeller) ancak istemci/yerel tercihleri korur. Arayüzden hazır ayar değişiklikleri **72 saatlik bekleme kilidine** tabidir.

| Ayar | ☠ `core` | 💚 `vanilla_plus` | 💎 `core_no_streaks` | ⚔️ `purist` | 🔥 `real_hardcore` | 🍼 `baby_mode` |
| --- | --- | --- | --- | --- | --- | --- |
| **Başlangıç Sağlığı** | **1.0 HP** (0.5♥) | **6.0 HP** (3♥) | 1.0 HP (0.5♥) | 1.0 HP (0.5♥) | 1.0 HP (0.5♥) | **20.0 HP** (10♥) |
| **Maks. Sağlık (sınırda)** | 32.0 HP (16♥) | 24.0 HP (12♥) | 32.0 HP (16♥) | 32.0 HP (16♥) | 20.0 HP (10♥) | 60.0 HP (30♥) |
| **`maxLevel` Sınırı** | 1.000 | 500 | 1.000 | 1.000 | 10.000 | 200 |
| **Seri Cinayet** | Açık | Açık | **Kapalı** | **Kapalı** | Açık | Açık |
| **Ölüm XP Düşürme Oranı** | %50 | %50 | %50 | **%100** | %20 | %80 |
| **Balıkçılık Iskalama Cezası** | -8 XP | -3 XP | -8 XP | -10 XP | -15 XP | -1 XP |

### Çift Anahtarlı Kimlik Eşleme (`LifeXpGlobalData`)

Oyuncu ilerleme verileri **Dual-Key Identity Linking** ile indekslenir (her dahili hesap hem **UUID** hem de küçük harfli **kullanıcı adı** ile eşlenir). Bir oyuncu Mojang kullanıcı adını değiştirse veya UUID'lerin farklılaştığı hibrit/çevrimdışı kimlik doğrulama sağlayıcılarında (örn. Ely.by) oynasa bile LIFE-XP ilerlemesi, dönüm noktaları ve kayıtları veri kaybı olmadan bağlı kalır.

---

## 🧬 Temel İlerleme ve Mekanikler

### Matematiksel Ölçekleme Modeli

Nitelikler üç dayanak noktası boyunca dinamik olarak yeniden hesaplanır: `startValue` (Seviye 0), `midValue` (`maxLevel / 2` Seviyesi) ve `endValue` (`maxLevel` Seviyesi):

$$\text{Value}(L) = \begin{cases}  \text{start} + (\text{mid} - \text{start}) \times \frac{L}{\text{maxLevel} / 2}, & 0 \le L \le \frac{\text{maxLevel}}{2} \\  \text{mid} + (\text{end} - \text{mid}) \times \frac{L - \text{maxLevel}/2}{\text{maxLevel}/2}, & \frac{\text{maxLevel}}{2} < L \le \text{maxLevel} \\ \text{end}, & L > \text{maxLevel} \end{cases}$$

### Ölçeklenen Nitelikler

* **Savaş:** Maksimum Sağlık (`max_health`), Saldırı Hasarı (`attack_damage`), Saldırı Hızı (`attack_speed`), Alan Hasarı Oranı (`sweeping_damage_ratio`).
* **Savunma ve Çeviklik:** Hareket Hızı (`movement_speed`), Gizlenme Hızı (`sneaking_speed`), Zırh Dayanıklılığı (`armor_toughness`), Geri İtme Direnci (`knockback_resistance`), Güvenli Düşme Mesafesi (`safe_fall_distance`).
* **Yardımcı ve Hayatta Kalma:** Blok Etkileşim Mesafesi (`block_interaction_range`), Varlık Etkileşim Mesafesi (`entity_interaction_range`), Blok Kırma Hızı (`block_break_speed`), Su Altı Kazma Hızı (`submerged_mining_speed`), Oksijen Bonusu (`oxygen_bonus`), Yanma Süresi (`burning_time`).

---

## ⚔️ Savaş, Simya ve Yardımcı Eşyalar

### 🛡️ Demlenebilir XP Kalkanı

**XP Kalkanı**, zırh hesaplamalarından *sonra* gelen hasarı deneyim puanı yakarak (1:1 oranında) emer:

* **Seviye I (%25 Emilim):** Tuhaf İksir + **Kalkan Çekirdeği** (3:00 temel / Kızıltaş ile 8:00).
* **Seviye II (%50 Emilim):** Seviye I + Işıktaşı Tozu (1:30).
* **Seviye III (%75 Emilim):** Seviye II + Nether Yıldızı (1:00).

### 🧪 Yardımcı Eşyalar

* **Kalkan Çekirdeği (`shield_core`):** XP Kalkanı iksirleri için özel simya katalizörü.
* **Yaşam Şişesi (`life_bottle`):** Ölüm anında **41 envanter yuvasının tamamını** yerde yok edilemez bir varlık içinde korur (3 dayanıklılık kullanımı, Boşluk koruması; **Shift + Sağ Tık** eşyaları doğrudan orijinal yuvalarına geri yerleştirir).
* **Dinamik XP Şişesi (`dynamic_xp_bottle`):** **Shift + Sağ Tık** oyuncu XP'sini depolar (%10 depolama vergisi); **Sağ Tık** depolanan tüm XP'yi anında geri kazandırır.

### 🖥️ İstemci HUD ve Görseller

* **İlerleme Küreleri:** Açlık çubuğunun üzerinde 10 grafik XP küresi (her küre sunucunun `maxLevel` sınırının %10'unu temsil eder).
* **Dinamik XP Rengi:** Vanilya XP seviye sayısı **Yeşil** (`< %50`), **Akuamarin** (`≥ %50`) ve **Altın** (`%100`) arasında geçiş yapar.
* **Düşük XP Vinyeti ve Kül:** `maxLevel` sınırının `%50` altında akıcı ekran vinyeti ve `%10` altında ortam `minecraft:ash` parçacıkları.

---

## 🏗️ Mimari ve Proje Yapısı

```text
LIFE-XP-Challenge-Architectury/
├── .github/media/                 # Vitrin GIF'leri, arayüz ekran görüntüleri ve eşya/tarif medyaları
├── common/src/main/java/com/hs1n/lifeXp_challenge/
│   ├── client/
│   │   ├── config/                # 5 YACL v3 sekmesi: LifeXpConfigScreen (canlı yeniden kurulum), ConfigPresetsGeneralTab,
│   │   │                          # ConfigAttributesTab, ConfigFishingTab (dinamik 0–100% çapalar), ConfigFishingDuelTab
│   │   ├── fishing/               # FishingDrawCanvas, FishingCommonWidgets, ClientFishingScreenFactory,
│   │   │   │                      # ActiveFishingScreen, FishingMinigameScreen, OsuFishingScreen
│   │   │   │                      # (imleç sınırlama: GLFW < 26.3 / SDL3 org.lwjgl.sdl >= 26.3),
│   │   │   │                      # DuelFishingScreen, FishingKeyMappings, FishingSoundPlayer
│   │   │   ├── piano/             # PianoBoardRenderer
│   │   │   ├── osu/               # OsuArenaRenderer, OsuSessionController, OsuPalette, OsuVisualConfigSnapshot
│   │   │   └── duel/              # DuelEdgeBandRenderer, DuelEffectsRenderer, DuelHudRenderer,
│   │   │                          # DuelSessionController, DuelVisualSchedule, DuelPalette, DuelVisualConfigSnapshot
│   │   ├── gui/                   # SingleplayerPresetScreen ve PresetSelectionScreen
│   │   └── hud/                   # LifeXpHudOverlay (XP küreleri ve seri HUD'u)
│   ├── command/                   # /lifexp komut paketi (preset, reload, status, get/set, top, export)
│   ├── compat/                    # Yerel JEI ve EMI entegrasyon eklentileri
│   ├── config/                    # LifeXpConfig, FishingMinigameConfig, LifeXpPresets, AttributeConfigNode
│   │   └── fishing/               # FishingConfigCodec (v1–v5), FishingConfigDefaults,
│   │                              # DuelSectionConfig, OsuSectionConfig
│   ├── data/                      # LifeXpGlobalData (dünyaya bağlı hazır ayar ve Dual-Key Identity Linking)
│   ├── effect/                    # Özel MobEffects (XP Kalkanı)
│   ├── fishing/                   # FishingMinigameService, FishingModeRegistry, FishingModeHandler,
│   │   │                          # PianoModeHandler, DuelModeHandler, OsuModeHandler,
│   │   │                          # FishingPatternGenerator, DuelPatternGenerator, OsuPatternGenerator,
│   │   │                          # FishingMinigameValidator, FishingCatchTier, FishingSoundTimbre
│   │   └── session/               # FishingSession, FishingLootHelper, FishingEffectsHelper,
│   │                              # FishingRewardDistributor, FishingSessionTickValidator
│   ├── item/                      # LifeBottleItem, DynamicXpBottleItem, ShieldCoreItem
│   ├── loot/                      # AnomalyAnglerCondition ve özel ganimet fonksiyonları
│   ├── mixin/                     # FishingHook, XP küreleri, hasar kalkanı, HUD rengi, örs, iksir standı
│   ├── network/                   # Architectury S2C/C2S paketleri (hazır ayarlar, seriler, yapılandırma, balıkçılık)
│   └── service/                   # PresetManager, StoryEventManager, XpHarvesterService, OreVeinMinerService,
│                                  # DeathTaxService, KillStreakService, AttributeService, XpShieldService vb.
├── docs/                          # Derleme mimarisi ve Mojang API geçiş referansı
├── fabric/                        # Fabric Loader giriş noktaları ve Mod Menu entegrasyonu
├── neoforge/                      # NeoForge giriş noktaları ve IConfigScreenFactory
└── versions/                      # Stonecutter sürüm özellikleri (1.21.1, 1.21.4, 26.1, 26.2, 26.3)
```

---

## 📚 Dokümantasyon

Tüm dokümantasyona **[GitHub Wiki](https://github.com/Heysh1n/life-xp/wiki/Home-tr)** üzerinden erişin:

* **[Wiki Ana Sayfa](https://github.com/Heysh1n/life-xp/wiki/Home-tr)** — Genel bakış, kurulum, hızlı başvuru ve SSS
* **[Vitrin ve Galeri](https://github.com/Heysh1n/life-xp/wiki/Showcase-&-Gallery-tr)** — Oynanış GIF'leri ve arayüz ekran görüntülerinin tam galerisi
* **[Mekanikler ve Savaş](https://github.com/Heysh1n/life-xp/wiki/Mechanics-&-Combat-tr)** — Nitelik ölçekleme matematiği, Ritim Balıkçılığı, XP Kalkanı simyası, Seri Cinayet, Akıllı Ölüm Vergisi ve HUD
* **[Eşyalar ve Eserler](https://github.com/Heysh1n/life-xp/wiki/Items-&-Artifacts-tr)** — Kalkan Çekirdeği, Yaşam Şişesi ve Dinamik XP Şişesi tarifleri ve mekanikleri
* **[Yapılandırma ve Hazır Ayarlar](https://github.com/Heysh1n/life-xp/wiki/Configuration-&-Presets-tr)** — Dünyaya bağlı hazır ayarlar, ilk giriş arayüzü, YACL ayarları ve JSON şeması
* **[Geliştirici İç Mimarisi](https://github.com/Heysh1n/life-xp/wiki/Developer-Internals-tr)** — Çoklu yükleyici mimarisi, mixin hattı, ağ protokolü ve ritim balıkçılığı iç yapısı
* **[Derleme Mimarisi](docs/BUILD_ARCHITECTURE.md)** — Stonecutter matris derleme hattı ve Mojang API geçiş haritası *(EN)*

---

## 📜 Lisans

[MIT](LICENSE) — © 2026 [Heysh1n](https://github.com/Heysh1n)

<p align="center">
Made with ❤️ by Heysh1n
</p>
