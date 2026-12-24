# Ống Tre 2.4 | Phân tích và thiết kế hệ thống

Tài liệu dùng để thuyết trình và đối chiếu với mã nguồn Android Java. Các mục 1–7 mô tả phiên bản hiện tại. Mục 8 là thiết kế đề xuất cho yêu cầu quản trị.

## 1. Lời mở đầu khi bảo vệ

> Thưa thầy, Ống Tre giúp người dùng ghi nhận thu chi, theo dõi số dư ví, ngân sách và khoản vay. Ứng dụng Android Java lưu giao dịch vào SQLite theo tài khoản. Nhóm dùng Firebase Authentication để xác thực và Cloud Firestore để lưu bản sao sổ cùng dữ liệu nhóm. Người dùng có thể nhập tay, dùng mẫu, nhắn tin, đọc bằng giọng nói hoặc chụp hóa đơn. Chat xử lý tiếng Việt bằng quy tắc. Quét hóa đơn dùng mô hình nhận dạng chữ có sẵn của Google ML Kit chạy trên máy. Người dùng kiểm tra rồi bấm Lưu. Nhóm chưa huấn luyện mô hình riêng và chưa xây dựng website quản trị riêng.

## 2. Tác nhân và yêu cầu

| Tác nhân | Mục đích | Điều kiện và kết quả |
|---|---|---|
| Người chưa đăng nhập | Đăng ký, đăng nhập, đặt lại mật khẩu | Phải có phiên xác thực hợp lệ mới mở được sổ cá nhân. |
| Chủ sổ | Ghi, sửa, xóa, chuyển ví, xem lịch sử, đặt hạn mức và xem báo cáo | Dữ liệu cá nhân thuộc UID hiện tại. Người dùng xác nhận trước khi lưu bản nháp. |
| Chủ nhóm | Quản lý quỹ chung và thành viên | Tạo nhóm, cập nhật danh sách thành viên và xóa nhóm theo quyền sở hữu. |
| Thành viên | Xem và cập nhật sổ dùng chung | Quy tắc trong dự án kiểm tra tư cách thành viên và phiên bản ghi. |
| Người vận hành dự án | Xem tài khoản và kiểm tra đồng bộ | Hiện dùng Firebase Console với tài khoản được cấp quyền vào dự án. |

**Yêu cầu chất lượng.** Cách ly dữ liệu từng tài khoản, hạn chế ghi đè khi hai thiết bị cùng sửa, kiểm tra số tiền và ngày, cho phép người dùng sửa kết quả nhận diện. Khi mạng gián đoạn và phiên đăng nhập vẫn còn, lưu cục bộ và đồng bộ là hai trạng thái riêng.

## 3. Kiến trúc và vai trò của controller

```mermaid
flowchart TB
  U["Người dùng"] --> UI["Android Java · Các Activity"]
  UI --> AU["Firebase Authentication · Xác thực và UID"]
  UI --> RULES["Interpreter, ChatStats, Receipt · Xử lý nghiệp vụ"]
  UI --> OCR["Google ML Kit OCR · Đọc ảnh trên thiết bị"]
  OCR --> RULES
  RULES --> VIEW["Bản nháp hoặc kết quả truy vấn"]
  VIEW -->|Xác nhận bản nháp| L["Ledger · Kiểm tra và lưu"]
  UI -->|Nhập tay và xác nhận| L
  L <--> DB[("SQLite riêng theo UID")]
  DB <--> SYNC["Snapshot và Cloud · Đồng bộ có kiểm tra phiên bản"]
  SYNC <--> USER["Cloud Firestore · users/{uid}"]
  UI <--> TS["TeamStore · Quỹ dùng chung"]
  TS <--> GR["Cloud Firestore · groups/{id}"]
```

- **Giao diện và điều phối.** `EntryActivity`, `ChatActivity` và `ScanActivity` nhận sự kiện, đọc dữ liệu nhập, gọi xử lý nghiệp vụ rồi hiển thị kết quả. Các Activity đảm nhiệm một phần vai trò controller trên Android và cũng dựng giao diện.
- **Nghiệp vụ.** `Entry` biểu diễn một giao dịch. `Money`, `Interpreter`, `FinanceTerms`, `CategoryCatalog`, `Receipt` và `Summary` phụ trách nhận diện, phân loại và tính toán.
- **Dữ liệu.** `Ledger` quản lý SQLite. `Snapshot` đóng gói và khôi phục. `Cloud` gọi Firebase SDK để xác thực và đồng bộ. `TeamStore` xử lý quỹ chia sẻ.
- **Backend.** Nhóm dùng dịch vụ backend do Firebase vận hành, thường gọi là BaaS. Android gọi SDK trực tiếp. Dự án hiện chưa có REST controller trên máy chủ, endpoint HTTP riêng hay tiến trình Spring Boot/Node.js cần khởi động để app chạy. Không nên gọi đây là mô hình MVC ba lớp tách biệt hoàn toàn.

## 4. Luồng xử lý một giao dịch

**Ca sử dụng mẫu.** Người dùng đã đăng nhập nhắn “Hôm qua đổ xăng 70k”.

1. `ChatActivity.send()` phân biệt câu hỏi thống kê và yêu cầu ghi tiền.
2. `SpokenMoney` hỗ trợ số đọc bằng chữ. `Interpreter` chuẩn hóa tiếng Việt, tách ngày và dùng `Money` để đổi “70k” thành 70.000 đồng.
3. `CategoryCatalog.suggest()` kết hợp từ khóa và hạng mục đang dùng để gợi ý **Đi lại → Xăng xe**. Ứng dụng trình bày bản nháp, cho phép sửa hoặc bỏ.
4. Khi bấm **Lưu**, `Ledger.save()` kiểm tra số tiền dương trong giới hạn và ngày hợp lệ. SQLite ghi số tiền có dấu, ở ví dụ này là `-70000`. Một trigger ghi sự kiện vào `history` và một trigger đánh dấu dữ liệu đã thay đổi.
5. `Cloud.schedule()` hẹn đồng bộ sau khoảng 750 ms kể từ thay đổi gần nhất. Đây là thời gian chờ trước khi thử đồng bộ. Thời gian hoàn tất phụ thuộc mạng và phản hồi máy chủ.
6. `Cloud` so sánh phiên bản trên thiết bị và máy chủ. Khi đủ điều kiện, ứng dụng đóng gói sổ rồi ghi trong Firestore transaction. Nếu hai bên cùng thay đổi, ứng dụng báo xung đột và tránh tự ghi đè.

```mermaid
sequenceDiagram
  actor U as Người dùng
  participant A as ChatActivity
  participant I as Interpreter và CategoryCatalog
  participant L as Ledger và SQLite
  participant C as Cloud và Snapshot
  participant F as Firestore
  U->>A: Hôm qua đổ xăng 70k
  A->>I: Phân tích tin nhắn
  I-->>A: Khoản chi 70.000 đồng, Xăng xe, hôm qua
  A-->>U: Xem trước và sửa
  alt Bấm Lưu
    U->>A: Xác nhận
    A->>L: save(entry)
    L-->>A: Đã ghi cục bộ
    L->>C: Hẹn đồng bộ
    C->>F: Đọc revision theo UID
    alt Được phép cập nhật
      C->>F: Kiểm tra lại revision và ghi trong transaction
      F-->>C: Ghi thành công
      C->>L: Cập nhật trạng thái đồng bộ
    else Mất mạng hoặc xung đột
      C-->>L: Giữ thay đổi cục bộ để xử lý tiếp
    end
  else Bấm Bỏ
    U->>A: Hủy bản nháp, không tạo giao dịch
  end
```

**Các đường nhập khác**

| Đường nhập | Cách hoạt động |
|---|---|
| Nhập tay | Bấm **+**, nhập số tiền, chọn hạng mục, ví, ngày, ghi chú rồi lưu qua `EntryActivity`. |
| Ghi chép mẫu | Chọn mẫu có sẵn để điền nhanh, kiểm tra và lưu giao dịch. |
| Giọng nói | Android chuyển tiếng nói thành chữ. Văn bản đi qua luồng chat. |
| Quét hóa đơn | Chụp hoặc chọn ảnh → OCR → ghép các dòng → tìm tổng tiền, ngày, cửa hàng → kiểm tra khả năng trùng → người dùng xác nhận. |
| Hỏi số liệu | “Tháng này chi cà phê bao nhiêu?” → `ChatStats` xác định khoảng ngày và hạng mục → `TransactionFilter` truy vấn SQLite → cộng số tiền và đếm giao dịch. Nhánh này chỉ đọc. |

## 5. AI, prompt, mô hình và API

| Câu hỏi | Trả lời theo bản hiện tại |
|---|---|
| Chat dùng model nào? | Chat xử lý theo quy tắc Java, dùng biểu thức chính quy, từ điển, từ đồng nghĩa, tên hạng mục và mẫu câu. Không có mô hình học máy hay LLM cho phần phân tích tin nhắn. |
| Tại sao chat trả lời được? | Các câu trả lời được định dạng từ mẫu và kết quả truy vấn trên sổ của tài khoản. Có thể hỏi lại số tiền khi thiếu. Cách diễn đạt nằm ngoài quy tắc có thể bị hiểu sai. |
| AI ở đâu trong hóa đơn? | ML Kit Text Recognition v2, bộ nhận dạng chữ Latinh đóng gói trong app. Thư viện Android là `com.google.mlkit:text-recognition:16.0.1`. Đây là phiên bản SDK. Mã nguồn không xác định tên kiến trúc mạng hoặc phiên bản trọng số nội bộ. |
| AI có chọn tổng tiền không? | OCR cho ra chữ và vị trí. `ScanActivity.rows()` ghép dòng. `Receipt.parse()` ưu tiên “phải trả”, “tổng thanh toán”, “tổng cộng”, bỏ qua “khách đưa”, “tiền thừa”, “tạm tính”. Nếu sai, người dùng sửa trước khi lưu. |
| Có train, fine-tune hay tự học theo lịch sử không? | Nhóm dùng mô hình OCR được huấn luyện sẵn để suy luận trên ảnh. Giao dịch dùng để truy vấn và thống kê. Việc thêm hạng mục làm thay đổi các tên có thể khớp khi tra cứu. Nhóm không dùng dữ liệu cá nhân để cập nhật trọng số. |
| Prompt do ai tạo? | Khi app chạy, phần chat và OCR không tạo hay gửi prompt cho GPT hoặc Gemini. `RecognizerIntent.EXTRA_PROMPT` là câu ví dụ hiện trên giao diện nhập giọng nói. Nếu thầy hỏi về phát triển, nói rõ nhóm đã dùng Codex hỗ trợ viết và rà soát mã, nêu một yêu cầu thật và phần nhóm đã tự kiểm chứng. |
| Giọng nói dùng gì? | Android `RecognizerIntent.ACTION_RECOGNIZE_SPEECH`, ngôn ngữ `vi-VN`. Dịch vụ nhận dạng do thiết bị cung cấp, có thể cần mạng. Không đủ căn cứ để khẳng định tên model cụ thể. |

**Đoạn mã nên mở khi thầy hỏi về AI** — [ScanActivity.java](../app/src/main/java/com/example/ongtre/ScanActivity.java) và [app/build.gradle.kts](../app/build.gradle.kts).

```java
TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
```

Ứng dụng gọi `recognizer.process(input)` với ảnh `InputImage`. Tùy chọn được import từ `com.google.mlkit.vision.text.latin`. [Google mô tả SDK nhận dạng chữ Latinh](https://developers.google.com/ml-kit/vision/text-recognition/v2/android) và [cách ML Kit xử lý trên thiết bị](https://developers.google.com/ml-kit). [Tài liệu Android giải thích đầu vào giọng nói](https://developer.android.com/reference/android/speech/RecognizerIntent).

**API backend được gọi**

| Thành phần | Lệnh tiêu biểu | Kết quả sử dụng |
|---|---|---|
| Firebase Authentication | `createUserWithEmailAndPassword`, `signInWithEmailAndPassword`, `signInWithCredential` | Phiên đăng nhập và UID. Google dùng Credential Manager và Facebook dùng Facebook SDK để lấy thông tin xác thực cho Firebase. |
| Firestore cá nhân | `collection("users").document(uid)`, `get(Source.SERVER)`, `runTransaction` | Tải hoặc ghi bản sao theo phiên bản. |
| Firestore nhóm | `whereArrayContains("members", uid)`, `addSnapshotListener`, `runTransaction` | Theo dõi và cập nhật quỹ được chia sẻ. |

Có thể mở [Cloud.java](../app/src/main/java/com/example/ongtre/Cloud.java), [TeamStore.java](../app/src/main/java/com/example/ongtre/TeamStore.java) và tham khảo tài liệu [Firebase Authentication](https://firebase.google.com/docs/auth), [Cloud Firestore](https://firebase.google.com/docs/firestore).

## 6. Dữ liệu và bằng chứng trên server

| Nơi lưu | Dữ liệu | Khóa hoặc quan hệ |
|---|---|---|
| Firebase Authentication | Người dùng, nhà cung cấp đăng nhập | UID định danh tài khoản |
| SQLite trên máy | `wallets`, `entries`, `books`, `budgets`, `history`, `state` | Mỗi UID có cơ sở dữ liệu riêng. Mỗi ví có nhiều giao dịch. Chuyển ví có thêm ví nhận. |
| Firestore cá nhân | `users/{uid}` | Một tài liệu cho bản sao sổ cá nhân. |
| Firestore nhóm | `groups/{id}` | Chủ sở hữu, danh sách UID thành viên, phiên bản và nội dung sổ nhóm. |

Trong SQLite, `entries.wallet` tham chiếu ví nguồn, `entries.destination` tham chiếu ví nhận khi chuyển tiền. `entries.category` là mã hạng mục. Hạng mục mặc định được định nghĩa trong Java, các tùy chỉnh lưu trong `books`. Bảng `state` theo dõi đồng bộ trên máy.

**Cách đọc ảnh Firebase đã chụp**

| Trường | Ý nghĩa |
|---|---|
| `count = 3` | Có ba dòng giao dịch trong bản sao tại thời điểm chụp. |
| `revision = 8` | Phiên bản thứ tám của bản sao. Một bản cập nhật có thể chứa nhiều thao tác. |
| `schema = 2` | Phiên bản định dạng đồng bộ. Phiên bản SQLite cục bộ ở Ống Tre 2.4 là 3. |
| `updatedAt` | Thời điểm server ghi phiên bản gần nhất. |
| `payload` | Năm bảng ví, sổ, ngân sách, giao dịch, lịch sử được chuyển thành JSON, nén GZIP rồi lưu dưới dạng bytes. Nén dữ liệu không phải là mã hóa bảo mật. |

**Giới hạn nên chủ động nêu.** Firestore Console xem được trường của tài liệu. Với thiết kế này không thể lọc trực tiếp từng giao dịch nằm trong dữ liệu nén bằng Query Builder. Mỗi lần sao lưu sẽ ghi lại cả sổ. Dự án giới hạn bản nén ở 900.000 byte. Nếu cần tra cứu từng giao dịch trên server, có thể thiết kế `users/{uid}/transactions/{id}` và kế hoạch chuyển đổi dữ liệu, kiểm soát quyền và tránh ghi trùng. Đây là hướng phát triển.

[Quy tắc trong mã nguồn](../firestore.rules) yêu cầu UID khớp để app đọc và ghi sổ cá nhân. Quy tắc còn kiểm tra định dạng ngoài và phiên bản, không kiểm tra được nghiệp vụ bên trong dữ liệu nén. Cần đối chiếu tab Rules đã triển khai trước khi khẳng định hệ thống thật dùng đúng các quy tắc này.

## 7. Kịch bản trình diễn trước lớp

Dùng tài khoản thử và ẩn thông tin cá nhân. Không trình chiếu mật khẩu, khóa bí mật hay toàn bộ bản sao của tài khoản thật.

1. Mở **Firebase Console → Authentication → Users**. Chỉ ra UID của tài khoản thử. Mở **Firestore Database → Data → users → cùng UID** và ghi nhận `count`, `revision`, `updatedAt` ban đầu.
2. Trong ứng dụng, nhắn “đổ xăng 70k”. Cho thầy thấy thẻ gợi ý. Nhấn **Lưu** một lần. Mở **Sổ giao dịch** và kiểm tra khoản chi 70.000 đồng.
3. Mở **Khác → Tài khoản cá nhân → Đồng bộ ngay**. Nếu chỉ thêm một giao dịch và không có thay đổi nào khác, sau khi đồng bộ thành công `count` tăng một. Ví dụ từ 3 lên 4. Kiểm tra phiên bản và thời điểm cập nhật.
4. Để chỉ ra từng cột, chạy bản debug trên Android 8 trở lên. Trong Android Studio mở **View → Tool Windows → App Inspection → Database Inspector**, chọn tiến trình `com.example.ongtre`, mở cơ sở dữ liệu `account_…db` rồi mở bảng `entries`. Đây là dữ liệu cục bộ. [Hướng dẫn Database Inspector](https://developer.android.com/studio/inspect/database).
5. Thử hóa đơn có “Tổng cộng 55.000”, “Khách đưa 100.000”, “Tiền thừa 45.000”. Cho xem **Nội dung nhận diện**, sau đó lý giải vì sao quy tắc ưu tiên 55.000 đồng nếu OCR đọc đúng. Thử sửa hoặc hủy bản nháp.

Truy vấn chỉ đọc để minh họa quan hệ giữa giao dịch và ví trong Database Inspector của bản 2.4

```sql
SELECT e.id, e.day, e.amount, e.category, e.note, e.source,
       w.name AS vi_nguon, d.name AS vi_nhan
FROM entries AS e
JOIN wallets AS w ON w.id = e.wallet
LEFT JOIN wallets AS d ON d.id = e.destination
ORDER BY e.day DESC, e.id DESC
LIMIT 20;
```

## 8. Website admin được đề xuất, chưa triển khai

> Hiện nhóm vận hành qua Firebase Console. Nếu yêu cầu là nhóm phải tự xây website admin thì đây là phần còn thiếu. Nhóm đề xuất tách giao diện quản trị khỏi ứng dụng Android và thực thi các thao tác có đặc quyền trên backend.

| Chức năng dự kiến | Dữ liệu và ràng buộc |
|---|---|
| Tra cứu tài khoản | Tìm theo UID hoặc email, xem trạng thái và nhà cung cấp đăng nhập. |
| Khóa hoặc mở tài khoản | Kiểm tra quyền ở server, xác nhận thao tác, ghi người thực hiện, lý do và thời điểm. |
| Giám sát đồng bộ | Xem số giao dịch, thời điểm và phiên bản gần nhất. Các trường này chưa đủ để kết luận thiết bị có thay đổi chưa gửi. |
| Kiểm tra dữ liệu | Mặc định chỉ hiện thông tin đồng bộ. Xem chi tiết tài chính cần quyền phù hợp và nhật ký truy cập. |
| Báo cáo quản trị | Số tài khoản hoạt động, bị khóa và thống kê tổng hợp. Không đưa khóa Admin SDK vào trình duyệt hoặc APK. |

**Luồng đề xuất.** Quản trị viên đăng nhập trên web → gửi Firebase ID token qua HTTPS → backend kiểm tra token và quyền quản trị → Firebase Admin SDK thực hiện thao tác → ghi nhật ký → trả kết quả giới hạn cho giao diện.

Quyền quản trị cần do môi trường tin cậy cấp. Server SDK có thể bỏ qua Firestore Security Rules nên backend phải tự kiểm tra quyền. Đối chiếu [quản lý người dùng](https://firebase.google.com/docs/auth/admin/manage-users), [phân quyền với custom claims](https://firebase.google.com/docs/auth/admin/custom-claims) và [quyền truy cập Firestore từ server](https://firebase.google.com/docs/firestore/security/get-started).
