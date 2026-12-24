# Thiết lập Firebase cho Ống Tre

Ống Tre dùng Firebase Authentication để quản lý danh tính và Cloud Firestore để lưu sổ cá nhân, quỹ nhóm và chuyến đi. Từ bản 2.1, người dùng cần đăng nhập trước khi mở bất kỳ sổ nào. Nếu biên dịch khi thiếu tệp cấu hình, ứng dụng chỉ hiện hướng dẫn kết nối Firebase. Facebook là tùy chọn.

## 1. Đăng ký ứng dụng Android

1. Mở [Firebase Console](https://console.firebase.google.com/), tạo hoặc chọn dự án của nhóm. Có thể bỏ qua Google Analytics.
2. Trong phần tổng quan dự án, chọn **Add app → Android**. Dùng đúng package `com.example.ongtre`. Có thể đặt biệt danh là Ống Tre.
3. Đăng ký dấu vân tay chứng chỉ debug. Nếu màn hình đầu chỉ cho nhập SHA-1, vào **Project settings → General → Your apps → Android → Add fingerprint** để thêm SHA-256.

| Chứng chỉ debug trên máy đã đóng gói bản này | Giá trị |
| --- | --- |
| SHA-1 | `3C:DC:1E:7A:89:F9:2F:19:8D:41:84:44:81:76:C4:6D:6A:6D:BE:E0` |
| SHA-256 | `AA:02:E7:97:00:08:64:07:BC:65:E3:54:90:21:19:41:C6:10:53:A5:C4:16:77:84:93:2B:E5:31:DE:64:82:D9` |
| Facebook Key Hash | `PNweeon5LxmNQYREgXbEbWptvuA=` |

Mỗi máy có thể dùng khóa debug khác nhau. Mỗi thành viên chạy lệnh sau ở thư mục gốc, lấy giá trị của biến thể **debug** và thêm vào cùng ứng dụng Firebase. Bản release hoặc bản phân phối qua Play cũng cần vân tay của chứng chỉ tương ứng.

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:signingReport
```

## 2. Bật email, mật khẩu và Google

1. Mở **Build → Authentication → Get started → Sign-in method**.
2. Mở [Sign-in method của Ống Tre](https://console.firebase.google.com/project/ongtre-890a8/authentication/providers). Chọn **Add new provider → Email/Password** hoặc mở dòng **Email/Password** hiện có. Bật công tắc đầu tiên **Email/Password**, bấm **Save** và kiểm tra trạng thái **Enabled**. Không cần bật **Email link (passwordless sign-in)**. Cài đặt này độc lập với Google và Firestore. Ứng dụng gửi mật khẩu tới Firebase Authentication qua SDK và không lưu vào SQLite hoặc Firestore.
3. Thêm **Google**, bật nhà cung cấp, chọn email hỗ trợ và lưu.
4. Vào **Project settings → General → Your apps**, tải lại **google-services.json** sau khi đã bật Google. Chép tệp vào `app/google-services.json`, cùng cấp với `app/build.gradle.kts`. Bỏ hậu tố như ` (1)` nếu trình duyệt tự thêm.
5. Nhấn **Sync Project with Gradle Files** trong Android Studio. Plugin Google Services sẽ tự bật khi có tệp. Google dùng OAuth Web client ID do plugin sinh trong tài nguyên `default_web_client_id`.

Nếu chưa cần Facebook, có thể chuyển thẳng tới bước 4. Xem hướng dẫn chính thức về [Android](https://firebase.google.com/docs/android/setup), [email và mật khẩu](https://firebase.google.com/docs/auth/android/password-auth) và [đăng nhập Google](https://firebase.google.com/docs/auth/android/google-signin).

## 3. Thêm Facebook

1. Trong [Meta for Developers](https://developers.facebook.com/apps/), tạo ứng dụng hỗ trợ Facebook Login. Thêm nền tảng Android. Nhập package `com.example.ongtre`, lớp khởi chạy `com.example.ongtre.MainActivity` và Key Hash ở bảng trên.
2. Trong Firebase **Authentication → Sign-in method → Facebook**, bật Facebook, nhập **App ID** và **App Secret** lấy từ Meta. Chép chính xác OAuth redirect URI do Firebase hiển thị vào **Valid OAuth Redirect URIs** tại phần cấu hình Facebook Login của Meta. Lưu ở cả hai nơi.
3. Trong cùng ứng dụng Meta, mở **App settings → Basic** để lấy **App ID**. Chuyển sang **App settings → Advanced → Security** (Cài đặt ứng dụng → Nâng cao → Bảo mật) để lấy **Client Token**. [Ví dụ chính thức của Meta](https://github.com/facebook/facebook-android-sdk/blob/main/samples/FBLoginSample/src/main/res/values/strings.xml) ghi rõ hai vị trí này.
4. Mở `facebook.properties` cùng cấp với `settings.gradle.kts`. Nếu chưa có, sao chép [facebook.properties.example](../facebook.properties.example) thành `facebook.properties`. Thay phần bên phải của hai dòng sau. Không thêm dấu ngoặc kép. Nếu đã đặt hai thuộc tính trong `%USERPROFILE%\.gradle\gradle.properties`, Gradle ưu tiên các giá trị đó.

```properties
ONGTRE_FACEBOOK_APP_ID=APP_ID_CUA_NHOM
ONGTRE_FACEBOOK_CLIENT_TOKEN=CLIENT_TOKEN_CUA_NHOM
```

Chỉ đặt **Client Token** ở dòng thứ hai. **App Secret** chỉ nhập vào Firebase Console. Không đưa App Secret, khóa dịch vụ hay mật khẩu vào ứng dụng hoặc tệp nộp. Khi ứng dụng Meta còn ở chế độ phát triển, kiểm thử bằng tài khoản được cấp vai trò trong ứng dụng Meta. Tham khảo [Facebook Login với Firebase](https://firebase.google.com/docs/auth/android/facebook-login).

5. Nếu App Secret từng xuất hiện trong ảnh hoặc bị chia sẻ, dùng **Đặt lại** ở mục Basic của Meta rồi cập nhật khóa mới trong nhà cung cấp Facebook của Firebase. Kiểm tra lại Client Token nếu Meta thay đổi nó. Với dự án `ongtre-890a8`, đối chiếu URI chuyển hướng trên Firebase với `https://ongtre-890a8.firebaseapp.com/__/auth/handler`.
6. Lưu tệp và bấm **Run** trong Android Studio để cài bản mới. APK đã tạo trước khi điền hai dòng sẽ không tự nhận cấu hình mới. Thử **Tiếp tục với Facebook** từ màn hình đăng nhập hoặc đăng ký. Nếu hủy, ứng dụng phải quay lại biểu mẫu. Nếu đồng ý và Firebase xác thực thành công, ứng dụng mở sổ tương ứng. Xác nhận tài khoản có biểu tượng Facebook ở **Authentication → Users**.
7. Nếu Meta báo chưa đủ điều kiện gửi xét duyệt, kiểm tra các mục còn thiếu trong phần gửi duyệt trước khi phát hành công khai. Để thử nội bộ, dùng tài khoản có [vai trò trong ứng dụng](https://developers.facebook.com/docs/apps/managing-development-cycle). Khi thử trên máy khác, thêm Key Hash của chứng chỉ ký trên máy đó.

Nếu dùng máy khác, có thể lấy Facebook Key Hash của chứng chỉ debug bằng PowerShell 7 và JDK của Android Studio.

```powershell
$cert = & "$env:JAVA_HOME\bin\keytool.exe" -exportcert -rfc -alias androiddebugkey -keystore "$env:USERPROFILE\.android\debug.keystore" -storepass android
$base64 = ($cert | Where-Object { $_ -notlike '-----*' }) -join ''
[Convert]::ToBase64String([Security.Cryptography.SHA1]::HashData([Convert]::FromBase64String($base64)))
```

## 4. Tạo Firestore và phân quyền

1. Chọn **Databases & Storage → Firestore Database → Create database**, chọn **Standard edition**, cơ sở dữ liệu `(default)`, vị trí phù hợp cho nhóm và chế độ **Production**.
2. Mở tab **Rules**, chép toàn bộ [firestore.rules](../firestore.rules) rồi bấm **Publish**. Đây là bộ quy tắc đầy đủ cho dự án Ống Tre riêng. Nếu dùng chung dự án với ứng dụng khác, hãy gộp và rà soát các quy tắc cũ trước khi triển khai.
3. Không mở quyền đọc và ghi công khai. Không cần tạo collection bằng tay. Lần đồng bộ hoặc tạo quỹ đầu tiên sẽ ghi tài liệu.
4. Nếu dùng Firebase CLI, có thể triển khai quy tắc từ thư mục gốc bằng `firebase deploy --only firestore:rules --project MA_DU_AN` sau khi đăng nhập đúng tài khoản và kiểm tra dự án đích.

| Đường dẫn | Dữ liệu và quyền |
| --- | --- |
| `users/{uid}` | Bản sổ riêng có phiên bản, số giao dịch, thời điểm cập nhật và dữ liệu nén. Chỉ chính tài khoản đó được đọc hoặc ghi. |
| `groups/{id}` | Quỹ hoặc chuyến đi, danh sách UID, chủ nhóm và phiên bản. Thành viên có thể sửa nội dung. Chủ nhóm quản lý quyền và xóa nhóm. |

[Khởi tạo Firestore](https://firebase.google.com/docs/firestore/quickstart) · [Điều kiện truy cập](https://firebase.google.com/docs/firestore/security/rules-conditions) · [Giao dịch nguyên tử](https://firebase.google.com/docs/firestore/manage-data/transactions)

## 5. Biên dịch và kiểm tra

```powershell
.\gradlew.bat :app:assembleDebug
```

APK mới nằm tại `app/build/outputs/apk/debug/app-debug.apk`. Có thể bấm Run trong Android Studio để cài trực tiếp. Cài bản cập nhật bằng cùng khóa ký để giữ dữ liệu trên máy. Gỡ ứng dụng sẽ xóa dữ liệu cục bộ chưa sao lưu.

1. Trên màn hình đăng nhập, chọn **Chưa có tài khoản? Đăng ký** để tạo tài khoản thử A hoặc chọn **Tiếp tục với Google**. Mở [Authentication → Users](https://console.firebase.google.com/project/ongtre-890a8/authentication/users) trong dự án của nhóm và tìm UID của A. Mã này cũng có ở **Khác → Tài khoản cá nhân**.
2. Thêm và lưu giao dịch `ăn sáng 35k`, mở **Khác → Tài khoản cá nhân → Đồng bộ ngay**. Khi ứng dụng báo đã đồng bộ, mở [Firestore Database](https://console.firebase.google.com/project/ongtre-890a8/firestore) → **Data → users** và bấm vào UID của A. Sau một giao dịch mới, `count` tăng 1. Kiểm tra thêm `revision` và `updatedAt`. Trường `payload` là bản sao nén của các bảng. Để xem từng giao dịch, vào **Khác → Sổ giao dịch**. Nếu tài khoản đã hiện trong Authentication nhưng chưa có tài liệu trong Firestore, kiểm tra kết nối mạng, database `(default)` và quy tắc ở mục 4 rồi đồng bộ lại.
3. Mở lại ứng dụng khi còn đăng nhập và kiểm tra sổ A. Chọn **Khác → Tài khoản cá nhân → Đăng xuất**, bấm Quay lại rồi mở lại ứng dụng. Màn hình đăng nhập phải hiện ra. Đăng nhập B và kiểm tra không thấy sổ A. Trên thiết bị khác, đăng nhập A để kiểm tra giao dịch tải lại từ Firestore.
4. B sao chép mã trong **Tài khoản cá nhân**. A tạo quỹ hoặc chuyến đi khi đã đăng nhập, mở **Quản lý quyền truy cập** và thêm đúng mã B. Mở mục tương ứng ở máy B. Tên trong danh sách chia tiền chỉ dùng để tính khoản đóng góp. Cấp quyền bằng UID là thao tác riêng.
5. Thử gỡ quyền của B, xác nhận B không còn sửa được quỹ. Dữ liệu đã xem hoặc đã chia sẻ ra ngoài không thể thu hồi từ bản sao của người nhận.

## Đồng bộ và xử lý sự cố

- Nếu thấy lỗi `ERROR_OPERATION_NOT_ALLOWED` khi đăng ký, kiểm tra **Email/Password** theo mục 2. Nếu đã bật, kiểm tra quyền cho phép người dùng tự đăng ký trong **Authentication → Settings → User actions** nếu dự án có tùy chọn này. Kiểm tra đúng dự án khi có nhiều tệp cấu hình. Không cần mở quyền ghi Firestore để tạo tài khoản.
- Nếu thấy lỗi `ERROR_EMAIL_ALREADY_IN_USE`, email đã được sử dụng. Mở [Authentication → Users](https://console.firebase.google.com/project/ongtre-890a8/authentication/users) để kiểm tra phương thức của tài khoản thử rồi đăng nhập bằng phương thức tương ứng. Không cần xóa tài khoản để kiểm thử lại. Khi muốn thử đăng ký mới, chọn một email khác do nhóm quản lý.

- Mỗi tài khoản dùng một tệp SQLite riêng. Sổ khách của bản cũ vẫn nằm trên máy sau khi cập nhật, không hiện trong ứng dụng và không tự gửi lên tài khoản mới. Đăng xuất giữ bản cục bộ cho lần đăng nhập sau.
- Để xem từng dòng SQLite, chạy bản debug trên Android 8 trở lên, đăng nhập và mở **View → Tool Windows → App Inspection → Database Inspector** trong Android Studio. Chọn tiến trình `com.example.ongtre`, mở tệp `account_…db` và bảng `entries`. [Hướng dẫn Database Inspector](https://developer.android.com/studio/inspect/database) và [xem dữ liệu Firestore](https://firebase.google.com/docs/firestore/using-console).
- App thử sao lưu sau thay đổi. Khi có lại mạng, mở tài khoản và bấm **Đồng bộ ngay**. Đăng nhập hoặc đồng bộ thủ công cũng lấy bản mới trên máy chủ khi dữ liệu cục bộ chưa thay đổi. Nếu cả hai khác nhau, chọn **Hủy** để giữ hai bản hoặc **Tải bản máy chủ** để thay bản cục bộ. Phiên bản này chưa tự gộp hai sổ.
- Bản sao sổ cá nhân giới hạn 900.000 byte sau nén, 16 MiB trước nén. Mỗi tài liệu nhóm có tối đa 40 tài khoản và 240.000 ký tự nội dung. Đây là giới hạn của thiết kế đồ án. Các nhóm dùng Firestore trực tiếp, cần mạng để xác nhận thay đổi.
- **Chưa kết nối Firebase** thường do đặt tệp JSON sai thư mục, cài APK cũ hoặc chưa đồng bộ Gradle. **Lỗi Google** thường liên quan tới SHA, package, thiếu Web client ID hoặc tài khoản Google trên thiết bị. **Lỗi Facebook** cần kiểm tra redirect URI, Key Hash, Client Token và vai trò thử nghiệm.
- **Chưa đồng bộ** cần kiểm tra kết nối, cơ sở dữ liệu mặc định, Rules đã Publish và Firebase project ID trong JSON. Tránh dùng dữ liệu tài chính thật khi thử nghiệm.
