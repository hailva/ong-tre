package com.example.ongtre;

/** Each upload must still refer to the cloud revision the device started editing. */
final class Reconcile {
    enum Decision { UPLOAD, DOWNLOAD, CURRENT, CONFLICT }
    static Decision decide(long localBase, long remote, boolean edited) {
        if (remote < localBase) return Decision.CONFLICT;
        if (remote > localBase) return edited ? Decision.CONFLICT : Decision.DOWNLOAD;
        return edited || remote == 0 ? Decision.UPLOAD : Decision.CURRENT;
    }
}
