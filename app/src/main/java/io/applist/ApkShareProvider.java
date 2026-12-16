package io.applist;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * Minimal read-only provider that serves APK files to other apps, so an
 * installed APK can be shared with any app that accepts a stream.
 *
 * <p>Not exported; access is only granted temporarily through the
 * {@code FLAG_GRANT_READ_URI_PERMISSION} flag on the share intent.</p>
 */
public class ApkShareProvider extends ContentProvider {

    private static final String MIME_APK = "application/vnd.android.package-archive";

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public String getType(Uri uri) {
        return MIME_APK;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (mode != null && mode.indexOf('w') >= 0) {
            throw new FileNotFoundException("read-only provider");
        }
        String path = uri.getPath();
        if (path == null || !path.endsWith(".apk")) {
            throw new FileNotFoundException("not an apk: " + path);
        }
        File file = new File(path);
        if (!file.exists() || !file.canRead()) {
            throw new FileNotFoundException(path);
        }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
                       String[] selectionArgs, String sortOrder) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }
}
