package com.hostel.outpass.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.NotFoundException;
import com.google.zxing.Result;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.hostel.outpass.db.Jdbc;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.sql.SQLException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * QR generation and decoding with ZXing. The QR code contains only the random token.
 * The server always re-validates the token against the database (see GateService).
 */
public final class QrService {

    private QrService() {
    }

    public static byte[] generatePng(String content, int sizePx) {
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(EncodeHintType.MARGIN, 2);
        try {
            BitMatrix matrix = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return out.toByteArray();
        } catch (WriterException | IOException e) {
            throw new IllegalStateException("Could not generate QR code", e);
        }
    }

    /** Decodes a QR code from an uploaded image. Returns null when no QR code is found. */
    public static String decode(BufferedImage image) {
        if (image == null) {
            return null;
        }
        Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
        hints.put(DecodeHintType.POSSIBLE_FORMATS, List.of(BarcodeFormat.QR_CODE));
        try {
            BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(image)));
            Result result = new MultiFormatReader().decode(bitmap, hints);
            return result.getText();
        } catch (NotFoundException e) {
            return null;
        }
    }

    /**
     * PNG for the student's own approved outpass, or null if the pass does not belong to the student
     * or is not currently usable (not approved / revoked / used / expired).
     */
    public static byte[] pngForStudent(long studentId, long outpassId, int sizePx) throws SQLException {
        Map<String, Object> row = Jdbc.queryOne("SELECT t.token, t.status AS token_status, a.status AS app_status "
                + "FROM outpass_qr_tokens t JOIN outpass_applications a ON a.id = t.outpass_id "
                + "WHERE a.id = ? AND a.student_id = ?", outpassId, studentId);
        if (row == null || !"ACTIVE".equals(row.get("token_status"))
                || !("APPROVED".equals(row.get("app_status")) || "OVERDUE".equals(row.get("app_status")))) {
            return null;
        }
        return generatePng((String) row.get("token"), sizePx);
    }
}
