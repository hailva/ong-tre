package com.example.ongtre;

import android.os.Handler;
import android.os.Looper;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FacebookAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.Blob;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

final class Cloud {
    private static final ExecutorService work=Executors.newSingleThreadExecutor();
    private static final Handler ui=new Handler(Looper.getMainLooper());
    private static Runnable pending;
    static boolean configured() {
        try { FirebaseApp.getInstance(); return true; }
        catch(IllegalStateException absent) { return false; }
    }
    static FirebaseUser user() {
        FirebaseUser user=configured() ? FirebaseAuth.getInstance().getCurrentUser() : null;
        return user==null || user.isAnonymous() ? null : user;
    }
    static String uid() {
        FirebaseUser current=user();
        return current==null?"":current.getUid();
    }
    static Runnable observeAuth(Runnable changed) {
        if(!configured()) return ()->{};
        FirebaseAuth auth=FirebaseAuth.getInstance();
        FirebaseAuth.AuthStateListener listener=ignored->changed.run();
        auth.addAuthStateListener(listener);
        return ()->auth.removeAuthStateListener(listener);
    }
    static Task<AuthResult> authenticateEmail(String email,String password,boolean register) {
        FirebaseAuth auth=FirebaseAuth.getInstance();
        return register ? auth.createUserWithEmailAndPassword(email,password)
                : auth.signInWithEmailAndPassword(email,password);
    }
    static Task<AuthResult> authenticateFacebook(String accessToken) {
        return FirebaseAuth.getInstance().signInWithCredential(FacebookAuthProvider.getCredential(accessToken));
    }
    enum Mode { BACKUP, SYNC, TAKE_SERVER }
    enum Result {
        OK("Đã đồng bộ với Firestore"), RESTORED("Đã tải sổ từ Firestore"),
        REMOTE("Có bản mới trên máy chủ. Chọn Đồng bộ để tải về."),
        CONFLICT("Sổ trên máy và máy chủ đều có thay đổi. Chưa ghi đè dữ liệu."),
        FAILED("Chưa đồng bộ. Kiểm tra mạng, Firestore và quyền truy cập."),
        LIMIT("Bản sao vượt giới hạn hoặc không hợp lệ. Dữ liệu trên máy vẫn được giữ.");
        final String message;
        Result(String message) { this.message=message; }
    }
    interface Callback { void done(Result result); }

    static void schedule(Ledger ledger) {
        if(pending!=null) ui.removeCallbacks(pending);
        pending=()->sync(ledger,Mode.BACKUP,null);
        ui.postDelayed(pending,750);
    }

    static void sync(Ledger ledger,Mode mode,Callback callback) {
        work.execute(()->{
            Result result;
            try { result=run(ledger,mode); }
            catch(IOException invalid) { result=Result.LIMIT; }
            catch(Exception problem) { result=Result.FAILED; }
            Result outcome=result;
            ui.post(()->{
                if(callback!=null) callback.done(outcome);
            });
        });
    }

    private static Result run(Ledger ledger,Mode mode) throws Exception {
        String owner=ledger.owner;
        if(owner.isEmpty() || !owner.equals(uid())) return Result.FAILED;
        Snapshot.Version v=Snapshot.Version.read(ledger);
        if(mode==Mode.BACKUP && !v.edited()) return Result.OK;
        FirebaseFirestore fs=FirebaseFirestore.getInstance();
        DocumentReference ref=fs.collection("users").document(owner);
        DocumentSnapshot doc=Tasks.await(ref.get(Source.SERVER),18,TimeUnit.SECONDS);
        if(!uid().equals(owner)) return Result.FAILED;
        long remote=doc.exists()?doc.getLong("revision"):0;
        Reconcile.Decision decision=Reconcile.decide(v.base,remote,v.edited());
        if(mode==Mode.TAKE_SERVER && remote>0) decision=Reconcile.Decision.DOWNLOAD;
        switch(decision) {
            case CURRENT: return Result.OK;
            case CONFLICT: return Result.CONFLICT;
            case DOWNLOAD:
                if(mode==Mode.BACKUP) return Result.REMOTE;
                if(!Long.valueOf(2).equals(doc.getLong("schema"))) return Result.FAILED;
                Snapshot.unpack(doc.getBlob("payload").toBytes()).restore(ledger,v,remote);
                return Result.RESTORED;
            default:
                Snapshot data=Snapshot.capture(ledger,v);
                Map<String,Object> next=new HashMap<>();
                next.put("schema",2);
                next.put("count",data.count());
                next.put("revision",remote+1);
                next.put("payload",Blob.fromBytes(data.pack()));
                next.put("updatedAt",FieldValue.serverTimestamp());
                boolean ok=Tasks.await(fs.runTransaction(tx->{
                    DocumentSnapshot latest=tx.get(ref);
                    long revision=latest.exists()?latest.getLong("revision"):0;
                    if (revision!=remote || !uid().equals(owner)) return false;
                    tx.set(ref,next);
                    return true;
                }),25,TimeUnit.SECONDS);
                if(!ok) return Result.CONFLICT;
                ledger.getWritableDatabase().execSQL("UPDATE state SET base=?,saved=?",
                        new Object[]{remote+1,v.generation});
                return Result.OK;
        }
    }
}
