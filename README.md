# Ống Tre 2.4

Ứng dụng Android ghi thu chi bằng tiếng Việt. Mở thư mục dự án trong Android Studio, đồng bộ Gradle rồi chạy cấu hình **app** trên Android 7.0 (API 24) trở lên. Dự án dùng Java, Android Views, SQLite, ML Kit, Firebase Authentication và Cloud Firestore.

**[Thiết lập Firebase và kiểm tra dữ liệu](docs/FIREBASE.md)**. Đặt tệp cấu hình của dự án tại `app/google-services.json` trước khi chạy. Ứng dụng yêu cầu đăng nhập. Khi mở lại, phiên Firebase hiện có cho phép vào thẳng sổ của tài khoản đó. Đăng xuất ở **Khác → Tài khoản cá nhân** để khóa sổ và quay về màn hình đăng nhập.

Để đăng ký bằng mật khẩu, bật **Email/Password** trong **Firebase Authentication → Sign-in method**. Nếu email đã có tài khoản, chuyển sang đăng nhập, dùng đúng phương thức đã chọn trước đó hoặc chọn **Quên mật khẩu**. Khi gặp lỗi, biểu mẫu cho phép sửa và thử lại. Mật khẩu không được ghi vào trạng thái lưu của màn hình.

## Kiểm tra nhanh phiên bản 2.4

- **Tổng quan → Sổ giao dịch** hoặc **Giao dịch gần đây → Xem tất cả** mở sổ mặc định ở **Tất cả thời gian**. Cuộn xuống để xem những năm trước. Các khoản được sắp theo ngày rồi đến thứ tự ghi, mới nhất trước. Có thể chạm vào ngày trên thanh tiêu đề để lọc tháng rồi chọn lại **Tất cả thời gian**. Kính lúp tìm trong phạm vi đang xem. **Khác → Lịch sử ghi chép** giữ nhật ký thêm, sửa, xóa riêng.
- **Ví tiền → Chuyển giữa các ví** ghi một giao dịch cho cả hai ví. Chạm giao dịch trong sổ để sửa hoặc xóa. Ví nguồn giảm, ví đích tăng cùng số tiền. Ứng dụng sẽ hỏi lại nếu ví nguồn bị âm.
- **Báo cáo → Vay nợ trong tháng** hiển thị riêng gốc vay và trả. Khoản lãi trả cho bên cho vay ghi ở **Chi khác → Lãi vay**. Ví dụ lương 5 triệu, vay 2 triệu, trả gốc 500 nghìn và chi sinh hoạt 300 nghìn thì số dư tăng 6,2 triệu, thu nhập là 5 triệu, chi tiêu là 300 nghìn. Ngân sách 1 triệu còn 700 nghìn.
- Trong **Nhắn tin**, thử `Hôm qua cà phê 40k; đổ xăng 70k` và lưu từng thẻ. Hỏi `Hôm qua chi cà phê bao nhiêu?`, `Tuần này chi ăn uống bao nhiêu?` hoặc `Tháng 2/2022 chi xăng xe bằng tiền mặt bao nhiêu?`. Chọn **Xem giao dịch** để mở danh sách tương ứng. Việc nhận dạng dựa trên từ khóa tiếng Việt và tên hạng mục.
- Khi **Quét hóa đơn**, ứng dụng đối chiếu cửa hàng, ngày và số tiền. Nếu không nhận được tên cửa hàng, ứng dụng vẫn cảnh báo các hóa đơn cùng ngày và số tiền. Kiểm tra lại trước khi chọn **Vẫn lưu**. Hai lần mua hợp lệ vẫn có thể giống nhau.
- SQLite tự nâng cấp từ bản 2.3, giữ nguyên giao dịch cũ. Các thiết bị dùng chung một sổ nên cùng cập nhật lên 2.4 để đọc bản sao có thêm ví nhận hoặc tên cửa hàng. Dữ liệu bổ sung nằm trong phần nội dung bản sao hiện có, không cần thay đổi Firestore Rules.

## Các chức năng khác

- Mở **Khác** trên thanh điều hướng để tìm tính năng. Dùng **Chỉnh sửa** để chọn tối đa 7 lối tắt. Mục **Giao diện** cho phép chọn Sáng, Tối hoặc Giáng sinh.
- **Tài khoản cá nhân** hỗ trợ đăng ký, đăng nhập bằng email và mật khẩu, đặt lại mật khẩu, Google, Facebook và đăng xuất. Mỗi tài khoản có sổ riêng và đồng bộ với Firestore.
- Để đăng nhập bằng **Facebook**, sao chép `facebook.properties.example` thành `facebook.properties` nếu chưa có, điền App ID và Client Token theo [mục 3 của hướng dẫn](docs/FIREBASE.md#3-thêm-facebook) rồi biên dịch lại. Khi thiếu cấu hình, nút Facebook trong bản debug hiển thị hướng dẫn. Bản release sẽ ẩn nút này.
- **Sổ tiết kiệm** quản lý tiền gốc, ngày gửi, kỳ hạn, lãi suất, lãi dự kiến và trạng thái tất toán. **Sổ tích lũy** quản lý mục tiêu, tiến độ, lịch sử nạp và rút. Đây là các sổ theo dõi độc lập với ví.
- **Giọng nói** mở bộ nhận dạng tiếng Việt của Android rồi gửi kết quả sang thẻ xem trước. Tùy thiết bị, bộ nhận dạng có thể cần mạng và xử lý âm thanh qua dịch vụ của nhà cung cấp. App không tự lưu tệp ghi âm.
- **Ghi chép mẫu** lưu khoản thường dùng để tạo bản nháp mới. **Lịch sử ghi chép** ghi nhận thêm, sửa và xóa giao dịch. Các giao dịch cũ từ phiên bản 1.0 chỉ có ngày ghi ban đầu.
- **Hạng mục thu/chi** chia thành nhóm và mục con. **Hạn mức chi** theo nhóm cộng cả khoản ghi trực tiếp vào nhóm và các mục con, kể cả mục đã xóa. Hạn mức cho một mục con chỉ tính khoản gắn với mục đó.
- **Quỹ nhóm** theo dõi đóng góp và khoản chi chung. **Chia tiền du lịch** hỗ trợ từng người trả và tập con thành viên cùng chia, tính số tiền cần chuyển và chia sẻ bảng kê qua Android. Chủ nhóm mời tài khoản khác bằng mã thành viên.

## Chọn và quản lý hạng mục

- Nhấn **＋ → Tất cả**, chọn **Chi tiền**, **Thu tiền** hoặc **Vay nợ**. Chạm tiêu đề nhóm để ghi khoản chung, hoặc chạm ô bên dưới để ghi chi tiết. Có thể tìm không dấu, ví dụ gõ `ca phe`.
- Nhấn **＋** cạnh **Ăn uống**, đặt tên **Trà sữa**, chọn biểu tượng rồi nhấn **Lưu**. Khi đang chọn hạng mục cho giao dịch, ứng dụng tự chọn mục vừa tạo. Mục con nhận chiều tiền của nhóm.
- Chọn **Sửa** trong màn chọn hoặc mở **Hạng mục thu/chi** từ danh sách tính năng. Chạm một mục để đổi tên, đổi biểu tượng hoặc xóa. **Đã xóa** cho phép khôi phục. Ứng dụng giữ lại nhóm mặc định. Muốn xóa nhóm tự tạo, hãy xóa mục con trước.
- Mục đã xóa biến mất khỏi danh sách chọn và Hay dùng. Các khoản cũ, mẫu và hạn mức giữ nguyên mã hạng mục. Khi tạo giao dịch mới từ mẫu có hạng mục đã xóa, cần chọn lại. Đổi tên mục sẽ cập nhật tên hiển thị của khoản cũ.
- **Hay dùng** tự sắp xếp theo số lần ghi. Chọn **Sửa** bên dưới các ô để tự ghim tối đa bảy mục cho từng tab, hoặc **Tự động** để bỏ cách sắp xếp thủ công. Bộ hạng mục và mục ghim lưu riêng theo tài khoản trong sổ cá nhân và đi kèm bản đồng bộ.
- **Cho vay** và **Trả nợ** ghi tiền ra. **Đi vay** và **Thu nợ** ghi tiền vào. Có thể đặt tên mục con theo người hoặc mục đích. Số tiền dưới từng mục con là tổng đã ghi trong nhóm tương ứng. Dư nợ lũy kế được tính cho toàn sổ từ các khoản gốc đã ghi đến hết tháng đang xem. Số này phụ thuộc vào lịch sử đầy đủ và chưa đối trừ riêng theo từng người.

## Dùng thử trong 2 phút

1. Đăng nhập bằng Google hoặc đăng ký bằng email. Vào **Ví tiền**, chọn **Tiền mặt** và nhập số dư ban đầu 1.000.000 đồng. Có thể để trống để bắt đầu từ 0.
2. Từ **Tổng quan**, mở **Nhắn tin**. Gõ `ăn sáng 35k`, bấm gửi, kiểm tra thẻ rồi **Lưu**. Tổng số dư giảm 35.000 đồng.
3. Gõ `nhận lương 12tr5`, bấm **Sửa**, chọn ví **Ngân hàng** rồi **Lưu giao dịch**. Gõ `mua sách` và trả lời `80k` khi được hỏi giá.
4. Thử `hôm qua cà phê 40k; đổ xăng 70k`. Kiểm tra từng bản nháp, bấm **Lưu** hoặc **Bỏ**. Hỏi `tháng này chi bao nhiêu?` để xem tổng đã lưu.
5. Chọn **Quét hóa đơn**, chụp hoặc chọn ảnh có dòng tổng tiền rõ nét. So sánh kết quả với ảnh, mở **Kiểm tra và sửa giao dịch** để chỉnh ngày, hạng mục, ví, số tiền hoặc đổi thành khoản thu. Chỉ bấm lưu sau khi kiểm tra.
6. Chạm **+** để nhập thủ công. Mở **Khác → Sổ giao dịch** để lọc, tìm không dấu, sửa hoặc xóa. Chọn tháng ở góc phải và xem **Báo cáo**. Đặt hạn mức tại **Ngân sách tháng**.

## Cách hoạt động và giới hạn

- Chat chạy theo quy tắc tiếng Việt trên máy. Hỗ trợ số tiền nguyên VND, ký hiệu `k`, `nghìn`, `ngàn`, `tr`, `triệu`, ngày `dd/MM/yyyy` và các từ hôm nay, hôm qua, hôm kia. Nên ghi rõ `thu` hoặc `chi` và tách nhiều khoản bằng dấu chấm phẩy. Mặc định là chi nếu chưa nhận ra dấu hiệu thu.
- Tin nhắn chỉ tồn tại trong phiên chat. Giao dịch đã lưu nằm trong cơ sở dữ liệu SQLite riêng của ứng dụng. Gỡ app hoặc xóa dữ liệu ứng dụng sẽ mất sổ. Không yêu cầu quyền đọc SMS.
- Tổng số dư tính trên mọi thời điểm, gồm số dư đầu kỳ của các ví và các khoản đã ghi. Thu, chi, báo cáo và ngân sách dùng tháng đang chọn. Ngày giao dịch không được ở tương lai.
- OCR ghép các cột chữ và số ở cùng độ cao, ưu tiên dòng tổng phải trả. Nếu không chắc chắn, app để trống số tiền. Kiểm tra kỹ ảnh nghiêng, thiếu sáng, nhiều cột hoặc định dạng tiền lạ. Ảnh chụp trong app chỉ được dùng tạm để nhận diện.
- Không tự đọc tin nhắn ngân hàng. Tài khoản và nhóm dùng Internet. Dữ liệu chưa sao lưu có thể mất khi xóa ứng dụng.

## Cấu trúc mã nguồn

Mã Java nằm tại `app/src/main/java/com/example/ongtre/`.

| Thành phần | Trách nhiệm |
| --- | --- |
| MainActivity, Screen, Glyph, BalanceArt, Donut | Trang tổng quan, sổ, báo cáo, ví và thành phần giao diện tùy chỉnh |
| ChatActivity, Interpreter, Money, Category | Hội thoại, phân tích câu tiếng Việt, chuẩn hóa số tiền và phân loại |
| ScanActivity, Receipt | Chụp hoặc chọn ảnh, gọi ML Kit, ghép dòng và lấy dữ liệu hóa đơn |
| EntryActivity, Entry | Kiểm tra, lưu, sửa, xóa giao dịch |
| Ledger, Summary | SQLite, số dư ví, tổng hợp thu chi và các khoản gốc vay |
| EntryTimeline, TransactionFilter | Sổ cuộn liên tục, lọc ngày, nhóm, hạng mục và ví |
| TransferActivity | Chuyển tiền giữa các ví |
| ChatStats, FinanceTerms | Nhận diện từ đồng nghĩa và trả lời câu hỏi theo sổ |
| AccountActivity, Cloud, Snapshot, Reconcile | Xác thực, đồng bộ theo phiên bản và phát hiện xung đột |
| FeaturesActivity, ToolsActivity | Lối tắt, giao diện, mẫu, hạn mức và lịch sử |
| CategoryActivity, CategoryEditor, CategoryViews, CategoryCatalog | Chọn hạng mục, quản lý nhóm và mục con, tùy chỉnh Hay dùng |
| BooksActivity, Book, TeamStore | Sổ tiết kiệm, tích lũy, quỹ chung, chuyến đi và chia sẻ quyền |

## Biên dịch và kiểm thử

Dùng Android SDK 37, JDK 25 theo cấu hình Gradle của dự án. Lần đồng bộ đầu cần mạng để tải thư viện. Android Studio cung cấp JDK trong thư mục `jbr`. Trên Windows chạy từ PowerShell ở thư mục gốc.

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
.\gradlew.bat :app:connectedDebugAndroidTest
```

Lệnh cuối cần một máy ảo hoặc thiết bị kiểm thử kết nối ADB. Nên dùng máy ảo riêng cho kiểm thử. APK ở `app/build/outputs/apk/debug/app-debug.apk`. Báo cáo kiểm thử logic ở `app/build/reports/tests/testDebugUnitTest/index.html`.

- `InterpreterTest` kiểm tra tiền, ngày, phân loại, thiếu tiền và nhiều bản nháp.
- `ReceiptTest` kiểm tra dòng tổng, tiền thừa, ngày, trường hợp thiếu tổng và tính chênh lệch.
- `FlowTest` kiểm tra đăng nhập, hội thoại, cập nhật số dư trong SQLite và nhận diện chữ trên ảnh thử có hai cột. Hai bài ghi dữ liệu yêu cầu đăng nhập bằng tài khoản thử riêng và truyền `"-Pandroid.testInstrumentationRunnerArguments.testUid=UID_THU"` cho Gradle. Chỉ dùng tài khoản thử vì lịch sử có thể được đồng bộ.

## Kiểm thử bổ sung

Các kiểm thử Robolectric dùng phiên đăng nhập mô phỏng để kiểm tra chặn truy cập, khôi phục màn hình và đổi tài khoản. Cần kiểm tra đăng nhập Firebase thật, đồng bộ giữa điện thoại và nhận dạng giọng nói trên thiết bị của nhóm.

- `FeatureTest` kiểm tra số tiền đọc bằng chữ, lãi suất, ngày đáo hạn, chia tiền lẻ và xử lý phiên bản.
- `TransactionFlowsTest` kiểm tra lịch sử qua nhiều năm, báo cáo vay nợ, chuyển ví, khôi phục dữ liệu, nhận diện hạng mục, hỏi đáp và cảnh báo trùng hóa đơn.
- `AndroidLocalTest` dùng Robolectric cho kiểm thử SQLite, khôi phục sổ và mở các màn hình. Lần đầu cần Internet để tải thư viện kiểm thử.
- `firebase-tests/rules.test.mjs` dùng tài khoản mô phỏng trên Firestore Emulator. Tại thư mục gốc chạy `pnpm --dir firebase-tests install --frozen-lockfile --ignore-scripts`, sau đó chạy `firebase emulators:exec --only firestore --project demo-ongtre "node --test firebase-tests/rules.test.mjs"`. Kiểm thử này chỉ kết nối máy cục bộ. Để kiểm thử tài khoản thật, làm theo mục 5 của hướng dẫn Firebase.

## Ảnh và kết quả tham khảo của bản debug 1.0

Đã chạy thành công 12 kiểm thử logic trên JVM và 3 kiểm thử trong lớp `FlowTest` trên máy ảo Pixel 9, API 37. Bài thử OCR dùng ảnh chữ in tạo trong bộ kiểm thử, với tổng tiền 55.000 đồng và tiền mặt 100.000 đồng. Nhóm nên thử thêm hóa đơn thật trên điện thoại trước khi trình bày.

| Tổng quan | Nhắn tin |
| --- | --- |
| ![Tổng quan](docs/tong-quan.png) | ![Nhắn tin](docs/nhan-tin.png) |

## Tham khảo

- [Các chức năng quản lý thu chi của MISA](https://sothuchi.misa.vn/?lang=vi)
- [Nhận diện văn bản trên Android bằng ML Kit](https://developers.google.com/ml-kit/vision/text-recognition/v2/android)
- Nút **Tiếp tục với Google** dùng biểu tượng chính thức trong [bộ tài nguyên Google Identity](https://developers.google.com/identity/branding-guidelines), phiên bản Android + Web, Light, Square, 4×.
