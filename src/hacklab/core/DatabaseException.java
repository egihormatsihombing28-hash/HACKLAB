package hacklab.core;

/** Dibungkus sebagai RuntimeException agar kode UI tetap ringkas, tetapi selalu ditangkap di lapisan tampilan. */
public class DatabaseException extends RuntimeException {
    public DatabaseException(String message, Throwable cause) { super(message, cause); }
}
