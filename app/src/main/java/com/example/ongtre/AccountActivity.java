package com.example.ongtre;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.ClearCredentialException;
import androidx.credentials.exceptions.GetCredentialException;

import com.facebook.CallbackManager;
import com.facebook.FacebookCallback;
import com.facebook.FacebookException;
import com.facebook.FacebookSdk;
import com.facebook.login.LoginManager;
import com.facebook.login.LoginResult;
import com.google.android.gms.tasks.Task;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FacebookAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;

import java.util.Arrays;

public class AccountActivity extends Screen {
    private CallbackManager facebook;
    private boolean register;
    private EditText email,password,repeat;
    private ScrollView authForm;
    private TextView notice;
    private String emailText="";
    private final OnBackPressedCallback busy=new OnBackPressedCallback(false) {
        @Override public void handleOnBackPressed() { toast("Đang xử lý, vui lòng chờ"); }
    };

    @Override void onReady(Bundle state) {
        getOnBackPressedDispatcher().addCallback(this,busy);
        if(db!=null && getIntent().getBooleanExtra("login",false)) {
            sync(Cloud.Mode.SYNC,true);
            return;
        }
        if(state!=null) {
            register=state.getBoolean("register");
            emailText=state.getString("email","");
        }
        if(Cloud.configured() && !getString(R.string.facebook_app_id).isEmpty()
                && !getString(R.string.facebook_client_token).isEmpty()) configureFacebook();
        render(state==null?"":state.getString("notice",""));
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putBoolean("register",register);
        if(email!=null) state.putString("email",email.getText().toString());
        if(db==null && notice!=null && notice.getVisibility()==View.VISIBLE)
            state.putString("notice",notice.getText().toString());
        super.onSaveInstanceState(state);
    }

    private void render(String status) {
        if(isDestroyed() || isFinishing()) return;
        busy.setEnabled(false);
        root.removeAllViews();
        FirebaseUser user=Cloud.user();
        if(db!=null && (user==null || !db.owner.equals(user.getUid()))) {
            showLogin();
            return;
        }
        if(user!=null && db==null) {
            onSignedIn();
            return;
        }
        if(user!=null && !getIntent().getBooleanExtra("login",false)) bar("Tài khoản Ống Tre");
        LinearLayout content=column();
        ScrollView scroll=scroller(content);
        if(user==null) {
            authForm=scroll;
            gap(content,16);
            LinearLayout brand=add(content,row(),FILL,WRAP);
            brand.setGravity(Gravity.CENTER);
            ImageView logo=add(brand,new ImageView(this),48,48);
            logo.setImageResource(R.drawable.ic_tre);
            gap(brand,12);
            add(brand,text("Ống Tre",26,INK,true),WRAP,WRAP);
            gap(content,22);
        }
        LinearLayout box=card(content);
        if(user!=null) {
            add(box,disk("person",GREEN,MINT,27),52,52);
            gap(box,12);
            heading(box,user.getDisplayName()==null?"Sổ cá nhân":user.getDisplayName());
            if(user.getEmail()!=null) label(box,user.getEmail());
            gap(box,12);
            TextView code=label(box,"Mã thành viên\n"+user.getUid());
            code.setTextIsSelectable(true);
            gap(box,10);
            add(box,button("Sao chép mã thành viên",MINT,GREEN,()->{
                android.content.ClipboardManager clipboard=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Mã thành viên",user.getUid()));
                toast("Đã sao chép mã");
            }),FILL,WRAP);
            gap(content,12);
            LinearLayout panel=card(content);
            heading(panel,"Đồng bộ Firestore");
            gap(panel,8);
            Snapshot.Version v=Snapshot.Version.read(db);
            label(panel,status.isEmpty() ? (v.edited() ? "Có thay đổi đang chờ tải lên." : "Phiên bản trên máy  ·  "+v.base) : status);
            gap(panel,10);
            label(panel,"Thay đổi được tự động sao lưu khi có mạng. Đồng bộ để lấy bản mới từ thiết bị khác.");
            gap(panel,12);
            add(panel,button("Đồng bộ ngay",GREEN,WHITE,()->sync(Cloud.Mode.SYNC,false)),FILL,WRAP);
            gap(content,16);
            if(getIntent().getBooleanExtra("login",false)) {
                add(content,button("Mở sổ trên máy",MINT,GREEN,this::restart),FILL,WRAP);
                gap(content,10);
            }
            add(content,button("Đăng xuất",PINK,RED,this::signOut),FILL,WRAP);
            return;
        }
        heading(box,register?"Tạo tài khoản":"Đăng nhập");
        gap(box,8);
        label(box,register?"Tạo sổ thu chi riêng bằng email của bạn.":"Đăng nhập để mở sổ thu chi của bạn.");
        if(!Cloud.configured()) {
            gap(box,12);
            label(box,"Chưa kết nối Firebase. Thêm google-services.json vào thư mục app/ và biên dịch lại theo docs/FIREBASE.md.");
            return;
        }
        gap(box,10);
        notice=add(box,text(status,14,RED,false),FILL,WRAP);
        notice.setBackground(rounded(PINK,12));
        pad(notice,12,10);
        notice.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        notice.setVisibility(status.isEmpty()?View.GONE:View.VISIBLE);
        gap(box,15);
        email=field(box,"Email",emailText,254);
        email.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        password=field(box,"Mật khẩu","",256);
        password.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        password.setSaveEnabled(false);
        repeat=null;
        if(register) {
            password.setHint("Ít nhất 6 ký tự");
            repeat=field(box,"Nhập lại mật khẩu","",256);
            repeat.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
            repeat.setSaveEnabled(false);
        }
        add(box,button(register?"Đăng ký":"Đăng nhập",GREEN,WHITE,this::submit),FILL,WRAP);
        gap(box,6);
        add(box,button(register?"Đã có tài khoản? Đăng nhập":"Chưa có tài khoản? Đăng ký",WHITE,GREEN,()->{
            emailText=email.getText().toString(); register=!register; render("");
        }),FILL,WRAP);
        if(!register) add(box,button("Quên mật khẩu",WHITE,MUTED,this::reset),FILL,WRAP);
        gap(box,6); line(box); gap(box,14);
        addGoogleButton(box);
        if(facebook!=null) {
            gap(box,10);
            add(box,button("Tiếp tục với Facebook",0xff2061cc,0xffffffff,this::facebook),FILL,WRAP);
        }
    }

    private void addGoogleButton(LinearLayout box) {
        LinearLayout signIn=add(box,row(),FILL,WRAP);
        signIn.setGravity(Gravity.CENTER);
        signIn.setMinimumHeight(dp(48));
        pad(signIn,12,10);
        GradientDrawable bg=rounded(0xffffffff,15);
        bg.setStroke(dp(1),0xff747775);
        signIn.setBackground(bg);
        // The official 40dp light tile contains a centered 20dp G. Show its
        // center at native density, with one outline around the entire button.
        ImageView icon=add(signIn,new ImageView(this),24,24);
        icon.setScaleType(ImageView.ScaleType.CENTER);
        icon.setImageResource(R.drawable.google_signin_light);
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        gap(signIn,8);
        String title="Tiếp tục với Google";
        TextView caption=add(signIn,text(title,15,0xff1f1f1f,true),WRAP,WRAP);
        caption.setGravity(Gravity.CENTER);
        caption.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        signIn.setContentDescription(title);
        signIn.setFocusable(true);
        click(signIn,this::google);
    }

    private void showFailure(String message) {
        if(isFinishing() || isDestroyed() || db!=null || authForm==null) return;
        busy.setEnabled(false);
        // Keep the same editable form for a retry, never write passwords to a Bundle.
        root.removeAllViews();
        root.addView(authForm);
        notice.setText(message);
        notice.setVisibility(View.VISIBLE);
        authForm.scrollTo(0,0);
    }

    private boolean ready() {
        if(Cloud.configured()) return true;
        new AlertDialog.Builder(this).setTitle("Chưa kết nối Firebase")
                .setMessage("Đăng ký ứng dụng com.example.ongtre trong Firebase Console, đặt tệp google-services.json vào app/ rồi chạy lại dự án. Xem docs/FIREBASE.md.")
                .setPositiveButton("Đã hiểu",null).show();
        return false;
    }
    private void pending(String message) {
        emailText=email==null?"":email.getText().toString().trim();
        if(notice!=null) notice.setVisibility(View.GONE);
        busy.setEnabled(true);
        root.removeAllViews();
        LinearLayout center=expand(root,column());
        center.setGravity(Gravity.CENTER);
        add(center,new android.widget.ProgressBar(this),48,48);
        gap(center,14);
        add(center,text(message,16,INK,true),WRAP,WRAP);
    }
    private boolean validEmail() {
        if(android.util.Patterns.EMAIL_ADDRESS.matcher(email.getText().toString().trim()).matches()) return true;
        email.setError("Vui lòng nhập đúng email"); return false;
    }
    private void submit() {
        notice.setVisibility(View.GONE);
        if(!ready() || !validEmail()) return;
        String pass=password.getText().toString();
        if(pass.length()<6) { password.setError("Mật khẩu phải có ít nhất 6 ký tự"); return; }
        if(register && !pass.equals(repeat.getText().toString())) {
            repeat.setError("Mật khẩu không trùng khớp"); return;
        }
        pending(register?"Đang đăng ký…":"Đang đăng nhập…");
        handle(Cloud.authenticateEmail(emailText,pass,register),
                register ? AuthProblem.Action.REGISTER : AuthProblem.Action.LOGIN);
    }
    private void reset() {
        if(!ready() || !validEmail()) return;
        pending("Đang gửi yêu cầu…");
        FirebaseAuth.getInstance().sendPasswordResetEmail(emailText).addOnCompleteListener(t->{
            if(isDestroyed() || isFinishing()) return;
            if(!t.isSuccessful()) {
                showFailure(AuthProblem.message(t.getException(),AuthProblem.Action.RESET));
                return;
            }
            render("");
            toast("Kiểm tra hộp thư để đặt lại mật khẩu.");
        });
    }
    @Override void onSignedIn() {
        if(db!=null || isFinishing() || isDestroyed()) return;
        db=Ledger.current(this);
        if(db!=null) {
            authForm=null;
            notice=null;
            email=password=repeat=null;
            emailText="";
            sync(Cloud.Mode.SYNC,true);
        }
    }

    private void handle(Task<AuthResult> task,AuthProblem.Action action) {
        task.addOnCompleteListener(t->{
            if(isDestroyed() || isFinishing()) return;
            if(t.isSuccessful()) {
                onSignedIn();
            } else {
                showFailure(AuthProblem.message(t.getException(),action));
            }
        });
    }
    private void sync(Cloud.Mode mode,boolean signIn) {
        pending("Đang đồng bộ sổ cá nhân…");
        Cloud.sync(db,mode,result->{
            if(isDestroyed() || isFinishing()) return;
            if(!db.owner.equals(Cloud.uid())) { showLogin(); return; }
            busy.setEnabled(false);
            if(result==Cloud.Result.CONFLICT) {
                render(result.message);
                confirm("Dùng bản trên máy chủ?","Thay thế sổ trên thiết bị này bằng bản trên Firestore sẽ bỏ các thay đổi chưa sao lưu. Chọn Hủy để giữ nguyên cả hai bản.","Tải bản máy chủ",()->sync(Cloud.Mode.TAKE_SERVER,false));
                return;
            }
            if(signIn || result==Cloud.Result.RESTORED) {
                toast(result.message);
                restart();
            } else render(result.message);
        });
    }

    private void google() {
        if(!ready()) return;
        int id=getResources().getIdentifier("default_web_client_id","string",getPackageName());
        if(id==0) {toast("Bật Google trong Firebase và tải lại google-services.json"); return;}
        GetSignInWithGoogleOption option=new GetSignInWithGoogleOption.Builder(getString(id)).build();
        GetCredentialRequest request=new GetCredentialRequest.Builder().addCredentialOption(option).build();
        pending("Đang kết nối Google…");
        CredentialManager.create(this).getCredentialAsync(this,request,null,
                ContextCompat.getMainExecutor(this),new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
            @Override public void onResult(GetCredentialResponse response) {
                if(isDestroyed()) return;
                try {
                    CustomCredential c=(CustomCredential)response.getCredential();
                    if(!GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(c.getType())) throw new IllegalArgumentException();
                    String token=GoogleIdTokenCredential.createFrom(c.getData()).getIdToken();
                    handle(FirebaseAuth.getInstance().signInWithCredential(GoogleAuthProvider.getCredential(token,null)),AuthProblem.Action.GOOGLE);
                } catch(Exception e) { showFailure("Không nhận được thông tin Google hợp lệ."); }
            }
            @Override public void onError(GetCredentialException e) {
                if(e instanceof androidx.credentials.exceptions.GetCredentialCancellationException) {
                    if(!isDestroyed() && !isFinishing() && db==null) render("");
                } else showFailure("Chưa đăng nhập Google. Kiểm tra tài khoản Google trên thiết bị và cấu hình SHA.");
            }
        });
    }

    @SuppressWarnings("deprecation")
    private void configureFacebook() {
        if(!FacebookSdk.isInitialized()) FacebookSdk.sdkInitialize(getApplicationContext());
        facebook=CallbackManager.Factory.create();
        LoginManager.getInstance().registerCallback(facebook,new FacebookCallback<LoginResult>(){
            @Override public void onSuccess(LoginResult result) {
                pending("Đang đăng nhập Facebook…");
                handle(FirebaseAuth.getInstance().signInWithCredential(
                        FacebookAuthProvider.getCredential(result.getAccessToken().getToken())),AuthProblem.Action.FACEBOOK);
            }
            @Override public void onCancel() { toast("Đã hủy đăng nhập Facebook"); }
            @Override public void onError(FacebookException e) { toast("Không đăng nhập được. Kiểm tra cấu hình Facebook."); }
        });
    }
    private void facebook() {
        if(!ready()) return;
        if(facebook==null) {toast("Cần cấu hình Facebook App ID và Client Token. Xem docs/FIREBASE.md");return;}
        LoginManager.getInstance().logIn(this,facebook,Arrays.asList("email","public_profile"));
    }
    private void signOut() {
        confirm("Đăng xuất?",Snapshot.Version.read(db).edited()?
                "Còn thay đổi chưa đồng bộ. Bạn có thể đăng nhập lại trên máy này để thử đồng bộ sau.":
                "Bạn sẽ cần đăng nhập lại để mở sổ thu chi.","Đăng xuất",()->{
            FirebaseAuth.getInstance().signOut();
            showLogin();
            if(FacebookSdk.isInitialized()) LoginManager.getInstance().logOut();
            CredentialManager.create(this).clearCredentialStateAsync(new ClearCredentialStateRequest(),null,
                    ContextCompat.getMainExecutor(this),new CredentialManagerCallback<Void, ClearCredentialException>() {
                @Override public void onResult(Void ignored) {}
                @Override public void onError(ClearCredentialException e) {}
            });
        });
    }
}
