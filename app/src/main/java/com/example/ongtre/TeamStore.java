package com.example.ongtre;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Collaborative books are separate from each participant's private ledger. */
final class TeamStore {
    private final FirebaseFirestore fs=FirebaseFirestore.getInstance();
    private final Gson json=new Gson();
    private final String uid=Cloud.uid();

    ListenerRegistration watch(String kind,Consumer<List<Book>> refresh,Consumer<String> error) {
        return fs.collection("groups").whereArrayContains("members",uid).addSnapshotListener((result,failure)->{
            if(failure!=null || result==null) {error.accept("Chưa đọc được nhóm. Kiểm tra kết nối và quy tắc Firestore.");return;}
            List<Book> books=new ArrayList<>();
            boolean invalid=false;
            for(DocumentSnapshot doc:result.getDocuments()) {
                if(doc.getMetadata().hasPendingWrites()) continue;
                try {
                    Book b=json.fromJson(doc.getString("book"),Book.class);
                    if(!valid(b) || !doc.getId().equals(b.id)) {invalid=true;continue;}
                    if(!kind.equals(b.kind)) continue;
                    b.owner=doc.getString("owner");
                    b.version=doc.getLong("version");
                    b.editors=new ArrayList<>();
                    for(Object id:(List<?>)doc.get("members")) b.editors.add((String)id);
                    books.add(b);
                } catch(RuntimeException e) {invalid=true;}
            }
            if(!result.getMetadata().hasPendingWrites()) refresh.accept(books);
            if(invalid) error.accept("Đã bỏ qua một nhóm có dữ liệu không hợp lệ.");
        });
    }

    static boolean valid(Book b) {
        if(b==null || b.name==null || b.name.length()>64 || b.members==null || b.movements==null
                || b.members.size()<2 || b.members.size()>40 || b.members.contains(null)
                || !(Book.TRIP.equals(b.kind) || Book.FUND.equals(b.kind))) return false;
        for(String name:b.members) if(name.isEmpty() || name.length()>42) return false;
        for(Book.Movement m:b.movements) {
            if(m==null || m.member<0 || m.member>=b.members.size() || m.value>Money.MAX || m.value< -Money.MAX
                    || m.value==0 || m.note==null || m.note.length()>120 || m.participants==null) return false;
            java.time.LocalDate.parse(m.day);
            if(Book.TRIP.equals(b.kind)) {
                if(m.value<1 || m.participants.isEmpty() || new HashSet<>(m.participants).size()!=m.participants.size()) return false;
                for(int i:m.participants) if(i<0 || i>=b.members.size()) return false;
            }
        }
        return true;
    }

    void write(Book b,boolean remove,Consumer<Boolean> done) {
        DocumentReference ref=fs.collection("groups").document(b.id);
        if(b.version==0) {
            b.owner=uid;
            b.editors=new ArrayList<>(Collections.singleton(uid));
        }
        Map<String,Object> values=new HashMap<>();
        values.put("owner",b.owner);
        values.put("members",new ArrayList<>(b.editors));
        values.put("version",b.version+1);
        values.put("book",json.toJson(b));
        if(!remove && b.version==0) {
            ref.set(values).addOnCompleteListener(t->done.accept(t.isSuccessful()));
            return;
        }
        fs.runTransaction(tx->{
            DocumentSnapshot current=tx.get(ref);
            if(!current.exists() || current.getLong("version")!=b.version) return false;
            if(remove) tx.delete(ref); else tx.set(ref,values);
            return true;
        }).addOnCompleteListener(t->done.accept(t.isSuccessful() && Boolean.TRUE.equals(t.getResult())));
    }
}
