package com.liskovsoft.smartyoutubetv2.common.misc;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Pure Java wrapper around MediaStore API providing a File-like interface
 * for Android 10+ scoped storage.
 */
@RequiresApi(29)
class MediaStoreFile {
    private final Context context;
    private final String path;
    private final String rootDir;
    private final String publicDirType;
    private final String mimeType;
    private Uri cachedUri;

    MediaStoreFile(@NonNull Context context, @NonNull String path) {
        this(context, path, context.getPackageName(), Environment.DIRECTORY_DOCUMENTS, "application/octet-stream");
    }

    MediaStoreFile(@NonNull Context context, @NonNull String path, @NonNull String rootDir) {
        this(context, path, rootDir, Environment.DIRECTORY_DOCUMENTS, "application/octet-stream");
    }

    MediaStoreFile(@NonNull Context context, @NonNull String path, @NonNull String rootDir, @NonNull String publicDirType) {
        this(context, path, rootDir, publicDirType, "application/octet-stream");
    }

    MediaStoreFile(@NonNull Context context, @NonNull String path, @NonNull String rootDir,
                   @NonNull String publicDirType, @NonNull String mimeType) {
        this.context = context;
        this.path = path;
        this.rootDir = rootDir;
        this.publicDirType = publicDirType;
        this.mimeType = mimeType;
    }

    private ContentResolver getResolver() {
        return context.getContentResolver();
    }

    private String name() {
        int idx = path.lastIndexOf('/');
        return idx >= 0 ? path.substring(idx + 1) : path;
    }

    private String parent() {
        int idx = path.lastIndexOf('/');
        return idx >= 0 ? path.substring(0, idx) : "";
    }

    private String relativePath() {
        String parent = parent();
        if (parent.isEmpty()) {
            return publicDirType + "/" + rootDir;
        }
        return publicDirType + "/" + rootDir + "/" + parent;
    }

    private String fullRelativeDir() {
        return publicDirType + "/" + rootDir + "/" + path;
    }

    @Nullable
    private Uri findUri() {
        if (cachedUri != null) {
            return cachedUri;
        }

        String[] projection = new String[]{MediaStore.MediaColumns._ID};
        String selection = MediaStore.MediaColumns.DISPLAY_NAME + "=? AND " + MediaStore.MediaColumns.RELATIVE_PATH + "=?";
        String[] selectionArgs = new String[]{name(), relativePath() + "/"};

        try (Cursor cursor = getResolver().query(collectionUri(), projection, selection, selectionArgs, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                long id = cursor.getLong(0);
                cachedUri = Uri.withAppendedPath(collectionUri(), String.valueOf(id));
                return cachedUri;
            }
        }
        return null;
    }

    boolean exists() {
        return findUri() != null;
    }

    boolean isFile() {
        return exists();
    }

    boolean isDirectory() {
        MediaStoreFile dirMarker = new MediaStoreFile(context, path + "/.dir", rootDir, publicDirType);
        if (dirMarker.exists()) {
            return true;
        }

        String[] projection = new String[]{MediaStore.MediaColumns._ID};
        String selection = MediaStore.MediaColumns.RELATIVE_PATH + " LIKE ?";
        String[] selectionArgs = new String[]{fullRelativeDir() + "/%"};

        try (Cursor cursor = getResolver().query(collectionUri(), projection, selection, selectionArgs, null)) {
            return cursor != null && cursor.getCount() > 0;
        }
    }

    boolean createNewFile() {
        if (exists()) {
            return false;
        }

        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, name());
        values.put(MediaStore.MediaColumns.MIME_TYPE, mimeType);
        values.put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath());

        Uri uri;
        try {
            uri = getResolver().insert(collectionUri(), values);
        } catch (SQLiteConstraintException e) {
            return false;
        }

        cachedUri = uri;
        return uri != null;
    }

    void mkdirs() {
        if (path.isEmpty()) {
            return;
        }

        String[] parts = path.split("/");
        String current = "";

        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            current = current.isEmpty() ? part : current + "/" + part;
            MediaStoreFile dummy = new MediaStoreFile(context, current + "/.dir", rootDir, publicDirType);
            if (!dummy.exists()) {
                dummy.createNewFile();
            }
        }
    }

    boolean delete() {
        Uri uri = findUri();
        if (uri == null) {
            return false;
        }
        boolean result = getResolver().delete(uri, null, null) > 0;
        if (result) {
            cachedUri = null;
        }
        return result;
    }

    @NonNull
    List<MediaStoreFile> listFiles() {
        List<MediaStoreFile> list = new ArrayList<>();
        String[] projection = new String[]{MediaStore.MediaColumns.DISPLAY_NAME};
        String selection = MediaStore.MediaColumns.RELATIVE_PATH + "=?";
        String[] selectionArgs = new String[]{fullRelativeDir() + "/"};

        try (Cursor cursor = getResolver().query(collectionUri(), projection, selection, selectionArgs, null)) {
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    String fileName = cursor.getString(0);
                    if (!".dir".equals(fileName)) {
                        list.add(new MediaStoreFile(context, path + "/" + fileName, rootDir, publicDirType));
                    }
                }
            }
        }
        return list;
    }

    @Nullable
    InputStream openInputStream() {
        Uri uri = findUri();
        if (uri == null) {
            return null;
        }
        try {
            return getResolver().openInputStream(uri);
        } catch (IOException e) {
            return null;
        }
    }

    @Nullable
    OutputStream openOutputStream() {
        Uri uri = findUri();
        if (uri == null) {
            createNewFile();
            uri = findUri();
        }
        if (uri == null) {
            return null;
        }
        try {
            return getResolver().openOutputStream(uri);
        } catch (IOException e) {
            return null;
        }
    }

    void copyFrom(@NonNull File src) {
        Uri uri = findUri();
        if (uri == null) {
            createNewFile();
            uri = findUri();
        }
        if (uri == null) {
            return;
        }

        try (OutputStream out = getResolver().openOutputStream(uri);
             InputStream input = new FileInputStream(src)) {
            if (out != null) {
                copyStream(input, out);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    void copyTo(@NonNull MediaStoreFile dest) {
        try (InputStream input = openInputStream();
             OutputStream output = dest.openOutputStream()) {
            if (input != null && output != null) {
                copyStream(input, output);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    void copyTo(@NonNull File dest) {
        try (InputStream input = openInputStream()) {
            if (input == null) {
                return;
            }
            try (OutputStream out = new FileOutputStream(dest)) {
                copyStream(input, out);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void copyStream(InputStream input, OutputStream output) throws IOException {
        byte[] buffer = new byte[8192];
        int read;
        while ((read = input.read(buffer)) != -1) {
            output.write(buffer, 0, read);
        }
    }

    @NonNull
    MediaStoreFile child(@NonNull String name) {
        if (path.isEmpty()) {
            return new MediaStoreFile(context, name, rootDir, publicDirType);
        }
        return new MediaStoreFile(context, path + "/" + name, rootDir, publicDirType);
    }

    @NonNull
    String resolve() {
        return Environment.getExternalStoragePublicDirectory(publicDirType).getAbsolutePath()
                + "/" + rootDir + "/" + path;
    }

    @NonNull
    String getAbsolutePath() {
        String fileName = getStoredName();
        if (fileName == null) {
            fileName = name();
        }
        String parent = parent();
        return Environment.getExternalStoragePublicDirectory(publicDirType).getAbsolutePath()
                + "/" + rootDir + "/" + (!parent.isEmpty() ? parent + "/" : fileName);
    }

    boolean renameTo(@NonNull MediaStoreFile dest) {
        Uri uri = findUri();
        if (uri == null) {
            return false;
        }

        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, dest.name());
        values.put(MediaStore.MediaColumns.RELATIVE_PATH, dest.relativePath());

        boolean updated = getResolver().update(uri, values, null, null) > 0;
        if (updated) {
            cachedUri = null;
        }
        return updated;
    }

    long length() {
        Uri uri = findUri();
        if (uri == null) {
            return 0;
        }
        String[] projection = new String[]{MediaStore.MediaColumns.SIZE};
        try (Cursor cursor = getResolver().query(uri, projection, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                return cursor.getLong(0);
            }
        }
        return 0;
    }

    long size() {
        return length();
    }

    long lastModified() {
        Uri uri = findUri();
        if (uri == null) {
            return 0;
        }
        String[] projection = new String[]{MediaStore.MediaColumns.DATE_MODIFIED};
        try (Cursor cursor = getResolver().query(uri, projection, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                return cursor.getLong(0) * 1000L;
            }
        }
        return 0;
    }

    boolean setLastModified(long timeMillis) {
        Uri uri = findUri();
        if (uri == null) {
            return false;
        }

        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DATE_MODIFIED, timeMillis / 1000L);
        return getResolver().update(uri, values, null, null) > 0;
    }

    @Nullable
    String getStoredName() {
        Uri uri = findUri();
        if (uri == null) {
            return null;
        }
        String[] projection = new String[]{MediaStore.MediaColumns.DISPLAY_NAME};
        try (Cursor cursor = getResolver().query(uri, projection, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                return cursor.getString(0);
            }
        }
        return null;
    }

    boolean isWritable() {
        Uri uri = findUri();
        if (uri == null) {
            createNewFile();
            uri = findUri();
        }
        if (uri == null) {
            return false;
        }

        try {
            try (OutputStream out = getResolver().openOutputStream(uri)) {
                if (out != null) {
                    out.write(new byte[0]);
                }
            }

            String storedName = getStoredName();
            if (storedName != null && !storedName.equals(name())) {
                delete();
                return false;
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private Uri collectionUri() {
        if (Environment.DIRECTORY_MUSIC.equals(publicDirType)) {
            return MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        } else if (Environment.DIRECTORY_MOVIES.equals(publicDirType)) {
            return MediaStore.Video.Media.EXTERNAL_CONTENT_URI;
        } else if (Environment.DIRECTORY_PICTURES.equals(publicDirType)) {
            return MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        } else {
            return MediaStore.Files.getContentUri("external");
        }
    }
}
