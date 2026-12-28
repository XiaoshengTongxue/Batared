            package com.codex.xhsweb;

            import android.content.ContentProvider;
            import android.content.ContentValues;
            import android.content.Context;
            import android.database.Cursor;
            import android.net.Uri;
            import android.os.ParcelFileDescriptor;
            import java.io.File;
            
            /* JADX INFO: loaded from: classes.dex */
/* 14 */    public class LogFileProvider extends ContentProvider {
/* 15 */        public static Uri getUriForFile(Context context, File file) {
/* 16 */            String authority = context.getPackageName() + ".logs";
                    return Uri.parse("content://" + authority + "/" + Uri.encode(file.getName()));
                }

                @Override // android.content.ContentProvider
/* 20 */        public boolean onCreate() {
/* 21 */            return true;
                }

                @Override // android.content.ContentProvider
                public ParcelFileDescriptor openFile(Uri uri, String mode) throws java.io.FileNotFoundException {
                    File file=resolve(uri);
                    if(!"r".equals(mode)||file==null)throw new java.io.FileNotFoundException("日志不可用");
                    return ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY);
                }
                private File resolve(Uri uri){
                    Context context=getContext();String name=uri.getLastPathSegment();
                    if(context==null||name==null||!(context.getPackageName()+".logs").equals(uri.getAuthority())||
                        uri.getPathSegments().size()!=1||!name.matches("Batared-log-[0-9-]+\\.txt"))return null;
                    try{
                        File dir=context.getCacheDir().getCanonicalFile(),file=new File(dir,name);
                        return file.isFile()&&file.getCanonicalFile().equals(file)?file:null;
                    }catch(java.io.IOException e){return null;}
                }

                @Override // android.content.ContentProvider
/* 50 */        public String getType(Uri uri) {
/* 51 */            return "text/plain";
                }

                @Override // android.content.ContentProvider
/* 60 */        public Cursor query(Uri uri, String[] strArr, String str, String[] strArr2, String str2) {
                    File file=resolve(uri);if(file==null)return null;
                    String display=android.provider.OpenableColumns.DISPLAY_NAME,size=android.provider.OpenableColumns.SIZE;
                    String[] columns=strArr==null?new String[]{display,size}:strArr;
                    android.database.MatrixCursor cursor=new android.database.MatrixCursor(columns,1);
                    android.database.MatrixCursor.RowBuilder row=cursor.newRow();
                    for(String col:columns){
                        if(display.equals(col))row.add(file.getName());
                        else if(size.equals(col))row.add(file.length());
                        else row.add(null);
                    }
                    return cursor;
                }

                @Override // android.content.ContentProvider
/* 65 */        public Uri insert(Uri uri, ContentValues contentValues) {
/* 66 */            return null;
                }

                @Override // android.content.ContentProvider
/* 70 */        public int delete(Uri uri, String str, String[] strArr) {
/* 71 */            return 0;
                }

                @Override // android.content.ContentProvider
/* 79 */        public int update(Uri uri, ContentValues contentValues, String str, String[] strArr) {
/* 80 */            return 0;
                }
            }
