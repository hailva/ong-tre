package com.example.ongtre;

import android.content.Context;
import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuthException;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34,qualifiers="vi-rVN",shadows={AndroidLocalTest.Session.class,AndroidLocalTest.Groups.class})
public class AndroidLocalTest {
    // Only the Robolectric process can supply these identities. No live backend is used.
    @Implements(value=Cloud.class,isInAndroidSdk=false)
    public static class Session {
        static String id="";
        static boolean connected=true;
        static Runnable listener;
        static Exception emailFailure;
        @Implementation protected static String uid() { return id; }
        @Implementation protected static boolean configured() { return connected; }
        @Implementation protected static com.google.firebase.auth.FirebaseUser user() { return null; }
        @Implementation protected static Runnable observeAuth(Runnable change) {
            listener=change;
            return ()->listener=null;
        }
        @Implementation protected static void schedule(Ledger ledger) {}
        @Implementation protected static Task<AuthResult> authenticateEmail(String email,String password,boolean register) {
            assertTrue(register);
            assertEquals("demo@example.invalid",email);
            assertEquals("Demo!1234",password);
            return Tasks.forException(emailFailure);
        }
        @Implementation protected static void sync(Ledger ledger, Cloud.Mode mode, Cloud.Callback callback) {
            callback.done(Cloud.Result.OK);
        }
    }

    @Implements(value=TeamStore.class,isInAndroidSdk=false)
    public static class Groups {
        @Implementation protected void __constructor__() {}
        @Implementation protected com.google.firebase.firestore.ListenerRegistration watch(
                String kind, Consumer<List<Book>> refresh, Consumer<String> error) {
            refresh.accept(Collections.emptyList());
            return ()->{};
        }
    }

    @org.junit.Before public void resetSession() {
        Session.id="";
        Session.connected=true;
        Session.listener=null;
        Session.emailFailure=null;
        assertNull(Ledger.current(RuntimeEnvironment.getApplication()));
    }

    @Test public void migrationPreservesOldData() {
        Context context=RuntimeEnvironment.getApplication();
        SQLiteDatabase db=context.openOrCreateDatabase("ongtre.db",0,null);
        db.execSQL("CREATE TABLE wallets(id INTEGER PRIMARY KEY,name TEXT,opening INTEGER)");
        db.execSQL("CREATE TABLE budgets(month TEXT PRIMARY KEY,amount INTEGER)");
        db.execSQL("CREATE TABLE entries(id INTEGER PRIMARY KEY,wallet INTEGER,amount INTEGER,category TEXT,day TEXT,note TEXT,source TEXT)");
        db.execSQL("INSERT INTO wallets VALUES(1,'Ví cũ',60000)");
        db.execSQL("INSERT INTO entries VALUES(1,1,-35000,'FOOD','2026-11-22','Ăn sáng','Tin nhắn')");
        db.setVersion(1);
        db.close();
        try(Ledger migrated=new Ledger(context,"")) {
            assertEquals(25000,migrated.wallets().get(0).balance);
            assertEquals("Ăn sáng",migrated.find(1).note);
            assertEquals(1,migrated.history(10).size());
        }
    }

    @Test public void isolateUsersAndRestoreOnlyConfirmedRevision() throws Exception {
        Context context=RuntimeEnvironment.getApplication();
        try(Ledger guest=new Ledger(context,""); Ledger other=new Ledger(context,"testOther")) {
            Book category=new Book(Book.CATEGORY,"Chăm mèo");
            guest.put(category);
            Entry entry=new Entry();
            entry.category=guest.resolve(category.id);
            entry.note="Cát mèo";entry.amount=79000;
            guest.save(entry);
            entry.amount=80000;guest.save(entry);
            assertTrue(guest.inUse(entry.category));
            assertNull(other.find(entry.id));
            assertEquals(2,guest.history(20).size());
            assertTrue(Snapshot.Version.read(guest).edited());
            Snapshot exported=Snapshot.capture(guest,Snapshot.Version.read(guest));
            Snapshot restored=Snapshot.unpack(exported.pack());
            restored.restore(other,Snapshot.Version.read(other),4);
            assertEquals(-80000,other.wallets().get(0).balance);
            assertEquals(2,other.history(20).size());
            assertEquals("Chăm mèo",other.find(entry.id).category.title);
            assertFalse(Snapshot.Version.read(other).edited());
            Snapshot.Version version=Snapshot.Version.read(other);
            other.delete(entry.id);
            assertThrows(IllegalStateException.class,()->restored.restore(other,version,5));
            assertEquals(3,other.history(20).size());
            assertNotNull(guest.find(entry.id));
        }
    }

    private boolean contains(View view,String label) {
        if(view instanceof TextView && ((TextView)view).getText().toString().contains(label)) return true;
        if(view instanceof ViewGroup) {
            ViewGroup group=(ViewGroup)view;
            for(int i=0;i<group.getChildCount();i++) if(contains(group.getChildAt(i),label)) return true;
        }
        return false;
    }

    @Test public void dashboardFeaturesAndThemes() {
        Session.id="dashboard";
        for(int theme=0;theme<3;theme++) {
            RuntimeEnvironment.getApplication().getSharedPreferences("display",0).edit().putInt("theme",theme).commit();
            try(var controller=Robolectric.buildActivity(MainActivity.class).setup()) {
                assertTrue(contains(controller.get().root,"Nhắn tin"));
                assertTrue(contains(controller.get().root,"Khác"));
                assertEquals(theme,controller.get().theme);
            }
        }
        try(var controller=Robolectric.buildActivity(FeaturesActivity.class).setup()) {
            assertTrue(contains(controller.get().root,"Sổ tiết kiệm"));
            assertTrue(contains(controller.get().root,"Quỹ nhóm"));
            assertTrue(contains(controller.get().root,"Chia tiền du lịch"));
        }
    }

    private TextView findLabel(View v,String text) {
        if(v instanceof TextView && text.contentEquals(((TextView)v).getText())) return (TextView)v;
        if(v instanceof ViewGroup) {
            ViewGroup parent=(ViewGroup)v;
            for(int i=0;i<parent.getChildCount();i++) {
                TextView found=findLabel(parent.getChildAt(i),text);
                if(found!=null) return found;
            }
        }
        return null;
    }

    @Test public void googleLogoIsVisibleInLoginAndRegistrationForEveryTheme() {
        for(int theme=0;theme<3;theme++) {
            RuntimeEnvironment.getApplication().getSharedPreferences("display",0).edit().putInt("theme",theme).commit();
            try(var controller=Robolectric.buildActivity(AccountActivity.class).setup()) {
                View root=controller.get().root;
                for(int form=0;form<2;form++) {
                    if(form==1) findLabel(root,"Chưa có tài khoản? Đăng ký").performClick();
                    ViewGroup button=(ViewGroup)findLabel(root,"Tiếp tục với Google").getParent();
                    assertTrue(button.isClickable());
                    assertEquals("Tiếp tục với Google",button.getContentDescription());
                    ImageView logo=(ImageView)button.getChildAt(0);
                    assertNotNull(logo.getDrawable());
                    assertEquals(ImageView.ScaleType.CENTER,logo.getScaleType());
                    assertEquals(View.VISIBLE,logo.getVisibility());
                    assertEquals(controller.get().dp(40),logo.getDrawable().getIntrinsicWidth(),1);
                }
            }
        }
    }

    @Test public void registrationExplainsProviderAndDuplicateWithoutLosingFormOrOpeningLedger() {
        try(var controller=Robolectric.buildActivity(AccountActivity.class).setup()) {
            AccountActivity screen=controller.get();
            View root=screen.root;
            findLabel(root,"Chưa có tài khoản? Đăng ký").performClick();
            ViewGroup form=(ViewGroup)findLabel(root,"Tạo tài khoản").getParent();
            int fields=0;
            for(int i=0;i<form.getChildCount();i++) {
                if(form.getChildAt(i) instanceof EditText) {
                    EditText input=(EditText)form.getChildAt(i);
                    input.setText(fields++==0?" demo@example.invalid ":"Demo!1234");
                }
            }
            assertEquals(3,fields);
            Session.emailFailure=new FirebaseAuthException("ERROR_OPERATION_NOT_ALLOWED","private diagnostic");
            findLabel(root,"Đăng ký").performClick();
            shadowOf(Looper.getMainLooper()).idle();
            assertTrue(contains(root,"Email/Password"));
            assertFalse(contains(root,"private diagnostic"));
            assertNull(screen.db);
            Session.emailFailure=new FirebaseAuthException("ERROR_EMAIL_ALREADY_IN_USE","private diagnostic");
            findLabel(root,"Đăng ký").performClick();
            shadowOf(Looper.getMainLooper()).idle();
            assertTrue(contains(root,"Email này đã có tài khoản"));
            assertFalse(contains(root,"Email/Password"));
            assertNull(screen.db);
            assertNull(shadowOf(screen).getNextStartedActivity());
            findLabel(root,"Đã có tài khoản? Đăng nhập").performClick();
            assertTrue(contains(root,"demo@example.invalid"));
            assertFalse(contains(root,"Demo!1234"));
            assertFalse(contains(root,"Email này đã có tài khoản"));
        }
    }

    @Test public void authProblemsRespectProviderAndAvoidExposingExceptionText() {
        FirebaseAuthException problem=new FirebaseAuthException("ERROR_OPERATION_NOT_ALLOWED","internal");
        assertTrue(AuthProblem.message(problem,AuthProblem.Action.GOOGLE).contains("Google"));
        assertFalse(AuthProblem.message(problem,AuthProblem.Action.GOOGLE).contains("Email/Password"));
        assertTrue(AuthProblem.message(new FirebaseNetworkException("internal"),AuthProblem.Action.REGISTER).contains("Internet"));
        assertTrue(AuthProblem.message(new FirebaseAuthException("ERROR_WEAK_PASSWORD","internal"),
                AuthProblem.Action.REGISTER).contains("Mật khẩu"));
        String other=AuthProblem.message(new FirebaseAuthException("ERROR_TEST_OTHER","internal"),AuthProblem.Action.REGISTER);
        assertTrue(other.contains("ERROR_TEST_OTHER"));
        assertFalse(other.contains("internal"));
    }

    @Test public void loginHasNoGuestOption() {
        try(var controller=Robolectric.buildActivity(AccountActivity.class).setup()) {
            assertTrue(contains(controller.get().root,"Đăng nhập"));
            assertFalse(contains(controller.get().root,"khách"));
            assertFalse(contains(controller.get().root,"Facebook"));
            assertTrue(contains(controller.get().root,"Đăng ký"));
            assertTrue(contains(controller.get().root,"Google"));
            assertNull(controller.get().db);
        }
    }

    @Test public void missingFirebaseConfigurationStaysLocked() {
        Session.connected=false;
        try(var controller=Robolectric.buildActivity(AccountActivity.class).setup()) {
            assertTrue(contains(controller.get().root,"Chưa kết nối Firebase"));
            assertFalse(contains(controller.get().root,"Nhắn tin"));
            assertNull(controller.get().db);
        }
    }

    private void assertReplaced(Screen page,Class<?> destination) {
        assertTrue(page.isFinishing());
        Intent next=shadowOf(page).getNextStartedActivity();
        assertNotNull(next);
        assertEquals(destination.getName(),next.getComponent().getClassName());
        assertNotEquals(0,next.getFlags() & Intent.FLAG_ACTIVITY_CLEAR_TASK);
        assertNotEquals(0,next.getFlags() & Intent.FLAG_ACTIVITY_NEW_TASK);
    }

    @Test public void everyPrivateScreenRejectsUnauthenticatedLaunch() {
        assertNull(Ledger.current(RuntimeEnvironment.getApplication()));
        for(Class<? extends Screen> page:java.util.Arrays.asList(MainActivity.class,FeaturesActivity.class,
                ChatActivity.class,EntryActivity.class,ScanActivity.class,BooksActivity.class,ToolsActivity.class)) {
            try(var controller=Robolectric.buildActivity(page).create()) {
                assertReplaced(controller.get(),AccountActivity.class);
                assertNull(controller.get().db);
                assertNull(controller.get().root);
            }
        }
    }

    @Test public void loginOpensAccountAndClearsLoginHistory() {
        Intent login=new Intent().putExtra("login",true);
        try(var controller=Robolectric.buildActivity(AccountActivity.class,login).setup()) {
            Session.id="signedIn";
            Session.listener.run();
            assertEquals("signedIn",controller.get().db.owner);
            assertReplaced(controller.get(),MainActivity.class);
        }
    }

    @Test public void signOutHidesOpenLedgerAndClearsTask() {
        Session.id="leaving";
        try(var controller=Robolectric.buildActivity(MainActivity.class).setup()) {
            assertEquals("leaving",controller.get().db.owner);
            Session.id="";
            Session.listener.run();
            assertEquals(View.INVISIBLE,controller.get().root.getVisibility());
            assertNull(Ledger.current(RuntimeEnvironment.getApplication()));
            assertReplaced(controller.get(),AccountActivity.class);
        }
    }

    @Test public void restoredPrivateScreenCannotCrossAccounts() {
        Session.id="first";
        Bundle state=new Bundle();
        try(var controller=Robolectric.buildActivity(ChatActivity.class).setup()) {
            controller.saveInstanceState(state);
        }
        Session.id="second";
        try(var controller=Robolectric.buildActivity(ChatActivity.class).create(state)) {
            assertNull(controller.get().root);
            assertReplaced(controller.get(),MainActivity.class);
        }
        Session.id="";
        try(var controller=Robolectric.buildActivity(ChatActivity.class).create(state)) {
            assertNull(controller.get().root);
            assertReplaced(controller.get(),AccountActivity.class);
        }
    }

    @Test public void signedInUtilities() {
        Session.id="utilities";
        for(String kind:new String[]{Book.DEPOSIT,Book.GOAL,Book.TRIP,Book.FUND}) {
            Intent intent=new Intent().putExtra("kind",kind).putExtra("title",kind);
            try(var controller=Robolectric.buildActivity(BooksActivity.class,intent).setup()) {
                assertTrue(contains(controller.get().root,"Tạo"));
            }
        }
        for(String kind:new String[]{Book.CATEGORY,Book.LIMIT,Book.TEMPLATE,"history"}) {
            Intent intent=new Intent().putExtra("kind",kind).putExtra("title",kind);
            try(var controller=Robolectric.buildActivity(ToolsActivity.class,intent).setup()) {
                assertTrue(controller.get().root.getChildCount()>1);
            }
        }
    }
}
