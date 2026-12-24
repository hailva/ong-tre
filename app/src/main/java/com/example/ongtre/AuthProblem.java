package com.example.ongtre;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuthException;

/** Show only messages we control. SDK exception text may include identifiers. */
final class AuthProblem {
    enum Action { REGISTER, LOGIN, GOOGLE, FACEBOOK, RESET }

    static String message(Exception error, Action action) {
        if (error instanceof FirebaseNetworkException)
            return "Không kết nối được với Firebase. Kiểm tra Internet rồi thử lại.";
        if (error instanceof FirebaseTooManyRequestsException)
            return "Có quá nhiều yêu cầu. Hãy đợi một lúc rồi thử lại.";
        String code = error instanceof FirebaseAuthException
                ? ((FirebaseAuthException) error).getErrorCode() : "";
        switch (code) {
            case "ERROR_EMAIL_ALREADY_IN_USE":
                return "Email này đã có tài khoản. Hãy đăng nhập bằng mật khẩu hoặc Google. Nếu quên mật khẩu, chọn Quên mật khẩu trên màn hình đăng nhập.";
            case "ERROR_OPERATION_NOT_ALLOWED":
                if (action == Action.GOOGLE || action == Action.FACEBOOK)
                    return "Firebase chưa cho phép đăng nhập bằng " +
                            (action == Action.GOOGLE ? "Google." : "Facebook.");
                return "Firebase chưa cho phép dùng email và mật khẩu. Quản trị viên cần kiểm tra Email/Password trong Authentication → Sign-in method. Bạn có thể tiếp tục với Google.";
            case "ERROR_ADMIN_RESTRICTED_OPERATION":
                return "Dự án đang giới hạn việc tạo tài khoản. Liên hệ quản trị viên để được cấp quyền.";
            case "ERROR_INVALID_EMAIL":
                return "Địa chỉ email chưa hợp lệ. Hãy kiểm tra lại trước khi gửi.";
            case "ERROR_WEAK_PASSWORD":
            case "ERROR_PASSWORD_DOES_NOT_MEET_REQUIREMENTS":
                return "Mật khẩu chưa đáp ứng yêu cầu. Thử mật khẩu dài hơn có chữ hoa, chữ thường, số và ký tự đặc biệt.";
            case "ERROR_USER_DISABLED":
                return "Tài khoản đã bị vô hiệu hóa. Hãy liên hệ quản trị viên.";
            case "ERROR_APP_NOT_AUTHORIZED":
            case "ERROR_INVALID_API_KEY":
            case "ERROR_CONFIGURATION_NOT_FOUND":
                return "Firebase chưa nhận cấu hình ứng dụng. Hãy kiểm tra dự án và tệp google-services.json.";
            case "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL":
                return "Email đã được liên kết với phương thức khác. Hãy dùng cách đăng nhập trước đây.";
            case "ERROR_INVALID_CREDENTIAL":
            case "ERROR_INVALID_LOGIN_CREDENTIALS":
            case "ERROR_WRONG_PASSWORD":
            case "ERROR_USER_NOT_FOUND":
                if (action == Action.FACEBOOK)
                    return "Firebase không chấp nhận phiên Facebook. Hãy đăng nhập lại. Nếu lỗi lặp lại, kiểm tra ứng dụng Meta đã liên kết với Firebase.";
                if (action == Action.LOGIN)
                    return "Email hoặc mật khẩu chưa đúng. Thử lại hoặc chọn Quên mật khẩu.";
                break;
        }
        String reason;
        switch (action) {
            case REGISTER: reason = "Chưa tạo được tài khoản."; break;
            case RESET: reason = "Chưa gửi được yêu cầu đặt lại mật khẩu."; break;
            default: reason = "Chưa đăng nhập được.";
        }
        return reason + (code.matches("ERROR_[A-Z0-9_]{1,65}") ? " Mã lỗi Firebase " + code : " Vui lòng thử lại sau.");
    }

    private AuthProblem() {}
}
