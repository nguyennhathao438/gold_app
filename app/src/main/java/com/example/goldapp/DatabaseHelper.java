package com.example.goldapp;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import androidx.annotation.Nullable;

public class DatabaseHelper extends SQLiteOpenHelper {

    // Tên cơ sở dữ liệu và phiên bản
    public static final String DATABASE_NAME = "GoldConverter.db";
    public static final int DATABASE_VERSION = 1;

    // Tên bảng và các cột
    public static final String TABLE_NAME = "conversion_history";
    public static final String COL_ID = "ID";
    public static final String COL_TYPE = "GOLD_TYPE";
    public static final String COL_AMOUNT = "AMOUNT";
    public static final String COL_UNIT = "UNIT";
    public static final String COL_TOTAL = "TOTAL_VND";
    public static final String COL_DATE = "DATE";

    public DatabaseHelper(@Nullable Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    // Tạo bảng lần đầu tiên
    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABLE_NAME + " (" +
                COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_TYPE + " TEXT, " +
                COL_AMOUNT + " REAL, " +
                COL_UNIT + " TEXT, " +
                COL_TOTAL + " REAL, " +
                COL_DATE + " TEXT)";
        db.execSQL(createTable);
    }

    // Xử lý khi nâng cấp phiên bản (ví dụ từ v1 lên v2)
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Xóa bảng cũ nếu tồn tại và tạo lại
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_NAME);
        onCreate(db);
    }

    /**
     * Hàm thêm một bản ghi lịch sử mới
     */
    public boolean insertData(String type, double amount, String unit, double total, String date) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues contentValues = new ContentValues();

        contentValues.put(COL_TYPE, type);
        contentValues.put(COL_AMOUNT, amount);
        contentValues.put(COL_UNIT, unit);
        contentValues.put(COL_TOTAL, total);
        contentValues.put(COL_DATE, date);

        long result = db.insert(TABLE_NAME, null, contentValues);

        // Nếu insert thất bại, result sẽ trả về -1
        return result != -1;
    }
    public Cursor getAllHistory() {
        SQLiteDatabase db = this.getWritableDatabase();
        // Lấy dữ liệu sắp xếp theo ID giảm dần (mới nhất lên đầu)
        return db.rawQuery("SELECT * FROM " + TABLE_NAME + " ORDER BY ID DESC", null);
    }
}