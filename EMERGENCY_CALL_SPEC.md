# HoldSOS: spec cho Claude Code

Tên app: **HoldSOS**. App miễn phí cho iPhone và Android, chỉ hỗ trợ 911 ở Mỹ.

## 0. Cách dùng file này

Claude Code: đọc hết file trước khi viết code, làm đúng thứ tự phase ở mục 11, dừng ở cuối mỗi phase để Hiep test trên máy thật.

Quy tắc bắt buộc:

1. **Không bao giờ gọi 911 khi phát triển.** Bản development và preview phải chặn cứng 911 trong code (mục 8).
2. Không thêm tính năng ngoài spec. Hỏi trước nếu thấy thiếu.
3. Code không có comment. Tên biến, hàm và file bằng tiếng Anh.
4. Mục nào ghi **[CẦN TEST]** là giả định chưa kiểm chứng. Không coi là đã chạy được.
5. Kiểm tra lại API theo tài liệu mới nhất trước khi viết native code.

## 1. Mục tiêu

Người dùng bị tai nạn và không biết mình đang ở đâu. App phải:

- Hiện vị trí ngay khi mở.
- Mở cuộc gọi 911 với ít thao tác nhất mà hệ điều hành cho phép.
- Đọc vị trí bằng tiếng Anh cho tổng đài, sau đó để người gọi tự nói.
- Dùng ít chữ nhất, chủ yếu là icon.

Không làm ở bản đầu: tài khoản, server, quảng cáo, analytics, nhắn người thân, thông tin y tế, số khẩn cấp nước khác.

## 2. Quyết định đã chốt

| Chủ đề | Quyết định |
|---|---|
| Tên app | HoldSOS, viết liền, SOS viết hoa. Slug: `holdsos` |
| Nền tảng | iPhone (iOS 18.2 trở lên) và Android (12 trở lên) |
| Công nghệ | Expo + TypeScript, UI chung, native module riêng bằng Swift và Kotlin |
| Thời gian giữ nút | 3 giây, để tránh bấm nhầm |
| Màu bình thường | `#00C2FF` |
| Khi gọi, đọc, nói | Đỏ tĩnh, không chớp |
| Khi bật còi hoặc đèn SOS | Đỏ, chớp 1 lần/giây |
| Ngôn ngữ UI | Tiếng Việt và tiếng Anh |
| Ngôn ngữ câu đọc | Chỉ tiếng Anh |
| iPhone đọc vị trí | API Add Audio in Calls, 1,5 giây sau khi bên kia bắt máy |
| Android đọc vị trí | Loa ngoài, tự lặp, có nút đọc ngay và nút dừng |
| Mất GPS | Hiện vị trí cuối kèm số phút trước |
| Tính năng thêm | Chỉ có chế độ tập thử |
| Mở nhanh | Icon app trước, sau đó widget, Action Button, Quick Settings |

## 3. Giới hạn của hệ điều hành

| Việc | iPhone | Android |
|---|---|---|
| Mở cuộc gọi | `tel://911`, người dùng bấm xác nhận "Call" | `ACTION_DIAL`, người dùng bấm nút gọi. App thường không được dùng `ACTION_CALL` cho số khẩn cấp |
| Biết lúc bên kia bắt máy | `CXCallObserver`, `hasConnected` | Không có API cho app thường. Chỉ biết máy đang trong cuộc gọi |
| Đưa giọng đọc vào cuộc gọi | Có, từ iOS 18.2, người dùng phải bật trước | Không có API công khai cho app thường |
| Tự bật loa ngoài | Không, người dùng tự bấm | [CẦN TEST] tùy máy |
| Màn hình khi đang gọi | App Phone che app của mình | App Phone có sẵn luôn xử lý cuộc gọi khẩn cấp và che app |

Hệ quả: màn "đọc" và "nói" chỉ thấy được khi người dùng quay lại app. Phần đọc vị trí không được phụ thuộc vào việc app đang hiện trên màn hình.

## 4. Luồng chính

```
IDLE -> HOLDING (3s) -> DIALING -> READING -> SPEAKING -> IDLE
           |                          ^          |
        thả sớm -> IDLE               +--replay--+
```

| State | Vào khi | Hành vi |
|---|---|---|
| `idle` | Mở app, kết thúc cuộc gọi | Cập nhật vị trí liên tục khi app đang mở |
| `holding` | Nhấn nút tròn | Vòng tròn chạy đầy trong 3 giây, rung nhẹ mỗi giây. Thả sớm thì hủy |
| `dialing` | Đủ 3 giây | Chốt vị trí hiện tại, tạo câu đọc, tắt còi, mở cuộc gọi |
| `reading` | Đến lúc đọc | Phát câu đọc |
| `speaking` | Đọc xong | Người gọi nói. Bấm icon loa để đọc lại |

Quy tắc:

- Còi luôn tắt khi vào `dialing` và không bật được trong cuộc gọi.
- Người dùng bấm hủy ở hộp xác nhận: quay về `idle`.
- Nút X trong app **không cúp được cuộc gọi hệ thống**. Nút này chỉ dừng giọng đọc và đưa UI về `idle`. Đặt accessibility label là "Dừng đọc" / "Stop reading".
- Không chờ GPS mới gọi. Nếu chưa có vị trí vẫn mở cuộc gọi ngay.

## 5. Vị trí và câu đọc

### 5.1 Chọn nội dung hiển thị

1. Mở app: hiện ngay vị trí cuối đã lưu, đồng thời lấy GPS độ chính xác cao.
2. Reverse geocode nếu có mạng.
3. Hiện **địa chỉ** khi có đủ số nhà, tên đường, thành phố, và sai số tối đa 100 m.
4. Các trường hợp còn lại hiện **tọa độ** cỡ lớn, 4 chữ số thập phân.
5. Vị trí cũ hơn 2 phút là `stale`: giảm độ sáng, hiện icon đồng hồ và số phút.
6. Bấm vào chỉ số `±m` để đổi giữa địa chỉ và tọa độ.
7. Không có quyền vị trí: nút gọi vẫn hoạt động, vùng địa chỉ hiện icon vị trí gạch chéo.

Chỉ lưu vị trí cuối trên máy. Không gửi đi đâu ngoài dịch vụ geocode của hệ điều hành.

### 5.2 Câu đọc

Có địa chỉ:

> I need help. I am near 123 Main Street, Santa Ana. I repeat. I need help. I am near 123 Main Street, Santa Ana.

Chỉ có tọa độ:

> I need help. My GPS coordinates are: latitude 34.3217, longitude minus 118.0094. I repeat. (đọc lại câu trên)

Vị trí cũ:

> I need help. My last known location, 12 minutes ago, was near 123 Main Street, Santa Ana. I repeat. (đọc lại câu trên)

Không có vị trí:

> I need help. My location is not available. I repeat. (đọc lại câu trên)

Quy tắc:

- Giọng `en-US`, tốc độ hơi chậm hơn mặc định.
- Mở rộng viết tắt: St thành Street, Ave thành Avenue, Blvd thành Boulevard, N thành North.
- Tọa độ đọc từng chữ số: "three four point three two one seven".

```ts
type Fix = {
  latitude: number;
  longitude: number;
  accuracyM: number;
  timestamp: number;
  street?: string;
  city?: string;
};

const STALE_MS = 2 * 60 * 1000;

export function buildSpeech(fix: Fix | null, now: number): string {
  const sentence = buildSentence(fix, now);
  return `I need help. ${sentence} I repeat. I need help. ${sentence}`;
}

function buildSentence(fix: Fix | null, now: number): string {
  if (!fix) return 'My location is not available.';
  const ageMs = now - fix.timestamp;
  const minutes = Math.max(1, Math.round(ageMs / 60000));
  const unit = minutes === 1 ? 'minute' : 'minutes';
  const stale = ageMs > STALE_MS;
  if (fix.street && fix.city && fix.accuracyM <= 100) {
    const place = `near ${expandStreet(fix.street)}, ${fix.city}`;
    return stale
      ? `My last known location, ${minutes} ${unit} ago, was ${place}.`
      : `I am ${place}.`;
  }
  const coords = `latitude ${spellNumber(fix.latitude)}, longitude ${spellNumber(fix.longitude)}`;
  return stale
    ? `My last known GPS coordinates, ${minutes} ${unit} ago, were: ${coords}.`
    : `My GPS coordinates are: ${coords}.`;
}
```

`expandStreet` và `spellNumber` cần viết kèm unit test.

## 6. Bản iPhone

### 6.1 Cài đặt lần đầu

Màn hướng dẫn 3 bước, chủ yếu bằng icon, có thể bỏ qua:

1. Xin quyền vị trí khi dùng app.
2. Bật **Settings > Accessibility > Audio & Visual > Add Audio in Calls**. Có nút mở thẳng trang này.
3. Xin quyền thêm âm thanh vào cuộc gọi.

Bỏ qua hoặc từ chối thì app vẫn gọi được. Trang chính hiện một icon loa gạch chéo nhỏ để nhắc.

### 6.2 Cách đọc

1. Giữ nút 3 giây, mở `tel://911`.
2. Người dùng bấm "Call".
3. `CXCallObserver` báo `hasConnected`.
4. Chờ 1,5 giây.
5. Bật `.spokenAudio`, phát câu đọc một lần (câu đã có phần lặp).
6. Đọc xong, đặt mode về `.none`.

Tổng đài có thể phát lời chào tự động khi bắt máy. Cuộc gọi có thể được tính là đã kết nối trước khi có người nghe, nên nút đọc lại là bắt buộc.

```swift
import AVFAudio
import CallKit

final class CallSpeaker: NSObject, CXCallObserverDelegate {
  private let observer = CXCallObserver()
  private let synthesizer = AVSpeechSynthesizer()
  private var text = ""
  private var armed = false

  override init() {
    super.init()
    observer.setDelegate(self, queue: .main)
  }

  func arm(text: String) {
    self.text = text
    armed = true
  }

  func callObserver(_ callObserver: CXCallObserver, callChanged call: CXCall) {
    if call.hasEnded {
      armed = false
      synthesizer.stopSpeaking(at: .immediate)
      return
    }
    guard armed, call.isOutgoing, call.hasConnected else { return }
    armed = false
    DispatchQueue.main.asyncAfter(deadline: .now() + 1.5) { [weak self] in
      self?.speak()
    }
  }

  func speak() {
    let session = AVAudioSession.sharedInstance()
    try? session.setCategory(.playback, mode: .spokenAudio, options: [.mixWithOthers])
    try? session.setPreferredMicrophoneInjectionMode(.spokenAudio)
    try? session.setActive(true)
    let utterance = AVSpeechUtterance(string: text)
    utterance.voice = AVSpeechSynthesisVoice(language: "en-US")
    utterance.rate = AVSpeechUtteranceDefaultSpeechRate * 0.9
    synthesizer.speak(utterance)
  }
}
```

Đoạn trên là khung để bắt đầu, chưa chạy thử. Khi hoàn thiện cần thêm xử lý lỗi, delegate báo đọc xong và hủy lượt đọc đang chờ nếu cuộc gọi kết thúc sớm.

`Info.plist`:

- `NSLocationWhenInUseUsageDescription`: "Shows where you are so you can tell 911."
- `NSMicrophoneInjectionUsageDescription`: "Speaks your location into the call if you have trouble speaking or explaining where you are."

### 6.3 Rủi ro phải kiểm tra trước

- **[CẦN TEST]** App còn chạy khi app Phone đang che màn hình không. Kỹ sư Apple nói không có API để đánh thức app khi cuộc gọi kết nối lúc máy khóa. Thử background task, bật khi app còn ở foreground.
- **[CẦN TEST]** Giọng đọc có phát được khi app ở background không.
- **[CHƯA RÕ]** Tài liệu Apple không nói API này có hoạt động với cuộc gọi 911 không. Chỉ kết luận được với số thường. Hỏi Apple Developer Support, không gọi 911 để thử.

Nếu test thất bại: người dùng quay lại app và bấm icon loa. Nếu vẫn không được, màn đỏ hiện địa chỉ thật lớn để tự đọc.

### 6.4 Giải thích với Apple khi gửi duyệt

**Rủi ro lớn nhất của bản iPhone:** App Review Guideline 5.1.5 nói không nên dùng API vị trí để cung cấp dịch vụ khẩn cấp. App có thể bị từ chối dù giải thích tốt. Trước khi làm UI hoàn chỉnh, nên hỏi Apple qua App Review hoặc Developer Support.

Cách trình bày đúng với những gì app làm:

- App **không** cung cấp hay điều phối dịch vụ khẩn cấp và không thay thế 911.
- App hiện vị trí cho chính người dùng và mở app Phone của hệ thống.
- App nói thay người khó nói, như người bị thương, hoảng loạn, hoặc hạn chế tiếng Anh.
- Không viết trong mô tả store: "faster than 911", "guaranteed", "saves lives".

Nội dung dán vào **App Review Notes**. Chỉ gửi khi mọi câu đều đúng với bản build:

```text
PURPOSE
HoldSOS is a communication aid. It shows the user their own current location and
opens the system Phone app. It does not provide, dispatch, or replace emergency
services, and it has no server.

WHY WE USE "ADD AUDIO IN CALLS"
Some callers cannot speak clearly because of injury, panic, a speech
disability, or limited English. When the user starts a call from HoldSOS, the app
speaks one short sentence with the user's location, using AVSpeechSynthesizer
and setPreferredMicrophoneInjectionMode(.spokenAudio). This is the same use as
an AAC app: synthesized speech on behalf of the user.

USER CONTROL
- The user holds the button for 3 seconds and then confirms the system call
  dialog. HoldSOS never places a call by itself.
- The feature is off until the user enables it in Settings and grants
  permission. HoldSOS still works without it.
- The user can stop or replay the spoken sentence.
- HoldSOS does not record, listen to, or store call audio.

LOCATION
Location is used only while the app is in use, to show it on screen and to
create the spoken sentence. The last location is stored only on the device.
If location is denied, the call button still works.

LIMITATIONS SHOWN TO USERS
The app states that location may be inaccurate, that it does not replace
911, and that users should confirm their location with the operator.

HOW TO TEST WITHOUT CALLING 911
Press and hold the language button for 2 seconds to open Practice Mode, enter
any non-emergency phone number, then hold the main button for 3 seconds.
PLEASE DO NOT CALL 911 DURING REVIEW.
```

Kèm một video ngắn quay chế độ tập thử.

## 7. Bản Android

### 7.1 Luồng

1. Giữ nút 3 giây, khởi động foreground service khi app còn đang hiện, rồi mở `ACTION_DIAL` với 911.
2. Người dùng bấm nút gọi.
3. Khi máy vào trạng thái trong cuộc gọi, chờ 6 giây rồi đọc lần đầu.
4. Lặp lại sau mỗi 12 giây im lặng, tối đa 4 lượt.
5. Dừng ngay khi người dùng bấm dừng hoặc cuộc gọi kết thúc.

Yêu cầu "chờ 1-2 giây sau khi bắt máy" không làm chính xác được trên Android, vì app không biết lúc bắt máy. Các số trên là mặc định, để trong một file config và chỉnh sau khi test.

### 7.2 Điều khiển khi app Phone che màn hình

Notification của foreground service, có địa chỉ và 2 nút:

- Loa: đọc ngay.
- Dừng: ngừng lặp.

Từ chối quyền notification thì app vẫn đọc tự động.

```kotlin
class LocationSpeaker(private val context: Context) : TextToSpeech.OnInitListener {
  private val tts = TextToSpeech(context, this)
  private var ready = false

  override fun onInit(status: Int) {
    if (status != TextToSpeech.SUCCESS) return
    val result = tts.setLanguage(Locale.US)
    ready = result != TextToSpeech.LANG_MISSING_DATA &&
      result != TextToSpeech.LANG_NOT_SUPPORTED
    tts.setSpeechRate(0.9f)
    tts.setAudioAttributes(
      AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    )
  }

  fun speak(text: String): Boolean =
    ready && tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "location") == TextToSpeech.SUCCESS

  fun stop() {
    tts.stop()
  }
}

fun openDialer(context: Context, number: String) {
  val intent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null))
    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  context.startActivity(intent)
}
```

Manifest cần khai báo `<queries>` cho `android.intent.action.TTS_SERVICE`, foreground service và loại service phù hợp.

### 7.3 Cần test

- **[CẦN TEST]** Bên kia có nghe được giọng đọc từ loa không. Bộ khử tiếng vang có thể lọc mất.
- **[CẦN TEST]** So sánh `USAGE_ALARM`, `USAGE_MEDIA` và `USAGE_VOICE_COMMUNICATION`.
- **[CẦN TEST]** App có tự bật được loa ngoài không. Nếu không, notification hiện icon loa nhắc người dùng.
- **[CẦN TEST]** Dùng `AudioManager.getMode()` để biết máy đang trong cuộc gọi. Nếu không ổn định, dùng `READ_PHONE_STATE`.

Kết quả sẽ khác nhau giữa các hãng. Không hứa trong mô tả store rằng tổng đài chắc chắn nghe được.

## 8. Chế độ tập thử và an toàn

- Mở bằng cách giữ nút VI/EN 2 giây.
- Người dùng nhập số người quen. Từ chối 911, 112 và mọi số khẩn cấp.
- Nút tròn hiện `TEST` thay cho `911`, toàn UI màu trắng để không nhầm.
- Có nút nghe thử câu đọc mà không gọi.
- **Tự thoát khi đóng app hoặc sau 10 phút**, để không ai mắc kẹt trong chế độ này khi gặp nạn thật.
- Bản development và preview luôn ở chế độ tập thử.

```ts
const BLOCKED = new Set(['911', '112', '999', '000', '113', '114', '115']);

export function resolveNumber(isProduction: boolean, practiceNumber: string | null): string {
  if (isProduction && practiceNumber === null) return '911';
  const digits = (practiceNumber ?? '').replace(/\D/g, '');
  if (digits.length < 7 || BLOCKED.has(digits)) {
    throw new Error('Practice number required');
  }
  return digits;
}
```

## 9. UI

### 9.1 Design tokens

| Token | Bình thường | Khẩn cấp |
|---|---|---|
| `accent` | `#00C2FF` | `#FF4560` |
| `background` | `#010204` | `#060102` |
| `panel` | `#030B14` | `#120307` |
| `disc` (tâm nút tròn) | `#06182A` | `#25050D` |
| `text` | `#FFFFFF` | `#FFFFFF` |
| `hint` | `#D6E2F0` | `#D6E2F0` |

- Font: Chakra Petch 500, 600, 700. Có hỗ trợ tiếng Việt. Đóng gói trong app.
- Khung: góc cắt chéo, viền mảnh mờ, nét đậm ở hai góc đối diện. **Không có vạch vàng.**
- Kích thước gốc: 390 x 844. Phải co giãn được cho màn hình nhỏ và khi phóng to chữ.

### 9.2 Bố cục từ trên xuống

1. **Thanh trên:** icon pin và phần trăm, độ chính xác GPS, nút VI/EN.
2. **Nút tròn 342 px:** icon điện thoại và 911, địa chỉ, thành phố, tọa độ nhỏ. Vòng ngoài là tiến trình giữ nút.
3. **Gợi ý:** icon ngón tay, bên dưới là dòng nhỏ `hold to call`. Dòng này giữ tiếng Anh ở cả hai ngôn ngữ.
4. **Khi gọi:** phần gợi ý đổi thành 3 icon (điện thoại, loa, mic), một chữ trạng thái và nút X.
5. **Hàng dưới:** 3 nút lớn: còi, đèn pin, đèn pin SOS.

| Trạng thái | Tiếng Việt | English |
|---|---|---|
| `dialing` | GỌI | CALL |
| `reading` | ĐỌC | READ |
| `speaking` | NÓI | SPEAK |

### 9.3 Hình nền nút dưới (viewBox 106 x 116)

```svg
<path d="M14 2H104V102L92 114H2V14Z" stroke-width="1" stroke-opacity="0.45"/>
<path d="M2 36V14L14 2H40M104 80V102L92 114H66" stroke-width="4"/>
<path d="M86 2H104V16M20 114H2V100" stroke-width="2"/>
```

Vòng tròn (viewBox 342 x 342, tâm 171,171):

```svg
<circle r="163" stroke-width="1.5" opacity="0.35"/>
<circle r="163" stroke-width="7" stroke-dasharray="120 136.05" transform="rotate(24 171 171)"/>
<circle r="163" stroke-width="14" stroke-dasharray="1024.2" transform="rotate(-90 171 171)"/>
<circle r="146" stroke-width="1.5" opacity="0.5"/>
<circle r="146" stroke-width="4" stroke-dasharray="70 388.65" transform="rotate(-13.7 171 171)"/>
```

Vòng thứ ba là tiến trình: `strokeDashoffset = 1024.2 * (1 - progress)`.

### 9.4 Accessibility

- Mọi nút icon có label theo ngôn ngữ đang chọn.
- Vùng chạm tối thiểu 44 px, các nút chính lớn hơn nhiều.
- VoiceOver và TalkBack: có hành động "Gọi 911" thay cho giữ nút, vẫn qua bước xác nhận của hệ thống.
- Bật Reduce Motion thì không chớp, chỉ đổi màu.

## 10. Còi, đèn, pin và mở nhanh

- **Còi:** file âm thanh trong app, phát lặp ở âm lượng lớn. iPhone dùng category `.playback` để vẫn kêu khi gạt im lặng. Android dùng `USAGE_ALARM`.
- **Đèn pin:** hai chế độ thường và SOS loại trừ nhau. Máy không có đèn thì mờ nút.
- **SOS Morse:** đơn vị 200 ms, chấm 1, gạch 3, nghỉ trong chữ 1, giữa chữ 3, giữa hai lượt 7.
- **[CẦN TEST]** Đèn có tắt khi app vào background trên iPhone không.
- **Pin:** dưới 20% đổi sang màu đỏ. Không tự tắt tính năng nào.
- **Mở nhanh:** chỉ mở app, không bao giờ tự gọi.
  - iPhone: widget màn hình khóa, widget màn hình chính, Action Button qua App Intent.
  - Android: widget màn hình chính, ô Quick Settings. Widget màn hình khóa có từ sau bản Android 16 đầu tiên (QPR1), tùy hãng.

## 11. Các phase

### Phase 0: thử nghiệm kỹ thuật (làm trước tiên)

App tối giản: ô nhập số người quen, nút gọi, câu đọc cố định. Không cần UI đẹp.

Xong khi điền được bảng này:

| Test | iPhone | Android |
|---|---|---|
| Mở được cuộc gọi | | |
| Tự đọc khi app Phone đang che | | |
| Người nghe hiểu đủ địa chỉ, loa trong | | |
| Người nghe hiểu đủ địa chỉ, loa ngoài | | |
| Nút đọc lại hoạt động | | |
| Tự dừng khi cúp máy | | |

Lặp mỗi test 5 lần. Dừng và báo kết quả cho Hiep trước khi sang phase 1. Song song, hỏi Apple về guideline 5.1.5.

### Phase 1: nền tảng

Expo project, state machine, vị trí, câu đọc, unit test, chế độ tập thử.

### Phase 2: UI

Đủ 6 trạng thái theo mục 9, hai ngôn ngữ, accessibility.

### Phase 3: native

Nối kết quả phase 0 vào app thật, thêm còi, đèn pin, SOS, pin.

### Phase 4: mở nhanh

Widget, Action Button, Quick Settings.

### Phase 5: phát hành

Privacy policy, mô tả store, App Review Notes, thử với người dùng thật bằng TestFlight và Play internal testing. Chỉ phát hành ở Mỹ.

## 12. Cấu trúc gợi ý

```
src/
  app/
  components/        CallButton, StatusBar, CallSteps, ActionTile, CutFrame
  state/             callMachine.ts, settings.ts
  location/          useLocation.ts, buildSpeech.ts, formatAddress.ts
  i18n/              vi.ts, en.ts
  theme/             tokens.ts
modules/
  call-speaker/      ios/ (Swift), android/ (Kotlin), index.ts
  torch/             ios/, android/, index.ts
```

Module cần config plugin cho `Info.plist` và manifest. App có native code riêng nên không chạy trong Expo Go, phải dùng development build.

Build bản iPhone từ Windows: dùng EAS Build. Cần tài khoản Apple Developer trả phí để cài lên iPhone thật.

## 13. Điều kiện hoàn thành

- [ ] Bản development và preview không thể gọi 911, có unit test chứng minh.
- [ ] Thả tay trước 3 giây không bao giờ mở cuộc gọi.
- [ ] Từ chối mọi quyền thì nút gọi vẫn hoạt động.
- [ ] Mở app ở chế độ máy bay: hiện vị trí cuối kèm số phút.
- [ ] Còi tự tắt khi bắt đầu gọi.
- [ ] Câu đọc đúng cho 4 trường hợp ở mục 5.2.
- [ ] Màn gọi, đọc, nói không chớp.
- [ ] Chế độ tập thử tự thoát khi mở lại app.
- [ ] Dùng được khi phóng to chữ và với VoiceOver, TalkBack.
- [ ] Không có request mạng nào do app gửi, ngoài geocode của hệ điều hành.

## 14. Việc còn mở

1. **Tên app:** đã chọn `HoldSOS`. Trước khi phát hành, giữ tên trong App Store Connect và tra nhãn hiệu trên USPTO.
2. Phản hồi của Apple về guideline 5.1.5.
3. Kết quả phase 0, quyết định cách đọc cuối cùng cho từng bản.

## 15. Nguồn

- [Apple: Adding synthesized speech to calls](https://developer.apple.com/documentation/avfaudio/adding-synthesized-speech-to-calls)
- [Apple: CXCall hasConnected](https://developer.apple.com/documentation/callkit/cxcall/hasconnected)
- [Apple Forums: giọng đọc khi máy khóa](https://developer.apple.com/forums/thread/848873)
- [Apple: App Review Guidelines](https://developer.apple.com/app-store/review/guidelines/)
- [Android: InCallService](https://developer.android.com/reference/android/telecom/InCallService)
- [Android: Lock screen widgets FAQ](https://android-developers.googleblog.com/2025/03/widgets-on-lock-screen-faq.html)
- [Expo: Add custom native code](https://docs.expo.dev/workflow/customizing/)
- [Expo: Create a development build](https://docs.expo.dev/develop/development-builds/create-a-build)
- [UI prototype](https://claude.ai/artifact/C9ef26jefTgxUzrMWeNFy1) (riêng tư, Claude Code có thể không mở được; dùng 2 ảnh `ui-states-1.png` và `ui-states-2.png` đi kèm)
