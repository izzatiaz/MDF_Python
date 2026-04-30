// ============================================================================
//
// (c) Copyright 2006-2024 Talend. All rights reserved.
// Visit http://www.qlik.com
//
// ============================================================================

package routines;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.io.PushbackInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.KeySpec;
import java.util.Base64;
import java.util.Calendar;
import java.util.Date;
import java.util.Random;
import java.util.function.Function;
import java.util.stream.Stream;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;


/**
 * created by talend on 2016-04-08 Detailled comment.
 *
 */
public class MD5 {

    static final String ALGO = "AES"; //$NON-NLS-1$

    static final String GCMALGO = "AES/GCM/NoPadding"; //$NON-NLS-1$

    static final String UNICODE_FORMAT = "UTF8"; //$NON-NLS-1$

    static final String DES_ENCRYPTION_SCHEME = "DES"; //$NON-NLS-1$

    private static final int DEFAULT_IV_LENGTH = 16;

    public static final String NULL_PARAMETER_MESSAGE = "The parameter should not be null"; //$NON-NLS-1$

    public static final String EMPTY_PARAMETER_MESSAGE = "String is empty"; //$NON-NLS-1$

    private static final String KEY_GEN_ALGO = "PBKDF2WithHmacSHA256"; //$NON-NLS-1$

    static final Random random = new SecureRandom();

    static final BASE64Encoder b64Encoder = new MD5().new BASE64Encoder();

    static final BASE64Decoder b64Dencoder = new MD5().new BASE64Decoder();

    public static final Function<byte[], String> BASE64_ENCODER = bytes -> Base64.getEncoder().encodeToString(bytes);

    public static final Function<byte[], byte[]> BASE64_DECODER = bytes -> Base64.getDecoder().decode(bytes);

    public static class DataMaskingRoutineException extends RuntimeException {

        private static final long serialVersionUID = -8622896150657449668L;

        public DataMaskingRoutineException() {
            super();
        }

        public DataMaskingRoutineException(String s) {
            super(s);
        }

        public DataMaskingRoutineException(String s, Object o) {
            super(s);
            System.out.println(o);
        }

    }

    /**
     * createMD5: Calculate MD5 hash value from String.
     *
     *
     * {talendTypes} String
     *
     * {Category} Data Masking
     *
     * {param} string("foo") message: The string need to be masked.
     *
     * {example} createMD5("foo") result is acbd18db4cc2f85cedef654fccc4a4d8
     * 
     * @deprecated For security reasons, use this method for migration only.
     *
     */

    public static String createMD5(String message) {
        if (message == null) {
            return "Input String for MD5 calculation is missing"; //$NON-NLS-1$
        }

        /* Calculation */
        MessageDigest thisMD5 = null;
        try {
            thisMD5 = MessageDigest.getInstance("MD5"); //$NON-NLS-1$
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e.getMessage(), e);
        }
        thisMD5.reset();
        thisMD5.update(message.getBytes());
        byte[] result = thisMD5.digest();

        /* Return */
        StringBuffer hexString = new StringBuffer();
        for (byte element : result) {
            if (element <= 15 && element >= 0) {
                hexString.append("0"); //$NON-NLS-1$
            }
            hexString.append(Integer.toHexString(0xFF & element));
        }
        return hexString.toString();

    }
    /**
     * Default Masking (Set_DefaultValue: Returns a default value as String) .
     *
     *
     * {talendTypes}
     *
     * {Category} Data Masking
     *
     * {param} String("foo") value: The value which should be default one.
     *
     * {example} setDefaultValue("foo") result is "foo"
     *
     */

    public static String setDefaultValue(String value) {
        String initString = ""; //$NON-NLS-1$

        String outString = initString + value;

        int StringLength = outString.length();

        if (StringLength == 0) {
            return "No default value"; //$NON-NLS-1$
        } else {
            return outString;
        }

    }

    private abstract class CharacterEncoder {

        public CharacterEncoder() {
        }

        protected abstract int bytesPerAtom();

        protected abstract int bytesPerLine();

        protected void encodeBufferPrefix(OutputStream outputstream) throws IOException {
            new PrintStream(outputstream);
        }

        protected void encodeBufferSuffix(OutputStream outputstream) throws IOException {
            // nothing here
        }

        protected void encodeLinePrefix(OutputStream outputstream, int i) throws IOException {
            // nothing here
        }

        protected void encodeLineSuffix(OutputStream outputstream) throws IOException {
            // nothing here
        }

        protected abstract void encodeAtom(OutputStream outputstream, byte abyte0[], int i, int j) throws IOException;

        protected int readFully(InputStream inputstream, byte abyte0[]) throws IOException {
            for (int i = 0; i < abyte0.length; i++) {
                int j = inputstream.read();
                if (j == -1) {
                    return i;
                }
                abyte0[i] = (byte) j;
            }

            return abyte0.length;
        }

        public void encode(InputStream inputstream, OutputStream outputstream) throws IOException {
            byte abyte0[] = new byte[bytesPerLine()];
            encodeBufferPrefix(outputstream);
            do {
                int j = readFully(inputstream, abyte0);
                if (j == 0) {
                    break;
                }
                encodeLinePrefix(outputstream, j);
                for (int i = 0; i < j; i += bytesPerAtom()) {
                    if (i + bytesPerAtom() <= j) {
                        encodeAtom(outputstream, abyte0, i, bytesPerAtom());
                    } else {
                        encodeAtom(outputstream, abyte0, i, j - i);
                    }
                }

                if (j < bytesPerLine()) {
                    break;
                }
                encodeLineSuffix(outputstream);
            } while (true);
            encodeBufferSuffix(outputstream);
        }

        public String encode(byte abyte0[]) {
            ByteArrayOutputStream bytearrayoutputstream = new ByteArrayOutputStream();
            ByteArrayInputStream bytearrayinputstream = new ByteArrayInputStream(abyte0);
            String s = null;
            try {
                encode(bytearrayinputstream, bytearrayoutputstream);
                s = bytearrayoutputstream.toString("8859_1"); //$NON-NLS-1$
            } catch (Exception exception) {
                throw new Error("ChracterEncoder::encodeBuffer internal error"); //$NON-NLS-1$
            }
            return s;
        }
    }

    private class BASE64Encoder extends CharacterEncoder {

        public BASE64Encoder() {
        }

        @Override
        protected int bytesPerAtom() {
            return 3;
        }

        @Override
        protected int bytesPerLine() {
            return 57;
        }

        @Override
        protected void encodeAtom(OutputStream outputstream, byte abyte0[], int i, int j) throws IOException {
            if (j == 1) {
                byte byte0 = abyte0[i];
                int k = 0;
                outputstream.write(pem_array[byte0 >>> 2 & 0x3f]);
                outputstream.write(pem_array[(byte0 << 4 & 0x30) + (k >>> 4 & 0xf)]);
                outputstream.write(61);
                outputstream.write(61);
            } else if (j == 2) {
                byte byte1 = abyte0[i];
                byte byte3 = abyte0[i + 1];
                int l = 0;
                outputstream.write(pem_array[byte1 >>> 2 & 0x3f]);
                outputstream.write(pem_array[(byte1 << 4 & 0x30) + (byte3 >>> 4 & 0xf)]);
                outputstream.write(pem_array[(byte3 << 2 & 0x3c) + (l >>> 6 & 3)]);
                outputstream.write(61);
            } else {
                byte byte2 = abyte0[i];
                byte byte4 = abyte0[i + 1];
                byte byte5 = abyte0[i + 2];
                outputstream.write(pem_array[byte2 >>> 2 & 0x3f]);
                outputstream.write(pem_array[(byte2 << 4 & 0x30) + (byte4 >>> 4 & 0xf)]);
                outputstream.write(pem_array[(byte4 << 2 & 0x3c) + (byte5 >>> 6 & 3)]);
                outputstream.write(pem_array[byte5 & 0x3f]);
            }
        }

    }

    private abstract class CharacterDecoder {

        protected abstract int bytesPerAtom();

        protected abstract int bytesPerLine();

        protected void decodeBufferPrefix(PushbackInputStream paramPushbackInputStream, OutputStream paramOutputStream)
                throws IOException {
            // nothing here
        }

        protected void decodeBufferSuffix(PushbackInputStream paramPushbackInputStream, OutputStream paramOutputStream)
                throws IOException {
            // nothing here
        }

        protected int decodeLinePrefix(PushbackInputStream paramPushbackInputStream, OutputStream paramOutputStream)
                throws IOException {
            return bytesPerLine();
        }

        protected void decodeLineSuffix(PushbackInputStream paramPushbackInputStream, OutputStream paramOutputStream)
                throws IOException {
            // nothing here
        }

        protected void decodeAtom(PushbackInputStream paramPushbackInputStream, OutputStream paramOutputStream, int paramInt)
                throws IOException {
            throw new CEStreamExhausted("CEStreamExhausted"); //$NON-NLS-1$
        }

        protected int readFully(InputStream paramInputStream, byte[] paramArrayOfByte, int paramInt1, int paramInt2)
                throws IOException {
            for (int i = 0; i < paramInt2; i++) {
                int j = paramInputStream.read();
                if (j == -1) {
                    return i == 0 ? -1 : i;
                }
                paramArrayOfByte[(i + paramInt1)] = (byte) j;
            }
            return paramInt2;
        }

        public void decodeBuffer(InputStream paramInputStream, OutputStream paramOutputStream) throws IOException {
            int j = 0;
            PushbackInputStream localPushbackInputStream = new PushbackInputStream(paramInputStream);
            decodeBufferPrefix(localPushbackInputStream, paramOutputStream);
            try {
                do {
                    int k = decodeLinePrefix(localPushbackInputStream, paramOutputStream);
                    int i;
                    for (i = 0; i + bytesPerAtom() < k; i += bytesPerAtom()) {
                        decodeAtom(localPushbackInputStream, paramOutputStream, bytesPerAtom());
                        j += bytesPerAtom();
                    }

                    if (i + bytesPerAtom() == k) {
                        decodeAtom(localPushbackInputStream, paramOutputStream, bytesPerAtom());
                        j += bytesPerAtom();
                    } else {
                        decodeAtom(localPushbackInputStream, paramOutputStream, k - i);
                        j += k - i;
                    }
                    decodeLineSuffix(localPushbackInputStream, paramOutputStream);
                } while (true);
            } catch (IOException e) {
                if (e.getMessage().equals("CEStreamExhausted")) { //$NON-NLS-1$
                    decodeBufferSuffix(localPushbackInputStream, paramOutputStream);
                } else {
                    throw e;
                }
            }
        }

        public byte[] decodeBuffer(String paramString) throws IOException {
            byte[] arrayOfByte = new byte[paramString.length()];
            paramString.getBytes(0, paramString.length(), arrayOfByte, 0);
            ByteArrayInputStream localByteArrayInputStream = new ByteArrayInputStream(arrayOfByte);
            ByteArrayOutputStream localByteArrayOutputStream = new ByteArrayOutputStream();
            decodeBuffer(localByteArrayInputStream, localByteArrayOutputStream);
            return localByteArrayOutputStream.toByteArray();
        }
    }

    private static final char[] pem_array = { 'A', 'B', 'C', 'D', 'E', 'F', 'G', 'H', 'I', 'J', 'K', 'L', 'M', 'N', 'O', 'P',
            'Q', 'R', 'S', 'T', 'U', 'V', 'W', 'X', 'Y', 'Z', 'a', 'b', 'c', 'd', 'e', 'f', 'g', 'h', 'i', 'j', 'k', 'l', 'm',
            'n', 'o', 'p', 'q', 'r', 's', 't', 'u', 'v', 'w', 'x', 'y', 'z', '0', '1', '2', '3', '4', '5', '6', '7', '8', '9',
            '+', '/' };

    private static final byte[] pem_convert_array = new byte[256];

    static {
        for (int i = 0; i < 255; i++) {
            pem_convert_array[i] = -1;
        }
        for (int i = 0; i < pem_array.length; i++) {
            pem_convert_array[pem_array[i]] = (byte) i;
        }
    }

    private class BASE64Decoder extends CharacterDecoder {

        byte[] decode_buffer = new byte[4];

        @Override
        protected int bytesPerAtom() {
            return 4;
        }

        @Override
        protected int bytesPerLine() {
            return 72;
        }

        @Override
        protected void decodeAtom(PushbackInputStream inStream, OutputStream outStream, int rem) throws IOException {
            int i;
            byte a = -1, b = -1, c = -1, d = -1;

            if (rem < 2) {
                throw new CEFormatException("BASE64Decoder: Not enough bytes for an atom."); //$NON-NLS-1$
            }
            do {
                i = inStream.read();
                if (i == -1) {
                    throw new CEStreamExhausted("CEStreamExhausted"); //$NON-NLS-1$
                }
            } while (i == '\n' || i == '\r');
            decode_buffer[0] = (byte) i;

            i = readFully(inStream, decode_buffer, 1, rem - 1);
            if (i == -1) {
                throw new CEStreamExhausted("CEStreamExhausted"); //$NON-NLS-1$
            }

            if (rem > 3 && decode_buffer[3] == '=') {
                rem = 3;
            }
            if (rem > 2 && decode_buffer[2] == '=') {
                rem = 2;
            }
            switch (rem) {
            case 4:
                d = pem_convert_array[decode_buffer[3] & 0xff];
                // NOBREAK
            case 3:
                c = pem_convert_array[decode_buffer[2] & 0xff];
                // NOBREAK
            case 2:
                b = pem_convert_array[decode_buffer[1] & 0xff];
                a = pem_convert_array[decode_buffer[0] & 0xff];
                break;
            }

            switch (rem) {
            case 2:
                outStream.write((byte) (((a << 2) & 0xfc) | ((b >>> 4) & 3)));
                break;
            case 3:
                outStream.write((byte) (((a << 2) & 0xfc) | ((b >>> 4) & 3)));
                outStream.write((byte) (((b << 4) & 0xf0) | ((c >>> 2) & 0xf)));
                break;
            case 4:
                outStream.write((byte) (((a << 2) & 0xfc) | ((b >>> 4) & 3)));
                outStream.write((byte) (((b << 4) & 0xf0) | ((c >>> 2) & 0xf)));
                outStream.write((byte) (((c << 6) & 0xc0) | (d & 0x3f)));
                break;
            }
            return;
        }

    }

    private class CEStreamExhausted extends IOException {

        static final long serialVersionUID = -5889118049525891904L;

        public CEStreamExhausted(String paramString) {
            super(paramString);
        }
    }

    private class CEFormatException extends IOException {

        static final long serialVersionUID = -7139121221067081482L;

        public CEFormatException(String paramString) {
            super(paramString);
        }
    }

    private static synchronized byte[] generateInitializationVector(int length) {
        byte[] randomKey = new byte[length];
        new SecureRandom().nextBytes(randomKey);
        return randomKey;
    }
}

