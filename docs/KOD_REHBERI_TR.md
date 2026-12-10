# Kod Rehberi (Türkçe) – sunum ve sorulara hazırlık

Bu dosya ikinizin de kodu baştan sona anlatabilmesi için. Hoca canlı soru soracak ve küçük bir değişiklik isteyebilir.

## 1. Oyun kuralı (1 dakikada)
- Foundation'lar A, 2, 3, 4 ile başlar. F1 birer, F2 ikişer, F3 üçer, F4 dörder artar. Hesap mod 13'tür: K'den sonra A gelir ve her foundation K ile biter (13 kart).
- Stock'un üstündeki kart ya bir foundation'a ya da 4 waste'ten birine gider.
- Waste'in üst kartı sadece foundation'a gidebilir. Waste'ten waste'e hareket yoktur.
- Formül (`ModularStepRule.nextValue`): `((top - 1 + step) % 13) + 1`. Örnek: F3'te Q (12) üstüne → ((11+3)%13)+1 = 2.

## 2. Paketler – "kim ne yapar?"
| Paket | Görev | Önemli sınıflar |
|---|---|---|
| `model` | Oyunun verisi ve temel kurallar | `Card`, `Pile` (abstract), `StockPile`, `WastePile`, `FoundationPile`, `FoundationRule`, `GameState`, `Move`, `CardMove`, `CompositeMove` |
| `logic` | İş mantığı: oyun oturumu, undo/redo, ipucu, çözücü, istatistik | `SolitaireGame`, `HintStrategy`, `Solver`, `GameHistory` |
| `storage` | Dosyaya kaydet/yükle | `GameFileStore`, `HistoryCsvStore`, `AtomicFileWriter` |
| `gui` | Swing arayüzü | `MainFrame`, `BoardPanel`, `HistoryPanel`, `NewGameDialog` |

Altın kural: **GUI hiçbir kuralı kendisi kontrol etmez.** Event handler sadece `game.tryMove(...)`, `game.undo()` gibi metotları çağırır. Bu yüzden testler GUI olmadan çalışır.

## 3. OOP kavramları – "nerede gösteririm?"
- **Abstract class + kalıtım:** `Pile` abstract sınıftır, ortak alanları `id` ve `cards` listesidir. `StockPile`, `WastePile` ve `FoundationPile` bu sınıftan türer ve `canAccept`, `allowsRemoval`, `getVisibleCards`, `getDisplayName` metotlarını override eder.
- **Polimorfizm:** `CardMove.findProblem()` içinde `to.canAccept(card, from)` çağrısı var. `to` değişkeninin tipi `Pile`, ama çalışma zamanında hangi alt sınıfın metodu çalışacağı nesneye göre belirlenir (dynamic dispatch). Aynı şey `BoardPanel.paintComponent` içindeki `pile.getVisibleCards()` çağrısı için de geçerli.
- **Interface'ler (her birinin iki implementasyonu var):**
  - `Move` → `CardMove` (tek kart) ve `CompositeMove` (Auto-play'in birden fazla hamlesi, tek undo adımı)
  - `HintStrategy` → `QuickHintStrategy` (1 hamle ileri bakar) ve `LookaheadHintStrategy` (sınırlı DFS arama)
  - `FoundationRule` → `ModularStepRule` ve `SuitedStepRule`
- **Composition:** `GameState` 9 pile'a sahip ve onları kendisi oluşturur. `FoundationPile` bir `FoundationRule`'a sahiptir (HAS-A). `SuitedStepRule` kendi içinde bir `ModularStepRule` kullanır. Neden kalıtım değil? "Foundation bir kuraldır" demek yanlış olur, doğrusu "foundation'ın bir kuralı vardır".
- **Encapsulation:** Bütün alanlar private. `getCards()` değiştirilemez bir liste döndürür. `pushUnchecked`/`popUnchecked` package-private'tır, yani sadece `model` paketi kullanabilir. Constructor'lar girdiyi kontrol eder (örneğin `new Card(14, ...)` hata fırlatır).
- **Generics, Map ve Iterator:** `List<Move>` undo stack'i olarak kullanılıyor. `Map<String, Rectangle>` hangi pile'ın ekranda nerede olduğunu tutuyor. `Map<GameVariant, VariantStats>` istatistikleri tutuyor. `GameHistory.removeById` içinde `Iterator` ile silme yapılıyor.

## 4. Swing kısmı
- `main` metodu `SwingUtilities.invokeLater` kullanır, böylece arayüz EDT (event-dispatch thread) üzerinde oluşturulur.
- Private inner class event handler'lar: `MainFrame.ActionHandler implements ActionListener` (bütün menüler, butonlar ve timer'lar), `NewGameDialog.DialogHandler`, `HistoryPanel.HistoryHandler` ve `BoardPanel.BoardMouseHandler extends MouseAdapter`. Bu, derste gördüğünüz TextFieldHandler örneğinin aynısı.
- Layout'lar: BorderLayout, GridBagLayout (yan panel ve dialog), GridLayout (buton satırları). Null layout yok. Kart boyutu panelin boyutundan hesaplandığı için pencere büyüyüp küçülünce tahta da ölçeklenir.
- Çizim: `BoardPanel.paintComponent` ve `CardPainter` (Graphics2D, GradientPaint, RoundRectangle2D) kullanılıyor. Bunlar derslerdeki Graphics bölümüyle aynı konular.
- JTable: geçmiş tablosunda `TableRowSorter` ve `RowFilter` (anonymous class) var. Seçili satır **mutlaka** `convertRowIndexToModel` ile modele çevriliyor, yoksa sıralı tabloda yanlış kayıt silinir.
- `SwingWorker`: çözücü arka planda çalışır, pencere donmaz. `done()` metodu EDT üzerinde çalışır.
- `javax.swing.Timer`: saat ve replay animasyonu için kullanılıyor.

## 5. Önemli akışlar
- **Hamle:** fare → `BoardMouseHandler` → `BoardListener.moveRequested` → `MainFrame.doMove` → `SolitaireGame.tryMove` → `CardMove.execute`. Önce kontrol yapılır, kural ihlali varsa `IllegalMoveException` fırlatılır ve hiçbir şey değişmez. Sonuç `MoveResult` olarak döner ve status bar'da gösterilir.
- **Undo:** son `Move` undo stack'inden alınır ve `move.undo(state)` çağrılır. Hamle `CardMove` da olabilir `CompositeMove` da; polimorfizm sayesinde ikisi de aynı çağrıyla geri alınır.
- **Kaydetme:** sadece seed ve hamle listesi kaydedilir. Dosya önce geçici bir dosyaya yazılır, sonra eskisinin yerine taşınır (`AtomicFileWriter`).
- **Yükleme:** aynı seed ile kartlar yeniden dağıtılır ve **bütün hamleler kurallarla tekrar oynatılır**. Bozuk bir dosya bu sırada yakalanır. Yeni oyun nesnesi tamamen hazır olmadan eski oyun değiştirilmez.
- **Kaydedilmemiş değişiklik:** `prepareToLeaveGame` metodu Yes/No/Cancel sorar.

## 6. Muhtemel sorular ve kısa cevaplar
- *"Neden `Pile` abstract, interface değil?"* Çünkü alt sınıflar ortak bir **durumu** (id, kart listesi) ve ortak davranışı (`peekTop`, `size`) paylaşıyor. Interface ise yetenek tanımlamak için daha uygun; `FoundationRule` ve `HintStrategy` bu yüzden interface.
- *"Yeni bir foundation kuralı eklemek istesek?"* `FoundationRule`'u implement eden yeni bir sınıf yazılır, `GameVariant`'a bir sabit eklenir, o kadar. `FoundationPile` değişmez. (Suited varyantı tam olarak böyle eklendi; tasarım değerlendirme egzersiziniz bu.)
- *"İpucu gizli kartları görüyor mu?"* Hayır. `LookaheadHintStrategy` stock'tan bir kart kullandıktan sonra stock'a bir daha dokunmuyor. Solver ise görüyor, bu yüzden onunla kazanılan oyunlar "assisted" olarak işaretleniyor.
- *"Solver nasıl çalışıyor?"* Beam search kullanıyor. Her stock kartı için 4 waste seçeneğini deniyor, foundation'a uyan kartları otomatik oynuyor, pozisyonları puanlıyor ve en iyi N tanesini tutuyor (300, 1500, 6000). Ölçümümüzde 40 Classic dağıtımın 31'ini çözdü.
- *"Tablo sıralıyken silme neden doğru kaydı siliyor?"* Çünkü `convertRowIndexToModel` kullanılıyor ve silme işlemi kaydın sabit `id`'si ile yapılıyor.

## 7. Canlı değişiklik için alıştırma (önceden deneyin)
1. Masa rengini değiştirin: `CardPainter.TABLE_GREEN`.
2. Hint arama derinliğini değiştirin: `new LookaheadHintStrategy()` → `new LookaheadHintStrategy(4, 5000)`.
3. Foundation etiketinin metnini değiştirin: `BoardPanel.drawLabels`.
4. Yeni bir test yazın: örneğin `ModularStepRule(4)` 4'ten başlayınca sıranın 4, 8, Q, 3, ... olduğunu kontrol eden bir test.
