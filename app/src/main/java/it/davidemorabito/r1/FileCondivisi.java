package it.davidemorabito.r1;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import android.webkit.MimeTypeMap;

import java.io.File;
import java.io.FileNotFoundException;

/** Passa alle altre app (Qfile, Drive, WhatsApp…) il PDF o il CSV appena creato, solo in lettura. */
public class FileCondivisi extends ContentProvider {
    private File file(Uri u) throws FileNotFoundException {
        File cartella = new File(getContext().getCacheDir(), "condivisi");
        File f = new File(cartella, u.getLastPathSegment());
        try {
            if (!f.getCanonicalPath().startsWith(cartella.getCanonicalPath() + File.separator)) throw new FileNotFoundException();
        } catch (java.io.IOException e) { throw new FileNotFoundException(); }
        if (!f.exists()) throw new FileNotFoundException();
        return f;
    }

    @Override public boolean onCreate() { return true; }

    @Override
    public ParcelFileDescriptor openFile(Uri u, String modo) throws FileNotFoundException {
        return ParcelFileDescriptor.open(file(u), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public Cursor query(Uri u, String[] colonne, String sel, String[] args, String ord) {
        try {
            File f = file(u);
            MatrixCursor c = new MatrixCursor(new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
            c.addRow(new Object[]{f.getName(), f.length()});
            return c;
        } catch (FileNotFoundException e) { return null; }
    }

    @Override
    public String getType(Uri u) {
        String est = MimeTypeMap.getFileExtensionFromUrl(u.getLastPathSegment());
        String t = est == null ? null : MimeTypeMap.getSingleton().getMimeTypeFromExtension(est.toLowerCase());
        return t != null ? t : "application/octet-stream";
    }

    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
